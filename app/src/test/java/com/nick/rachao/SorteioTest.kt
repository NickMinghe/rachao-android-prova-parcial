package com.nick.rachao

import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Posicao
import com.nick.rachao.util.Sorteio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class SorteioTest {

    private val jogadores = (1..10).map { Jogador(it, "J$it", null, Posicao.ALA, (it % 5) + 1) }

    @Test
    fun timesFicamEquilibrados() {
        val (laranja, azul) = Sorteio.sortear(jogadores, Random(42))
        assertEquals(5, laranja.jogadores.size)
        assertEquals(5, azul.jogadores.size)
        assertTrue(abs(laranja.jogadores.sumOf { it.nivel } - azul.jogadores.sumOf { it.nivel }) <= 2)
        assertEquals(10, (laranja.jogadores + azul.jogadores).map { it.id }.toSet().size)
    }

    @Test
    fun numeroImparDeJogadoresDiferencaDeNoMaximoUm() {
        val (laranja, azul) = Sorteio.sortear(jogadores.take(7), Random(7))
        assertTrue(abs(laranja.jogadores.size - azul.jogadores.size) <= 1)
    }
}
