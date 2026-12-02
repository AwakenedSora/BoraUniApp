package br.com.borauni.ui.tema

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/*
 * Mesmas cores de src/constants/theme.ts da versão Expo, nos modos claro e escuro.
 * Cada cor do BoraUni foi ligada ao papel equivalente do Material 3:
 *   primary -> primary · text -> onBackground · backgroundElement -> surfaceVariant
 *   textSecondary -> onSurfaceVariant · danger -> error
 */

private val Claro = lightColorScheme(
    primary = Color(0xFF6D28D9),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0F0F3),
    onSurfaceVariant = Color(0xFF60646C),
    secondaryContainer = Color(0xFFF0F0F3),
    outline = Color(0xFFE0E1E6),
    error = Color(0xFFDC2626),
)

private val Escuro = darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = Color(0xFF1E1036),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFF000000),
    surfaceVariant = Color(0xFF212225),
    onSurfaceVariant = Color(0xFFB0B4BA),
    secondaryContainer = Color(0xFF212225),
    outline = Color(0xFF2E3135),
    error = Color(0xFFF87171),
)

/** Espaçamentos (Spacing do theme.ts). */
object Espaco {
    val meio = 2.dp
    val um = 4.dp
    val dois = 8.dp
    val tres = 16.dp
    val quatro = 24.dp
    val cinco = 32.dp
    val seis = 64.dp
}

val LarguraMaximaConteudo = 800.dp

/** Segue o modo claro/escuro do celular, como o "userInterfaceStyle: automatic" do Expo. */
@Composable
fun BoraUniTema(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Escuro else Claro,
        content = content,
    )
}
