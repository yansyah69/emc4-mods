package id.yans.emc4mods.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object EmcColors {
    val Background = Color(0xFF07090D)
    val Surface = Color(0xFF10151E)
    val SurfaceElevated = Color(0xFF161D2A)
    val NavBarBg = Color(0xFF0C1017)
    val CardBorder = Color(0xFF1D2636)

    val Cyan = Color(0xFF06B6D4)
    val CyanDim = Color(0xFF0E2A35)
    val Amber = Color(0xFFF59E0B)
    val AmberDim = Color(0xFF2B2110)
    val Teal = Color(0xFF14B8A6)
    val TealDim = Color(0xFF0F2928)
    val Danger = Color(0xFFEF4444)
    val DangerDim = Color(0xFF2B1418)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val EmcDarkScheme = darkColorScheme(
    primary = EmcColors.Cyan,
    onPrimary = Color(0xFF041318),
    secondary = EmcColors.Amber,
    onSecondary = Color(0xFF1C1304),
    tertiary = EmcColors.Teal,
    background = EmcColors.Background,
    onBackground = EmcColors.TextPrimary,
    surface = EmcColors.Surface,
    onSurface = EmcColors.TextPrimary,
    surfaceVariant = EmcColors.SurfaceElevated,
    onSurfaceVariant = EmcColors.TextSecondary,
    outline = EmcColors.CardBorder,
    error = EmcColors.Danger
)

private val EmcCompactTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold,
        color = EmcColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = EmcColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 12.5.sp,
        lineHeight = 16.5.sp,
        fontWeight = FontWeight.Normal,
        color = EmcColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Normal,
        color = EmcColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontSize = 10.5.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = EmcColors.TextSecondary
    )
)

@Composable
fun Emc4ModsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EmcDarkScheme,
        typography = EmcCompactTypography,
        content = content
    )
}
