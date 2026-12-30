package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val TatsuyoShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

private fun buildDarkColorScheme(themeMode: String) = when (themeMode) {
    "darker" -> darkColorScheme(
        primary = TatsuyoCyan,
        onPrimary = Color(0xFF05070B),
        primaryContainer = Color(0xFF0D2E2A),
        onPrimaryContainer = TatsuyoCyan,
        secondary = TatsuyoPurple,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFF241646),
        onSecondaryContainer = Color(0xFFD8C8FF),
        tertiary = TatsuyoInfo,
        background = DarkerBgPrimary,
        onBackground = TatsuyoTextPrimary,
        surface = DarkerBgCard,
        onSurface = TatsuyoTextPrimary,
        surfaceVariant = Color(0xFF131926),
        onSurfaceVariant = TatsuyoTextSecondary,
        surfaceContainerLowest = Color(0xFF04060A),
        surfaceContainerLow = Color(0xFF090D16),
        surfaceContainer = DarkerBgCard,
        surfaceContainerHigh = Color(0xFF121826),
        surfaceContainerHighest = Color(0xFF1A2233),
        outline = TatsuyoBorderPrimary,
        outlineVariant = Color(0xFF192232),
        error = TatsuyoDanger,
        onError = Color.White
    )
    "midnight" -> darkColorScheme(
        primary = TatsuyoCyan,
        onPrimary = Color(0xFF061024),
        primaryContainer = Color(0xFF123640),
        onPrimaryContainer = TatsuyoCyan,
        secondary = TatsuyoPurple,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFF261D57),
        onSecondaryContainer = Color(0xFFE0D4FF),
        tertiary = TatsuyoInfo,
        background = MidnightBgPrimary,
        onBackground = TatsuyoTextPrimary,
        surface = MidnightBgCard,
        onSurface = TatsuyoTextPrimary,
        surfaceVariant = Color(0xFF19294E),
        onSurfaceVariant = TatsuyoTextSecondary,
        surfaceContainerLowest = Color(0xFF070D1E),
        surfaceContainerLow = Color(0xFF0E1834),
        surfaceContainer = MidnightBgCard,
        surfaceContainerHigh = Color(0xFF19294E),
        surfaceContainerHighest = Color(0xFF223561),
        outline = Color(0xFF22365E),
        outlineVariant = Color(0xFF1B2B4B),
        error = TatsuyoDanger,
        onError = Color.White
    )
    else -> darkColorScheme(
        primary = TatsuyoCyan,
        onPrimary = TatsuyoBgPrimary,
        primaryContainer = Color(0xFF103430),
        onPrimaryContainer = TatsuyoCyan,
        secondary = TatsuyoPurple,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFF271B4D),
        onSecondaryContainer = Color(0xFFDDD0FF),
        tertiary = TatsuyoInfo,
        onTertiary = Color.White,
        background = TatsuyoBgPrimary,
        onBackground = TatsuyoTextPrimary,
        surface = TatsuyoBgCard,
        onSurface = TatsuyoTextPrimary,
        surfaceVariant = TatsuyoBgTertiary,
        onSurfaceVariant = TatsuyoTextSecondary,
        surfaceContainerLowest = TatsuyoBgInput,
        surfaceContainerLow = TatsuyoBgSecondary,
        surfaceContainer = TatsuyoBgCard,
        surfaceContainerHigh = TatsuyoBgTertiary,
        surfaceContainerHighest = TatsuyoBgCardHover,
        outline = TatsuyoBorderPrimary,
        outlineVariant = TatsuyoBorderSecondary,
        error = TatsuyoDanger,
        onError = Color.White
    )
}

@Composable
fun TatsuyoAntiTheme(
    themeMode: String = "dark",
    content: @Composable () -> Unit
) {
    val colorScheme = buildDarkColorScheme(themeMode)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TatsuyoTypography,
        shapes = TatsuyoShapes,
        content = content
    )
}
