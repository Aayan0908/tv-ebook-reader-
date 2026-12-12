package com.example.ui.screens.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Bookmark
import com.example.data.model.Chapter
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvCyanSecondary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

sealed class CommandResult {
  data class JumpPage(val page: Int, val label: String, val subtitle: String, val icon: ImageVector) : CommandResult()
  data class Action(val label: String, val subtitle: String, val icon: ImageVector, val onExecute: () -> Unit) : CommandResult()
}

@Composable
fun ReaderCommandMenu(
  chapters: List<Chapter>,
  bookmarks: List<Bookmark>,
  totalPages: Int,
  currentPage: Int,
  onJumpToPage: (Int) -> Unit,
  onToggleAutoScroll: () -> Unit,
  onToggleTts: () -> Unit,
  onToggleBionicReading: () -> Unit,
  onDismiss: () -> Unit
) {
  var query by remember { mutableStateOf("") }
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  val matchingResults = remember(query, chapters, bookmarks, totalPages) {
    val results = mutableListOf<CommandResult>()
    val clean = query.trim()

    // 1. Direct Page Number Jump
    val pageNum = clean.toIntOrNull()
    if (pageNum != null && pageNum in 1..totalPages) {
      results.add(
        CommandResult.JumpPage(
          page = pageNum,
          label = "Jump to Page $pageNum",
          subtitle = "Total pages: $totalPages",
          icon = Icons.Default.Search
        )
      )
    }

    // 2. Chapters Matching Query
    chapters.filter { clean.isEmpty() || it.title.contains(clean, ignoreCase = true) }
      .take(6)
      .forEach { chap ->
        results.add(
          CommandResult.JumpPage(
            page = chap.startPage,
            label = chap.title,
            subtitle = "Chapter • Page ${chap.startPage}",
            icon = Icons.Default.FormatListNumbered
          )
        )
      }

    // 3. Bookmarks Matching Query
    bookmarks.filter { clean.isEmpty() || it.title.contains(clean, ignoreCase = true) || it.note.contains(clean, ignoreCase = true) }
      .take(4)
      .forEach { bm ->
        results.add(
          CommandResult.JumpPage(
            page = bm.page,
            label = if (bm.title.isNotBlank()) bm.title else "Bookmark on Page ${bm.page}",
            subtitle = "Bookmark • Page ${bm.page}${if (bm.note.isNotBlank()) " — ${bm.note}" else ""}",
            icon = Icons.Default.Bookmark
          )
        )
      }

    // 4. Quick Actions
    if ("auto scroll".contains(clean, ignoreCase = true) || clean.isEmpty()) {
      results.add(
        CommandResult.Action(
          label = "Toggle Hands-Free Auto-Scroll",
          subtitle = "Automatic page turning",
          icon = Icons.Default.Speed,
          onExecute = {
            onToggleAutoScroll()
            onDismiss()
          }
        )
      )
    }
    if ("read speak listen tts".contains(clean, ignoreCase = true) || clean.isEmpty()) {
      results.add(
        CommandResult.Action(
          label = "Play / Pause Audio Narration (TTS)",
          subtitle = "Read current page aloud",
          icon = Icons.Default.PlayArrow,
          onExecute = {
            onToggleTts()
            onDismiss()
          }
        )
      )
    }
    if ("bionic neurodivergent focus".contains(clean, ignoreCase = true) || clean.isEmpty()) {
      results.add(
        CommandResult.Action(
          label = "Toggle Bionic Reading Mode",
          subtitle = "Bold word fixation guides for reading speed",
          icon = Icons.Default.AutoAwesome,
          onExecute = {
            onToggleBionicReading()
            onDismiss()
          }
        )
      )
    }

    results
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
          Icon(Icons.Default.Search, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Quick Command & Search", color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
          Icon(Icons.Default.Close, contentDescription = "Close", tint = TvTextMuted)
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp)
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Type chapter, bookmark, action or page number...", color = TvTextMuted, fontSize = 12.sp) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("command_menu_input"),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = TvSurfaceHighlight,
            unfocusedContainerColor = TvSurfaceVariant,
            focusedBorderColor = TvAmberGlow,
            unfocusedBorderColor = TvBorderSubtle,
            focusedTextColor = TvTextPrimary,
            unfocusedTextColor = TvTextPrimary
          ),
          shape = RoundedCornerShape(8.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(280.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          items(matchingResults) { item ->
            when (item) {
              is CommandResult.JumpPage -> {
                TvFocusableCard(
                  onClick = {
                    onJumpToPage(item.page)
                    onDismiss()
                  },
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier.fillMaxWidth().testTag("cmd_item_${item.page}")
                ) { isFocused ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Box(
                      modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(TvAmberGlow.copy(alpha = 0.15f)),
                      contentAlignment = Alignment.Center
                    ) {
                      Icon(item.icon, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(item.label, color = TvTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                      Text(item.subtitle, color = TvTextMuted, fontSize = 11.sp, maxLines = 1)
                    }
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = TvTextMuted, modifier = Modifier.size(16.dp))
                  }
                }
              }
              is CommandResult.Action -> {
                TvFocusableCard(
                  onClick = item.onExecute,
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier.fillMaxWidth().testTag("cmd_action_${item.label}")
                ) { isFocused ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Box(
                      modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(TvCyanSecondary.copy(alpha = 0.15f)),
                      contentAlignment = Alignment.Center
                    ) {
                      Icon(item.icon, contentDescription = null, tint = TvCyanSecondary, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(item.label, color = TvTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                      Text(item.subtitle, color = TvTextMuted, fontSize = 11.sp, maxLines = 1)
                    }
                  }
                }
              }
            }
          }
        }
      }
    },
    containerColor = Color(0xF50F172A),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.testTag("reader_command_menu_dialog")
  )
}
