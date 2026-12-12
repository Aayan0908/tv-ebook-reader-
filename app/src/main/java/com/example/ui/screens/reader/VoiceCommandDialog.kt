package com.example.ui.screens.reader

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.voice.SpeechRecognitionState
import com.example.data.voice.VoiceCommand
import com.example.ui.components.TvButton
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvRoseAccent
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel

@Composable
fun VoiceCommandDialog(
  viewModel: AppViewModel,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val speechState by viewModel.voiceCommandController.state.collectAsState()
  val recognizedText by viewModel.voiceCommandController.lastRecognizedText.collectAsState()
  val lastCommand by viewModel.voiceCommandController.lastCommand.collectAsState()

  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasPermission = granted
    if (granted) {
      viewModel.startVoiceRecognition()
    }
  }

  LaunchedEffect(hasPermission) {
    if (hasPermission) {
      viewModel.startVoiceRecognition()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      viewModel.stopVoiceRecognition()
    }
  }

  // Pulsating animation for active listening
  val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 1.0f,
    targetValue = if (speechState == SpeechRecognitionState.LISTENING) 1.25f else 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(650, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_scale"
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Done", color = TvTextSecondary)
      }
    },
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Mic, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(22.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Hands-Free Voice Commands", color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
          Icon(Icons.Default.Close, contentDescription = "Close", tint = TvTextMuted)
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        if (!hasPermission) {
          Text(
            text = "Microphone access is required for SpeechRecognizer voice commands.",
            color = TvTextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(16.dp))
          TvButton(
            text = "Grant Microphone Permission",
            icon = Icons.Default.Mic,
            onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            testTag = "btn_grant_mic_permission"
          )
        } else {
          // Microphone Pulsing Visualizer
          Box(
            modifier = Modifier
              .padding(vertical = 12.dp)
              .size(80.dp),
            contentAlignment = Alignment.Center
          ) {
            Box(
              modifier = Modifier
                .size(76.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(
                  when (speechState) {
                    SpeechRecognitionState.LISTENING -> TvAmberGlow.copy(alpha = 0.25f)
                    SpeechRecognitionState.SUCCESS -> TvEmeraldAccent.copy(alpha = 0.25f)
                    SpeechRecognitionState.ERROR -> TvRoseAccent.copy(alpha = 0.25f)
                    else -> TvSurfaceHighlight
                  }
                )
            )
            Box(
              modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                  when (speechState) {
                    SpeechRecognitionState.LISTENING -> TvAmberGlow
                    SpeechRecognitionState.SUCCESS -> TvEmeraldAccent
                    SpeechRecognitionState.ERROR -> TvRoseAccent
                    else -> TvTextMuted
                  }
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = if (speechState == SpeechRecognitionState.ERROR) Icons.Default.MicOff else Icons.Default.Mic,
                contentDescription = null,
                tint = Color(0xFF0F172A),
                modifier = Modifier.size(28.dp)
              )
            }
          }

          Text(
            text = when (speechState) {
              SpeechRecognitionState.LISTENING -> "Listening for command..."
              SpeechRecognitionState.PROCESSING -> "Processing voice..."
              SpeechRecognitionState.SUCCESS -> "Command executed!"
              SpeechRecognitionState.ERROR -> "Couldn't catch that"
              else -> "Tap to speak"
            },
            color = when (speechState) {
              SpeechRecognitionState.LISTENING -> TvAmberGlow
              SpeechRecognitionState.SUCCESS -> TvEmeraldAccent
              SpeechRecognitionState.ERROR -> TvRoseAccent
              else -> TvTextSecondary
            },
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
          )

          Spacer(modifier = Modifier.height(6.dp))

          // Speech Output Box
          if (recognizedText.isNotBlank()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(TvSurfaceHighlight)
                .border(1.dp, TvBorderSubtle, RoundedCornerShape(8.dp))
                .padding(10.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "\"$recognizedText\"",
                color = TvTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Example Spoken Commands Guide
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
          ) {
            Text(
              text = "Try saying:",
              color = TvTextSecondary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              listOf("Next page", "Read aloud", "Boost volume", "Bookmark", "Sepia").forEach { cmd ->
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(TvAmberPrimary.copy(alpha = 0.15f))
                    .border(1.dp, TvAmberPrimary.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                  Text(cmd, color = TvAmberGlow, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }
    },
    containerColor = Color(0xF50F172A),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.testTag("voice_command_dialog")
  )
}
