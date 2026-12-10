package com.nick.rachao.data

import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Partida
import com.nick.rachao.model.Quadra
import com.nick.rachao.model.Time
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException

/** De onde vem o JSON das quadras (no app: assets/quadras.json; nos testes: uma String). */
fun interface FonteDeQuadras {
    @Throws(IOException::class)
    fun lerJson(): String
}

/** Onde os dados do usuário ficam guardados (no app: SharedPreferences; nos testes: memória). */
interface Armazenamento {
    fun ler(): String?
    fun gravar(valor: String)
}

/**
 * Fonte única dos dados do app.
 *
 * REQUISITO (coroutines): todas as operações de leitura/escrita são funções suspend que rodam
 * em Dispatchers.IO (withContext), sem travar a thread principal. Um pequeno delay simula a
 * latência de rede, para que os estados de carregamento apareçam na tela.
 *
 * REQUISITO (kotlinx.serialization): o catálogo é DESSERIALIZADO de JSON e os dados do
 * usuário (perfil, participações e sorteios) são SERIALIZADOS em JSON antes de serem salvos.
 *
 * Os modelos JSON ficam só aqui dentro: para fora saem apenas modelos de domínio.
 * Nenhum dado do usuário é escrito em log (Logcat).
 */
class RachaoRepositorio(
    private val fonte: FonteDeQuadras,
    private val armazenamento: Armazenamento,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val atrasoRedeMs: Long = 1_200L,
    private val atrasoAcaoMs: Long = 500L
) {
    private val json = Json {
        ignoreUnknownKeys = true // campos novos no JSON não quebram o app
        explicitNulls = false    // opcionais null não são gravados
    }

    private val mutex = Mutex()
    private var usuarioCarregado = false

    private val catalogo = MutableStateFlow<CatalogoJson?>(null)
    private val usuario = MutableStateFlow(DadosUsuarioJson())

    /** Liga/desliga uma falha de conexão simulada (para demonstrar o estado de erro). */
    private val _simularFalha = MutableStateFlow(false)
    val simularFalha: StateFlow<Boolean> = _simularFalha.asStateFlow()

    /** Perfil salvo (null enquanto o usuário não criou o perfil). */
    val perfil: Flow<Jogador?> = usuario.map { it.perfil?.paraDominio() }.distinctUntilChanged()

    /** Quadras indexadas por id (busca O(1)); null enquanto o catálogo não foi carregado. */
    val quadras: Flow<Map<Int, Quadra>?> = combine(catalogo, usuario) { cat, dados ->
        cat?.let { montarQuadras(it, dados) }
    }

    /** Partida sorteada de uma quadra (null se o catálogo não carregou ou não há sorteio). */
    fun partida(quadraId: Int): Flow<Partida?> = combine(catalogo, usuario) { cat, dados ->
        cat?.let { montarPartida(quadraId, montarQuadras(it, dados), it, dados) }
    }

    /** Esquece o catálogo em memória: a próxima carga lê tudo de novo (mostra o loading). */
    fun descartarCatalogo() {
        catalogo.value = null
    }

    fun alterarSimulacaoDeFalha(ativa: Boolean) {
        _simularFalha.value = ativa
    }

    /** Lê o perfil salvo no aparelho (ou null se ainda não existe). */
    suspend fun carregarPerfil(): Jogador? {
        garantirUsuarioCarregado()
        return usuario.value.perfil?.paraDominio()
    }

    suspend fun salvarPerfil(jogador: Jogador) {
        val perfilJson = jogador.copy(id = Jogador.ID_USUARIO).paraJson()
        salvarUsuario { it.copy(perfil = perfilJson) }
    }

    /**
     * Carrega o catálogo de quadras. Usa o cache, a não ser que [forcar] seja true.
     * @throws IOException se a "conexão" falhar ou o arquivo não puder ser lido.
     * @throws SerializationException se o JSON estiver inválido.
     */
    suspend fun carregarQuadras(forcar: Boolean = false) {
        garantirUsuarioCarregado()
        if (!forcar && catalogo.value != null) return
        withContext(dispatcher) {
            delay(atrasoRedeMs)
            if (_simularFalha.value) throw IOException("Falha de conexão simulada")
            val texto = fonte.lerJson()
            catalogo.value = json.decodeFromString(CatalogoJson.serializer(), texto)
        }
    }

    /** Entra (ou sai) do racha de uma quadra e salva a escolha no aparelho. */
    suspend fun alterarParticipacao(quadraId: Int, entrar: Boolean) {
        salvarUsuario(podeFalhar = true) { atual ->
            atual.copy(
                participacoes = if (entrar) atual.participacoes + quadraId
                else atual.participacoes - quadraId
            )
        }
    }

    /** Guarda só os ids dos times sorteados: a tela do placar recebe apenas o id da quadra. */
    suspend fun salvarSorteio(quadraId: Int, laranja: Time, azul: Time) {
        val sorteio = SorteioJson(
            idsLaranja = laranja.jogadores.map { it.id },
            idsAzul = azul.jogadores.map { it.id }
        )
        salvarUsuario { it.copy(sorteios = it.sorteios + (quadraId to sorteio)) }
    }

    /** Aplica uma mudança nos dados do usuário, serializa em JSON e grava no aparelho. */
    private suspend fun salvarUsuario(
        podeFalhar: Boolean = false,
        mudanca: (DadosUsuarioJson) -> DadosUsuarioJson
    ) {
        garantirUsuarioCarregado()
        withContext(dispatcher) {
            delay(atrasoAcaoMs)
            if (podeFalhar && _simularFalha.value) throw IOException("Falha de conexão simulada")
            val novos = mudanca(usuario.value)
            armazenamento.gravar(json.encodeToString(DadosUsuarioJson.serializer(), novos))
            usuario.value = novos
        }
    }

    /** Lê os dados do usuário uma única vez (protegido por Mutex contra chamadas simultâneas). */
    private suspend fun garantirUsuarioCarregado() {
        mutex.withLock {
            if (usuarioCarregado) return
            usuario.value = withContext(dispatcher) {
                val salvo = armazenamento.ler()
                if (salvo == null) {
                    DadosUsuarioJson()
                } else {
                    try {
                        json.decodeFromString(DadosUsuarioJson.serializer(), salvo)
                    } catch (_: SerializationException) {
                        DadosUsuarioJson() // dado corrompido: começa do zero em vez de travar
                    } catch (_: IllegalArgumentException) {
                        DadosUsuarioJson()
                    }
                }
            }
            usuarioCarregado = true
        }
    }
}
