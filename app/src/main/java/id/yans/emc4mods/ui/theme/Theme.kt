package id.yans.emc4mods.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object EmcColors {
    val Background = Color(0xFF000000)
    val Card = Color(0xFF141519)
    val CardElevated = Color(0xFF1B1D24)
    val Stroke = Color(0xFF23262E)
    val PillOff = Color(0xFF2A2D35)
    val Emerald = Color(0xFF10B981)
    val EmeraldDim = Color(0x2610B981)
    val ActionBlue = Color(0xFF3B82F6)
    val ActionBlueDim = Color(0x263B82F6)
    val Amber = Color(0xFFF59E0B)
    val AmberDim = Color(0x26F59E0B)
    val Danger = Color(0xFFEF4444)
    val DangerDim = Color(0x26EF4444)
    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFF9CA3AF)
    val TextMuted = Color(0xFF6B7280)
}

private val EmcDarkColorScheme = darkColorScheme(
    primary = EmcColors.ActionBlue,
    onPrimary = Color.White,
    secondary = EmcColors.Emerald,
    onSecondary = Color.Black,
    background = EmcColors.Background,
    onBackground = EmcColors.TextPrimary,
    surface = EmcColors.Card,
    onSurface = EmcColors.TextPrimary,
    surfaceVariant = EmcColors.CardElevated,
    onSurfaceVariant = EmcColors.TextSecondary,
    outline = EmcColors.Stroke,
    error = EmcColors.Danger
)

@Composable
fun Emc4ModsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EmcDarkColorScheme,
        content = content
    )
}
