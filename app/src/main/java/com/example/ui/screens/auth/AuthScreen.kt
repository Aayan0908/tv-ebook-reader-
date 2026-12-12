package com.example.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.data.cloud.attemptAutoSignIn
import com.example.data.cloud.onGoogleSignInClicked
import com.example.ui.components.TvButton
import com.example.ui.components.TvSecondaryButton
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvCyanSecondary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvRoseAccent
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import kotlinx.coroutines.launch

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

@Composable
fun AuthScreen(
  modifier: Modifier = Modifier,
  onContinueWithoutSignIn: (() -> Unit)? = null
) {
  BackHandler(enabled = onContinueWithoutSignIn != null) {
    onContinueWithoutSignIn?.invoke()
  }

  val context = LocalContext.current
  val activityContext = remember(context) { context.findActivity() ?: context }
  val scope = rememberCoroutineScope()

  var isLoading by remember { mutableStateOf(true) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    isLoading = true
    attemptAutoSignIn(activityContext)
    isLoading = false
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(TvBackground, Color(0xFF0A1120), TvBackground)
        )
      )
      .padding(24.dp)
      .testTag("auth_screen"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .clip(RoundedCornerShape(20.dp))
        .background(TvSurface)
        .border(1.dp, TvBorderSubtle, RoundedCornerShape(20.dp))
        .padding(32.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Box(
        modifier = Modifier
          .size(68.dp)
          .clip(CircleShape)
          .background(TvAmberPrimary.copy(alpha = 0.16f))
          .border(1.5.dp, TvAmberGlow, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.MenuBook,
          contentDescription = "TV Reader Logo",
          tint = TvAmberGlow,
          modifier = Modifier.size(34.dp)
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      Text(
        text = "TV Reader",
        color = TvTextPrimary,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Serif
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "Sign in with Google to associate your personal ebook library, SMB & local imports, bookmarks, reading positions, highlights, and AI genres with your account.",
        color = TvTextSecondary,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        lineHeight = 19.sp
      )

      Spacer(modifier = Modifier.height(22.dp))

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurfaceHighlight)
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        AuthFeatureRow(
          icon = Icons.Default.CloudDone,
          tint = TvCyanSecondary,
          title = "Cross-Device Cloud Sync",
          subtitle = "Library catalog, bookmarks, highlights, and last page synced in Firestore"
        )
        AuthFeatureRow(
          icon = Icons.Default.AutoAwesome,
          tint = TvAmberGlow,
          title = "Gemini AI Genre Tagging",
          subtitle = "Smart book classification verified with Firebase App Check"
        )
        AuthFeatureRow(
          icon = Icons.Default.Lock,
          tint = TvEmeraldAccent,
          title = "Personal Account Isolation",
          subtitle = "Local storage, Room DB, and cloud state scoped strictly to your Google account"
        )
      }

      if (errorMessage != null) {
        Spacer(modifier = Modifier.height(14.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(TvRoseAccent.copy(alpha = 0.15f))
            .border(1.dp, TvRoseAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(10.dp)
        ) {
          Text(
            text = errorMessage ?: "",
            color = Color(0xFFFCA5A5),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
          )
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      if (isLoading) {
        CircularProgressIndicator(color = TvAmberGlow, modifier = Modifier.size(36.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text("Authenticating with Google...", color = TvTextMuted, fontSize = 12.sp)
      } else {
        TvButton(
          text = "Sign in with Google",
          onClick = {
            errorMessage = null
            isLoading = true
            scope.launch {
              val res = onGoogleSignInClicked(activityContext)
              res.onFailure { err ->
                if (err !is GetCredentialCancellationException) {
                  errorMessage = err.localizedMessage ?: "Google Sign-In failed. Please try again."
                }
              }
              isLoading = false
            }
          },
          modifier = Modifier.fillMaxWidth().height(50.dp),
          testTag = "google_sign_in_button"
        )

        if (onContinueWithoutSignIn != null) {
          Spacer(modifier = Modifier.height(10.dp))
          TvSecondaryButton(
            text = "Continue without signing in",
            onClick = onContinueWithoutSignIn,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            testTag = "continue_without_sign_in_button"
          )
        }
      }
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
  title: String,
  subtitle: String
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    Spacer(modifier = Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, color = TvTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
      Text(subtitle, color = TvTextMuted, fontSize = 11.sp)
    }
  }
}
