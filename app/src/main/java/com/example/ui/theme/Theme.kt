package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

private val DarkShelfColorScheme =
  darkColorScheme(
    primary = BurntOrange,
    onPrimary = Color.White,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = BurntOrange,
    onSecondary = Color.White,
    background = DarkCanvas,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = Color.White,
  )

private val WarmCreamColorScheme =
  lightColorScheme(
    primary = BurntOrange,
    onPrimary = Color.White,
    primaryContainer = CreamPrimaryContainer,
    onPrimaryContainer = CreamOnPrimaryContainer,
    secondary = BurntOrange,
    onSecondary = Color.White,
    background = CreamCanvas,
    onBackground = CreamOnBackground,
    surface = CreamSurface,
    onSurface = CreamOnBackground,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = CreamOnSurfaceVariant,
    surfaceContainer = CreamSurfaceVariant,
    surfaceContainerHigh = CreamSurfaceHigh,
    outline = CreamOutline,
    outlineVariant = CreamOutlineVariant,
    error = CreamError,
    onError = Color.White,
  )

private val WatchShelfShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun WatchShelfTheme(
  themeMode: ThemeMode = ThemeMode.DARK_SHELF,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when (themeMode) {
      ThemeMode.DARK_SHELF -> DarkShelfColorScheme
      ThemeMode.WARM_CREAM -> WarmCreamColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = WatchShelfTypography,
    shapes = WatchShelfShapes,
    content = content,
  )
}
