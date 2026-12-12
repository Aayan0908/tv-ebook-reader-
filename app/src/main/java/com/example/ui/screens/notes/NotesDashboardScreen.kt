package com.example.ui.screens.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HighlightColor
import com.example.ui.components.AppWindowSize
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.rememberWindowSize
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvFocusRing
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel

@Composable
fun NotesDashboardScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier
) {
  BackHandler { viewModel.navigateBack() }

  val highlights by viewModel.highlights.collectAsState()
  val bookmarks by viewModel.bookmarks.collectAsState()
  val books by viewModel.books.collectAsState()

  var selectedTab by remember { mutableStateOf(0) } // 0 = Highlights, 1 = Room Bookmarks
  var searchQuery by remember { mutableStateOf("") }
  var selectedColor by remember { mutableStateOf<HighlightColor?>(null) }

  val filteredHighlights = remember(highlights, searchQuery, selectedColor) {
    highlights.filter { h ->
      val matchesSearch = searchQuery.isBlank() ||
          h.textSnippet.contains(searchQuery, ignoreCase = true) ||
          h.bookTitle.contains(searchQuery, ignoreCase = true) ||
          h.note.contains(searchQuery, ignoreCase = true)
      val matchesColor = selectedColor == null || h.color == selectedColor
      matchesSearch && matchesColor
    }
  }

  val filteredBookmarks = remember(bookmarks, books, searchQuery) {
    bookmarks.filter { bm ->
      val book = books.find { it.id == bm.bookId }
      val bookTitle = book?.title ?: "Book ${bm.bookId}"
      searchQuery.isBlank() ||
          bookTitle.contains(searchQuery, ignoreCase = true) ||
          bm.previewSnippet.contains(searchQuery, ignoreCase = true) ||
          bm.note.contains(searchQuery, ignoreCase = true)
    }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(TvBackground)
      .testTag("notes_dashboard_screen")
  ) {
    val isCompact = rememberWindowSize() == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = hPad, vertical = if (isCompact) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = { viewModel.navigateBack() },
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("notes_back_button")
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TvTextPrimary)
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Quotes & Notes Central Database",
            color = TvTextPrimary,
            fontSize = if (isCompact) 18.sp else 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${highlights.size} saved highlights • ${bookmarks.size} bookmarks in Room database",
            color = TvTextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // Tabs: Highlights vs Bookmarks
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = hPad, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(8.dp))
          .background(if (selectedTab == 0) TvAmberPrimary else TvSurface)
          .border(
            width = if (selectedTab == 0) 0.dp else 1.dp,
            color = TvBorderSubtle,
            shape = RoundedCornerShape(8.dp)
          )
          .clickable { selectedTab = 0 }
          .padding(vertical = 10.dp)
          .testTag("notes_tab_highlights"),
        contentAlignment = Alignment.Center
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.FormatQuote,
            contentDescription = null,
            tint = if (selectedTab == 0) Color(0xFF0F172A) else TvTextSecondary,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Highlights (${highlights.size})",
            color = if (selectedTab == 0) Color(0xFF0F172A) else TvTextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
          )
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(8.dp))
          .background(if (selectedTab == 1) TvAmberPrimary else TvSurface)
          .border(
            width = if (selectedTab == 1) 0.dp else 1.dp,
            color = TvBorderSubtle,
            shape = RoundedCornerShape(8.dp)
          )
          .clickable { selectedTab = 1 }
          .padding(vertical = 10.dp)
          .testTag("notes_tab_bookmarks"),
        contentAlignment = Alignment.Center
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Bookmark,
            contentDescription = null,
            tint = if (selectedTab == 1) Color(0xFF0F172A) else TvAmberGlow,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Room Bookmarks (${bookmarks.size})",
            color = if (selectedTab == 1) Color(0xFF0F172A) else TvTextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
          )
        }
      }
    }

    // Search bar
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = {
        Text(
          if (selectedTab == 0) "Search quotes, notes, or book titles..." else "Search bookmarks, snippets, or notes...",
          color = TvTextMuted
        )
      },
      leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TvTextSecondary) },
      singleLine = true,
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = TvSurfaceHighlight,
        unfocusedContainerColor = TvSurface,
        focusedBorderColor = TvFocusRing,
        unfocusedBorderColor = TvBorderSubtle,
        focusedTextColor = TvTextPrimary,
        unfocusedTextColor = TvTextPrimary
      ),
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = hPad, vertical = 6.dp)
        .testTag("notes_search_input")
    )

    if (selectedTab == 0) {
      // Highlights Color filter chips
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = hPad, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = selectedColor == null,
          onClick = { selectedColor = null },
          label = { Text("All Colors") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = TvAmberPrimary,
            selectedLabelColor = Color(0xFF0F172A),
            containerColor = TvSurface,
            labelColor = TvTextSecondary
          )
        )

        HighlightColor.values().forEach { col ->
          val count = highlights.count { it.color == col }
          if (count > 0) {
            FilterChip(
              selected = selectedColor == col,
              onClick = { selectedColor = if (selectedColor == col) null else col },
              label = { Text("${col.displayName} ($count)") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = Color(col.hexColor),
                selectedLabelColor = Color.Black,
                containerColor = TvSurface,
                labelColor = TvTextSecondary
              )
            )
          }
        }
      }

      if (filteredHighlights.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.FormatQuote, contentDescription = null, tint = TvTextMuted, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("No quotes or notes recorded yet", color = TvTextPrimary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "While reading any book, tap '+ Highlight' on any page to catalog important quotes.",
              color = TvTextSecondary,
              fontSize = 13.sp,
              textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = hPad, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          items(filteredHighlights, key = { it.id }) { h ->
            TvFocusableCard(
              onClick = {},
              modifier = Modifier.fillMaxWidth().testTag("highlight_item_${h.id}"),
              shape = RoundedCornerShape(10.dp)
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                  ) {
                    Box(
                      modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(h.color.hexColor))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = h.bookTitle,
                      color = TvAmberGlow,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "• Page ${h.page}",
                      color = TvTextMuted,
                      fontSize = 11.sp
                    )
                  }

                  IconButton(
                    onClick = { viewModel.removeHighlight(h.id) },
                    modifier = Modifier.size(40.dp)
                  ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = TvTextMuted, modifier = Modifier.size(18.dp))
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                  text = "\"${h.textSnippet}\"",
                  color = TvTextPrimary,
                  fontSize = 14.sp,
                  fontStyle = FontStyle.Italic,
                  lineHeight = 20.sp
                )

                if (h.note.isNotBlank()) {
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "Note: ${h.note}",
                    color = TvTextSecondary,
                    fontSize = 12.sp
                  )
                }
              }
            }
          }
        }
      }
    } else {
      // Room Bookmarks Tab
      if (filteredBookmarks.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.BookmarkBorder, contentDescription = null, tint = TvTextMuted, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("No Room bookmarks found", color = TvTextPrimary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Use the bookmark button in the Reader top toolbar to persist pages to Room SQLite.",
              color = TvTextSecondary,
              fontSize = 13.sp,
              textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = hPad, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          items(filteredBookmarks, key = { it.id }) { bm ->
            val book = books.find { it.id == bm.bookId }
            TvFocusableCard(
              onClick = {
                if (book != null) {
                  viewModel.openBook(book)
                  viewModel.jumpToPage(bm.page)
                }
              },
              modifier = Modifier.fillMaxWidth().testTag("notes_bookmark_${bm.id}"),
              shape = RoundedCornerShape(10.dp)
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                  ) {
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(TvAmberGlow.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                      Text(
                        text = "Page ${bm.page}",
                        color = TvAmberGlow,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                      )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                      text = book?.title ?: "Book ID: ${bm.bookId}",
                      color = TvTextPrimary,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }

                  IconButton(
                    onClick = { viewModel.removeBookmark(bm.id) },
                    modifier = Modifier.size(40.dp).testTag("delete_notes_bookmark_${bm.id}")
                  ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Bookmark", tint = TvTextMuted, modifier = Modifier.size(18.dp))
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                  text = bm.previewSnippet.ifBlank { "Page ${bm.page}" },
                  color = TvTextSecondary,
                  fontSize = 13.sp,
                  maxLines = 2,
                  lineHeight = 18.sp
                )

                if (bm.note.isNotBlank()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "Note: ${bm.note}",
                    color = TvAmberGlow,
                    fontSize = 12.sp,
                    fontStyle = FontStyle.Italic
                  )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End
                ) {
                  Text(
                    text = "Tap card to jump to Page ${bm.page} →",
                    color = TvAmberGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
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
}
