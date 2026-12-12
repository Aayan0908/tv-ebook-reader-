package com.example.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Book
import com.example.data.model.BookFormat
import com.example.ui.components.AppWindowSize
import com.example.ui.components.TvButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvSecondaryButton
import com.example.ui.components.rememberWindowSize
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.Screen

@Composable
fun LibraryScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier
) {
  BackHandler {
    viewModel.navigateBack()
  }

  val generalSettings by viewModel.generalSettings.collectAsState()
  val readingPositions by viewModel.readingPositions.collectAsState()
  val libraryBooksFromRoom by viewModel.libraryBooks.collectAsState()
  val inMemoryBooks by viewModel.books.collectAsState()
  val isAutoTagging by viewModel.isAutoTagging.collectAsState()

  var searchQuery by remember { mutableStateOf("") }
  var selectedFormat by remember { mutableStateOf<BookFormat?>(null) }
  var selectedBookForDetails by remember { mutableStateOf<Book?>(null) }

  // Use Room database books if available, falling back to repository books
  val activeBooks = if (libraryBooksFromRoom.isNotEmpty() || searchQuery.isNotEmpty()) {
    libraryBooksFromRoom
  } else {
    inMemoryBooks
  }

  val readingPositionMap = remember(readingPositions) {
    readingPositions.associateBy { it.bookId }
  }

  val filteredBooks = remember(activeBooks, selectedFormat) {
    if (selectedFormat == null) activeBooks else activeBooks.filter { it.format == selectedFormat }
  }

  // Standard Android Activity Result API file picker for local storage / USB ebook files
  val filePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenMultipleDocuments()
  ) { uris ->
    if (uris.isNotEmpty()) {
      uris.forEach { uri ->
        viewModel.importFromContentUri(uri)
      }
      viewModel.showFeedback("Importing ${uris.size} ebook file(s) into Library...")
    }
  }

  // Android TV Focus Navigation System
  val searchFocusRequester = remember { FocusRequester() }
  val gridState = rememberLazyGridState()
  val bookFocusRequesters = remember(filteredBooks.size) {
    List(filteredBooks.size) { FocusRequester() }
  }

  // Auto-focus first item on screen start for TV users
  LaunchedEffect(Unit) {
    if (filteredBooks.isNotEmpty()) {
      runCatching { bookFocusRequesters.firstOrNull()?.requestFocus() }
    } else {
      runCatching { searchFocusRequester.requestFocus() }
    }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(TvBackground)
      .testTag("library_screen")
  ) {
    val windowSize = rememberWindowSize()
    val isCompact = windowSize == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // Adaptive Header Bar
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = hPad, vertical = if (isCompact) 12.dp else 16.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = { viewModel.navigateBack() },
            modifier = Modifier.testTag("library_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = TvTextPrimary
            )
          }

          Spacer(modifier = Modifier.width(6.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "My Library",
              color = TvTextPrimary,
              fontSize = if (isCompact) 20.sp else 22.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "${filteredBooks.size} books in library",
              color = TvTextSecondary,
              fontSize = 12.sp
            )
          }

          if (!isCompact) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TvSecondaryButton(
                text = if (isAutoTagging) "Tagging..." else "AI Auto-Tag",
                icon = Icons.Default.AutoAwesome,
                onClick = { if (!isAutoTagging) viewModel.autoTagAllBooks() },
                testTag = "btn_library_ai_autotag"
              )

              TvSecondaryButton(
                text = "Import Files",
                icon = Icons.Default.FolderOpen,
                onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                testTag = "btn_library_import_picker"
              )

              TvSecondaryButton(
                text = "SMB Network",
                icon = Icons.Default.Cloud,
                onClick = { viewModel.navigateTo(Screen.SmbShares) },
                testTag = "btn_library_smb_nav"
              )

              TvButton(
                text = "Sources",
                icon = Icons.Default.Add,
                onClick = { viewModel.navigateTo(Screen.Sources) },
                testTag = "btn_library_add_books"
              )
            }
          }
        }

        if (isCompact) {
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            TvButton(
              text = "Sources",
              icon = Icons.Default.Add,
              onClick = { viewModel.navigateTo(Screen.Sources) },
              testTag = "btn_library_add_books"
            )
            TvSecondaryButton(
              text = "Import",
              icon = Icons.Default.FolderOpen,
              onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
              testTag = "btn_library_import_picker"
            )
            TvSecondaryButton(
              text = if (isAutoTagging) "Tagging..." else "AI Auto-Tag",
              icon = Icons.Default.AutoAwesome,
              onClick = { if (!isAutoTagging) viewModel.autoTagAllBooks() },
              testTag = "btn_library_ai_autotag"
            )
            TvSecondaryButton(
              text = "SMB",
              icon = Icons.Default.Cloud,
              onClick = { viewModel.navigateTo(Screen.SmbShares) },
              testTag = "btn_library_smb_nav"
            )
          }
        }
      }

      // Offline Mode Status Banner
      if (generalSettings.isOfflineMode) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(TvAmberGlow.copy(alpha = 0.12f))
            .border(1.dp, TvAmberPrimary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.WifiOff,
            contentDescription = null,
            tint = TvAmberGlow,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Force Offline Mode Active — Network requests blocked. Local document libraries and USB storage are fully functional.",
            color = TvAmberGlow,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }

      // Room Database Search Bar (Title, File Path, Author)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = hPad, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = {
            searchQuery = it
            viewModel.setLibrarySearchQuery(it)
          },
          placeholder = { Text("Filter books by title or path...", color = TvTextMuted) },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TvTextSecondary) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = {
                  searchQuery = ""
                  viewModel.setLibrarySearchQuery("")
                },
                modifier = Modifier.testTag("library_search_clear")
              ) {
                Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = TvTextMuted)
              }
            }
          },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = TvSurfaceHighlight,
            unfocusedContainerColor = TvSurface,
            focusedBorderColor = TvAmberPrimary,
            unfocusedBorderColor = TvBorderSubtle,
            focusedTextColor = TvTextPrimary,
            unfocusedTextColor = TvTextPrimary
          ),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .focusRequester(searchFocusRequester)
            .onKeyEvent { keyEvent ->
              if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                if (filteredBooks.isNotEmpty()) {
                  bookFocusRequesters.firstOrNull()?.requestFocus()
                  true
                } else false
              } else false
            }
            .testTag("library_search_input")
        )
      }

      // Format Filter Chips (Horizontally scrollable for narrow phones)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = hPad, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        FilterChip(
          selected = selectedFormat == null,
          onClick = { selectedFormat = null },
          label = { Text("All (${activeBooks.size})") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = TvAmberPrimary,
            selectedLabelColor = TvBackground,
            containerColor = TvSurface,
            labelColor = TvTextSecondary
          ),
          border = FilterChipDefaults.filterChipBorder(
            borderColor = TvBorderSubtle,
            selectedBorderColor = TvAmberPrimary,
            enabled = true,
            selected = selectedFormat == null
          )
        )

        listOf(BookFormat.EPUB, BookFormat.PDF, BookFormat.TXT, BookFormat.CBZ).forEach { format ->
          val count = activeBooks.count { it.format == format }
          FilterChip(
            selected = selectedFormat == format,
            onClick = { selectedFormat = if (selectedFormat == format) null else format },
            label = { Text("${format.name} ($count)") },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = TvAmberPrimary,
              selectedLabelColor = TvBackground,
              containerColor = TvSurface,
              labelColor = TvTextSecondary
            ),
            border = FilterChipDefaults.filterChipBorder(
              borderColor = TvBorderSubtle,
              selectedBorderColor = TvAmberPrimary,
              enabled = true,
              selected = selectedFormat == format
            )
          )
        }
      }

    // Books Grid
    if (filteredBooks.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(32.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center
        ) {
          Icon(
            imageVector = Icons.Default.Book,
            contentDescription = null,
            tint = TvTextMuted,
            modifier = Modifier.size(56.dp)
          )
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = if (searchQuery.isNotBlank()) "No books match '$searchQuery' in Room database" else "Your library is empty",
            color = TvTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = if (searchQuery.isNotBlank()) "Try clearing your search query" else "Add books from SMB network shares, USB drives, or web sources",
            color = TvTextSecondary,
            fontSize = 14.sp
          )
          Spacer(modifier = Modifier.height(16.dp))
          if (searchQuery.isNotBlank()) {
            TvButton(
              text = "Clear Search",
              onClick = {
                searchQuery = ""
                viewModel.setLibrarySearchQuery("")
              }
            )
          } else {
            TvButton(
              text = "Browse Sources",
              icon = Icons.Default.Folder,
              onClick = { viewModel.navigateTo(Screen.Sources) }
            )
          }
        }
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (isCompact) 142.dp else 160.dp),
        state = gridState,
        contentPadding = PaddingValues(hPad),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 12.dp else 16.dp),
        modifier = Modifier
          .fillMaxSize()
          .testTag("library_books_grid")
      ) {
        itemsIndexed(filteredBooks, key = { _, book -> book.id }) { index, book ->
          val savedPos = readingPositionMap[book.id]
          val curPage = savedPos?.lastPage ?: book.currentPage
          val totPages = savedPos?.totalPages ?: book.totalPages
          val progressPct = savedPos?.progressPercentage ?: (book.progress * 100f)
          val cardFocusRequester = bookFocusRequesters.getOrNull(index) ?: remember { FocusRequester() }

          TvFocusableCard(
            onClick = { viewModel.openBook(book) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .aspectRatio(0.68f)
              .focusRequester(cardFocusRequester)
              .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                  when (keyEvent.key) {
                    Key.DirectionRight -> {
                      if (index < filteredBooks.size - 1) {
                        bookFocusRequesters.getOrNull(index + 1)?.requestFocus()
                        true
                      } else false
                    }
                    Key.DirectionLeft -> {
                      if (index > 0) {
                        bookFocusRequesters.getOrNull(index - 1)?.requestFocus()
                        true
                      } else false
                    }
                    Key.DirectionUp -> {
                      if (index < 4) {
                        searchFocusRequester.requestFocus()
                        true
                      } else false
                    }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                      viewModel.openBook(book)
                      true
                    }
                    else -> false
                  }
                } else false
              }
              .testTag("book_card_${book.id}")
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
            ) {
              // Simulated Cover Art with format tag
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(1f)
                  .clip(RoundedCornerShape(8.dp))
                  .background(
                    runCatching { Color(android.graphics.Color.parseColor(book.coverColorHex)) }
                      .getOrDefault(Color(0xFF1E293B))
                  ),
                contentAlignment = Alignment.Center
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.padding(8.dp)
                ) {
                  Text(
                    text = book.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Serif,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = book.author,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                // Format + KodicsMAX Reading Status badges
                Row(
                  modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(4.dp))
                      .background(Color.Black.copy(alpha = 0.65f))
                      .padding(horizontal = 6.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = book.format.name,
                      color = TvAmberGlow,
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }

                  val statusLabel = when {
                    progressPct >= 99f -> "COMPLETE"
                    curPage > 1 || progressPct > 1f -> "IN PROGRESS"
                    else -> "UNREAD"
                  }
                  val statusColor = when (statusLabel) {
                    "COMPLETE" -> Color(0xFF10B981)
                    "IN PROGRESS" -> TvAmberGlow
                    else -> Color(0xFF38BDF8)
                  }
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(4.dp))
                      .background(Color.Black.copy(alpha = 0.72f))
                      .padding(horizontal = 5.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = statusLabel,
                      color = statusColor,
                      fontSize = 8.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }

                if (book.source == com.example.data.model.BookSourceType.KODI ||
                  book.source == com.example.data.model.BookSourceType.KVIEWER
                ) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.BottomStart)
                      .padding(6.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .background(Color(0xCC0284C7))
                      .padding(horizontal = 5.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = book.source.name,
                      color = Color.White,
                      fontSize = 8.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }

                // Context Options Button
                IconButton(
                  onClick = { selectedBookForDetails = book },
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(40.dp)
                    .testTag("book_menu_${book.id}")
                ) {
                  Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Details",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }

              Spacer(modifier = Modifier.height(8.dp))

              // Metadata & Optional Reading Progress Percentage (Room database backed)
              Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = book.title,
                  color = TvTextPrimary,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  fontFamily = FontFamily.Serif,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )

                Text(
                  text = book.author,
                  color = TvTextMuted,
                  fontSize = 11.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )

                if (book.genres.isNotEmpty()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    book.genres.take(2).forEach { genre ->
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(4.dp))
                          .background(TvAmberPrimary.copy(alpha = 0.16f))
                          .padding(horizontal = 5.dp, vertical = 1.dp)
                      ) {
                        Text(
                          text = genre,
                          color = TvAmberGlow,
                          fontSize = 9.sp,
                          fontWeight = FontWeight.SemiBold,
                          maxLines = 1
                        )
                      }
                    }
                  }
                }

                // Toggleable Reading Progress Percentage
                if (generalSettings.showProgressPercentage) {
                  Spacer(modifier = Modifier.height(6.dp))

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "Pg $curPage/$totPages",
                      color = TvTextSecondary,
                      fontSize = 10.sp
                    )
                    Text(
                      text = String.format(java.util.Locale.US, "%.0f%%", progressPct),
                      color = TvAmberGlow,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }

                  Spacer(modifier = Modifier.height(3.dp))

                  LinearProgressIndicator(
                    progress = { (progressPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(3.dp)
                      .clip(RoundedCornerShape(2.dp)),
                    color = TvAmberGlow,
                    trackColor = TvSurfaceVariant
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

  // Book Details Modal
  if (selectedBookForDetails != null) {
    val b = selectedBookForDetails!!
    val savedPos = readingPositionMap[b.id]
    val lastPg = savedPos?.lastPage ?: b.currentPage
    val totPgs = savedPos?.totalPages ?: b.totalPages
    val pct = savedPos?.progressPercentage ?: (b.progress * 100f)

    AlertDialog(
      onDismissRequest = { selectedBookForDetails = null },
      containerColor = TvSurface,
      title = {
        Text(b.title, color = TvTextPrimary, fontFamily = FontFamily.Serif)
      },
      text = {
        Column {
          Text("Author: ${b.author}", color = TvTextSecondary)
          Spacer(modifier = Modifier.height(4.dp))
          Text("Format: ${b.format.displayName}", color = TvTextSecondary)
          Spacer(modifier = Modifier.height(4.dp))
          Text("File: ${b.fileUri}", color = TvTextMuted, fontSize = 11.sp)
          Spacer(modifier = Modifier.height(4.dp))
          Text("Room Reading Position: Page $lastPg of $totPgs (${String.format(java.util.Locale.US, "%.0f%%", pct)})", color = TvAmberGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Genres: ${if (b.genres.isEmpty()) "Uncategorized" else b.genres.joinToString(", ")}",
              color = Color(0xFF38BDF8),
              fontSize = 11.sp,
              modifier = Modifier.weight(1f)
            )
            TextButton(
              onClick = {
                viewModel.autoTagBook(b)
                selectedBookForDetails = null
              },
              modifier = Modifier.testTag("btn_book_detail_autotag")
            ) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("AI Tag", color = TvAmberGlow, fontSize = 11.sp)
            }
          }
          if (b.synopsis.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(b.synopsis, color = TvTextPrimary, fontSize = 12.sp, maxLines = 4)
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val toOpen = b
            selectedBookForDetails = null
            viewModel.openBook(toOpen)
          }
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TvAmberGlow)
          Spacer(modifier = Modifier.width(4.dp))
          Text("Read (Resume Page $lastPg)", color = TvAmberGlow)
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            val toDelete = b.id
            selectedBookForDetails = null
            viewModel.deleteBook(toDelete)
          }
        ) {
          Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Delete", color = Color(0xFFEF4444))
        }
      }
    )
  }
}
