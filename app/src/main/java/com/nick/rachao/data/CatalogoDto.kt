package com.nick.rachao.data

import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Quadra
import com.nick.rachao.model.TipoQuadra
import kotlinx.serialization.Serializable

/**
 * Formato do arquivo assets/quadras.json, desserializado com kotlinx.serialization.
 * Campos opcionais têm valor padrão null: se não vierem no JSON (ou vierem como null),
 * o Kotlin recebe null em vez de quebrar.
 */
@Serializable
data class CatalogoDto(
    val jogadores: List<Jogador>,
    val quadras: List<QuadraDto>
)

@Serializable
data class QuadraDto(
    val id: Int,
    val nome: String,
    val bairro: String,
    val tipo: TipoQuadra,
    val horario: String,
    val temIluminacao: Boolean? = null,
    val regrasDaCasa: String? = null,
    val rolandoAgora: Boolean = false,
    val vagas: Int,
    /** Ids dos jogadores confirmados (referências para a lista "jogadores"). */
    val confirmados: List<Int> = emptyList(),
    val foto: Int = 1
)

/** Perfil + quadras em que o usuário entrou: o que fica salvo no aparelho (também em JSON). */
@Serializable
data class DadosUsuario(
    val perfil: Jogador? = null,
    val participacoes: Set<Int> = emptySet()
)

/**
 * Junta o catálogo (JSON) com os dados do usuário, gerando as quadras exibidas.
 * Função pura (sem Android) — testada em RachaoRepositoryTest.
 */
fun montarQuadras(catalogo: CatalogoDto, usuario: DadosUsuario): List<Quadra> {
    val porId = catalogo.jogadores.associateBy { it.id }
    return catalogo.quadras.map { dto ->
        // mapNotNull + porId[id]: um id inexistente no JSON é ignorado em vez de dar crash
        val elenco = dto.confirmados.mapNotNull { id -> porId[id] }
        val perfil = usuario.perfil
        val comUsuario = if (perfil != null && dto.id in usuario.participacoes) {
            elenco + perfil
        } else {
            elenco
        }
        Quadra(
            id = dto.id,
            nome = dto.nome,
            bairro = dto.bairro,
            tipo = dto.tipo,
            horario = dto.horario,
            temIluminacao = dto.temIluminacao,
            regrasDaCasa = dto.regrasDaCasa?.takeIf { it.isNotBlank() },
            rolandoAgora = dto.rolandoAgora,
            vagas = dto.vagas,
            confirmados = comUsuario,
            foto = dto.foto
        )
    }
}
