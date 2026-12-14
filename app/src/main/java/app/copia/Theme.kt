package app.copia

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Terracotta = Color(0xFFB4451F)
val TerracottaSoft = Color(0xFFE0784B)
val Gold = Color(0xFFB08428)

private val LightScheme = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6E3D8),
    onPrimaryContainer = Color(0xFF8E3517),
    secondary = Color(0xFF5C6E5F),
    onSecondary = Color.White,
    background = Color(0xFFFAF6EE),
    onBackground = Color(0xFF1B1613),
    surface = Color(0xFFFFFCF7),
    onSurface = Color(0xFF1B1613),
    surfaceVariant = Color(0xFFF3EDE2),
    onSurfaceVariant = Color(0xFF4A423B),
    outline = Color(0xFFE6DDCE),
    outlineVariant = Color(0xFFD8CCB9),
    error = Color(0xFFB3261E),
)

private val DarkScheme = darkColorScheme(
    primary = TerracottaSoft,
    onPrimary = Color(0xFF2A1309),
    primaryContainer = Color(0xFF33231B),
    onPrimaryContainer = Color(0xFFF0926A),
    secondary = Color(0xFF93A797),
    onSecondary = Color(0xFF141210),
    background = Color(0xFF141210),
    onBackground = Color(0xFFF2EBE0),
    surface = Color(0xFF1F1C19),
    onSurface = Color(0xFFF2EBE0),
    surfaceVariant = Color(0xFF1C1917),
    onSurfaceVariant = Color(0xFFD6CCC0),
    outline = Color(0xFF302B26),
    outlineVariant = Color(0xFF403A33),
    error = Color(0xFFF2B8B5),
)

@Composable
fun AlboTheme(useDark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (useDark) DarkScheme else LightScheme,
        content = content,
    )
}
