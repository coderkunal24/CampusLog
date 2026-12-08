package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SemanticColors(
    val approvedBg: Color,
    val approvedFg: Color,
    val conflictBg: Color,
    val conflictFg: Color,
    val reviewBg: Color,
    val reviewFg: Color,
    val infoBg: Color,
    val infoFg: Color
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        approvedBg = StatusApprovedBgLight,
        approvedFg = StatusApprovedFgLight,
        conflictBg = StatusConflictBgLight,
        conflictFg = StatusConflictFgLight,
        reviewBg = StatusReviewBgLight,
        reviewFg = StatusReviewFgLight,
        infoBg = StatusInfoBgLight,
        infoFg = StatusInfoFgLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = Color.White,
    primaryContainer = NavyContainer,
    onPrimaryContainer = NavyDeep,
    secondary = TealAccent,
    onSecondary = Color.White,
    secondaryContainer = TealContainer,
    onSecondaryContainer = Color(0xFF0F4C46),
    tertiary = AmberGold,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = StatusConflictFgLight,
    errorContainer = StatusConflictBgLight,
    onError = Color.White,
    onErrorContainer = StatusConflictFgLight
)

private val DarkColorScheme = darkColorScheme(
    primary = TealBright,
    onPrimary = Color(0xFF072B27),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = TealContainer,
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF08203E),
    secondaryContainer = Color(0xFF1E3A5F),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = AmberBright,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = AmberContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF26354D),
    error = StatusConflictFgDark,
    errorContainer = StatusConflictBgDark,
    onError = Color(0xFF450A0A),
    onErrorContainer = StatusConflictFgDark
)

val CampusShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CampusSlotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        SemanticColors(
            approvedBg = StatusApprovedBgDark,
            approvedFg = StatusApprovedFgDark,
            conflictBg = StatusConflictBgDark,
            conflictFg = StatusConflictFgDark,
            reviewBg = StatusReviewBgDark,
            reviewFg = StatusReviewFgDark,
            infoBg = StatusInfoBgDark,
            infoFg = StatusInfoFgDark
        )
    } else {
        SemanticColors(
            approvedBg = StatusApprovedBgLight,
            approvedFg = StatusApprovedFgLight,
            conflictBg = StatusConflictBgLight,
            conflictFg = StatusConflictFgLight,
            reviewBg = StatusReviewBgLight,
            reviewFg = StatusReviewFgLight,
            infoBg = StatusInfoBgLight,
            infoFg = StatusInfoFgLight
        )
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CampusTypography,
            shapes = CampusShapes,
            content = content
        )
    }
}
