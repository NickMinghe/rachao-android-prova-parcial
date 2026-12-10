package com.nick.rachao.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nick.rachao.data.RachaoRepository
import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Posicao
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado da tela de perfil (imutável: cada mudança gera um copy()). */
data class PerfilUiState(
    val carregando: Boolean = true,
    val nome: String = "",
    val apelido: String = "",
    val posicao: Posicao = Posicao.ARMADOR,
    val nivel: Int = 3,
    val erroNome: Boolean = false,
    val salvando: Boolean = false,
    val erroAoSalvar: Boolean = false,
    /** true quando já existia um perfil salvo (muda o texto de boas-vindas). */
    val perfilExistente: Boolean = false
)

/**
 * REQUISITO (ViewModel): guarda o estado da tela e responde às ações do usuário.
 * A tela só lê [estado] e chama as funções públicas — não tem lógica própria.
 */
class PerfilViewModel(private val repositorio: RachaoRepository) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    /** Eventos de uma só vez (navegar) — Channel para não repetir após rotação. */
    private val _eventos = Channel<Unit>(Channel.BUFFERED)
    val perfilSalvo = _eventos.receiveAsFlow()

    init {
        // REQUISITO (coroutines): lê o perfil salvo em segundo plano
        viewModelScope.launch {
            val salvo: Jogador? = repositorio.carregarPerfil()
            _estado.update { atual ->
                if (salvo == null) {
                    atual.copy(carregando = false)
                } else {
                    atual.copy(
                        carregando = false,
                        nome = salvo.nome,
                        apelido = salvo.apelido.orEmpty(), // String? -> String
                        posicao = salvo.posicao,
                        nivel = salvo.nivel,
                        perfilExistente = true
                    )
                }
            }
        }
    }

    fun alterarNome(nome: String) = _estado.update { it.copy(nome = nome, erroNome = false) }

    fun alterarApelido(apelido: String) = _estado.update { it.copy(apelido = apelido) }

    fun alterarPosicao(posicao: Posicao) = _estado.update { it.copy(posicao = posicao) }

    fun alterarNivel(nivel: Int) = _estado.update {
        it.copy(nivel = nivel.coerceIn(Jogador.NIVEL_MINIMO, Jogador.NIVEL_MAXIMO))
    }

    fun salvar() {
        val atual = _estado.value
        if (atual.salvando) return
        val nome = atual.nome.trim()
        if (nome.isEmpty()) {
            _estado.update { it.copy(erroNome = true) }
            return
        }
        // REQUISITO (opcionais): apelido em branco vira null
        val apelido: String? = atual.apelido.trim().takeIf { it.isNotEmpty() }
        val jogador = Jogador(
            id = Jogador.ID_USUARIO,
            nome = nome,
            apelido = apelido,
            posicao = atual.posicao,
            nivel = atual.nivel
        )
        viewModelScope.launch {
            _estado.update { it.copy(salvando = true, erroAoSalvar = false) }
            try {
                repositorio.salvarPerfil(jogador)
                _estado.update { it.copy(salvando = false, perfilExistente = true) }
                _eventos.send(Unit)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _estado.update { it.copy(salvando = false, erroAoSalvar = true) }
            }
        }
    }

    fun erroExibido() = _estado.update { it.copy(erroAoSalvar = false) }
}
