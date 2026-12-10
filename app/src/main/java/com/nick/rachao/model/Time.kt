package com.nick.rachao.model

/** Qual time (cor) — o nome e a cor exibidos vêm de strings.xml / do tema Compose. */
enum class Lado { LARANJA, AZUL }

/** Time imutável. Somar pontos = time.copy(pontos = time.pontos + n). */
data class Time(
    val lado: Lado,
    val jogadores: List<Jogador>,
    val pontos: Int = 0
) {
    val nivelMedio: Double
        get() = if (jogadores.isEmpty()) 0.0 else jogadores.map { it.nivel }.average()
}

/** Uma cesta do histórico do placar. */
data class Cesta(val lado: Lado, val pontos: Int)

/** Times sorteados para uma quadra (lidos do repositório pela tela do placar). */
data class Partida(
    val quadraId: Int,
    val nomeQuadra: String,
    val laranja: Time,
    val azul: Time
)
