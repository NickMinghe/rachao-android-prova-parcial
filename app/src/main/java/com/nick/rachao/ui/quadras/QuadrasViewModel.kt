package com.nick.rachao.ui.quadras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nick.rachao.data.RachaoRepositorio
import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Quadra
import com.nick.rachao.model.TipoQuadra
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * REQUISITO (feedback dos estados): cada estado possível da operação assíncrona
 * "carregar quadras" tem a sua representação na tela.
 */
sealed interface ConteudoQuadras {
    data object Carregando : ConteudoQuadras
    data object Erro : ConteudoQuadras
    /** Carregou, mas nenhuma quadra passou no filtro. */
    data object Vazio : ConteudoQuadras
    data class Sucesso(val quadras: List<Quadra>, val rolandoAgora: Int) : ConteudoQuadras
}

data class EstadoQuadras(
    val conteudo: ConteudoQuadras = ConteudoQuadras.Carregando,
    val filtro: TipoQuadra? = null, // null = "Todas"
    val perfil: Jogador? = null,
    val atualizando: Boolean = false,
    val erroAoAtualizar: Boolean = false,
    val simularFalha: Boolean = false
)

/** Situação da carga (independente do filtro). */
private enum class Carga { CARREGANDO, ERRO, PRONTA }

class QuadrasViewModel(private val repositorio: RachaoRepositorio) : ViewModel() {

    private val carga = MutableStateFlow(Carga.CARREGANDO)
    private val filtro = MutableStateFlow<TipoQuadra?>(null)
    private val atualizacao = MutableStateFlow(Atualizacao())

    private data class Atualizacao(val emAndamento: Boolean = false, val falhou: Boolean = false)

    /** Estado único da tela, combinando os fluxos do repositório com os do ViewModel. */
    val estado: StateFlow<EstadoQuadras> = combine(
        carga,
        filtro,
        atualizacao,
        repositorio.quadras,
        combine(repositorio.perfil, repositorio.simularFalha) { p, f -> p to f }
    ) { carga, filtro, atualizacao, quadras, (perfil, simularFalha) ->
        val conteudo = when {
            carga == Carga.CARREGANDO && quadras == null -> ConteudoQuadras.Carregando
            quadras == null -> ConteudoQuadras.Erro
            else -> {
                // filter cria uma NOVA lista; os dados originais nunca são alterados
                val filtradas = quadras.values.filter { filtro == null || it.tipo == filtro }
                if (filtradas.isEmpty()) ConteudoQuadras.Vazio
                else ConteudoQuadras.Sucesso(filtradas, filtradas.count { it.rolandoAgora })
            }
        }
        EstadoQuadras(
            conteudo = conteudo,
            filtro = filtro,
            perfil = perfil,
            atualizando = atualizacao.emAndamento,
            erroAoAtualizar = atualizacao.falhou,
            simularFalha = simularFalha
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoQuadras())

    init {
        carregar()
    }

    /** Primeira carga (ou "Tentar de novo" depois de um erro). */
    fun carregar() {
        viewModelScope.launch {
            carga.value = Carga.CARREGANDO
            carga.value = try {
                repositorio.carregarQuadras()
                Carga.PRONTA
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Carga.ERRO // a mensagem técnica não vai para a tela nem para o log
            }
        }
    }

    /** "Recarregar" do menu: descarta a lista e carrega do zero (loading em tela cheia). */
    fun recarregar() {
        repositorio.descartarCatalogo()
        carregar()
    }

    /** "Puxar para atualizar": mantém a lista na tela e avisa se falhar. */
    fun atualizar() {
        if (atualizacao.value.emAndamento) return
        viewModelScope.launch {
            atualizacao.value = Atualizacao(emAndamento = true)
            val falhou = try {
                repositorio.carregarQuadras(forcar = true)
                carga.value = Carga.PRONTA
                false
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                true
            }
            atualizacao.value = Atualizacao(emAndamento = false, falhou = falhou)
        }
    }

    fun erroDeAtualizacaoExibido() = atualizacao.update { it.copy(falhou = false) }

    fun filtrar(tipo: TipoQuadra?) {
        filtro.value = tipo
    }

    fun alterarSimulacaoDeFalha(ativa: Boolean) = repositorio.alterarSimulacaoDeFalha(ativa)
}
