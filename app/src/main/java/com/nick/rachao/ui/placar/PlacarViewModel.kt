package com.nick.rachao.ui.placar

import androidx.lifecycle.ViewModel
import com.nick.rachao.model.Cesta
import com.nick.rachao.model.Lado
import com.nick.rachao.model.Time
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlacarUiState(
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
}

/** TELA 4: placar até 21. Estado imutável: cada cesta gera um novo PlacarUiState. */
class PlacarViewModel(laranja: Time, azul: Time) : ViewModel() {

    private val _estado = MutableStateFlow(PlacarUiState(laranja.copy(pontos = 0), azul.copy(pontos = 0)))
    val estado: StateFlow<PlacarUiState> = _estado.asStateFlow()

    fun marcarCesta(lado: Lado, pontos: Int) = _estado.update { atual ->
        if (!atual.emJogo) return@update atual
        atual.comPontos(lado, pontos).copy(historico = atual.historico + Cesta(lado, pontos))
    }

    /** Desfaz a última cesta daquele time. */
    fun desfazer(lado: Lado) = _estado.update { atual ->
        val indice = atual.historico.indexOfLast { it.lado == lado }
        if (indice == -1 || !atual.emJogo) return@update atual
        val cesta = atual.historico[indice]
        atual.comPontos(lado, -cesta.pontos)
            .copy(historico = atual.historico.filterIndexed { i, _ -> i != indice })
    }

    fun novaPartida() = _estado.update {
        PlacarUiState(it.laranja.copy(pontos = 0), it.azul.copy(pontos = 0))
    }

    private fun PlacarUiState.comPontos(lado: Lado, delta: Int): PlacarUiState = when (lado) {
        Lado.LARANJA -> copy(laranja = laranja.copy(pontos = laranja.pontos + delta))
        Lado.AZUL -> copy(azul = azul.copy(pontos = azul.pontos + delta))
    }

    companion object {
        const val PONTOS_PARA_VENCER = 21
    }
}
