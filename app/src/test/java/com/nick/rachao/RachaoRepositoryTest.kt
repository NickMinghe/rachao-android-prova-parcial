package com.nick.rachao

import com.nick.rachao.data.Armazenamento
import com.nick.rachao.data.RachaoRepository
import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Posicao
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
class RachaoRepositoryTest {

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

    private fun repositorio(memoria: Memoria, dispatcher: TestDispatcher) =
        RachaoRepository({ json }, memoria, dispatcher, atrasoRedeMs = 10, atrasoAcaoMs = 10)

    @Test
    fun desserializaCatalogoTratandoOpcionais() = runTest {
        val repo = repositorio(Memoria(), StandardTestDispatcher(testScheduler))
        repo.carregarQuadras()
        val quadra = repo.quadras.first()!!.single()

        assertNull(quadra.temIluminacao)   // ausente no JSON -> null
        assertNull(quadra.regrasDaCasa)    // ausente no JSON -> null
        assertEquals(2, quadra.confirmados.size) // id 99 inexistente é ignorado
        assertNull(quadra.confirmados.first { it.id == 2 }.apelido)
    }

    @Test
    fun salvaPerfilEParticipacaoEmJsonERecarrega() = runTest {
        val memoria = Memoria()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repo = repositorio(memoria, dispatcher)
        repo.salvarPerfil(Jogador(5, "Nick", null, Posicao.ARMADOR, 3))
        repo.carregarQuadras()
        repo.alterarParticipacao(10, entrar = true)

        // Um repositório novo lê o JSON salvo (simula reabrir o app)
        val reaberto = repositorio(memoria, dispatcher)
        val perfil = reaberto.carregarPerfil()
        assertEquals("Nick", perfil?.nome)
        assertEquals(Jogador.ID_USUARIO, perfil?.id)
        reaberto.carregarQuadras()
        assertTrue(reaberto.quadras.first()!!.single().usuarioConfirmado)
    }

    @Test
    fun dadoCorrompidoNaoQuebraOApp() = runTest {
        val repo = repositorio(Memoria("{isso não é json"), StandardTestDispatcher(testScheduler))
        assertNull(repo.carregarPerfil())
    }

    @Test(expected = IOException::class)
    fun falhaSimuladaLancaErro() = runTest {
        val repo = repositorio(Memoria(), StandardTestDispatcher(testScheduler))
        repo.alterarSimulacaoDeFalha(true)
        repo.carregarQuadras()
    }

    @Test
    fun usaCacheQuandoNaoForcado() = runTest {
        var leituras = 0
        val repo = RachaoRepository(
            { leituras++; json }, Memoria(), StandardTestDispatcher(testScheduler), 10, 10
        )
        repo.carregarQuadras()
        repo.carregarQuadras()
        assertEquals(1, leituras)
        repo.carregarQuadras(forcar = true)
        assertEquals(2, leituras)
        assertFalse(repo.simularFalha.value)
    }
}
