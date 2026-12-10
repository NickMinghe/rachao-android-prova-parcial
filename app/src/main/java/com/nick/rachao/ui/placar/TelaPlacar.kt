package com.nick.rachao.ui.placar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nick.rachao.R
import com.nick.rachao.model.Lado
import com.nick.rachao.model.Time
import com.nick.rachao.ui.componentes.BarraSuperior
import com.nick.rachao.ui.componentes.EstadoCarregando
import com.nick.rachao.ui.componentes.EstadoErro
import com.nick.rachao.ui.componentes.EstadoVazio
import com.nick.rachao.ui.componentes.ItemJogador
import com.nick.rachao.ui.componentes.TituloSecao
import com.nick.rachao.ui.componentes.fundoQuadra
import com.nick.rachao.ui.theme.Cores
import com.nick.rachao.ui.theme.FontePlacar
import com.nick.rachao.ui.theme.cor
import com.nick.rachao.ui.theme.corDigito
import com.nick.rachao.ui.theme.corTexto
import java.util.Locale

private const val MAX_HISTORICO = 8

@Composable
private fun Lado.nome(): String = stringResource(
    if (this == Lado.LARANJA) R.string.time_laranja else R.string.time_azul
)

/** TELA 4: placar ao vivo, jogo até 21. */
@Composable
fun TelaPlacar(viewModel: PlacarViewModel, aoVoltar: () -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // REQUISITO (opcionais): o nome da quadra só existe depois que a partida carregou
    val placar: Placar? = (estado as? EstadoPlacar.EmAndamento)?.placar

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = Cores.TextoPrimario,
        modifier = Modifier.fundoQuadra(),
        topBar = {
            BarraSuperior(
                titulo = stringResource(R.string.placar_titulo),
                subtitulo = placar?.nomeQuadra,
                aoVoltar = aoVoltar
            )
        }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (estado) {
            EstadoPlacar.Carregando ->
                EstadoCarregando(stringResource(R.string.carregando_placar), modifier)

            EstadoPlacar.Erro -> EstadoErro(
                titulo = stringResource(R.string.erro_quadras_titulo),
                mensagem = stringResource(R.string.erro_placar_mensagem),
                aoTentarDeNovo = viewModel::carregar,
                modifier = modifier
            )

            EstadoPlacar.SemSorteio -> EstadoVazio(
                mensagem = stringResource(R.string.placar_sem_sorteio),
                textoAcao = stringResource(R.string.botao_voltar_quadra),
                aoClicarAcao = aoVoltar,
                modifier = modifier
            )

            is EstadoPlacar.EmAndamento -> placar?.let {
                ConteudoPlacar(it, viewModel, aoVoltar, modifier)
            }
        }
    }
}

@Composable
private fun ConteudoPlacar(
    placar: Placar,
    viewModel: PlacarViewModel,
    aoVoltar: () -> Unit,
    modifier: Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { PainelPlacar(placar) }

        item {
            // Banner de vitória: aparece só quando há vencedor (?.let)
            AnimatedVisibility(visible = placar.vencedor != null) {
                placar.vencedor?.let { vencedor -> FaixaVencedor(vencedor, viewModel::novaPartida, aoVoltar) }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Lado.entries.forEach { lado ->
                    BotoesPontos(
                        lado = lado,
                        habilitado = placar.emJogo,
                        podeDesfazer = placar.emJogo && placar.temCesta(lado),
                        aoMarcar = { pontos -> viewModel.marcarCesta(lado, pontos) },
                        aoDesfazer = { viewModel.desfazer(lado) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item { Historico(placar) }

        item { TituloSecao(stringResource(R.string.elenco_titulo), Modifier.padding(top = 8.dp)) }
        Lado.entries.forEach { lado ->
            val time = placar.time(lado)
            item(key = "titulo_$lado") {
                Text(
                    "${lado.nome()} · " + stringResource(R.string.placar_nivel_medio, time.nivelMedio),
                    color = lado.cor(),
                    fontWeight = FontWeight.Bold
                )
            }
            items(time.jogadores, key = { "${lado}_${it.id}" }) { jogador ->
                ItemJogador(jogador, cor = lado.cor(), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PainelPlacar(placar: Placar) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .background(Cores.PlacarFundo, RoundedCornerShape(24.dp))
            .border(2.dp, Cores.PlacarBorda, RoundedCornerShape(24.dp))
            .padding(vertical = 18.dp, horizontal = 12.dp)
    ) {
        Text(
            stringResource(R.string.placar_meta, PlacarViewModel.PONTOS_PARA_VENCER),
            color = Cores.TextoSecundario,
            style = MaterialTheme.typography.labelLarge
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Digitos(placar.laranja, Modifier.weight(1f))
            Text(stringResource(R.string.placar_versus), color = Cores.TextoApagado, fontSize = 32.sp)
            Digitos(placar.azul, Modifier.weight(1f))
        }
    }
}

/** Pontos de um time com "pulso" a cada mudança. */
@Composable
private fun Digitos(time: Time, modifier: Modifier) {
    val escala = remember { Animatable(1f) }
    LaunchedEffect(time.pontos) {
        if (time.pontos > 0) {
            escala.snapTo(1.18f)
            escala.animateTo(1f, tween(250))
        }
    }
    val cor = time.lado.corDigito()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(time.lado.nome(), color = time.lado.cor(), fontWeight = FontWeight.Bold)
        Text(
            text = String.format(Locale.ROOT, "%02d", time.pontos),
            style = TextStyle(
                fontFamily = FontePlacar,
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
                color = cor,
                shadow = Shadow(color = cor, blurRadius = 24f)
            ),
            modifier = Modifier.scale(escala.value)
        )
    }
}

/** Componente reutilizável: o mesmo bloco de botões é usado pelos dois times. */
@Composable
private fun BotoesPontos(
    lado: Lado,
    habilitado: Boolean,
    podeDesfazer: Boolean,
    aoMarcar: (Int) -> Unit,
    aoDesfazer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(lado.nome(), color = lado.cor(), fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1, 2, 3).forEach { pontos ->
                Button(
                    onClick = { aoMarcar(pontos) },
                    enabled = habilitado,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = lado.cor(),
                        contentColor = lado.corTexto(),
                        disabledContainerColor = lado.cor().copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Text("+$pontos", fontFamily = FontePlacar, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        OutlinedIconButton(
            onClick = aoDesfazer,
            enabled = podeDesfazer,
            modifier = Modifier.fillMaxWidth().height(40.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(painterResource(R.drawable.ic_desfazer), stringResource(R.string.cd_desfazer), Modifier.size(20.dp))
        }
    }
}

@Composable
private fun FaixaVencedor(vencedor: Time, aoNovaPartida: () -> Unit, aoVoltar: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .background(Cores.AmareloTrofeu.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
            .border(2.dp, Cores.AmareloTrofeu, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Text(
            stringResource(R.string.vencedor, vencedor.lado.nome()),
            style = MaterialTheme.typography.headlineSmall,
            color = Cores.AmareloTrofeu,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = aoVoltar) { Text(stringResource(R.string.botao_voltar_quadra)) }
            Button(onClick = aoNovaPartida) { Text(stringResource(R.string.botao_nova_partida)) }
        }
    }
}

@Composable
private fun Historico(placar: Placar) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Cores.SuperficieCard, RoundedCornerShape(16.dp))
            .border(1.dp, Cores.Contorno, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        TituloSecao(stringResource(R.string.historico_titulo))
        Spacer(Modifier.height(6.dp))
        if (placar.historico.isEmpty()) {
            Text(stringResource(R.string.historico_vazio), color = Cores.TextoSecundario)
        } else {
            // Últimas cestas, mais recente primeiro, cada linha na cor do time
            placar.historico.takeLast(MAX_HISTORICO).asReversed().forEach { cesta ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(
                        Modifier
                            .size(8.dp)
                            .background(cesta.lado.cor(), RoundedCornerShape(50))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.historico_item, cesta.pontos, cesta.lado.nome()),
                        color = cesta.lado.cor()
                    )
                }
            }
        }
    }
}
