package com.nick.rachao.ui.detalhe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nick.rachao.data.RachaoRepository
import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Quadra
import com.nick.rachao.model.Time
import com.nick.rachao.util.Sorteio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estados possíveis da tela de detalhe. */
sealed interface DetalheUiState {
    data object Carregando : DetalheUiState
    data object Erro : DetalheUiState
    /** O id recebido na navegação não existe no catálogo. */
    data object NaoEncontrada : DetalheUiState
    data class Sucesso(
        val quadra: Quadra,
        val perfil: Jogador?,
        val salvando: Boolean
    ) : DetalheUiState {
        val usuarioNoRacha: Boolean get() = quadra.usuarioConfirmado
        val podeSortear: Boolean get() = quadra.confirmados.size >= Sorteio.MINIMO_PARA_SORTEAR
        val faltamParaSortear: Int
            get() = (Sorteio.MINIMO_PARA_SORTEAR - quadra.confirmados.size).coerceAtLeast(0)
    }
}

/** Eventos de uma só vez: mensagens (snackbar) e navegação para o placar. */
sealed interface EventoDetalhe {
    data object Entrou : EventoDetalhe
    data object Saiu : EventoDetalhe
    data object FalhaAoSalvar : EventoDetalhe
    data class AbrirPlacar(val laranja: Time, val azul: Time, val nomeQuadra: String) : EventoDetalhe
}

class DetalheViewModel(
    private val quadraId: Int,
    private val repositorio: RachaoRepository
) : ViewModel() {

    private val carregando = MutableStateFlow(true)
    private val falhou = MutableStateFlow(false)
    private val salvando = MutableStateFlow(false)

    private val _eventos = Channel<EventoDetalhe>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    val estado: StateFlow<DetalheUiState> = combine(
        carregando, falhou, salvando, repositorio.quadras, repositorio.perfil
    ) { carregando, falhou, salvando, quadras, perfil ->
        when {
            quadras == null && carregando -> DetalheUiState.Carregando
            quadras == null || falhou -> DetalheUiState.Erro
            else -> {
                // firstOrNull devolve Quadra? -> tratamos o caso "não encontrada"
                val quadra = quadras.firstOrNull { it.id == quadraId }
                if (quadra == null) DetalheUiState.NaoEncontrada
                else DetalheUiState.Sucesso(quadra, perfil, salvando)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetalheUiState.Carregando)

    init {
        carregar()
    }

    fun carregar() {
        viewModelScope.launch {
            carregando.value = true
            falhou.value = false
            try {
                repositorio.carregarQuadras() // usa o cache se a lista já foi carregada
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                falhou.value = true
            } finally {
                carregando.value = false
            }
        }
    }

    /** Entra ou sai do racha (operação assíncrona com loading no botão). */
    fun alternarParticipacao() {
        val atual = estado.value as? DetalheUiState.Sucesso ?: return
        if (atual.salvando || atual.perfil == null) return
        val entrar = !atual.usuarioNoRacha
        if (entrar && atual.quadra.lotada) return
        viewModelScope.launch {
            salvando.value = true
            val evento = try {
                repositorio.alterarParticipacao(quadraId, entrar)
                if (entrar) EventoDetalhe.Entrou else EventoDetalhe.Saiu
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                EventoDetalhe.FalhaAoSalvar
            }
            salvando.value = false
            _eventos.send(evento)
        }
    }

    fun sortearTimes() {
        val atual = estado.value as? DetalheUiState.Sucesso ?: return
        if (!atual.podeSortear) return
        viewModelScope.launch {
            // Cálculo fora da thread principal (Dispatchers.Default)
            val (laranja, azul) = withContext(Dispatchers.Default) {
                Sorteio.sortear(atual.quadra.confirmados)
            }
            _eventos.send(EventoDetalhe.AbrirPlacar(laranja, azul, atual.quadra.nome))
        }
    }
}
