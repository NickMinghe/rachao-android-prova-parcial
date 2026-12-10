package com.nick.rachao.navegacao

import androidx.navigation3.runtime.NavKey
import com.nick.rachao.model.Time
import kotlinx.serialization.Serializable

/**
 * Chaves de navegação (Navigation 3). Cada tela é identificada por uma NavKey.
 * São @Serializable para que a pilha de telas (back stack) sobreviva à rotação e
 * à morte do processo — o rememberNavBackStack salva as chaves serializadas.
 */
@Serializable
data object RotaPerfil : NavKey

@Serializable
data object RotaQuadras : NavKey

@Serializable
data class RotaDetalhe(val quadraId: Int) : NavKey

/** O placar recebe os times sorteados; o nome da quadra é opcional (String?). */
@Serializable
data class RotaPlacar(
    val laranja: Time,
    val azul: Time,
    val nomeQuadra: String? = null
) : NavKey
