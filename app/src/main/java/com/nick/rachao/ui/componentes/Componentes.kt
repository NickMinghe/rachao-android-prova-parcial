package com.nick.rachao.ui.componentes

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nick.rachao.R
import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Posicao
import com.nick.rachao.model.TipoQuadra
import com.nick.rachao.ui.theme.Cores
import com.nick.rachao.ui.theme.EstiloSecao

/* ---------- Textos e imagens dos modelos ---------- */

@StringRes
fun Posicao.rotulo(): Int = when (this) {
    Posicao.ARMADOR -> R.string.posicao_armador
    Posicao.ALA -> R.string.posicao_ala
    Posicao.PIVO -> R.string.posicao_pivo
}

@StringRes
fun TipoQuadra.rotulo(): Int = when (this) {
    TipoQuadra.COBERTA -> R.string.tipo_coberta
    TipoQuadra.AO_AR_LIVRE -> R.string.tipo_ar_livre
}

/** Ilustração de cada quadra (o JSON guarda só o número da foto). */
@DrawableRes
fun fotoDaQuadra(foto: Int): Int = when (foto) {
    2 -> R.drawable.ilustra_quadra_2
    3 -> R.drawable.ilustra_quadra_3
    4 -> R.drawable.ilustra_quadra_4
    5 -> R.drawable.ilustra_quadra_5
    6 -> R.drawable.ilustra_quadra_6
    else -> R.drawable.ilustra_quadra_1
}

/* ---------- Fundo ---------- */

/** Fundo das telas: asfalto escuro em degradê + linhas de quadra bem sutis. */
fun Modifier.fundoQuadra(): Modifier = this
    .background(Brush.verticalGradient(listOf(Cores.Superficie, Cores.FundoAsfalto)))
    .drawBehind {
        val traco = Stroke(width = 2.dp.toPx())
        val cor = Cores.LinhaQuadra
        val centro = Offset(size.width / 2, size.height / 2)
        val margem = 24.dp.toPx()
        drawRect(cor, Offset(margem, margem), Size(size.width - 2 * margem, size.height - 2 * margem), style = traco)
        drawLine(cor, Offset(margem, centro.y), Offset(size.width - margem, centro.y), strokeWidth = traco.width)
        drawCircle(cor, radius = size.width * 0.18f, center = centro, style = traco)
        val garrafao = size.width * 0.34f
        drawRect(cor, Offset(centro.x - garrafao / 2, margem), Size(garrafao, size.height * 0.2f), style = traco)
        drawRect(
            cor,
            Offset(centro.x - garrafao / 2, size.height - margem - size.height * 0.2f),
            Size(garrafao, size.height * 0.2f),
            style = traco
        )
    }

/* ---------- Barra superior ---------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    titulo: String,
    subtitulo: String? = null,
    aoVoltar: (() -> Unit)? = null,
    acoes: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Column {
                Text(titulo, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // REQUISITO (opcionais): subtítulo só aparece se existir
                subtitulo?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Cores.TextoSecundario,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            if (aoVoltar != null) {
                IconButton(onClick = aoVoltar) {
                    Icon(painterResource(R.drawable.ic_voltar), stringResource(R.string.cd_voltar))
                }
            }
        },
        actions = acoes,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Cores.Superficie,
            titleContentColor = Cores.TextoPrimario,
            navigationIconContentColor = Cores.TextoPrimario,
            actionIconContentColor = Cores.TextoPrimario
        )
    )
}

/* ---------- Pequenos componentes ---------- */

@Composable
fun TituloSecao(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto.uppercase(),
        style = EstiloSecao,
        modifier = modifier.semantics { heading() }
    )
}

@Composable
fun Selo(texto: String, fundo: Color, modifier: Modifier = Modifier, corTexto: Color = Color.White) {
    Text(
        text = texto,
        color = corTexto,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .background(fundo, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

@Composable
fun AvatarJogador(jogador: Jogador, cor: Color = Cores.LaranjaBola, tamanho: Int = 44) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(tamanho.dp)
            .background(cor.copy(alpha = 0.2f), CircleShape)
            .border(2.dp, cor, CircleShape)
    ) {
        Text(jogador.inicial, color = cor, fontWeight = FontWeight.Bold)
    }
}

/** Linha de um jogador (usada nos confirmados e nos elencos do placar). */
@Composable
fun ItemJogador(jogador: Jogador, modifier: Modifier = Modifier, cor: Color = Cores.LaranjaBola) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(Cores.SuperficieCard, RoundedCornerShape(16.dp))
            .border(1.dp, Cores.Contorno, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        AvatarJogador(jogador, cor)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    jogador.nome,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                // REQUISITO (opcionais): apelido só aparece se existir
                jogador.apelido?.let { apelido ->
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.apelido_formato, apelido),
                        color = Cores.TextoSecundario,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                stringResource(R.string.jogador_detalhe, stringResource(jogador.posicao.rotulo()), jogador.nivel),
                style = MaterialTheme.typography.bodySmall,
                color = Cores.TextoSecundario
            )
        }
        if (jogador.id == Jogador.ID_USUARIO) {
            Spacer(Modifier.width(8.dp))
            Selo(stringResource(R.string.selo_voce), fundo = Cores.LaranjaBola, corTexto = Color.Black)
        }
    }
}

/* ---------- Estados das operações assíncronas ---------- */

/** Estado "carregando": indicador de progresso + mensagem. */
@Composable
fun EstadoCarregando(mensagem: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(mensagem, color = Cores.TextoSecundario, textAlign = TextAlign.Center)
    }
}

/** Estado "erro": mensagem amigável + botão para tentar de novo. */
@Composable
fun EstadoErro(
    titulo: String,
    mensagem: String,
    aoTentarDeNovo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("⚠️", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(12.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(mensagem, color = Cores.TextoSecundario, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = aoTentarDeNovo) { Text(stringResource(R.string.tentar_de_novo)) }
    }
}

/** Estado "vazio": nada para mostrar, com uma ação opcional. */
@Composable
fun EstadoVazio(
    mensagem: String,
    modifier: Modifier = Modifier,
    textoAcao: String? = null,
    aoClicarAcao: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painterResource(R.drawable.ic_bola),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(mensagem, color = Cores.TextoSecundario, textAlign = TextAlign.Center)
        if (textoAcao != null && aoClicarAcao != null) {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = aoClicarAcao) { Text(textoAcao) }
        }
    }
}
