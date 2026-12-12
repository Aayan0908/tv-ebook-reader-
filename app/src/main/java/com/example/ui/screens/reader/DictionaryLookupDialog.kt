package com.example.ui.screens.reader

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
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.dictionary.DictionaryService
import com.example.data.model.DictionaryEntry
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvCyanSecondary
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@Composable
fun DictionaryLookupDialog(
  word: String,
  isOfflineMode: Boolean = false,
  onPronounce: (String) -> Unit,
  onDismiss: () -> Unit
) {
  var entry by remember { mutableStateOf<DictionaryEntry?>(null) }
  var isLoading by remember { mutableStateOf(true) }

  LaunchedEffect(word, isOfflineMode) {
    isLoading = true
    entry = DictionaryService.lookupWord(word, isOfflineMode)
    isLoading = false
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Close", color = TvTextSecondary)
      }
    },
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(TvCyanSecondary.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Default.Translate, contentDescription = null, tint = TvCyanSecondary, modifier = Modifier.size(18.dp))
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Dictionary Lookup",
            color = TvTextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
          )
        }

        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
          Icon(Icons.Default.Close, contentDescription = "Close", tint = TvTextMuted)
        }
      }
    },
    text = {
      if (isLoading) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
          contentAlignment = Alignment.Center
        ) {
          CircularProgressIndicator(color = TvAmberGlow)
        }
      } else {
        val dict = entry
        if (dict != null) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = dict.word,
                color = TvTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
              )

              if (dict.phonetic.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = dict.phonetic,
                  color = TvCyanSecondary,
                  fontSize = 13.sp,
                  fontStyle = FontStyle.Italic
                )
              }

              Spacer(modifier = Modifier.weight(1f))

              IconButton(
                onClick = { onPronounce(dict.word) },
                modifier = Modifier
                  .size(32.dp)
                  .testTag("dict_pronounce_button")
              ) {
                Icon(
                  imageVector = Icons.Default.VolumeUp,
                  contentDescription = "Pronounce",
                  tint = TvAmberGlow,
                  modifier = Modifier.size(20.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Part of speech badge
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(TvSurfaceHighlight)
                .border(1.dp, TvBorderSubtle, RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Text(
                text = dict.partOfSpeech.uppercase(),
                color = TvAmberGlow,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Definition
            Text(
              text = dict.definition,
              color = TvTextSecondary,
              fontSize = 13.sp,
              lineHeight = 19.sp
            )

            // Example Sentence
            if (!dict.example.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(10.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(TvSurfaceVariant)
                  .padding(10.dp)
              ) {
                Text(
                  text = "\"${dict.example}\"",
                  color = TvTextMuted,
                  fontSize = 12.sp,
                  fontStyle = FontStyle.Italic
                )
              }
            }
          }
        }
      }
    },
    containerColor = Color(0xF50F172A),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.testTag("dictionary_lookup_dialog")
  )
}
