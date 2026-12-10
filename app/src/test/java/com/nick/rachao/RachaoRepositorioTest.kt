package com.nick.rachao

import com.nick.rachao.data.Armazenamento
import com.nick.rachao.data.CatalogoJson
import com.nick.rachao.data.DadosUsuarioJson
import com.nick.rachao.data.JogadorJson
import com.nick.rachao.data.QuadraJson
import com.nick.rachao.data.montarQuadras
import com.nick.rachao.data.paraDominio
import com.nick.rachao.data.RachaoRepositorio
import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Posicao
import com.nick.rachao.util.Sorteio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class RachaoRepositorioTest {

    private val json = """
        {
          "jogadores": [
            { "id": 1, "nome": "Ana", "apelido": "Aninha", "posicao": "ALA", "nivel": 4 },
            { "id": 2, "nome": "Beto", "posicao": "PIVO", "nivel": 2 }
          ],
          "quadras": [
            { "id": 10, "nome": "Quadra A", "bairro": "Centro", "tipo": "COBERTA",
              "horario": "Seg", "vagas": 4, "confirmados": [1, 2, 99], "campoNovo": "ignorado" }
          ]
        }
    """.trimIndent()

    private class Memoria(var valor: String? = null) : Armazenamento {
        override fun ler() = valor
        override fun gravar(valor: String) { this.valor = valor }
    }

    private fun criarRepositorio(memoria: Memoria, dispatcher: TestDispatcher) =
        RachaoRepositorio({ json }, memoria, dispatcher, atrasoRedeMs = 10, atrasoAcaoMs = 10)

    @Test
    fun desserializaCatalogoTratandoOpcionais() = runTest {
        val repositorio = criarRepositorio(Memoria(), StandardTestDispatcher(testScheduler))
        repositorio.carregarQuadras()
        val quadra = repositorio.quadras.first()!!.getValue(10)

        assertNull(quadra.temIluminacao)   // ausente no JSON -> null
        assertNull(quadra.regrasDaCasa)    // ausente no JSON -> null
        assertEquals(2, quadra.confirmados.size) // id 99 inexistente é ignorado
        assertNull(quadra.confirmados.first { it.id == 2 }.apelido)
    }

    @Test
    fun salvaPerfilEParticipacaoEmJsonERecarrega() = runTest {
        val memoria = Memoria()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repositorio = criarRepositorio(memoria, dispatcher)
        repositorio.salvarPerfil(Jogador(5, "Nick", null, Posicao.ARMADOR, 3))
        repositorio.carregarQuadras()
        repositorio.alterarParticipacao(10, entrar = true)

        // Um repositório novo lê o JSON salvo (simula reabrir o app)
        val reaberto = criarRepositorio(memoria, dispatcher)
        val perfil = reaberto.carregarPerfil()
        assertEquals("Nick", perfil?.nome)
        assertEquals(Jogador.ID_USUARIO, perfil?.id)
        reaberto.carregarQuadras()
        assertTrue(reaberto.quadras.first()!!.getValue(10).usuarioConfirmado)
    }

    @Test
    fun sorteioSalvoGuardaSoOsIdsEMontaAPartida() = runTest {
        val memoria = Memoria()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repositorio = criarRepositorio(memoria, dispatcher)
        repositorio.carregarQuadras()
        val quadra = repositorio.quadras.first()!!.getValue(10)
        val (laranja, azul) = Sorteio.sortear(quadra.confirmados)
        repositorio.salvarSorteio(10, laranja, azul)

        assertTrue(memoria.valor!!.contains("idsLaranja"))
        val partida = criarRepositorio(memoria, dispatcher).let {
            it.carregarQuadras()
            it.partida(10).first()
        }
        assertEquals("Quadra A", partida?.nomeQuadra)
        assertEquals(laranja.jogadores.map { it.id }, partida?.laranja?.jogadores?.map { it.id })
        assertNull(repositorio.partida(999).first()) // quadra sem sorteio -> null
    }

    @Test
    fun valorInvalidoNoJsonEIgnorado() {
        val catalogo = CatalogoJson(
            jogadores = listOf(JogadorJson(1, "Ana", posicao = "GOLEIRO", nivel = 3)),
            quadras = listOf(QuadraJson(1, "Q", "B", tipo = "PISCINA", horario = "", vagas = 2))
        )
        assertTrue(montarQuadras(catalogo, DadosUsuarioJson()).isEmpty())
        assertNull(catalogo.jogadores.single().paraDominio())
    }

    @Test
    fun dadoCorrompidoNaoQuebraOApp() = runTest {
        val repositorio = criarRepositorio(Memoria("{isso não é json"), StandardTestDispatcher(testScheduler))
        assertNull(repositorio.carregarPerfil())
    }

    @Test(expected = IOException::class)
    fun falhaSimuladaLancaErro() = runTest {
        val repositorio = criarRepositorio(Memoria(), StandardTestDispatcher(testScheduler))
        repositorio.alterarSimulacaoDeFalha(true)
        repositorio.carregarQuadras()
    }

    @Test
    fun usaCacheQuandoNaoForcado() = runTest {
        var leituras = 0
        val repositorio = RachaoRepositorio(
            { leituras++; json }, Memoria(), StandardTestDispatcher(testScheduler), 10, 10
        )
        repositorio.carregarQuadras()
        repositorio.carregarQuadras()
        assertEquals(1, leituras)
        repositorio.carregarQuadras(forcar = true)
        assertEquals(2, leituras)
        assertFalse(repositorio.simularFalha.value)
    }
}
