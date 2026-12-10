package com.nick.rachao.navegacao

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.nick.rachao.data.RachaoRepository
import com.nick.rachao.ui.detalhe.DetalheScreen
import com.nick.rachao.ui.detalhe.DetalheViewModel
import com.nick.rachao.ui.perfil.PerfilScreen
import com.nick.rachao.ui.perfil.PerfilViewModel
import com.nick.rachao.ui.placar.PlacarScreen
import com.nick.rachao.ui.placar.PlacarViewModel
import com.nick.rachao.ui.quadras.QuadrasScreen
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
fun RachaoNavDisplay(repositorio: RachaoRepository) {
    val backStack = rememberNavBackStack(RotaPerfil)
    val voltar: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    NavDisplay(
        backStack = backStack,
        onBack = voltar,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<RotaPerfil> {
                PerfilScreen(
                    viewModel = viewModel { PerfilViewModel(repositorio) },
                    aoContinuar = {
                        // Evita empilhar a tela de quadras duas vezes com toques rápidos
                        if (backStack.lastOrNull() == RotaPerfil) backStack.add(RotaQuadras)
                    }
                )
            }
            entry<RotaQuadras> {
                QuadrasScreen(
                    viewModel = viewModel { QuadrasViewModel(repositorio) },
                    aoAbrirQuadra = { id -> backStack.add(RotaDetalhe(id)) },
                    aoEditarPerfil = voltar
                )
            }
            entry<RotaDetalhe> { rota ->
                DetalheScreen(
                    viewModel = viewModel { DetalheViewModel(rota.quadraId, repositorio) },
                    aoVoltar = voltar,
                    aoAbrirPlacar = { laranja, azul, nomeQuadra ->
                        backStack.add(RotaPlacar(laranja, azul, nomeQuadra))
                    }
                )
            }
            entry<RotaPlacar> { rota ->
                PlacarScreen(
                    viewModel = viewModel { PlacarViewModel(rota.laranja, rota.azul) },
                    nomeQuadra = rota.nomeQuadra,
                    aoVoltar = voltar
                )
            }
        }
    )
}
