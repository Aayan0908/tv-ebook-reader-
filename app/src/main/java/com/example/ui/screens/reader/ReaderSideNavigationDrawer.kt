package com.example.ui.screens.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Book
import com.example.data.model.Bookmark
import com.example.data.model.Chapter
import com.example.data.model.Highlight
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvSecondaryButton
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvRoseAccent
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReaderSideNavigationDrawer(
  viewModel: AppViewModel,
  book: Book,
  chapters: List<Chapter>,
  currentPage: Int,
  totalPages: Int,
  onJumpToPage: (Int) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  val allBookmarks by viewModel.bookmarks.collectAsState()
  val allHighlights by viewModel.highlights.collectAsState()

  val bookBookmarks = remember(allBookmarks, book.id) {
    allBookmarks.filter { it.bookId == book.id }.sortedBy { it.page }
  }
  val bookHighlights = remember(allHighlights, book.id) {
    allHighlights.filter { it.bookId == book.id }.sortedBy { it.page }
  }

  var selectedTab by remember { mutableIntStateOf(0) }
  var searchQuery by remember { mutableStateOf("") }
  val tabs = listOf("Chapters", "Bookmarks", "Notes")

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.65f))
      .clickable { onDismiss() }
      .testTag("reader_side_nav_drawer_scrim")
  ) {
    Card(
      shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
      colors = CardDefaults.cardColors(containerColor = Color(0xF70F172A)),
      border = CardDefaults.outlinedCardBorder().copy(
        brush = Brush.verticalGradient(listOf(TvAmberGlow.copy(alpha = 0.6f), TvBorderSubtle))
      ),
      modifier = Modifier
        .fillMaxHeight()
        .fillMaxWidth(0.88f)
        .widthIn(max = 420.dp)
        .align(Alignment.CenterStart)
        .clickable(enabled = false) {}
        .testTag("reader_side_nav_drawer")
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Drawer Header with Book Title & Dismiss Button
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(TvSurface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = book.title,
              color = TvTextPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "By ${book.author} • Page $currentPage of $totalPages",
              color = TvTextSecondary,
              fontSize = 11.sp,
              maxLines = 1
            )
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(44.dp).testTag("side_drawer_close_button")
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close Drawer", tint = TvTextMuted)
          }
        }

        // Search Bar in Drawer
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search chapters, notes, bookmarks...", color = TvTextMuted, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TvTextSecondary, modifier = Modifier.size(16.dp)) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(28.dp)) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TvTextMuted, modifier = Modifier.size(14.dp))
                }
              }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = TvSurfaceHighlight,
              unfocusedContainerColor = TvSurfaceVariant,
              focusedBorderColor = TvAmberGlow,
              unfocusedBorderColor = TvBorderSubtle,
              focusedTextColor = TvTextPrimary,
              unfocusedTextColor = TvTextPrimary
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("side_drawer_search_input")
          )
        }

        // Tabs: Chapters | Bookmarks | Notes
        TabRow(
          selectedTabIndex = selectedTab,
          containerColor = TvSurface,
          contentColor = TvAmberGlow,
          indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
              modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
              color = TvAmberGlow
            )
          }
        ) {
          tabs.forEachIndexed { index, title ->
            val count = when (index) {
              0 -> chapters.size
              1 -> bookBookmarks.size
              else -> bookHighlights.size
            }
            Tab(
              selected = selectedTab == index,
              onClick = { selectedTab = index },
              text = {
                Text(
                  text = "$title ($count)",
                  fontSize = 12.sp,
                  fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                  color = if (selectedTab == index) TvAmberGlow else TvTextSecondary
                )
              },
              modifier = Modifier.testTag("side_drawer_tab_$index")
            )
          }
        }

        // Content Area for Active Tab
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
        ) {
          when (selectedTab) {
            0 -> ChaptersTabContent(
              chapters = chapters,
              currentPage = currentPage,
              totalPages = totalPages,
              searchQuery = searchQuery,
              onSelectChapter = { chap ->
                onJumpToPage(chap.startPage)
                onDismiss()
              }
            )
            1 -> BookmarksTabContent(
              bookmarks = bookBookmarks,
              currentPage = currentPage,
              searchQuery = searchQuery,
              onSelectBookmark = { bm ->
                onJumpToPage(bm.page)
                onDismiss()
              },
              onDeleteBookmark = { bm ->
                viewModel.removeBookmark(bm.id)
              }
            )
            2 -> NotesTabContent(
              highlights = bookHighlights,
              book = book,
              currentPage = currentPage,
              searchQuery = searchQuery,
              viewModel = viewModel,
              onSelectHighlight = { hl ->
                onJumpToPage(hl.page)
                onDismiss()
              }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChaptersTabContent(
  chapters: List<Chapter>,
  currentPage: Int,
  totalPages: Int,
  searchQuery: String,
  onSelectChapter: (Chapter) -> Unit
) {
  val filteredChapters = remember(chapters, searchQuery) {
    if (searchQuery.isBlank()) chapters else chapters.filter { it.title.contains(searchQuery, ignoreCase = true) }
  }

  if (filteredChapters.isEmpty()) {
    EmptyDrawerState(
      icon = Icons.Default.FormatListNumbered,
      title = if (searchQuery.isNotBlank()) "No chapters match '$searchQuery'" else "No Table of Contents Available",
      subtitle = "Page numbers can still be jumped to directly"
    )
  } else {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      itemsIndexed(filteredChapters, key = { _, chap -> chap.id }) { index, chapter ->
        val nextStart = filteredChapters.getOrNull(index + 1)?.startPage ?: (totalPages + 1)
        val isCurrent = currentPage >= chapter.startPage && currentPage < nextStart
        TvFocusableCard(
          onClick = { onSelectChapter(chapter) },
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth().testTag("drawer_chapter_${chapter.id}")
        ) { _ ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(if (isCurrent) TvAmberGlow.copy(alpha = 0.15f) else Color.Transparent)
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (isCurrent) TvAmberGlow else TvTextMuted)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = chapter.title,
                color = if (isCurrent) TvAmberGlow else TvTextPrimary,
                fontSize = 13.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Text(
              text = "Pg ${chapter.startPage}",
              color = TvTextMuted,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BookmarksTabContent(
  bookmarks: List<Bookmark>,
  currentPage: Int,
  searchQuery: String,
  onSelectBookmark: (Bookmark) -> Unit,
  onDeleteBookmark: (Bookmark) -> Unit
) {
  val filteredBookmarks = remember(bookmarks, searchQuery) {
    if (searchQuery.isBlank()) bookmarks else bookmarks.filter {
      it.title.contains(searchQuery, ignoreCase = true) || it.note.contains(searchQuery, ignoreCase = true)
    }
  }

  if (filteredBookmarks.isEmpty()) {
    EmptyDrawerState(
      icon = Icons.Default.Bookmark,
      title = if (searchQuery.isNotBlank()) "No bookmarks match '$searchQuery'" else "No Bookmarks Saved Yet",
      subtitle = "Tap the bookmark icon in the toolbar to bookmark pages"
    )
  } else {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      items(filteredBookmarks, key = { it.id }) { bm ->
        val isCurrent = bm.page == currentPage
        val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(bm.timestamp))

        TvFocusableCard(
          onClick = { onSelectBookmark(bm) },
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth().testTag("drawer_bookmark_${bm.id}")
        ) { _ ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(if (isCurrent) TvAmberGlow.copy(alpha = 0.15f) else Color.Transparent)
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.Bookmark, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Page ${bm.page}",
                color = if (isCurrent) TvAmberGlow else TvTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
              if (bm.title.isNotBlank()) {
                Text(bm.title, color = TvTextSecondary, fontSize = 11.sp, maxLines = 1)
              }
              if (bm.note.isNotBlank()) {
                Text(bm.note, color = TvTextMuted, fontSize = 10.sp, fontStyle = FontStyle.Italic, maxLines = 2)
              }
              Text(dateStr, color = TvTextMuted, fontSize = 9.sp)
            }

            IconButton(
              onClick = { onDeleteBookmark(bm) },
              modifier = Modifier.size(32.dp).testTag("drawer_delete_bookmark_${bm.id}")
            ) {
              Icon(Icons.Default.Delete, contentDescription = "Delete", tint = TvRoseAccent.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NotesTabContent(
  highlights: List<Highlight>,
  book: Book,
  currentPage: Int,
  searchQuery: String,
  viewModel: AppViewModel,
  onSelectHighlight: (Highlight) -> Unit
) {
  val filteredHighlights = remember(highlights, searchQuery) {
    if (searchQuery.isBlank()) highlights else highlights.filter {
      it.textSnippet.contains(searchQuery, ignoreCase = true) || it.note.contains(searchQuery, ignoreCase = true)
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Top Action Bar for Notes Tab: Export to Markdown & PDF
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "${highlights.size} highlights",
        color = TvTextMuted,
        fontSize = 11.sp
      )

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TvSecondaryButton(
          text = ".MD",
          icon = Icons.Default.FileDownload,
          onClick = { viewModel.exportBookNotes(book) },
          testTag = "btn_export_notes_md"
        )
        TvSecondaryButton(
          text = ".PDF",
          icon = Icons.Default.PictureAsPdf,
          onClick = { viewModel.exportBookNotesPdf(book) },
          testTag = "btn_export_notes_pdf"
        )
      }
    }

    if (filteredHighlights.isEmpty()) {
      EmptyDrawerState(
        icon = Icons.Default.Highlight,
        title = if (searchQuery.isNotBlank()) "No annotations match '$searchQuery'" else "No Highlights or Notes Yet",
        subtitle = "Tap any paragraph while reading to highlight text and attach notes"
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        items(filteredHighlights, key = { it.id }) { hl ->
          val isCurrent = hl.page == currentPage
          val color = Color(hl.color.hexColor)

          TvFocusableCard(
            onClick = { onSelectHighlight(hl) },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("drawer_highlight_${hl.id}")
          ) { _ ->
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(if (isCurrent) color.copy(alpha = 0.15f) else Color.Transparent)
                .padding(12.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(8.dp)
                      .clip(CircleShape)
                      .background(color)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Page ${hl.page} • ${hl.color.displayName}",
                    color = color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }

                IconButton(
                  onClick = { viewModel.removeHighlight(hl.id) },
                  modifier = Modifier.size(28.dp).testTag("delete_highlight_${hl.id}")
                ) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete", tint = TvRoseAccent, modifier = Modifier.size(14.dp))
                }
              }

              Spacer(modifier = Modifier.height(4.dp))

              Text(
                text = "\"${hl.textSnippet}\"",
                color = TvTextPrimary,
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
              )

              if (hl.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(TvSurfaceHighlight)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                  Text(
                    text = "Note: ${hl.note}",
                    color = TvAmberGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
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

@Composable
private fun EmptyDrawerState(
  icon: ImageVector,
  title: String,
  subtitle: String
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(icon, contentDescription = null, tint = TvTextMuted, modifier = Modifier.size(40.dp))
      Spacer(modifier = Modifier.height(10.dp))
      Text(title, color = TvTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
      Spacer(modifier = Modifier.height(4.dp))
      Text(subtitle, color = TvTextSecondary, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
  }
}
