package com.ujjawala3.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = UjjawalaOrangeLight,
    onPrimary = Color.White,
    primaryContainer = UjjawalaOrangeDark,
    onPrimaryContainer = Color.White,
    secondary = UjjawalaYellow,
    onSecondary = Color.Black,
    tertiary = UjjawalaRed,
    onTertiary = Color.White,
    background = UjjawalaDarkBackground,
    onBackground = Color.White,
    surface = UjjawalaDarkSurface,
    onSurface = Color.White,
    surfaceVariant = UjjawalaDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFE0E0E0),
    error = Color(0xFFFF5252),
    onError = Color.White,
    errorContainer = Color(0xFFB71C1C),
    onErrorContainer = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = UjjawalaOrange,
    onPrimary = Color.White,
    primaryContainer = UjjawalaOrangeLight,
    onPrimaryContainer = UjjawalaOrangeDark,
    secondary = UjjawalaYellow,
    onSecondary = Color.Black,
    tertiary = UjjawalaRed,
    onTertiary = Color.White,
    background = UjjawalaLightBackground,
    onBackground = Color(0xFF1C1B1F),
    surface = UjjawalaLightSurface,
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = UjjawalaLightSurfaceVariant,
    onSurfaceVariant = Color(0xFF424242),
    error = Color(0xFFD32F2F),
    onError = Color.White,
    errorContainer = Color(0xFFFFEBEE),
    onErrorContainer = Color(0xFFB71C1C)
)

@Composable
fun Ujjawala30Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false, // Disabled to use custom Ujjawala colors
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}