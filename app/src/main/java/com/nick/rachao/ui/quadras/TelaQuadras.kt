package com.nick.rachao.ui.quadras

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nick.rachao.R
import com.nick.rachao.model.Quadra
import com.nick.rachao.model.TipoQuadra
import com.nick.rachao.ui.componentes.BarraSuperior
import com.nick.rachao.ui.componentes.EstadoCarregando
import com.nick.rachao.ui.componentes.EstadoErro
import com.nick.rachao.ui.componentes.EstadoVazio
import com.nick.rachao.ui.componentes.Selo
import com.nick.rachao.ui.componentes.fotoDaQuadra
import com.nick.rachao.ui.componentes.fundoQuadra
import com.nick.rachao.ui.componentes.rotulo
import com.nick.rachao.ui.theme.Cores

/** TELA 2: lista de quadras com filtro, puxar-para-atualizar e todos os estados da carga. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaQuadras(
    viewModel: QuadrasViewModel,
    aoAbrirQuadra: (Int) -> Unit,
    aoEditarPerfil: () -> Unit
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val mensagemFalha = stringResource(R.string.erro_atualizar)
    var menuAberto by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(estado.erroAoAtualizar) {
        if (estado.erroAoAtualizar) {
            avisos.showSnackbar(mensagemFalha)
            viewModel.erroDeAtualizacaoExibido()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = Cores.TextoPrimario,
        modifier = Modifier.fundoQuadra(),
        snackbarHost = { SnackbarHost(avisos) },
        topBar = {
            BarraSuperior(
                titulo = stringResource(R.string.quadras_titulo),
                aoVoltar = aoEditarPerfil,
                acoes = {
                    IconButton(onClick = { menuAberto = true }) {
                        Icon(painterResource(R.drawable.ic_mais), stringResource(R.string.cd_menu))
                    }
                    DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_editar_perfil)) },
                            onClick = { menuAberto = false; aoEditarPerfil() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_recarregar)) },
                            onClick = { menuAberto = false; viewModel.recarregar() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_simular_falha)) },
                            trailingIcon = { Checkbox(checked = estado.simularFalha, onCheckedChange = null) },
                            onClick = { viewModel.alterarSimulacaoDeFalha(!estado.simularFalha) }
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Cabecalho(estado)
            Filtros(estado.filtro, viewModel::filtrar)

            PullToRefreshBox(
                isRefreshing = estado.atualizando,
                onRefresh = viewModel::atualizar,
                modifier = Modifier.fillMaxSize()
            ) {
                when (val conteudo = estado.conteudo) {
                    ConteudoQuadras.Carregando ->
                        EstadoCarregando(stringResource(R.string.carregando_quadras))

                    ConteudoQuadras.Erro -> EstadoErro(
                        titulo = stringResource(R.string.erro_quadras_titulo),
                        mensagem = stringResource(R.string.erro_quadras_mensagem),
                        aoTentarDeNovo = viewModel::carregar
                    )

                    ConteudoQuadras.Vazio -> EstadoVazio(
                        mensagem = stringResource(R.string.lista_vazia),
                        textoAcao = stringResource(R.string.ver_todas),
                        aoClicarAcao = { viewModel.filtrar(null) }
                    )

                    is ConteudoQuadras.Sucesso -> ListaQuadras(conteudo, aoAbrirQuadra)
                }
            }
        }
    }
}

@Composable
private fun Cabecalho(estado: EstadoQuadras) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        // REQUISITO (opcionais): perfil é Jogador? e apelido é String? -> ?. e ?:
        val nome = estado.perfil?.nomeDeQuadra
        Text(
            text = if (nome != null) stringResource(R.string.saudacao, nome)
            else stringResource(R.string.saudacao_sem_nome),
            style = MaterialTheme.typography.headlineSmall
        )
        Text(stringResource(R.string.quadras_pergunta), color = Cores.TextoSecundario)
        val sucesso = estado.conteudo as? ConteudoQuadras.Sucesso
        if (sucesso != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (sucesso.rolandoAgora == 0) stringResource(R.string.nenhum_racha_rolando)
                else pluralStringResource(R.plurals.rachas_rolando, sucesso.rolandoAgora, sucesso.rolandoAgora),
                color = Cores.VermelhoFogo,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** REQUISITO (lista): LazyRow com os chips de filtro. */
@Composable
private fun Filtros(selecionado: TipoQuadra?, aoFiltrar: (TipoQuadra?) -> Unit) {
    val opcoes: List<Pair<TipoQuadra?, Int>> = listOf(
        null to R.string.filtro_todas,
        TipoQuadra.COBERTA to R.string.filtro_cobertas,
        TipoQuadra.AO_AR_LIVRE to R.string.filtro_ar_livre
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(opcoes, key = { it.second }) { (tipo, texto) ->
            FilterChip(
                selected = selecionado == tipo,
                onClick = { aoFiltrar(tipo) },
                label = { Text(stringResource(texto)) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Cores.LaranjaBola,
                    selectedLabelColor = Color.Black,
                    selectedLeadingIconColor = Color.Black
                )
            )
        }
    }
}

/** REQUISITO (lista): LazyColumn com os cards das quadras. */
@Composable
private fun ListaQuadras(conteudo: ConteudoQuadras.Sucesso, aoAbrirQuadra: (Int) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(conteudo.quadras, key = { it.id }) { quadra ->
            CartaoQuadra(quadra, aoClicar = { aoAbrirQuadra(quadra.id) })
        }
    }
}

@Composable
private fun CartaoQuadra(quadra: Quadra, aoClicar: () -> Unit) {
    Card(
        onClick = aoClicar,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Cores.SuperficieCard),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box {
            Image(
                painter = painterResource(fotoDaQuadra(quadra.foto)),
                contentDescription = stringResource(R.string.cd_foto_quadra),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 7f)
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Cores.SuperficieCard)))
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                Selo(stringResource(quadra.tipo.rotulo()), fundo = Color.Black.copy(alpha = 0.6f))
                if (quadra.rolandoAgora) {
                    Selo(stringResource(R.string.selo_rolando), fundo = Cores.VermelhoFogo)
                }
                if (quadra.usuarioConfirmado) {
                    Selo(stringResource(R.string.selo_voce_vai), fundo = Cores.LaranjaBola, corTexto = Color.Black)
                }
            }
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Text(
                quadra.nome,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_local), null, Modifier.size(16.dp), tint = Cores.TextoSecundario)
                Spacer(Modifier.width(4.dp))
                Text(quadra.bairro, color = Cores.TextoSecundario, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(12.dp))
                Icon(painterResource(R.drawable.ic_relogio), null, Modifier.size(16.dp), tint = Cores.TextoSecundario)
                Spacer(Modifier.width(4.dp))
                Text(
                    quadra.horario,
                    color = Cores.TextoSecundario,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { quadra.confirmados.size.toFloat() / quadra.vagas.coerceAtLeast(1) },
                    modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50)),
                    trackColor = Cores.SuperficieAlta,
                    drawStopIndicator = {}
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    pluralStringResource(R.plurals.jogadores_contagem, quadra.vagas, quadra.confirmados.size, quadra.vagas),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
