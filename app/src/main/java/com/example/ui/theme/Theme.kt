package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

enum class AppThemeMode(val displayName: String) {
  SYSTEM("System Auto"),
  LIGHT("Light"),
  DARK("Dark")
}

private val TvDarkColorScheme = darkColorScheme(
  primary = TvAmberPrimary,
  onPrimary = TvBackground,
  primaryContainer = TvAmberGlow.copy(alpha = 0.2f),
  onPrimaryContainer = TvAmberGlow,
  secondary = TvCyanSecondary,
  onSecondary = TvBackground,
  background = TvBackground,
  onBackground = TvTextPrimary,
  surface = TvSurface,
  onSurface = TvTextPrimary,
  surfaceVariant = TvSurfaceVariant,
  onSurfaceVariant = TvTextSecondary,
  outline = TvBorderSubtle
)

private val TvLightColorScheme = lightColorScheme(
  primary = TvAmberPrimary,
  onPrimary = TvLightSurface,
  primaryContainer = TvAmberGlow.copy(alpha = 0.15f),
  onPrimaryContainer = TvAmberPrimary,
  secondary = TvCyanSecondary,
  onSecondary = TvLightSurface,
  background = TvLightBackground,
  onBackground = TvLightTextPrimary,
  surface = TvLightSurface,
  onSurface = TvLightTextPrimary,
  surfaceVariant = TvLightSurfaceVariant,
  onSurfaceVariant = TvLightTextSecondary,
  outline = TvLightBorderSubtle
)

@Composable
fun MyApplicationTheme(
  themeMode: AppThemeMode = AppThemeMode.DARK,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit
) {
  val context = LocalContext.current
  val isDark = when (themeMode) {
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
  }

  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    isDark -> TvDarkColorScheme
    else -> TvLightColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}
