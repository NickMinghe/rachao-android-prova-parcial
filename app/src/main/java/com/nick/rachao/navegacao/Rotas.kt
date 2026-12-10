package com.nick.rachao.navegacao

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Chaves de navegação (Navigation 3). Cada tela é identificada por uma NavKey.
 * São @Serializable para que a pilha de telas (back stack) sobreviva à rotação e
 * à morte do processo — o rememberNavBackStack salva as chaves serializadas.
 *
 * Boa prática: passar o MÍNIMO de dados entre as telas. Detalhe e placar recebem só o
 * id da quadra e buscam o resto no repositório.
 */
@Serializable
data object RotaPerfil : NavKey

@Serializable
data object RotaQuadras : NavKey

@Serializable
data class RotaDetalhe(val quadraId: Int) : NavKey

/** O placar recebe só o id da quadra; os times sorteados ficam salvos no repositório. */
@Serializable
data class RotaPlacar(val quadraId: Int) : NavKey
