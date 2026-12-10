package com.nick.rachao.model

/** Tipo da quadra, usado nos chips de filtro da tela de quadras. */
@kotlinx.serialization.Serializable
enum class TipoQuadra { COBERTA, AO_AR_LIVRE }

/**
 * Quadra já "montada" para a interface (com a lista de jogadores confirmados).
 * REQUISITO (opcionais):
 *  - temIluminacao: Boolean? -> null = "Não informado"
 *  - regrasDaCasa: String?   -> null = o bloco "Regras da casa" não aparece
 */
data class Quadra(
    val id: Int,
    val nome: String,
    val bairro: String,
    val tipo: TipoQuadra,
    val horario: String,
    val temIluminacao: Boolean?,
    val regrasDaCasa: String?,
    val rolandoAgora: Boolean,
    val vagas: Int,
    val confirmados: List<Jogador>,
    val foto: Int
) {
    val vagasRestantes: Int get() = (vagas - confirmados.size).coerceAtLeast(0)
    val lotada: Boolean get() = confirmados.size >= vagas
    val usuarioConfirmado: Boolean get() = confirmados.any { it.id == Jogador.ID_USUARIO }
}
