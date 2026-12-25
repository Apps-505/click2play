package com.leclaude.click2play.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R

// Fond teinté de bleu-violet, cartes blanches, bleu-violet du logo pour les commandes, orange pour l'action principale.
internal val LightColors = lightColorScheme(
    primary = Color(0xFF3949AB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE1FA),
    onPrimaryContainer = Color(0xFF1A237E),
    secondary = Color(0xFF8E24AA),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE1FA),
    onSecondaryContainer = Color(0xFF1A237E),
    tertiary = Color(0xFFC4420E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBCE),
    onTertiaryContainer = Color(0xFF4A1600),
    background = Color(0xFFF2F4FE),
    onBackground = Color(0xFF241D1A),
    surface = Color(0xFFF2F4FE),
    onSurface = Color(0xFF241D1A),
    surfaceVariant = Color(0xFFE0E4F8),
    onSurfaceVariant = Color(0xFF4B4E66),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFE8EBFB),
    surfaceContainer = Color(0xFFE8EBFB),
    surfaceContainerHigh = Color(0xFFE8EBFB),
    surfaceContainerHighest = Color(0xFFE0E4F8),
    outline = Color(0xFF777A93),
    outlineVariant = Color(0xFFCBD0EC),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFAEB8F5),
    onPrimary = Color(0xFF1B1F4B),
    primaryContainer = Color(0xFF3A4380),
    onPrimaryContainer = Color(0xFFDDE1FA),
    secondary = Color(0xFFCE93D8),
    onSecondary = Color(0xFF3B0A47),
    secondaryContainer = Color(0xFF3A4380),
    onSecondaryContainer = Color(0xFFDDE1FA),
    tertiary = Color(0xFFFFB59B),
    onTertiary = Color(0xFF4A1600),
    tertiaryContainer = Color(0xFF7A2A06),
    onTertiaryContainer = Color(0xFFFFDBCE),
    background = Color(0xFF1B1718),
    onBackground = Color(0xFFF3E9E4),
    surface = Color(0xFF1B1718),
    onSurface = Color(0xFFF3E9E4),
    surfaceVariant = Color(0xFF3A3234),
    onSurfaceVariant = Color(0xFFCFC0BA),
    surfaceContainerLowest = Color(0xFF2A2426),
    surfaceContainerLow = Color(0xFF231E1F),
    surfaceContainer = Color(0xFF252021),
    surfaceContainerHigh = Color(0xFF2F282A),
    surfaceContainerHighest = Color(0xFF3A3234),
    outline = Color(0xFF9C8C86),
    outlineVariant = Color(0xFF4A4042),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@OptIn(ExperimentalTextApi::class)
private fun spaceGrotesk(weight: FontWeight) = Font(
    resId = R.font.space_grotesk,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** Police des titres, commune avec Papayoo Reloaded. Le reste garde la police du téléphone. */
private val TitleFont = FontFamily(spaceGrotesk(FontWeight.Medium), spaceGrotesk(FontWeight.Bold))

private val AppTypography = Typography().run {
    fun TextStyle.title() = copy(fontFamily = TitleFont, fontWeight = FontWeight.Bold)
    copy(
        headlineSmall = headlineSmall.title(),
        titleLarge = titleLarge.title(),
        titleMedium = titleMedium.title(),
    )
}

/**
 * Thème Material 3 de l'application : couleurs chaudes accordées au logo, formes arrondies (ADR 0016).
 * Les couleurs dynamiques d'Android (tirées du fond d'écran) ne sont pas utilisées (ADR 0014).
 */
@Composable
fun Click2PlayTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
