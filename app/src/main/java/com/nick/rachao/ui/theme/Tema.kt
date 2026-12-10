package com.nick.rachao.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nick.rachao.R
import com.nick.rachao.model.Lado

/** Paleta "basquete de rua": laranja de bola + azul + branco sobre asfalto escuro. */
object Cores {
    val LaranjaBola = Color(0xFFFF7A1A)
    val LaranjaEscuro = Color(0xFFC2540A)
    val LaranjaSuave = Color(0x33FF7A1A)
    val AzulQuadra = Color(0xFF3D8BFF)
    val AzulEscuro = Color(0xFF1F4FA8)
    val AzulSuave = Color(0x333D8BFF)

    val FundoAsfalto = Color(0xFF101214)
    val Superficie = Color(0xFF1A1D21)
    val SuperficieCard = Color(0xFF23272D)
    val SuperficieAlta = Color(0xFF2D323A)
    val Contorno = Color(0xFF3A4049)

    val TextoPrimario = Color(0xFFF5F5F5)
    val TextoSecundario = Color(0xFFA9B0BA)
    val TextoApagado = Color(0xFF6E7682)

    val LinhaQuadra = Color(0x14FFFFFF)
    val VermelhoFogo = Color(0xFFFF4D4D)
    val AmareloTrofeu = Color(0xFFFFC93C)

    val PlacarFundo = Color(0xFF050607)
    val PlacarBorda = Color(0xFF2A2F36)
    val DigitoLaranja = Color(0xFFFF8A2B)
    val DigitoAzul = Color(0xFF5AA0FF)
}

/** Cor principal de cada time. */
fun Lado.cor(): Color = when (this) {
    Lado.LARANJA -> Cores.LaranjaBola
    Lado.AZUL -> Cores.AzulQuadra
}

/** Cor do texto sobre a cor do time. */
fun Lado.corTexto(): Color = when (this) {
    Lado.LARANJA -> Color.Black
    Lado.AZUL -> Color.White
}

fun Lado.corDigito(): Color = when (this) {
    Lado.LARANJA -> Cores.DigitoLaranja
    Lado.AZUL -> Cores.DigitoAzul
}

/** Fonte digital do placar (res/font/placar_digital.ttf). */
val FontePlacar = FontFamily(Font(R.font.placar_digital))

private val esquema = darkColorScheme(
    primary = Cores.LaranjaBola,
    onPrimary = Color.Black,
    primaryContainer = Cores.LaranjaEscuro,
    onPrimaryContainer = Color.White,
    secondary = Cores.AzulQuadra,
    onSecondary = Color.White,
    secondaryContainer = Cores.AzulEscuro,
    onSecondaryContainer = Color.White,
    tertiary = Cores.AmareloTrofeu,
    error = Cores.VermelhoFogo,
    background = Cores.FundoAsfalto,
    onBackground = Cores.TextoPrimario,
    surface = Cores.Superficie,
    onSurface = Cores.TextoPrimario,
    surfaceVariant = Cores.SuperficieAlta,
    onSurfaceVariant = Cores.TextoSecundario,
    surfaceContainer = Cores.SuperficieCard,
    surfaceContainerHigh = Cores.SuperficieAlta,
    surfaceContainerHighest = Cores.SuperficieAlta,
    inverseSurface = Cores.TextoPrimario,
    inverseOnSurface = Cores.FundoAsfalto,
    outline = Cores.Contorno,
    outlineVariant = Cores.Contorno
)

private val base = Typography()
private val tipografia = base.copy(
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold)
)

/** Estilo dos títulos de seção (laranja, caixa alta, espaçado). */
val EstiloSecao = TextStyle(
    color = Cores.LaranjaBola,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    letterSpacing = 1.6.sp
)

@Composable
fun RachaoTheme(conteudo: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, typography = tipografia, content = conteudo)
}
