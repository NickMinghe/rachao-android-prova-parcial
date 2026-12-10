package com.nick.rachao.ui.placar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nick.rachao.data.RachaoRepositorio
import com.nick.rachao.model.Cesta
import com.nick.rachao.model.Lado
import com.nick.rachao.model.Partida
import com.nick.rachao.model.Time
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Placar de uma partida (imutável: cada cesta gera um novo Placar). */
data class Placar(
    val nomeQuadra: String,
    val laranja: Time,
    val azul: Time,
    val historico: List<Cesta> = emptyList()
) {
    /** REQUISITO (opcionais): vencedor é Time? — null enquanto ninguém chegou a 21. */
    val vencedor: Time?
        get() = listOf(laranja, azul).firstOrNull { it.pontos >= PlacarViewModel.PONTOS_PARA_VENCER }

    val emJogo: Boolean get() = vencedor == null

    fun time(lado: Lado): Time = if (lado == Lado.LARANJA) laranja else azul

    fun temCesta(lado: Lado): Boolean = historico.any { it.lado == lado }

    companion object {
        fun inicial(partida: Partida) = Placar(
            nomeQuadra = partida.nomeQuadra,
            laranja = partida.laranja.copy(pontos = 0),
            azul = partida.azul.copy(pontos = 0)
        )
    }
}

/** Estados da tela do placar (os times são lidos do repositório de forma assíncrona). */
sealed interface EstadoPlacar {
    data object Carregando : EstadoPlacar
    data object Erro : EstadoPlacar
    /** Não existe sorteio salvo para essa quadra. */
    data object SemSorteio : EstadoPlacar
    data class EmAndamento(val placar: Placar) : EstadoPlacar
}

/** TELA 4: placar até 21. Recebe só o id da quadra e busca os times sorteados no repositório. */
class PlacarViewModel(
    private val quadraId: Int,
    private val repositorio: RachaoRepositorio
) : ViewModel() {

    private val _estado = MutableStateFlow<EstadoPlacar>(EstadoPlacar.Carregando)
    val estado: StateFlow<EstadoPlacar> = _estado.asStateFlow()

    init {
        carregar()
    }

    fun carregar() {
        viewModelScope.launch {
            _estado.value = EstadoPlacar.Carregando
            _estado.value = try {
                repositorio.carregarQuadras() // usa o cache se já carregou
                val partida: Partida? = repositorio.partida(quadraId).first()
                if (partida == null) EstadoPlacar.SemSorteio
                else EstadoPlacar.EmAndamento(Placar.inicial(partida))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                EstadoPlacar.Erro
            }
        }
    }

    fun marcarCesta(lado: Lado, pontos: Int) = atualizarPlacar { atual ->
        if (!atual.emJogo) atual
        else atual.comPontos(lado, pontos).copy(historico = atual.historico + Cesta(lado, pontos))
    }

    /** Desfaz a última cesta daquele time. */
    fun desfazer(lado: Lado) = atualizarPlacar { atual ->
        val indice = atual.historico.indexOfLast { it.lado == lado }
        if (indice == -1 || !atual.emJogo) {
            atual
        } else {
            val cesta = atual.historico[indice]
            atual.comPontos(lado, -cesta.pontos)
                .copy(historico = atual.historico.filterIndexed { i, _ -> i != indice })
        }
    }

    fun novaPartida() = atualizarPlacar {
        it.copy(laranja = it.laranja.copy(pontos = 0), azul = it.azul.copy(pontos = 0), historico = emptyList())
    }

    /** Só altera o placar quando a partida já foi carregada. */
    private fun atualizarPlacar(mudanca: (Placar) -> Placar) = _estado.update { estado ->
        if (estado is EstadoPlacar.EmAndamento) EstadoPlacar.EmAndamento(mudanca(estado.placar))
        else estado
    }

    private fun Placar.comPontos(lado: Lado, delta: Int): Placar = when (lado) {
        Lado.LARANJA -> copy(laranja = laranja.copy(pontos = laranja.pontos + delta))
        Lado.AZUL -> copy(azul = azul.copy(pontos = azul.pontos + delta))
    }

    companion object {
        const val PONTOS_PARA_VENCER = 21
    }
}
