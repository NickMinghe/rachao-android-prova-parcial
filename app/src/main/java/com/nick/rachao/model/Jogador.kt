package com.nick.rachao.model

import kotlinx.serialization.Serializable

/** Posição do jogador em quadra. */
@Serializable
enum class Posicao { ARMADOR, ALA, PIVO }

/**
 * Jogador (imutável). @Serializable: é salvo como JSON (perfil) e lido do JSON das quadras.
 * REQUISITO (opcionais): apelido é String? — quando não existe, fica null.
 */
@Serializable
data class Jogador(
    val id: Int,
    val nome: String,
    val apelido: String? = null,
    val posicao: Posicao,
    val nivel: Int
) {
    /** Nome exibido na quadra: apelido se existir, senão o nome (operador Elvis ?:). */
    val nomeDeQuadra: String get() = apelido ?: nome

    /** Inicial para o avatar; "?" se o nome estiver vazio (firstOrNull devolve Char?). */
    val inicial: String get() = nome.firstOrNull()?.uppercase() ?: "?"

    companion object {
        /** Id reservado para o usuário do app (os jogadores do JSON usam ids a partir de 1). */
        const val ID_USUARIO = 0
        const val NIVEL_MINIMO = 1
        const val NIVEL_MAXIMO = 5
    }
}
