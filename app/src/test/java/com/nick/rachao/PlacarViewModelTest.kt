package com.nick.rachao

import com.nick.rachao.data.Armazenamento
import com.nick.rachao.data.RachaoRepositorio
import com.nick.rachao.model.Lado
import com.nick.rachao.ui.placar.EstadoPlacar
import com.nick.rachao.ui.placar.Placar
import com.nick.rachao.ui.placar.PlacarViewModel
import com.nick.rachao.util.Sorteio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlacarViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val json = """
        { "jogadores": [
            { "id": 1, "nome": "A", "posicao": "ALA", "nivel": 3 },
            { "id": 2, "nome": "B", "posicao": "PIVO", "nivel": 3 }
          ],
          "quadras": [ { "id": 1, "nome": "Quadra", "bairro": "X", "tipo": "COBERTA",
                         "horario": "", "vagas": 4, "confirmados": [1, 2] } ] }
    """.trimIndent()

    private val memoria = object : Armazenamento {
        var valor: String? = null
        override fun ler() = valor
        override fun gravar(valor: String) { this.valor = valor }
    }

    @Before
    fun preparar() = Dispatchers.setMain(dispatcher)

    @After
    fun limpar() = Dispatchers.resetMain()

    private fun placarAtual(placarViewModel: PlacarViewModel): Placar =
        (placarViewModel.estado.value as EstadoPlacar.EmAndamento).placar

    @Test
    fun semSorteioMostraEstadoVazio() = runTest(dispatcher) {
        val repositorio = RachaoRepositorio({ json }, memoria, dispatcher, 10, 10)
        val placarViewModel = PlacarViewModel(1, repositorio)
        assertEquals(EstadoPlacar.Carregando, placarViewModel.estado.value)
        advanceUntilIdle()
        assertEquals(EstadoPlacar.SemSorteio, placarViewModel.estado.value)
    }

    @Test
    fun marcaDesfazEVencedor() = runTest(dispatcher) {
        val repositorio = RachaoRepositorio({ json }, memoria, dispatcher, 10, 10)
        repositorio.carregarQuadras()
        val (laranja, azul) = Sorteio.sortear(repositorio.quadras.first()!!.getValue(1).confirmados)
        repositorio.salvarSorteio(1, laranja, azul)

        val placarViewModel = PlacarViewModel(1, repositorio)
        advanceUntilIdle()
        assertEquals("Quadra", placarAtual(placarViewModel).nomeQuadra)

        placarViewModel.marcarCesta(Lado.LARANJA, 3)
        placarViewModel.marcarCesta(Lado.AZUL, 2)
        placarViewModel.desfazer(Lado.LARANJA)
        assertEquals(0, placarAtual(placarViewModel).laranja.pontos)
        assertEquals(2, placarAtual(placarViewModel).azul.pontos)
        assertNull(placarAtual(placarViewModel).vencedor)

        repeat(7) { placarViewModel.marcarCesta(Lado.LARANJA, 3) }
        assertNotNull(placarAtual(placarViewModel).vencedor)
        placarViewModel.marcarCesta(Lado.AZUL, 3) // jogo acabou: ignora
        assertEquals(2, placarAtual(placarViewModel).azul.pontos)

        placarViewModel.novaPartida()
        assertTrue(placarAtual(placarViewModel).historico.isEmpty())
    }
}
