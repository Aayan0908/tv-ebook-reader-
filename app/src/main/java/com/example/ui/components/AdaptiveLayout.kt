package com.example.ui.components

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Adaptive window size classification aligned with Material Design 3 Window Size Classes.
 * Uses container width from BoxWithConstraints so multi-window, foldables, phones, tablets,
 * and Android TV respond dynamically without hardcoding screen dimensions.
 */
enum class AppWindowSize {
  COMPACT,  // < 600.dp (Phones in portrait, narrow multi-window)
  MEDIUM,   // 600.dp .. 839.dp (Unfolded foldables, small tablets, landscape phones)
  EXPANDED  // >= 840.dp (Large tablets, ChromeOS, Android TV)
}

fun windowSizeFromWidth(width: Dp): AppWindowSize {
  return when {
    width < 600.dp -> AppWindowSize.COMPACT
    width < 840.dp -> AppWindowSize.MEDIUM
    else -> AppWindowSize.EXPANDED
  }
}

@Composable
fun BoxWithConstraintsScope.rememberWindowSize(): AppWindowSize {
  val width = maxWidth
  return remember(width) { windowSizeFromWidth(width) }
}
