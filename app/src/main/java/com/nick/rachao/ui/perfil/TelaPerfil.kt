package com.nick.rachao.ui.perfil

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nick.rachao.R
import com.nick.rachao.model.Jogador
import com.nick.rachao.model.Posicao
import com.nick.rachao.ui.componentes.EstadoCarregando
import com.nick.rachao.ui.componentes.TituloSecao
import com.nick.rachao.ui.componentes.fundoQuadra
import com.nick.rachao.ui.componentes.rotulo
import com.nick.rachao.ui.theme.Cores

/** TELA 1: o jogador monta (ou edita) o perfil e vai para a lista de quadras. */
@Composable
fun TelaPerfil(viewModel: PerfilViewModel, aoContinuar: () -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val mensagemErro = stringResource(R.string.erro_salvar_perfil)
    var giroBola by remember { mutableFloatStateOf(0f) }
    val rotacao by animateFloatAsState(giroBola, tween(500), label = "giroBola")

    // Evento único "perfil salvo" -> navega para as quadras
    LaunchedEffect(viewModel) {
        viewModel.perfilSalvo.collect {
            giroBola += 360f
            aoContinuar()
        }
    }
    // Feedback do estado de erro ao salvar
    LaunchedEffect(estado.erroAoSalvar) {
        if (estado.erroAoSalvar) {
            avisos.showSnackbar(mensagemErro)
            viewModel.erroExibido()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = Cores.TextoPrimario,
        snackbarHost = { SnackbarHost(avisos) },
        modifier = Modifier.fundoQuadra()
    ) { padding ->
        if (estado.carregando) {
            EstadoCarregando(stringResource(R.string.carregando_perfil), Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painterResource(R.drawable.ic_bola),
                contentDescription = stringResource(R.string.cd_logo),
                tint = Color.Unspecified,
                modifier = Modifier.size(84.dp).rotate(rotacao)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = Cores.LaranjaBola
            )
            Text(
                stringResource(
                    if (estado.perfilExistente) R.string.perfil_bem_vindo_de_volta else R.string.perfil_slogan
                ),
                color = Cores.TextoSecundario
            )
            Spacer(Modifier.height(24.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Cores.SuperficieCard),
                border = CardDefaults.outlinedCardBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        stringResource(R.string.perfil_cartao_titulo),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = estado.nome,
                        onValueChange = viewModel::alterarNome,
                        label = { Text(stringResource(R.string.perfil_nome_hint)) },
                        isError = estado.erroNome,
                        supportingText = if (estado.erroNome) {
                            { Text(stringResource(R.string.erro_nome_vazio)) }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = estado.apelido,
                        onValueChange = viewModel::alterarApelido,
                        label = { Text(stringResource(R.string.perfil_apelido_hint)) },
                        supportingText = { Text(stringResource(R.string.perfil_apelido_ajuda)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(16.dp))
                    TituloSecao(stringResource(R.string.perfil_posicao))
                    Row(Modifier.selectableGroup().fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Posicao.entries.forEach { posicao ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.selectable(
                                    selected = estado.posicao == posicao,
                                    onClick = { viewModel.alterarPosicao(posicao) },
                                    role = Role.RadioButton
                                )
                            ) {
                                RadioButton(selected = estado.posicao == posicao, onClick = null)
                                Text(stringResource(posicao.rotulo()), Modifier.padding(start = 4.dp, end = 8.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    TituloSecao(stringResource(R.string.perfil_nivel))
                    Spacer(Modifier.height(4.dp))
                    SeletorNivel(nivel = estado.nivel, aoMudar = viewModel::alterarNivel)
                    val descricoes = stringArrayResource(R.array.niveis_descricao)
                    Text(
                        stringResource(
                            R.string.perfil_nivel_descricao,
                            estado.nivel,
                            descricoes.getOrElse(estado.nivel - 1) { "" }
                        ),
                        color = Cores.TextoSecundario
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = viewModel::salvar,
                enabled = !estado.salvando,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (estado.salvando) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = Cores.TextoPrimario,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(stringResource(R.string.perfil_botao), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Cinco "bolas" clicáveis para escolher o nível de 1 a 5. */
@Composable
private fun SeletorNivel(nivel: Int, aoMudar: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (Jogador.NIVEL_MINIMO..Jogador.NIVEL_MAXIMO).forEach { valor ->
            val ativo = valor <= nivel
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .selectable(
                        selected = valor == nivel,
                        onClick = { aoMudar(valor) },
                        role = Role.RadioButton
                    )
            ) {
                Icon(
                    painterResource(R.drawable.ic_bola),
                    contentDescription = stringResource(R.string.cd_nivel, valor),
                    tint = if (ativo) Color.Unspecified else Cores.SuperficieAlta,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

