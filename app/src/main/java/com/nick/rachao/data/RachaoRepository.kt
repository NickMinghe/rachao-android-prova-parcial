package com.nick.rachao.data

import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Quadra
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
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
 * usuário (perfil + participações) são SERIALIZADOS em JSON antes de serem salvos.
 *
 * Nenhum dado do usuário é escrito em log (Logcat).
 */
class RachaoRepository(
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

    private val catalogo = MutableStateFlow<CatalogoDto?>(null)
    private val usuario = MutableStateFlow(DadosUsuario())

    /** Liga/desliga uma falha de conexão simulada (para demonstrar o estado de erro). */
    private val _simularFalha = MutableStateFlow(false)
    val simularFalha: StateFlow<Boolean> = _simularFalha.asStateFlow()

    /** Perfil salvo (null enquanto o usuário não criou o perfil). */
    val perfil: Flow<Jogador?> = usuario.map { it.perfil }

    /** Quadras prontas para exibir: null enquanto o catálogo ainda não foi carregado. */
    val quadras: Flow<List<Quadra>?> = combine(catalogo, usuario) { cat, dados ->
        cat?.let { montarQuadras(it, dados) }
    }

    fun alterarSimulacaoDeFalha(ativa: Boolean) {
        _simularFalha.value = ativa
    }

    /** Lê o perfil salvo no aparelho (ou null se ainda não existe). */
    suspend fun carregarPerfil(): Jogador? {
        garantirUsuarioCarregado()
        return usuario.value.perfil
    }

    suspend fun salvarPerfil(jogador: Jogador) {
        garantirUsuarioCarregado()
        withContext(dispatcher) {
            delay(atrasoAcaoMs)
            val novos = usuario.value.copy(perfil = jogador.copy(id = Jogador.ID_USUARIO))
            armazenamento.gravar(json.encodeToString(DadosUsuario.serializer(), novos))
            usuario.value = novos
        }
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
            catalogo.value = json.decodeFromString(CatalogoDto.serializer(), texto)
        }
    }

    /** Entra (ou sai) do racha de uma quadra e salva a escolha no aparelho. */
    suspend fun alterarParticipacao(quadraId: Int, entrar: Boolean) {
        garantirUsuarioCarregado()
        withContext(dispatcher) {
            delay(atrasoAcaoMs)
            if (_simularFalha.value) throw IOException("Falha de conexão simulada")
            val atual = usuario.value
            val novos = atual.copy(
                participacoes = if (entrar) atual.participacoes + quadraId
                else atual.participacoes - quadraId
            )
            armazenamento.gravar(json.encodeToString(DadosUsuario.serializer(), novos))
            usuario.update { novos }
        }
    }

    /** Lê os dados do usuário uma única vez (protegido por Mutex contra chamadas simultâneas). */
    private suspend fun garantirUsuarioCarregado() {
        mutex.withLock {
            if (usuarioCarregado) return
            usuario.value = withContext(dispatcher) {
                val salvo = armazenamento.ler()
                if (salvo == null) {
                    DadosUsuario()
                } else {
                    try {
                        json.decodeFromString(DadosUsuario.serializer(), salvo)
                    } catch (_: SerializationException) {
                        DadosUsuario() // dado corrompido: começa do zero em vez de travar
                    } catch (_: IllegalArgumentException) {
                        DadosUsuario()
                    }
                }
            }
            usuarioCarregado = true
        }
    }
}
