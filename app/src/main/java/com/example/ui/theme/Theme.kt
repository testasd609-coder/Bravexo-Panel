package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

private val BravexoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object BravexoColors {
    val current: BravexoPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalBravexoPalette.current
}

@Composable
fun BravexoTheme(
    themeMode: AppThemeMode = AppThemeMode.BRAVEXO_DARK,
    content: @Composable () -> Unit,
) {
    val palette = paletteFor(themeMode)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.background,
            primaryContainer = palette.ctaBottom,
            onPrimaryContainer = palette.primaryBright,
            secondary = palette.emerald,
            onSecondary = palette.background,
            secondaryContainer = palette.emeraldSoft,
            onSecondaryContainer = palette.emerald,
            tertiary = palette.amber,
            onTertiary = palette.background,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.cardSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            outlineVariant = palette.borderGlow,
            error = palette.rose,
            onError = palette.textPrimary,
            errorContainer = palette.roseSoft,
            onErrorContainer = palette.rose,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onCta,
            primaryContainer = palette.pillBg,
            onPrimaryContainer = palette.primary,
            secondary = palette.emerald,
            onSecondary = palette.onCta,
            secondaryContainer = palette.emeraldSoft,
            onSecondaryContainer = palette.emerald,
            tertiary = palette.amber,
            onTertiary = palette.onCta,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.cardSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            outlineVariant = palette.borderGlow,
            error = palette.rose,
            onError = palette.onCta,
            errorContainer = palette.roseSoft,
            onErrorContainer = palette.rose,
        )
    }

    CompositionLocalProvider(LocalBravexoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BravexoTypography,
            shapes = BravexoShapes,
            content = content,
        )
    }
}
