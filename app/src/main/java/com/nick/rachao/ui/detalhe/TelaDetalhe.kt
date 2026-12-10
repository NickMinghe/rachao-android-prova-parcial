package com.nick.rachao.ui.detalhe

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nick.rachao.R
import com.nick.rachao.model.Quadra
import com.nick.rachao.ui.componentes.BarraSuperior
import com.nick.rachao.ui.componentes.EstadoCarregando
import com.nick.rachao.ui.componentes.EstadoErro
import com.nick.rachao.ui.componentes.EstadoVazio
import com.nick.rachao.ui.componentes.ItemJogador
import com.nick.rachao.ui.componentes.Selo
import com.nick.rachao.ui.componentes.TituloSecao
import com.nick.rachao.ui.componentes.fotoDaQuadra
import com.nick.rachao.ui.componentes.fundoQuadra
import com.nick.rachao.ui.componentes.rotulo
import com.nick.rachao.ui.theme.Cores

/** TELA 3: detalhes da quadra, entrar/sair do racha e sortear os times. */
@Composable
fun TelaDetalhe(
    viewModel: DetalheViewModel,
    aoVoltar: () -> Unit,
    aoAbrirPlacar: (quadraId: Int) -> Unit
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val msgEntrou = stringResource(R.string.msg_entrou)
    val msgSaiu = stringResource(R.string.msg_saiu)
    val msgFalha = stringResource(R.string.erro_participacao)
    val abrirPlacar by rememberUpdatedState(aoAbrirPlacar)

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                EventoDetalhe.Entrou -> avisos.showSnackbar(msgEntrou)
                EventoDetalhe.Saiu -> avisos.showSnackbar(msgSaiu)
                EventoDetalhe.FalhaAoSalvar -> avisos.showSnackbar(msgFalha)
                is EventoDetalhe.AbrirPlacar -> abrirPlacar(evento.quadraId)
            }
        }
    }

    val sucesso = estado as? EstadoDetalhe.Sucesso
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = Cores.TextoPrimario,
        modifier = Modifier.fundoQuadra(),
        snackbarHost = { SnackbarHost(avisos) },
        topBar = {
            BarraSuperior(
                titulo = stringResource(R.string.detalhe_titulo),
                subtitulo = sucesso?.quadra?.nome,
                aoVoltar = aoVoltar
            )
        },
        bottomBar = {
            if (sucesso != null) {
                BarraDeAcoes(
                    estado = sucesso,
                    aoAlternar = viewModel::alternarParticipacao,
                    aoSortear = viewModel::sortearTimes
                )
            }
        }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (val atual = estado) {
            EstadoDetalhe.Carregando ->
                EstadoCarregando(stringResource(R.string.carregando_quadra), modifier)

            EstadoDetalhe.Erro -> EstadoErro(
                titulo = stringResource(R.string.erro_quadras_titulo),
                mensagem = stringResource(R.string.erro_quadras_mensagem),
                aoTentarDeNovo = viewModel::carregar,
                modifier = modifier
            )

            EstadoDetalhe.NaoEncontrada -> EstadoVazio(
                mensagem = stringResource(R.string.erro_quadra_nao_encontrada),
                textoAcao = stringResource(R.string.cd_voltar),
                aoClicarAcao = aoVoltar,
                modifier = modifier
            )

            is EstadoDetalhe.Sucesso -> ConteudoDetalhe(atual.quadra, modifier)
        }
    }
}

@Composable
private fun ConteudoDetalhe(quadra: Quadra, modifier: Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Cabecalho(quadra) }
        item { Informacoes(quadra) }

        // REQUISITO (opcionais): o bloco só existe se regrasDaCasa != null
        quadra.regrasDaCasa?.let { regras ->
            item { BlocoRegras(regras) }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TituloSecao(stringResource(R.string.confirmados_titulo), Modifier.weight(1f))
                Text(
                    pluralStringResource(R.plurals.jogadores_contagem, quadra.vagas, quadra.confirmados.size, quadra.vagas),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { quadra.confirmados.size.toFloat() / quadra.vagas.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                trackColor = Cores.SuperficieAlta,
                drawStopIndicator = {}
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (quadra.lotada) stringResource(R.string.vagas_lotado)
                else pluralStringResource(R.plurals.vagas_restantes, quadra.vagasRestantes, quadra.vagasRestantes),
                color = if (quadra.lotada) Cores.VermelhoFogo else Cores.TextoSecundario,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (quadra.confirmados.isEmpty()) {
            item { Text(stringResource(R.string.ninguem_confirmado), color = Cores.TextoSecundario) }
        }

        // REQUISITO (lista): confirmados exibidos com items() do LazyColumn
        items(quadra.confirmados, key = { it.id }) { jogador ->
            ItemJogador(jogador, modifier = Modifier.fillMaxWidth().animateItem())
        }
    }
}

@Composable
private fun Cabecalho(quadra: Quadra) {
    Box(Modifier.clip(RoundedCornerShape(20.dp))) {
        Image(
            painter = painterResource(fotoDaQuadra(quadra.foto)),
            contentDescription = stringResource(R.string.cd_foto_quadra),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
        )
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Cores.FundoAsfalto.copy(alpha = 0.9f))))
        )
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Selo(stringResource(quadra.tipo.rotulo()), fundo = Color.Black.copy(alpha = 0.6f))
                if (quadra.rolandoAgora) Selo(stringResource(R.string.selo_rolando), fundo = Cores.VermelhoFogo)
            }
            Spacer(Modifier.height(6.dp))
            Text(quadra.nome, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun Informacoes(quadra: Quadra) {
    // REQUISITO (opcionais): Boolean? com 3 estados -> Sim / Não / Não informado
    val iluminacao = when (quadra.temIluminacao) {
        true -> stringResource(R.string.iluminacao_sim)
        false -> stringResource(R.string.iluminacao_nao)
        null -> stringResource(R.string.iluminacao_nao_informado)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Cores.SuperficieCard, RoundedCornerShape(16.dp))
            .border(1.dp, Cores.Contorno, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        LinhaInfo(R.drawable.ic_local, quadra.bairro)
        LinhaInfo(R.drawable.ic_relogio, quadra.horario)
        LinhaInfo(R.drawable.ic_lampada, stringResource(R.string.iluminacao_formato, iluminacao))
        LinhaInfo(R.drawable.ic_teto, stringResource(quadra.tipo.rotulo()))
    }
}

@Composable
private fun LinhaInfo(icone: Int, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icone), null, Modifier.size(20.dp), tint = Cores.LaranjaBola)
        Spacer(Modifier.width(10.dp))
        Text(texto)
    }
}

@Composable
private fun BlocoRegras(regras: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Cores.LaranjaSuave, RoundedCornerShape(16.dp))
            .border(1.dp, Cores.LaranjaEscuro, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_regras), null, Modifier.size(20.dp), tint = Cores.LaranjaBola)
            Spacer(Modifier.width(8.dp))
            TituloSecao(stringResource(R.string.regras_titulo))
        }
        Spacer(Modifier.height(6.dp))
        Text(regras)
    }
}

@Composable
private fun BarraDeAcoes(
    estado: EstadoDetalhe.Sucesso,
    aoAlternar: () -> Unit,
    aoSortear: () -> Unit
) {
    Surface(color = Cores.Superficie, tonalElevation = 3.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (estado.podeSortear) {
                OutlinedButton(
                    onClick = aoSortear,
                    enabled = !estado.salvando,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Cores.LaranjaBola),
                    border = BorderStroke(1.dp, Cores.LaranjaBola),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_sortear), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.botao_sortear))
                }
            } else {
                Text(
                    pluralStringResource(
                        R.plurals.faltam_para_sortear, estado.faltamParaSortear, estado.faltamParaSortear
                    ),
                    color = Cores.TextoSecundario,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            val (texto, fundo, corTexto) = when {
                estado.usuarioNoRacha -> Triple(R.string.botao_sair, Cores.SuperficieAlta, Cores.TextoPrimario)
                estado.quadra.lotada -> Triple(R.string.botao_lotado, Cores.SuperficieAlta, Cores.TextoApagado)
                else -> Triple(R.string.botao_entrar, Cores.LaranjaBola, Color.Black)
            }
            Button(
                onClick = aoAlternar,
                enabled = !estado.salvando && estado.perfil != null &&
                    (estado.usuarioNoRacha || !estado.quadra.lotada),
                colors = ButtonDefaults.buttonColors(containerColor = fundo, contentColor = corTexto),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (estado.salvando) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp), color = corTexto)
                } else {
                    Text(stringResource(texto), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
