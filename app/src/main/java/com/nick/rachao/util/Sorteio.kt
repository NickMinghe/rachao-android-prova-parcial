package com.nick.rachao.util

import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Lado
import com.nick.rachao.model.Time
import kotlin.random.Random

/**
 * Sorteio de 2 times equilibrados por nível.
 * Estratégia "draft em cobra" (A, B, B, A, A, B, B, A...) sobre os jogadores ordenados por nível:
 * os tamanhos ficam iguais (±1) e a soma dos níveis fica próxima.
 * O shuffle antes da ordenação estável faz jogadores de mesmo nível trocarem de time a cada sorteio.
 */
object Sorteio {

    const val MINIMO_PARA_SORTEAR = 6

    fun sortear(jogadores: List<Jogador>, random: Random = Random.Default): Pair<Time, Time> {
        val ordenados = jogadores.shuffled(random).sortedByDescending { it.nivel }
        val (timeA, timeB) = ordenados
            .withIndex()
            .partition { (indice, _) -> indice % 4 == 0 || indice % 4 == 3 }
        return Time(Lado.LARANJA, timeA.map { it.value }) to
            Time(Lado.AZUL, timeB.map { it.value })
    }
}
