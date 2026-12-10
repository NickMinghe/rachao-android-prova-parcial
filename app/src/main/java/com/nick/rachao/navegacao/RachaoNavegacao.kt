package com.nick.rachao.navegacao

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.nick.rachao.data.RachaoRepositorio
import com.nick.rachao.ui.detalhe.TelaDetalhe
import com.nick.rachao.ui.detalhe.DetalheViewModel
import com.nick.rachao.ui.perfil.TelaPerfil
import com.nick.rachao.ui.perfil.PerfilViewModel
import com.nick.rachao.ui.placar.TelaPlacar
import com.nick.rachao.ui.placar.PlacarViewModel
import com.nick.rachao.ui.quadras.TelaQuadras
import com.nick.rachao.ui.quadras.QuadrasViewModel

/**
 * REQUISITO: navegação com Navigation 3.
 *
 * - O back stack é uma lista observável de NavKey (rememberNavBackStack). Navegar = add();
 *   voltar = removeLastOrNull().
 * - O NavDisplay mostra sempre a última chave da lista, usando o entryProvider.
 * - rememberViewModelStoreNavEntryDecorator: cada tela tem o seu próprio ViewModel, que é
 *   destruído quando a tela sai da pilha (e sobrevive à rotação).
 */
@Composable
fun RachaoNavegacao(repositorio: RachaoRepositorio) {
    val pilhaDeTelas = rememberNavBackStack(RotaPerfil)
    val voltar: () -> Unit = { if (pilhaDeTelas.size > 1) pilhaDeTelas.removeAt(pilhaDeTelas.lastIndex) }

    NavDisplay(
        backStack = pilhaDeTelas,
        onBack = voltar,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<RotaPerfil> {
                TelaPerfil(
                    viewModel = viewModel { PerfilViewModel(repositorio) },
                    aoContinuar = {
                        // Evita empilhar a tela de quadras duas vezes com toques rápidos
                        if (pilhaDeTelas.lastOrNull() == RotaPerfil) pilhaDeTelas.add(RotaQuadras)
                    }
                )
            }
            entry<RotaQuadras> {
                TelaQuadras(
                    viewModel = viewModel { QuadrasViewModel(repositorio) },
                    aoAbrirQuadra = { id -> pilhaDeTelas.add(RotaDetalhe(id)) },
                    aoEditarPerfil = voltar
                )
            }
            entry<RotaDetalhe> { rota ->
                TelaDetalhe(
                    viewModel = viewModel { DetalheViewModel(rota.quadraId, repositorio) },
                    aoVoltar = voltar,
                    aoAbrirPlacar = { quadraId -> pilhaDeTelas.add(RotaPlacar(quadraId)) }
                )
            }
            entry<RotaPlacar> { rota ->
                TelaPlacar(
                    viewModel = viewModel { PlacarViewModel(rota.quadraId, repositorio) },
                    aoVoltar = voltar
                )
            }
        }
    )
}
