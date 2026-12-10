package com.nick.rachao

import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Lado
import com.nick.rachao.model.Posicao
import com.nick.rachao.ui.placar.PlacarViewModel
import com.nick.rachao.util.Sorteio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class SorteioTest {

    private val jogadores = (1..10).map { Jogador(it, "J$it", null, Posicao.ALA, (it % 5) + 1) }

    @Test
    fun timesFicamEquilibrados() {
        val (a, b) = Sorteio.sortear(jogadores, Random(42))
        assertEquals(5, a.jogadores.size)
        assertEquals(5, b.jogadores.size)
        assertTrue(abs(a.jogadores.sumOf { it.nivel } - b.jogadores.sumOf { it.nivel }) <= 2)
        assertEquals(10, (a.jogadores + b.jogadores).map { it.id }.toSet().size)
    }

    @Test
    fun placarMarcaDesfazEVencedor() {
        val (a, b) = Sorteio.sortear(jogadores, Random(1))
        val vm = PlacarViewModel(a, b)
        vm.marcarCesta(Lado.LARANJA, 3)
        vm.marcarCesta(Lado.AZUL, 2)
        vm.desfazer(Lado.LARANJA)
        assertEquals(0, vm.estado.value.laranja.pontos)
        assertEquals(2, vm.estado.value.azul.pontos)
        assertNull(vm.estado.value.vencedor)

        repeat(7) { vm.marcarCesta(Lado.LARANJA, 3) }
        assertNotNull(vm.estado.value.vencedor)
        vm.marcarCesta(Lado.AZUL, 3) // jogo acabou: ignora
        assertEquals(2, vm.estado.value.azul.pontos)
    }
}
