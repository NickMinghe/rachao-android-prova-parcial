package com.nick.rachao.model

import kotlinx.serialization.Serializable

/** Qual time (cor) — o nome e a cor exibidos vêm de strings.xml / do tema Compose. */
@Serializable
enum class Lado { LARANJA, AZUL }

/**
 * Time imutável. Somar pontos = time.copy(pontos = time.pontos + n).
 * @Serializable porque os times sorteados viajam dentro da chave de navegação do placar.
 */
@Serializable
data class Time(
    val lado: Lado,
    val jogadores: List<Jogador>,
    val pontos: Int = 0
) {
    val nivelMedio: Double
        get() = if (jogadores.isEmpty()) 0.0 else jogadores.map { it.nivel }.average()
}

/** Uma cesta do histórico do placar. */
@Serializable
data class Cesta(val lado: Lado, val pontos: Int)
