package com.nick.rachao.data

import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Lado
import com.nick.rachao.model.Partida
import com.nick.rachao.model.Posicao
import com.nick.rachao.model.Quadra
import com.nick.rachao.model.TipoQuadra
import com.nick.rachao.model.Time
import kotlinx.serialization.Serializable

/*
 * Modelos da CAMADA DE DADOS: representam exatamente o formato do JSON.
 * O resto do app usa só os modelos de domínio (pacote model), que não conhecem JSON.
 * As funções paraDominio()/paraJson() fazem a conversão entre as duas camadas.
 */

/** Formato do arquivo assets/quadras.json. */
@Serializable
data class CatalogoJson(
    val jogadores: List<JogadorJson>,
    val quadras: List<QuadraJson>
)

/** Campos opcionais têm padrão null: se não vierem no JSON, o Kotlin recebe null. */
@Serializable
data class JogadorJson(
    val id: Int,
    val nome: String,
    val apelido: String? = null,
    val posicao: String,
    val nivel: Int
)

@Serializable
data class QuadraJson(
    val id: Int,
    val nome: String,
    val bairro: String,
    val tipo: String,
    val horario: String,
    val temIluminacao: Boolean? = null,
    val regrasDaCasa: String? = null,
    val rolandoAgora: Boolean = false,
    val vagas: Int,
    /** Ids dos jogadores confirmados (referências para a lista "jogadores"). */
    val confirmados: List<Int> = emptyList(),
    val foto: Int = 1
)

/** Times sorteados de uma quadra: guardamos só os ids dos jogadores. */
@Serializable
data class SorteioJson(
    val idsLaranja: List<Int>,
    val idsAzul: List<Int>
)

/** O que fica salvo no aparelho (SharedPreferences), também em JSON. */
@Serializable
data class DadosUsuarioJson(
    val perfil: JogadorJson? = null,
    val participacoes: Set<Int> = emptySet(),
    val sorteios: Map<Int, SorteioJson> = emptyMap()
)

/* ---------- Conversões JSON <-> domínio ---------- */

/** Texto do JSON -> enum. Valor desconhecido vira null (em vez de exceção). */
private fun textoParaPosicao(texto: String): Posicao? =
    Posicao.entries.firstOrNull { it.name == texto }

private fun textoParaTipo(texto: String): TipoQuadra? =
    TipoQuadra.entries.firstOrNull { it.name == texto }

/** Retorna null se a posição do JSON for inválida — o jogador é ignorado. */
fun JogadorJson.paraDominio(): Jogador? {
    val posicaoValida = textoParaPosicao(posicao) ?: return null
    return Jogador(
        id = id,
        nome = nome,
        apelido = apelido?.takeIf { it.isNotBlank() },
        posicao = posicaoValida,
        nivel = nivel.coerceIn(Jogador.NIVEL_MINIMO, Jogador.NIVEL_MAXIMO)
    )
}

fun Jogador.paraJson(): JogadorJson = JogadorJson(
    id = id,
    nome = nome,
    apelido = apelido,
    posicao = posicao.name,
    nivel = nivel
)

/** Todos os jogadores do catálogo (e o perfil, se existir) indexados por id: busca em O(1). */
fun mapearJogadoresPorId(catalogo: CatalogoJson, perfil: Jogador?): Map<Int, Jogador> {
    val mapa = catalogo.jogadores.mapNotNull { it.paraDominio() }.associateBy { it.id }
    return if (perfil == null) mapa else mapa + (perfil.id to perfil)
}

/**
 * Junta o catálogo (JSON) com os dados do usuário e devolve as quadras indexadas por id.
 * O LinkedHashMap mantém a ordem do JSON e permite buscar uma quadra em O(1).
 * Função pura (sem Android) — testada em RachaoRepositorioTest.
 */
fun montarQuadras(catalogo: CatalogoJson, usuario: DadosUsuarioJson): Map<Int, Quadra> {
    val jogadoresPorId = mapearJogadoresPorId(catalogo, perfil = null)
    val perfil: Jogador? = usuario.perfil?.paraDominio()
    val quadras = LinkedHashMap<Int, Quadra>()
    for (json in catalogo.quadras) {
        val tipo = textoParaTipo(json.tipo) ?: continue // tipo inválido: quadra ignorada
        // jogadoresPorId[id] devolve Jogador? — id inexistente é descartado pelo mapNotNull
        val confirmados = json.confirmados.mapNotNull { id -> jogadoresPorId[id] }
        val comUsuario = if (perfil != null && json.id in usuario.participacoes) {
            confirmados + perfil
        } else {
            confirmados
        }
        quadras[json.id] = Quadra(
            id = json.id,
            nome = json.nome,
            bairro = json.bairro,
            tipo = tipo,
            horario = json.horario,
            temIluminacao = json.temIluminacao,
            regrasDaCasa = json.regrasDaCasa?.takeIf { it.isNotBlank() },
            rolandoAgora = json.rolandoAgora,
            vagas = json.vagas,
            confirmados = comUsuario,
            foto = json.foto
        )
    }
    return quadras
}

/** Monta a partida sorteada de uma quadra a partir dos ids salvos. Null se não houver sorteio. */
fun montarPartida(
    quadraId: Int,
    quadras: Map<Int, Quadra>,
    catalogo: CatalogoJson,
    usuario: DadosUsuarioJson
): Partida? {
    val sorteio = usuario.sorteios[quadraId] ?: return null
    val quadra = quadras[quadraId] ?: return null // busca O(1) no Map
    val jogadores = mapearJogadoresPorId(catalogo, usuario.perfil?.paraDominio())
    return Partida(
        quadraId = quadraId,
        nomeQuadra = quadra.nome,
        laranja = Time(Lado.LARANJA, sorteio.idsLaranja.mapNotNull { jogadores[it] }),
        azul = Time(Lado.AZUL, sorteio.idsAzul.mapNotNull { jogadores[it] })
    )
}
