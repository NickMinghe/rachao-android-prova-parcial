package com.nick.rachao.ui.detalhe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nick.rachao.data.RachaoRepositorio
import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Quadra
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
sealed interface EstadoDetalhe {
    data object Carregando : EstadoDetalhe
    data object Erro : EstadoDetalhe
    /** O id recebido na navegação não existe no catálogo. */
    data object NaoEncontrada : EstadoDetalhe
    data class Sucesso(
        val quadra: Quadra,
        val perfil: Jogador?,
        val salvando: Boolean
    ) : EstadoDetalhe {
        val usuarioNoRacha: Boolean get() = quadra.usuarioConfirmado
        val podeSortear: Boolean get() = quadra.confirmados.size >= Sorteio.MINIMO_PARA_SORTEAR
        val faltamParaSortear: Int
            get() = (Sorteio.MINIMO_PARA_SORTEAR - quadra.confirmados.size).coerceAtLeast(0)
    }
}

/** Eventos de uma só vez: mensagens (avisos) e navegação para o placar. */
sealed interface EventoDetalhe {
    data object Entrou : EventoDetalhe
    data object Saiu : EventoDetalhe
    data object FalhaAoSalvar : EventoDetalhe
    /** Leva só o id da quadra: os times sorteados ficam salvos no repositório. */
    data class AbrirPlacar(val quadraId: Int) : EventoDetalhe
}

class DetalheViewModel(
    private val quadraId: Int,
    private val repositorio: RachaoRepositorio
) : ViewModel() {

    private val carregando = MutableStateFlow(true)
    private val falhou = MutableStateFlow(false)
    private val salvando = MutableStateFlow(false)

    private val _eventos = Channel<EventoDetalhe>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    val estado: StateFlow<EstadoDetalhe> = combine(
        carregando, falhou, salvando, repositorio.quadras, repositorio.perfil
    ) { carregando, falhou, salvando, quadras, perfil ->
        when {
            quadras == null && carregando -> EstadoDetalhe.Carregando
            quadras == null || falhou -> EstadoDetalhe.Erro
            else -> {
                // Busca O(1) no Map; devolve Quadra? -> tratamos o caso "não encontrada"
                val quadra: Quadra? = quadras[quadraId]
                if (quadra == null) EstadoDetalhe.NaoEncontrada
                else EstadoDetalhe.Sucesso(quadra, perfil, salvando)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoDetalhe.Carregando)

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
        val atual = estado.value as? EstadoDetalhe.Sucesso ?: return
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
        val atual = estado.value as? EstadoDetalhe.Sucesso ?: return
        if (!atual.podeSortear || atual.salvando) return
        viewModelScope.launch {
            salvando.value = true
            val evento = try {
                // Cálculo fora da thread principal (Dispatchers.Default)
                val (laranja, azul) = withContext(Dispatchers.Default) {
                    Sorteio.sortear(atual.quadra.confirmados)
                }
                repositorio.salvarSorteio(quadraId, laranja, azul)
                EventoDetalhe.AbrirPlacar(quadraId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                EventoDetalhe.FalhaAoSalvar
            }
            salvando.value = false
            _eventos.send(evento)
        }
    }
}
