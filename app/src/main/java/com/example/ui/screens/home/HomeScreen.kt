package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Book
import com.example.ui.components.AppWindowSize
import com.example.ui.components.BookCover
import com.example.ui.components.TvButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvFormatBadge
import com.example.ui.components.TvSectionHeader
import com.example.ui.components.rememberWindowSize
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvCyanSecondary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.Screen
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

private fun FocusRequester.safeRequestFocus(): Boolean {
  return runCatching {
    requestFocus()
    true
  }.getOrDefault(false)
}

@Composable
fun HomeScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier,
  onRequestSignIn: () -> Unit = {}
) {
  val books by viewModel.books.collectAsState()
  val smbShares by viewModel.smbShares.collectAsState()
  val lastReadBook = books.maxByOrNull { it.lastReadTimestamp }

  val verticalListState = rememberLazyListState()
  val carouselListState = rememberLazyListState()
  val coroutineScope = rememberCoroutineScope()

  // Explicit FocusRequester hierarchy for predictable Android TV D-pad traversal
  val cloudSyncFocus = remember { FocusRequester() }
  val settingsBtnFocus = remember { FocusRequester() }
  val heroResumeFocus = remember { FocusRequester() }

  val navLibraryFocus = remember { FocusRequester() }
  val navSmbFocus = remember { FocusRequester() }
  val navSourcesFocus = remember { FocusRequester() }

  val navStatsFocus = remember { FocusRequester() }
  val navNotesFocus = remember { FocusRequester() }
  val navOpdsFocus = remember { FocusRequester() }
  val navKodiFocus = remember { FocusRequester() }

  val carouselFocusRequesters = remember(books.size) {
    List(books.size) { FocusRequester() }
  }

  LaunchedEffect(lastReadBook != null) {
    yield()
    if (lastReadBook != null) {
      heroResumeFocus.safeRequestFocus()
    } else {
      navLibraryFocus.safeRequestFocus()
    }
  }

  fun moveToQuickNavRow1() {
    coroutineScope.launch {
      verticalListState.animateScrollToItem(if (lastReadBook != null) 2 else 1)
      navLibraryFocus.safeRequestFocus()
    }
  }

  fun moveToHeroOrHeader() {
    coroutineScope.launch {
      if (lastReadBook != null) {
        verticalListState.animateScrollToItem(1)
        heroResumeFocus.safeRequestFocus()
      } else {
        verticalListState.animateScrollToItem(0)
        cloudSyncFocus.safeRequestFocus()
      }
    }
  }

  fun moveToCarouselAt(index: Int) {
    if (carouselFocusRequesters.isEmpty()) return
    val clamped = index.coerceIn(0, carouselFocusRequesters.lastIndex)
    coroutineScope.launch {
      verticalListState.animateScrollToItem(if (lastReadBook != null) 4 else 3)
      carouselListState.animateScrollToItem(clamped)
      carouselFocusRequesters[clamped].safeRequestFocus()
    }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(TvBackground)
  ) {
    val windowSize = rememberWindowSize()
    val isCompact = windowSize == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    LazyColumn(
      state = verticalListState,
      modifier = Modifier
        .fillMaxSize()
        .onKeyEvent { event ->
          if (event.type == KeyEventType.KeyDown) {
            when (event.key) {
              Key.Menu -> {
                viewModel.navigateTo(Screen.Settings)
                true
              }
              Key.Bookmark -> {
                viewModel.navigateTo(Screen.Library)
                true
              }
              else -> false
            }
          } else false
        }
        .testTag("home_screen"),
      contentPadding = PaddingValues(bottom = 32.dp)
    ) {
      // Top Bar / Brand Header
      item {
        HomeHeader(
          viewModel = viewModel,
          isCompact = isCompact,
          cloudSyncFocus = cloudSyncFocus,
          settingsBtnFocus = settingsBtnFocus,
          onNavigateDown = { moveToHeroOrHeader() },
          onRequestSignIn = onRequestSignIn
        )
      }

      // Hero Continue Reading Card
      if (lastReadBook != null) {
        item {
          HeroContinueReading(
            book = lastReadBook,
            isCompact = isCompact,
            onResumeClick = { viewModel.openBook(lastReadBook) },
            modifier = Modifier
              .focusRequester(heroResumeFocus)
              .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                  Key.DirectionUp -> {
                    coroutineScope.launch { verticalListState.animateScrollToItem(0) }
                    cloudSyncFocus.safeRequestFocus()
                    true
                  }
                  Key.DirectionDown -> {
                    moveToQuickNavRow1()
                    true
                  }
                  Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                    viewModel.openBook(lastReadBook)
                    true
                  }
                  else -> false
                }
              }
          )
        }
      }

      // Quick Hub Navigation Cards
      item {
        val verifiedSharesCount = smbShares.count { it.isVerified }

        TvSectionHeader(
          title = "Sources & Library",
          subtitle = "Browse network shares, USB storage, and public domain books",
          modifier = Modifier.padding(horizontal = hPad, vertical = 8.dp)
        )

        if (isCompact) {
          // 2-column grid on Compact phones for comfortable tap targets without cramping
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = hPad, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              QuickNavCard(
                title = "Library",
                subtitle = "${books.size} Books",
                icon = Icons.Default.Book,
                accentColor = TvAmberPrimary,
                onClick = { viewModel.navigateTo(Screen.Library) },
                modifier = Modifier
                  .weight(1f)
                  .focusRequester(navLibraryFocus),
                testTag = "nav_card_library"
              )

              QuickNavCard(
                title = "SMB Shares",
                subtitle = if (verifiedSharesCount > 0) "$verifiedSharesCount Connected" else "Configure NAS",
                icon = Icons.Default.Cloud,
                accentColor = TvCyanSecondary,
                onClick = { viewModel.navigateTo(Screen.SmbShares) },
                modifier = Modifier
                  .weight(1f)
                  .focusRequester(navSmbFocus),
                testTag = "nav_card_smb"
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              QuickNavCard(
                title = "Sources",
                subtitle = "Web, USB & Books",
                icon = Icons.Default.Usb,
                accentColor = TvEmeraldAccent,
                onClick = { viewModel.navigateTo(Screen.Sources) },
                modifier = Modifier
                  .weight(1f)
                  .focusRequester(navSourcesFocus),
                testTag = "nav_card_sources"
              )

              QuickNavCard(
                title = "Reading Stats",
                subtitle = "Velocity & Streaks",
                icon = Icons.Default.BarChart,
                accentColor = TvAmberGlow,
                onClick = { viewModel.navigateTo(Screen.Stats) },
                modifier = Modifier
                  .weight(1f)
                  .focusRequester(navStatsFocus),
                testTag = "nav_card_stats"
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              QuickNavCard(
                title = "Notes & Quotes",
                subtitle = "Highlights",
                icon = Icons.Default.EditNote,
                accentColor = Color(0xFFF472B6),
                onClick = { viewModel.navigateTo(Screen.NotesDashboard) },
                modifier = Modifier
                  .weight(1f)
                  .focusRequester(navNotesFocus),
                testTag = "nav_card_notes"
              )

              QuickNavCard(
                title = "OPDS Catalogs",
                subtitle = "Calibre Feeds",
                icon = Icons.Default.Folder,
                accentColor = Color(0xFF38BDF8),
                onClick = { viewModel.navigateTo(Screen.Opds) },
                modifier = Modifier
                  .weight(1f)
                  .focusRequester(navOpdsFocus),
                testTag = "nav_card_opds"
              )
            }

            QuickNavCard(
              title = "Kodi, KodicsMAX & K-Viewer",
              subtitle = "Media Host, Comics & Manga Providers",
              icon = Icons.Default.Tv,
              accentColor = Color(0xFF0284C7),
              onClick = { viewModel.navigateTo(Screen.Kodi) },
              modifier = Modifier
                .fillMaxWidth()
                .focusRequester(navKodiFocus),
              testTag = "nav_card_kodi"
            )
          }
        } else {
          // 3-column TV & Tablet hub rows
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = hPad, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            QuickNavCard(
              title = "Library",
              subtitle = "${books.size} Books",
              icon = Icons.Default.Book,
              accentColor = TvAmberPrimary,
              onClick = { viewModel.navigateTo(Screen.Library) },
              modifier = Modifier
                .weight(1f)
                .focusRequester(navLibraryFocus)
                .onKeyEvent { event ->
                  if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                  when (event.key) {
                    Key.DirectionUp -> { moveToHeroOrHeader(); true }
                    Key.DirectionDown -> navStatsFocus.safeRequestFocus()
                    Key.DirectionRight -> navSmbFocus.safeRequestFocus()
                    else -> false
                  }
                },
              testTag = "nav_card_library"
            )

            QuickNavCard(
              title = "SMB Shares",
              subtitle = if (verifiedSharesCount > 0) "$verifiedSharesCount Connected" else "Configure NAS",
              icon = Icons.Default.Cloud,
              accentColor = TvCyanSecondary,
              onClick = { viewModel.navigateTo(Screen.SmbShares) },
              modifier = Modifier
                .weight(1f)
                .focusRequester(navSmbFocus)
                .onKeyEvent { event ->
                  if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                  when (event.key) {
                    Key.DirectionUp -> { moveToHeroOrHeader(); true }
                    Key.DirectionDown -> navNotesFocus.safeRequestFocus()
                    Key.DirectionLeft -> navLibraryFocus.safeRequestFocus()
                    Key.DirectionRight -> navSourcesFocus.safeRequestFocus()
                    else -> false
                  }
                },
              testTag = "nav_card_smb"
            )

            QuickNavCard(
              title = "Sources & Storage",
              subtitle = "Websites, USB & Gutenberg",
              icon = Icons.Default.Usb,
              accentColor = TvEmeraldAccent,
              onClick = { viewModel.navigateTo(Screen.Sources) },
              modifier = Modifier
                .weight(1f)
                .focusRequester(navSourcesFocus)
                .onKeyEvent { event ->
                  if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                  when (event.key) {
                    Key.DirectionUp -> { moveToHeroOrHeader(); true }
                    Key.DirectionDown -> navOpdsFocus.safeRequestFocus()
                    Key.DirectionLeft -> navSmbFocus.safeRequestFocus()
                    else -> false
                  }
                },
              testTag = "nav_card_sources"
            )
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = hPad, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            QuickNavCard(
              title = "Reading Stats",
              subtitle = "Velocity & Streaks",
              icon = Icons.Default.BarChart,
              accentColor = TvAmberGlow,
              onClick = { viewModel.navigateTo(Screen.Stats) },
              modifier = Modifier
                .weight(1f)
                .focusRequester(navStatsFocus)
                .onKeyEvent { event ->
                  if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                  when (event.key) {
                    Key.DirectionUp -> navLibraryFocus.safeRequestFocus()
                    Key.DirectionRight -> navNotesFocus.safeRequestFocus()
                    Key.DirectionDown -> navKodiFocus.safeRequestFocus()
                    else -> false
                  }
                },
              testTag = "nav_card_stats"
            )

            QuickNavCard(
              title = "Notes & Quotes",
              subtitle = "Central Highlights",
              icon = Icons.Default.EditNote,
              accentColor = Color(0xFFF472B6),
              onClick = { viewModel.navigateTo(Screen.NotesDashboard) },
              modifier = Modifier
                .weight(1f)
                .focusRequester(navNotesFocus)
                .onKeyEvent { event ->
                  if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                  when (event.key) {
                    Key.DirectionUp -> navSmbFocus.safeRequestFocus()
                    Key.DirectionLeft -> navStatsFocus.safeRequestFocus()
                    Key.DirectionRight -> navOpdsFocus.safeRequestFocus()
                    Key.DirectionDown -> navKodiFocus.safeRequestFocus()
                    else -> false
                  }
                },
              testTag = "nav_card_notes"
            )

            QuickNavCard(
              title = "OPDS Catalogs",
              subtitle = "Calibre Feeds",
              icon = Icons.Default.Folder,
              accentColor = Color(0xFF38BDF8),
              onClick = { viewModel.navigateTo(Screen.Opds) },
              modifier = Modifier
                .weight(1f)
                .focusRequester(navOpdsFocus)
                .onKeyEvent { event ->
                  if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                  when (event.key) {
                    Key.DirectionUp -> navSourcesFocus.safeRequestFocus()
                    Key.DirectionLeft -> navNotesFocus.safeRequestFocus()
                    Key.DirectionDown -> navKodiFocus.safeRequestFocus()
                    else -> false
                  }
                },
              testTag = "nav_card_opds"
            )
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = hPad, vertical = 6.dp)
          ) {
            QuickNavCard(
              title = "Kodi, KodicsMAX & K-Viewer",
              subtitle = "JSON-RPC Media Host, Comic Archives & Manga Providers",
              icon = Icons.Default.Tv,
              accentColor = Color(0xFF0284C7),
              onClick = { viewModel.navigateTo(Screen.Kodi) },
              modifier = Modifier
                .fillMaxWidth()
                .focusRequester(navKodiFocus)
                .onKeyEvent { event ->
                  if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                  when (event.key) {
                    Key.DirectionUp -> navNotesFocus.safeRequestFocus()
                    Key.DirectionDown -> { moveToCarouselAt(0); carouselFocusRequesters.isNotEmpty() }
                    else -> false
                  }
                },
              testTag = "nav_card_kodi"
            )
          }
        }
      }

      // Recent Books Carousel
      if (books.isNotEmpty()) {
        item {
          Spacer(modifier = Modifier.height(16.dp))
          TvSectionHeader(
            title = "Your Collection",
            subtitle = if (isCompact) "Tap any book to start reading" else "Select a book with D-pad or click to open",
            actionText = "View All (${books.size})",
            onActionClick = { viewModel.navigateTo(Screen.Library) },
            modifier = Modifier.padding(horizontal = hPad)
          )
        }

        item {
          LazyRow(
            state = carouselListState,
            contentPadding = PaddingValues(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 12.dp else 16.dp),
            modifier = Modifier.padding(vertical = 12.dp)
          ) {
            itemsIndexed(books, key = { _, book -> book.id }) { index, book ->
              val itemFocus = carouselFocusRequesters.getOrNull(index)
              BookCarouselItem(
                book = book,
                isCompact = isCompact,
                onClick = { viewModel.openBook(book) },
                modifier = Modifier
                  .let { base -> if (itemFocus != null) base.focusRequester(itemFocus) else base }
                  .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (event.key) {
                      Key.DirectionUp -> {
                        navKodiFocus.safeRequestFocus()
                        true
                      }
                      Key.DirectionLeft -> {
                        if (index > 0) {
                          moveToCarouselAt(index - 1)
                          true
                        } else false
                      }
                      Key.DirectionRight -> {
                        if (index < books.lastIndex) {
                          moveToCarouselAt(index + 1)
                          true
                        } else false
                      }
                      Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        viewModel.openBook(book)
                        true
                      }
                      else -> false
                    }
                  }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HomeHeader(
  viewModel: AppViewModel,
  isCompact: Boolean,
  cloudSyncFocus: FocusRequester,
  settingsBtnFocus: FocusRequester,
  onNavigateDown: () -> Unit,
  onRequestSignIn: () -> Unit
) {
  val syncStatus by viewModel.cloudSyncManager.syncStatus.collectAsState()
  val hPad = if (isCompact) 16.dp else 24.dp

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = hPad, vertical = if (isCompact) 14.dp else 20.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(if (isCompact) 38.dp else 44.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(TvAmberPrimary.copy(alpha = 0.2f))
        .border(1.5.dp, TvAmberGlow, RoundedCornerShape(10.dp)),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.Default.Book,
        contentDescription = null,
        tint = TvAmberGlow,
        modifier = Modifier.size(if (isCompact) 20.dp else 24.dp)
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "TV Reader",
        color = TvTextPrimary,
        fontSize = if (isCompact) 20.sp else 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = if (isCompact) "Phones, tablets & TV" else "Built for your couch, tablet, and phone",
        color = TvTextSecondary,
        fontSize = if (isCompact) 11.sp else 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    val isSignedIn = syncStatus.isCloudConnected
    val accountLabel = if (isSignedIn) {
      syncStatus.accountDisplayName.ifBlank {
        syncStatus.accountEmail.substringBefore('@').ifBlank { "Account" }
      }
    } else {
      if (isCompact) "Guest" else "Guest Mode"
    }
    val statusSubLabel = when {
      !isSignedIn -> if (isCompact) "Local" else "Local • Sign in to Sync"
      syncStatus.isSyncing -> "Syncing..."
      syncStatus.errorMessage != null -> "Sync error"
      else -> if (isCompact) "${syncStatus.syncedBooksCount} synced" else "${syncStatus.syncedBooksCount} synced • Tap to sync"
    }

    TvFocusableCard(
      onClick = {
        if (isSignedIn) {
          viewModel.triggerCloudSync()
        } else {
          onRequestSignIn()
        }
      },
      modifier = Modifier
        .height(48.dp)
        .widthIn(max = if (isCompact) 136.dp else 240.dp)
        .focusRequester(cloudSyncFocus)
        .onKeyEvent { event ->
          if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
          when (event.key) {
            Key.DirectionRight -> settingsBtnFocus.safeRequestFocus()
            Key.DirectionDown -> { onNavigateDown(); true }
            else -> false
          }
        }
        .testTag("home_cloud_sync_button"),
      shape = RoundedCornerShape(10.dp)
    ) {
      Row(
        modifier = Modifier.padding(horizontal = if (isCompact) 10.dp else 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (isSignedIn && syncStatus.accountPhotoUrl.isNotBlank()) {
          AsyncImage(
            model = syncStatus.accountPhotoUrl,
            contentDescription = "Google account profile picture",
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape)
          )
        } else {
          Icon(
            imageVector = if (syncStatus.isSyncing) Icons.Default.CloudSync else Icons.Default.CloudDone,
            contentDescription = if (isSignedIn) "Cloud Sync" else "Guest Local Mode",
            tint = when {
              !isSignedIn -> TvAmberGlow
              syncStatus.errorMessage != null -> Color(0xFFFCA5A5)
              else -> TvEmeraldAccent
            },
            modifier = Modifier.size(18.dp)
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Column {
          Text(
            text = accountLabel,
            color = TvTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = statusSubLabel,
            color = TvTextMuted,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }

    Spacer(modifier = Modifier.width(8.dp))

    TvFocusableCard(
      onClick = { viewModel.navigateTo(Screen.Settings) },
      modifier = Modifier
        .size(48.dp)
        .focusRequester(settingsBtnFocus)
        .onKeyEvent { event ->
          if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
          when (event.key) {
            Key.DirectionLeft -> cloudSyncFocus.safeRequestFocus()
            Key.DirectionDown -> { onNavigateDown(); true }
            else -> false
          }
        }
        .testTag("home_settings_button"),
      shape = RoundedCornerShape(10.dp)
    ) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Settings,
          contentDescription = "Settings",
          tint = TvTextPrimary,
          modifier = Modifier.size(22.dp)
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroContinueReading(
  book: Book,
  isCompact: Boolean,
  onResumeClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val hPad = if (isCompact) 16.dp else 24.dp
  TvFocusableCard(
    onClick = onResumeClick,
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = hPad, vertical = 10.dp)
      .testTag("hero_continue_reading"),
    shape = RoundedCornerShape(16.dp),
    backgroundColor = TvSurface
  ) { _ ->
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            listOf(
              TvSurface,
              TvSurfaceVariant.copy(alpha = 0.8f),
              Color(0xFF1E293B).copy(alpha = 0.6f)
            )
          )
        )
        .padding(if (isCompact) 14.dp else 20.dp)
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          BookCover(
            book = book,
            width = if (isCompact) 72.dp else 90.dp,
            height = if (isCompact) 104.dp else 130.dp
          )

          Spacer(modifier = Modifier.width(if (isCompact) 14.dp else 20.dp))

          Column(modifier = Modifier.weight(1f)) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(TvAmberPrimary.copy(alpha = 0.2f))
                  .padding(horizontal = 8.dp, vertical = 3.dp)
              ) {
                Text(
                  text = "CONTINUE READING",
                  color = TvAmberGlow,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp
                )
              }
              TvFormatBadge(format = book.format)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
              text = book.title,
              color = TvTextPrimary,
              fontSize = if (isCompact) 17.sp else 20.sp,
              fontWeight = FontWeight.Bold,
              fontFamily = FontFamily.Serif,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )

            Text(
              text = book.author,
              color = TvTextSecondary,
              fontSize = 13.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "Page ${book.currentPage} of ${book.totalPages}",
                  color = TvTextSecondary,
                  fontSize = 12.sp
                )
                Text(
                  text = "${(book.progress * 100).toInt()}%",
                  color = TvAmberGlow,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              LinearProgressIndicator(
                progress = { book.progress },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
                color = TvAmberGlow,
                trackColor = TvSurfaceVariant
              )
            }

            if (!isCompact) {
              Spacer(modifier = Modifier.height(14.dp))
              TvButton(
                text = "Resume Reading (OK / Select)",
                onClick = onResumeClick,
                icon = Icons.Default.PlayArrow,
                testTag = "btn_resume_reading"
              )
            }
          }
        }

        if (isCompact) {
          Spacer(modifier = Modifier.height(12.dp))
          TvButton(
            text = "Resume Reading",
            onClick = onResumeClick,
            icon = Icons.Default.PlayArrow,
            modifier = Modifier.fillMaxWidth(),
            testTag = "btn_resume_reading"
          )
        }
      }
    }
  }
}

@Composable
private fun QuickNavCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String
) {
  TvFocusableCard(
    onClick = onClick,
    modifier = modifier.testTag(testTag),
    shape = RoundedCornerShape(12.dp)
  ) { isFocused ->
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalAlignment = Alignment.Start
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.15f))
          .border(1.dp, accentColor.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (isFocused) Color.White else accentColor,
          modifier = Modifier.size(20.dp)
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = title,
        color = TvTextPrimary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      Text(
        text = subtitle,
        color = TvTextMuted,
        fontSize = 12.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun BookCarouselItem(
  book: Book,
  isCompact: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  TvFocusableCard(
    onClick = onClick,
    modifier = modifier
      .width(if (isCompact) 134.dp else 150.dp)
      .testTag("book_item_${book.id}"),
    shape = RoundedCornerShape(12.dp)
  ) { _ ->
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      BookCover(
        book = book,
        width = if (isCompact) 98.dp else 110.dp,
        height = if (isCompact) 138.dp else 155.dp
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = book.title,
        color = TvTextPrimary,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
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

      Spacer(modifier = Modifier.height(6.dp))

      LinearProgressIndicator(
        progress = { book.progress },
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
