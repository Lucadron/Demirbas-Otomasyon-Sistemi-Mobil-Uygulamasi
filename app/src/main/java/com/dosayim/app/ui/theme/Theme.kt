package com.dosayim.app.ui.theme

import android.app.Activity
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7EDCCF), onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF124E49), onPrimaryContainer = Color(0xFFB7F6EC),
    secondary = Color(0xFFB3C9E5), secondaryContainer = Color(0xFF263C51),
    onSecondaryContainer = Color(0xFFD7EBFF), tertiary = Color(0xFFFFC585),
    background = Color(0xFF0D1821), surface = Color(0xFF14212C),
    onSurface = Color(0xFFE6EFF6), onBackground = Color(0xFFE6EFF6),
    outline = Color(0xFF849BA8), outlineVariant = Color(0xFF405666),
    surfaceVariant = Color(0xFF263641), onSurfaceVariant = Color(0xFFBDD0D7)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00685F), onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F5ED), onPrimaryContainer = Color(0xFF004D45),
    secondary = Color(0xFF365879), secondaryContainer = Color(0xFFE4EFF9),
    onSecondaryContainer = Color(0xFF143958), tertiary = Color(0xFF8A5108),
    background = Color(0xFFF3F7F9), surface = Color.White,
    onSurface = Color(0xFF142B3A), onBackground = Color(0xFF142B3A),
    surfaceVariant = Color(0xFFE9F0F3), onSurfaceVariant = Color(0xFF435864),
    outline = Color(0xFF73858E), outlineVariant = Color(0xFFCBDBE2)
)

@Composable
fun DOSayimTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(28.dp)
        ),
        content = content
    )
}
