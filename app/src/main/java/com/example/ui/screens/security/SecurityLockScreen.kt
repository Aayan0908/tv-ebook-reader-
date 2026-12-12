package com.example.ui.screens.security

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.TvButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvRoseAccent
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel

@Composable
fun SecurityLockScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier
) {
  val securitySettings by viewModel.securitySettings.collectAsState()
  var enteredPin by remember { mutableStateOf("") }
  var isError by remember { mutableStateOf(false) }

  fun onDigit(digit: String) {
    if (enteredPin.length < 4) {
      val next = enteredPin + digit
      enteredPin = next
      if (next.length == 4) {
        if (next == securitySettings.pinCode || securitySettings.pinCode.isBlank()) {
          viewModel.unlockSecurity()
        } else {
          isError = true
          enteredPin = ""
        }
      }
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(TvBackground)
      .testTag("security_lock_screen"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(24.dp)
    ) {
      Box(
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(TvAmberPrimary.copy(alpha = 0.2f))
          .border(2.dp, TvAmberGlow, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(32.dp))
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = "TV Reader Protected",
        color = TvTextPrimary,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold
      )

      Text(
        text = if (isError) "Incorrect PIN. Please try again." else "Enter your 4-digit security PIN",
        color = if (isError) TvRoseAccent else TvTextSecondary,
        fontSize = 13.sp
      )

      Spacer(modifier = Modifier.height(24.dp))

      // 4 PIN Dots
      Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(4) { idx ->
          val filled = idx < enteredPin.length
          Box(
            modifier = Modifier
              .size(16.dp)
              .clip(CircleShape)
              .background(if (filled) TvAmberGlow else Color(0x33FFFFFF))
              .border(1.dp, if (filled) TvAmberGlow else TvBorderSubtle, CircleShape)
          )
        }
      }

      Spacer(modifier = Modifier.height(32.dp))

      // TV Keypad
      val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("Clear", "0", "Unlock")
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { key ->
              TvFocusableCard(
                onClick = {
                  when (key) {
                    "Clear" -> { enteredPin = ""; isError = false }
                    "Unlock" -> {
                      if (enteredPin == securitySettings.pinCode || securitySettings.pinCode.isBlank()) {
                        viewModel.unlockSecurity()
                      } else {
                        isError = true
                        enteredPin = ""
                      }
                    }
                    else -> onDigit(key)
                  }
                },
                modifier = Modifier.size(72.dp, 52.dp),
                shape = RoundedCornerShape(10.dp)
              ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Text(
                    text = key,
                    color = TvTextPrimary,
                    fontSize = if (key.length > 1) 12.sp else 18.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
