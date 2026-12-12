package com.example.ui.screens.reader

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File
import kotlin.math.roundToInt
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.CircularProgressIndicator
import com.example.data.model.Book
import com.example.data.model.BookFormat
import com.example.data.model.ComicFitMode
import com.example.data.model.ComicReadingDirection
import com.example.data.model.Highlight
import com.example.data.model.HighlightColor
import com.example.data.model.PageFlipAnimation
import com.example.data.model.ReaderThemeType
import com.example.data.model.ReadingRulerStyle
import com.example.ui.components.TvButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvSecondaryButton
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvCyanSecondary
import com.example.ui.theme.TvFocusRing
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel

@Composable
fun ReaderScreen(
  viewModel: AppViewModel,
  book: Book,
  modifier: Modifier = Modifier
) {
  BackHandler {
    viewModel.ttsManager.stop()
    viewModel.navigateBack()
  }

  val parsedBook by viewModel.parsedBook.collectAsState()
  val currentPage by viewModel.currentPage.collectAsState()
  val pdfBitmap by viewModel.pdfPageBitmap.collectAsState()
  val isLoadingPdfPage by viewModel.isLoadingPdfPage.collectAsState()
  val settings by viewModel.readerSettings.collectAsState()
  val isToolbarVisible by viewModel.isReaderToolbarVisible.collectAsState()
  val isSideDrawerOpen by viewModel.isSideDrawerOpen.collectAsState()
  val isCommandMenuOpen by viewModel.isCommandMenuOpen.collectAsState()
  val isVoiceDialogOpen by viewModel.isVoiceDialogOpen.collectAsState()
  val generalSettings by viewModel.generalSettings.collectAsState()
  val allBookmarks by viewModel.bookmarks.collectAsState()
  val isComfortOpen by viewModel.isVisualComfortModalOpen.collectAsState()
  val isFormatOpen by viewModel.isFormatSheetOpen.collectAsState()
  val isThumbnailOpen by viewModel.isThumbnailGridOpen.collectAsState()
  val isTtsBarOpen by viewModel.isTtsBarVisible.collectAsState()
  val isTtsPlaying by viewModel.ttsManager.isPlaying.collectAsState()
  val ttsCurrentSentence by viewModel.ttsManager.currentSentence.collectAsState()
  val ttsSettings by viewModel.ttsSettings.collectAsState()
  val isAutoScrolling by viewModel.isAutoScrolling.collectAsState()
  val activeFootnote by viewModel.activeFootnote.collectAsState()
  val allHighlights by viewModel.highlights.collectAsState()

  val view = LocalView.current
  DisposableEffect(settings.keepScreenOn) {
    view.keepScreenOn = settings.keepScreenOn
    onDispose { view.keepScreenOn = false }
  }

  val themeBg = Color(settings.theme.backgroundColor)
  val themeText = Color(settings.theme.textColor)
  val themeSecondary = Color(settings.theme.secondaryTextColor)

  var showHighlightModal by remember { mutableStateOf(false) }
  var highlightSnippet by remember { mutableStateOf("") }
  var highlightNote by remember { mutableStateOf("") }
  var selectedHighlightColor by remember { mutableStateOf(HighlightColor.YELLOW) }
  var editingHighlightId by remember { mutableStateOf<String?>(null) }

  var longPressedParagraph by remember { mutableStateOf<String?>(null) }
  var lookupWord by remember { mutableStateOf<String?>(null) }

  var pinchAccum by remember { mutableFloatStateOf(1f) }

  val isComicImageBook = (book.format == BookFormat.CBZ || book.format == BookFormat.CBR || book.format == BookFormat.WEBP) &&
    (parsedBook?.pages?.any { it.startsWith("CBZ_IMAGE:") || it.startsWith("KVIEWER_IMAGE:") } == true)

  var dragAccum by remember { mutableFloatStateOf(0f) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(themeBg)
      .testTag("reader_screen")
  ) {
    // Reading Content Area with 3-zone Tap, Horizontal Swipe Page Turn, Double-Tap Fullscreen & Pinch-to-Zoom Handling
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(settings.gestureDoubleTapFullscreen, isComicImageBook, settings.comicDirection) {
          detectTapGestures(
            onTap = { offset ->
              val width = size.width
              val isRtlComic = isComicImageBook && settings.comicDirection == ComicReadingDirection.RTL
              when {
                offset.x < width * 0.25f -> if (isRtlComic) viewModel.nextPage() else viewModel.prevPage()
                offset.x > width * 0.75f -> if (isRtlComic) viewModel.prevPage() else viewModel.nextPage()
                else -> viewModel.toggleReaderToolbar()
              }
            },
            onDoubleTap = {
              if (settings.gestureDoubleTapFullscreen) {
                viewModel.toggleReaderToolbar()
              }
            }
          )
        }
        .pointerInput(isComicImageBook, settings.comicDirection) {
          detectHorizontalDragGestures(
            onDragStart = { dragAccum = 0f },
            onDragCancel = { dragAccum = 0f },
            onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
            onDragEnd = {
              val isRtlComic = isComicImageBook && settings.comicDirection == ComicReadingDirection.RTL
              if (dragAccum <= -80f) {
                if (isRtlComic) viewModel.prevPage() else viewModel.nextPage()
              } else if (dragAccum >= 80f) {
                if (isRtlComic) viewModel.nextPage() else viewModel.prevPage()
              }
              dragAccum = 0f
            }
          )
        }
        .pointerInput(settings.gesturePinchToZoom) {
          if (settings.gesturePinchToZoom) {
            detectTransformGestures { _, _, zoom, _ ->
              if (kotlin.math.abs(zoom - 1f) > 0.01f) {
                pinchAccum *= zoom
                if (pinchAccum >= 1.12f) {
                  viewModel.updateFontSize(2)
                  pinchAccum = 1f
                } else if (pinchAccum <= 0.88f) {
                  viewModel.updateFontSize(-2)
                  pinchAccum = 1f
                }
              }
            }
          }
        }
    ) {
      val isCompactPhone = maxWidth < 600.dp
      val isLandscape = maxWidth > 700.dp
      val isDual = isLandscape && settings.dualPageLandscape && (parsedBook?.isDualPageCapable ?: true)
      val effectiveHorizontalMargin = if (isCompactPhone) {
        settings.horizontalMarginDp.coerceAtMost(24).dp
      } else {
        settings.horizontalMarginDp.dp
      }
      val topToolbarClearance = if (isToolbarVisible) (if (isCompactPhone) 108.dp else 70.dp) else 20.dp
      val bottomToolbarClearance = if (isToolbarVisible) 96.dp else 20.dp

      if (book.format == BookFormat.PDF) {
        // PDF High Resolution Render (avoid ever falling back to raw PDF_PAGE_N text)
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(
              top = topToolbarClearance,
              bottom = bottomToolbarClearance,
              start = if (isCompactPhone) 8.dp else 16.dp,
              end = if (isCompactPhone) 8.dp else 16.dp
            )
            .testTag("pdf_reader_view"),
          contentAlignment = Alignment.Center
        ) {
          when {
            pdfBitmap != null -> {
              val pdfColorFilter = remember(settings.theme, settings.visualComfort.invertPdfInLowLight) {
                buildPdfLowLightColorFilter(settings.theme, settings.visualComfort.invertPdfInLowLight)
              }
              Image(
                bitmap = pdfBitmap!!.asImageBitmap(),
                contentDescription = "PDF Page $currentPage",
                contentScale = ContentScale.Fit,
                colorFilter = pdfColorFilter,
                modifier = Modifier.fillMaxSize()
              )
            }
            isLoadingPdfPage || parsedBook == null -> {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                CircularProgressIndicator(color = TvAmberGlow)
                Text(
                  text = "Rendering PDF page $currentPage...",
                  color = themeText.copy(alpha = 0.75f),
                  fontSize = 13.sp
                )
              }
            }
            else -> {
              Text(
                text = "Could not render PDF page $currentPage.\nEnsure the PDF file is accessible and unencrypted.",
                color = themeText.copy(alpha = 0.75f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
              )
            }
          }
        }
      } else if (isComicImageBook) {
        ComicImageReaderView(
          parsedBook = parsedBook,
          currentPage = currentPage,
          settings = settings,
          isDualSpread = isDual && settings.comicFitMode == ComicFitMode.FIT_PAGE,
          isToolbarVisible = isToolbarVisible,
          isAutoScrolling = isAutoScrolling,
          isTtsActive = isTtsBarOpen && isTtsPlaying,
          autoScrollSpeed = settings.autoScrollSpeed,
          onAutoScrollPageComplete = { viewModel.nextPage() },
          onScrollContainerAutoScrollChanged = { viewModel.reportScrollContainerAutoScroll(it) }
        )
      } else {
        // Text / EPUB / Comic / Docx Render
        Crossfade(
          targetState = currentPage,
          label = "page_transition"
        ) { targetPage ->
          val pageIndex = targetPage - 1
          val pageText1 = parsedBook?.pages?.getOrNull(pageIndex) ?: "Loading page..."
          val pageText2 = if (isDual) parsedBook?.pages?.getOrNull(pageIndex + 1) else null
          val page1Highlights = remember(allHighlights, book.id, targetPage) {
            allHighlights.filter { it.bookId == book.id && it.page == targetPage }
          }
          val page2Highlights = remember(allHighlights, book.id, targetPage) {
            allHighlights.filter { it.bookId == book.id && it.page == targetPage + 1 }
          }

          val page1Images = remember(parsedBook, targetPage) {
            parsedBook?.pageImages?.get(targetPage).orEmpty()
          }
          val page2Images = remember(parsedBook, targetPage, isDual) {
            if (isDual) parsedBook?.pageImages?.get(targetPage + 1).orEmpty() else emptyList()
          }

          if (isDual && pageText2 != null) {
            // Dual-Page Landscape Mode for TV & Tablets
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(
                  start = effectiveHorizontalMargin,
                  end = effectiveHorizontalMargin,
                  top = topToolbarClearance,
                  bottom = bottomToolbarClearance
                ),
              horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
              SinglePageTextColumn(
                text = pageText1,
                pageImages = page1Images,
                settings = settings,
                themeText = themeText,
                pageNumber = targetPage,
                totalPages = parsedBook?.totalPages ?: 1,
                highlights = page1Highlights,
                isAutoScrolling = isAutoScrolling,
                isTtsActive = isTtsBarOpen && isTtsPlaying,
                ttsAutoScrollSync = ttsSettings.autoScrollSync,
                activeTtsSentence = if (isTtsBarOpen) ttsCurrentSentence else "",
                onAutoScrollPageComplete = { viewModel.nextPage() },
                onScrollContainerAutoScrollChanged = { viewModel.reportScrollContainerAutoScroll(it) },
                onFootnoteClick = { fn -> viewModel.showFootnote(fn) },
                onAnnotateParagraph = { snippet, existing ->
                  highlightSnippet = snippet
                  highlightNote = existing?.note ?: ""
                  selectedHighlightColor = existing?.color ?: HighlightColor.YELLOW
                  editingHighlightId = existing?.id
                  showHighlightModal = true
                },
                onLongPressParagraph = { snippet ->
                  longPressedParagraph = snippet
                },
                onDeleteHighlight = { id -> viewModel.removeHighlight(id) },
                modifier = Modifier.weight(1f)
              )

              Box(
                modifier = Modifier
                  .width(1.dp)
                  .fillMaxHeight()
                  .background(themeSecondary.copy(alpha = 0.2f))
              )

              SinglePageTextColumn(
                text = pageText2,
                pageImages = page2Images,
                settings = settings,
                themeText = themeText,
                pageNumber = targetPage + 1,
                totalPages = parsedBook?.totalPages ?: 1,
                highlights = page2Highlights,
                isAutoScrolling = false,
                isTtsActive = false,
                ttsAutoScrollSync = false,
                activeTtsSentence = "",
                onAutoScrollPageComplete = {},
                onScrollContainerAutoScrollChanged = {},
                onFootnoteClick = { fn -> viewModel.showFootnote(fn) },
                onAnnotateParagraph = { snippet, existing ->
                  highlightSnippet = snippet
                  highlightNote = existing?.note ?: ""
                  selectedHighlightColor = existing?.color ?: HighlightColor.YELLOW
                  editingHighlightId = existing?.id
                  showHighlightModal = true
                },
                onLongPressParagraph = { snippet ->
                  longPressedParagraph = snippet
                },
                onDeleteHighlight = { id -> viewModel.removeHighlight(id) },
                modifier = Modifier.weight(1f)
              )
            }
          } else {
            // Single-Page Mode
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(
                  start = effectiveHorizontalMargin,
                  end = effectiveHorizontalMargin,
                  top = topToolbarClearance,
                  bottom = bottomToolbarClearance
                ),
              contentAlignment = Alignment.TopCenter
            ) {
              Box(
                modifier = Modifier
                  .fillMaxHeight()
                  .widthIn(max = 840.dp)
              ) {
                SinglePageTextColumn(
                  text = pageText1,
                  pageImages = page1Images,
                  settings = settings,
                  themeText = themeText,
                  pageNumber = targetPage,
                  totalPages = parsedBook?.totalPages ?: 1,
                  highlights = page1Highlights,
                  isAutoScrolling = isAutoScrolling,
                  isTtsActive = isTtsBarOpen && isTtsPlaying,
                  ttsAutoScrollSync = ttsSettings.autoScrollSync,
                  activeTtsSentence = if (isTtsBarOpen) ttsCurrentSentence else "",
                  onAutoScrollPageComplete = { viewModel.nextPage() },
                  onScrollContainerAutoScrollChanged = { viewModel.reportScrollContainerAutoScroll(it) },
                  onFootnoteClick = { fn -> viewModel.showFootnote(fn) },
                  onAnnotateParagraph = { snippet, existing ->
                    highlightSnippet = snippet
                    highlightNote = existing?.note ?: ""
                    selectedHighlightColor = existing?.color ?: HighlightColor.YELLOW
                    editingHighlightId = existing?.id
                    showHighlightModal = true
                  },
                  onLongPressParagraph = { snippet ->
                    longPressedParagraph = snippet
                  },
                  onDeleteHighlight = { id -> viewModel.removeHighlight(id) },
                  modifier = Modifier.fillMaxSize()
                )
              }
            }
          }
        }
      }

      // Visual Comfort Overlays
      // 1. Reading Ruler
      if (settings.visualComfort.rulerStyle != ReadingRulerStyle.OFF) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(settings.visualComfort.rulerHeightDp.dp)
            .align(Alignment.Center)
            .background(
              when (settings.visualComfort.rulerStyle) {
                ReadingRulerStyle.BAR -> Color(0x33F59E0B)
                ReadingRulerStyle.WINDOW -> Color(0x22FFFFFF)
                ReadingRulerStyle.TINTED -> Color(0x1A000000)
                else -> Color.Transparent
              }
            )
            .border(1.dp, Color(0x66F59E0B))
        )
      }

      // 2. Fading Text Edges
      if (settings.visualComfort.fadingTextEdges) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .align(Alignment.TopCenter)
            .background(
              Brush.verticalGradient(
                listOf(themeBg, themeBg.copy(alpha = 0f))
              )
            )
        )
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .align(Alignment.BottomCenter)
            .background(
              Brush.verticalGradient(
                listOf(themeBg.copy(alpha = 0f), themeBg)
              )
            )
        )
      }

      // 3. Blue Light Filter Overlay (up to 95%)
      if (settings.visualComfort.blueLightFilterPercent > 0) {
        val filterAlpha = (settings.visualComfort.blueLightFilterPercent / 100f) * 0.45f
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFF9800).copy(alpha = filterAlpha))
        )
      }
    }

    // Top Reader Toolbar
    AnimatedVisibility(
      visible = isToolbarVisible,
      enter = slideInVertically() + fadeIn(),
      exit = slideOutVertically() + fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter)
    ) {
      ReaderTopBar(
        book = book,
        viewModel = viewModel,
        onBackClick = {
          viewModel.ttsManager.stop()
          viewModel.navigateBack()
        }
      )
    }

    // Floating Auto-Scroll Speed Control Bar
    AnimatedVisibility(
      visible = isAutoScrolling,
      enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = if (isToolbarVisible) 76.dp else 24.dp)
        .padding(horizontal = 24.dp)
    ) {
      AutoScrollFloatingControlBar(viewModel = viewModel)
    }

    // Floating TTS & Audio Bar
    AnimatedVisibility(
      visible = isTtsBarOpen,
      enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(bottom = if (isToolbarVisible) 96.dp else 16.dp)
    ) {
      TtsFloatingControlBar(
        book = book,
        currentPage = currentPage,
        totalPages = parsedBook?.totalPages ?: 1,
        viewModel = viewModel
      )
    }

    // Bottom Navigation Bar
    AnimatedVisibility(
      visible = isToolbarVisible,
      enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
      modifier = Modifier.align(Alignment.BottomCenter)
    ) {
      ReaderBottomBar(
        book = book,
        currentPage = currentPage,
        totalPages = parsedBook?.totalPages ?: 1,
        viewModel = viewModel
      )
    }

    // Visual Comfort Settings Modal
    if (isComfortOpen) {
      VisualComfortDialog(
        viewModel = viewModel,
        onDismiss = { viewModel.toggleVisualComfortModal() }
      )
    }

    // Text Optimization & Margins Dialog
    if (isFormatOpen) {
      TextOptimizationDialog(
        viewModel = viewModel,
        onDismiss = { viewModel.toggleFormatSheet() }
      )
    }

    // Thumbnail Grid Modal
    if (isThumbnailOpen) {
      ThumbnailGridDialog(
        totalPages = parsedBook?.totalPages ?: 1,
        currentPage = currentPage,
        onPageSelect = { page ->
          viewModel.jumpToPage(page)
          viewModel.toggleThumbnailGrid()
        },
        onDismiss = { viewModel.toggleThumbnailGrid() }
      )
    }

    // Unified Side Navigation Drawer (Chapters, Bookmarks, Notes & Export)
    if (isSideDrawerOpen) {
      ReaderSideNavigationDrawer(
        viewModel = viewModel,
        book = book,
        chapters = parsedBook?.chapters ?: emptyList(),
        currentPage = currentPage,
        totalPages = parsedBook?.totalPages ?: 1,
        onJumpToPage = { page -> viewModel.jumpToPage(page) },
        onDismiss = { viewModel.toggleSideDrawer() }
      )
    }

    // Global Quick Command & Search Overlay Menu
    if (isCommandMenuOpen) {
      ReaderCommandMenu(
        chapters = parsedBook?.chapters ?: emptyList(),
        bookmarks = allBookmarks.filter { it.bookId == book.id },
        totalPages = parsedBook?.totalPages ?: 1,
        currentPage = currentPage,
        onJumpToPage = { page -> viewModel.jumpToPage(page) },
        onToggleAutoScroll = { viewModel.toggleAutoScroll() },
        onToggleTts = { viewModel.toggleTtsBar() },
        onToggleBionicReading = { viewModel.toggleBionicReading() },
        onDismiss = { viewModel.toggleCommandMenu() }
      )
    }

    // Hands-Free Voice Command Dialog
    if (isVoiceDialogOpen) {
      VoiceCommandDialog(
        viewModel = viewModel,
        onDismiss = { viewModel.toggleVoiceDialog() }
      )
    }

    // Long-Press Paragraph Word Selector & Dictionary Action Context Menu
    if (longPressedParagraph != null) {
      val paragraphText = longPressedParagraph!!
      ParagraphContextMenuDialog(
        paragraph = paragraphText,
        onLookupWord = { word ->
          longPressedParagraph = null
          lookupWord = word
        },
        onHighlightParagraph = {
          longPressedParagraph = null
          highlightSnippet = paragraphText
          highlightNote = ""
          selectedHighlightColor = HighlightColor.YELLOW
          editingHighlightId = null
          showHighlightModal = true
        },
        onDismiss = { longPressedParagraph = null }
      )
    }

    // Dictionary Word Definition Lookup Dialog
    if (lookupWord != null) {
      DictionaryLookupDialog(
        word = lookupWord!!,
        isOfflineMode = generalSettings.isOfflineMode,
        onPronounce = { w -> viewModel.previewTtsVoice(w) },
        onDismiss = { lookupWord = null }
      )
    }

    // Highlight & Note Creation Dialog
    if (showHighlightModal) {
      AlertDialog(
        onDismissRequest = {
          showHighlightModal = false
          editingHighlightId = null
        },
        containerColor = TvSurface,
        title = {
          Text(
            text = if (editingHighlightId != null) "Edit Paragraph Annotation" else "Highlight & Attach Note",
            color = TvTextPrimary,
            fontWeight = FontWeight.Bold
          )
        },
        text = {
          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "\"${highlightSnippet.take(160)}${if (highlightSnippet.length > 160) "..." else ""}\"",
              color = TvAmberGlow,
              fontStyle = FontStyle.Italic,
              fontSize = 13.sp,
              maxLines = 3
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Highlight Color:", color = TvTextSecondary, fontSize = 12.sp)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              HighlightColor.values().forEach { c ->
                Box(
                  modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(c.hexColor))
                    .border(
                      width = if (selectedHighlightColor == c) 3.dp else 0.dp,
                      color = if (selectedHighlightColor == c) Color.White else Color.Transparent,
                      shape = CircleShape
                    )
                    .clickable { selectedHighlightColor = c }
                )
              }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
              value = highlightNote,
              onValueChange = { highlightNote = it },
              label = { Text("Paragraph Note (Optional)", color = TvTextSecondary) },
              placeholder = { Text("Enter a brief reflection, summary, or note...", color = TvTextMuted) },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("paragraph_note_input"),
              maxLines = 4,
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TvTextPrimary,
                unfocusedTextColor = TvTextPrimary,
                focusedBorderColor = TvAmberGlow,
                unfocusedBorderColor = TvBorderSubtle,
                focusedContainerColor = TvSurfaceHighlight,
                unfocusedContainerColor = TvSurfaceHighlight
              )
            )
          }
        },
        confirmButton = {
          TvButton(
            text = if (editingHighlightId != null) "Update Annotation" else "Save Annotation",
            onClick = {
              if (editingHighlightId != null) {
                viewModel.updateHighlightNote(editingHighlightId!!, highlightNote)
              } else {
                viewModel.addHighlightToCurrentPage(
                  textSnippet = highlightSnippet,
                  note = highlightNote,
                  color = selectedHighlightColor
                )
              }
              showHighlightModal = false
              editingHighlightId = null
            }
          )
        },
        dismissButton = {
          Row {
            if (editingHighlightId != null) {
              TextButton(
                onClick = {
                  viewModel.removeHighlight(editingHighlightId!!)
                  showHighlightModal = false
                  editingHighlightId = null
                }
              ) {
                Text("Delete", color = Color(0xFFEF4444))
              }
              Spacer(modifier = Modifier.width(8.dp))
            }
            TextButton(
              onClick = {
                showHighlightModal = false
                editingHighlightId = null
              }
            ) {
              Text("Cancel", color = TvTextSecondary)
            }
          }
        }
      )
    }

    // Inline Footnote Popup Window
    if (activeFootnote != null) {
      AlertDialog(
        onDismissRequest = { viewModel.dismissFootnote() },
        containerColor = TvSurface,
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.FormatListNumbered, contentDescription = null, tint = TvAmberGlow)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Footnote", color = TvTextPrimary, fontSize = 16.sp)
          }
        },
        text = {
          Text(
            text = activeFootnote!!,
            color = TvTextPrimary,
            fontSize = 14.sp,
            lineHeight = 20.sp
          )
        },
        confirmButton = {
          TvButton(
            text = "Dismiss",
            onClick = { viewModel.dismissFootnote() }
          )
        }
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SinglePageTextColumn(
  text: String,
  pageImages: List<String>,
  settings: com.example.data.model.ReaderSettings,
  themeText: Color,
  pageNumber: Int,
  totalPages: Int,
  highlights: List<Highlight>,
  isAutoScrolling: Boolean,
  isTtsActive: Boolean,
  ttsAutoScrollSync: Boolean,
  activeTtsSentence: String,
  onAutoScrollPageComplete: () -> Unit,
  onScrollContainerAutoScrollChanged: (Boolean) -> Unit,
  onFootnoteClick: (String) -> Unit,
  onAnnotateParagraph: (paragraph: String, existing: Highlight?) -> Unit,
  onLongPressParagraph: (paragraph: String) -> Unit,
  onDeleteHighlight: (id: String) -> Unit,
  modifier: Modifier = Modifier
) {
  val paragraphs = remember(text) {
    if (text.contains("\n\n")) text.split("\n\n").filter { it.isNotBlank() }
    else if (text.contains("\n")) text.split("\n").filter { it.isNotBlank() }
    else listOf(text)
  }
  val scrollState = rememberScrollState()
  val paragraphYOffsets = remember(pageNumber, paragraphs.size) { mutableStateMapOf<Int, Int>() }

  // Follow active TTS spoken sentence smoothly via ScrollState
  LaunchedEffect(activeTtsSentence, isTtsActive, ttsAutoScrollSync, pageNumber) {
    if (isTtsActive && ttsAutoScrollSync && activeTtsSentence.isNotBlank()) {
      val needle = activeTtsSentence.trim().take(48)
      val matchedIdx = paragraphs.indexOfFirst { p ->
        val cleanP = p.trim()
        cleanP.contains(needle, ignoreCase = true) ||
          (cleanP.length >= 20 && activeTtsSentence.contains(cleanP.take(36), ignoreCase = true))
      }
      if (matchedIdx >= 0) {
        val targetY = paragraphYOffsets[matchedIdx]
        if (targetY != null && scrollState.maxValue > 0) {
          scrollState.animateScrollTo((targetY - 120).coerceIn(0, scrollState.maxValue))
        }
      }
    }
  }

  // Smooth 60fps vertical auto-scroll through long EPUB/text pages, advancing to next page at bottom
  LaunchedEffect(isAutoScrolling, isTtsActive, settings.autoScrollSpeed, pageNumber) {
    if (isAutoScrolling && !isTtsActive) {
      delay(120)
      if (scrollState.maxValue > 6) {
        onScrollContainerAutoScrollChanged(true)
        while (isActive && isAutoScrolling && !isTtsActive && scrollState.value < scrollState.maxValue) {
          val pxStep = (1.3f * settings.autoScrollSpeed.coerceIn(0.5f, 5.0f)).coerceIn(0.6f, 8.5f)
          scrollState.scrollBy(pxStep)
          delay(16L)
        }
        if (isActive && isAutoScrolling && !isTtsActive && scrollState.value >= scrollState.maxValue - 2) {
          delay(700L)
          if (isActive && isAutoScrolling && !isTtsActive && pageNumber < totalPages) {
            onAutoScrollPageComplete()
          }
        }
      } else {
        onScrollContainerAutoScrollChanged(false)
      }
    } else {
      onScrollContainerAutoScrollChanged(false)
    }
  }

  DisposableEffect(pageNumber) {
    onDispose {
      onScrollContainerAutoScrollChanged(false)
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(scrollState)
  ) {
    if (pageImages.isNotEmpty()) {
      pageImages.forEachIndexed { idx, imagePath ->
        val imgFile = remember(imagePath) { File(imagePath) }
        if (imgFile.exists()) {
          val isCover = imagePath.contains("cover_image")
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 14.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(themeText.copy(alpha = 0.05f))
              .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
              .padding(8.dp),
            contentAlignment = Alignment.Center
          ) {
            AsyncImage(
              model = imgFile,
              contentDescription = if (isCover) "Book Cover" else "EPUB Illustration ${idx + 1} on page $pageNumber",
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 340.dp)
                .clip(RoundedCornerShape(8.dp))
                .testTag("epub_page_image_${pageNumber}_$idx")
            )
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(TvSurface.copy(alpha = 0.85f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = if (isCover) "COVER" else "ILLUSTRATION",
                color = TvAmberGlow,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }

    paragraphs.forEachIndexed { paragraphIndex, paragraph ->
      val trimmed = paragraph.trim()
      val isSpokenParagraph = activeTtsSentence.isNotBlank() && (
        trimmed.contains(activeTtsSentence.trim().take(48), ignoreCase = true) ||
          (trimmed.length >= 20 && activeTtsSentence.contains(trimmed.take(36), ignoreCase = true))
        )
      val matchedHighlight = highlights.firstOrNull { h ->
        h.textSnippet.isNotBlank() && (
          trimmed.contains(h.textSnippet) ||
          h.textSnippet.contains(trimmed.take(60))
        )
      }

      val bodyFamily = when (settings.fontFamily) {
        "Sans" -> FontFamily.SansSerif
        "Monospace" -> FontFamily.Monospace
        else -> FontFamily.Serif
      }
      val lineHeightSp = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp

      if (matchedHighlight != null) {
        // Highlighted paragraph container with note badge & long-press word dictionary support
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
              paragraphYOffsets[paragraphIndex] = coords.positionInParent().y.roundToInt()
            }
            .padding(bottom = (settings.fontSizeSp * 0.45f).dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(matchedHighlight.color.hexColor).copy(alpha = if (isSpokenParagraph) 0.34f else 0.22f))
            .border(
              width = if (isSpokenParagraph) 2.dp else 1.dp,
              color = if (isSpokenParagraph) TvAmberGlow else Color(matchedHighlight.color.hexColor).copy(alpha = 0.6f),
              shape = RoundedCornerShape(8.dp)
            )
            .combinedClickable(
              onClick = { onAnnotateParagraph(trimmed, matchedHighlight) },
              onLongClick = { onLongPressParagraph(trimmed) }
            )
            .padding(8.dp)
        ) {
          if (settings.isBionicReadingEnabled) {
            Text(
              text = BionicReadingFormatter.formatBionicText(trimmed),
              color = themeText,
              fontSize = settings.fontSizeSp.sp,
              lineHeight = lineHeightSp,
              fontStyle = if (settings.isItalic) FontStyle.Italic else FontStyle.Normal,
              textAlign = if (settings.isJustified) TextAlign.Justify else TextAlign.Start,
              fontFamily = bodyFamily
            )
          } else {
            Text(
              text = trimmed,
              color = themeText,
              fontSize = settings.fontSizeSp.sp,
              lineHeight = lineHeightSp,
              fontWeight = if (settings.isBold) FontWeight.Bold else FontWeight.Normal,
              fontStyle = if (settings.isItalic) FontStyle.Italic else FontStyle.Normal,
              textAlign = if (settings.isJustified) TextAlign.Justify else TextAlign.Start,
              fontFamily = bodyFamily
            )
          }

          if (matchedHighlight.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(TvSurface.copy(alpha = 0.85f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Highlight,
                contentDescription = "Attached Note",
                tint = Color(matchedHighlight.color.hexColor),
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Note: ${matchedHighlight.note}",
                color = TvTextPrimary,
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.weight(1f)
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
          ) {
            TextButton(
              onClick = { onAnnotateParagraph(trimmed, matchedHighlight) },
              modifier = Modifier.height(28.dp)
            ) {
              Text(
                text = if (matchedHighlight.note.isBlank()) "+ Add Note" else "Edit Note",
                fontSize = 11.sp,
                color = Color(matchedHighlight.color.hexColor)
              )
            }
            Spacer(modifier = Modifier.width(4.dp))
            TextButton(
              onClick = { onDeleteHighlight(matchedHighlight.id) },
              modifier = Modifier.height(28.dp)
            ) {
              Text("Remove", fontSize = 11.sp, color = Color(0xFFEF4444))
            }
          }
        }
      } else {
        // Standard unhighlighted paragraph - highlights subtly when actively spoken by TTS
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
              paragraphYOffsets[paragraphIndex] = coords.positionInParent().y.roundToInt()
            }
            .padding(bottom = (settings.fontSizeSp * 0.45f).dp)
            .clip(RoundedCornerShape(6.dp))
            .then(
              if (isSpokenParagraph) {
                Modifier
                  .background(TvAmberPrimary.copy(alpha = 0.14f))
                  .border(1.dp, TvAmberGlow.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                  .padding(horizontal = 8.dp, vertical = 6.dp)
              } else {
                Modifier
              }
            )
            .combinedClickable(
              onClick = { onAnnotateParagraph(trimmed, null) },
              onLongClick = { onLongPressParagraph(trimmed) }
            )
        ) {
          val indentStyle = TextStyle(
            textIndent = TextIndent(
              firstLine = if (settings.paragraphIndentDp > 0) settings.paragraphIndentDp.sp else 0.sp
            )
          )
          if (settings.isBionicReadingEnabled) {
            Text(
              text = BionicReadingFormatter.formatBionicText(trimmed),
              color = themeText,
              fontSize = settings.fontSizeSp.sp,
              lineHeight = lineHeightSp,
              fontStyle = if (settings.isItalic) FontStyle.Italic else FontStyle.Normal,
              textAlign = if (settings.isJustified) TextAlign.Justify else TextAlign.Start,
              style = indentStyle,
              fontFamily = bodyFamily
            )
          } else {
            Text(
              text = trimmed,
              color = themeText,
              fontSize = settings.fontSizeSp.sp,
              lineHeight = lineHeightSp,
              fontWeight = if (settings.isBold) FontWeight.Bold else FontWeight.Normal,
              fontStyle = if (settings.isItalic) FontStyle.Italic else FontStyle.Normal,
              textAlign = if (settings.isJustified) TextAlign.Justify else TextAlign.Start,
              style = indentStyle,
              fontFamily = bodyFamily
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.weight(1f))

    // Page Number & Footnote indicator
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Page $pageNumber of $totalPages",
        color = themeText.copy(alpha = 0.5f),
        fontSize = 11.sp
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0x22F59E0B))
            .clickable { onAnnotateParagraph(text.take(150), null) }
            .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
          Text("+ Highlight", color = TvAmberGlow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0x2238BDF8))
            .clickable { onFootnoteClick("Footnote: Reference verified on page $pageNumber.") }
            .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
          Text("[fn]", color = Color(0xFF38BDF8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun ReaderTopBar(
  book: Book,
  viewModel: AppViewModel,
  onBackClick: () -> Unit
) {
  val isBookmarked = viewModel.isCurrentPageBookmarked()
  val settings by viewModel.readerSettings.collectAsState()
  val barBg = Color(settings.theme.surfaceColor).copy(alpha = 0.94f)
  val barFg = Color(settings.theme.textColor)
  val barMuted = Color(settings.theme.secondaryTextColor)
  val barAccent = Color(settings.theme.accentColor)
  val barBorder = Color(settings.theme.textColor).copy(alpha = 0.12f)

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxWidth()
      .background(barBg)
      .border(width = 0.5.dp, color = barBorder)
  ) {
    val isCompact = maxWidth < 600.dp

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = if (isCompact) 8.dp else 16.dp, vertical = 6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onBackClick,
          modifier = Modifier.testTag("reader_top_back")
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = barFg)
        }

        Spacer(modifier = Modifier.width(4.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = book.title,
            color = barFg,
            fontSize = if (isCompact) 14.sp else 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${book.author} • ${settings.theme.displayName}",
            color = barMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        if (isCompact) {
          IconButton(
            onClick = { viewModel.toggleBookmarkCurrentPage() },
            modifier = Modifier.testTag("reader_top_bookmark_toggle")
          ) {
            Icon(
              imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
              contentDescription = if (isBookmarked) "Remove Bookmark" else "Bookmark Page",
              tint = if (isBookmarked) barAccent else barFg
            )
          }

          IconButton(
            onClick = { viewModel.toggleSideDrawer() },
            modifier = Modifier.testTag("reader_top_side_drawer_button")
          ) {
            Icon(Icons.Default.Menu, contentDescription = "Chapters, Bookmarks & Notes Drawer", tint = barFg)
          }
        } else {
          // Single-row action icons for tablets and Android TV
          IconButton(
            onClick = { viewModel.toggleSideDrawer() },
            modifier = Modifier.testTag("reader_top_side_drawer_button")
          ) {
            Icon(Icons.Default.Menu, contentDescription = "Chapters, Bookmarks & Notes Drawer", tint = barFg)
          }

          IconButton(
            onClick = { viewModel.toggleCommandMenu() },
            modifier = Modifier.testTag("reader_top_command_search_button")
          ) {
            Icon(Icons.Default.Search, contentDescription = "Quick Search & Command Palette", tint = barAccent)
          }

          IconButton(
            onClick = { viewModel.toggleVoiceDialog() },
            modifier = Modifier.testTag("reader_top_voice_command_button")
          ) {
            Icon(Icons.Default.Mic, contentDescription = "Hands-Free Voice Commands", tint = barAccent)
          }

          IconButton(onClick = { viewModel.toggleThumbnailGrid() }) {
            Icon(Icons.Default.GridView, contentDescription = "Page Thumbnails", tint = barFg)
          }

          IconButton(
            onClick = { viewModel.toggleBookmarkCurrentPage() },
            modifier = Modifier.testTag("reader_top_bookmark_toggle")
          ) {
            Icon(
              imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
              contentDescription = if (isBookmarked) "Remove Bookmark" else "Bookmark Page",
              tint = if (isBookmarked) barAccent else barFg
            )
          }

          IconButton(
            onClick = { viewModel.toggleFormatSheet() },
            modifier = Modifier.testTag("reader_top_format_button")
          ) {
            Icon(
              imageVector = Icons.Default.FormatSize,
              contentDescription = "Font Scaling & Margins",
              tint = barAccent
            )
          }

          IconButton(onClick = { viewModel.toggleTtsBar() }) {
            Icon(Icons.Default.VolumeUp, contentDescription = "Text to Speech", tint = barAccent)
          }

          IconButton(
            onClick = { viewModel.toggleVisualComfortModal() },
            modifier = Modifier.testTag("reader_top_themes_button")
          ) {
            Icon(Icons.Default.Visibility, contentDescription = "Themes & Visual Comfort", tint = barFg)
          }
        }
      }

      if (isCompact) {
        // Secondary scrollable action strip on phones so title never gets crushed
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = { viewModel.toggleCommandMenu() },
            modifier = Modifier.testTag("reader_top_command_search_button")
          ) {
            Icon(Icons.Default.Search, contentDescription = "Quick Search & Command Palette", tint = barAccent)
          }

          IconButton(
            onClick = { viewModel.toggleVoiceDialog() },
            modifier = Modifier.testTag("reader_top_voice_command_button")
          ) {
            Icon(Icons.Default.Mic, contentDescription = "Hands-Free Voice Commands", tint = barAccent)
          }

          IconButton(onClick = { viewModel.toggleThumbnailGrid() }) {
            Icon(Icons.Default.GridView, contentDescription = "Page Thumbnails", tint = barFg)
          }

          IconButton(
            onClick = { viewModel.toggleFormatSheet() },
            modifier = Modifier.testTag("reader_top_format_button")
          ) {
            Icon(
              imageVector = Icons.Default.FormatSize,
              contentDescription = "Font Scaling & Margins",
              tint = barAccent
            )
          }

          IconButton(onClick = { viewModel.toggleTtsBar() }) {
            Icon(Icons.Default.VolumeUp, contentDescription = "Text to Speech", tint = barAccent)
          }

          IconButton(
            onClick = { viewModel.toggleVisualComfortModal() },
            modifier = Modifier.testTag("reader_top_themes_button")
          ) {
            Icon(Icons.Default.Visibility, contentDescription = "Themes & Visual Comfort", tint = barFg)
          }
        }
      }
    }
  }
}

@Composable
private fun ComicImageReaderView(
  parsedBook: com.example.data.model.ParsedBook?,
  currentPage: Int,
  settings: com.example.data.model.ReaderSettings,
  isDualSpread: Boolean,
  isToolbarVisible: Boolean,
  isAutoScrolling: Boolean,
  isTtsActive: Boolean,
  autoScrollSpeed: Float,
  onAutoScrollPageComplete: () -> Unit,
  onScrollContainerAutoScrollChanged: (Boolean) -> Unit
) {
  val totalPages = parsedBook?.totalPages ?: 1

  fun resolveImageModel(pageNum: Int): Any? {
    val cachedPath = parsedBook?.pageImages?.get(pageNum)?.firstOrNull()
    val fallbackToken = parsedBook?.pages?.getOrNull(pageNum - 1)
    val raw = cachedPath ?: fallbackToken?.takeIf { it.startsWith("KVIEWER_IMAGE:") }?.removePrefix("KVIEWER_IMAGE:")
    if (raw.isNullOrBlank()) return null
    return if (raw.startsWith("http://") || raw.startsWith("https://")) raw else File(raw)
  }

  val topBottomPadding = if (isToolbarVisible) 66.dp else 8.dp
  val model1 = resolveImageModel(currentPage)
  val model2 = if (isDualSpread && currentPage + 1 <= totalPages) resolveImageModel(currentPage + 1) else null
  val verticalScrollState = rememberScrollState()
  val supportsVerticalAutoScroll = !isDualSpread &&
    (settings.comicFitMode == ComicFitMode.FIT_WIDTH || settings.comicFitMode == ComicFitMode.ORIGINAL)

  LaunchedEffect(currentPage) {
    verticalScrollState.scrollTo(0)
  }

  LaunchedEffect(isAutoScrolling, isTtsActive, autoScrollSpeed, currentPage, supportsVerticalAutoScroll) {
    if (isAutoScrolling && !isTtsActive && supportsVerticalAutoScroll) {
      delay(160)
      if (verticalScrollState.maxValue > 6) {
        onScrollContainerAutoScrollChanged(true)
        while (isActive && isAutoScrolling && !isTtsActive && verticalScrollState.value < verticalScrollState.maxValue) {
          val pxStep = (1.6f * autoScrollSpeed.coerceIn(0.5f, 5.0f)).coerceIn(0.8f, 10f)
          verticalScrollState.scrollBy(pxStep)
          delay(16L)
        }
        if (isActive && isAutoScrolling && !isTtsActive && verticalScrollState.value >= verticalScrollState.maxValue - 2) {
          delay(700L)
          if (isActive && isAutoScrolling && !isTtsActive && currentPage < totalPages) {
            onAutoScrollPageComplete()
          }
        }
      } else {
        onScrollContainerAutoScrollChanged(false)
      }
    } else {
      onScrollContainerAutoScrollChanged(false)
    }
  }

  DisposableEffect(currentPage) {
    onDispose {
      onScrollContainerAutoScrollChanged(false)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(top = topBottomPadding, bottom = topBottomPadding)
      .testTag("comic_image_reader_view"),
    contentAlignment = Alignment.Center
  ) {
    if (model1 == null) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CircularProgressIndicator(color = TvAmberGlow)
        Text("Loading comic page $currentPage...", color = TvTextSecondary, fontSize = 13.sp)
      }
    } else if (isDualSpread && model2 != null) {
      val leftModel = if (settings.comicDirection == ComicReadingDirection.RTL) model2 else model1
      val rightModel = if (settings.comicDirection == ComicReadingDirection.RTL) model1 else model2
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
      ) {
        AsyncImage(
          model = leftModel,
          contentDescription = "Comic spread left page",
          contentScale = ContentScale.Fit,
          modifier = Modifier.weight(1f).fillMaxHeight()
        )
        AsyncImage(
          model = rightModel,
          contentDescription = "Comic spread right page",
          contentScale = ContentScale.Fit,
          modifier = Modifier.weight(1f).fillMaxHeight()
        )
      }
    } else {
      when (settings.comicFitMode) {
        ComicFitMode.FIT_WIDTH -> {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(verticalScrollState),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            AsyncImage(
              model = model1,
              contentDescription = "Comic Page $currentPage",
              contentScale = ContentScale.FillWidth,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("comic_page_image_$currentPage")
            )
          }
        }
        ComicFitMode.ORIGINAL -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(verticalScrollState)
              .horizontalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
          ) {
            AsyncImage(
              model = model1,
              contentDescription = "Comic Page $currentPage (Original)",
              contentScale = ContentScale.None,
              modifier = Modifier.testTag("comic_page_image_$currentPage")
            )
          }
        }
        ComicFitMode.FIT_PAGE -> {
          AsyncImage(
            model = model1,
            contentDescription = "Comic Page $currentPage",
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxSize()
              .testTag("comic_page_image_$currentPage")
          )
        }
      }
    }
  }
}

@Composable
private fun ReaderBottomBar(
  book: Book,
  currentPage: Int,
  totalPages: Int,
  viewModel: AppViewModel
) {
  val settings by viewModel.readerSettings.collectAsState()
  val isAutoScrolling by viewModel.isAutoScrolling.collectAsState()
  val isTtsBarOpen by viewModel.isTtsBarVisible.collectAsState()
  val ttsSettings by viewModel.ttsSettings.collectAsState()
  val isComicBook = book.format == BookFormat.CBZ || book.format == BookFormat.CBR || book.format == BookFormat.WEBP
  val barBg = Color(settings.theme.surfaceColor).copy(alpha = 0.94f)
  val barBorder = Color(settings.theme.textColor).copy(alpha = 0.12f)
  val barAccent = Color(settings.theme.accentColor)
  val barSecondaryText = Color(settings.theme.secondaryTextColor)

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(barBg)
      .border(width = 0.5.dp, color = barBorder)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 20.dp, vertical = 10.dp)
  ) {
    // Slider & page numbers
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Pg $currentPage",
        color = barSecondaryText,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
      )

      Slider(
        value = currentPage.toFloat(),
        onValueChange = { viewModel.jumpToPage(it.toInt()) },
        valueRange = 1f..totalPages.coerceAtLeast(1).toFloat(),
        modifier = Modifier
          .weight(1f)
          .padding(horizontal = 12.dp),
        colors = SliderDefaults.colors(
          thumbColor = TvAmberGlow,
          activeTrackColor = TvAmberPrimary,
          inactiveTrackColor = Color(0x33FFFFFF)
        )
      )

      Text(
        text = "Pg $totalPages",
        color = TvTextSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
      )
    }

    // Quick control buttons (horizontally scrollable so pills never clip on phones)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(top = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (isComicBook) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(if (settings.comicDirection == ComicReadingDirection.RTL) TvCyanSecondary else TvSurfaceHighlight)
              .clickable {
                val nextDir = if (settings.comicDirection == ComicReadingDirection.LTR) ComicReadingDirection.RTL else ComicReadingDirection.LTR
                viewModel.setComicReadingDirection(nextDir)
              }
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("reader_comic_direction_toggle")
          ) {
            Text(
              text = if (settings.comicDirection == ComicReadingDirection.RTL) "Manga RTL" else "Comic LTR",
              color = if (settings.comicDirection == ComicReadingDirection.RTL) Color(0xFF0F172A) else TvTextPrimary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          }

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(TvAmberPrimary.copy(alpha = 0.22f))
              .border(1.dp, TvAmberGlow.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
              .clickable {
                val modes = ComicFitMode.values()
                val nextMode = modes[(settings.comicFitMode.ordinal + 1) % modes.size]
                viewModel.setComicFitMode(nextMode)
              }
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("reader_comic_fit_toggle")
          ) {
            Text(
              text = settings.comicFitMode.displayName,
              color = TvAmberGlow,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      } else {
        // Font size - / + & Margins Quick Control
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(TvSurfaceHighlight)
              .clickable { viewModel.updateFontSize(-2) }
              .padding(horizontal = 8.dp, vertical = 6.dp)
              .testTag("reader_quick_font_decrease")
          ) {
            Text("A-", color = TvTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }

          Spacer(modifier = Modifier.width(4.dp))

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(TvSurfaceHighlight)
              .clickable { viewModel.updateFontSize(2) }
              .padding(horizontal = 8.dp, vertical = 6.dp)
              .testTag("reader_quick_font_increase")
          ) {
            Text("A+", color = TvTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }

          Spacer(modifier = Modifier.width(6.dp))

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(Color(0x2BF59E0B))
              .border(1.dp, TvAmberGlow.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
              .clickable { viewModel.toggleFormatSheet() }
              .padding(horizontal = 8.dp, vertical = 6.dp)
              .testTag("reader_bottom_format_quick")
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.FormatSize, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(13.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "${settings.fontSizeSp}sp • ${settings.horizontalMarginDp}dp",
                color = TvAmberGlow,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }

      // Dual Page Mode Toggle
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(if (settings.dualPageLandscape) TvAmberPrimary else TvSurfaceHighlight)
          .clickable { viewModel.toggleDualPageLandscape() }
          .padding(horizontal = 10.dp, vertical = 4.dp)
      ) {
        Text(
          text = if (settings.dualPageLandscape) "Dual-Page ON" else "Dual-Page OFF",
          color = if (settings.dualPageLandscape) Color(0xFF0F172A) else TvTextPrimary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold
        )
      }

      // Listen (TTS) Quick Toggle
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(if (isTtsBarOpen) TvAmberGlow else TvSurfaceHighlight)
          .clickable { viewModel.toggleTtsBar() }
          .padding(horizontal = 10.dp, vertical = 4.dp)
          .testTag("reader_bottom_tts_toggle")
      ) {
        Text(
          text = if (isTtsBarOpen) "TTS ${String.format(java.util.Locale.US, "%.2gx", ttsSettings.speechRate)} ON" else "Listen TTS",
          color = if (isTtsBarOpen) Color(0xFF0F172A) else TvTextPrimary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold
        )
      }

      // Auto-Scroll Toggle
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(if (isAutoScrolling) TvAmberGlow else TvSurfaceHighlight)
          .clickable { viewModel.toggleAutoScroll() }
          .padding(horizontal = 10.dp, vertical = 4.dp)
          .testTag("reader_bottom_autoscroll_toggle")
      ) {
        Text(
          text = if (isAutoScrolling) "Auto-Scroll: ${String.format("%.1fx", settings.autoScrollSpeed)} ON" else "Auto-Scroll: OFF",
          color = if (isAutoScrolling) Color(0xFF0F172A) else TvTextPrimary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold
        )
      }

      // Quick Theme Switcher Chip (Tap opens Visual Comfort themes; Cycle button swaps fast for TV remotes)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(Color(settings.theme.backgroundColor))
          .border(1.dp, barAccent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
          .clickable { viewModel.cycleReaderTheme() }
          .padding(horizontal = 10.dp, vertical = 4.dp)
          .testTag("reader_bottom_theme_chip")
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(Color(settings.theme.textColor))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = settings.theme.displayName,
          color = Color(settings.theme.textColor),
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold
        )
      }

      // Focus Mode Toggle
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(TvSurfaceHighlight)
          .clickable { viewModel.toggleFocusMode() }
          .padding(horizontal = 10.dp, vertical = 4.dp)
      ) {
        Text("Focus Mode", color = TvTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun AutoScrollFloatingControlBar(viewModel: AppViewModel) {
  val settings by viewModel.readerSettings.collectAsState()
  val isAutoScrolling by viewModel.isAutoScrolling.collectAsState()

  Card(
    colors = CardDefaults.cardColors(containerColor = Color(0xF20F172A)),
    shape = RoundedCornerShape(12.dp),
    border = CardDefaults.outlinedCardBorder().copy(
      brush = Brush.horizontalGradient(listOf(TvAmberGlow, TvAmberPrimary))
    ),
    modifier = Modifier
      .fillMaxWidth(0.92f)
      .testTag("auto_scroll_control_panel")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(if (isAutoScrolling) TvAmberGlow else TvTextMuted)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isAutoScrolling) "Hands-Free Auto-Scroll Active" else "Auto-Scroll Paused",
            color = TvTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { viewModel.toggleAutoScroll() },
            modifier = Modifier
              .size(32.dp)
              .testTag("auto_scroll_play_pause")
          ) {
            Icon(
              imageVector = if (isAutoScrolling) Icons.Default.Pause else Icons.Default.PlayArrow,
              contentDescription = if (isAutoScrolling) "Pause" else "Resume",
              tint = TvAmberGlow,
              modifier = Modifier.size(20.dp)
            )
          }

          IconButton(
            onClick = { viewModel.toggleAutoScroll() },
            modifier = Modifier
              .size(32.dp)
              .testTag("auto_scroll_stop")
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Stop",
              tint = TvTextMuted,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Speed control slider row with TV D-pad +/- buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Slower button for TV remote
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(TvSurfaceHighlight)
            .clickable { viewModel.adjustAutoScrollSpeed(-0.25f) }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("auto_scroll_speed_decrease")
        ) {
          Text("-", color = TvAmberGlow, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
          text = String.format("%.2fx", settings.autoScrollSpeed),
          color = TvAmberGlow,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.width(48.dp),
          textAlign = TextAlign.Center
        )

        Slider(
          value = settings.autoScrollSpeed,
          onValueChange = { viewModel.setAutoScrollSpeed(it) },
          valueRange = 0.5f..5.0f,
          modifier = Modifier
            .weight(1f)
            .padding(horizontal = 8.dp)
            .testTag("auto_scroll_speed_slider"),
          colors = SliderDefaults.colors(
            thumbColor = TvAmberGlow,
            activeTrackColor = TvAmberPrimary,
            inactiveTrackColor = Color(0x33FFFFFF)
          )
        )

        // Faster button for TV remote
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(TvSurfaceHighlight)
            .clickable { viewModel.adjustAutoScrollSpeed(+0.25f) }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("auto_scroll_speed_increase")
        ) {
          Text("+", color = TvAmberGlow, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TtsFloatingControlBar(
  book: Book,
  currentPage: Int,
  totalPages: Int,
  viewModel: AppViewModel
) {
  val isPlaying by viewModel.ttsManager.isPlaying.collectAsState()
  val currentSentence by viewModel.ttsManager.currentSentence.collectAsState()
  val currentSentenceIndex by viewModel.ttsManager.currentSentenceIndex.collectAsState()
  val totalSentences by viewModel.ttsManager.totalSentences.collectAsState()
  val isPreparingTts by viewModel.isPreparingTtsPage.collectAsState()
  val ttsSettings by viewModel.ttsSettings.collectAsState()
  val availableVoices by viewModel.availableVoices.collectAsState()
  var showVoiceTuner by remember { mutableStateOf(false) }

  Card(
    modifier = Modifier
      .fillMaxWidth(0.95f)
      .widthIn(max = 580.dp)
      .padding(horizontal = 12.dp)
      .testTag("tts_floating_control_bar"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xF5131B2B)),
    border = androidx.compose.foundation.BorderStroke(1.5.dp, TvAmberGlow)
  ) {
    Column(
      modifier = Modifier
        .padding(14.dp)
        .heightIn(max = 460.dp)
        .verticalScroll(rememberScrollState())
    ) {
      // Header row with format badge, auto-scroll sync toggle, tuner & close
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(Icons.Default.VolumeUp, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "TTS Audio • ${book.format.displayName} Pg $currentPage/$totalPages",
              color = TvTextPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            val statusSubtitle = when {
              isPreparingTts -> if (book.format == BookFormat.PDF || book.format == BookFormat.CBZ || book.format == BookFormat.CBR) {
                "Extracting page dialogue & text..."
              } else "Preparing page narration..."
              totalSentences > 0 -> "Segment ${currentSentenceIndex + 1} of $totalSentences • ${String.format(java.util.Locale.US, "%.2fx", ttsSettings.speechRate)}"
              else -> "Ready • ${String.format(java.util.Locale.US, "%.2fx", ttsSettings.speechRate)}"
            }
            Text(
              text = statusSubtitle,
              color = TvTextMuted,
              fontSize = 10.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(if (showVoiceTuner) TvAmberPrimary else TvSurfaceHighlight)
              .clickable { showVoiceTuner = !showVoiceTuner }
              .padding(horizontal = 8.dp, vertical = 6.dp)
              .testTag("reader_tts_tuner_toggle")
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Voice Tuning",
                tint = if (showVoiceTuner) Color(0xFF0F172A) else TvAmberGlow,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (showVoiceTuner) "Done" else "Tune",
                color = if (showVoiceTuner) Color(0xFF0F172A) else TvTextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.width(6.dp))

          IconButton(
            onClick = { viewModel.toggleTtsBar() },
            modifier = Modifier.size(32.dp).testTag("reader_tts_close")
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close TTS", tint = TvTextMuted, modifier = Modifier.size(18.dp))
          }
        }
      }

      if (isPreparingTts) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          CircularProgressIndicator(
            color = TvAmberGlow,
            strokeWidth = 2.dp,
            modifier = Modifier.size(16.dp)
          )
          Text(
            text = "Reading ${book.format.displayName} page $currentPage text...",
            color = TvAmberGlow,
            fontSize = 12.sp
          )
        }
      } else if (currentSentence.isNotBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "\"$currentSentence\"",
          color = TvAmberGlow,
          fontSize = 12.sp,
          fontStyle = FontStyle.Italic,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("tts_active_sentence_caption")
        )
      }

      // Direct Speed & Auto-Scroll Sync Strip (Always accessible without opening Tune Voice)
      Spacer(modifier = Modifier.height(10.dp))
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(TvSurfaceVariant)
            .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(TvSurfaceHighlight)
              .clickable { viewModel.stepTtsRate(-0.25f) }
              .padding(horizontal = 10.dp, vertical = 4.dp)
              .testTag("tts_speed_decrease")
          ) {
            Text("-", color = TvAmberGlow, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }

          Text(
            text = "${String.format(java.util.Locale.US, "%.2fx", ttsSettings.speechRate)}",
            color = TvTextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier
              .padding(horizontal = 4.dp)
              .testTag("tts_speed_label")
          )

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(TvSurfaceHighlight)
              .clickable { viewModel.stepTtsRate(0.25f) }
              .padding(horizontal = 10.dp, vertical = 4.dp)
              .testTag("tts_speed_increase")
          ) {
            Text("+", color = TvAmberGlow, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (ttsSettings.autoScrollSync) TvAmberPrimary else TvSurfaceVariant)
            .border(
              1.dp,
              if (ttsSettings.autoScrollSync) TvAmberGlow else TvBorderSubtle,
              RoundedCornerShape(8.dp)
            )
            .clickable { viewModel.toggleTtsAutoScrollSync() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("tts_autoscroll_toggle")
        ) {
          Text(
            text = if (ttsSettings.autoScrollSync) "Auto-Scroll: ON" else "Auto-Scroll: OFF",
            color = if (ttsSettings.autoScrollSync) Color(0xFF0F172A) else TvTextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      if (showVoiceTuner) {
        // Expandable Voice Pitch, Speech Rate Slider, Boost & Offline Voices
        Spacer(modifier = Modifier.height(10.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(TvSurfaceVariant)
            .padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // Speech Rate Slider & Presets
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Speech Rate (${String.format(java.util.Locale.US, "%.2fx", ttsSettings.speechRate)})",
                color = TvTextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = if (ttsSettings.speechRate < 0.95f) "Slow" else if (ttsSettings.speechRate > 1.3f) "Fast" else "Normal",
                color = TvAmberGlow,
                fontSize = 11.sp
              )
            }
            Slider(
              value = ttsSettings.speechRate,
              onValueChange = { viewModel.updateTtsRate(it) },
              valueRange = 0.5f..2.5f,
              modifier = Modifier.fillMaxWidth().testTag("reader_tts_rate_slider"),
              colors = SliderDefaults.colors(thumbColor = TvAmberGlow, activeTrackColor = TvAmberPrimary)
            )
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              maxItemsInEachRow = 5,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              listOf("0.75x" to 0.75f, "1.0x" to 1.0f, "1.25x" to 1.25f, "1.5x" to 1.5f, "2.0x" to 2.0f).forEach { (lbl, rVal) ->
                val sel = kotlin.math.abs(ttsSettings.speechRate - rVal) < 0.06f
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (sel) TvAmberPrimary else TvSurfaceHighlight)
                    .clickable { viewModel.updateTtsRate(rVal) }
                    .padding(vertical = 6.dp)
                    .testTag("tts_speed_preset_$lbl"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(lbl, color = if (sel) Color(0xFF0F172A) else TvTextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }

          // Voice Pitch Slider
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Voice Pitch (${String.format(java.util.Locale.US, "%.2fx", ttsSettings.speechPitch)})",
                color = TvTextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = if (ttsSettings.speechPitch < 0.85f) "Deep Bass" else if (ttsSettings.speechPitch > 1.25f) "High Pitch" else "Natural",
                color = TvAmberGlow,
                fontSize = 11.sp
              )
            }
            Slider(
              value = ttsSettings.speechPitch,
              onValueChange = { viewModel.updateTtsPitch(it) },
              valueRange = 0.5f..2.0f,
              modifier = Modifier.fillMaxWidth().testTag("reader_tts_pitch_slider"),
              colors = SliderDefaults.colors(thumbColor = TvAmberGlow, activeTrackColor = TvAmberPrimary)
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              listOf("Deep (0.7x)" to 0.7f, "Natural (1.0x)" to 1.0f, "High (1.4x)" to 1.4f).forEach { (lbl, pVal) ->
                val sel = kotlin.math.abs(ttsSettings.speechPitch - pVal) < 0.06f
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (sel) TvAmberPrimary else TvSurfaceHighlight)
                    .clickable { viewModel.updateTtsPitch(pVal) }
                    .padding(vertical = 4.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(lbl, color = if (sel) Color(0xFF0F172A) else TvTextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }

          // Volume Boost Slider (1.0x - 3.0x)
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Volume Boost (${String.format(java.util.Locale.US, "%.1fx", ttsSettings.volumeBoost)})",
                color = TvTextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = if (ttsSettings.volumeBoost > 1.2f) "Amplified" else "Standard",
                color = TvAmberGlow,
                fontSize = 11.sp
              )
            }
            Slider(
              value = ttsSettings.volumeBoost,
              onValueChange = { viewModel.updateTtsVolumeBoost(it) },
              valueRange = 1.0f..3.0f,
              modifier = Modifier.fillMaxWidth().testTag("reader_tts_volume_boost_slider"),
              colors = SliderDefaults.colors(thumbColor = TvAmberGlow, activeTrackColor = TvAmberPrimary)
            )
          }

          // Voice Engine Picker & Offline Switch
          if (availableVoices.isNotEmpty()) {
            val voicesToShow = availableVoices.filter { !ttsSettings.offlineOnly || !it.isNetworkRequired }.take(6)
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              voicesToShow.forEach { voice ->
                val sel = ttsSettings.voiceName == voice.name
                FilterChip(
                  selected = sel,
                  onClick = { viewModel.updateTtsVoice(voice.name) },
                  label = { Text(voice.displayName.take(14), fontSize = 10.sp) },
                  modifier = Modifier.testTag("reader_tts_voice_${voice.name}")
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("Offline-Only Voices", color = TvTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
              Spacer(modifier = Modifier.width(6.dp))
              Switch(
                checked = ttsSettings.offlineOnly,
                onCheckedChange = { viewModel.setTtsOfflineOnly(it) },
                colors = SwitchDefaults.colors(checkedThumbColor = TvAmberGlow, checkedTrackColor = TvAmberPrimary),
                modifier = Modifier.testTag("reader_tts_offline_switch")
              )
            }
            TextButton(
              onClick = { viewModel.installOfflineTtsData() },
              modifier = Modifier.testTag("reader_tts_install_voices")
            ) {
              Icon(Icons.Default.Download, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Install Voices", color = TvAmberGlow, fontSize = 11.sp)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Media Player Transport Controls (Prev Page, Prev Sentence, Play/Pause, Next Sentence, Next Page)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = { viewModel.prevPage() },
          modifier = Modifier.testTag("tts_prev_page")
        ) {
          Text("Pg-", color = TvTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        IconButton(
          onClick = { viewModel.ttsManager.previousSentence() },
          modifier = Modifier.testTag("tts_prev_sentence")
        ) {
          Icon(Icons.Default.SkipPrevious, contentDescription = "Previous Sentence", tint = TvTextPrimary)
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(TvAmberGlow)
            .clickable {
              if (currentSentence.isBlank() && !isPlaying) {
                viewModel.startTtsForCurrentPage()
              } else {
                viewModel.ttsManager.playPause()
              }
            }
            .testTag("tts_play_pause_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (isPlaying) "Pause Narration" else "Play Narration",
            tint = Color(0xFF0F172A),
            modifier = Modifier.size(28.dp)
          )
        }

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(
          onClick = { viewModel.ttsManager.nextSentence() },
          modifier = Modifier.testTag("tts_next_sentence")
        ) {
          Icon(Icons.Default.SkipNext, contentDescription = "Next Sentence", tint = TvTextPrimary)
        }

        IconButton(
          onClick = { viewModel.nextPage() },
          modifier = Modifier.testTag("tts_next_page")
        ) {
          Text("Pg+", color = TvTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Controls active in System Media Notification & Lock Screen",
          color = TvTextMuted,
          fontSize = 10.sp
        )
      }
    }
  }
}

private fun buildPdfLowLightColorFilter(
  theme: ReaderThemeType,
  enabled: Boolean
): ColorFilter? {
  if (!enabled) return null
  return when (theme) {
    ReaderThemeType.AMOLED,
    ReaderThemeType.DARK,
    ReaderThemeType.SOLARIZED,
    ReaderThemeType.SEPIA_DARK,
    ReaderThemeType.HIGH_CONTRAST,
    ReaderThemeType.CONSOLE,
    ReaderThemeType.ASTIGMA -> {
      // Invert white page background to dark and gently tint text toward the active theme foreground
      val bgR = ((theme.backgroundColor shr 16) and 0xFF).toFloat()
      val bgG = ((theme.backgroundColor shr 8) and 0xFF).toFloat()
      val bgB = (theme.backgroundColor and 0xFF).toFloat()

      val fgR = ((theme.textColor shr 16) and 0xFF).toFloat()
      val fgG = ((theme.textColor shr 8) and 0xFF).toFloat()
      val fgB = (theme.textColor and 0xFF).toFloat()

      val scaleR = (bgR - fgR) / 255f
      val scaleG = (bgG - fgG) / 255f
      val scaleB = (bgB - fgB) / 255f

      ColorFilter.colorMatrix(
        ColorMatrix(
          floatArrayOf(
            scaleR, 0f, 0f, 0f, fgR,
            0f, scaleG, 0f, 0f, fgG,
            0f, 0f, scaleB, 0f, fgB,
            0f, 0f, 0f, 1f, 0f
          )
        )
      )
    }
    ReaderThemeType.SEPIA,
    ReaderThemeType.WARM_PAPER,
    ReaderThemeType.SOLARIZED_LIGHT -> {
      // Warm soft-paper multiply tint so white PDF pages feel like Sepia / Solarized paper
      val bgR = ((theme.backgroundColor shr 16) and 0xFF) / 255f
      val bgG = ((theme.backgroundColor shr 8) and 0xFF) / 255f
      val bgB = (theme.backgroundColor and 0xFF) / 255f
      ColorFilter.colorMatrix(
        ColorMatrix(
          floatArrayOf(
            bgR, 0f, 0f, 0f, 0f,
            0f, bgG, 0f, 0f, 0f,
            0f, 0f, bgB, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
          )
        )
      )
    }
    ReaderThemeType.LIGHT -> null
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisualComfortDialog(
  viewModel: AppViewModel,
  onDismiss: () -> Unit
) {
  val settings by viewModel.readerSettings.collectAsState()
  val lowLightThemes = remember { ReaderThemeType.values().filter { it.isLowLight } }
  val daylightThemes = remember { ReaderThemeType.values().filter { !it.isLowLight } }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TvSurface,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Visibility, contentDescription = null, tint = TvAmberGlow)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text("High-Contrast Themes & Comfort", color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
          Text(
            text = "Active: ${settings.theme.displayName} • ${settings.theme.formattedContrast()} ${settings.theme.wcagGrade}",
            color = TvAmberGlow,
            fontSize = 11.sp
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .heightIn(max = 520.dp)
          .verticalScroll(rememberScrollState())
      ) {
        // Low-Light & OLED TV / Mobile Themes
        Text(
          text = "Low-Light & OLED Themes (TV & Night)",
          color = TvTextSecondary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          maxItemsInEachRow = 2,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          lowLightThemes.forEach { theme ->
            ReaderThemeSwatchCard(
              theme = theme,
              isSelected = settings.theme == theme,
              onClick = { viewModel.updateReaderTheme(theme) },
              modifier = Modifier.weight(1f)
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Classic & Daylight Themes (Sepia, Solarized Light, Warm Paper, Light)
        Text(
          text = "Classic & Daylight Themes",
          color = TvTextSecondary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          maxItemsInEachRow = 2,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          daylightThemes.forEach { theme ->
            ReaderThemeSwatchCard(
              theme = theme,
              isSelected = settings.theme == theme,
              onClick = { viewModel.updateReaderTheme(theme) },
              modifier = Modifier.weight(1f)
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // PDF Low-Light Adaptive Filter Toggle
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(TvSurfaceHighlight)
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Adapt PDFs to Active Theme",
              color = TvTextPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Inverts glaring white PDF pages on OLED True Black, Solarized & Sepia Dark",
              color = TvTextMuted,
              fontSize = 10.sp
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Switch(
            checked = settings.visualComfort.invertPdfInLowLight,
            onCheckedChange = { viewModel.toggleInvertPdfInLowLight() },
            colors = SwitchDefaults.colors(checkedThumbColor = TvAmberGlow, checkedTrackColor = TvAmberPrimary),
            modifier = Modifier.testTag("reader_pdf_low_light_toggle")
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Blue Light Filter Slider (0 to 95%)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Blue Light Filter", color = TvTextSecondary, fontSize = 13.sp)
          Text("${settings.visualComfort.blueLightFilterPercent}%", color = TvAmberGlow, fontWeight = FontWeight.Bold)
        }
        Slider(
          value = settings.visualComfort.blueLightFilterPercent.toFloat(),
          onValueChange = { viewModel.updateBlueLightFilter(it.toInt()) },
          valueRange = 0f..95f,
          colors = SliderDefaults.colors(thumbColor = TvAmberGlow, activeTrackColor = TvAmberPrimary)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Reading Ruler Style
        Text("Reading Ruler (Focus Guide)", color = TvTextSecondary, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          ReadingRulerStyle.values().forEach { rStyle ->
            val sel = settings.visualComfort.rulerStyle == rStyle
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (sel) TvAmberPrimary else TvSurfaceHighlight)
                .clickable { viewModel.updateReadingRulerStyle(rStyle) }
                .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
              Text(
                text = rStyle.displayName,
                color = if (sel) Color(0xFF0F172A) else TvTextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Page Flip Animation
        Text("Page Flip Transition", color = TvTextSecondary, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(PageFlipAnimation.SLIDE, PageFlipAnimation.CURL, PageFlipAnimation.FADE, PageFlipAnimation.INSTANT).forEach { anim ->
            val sel = settings.flipAnimation == anim
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (sel) TvAmberPrimary else TvSurfaceHighlight)
                .clickable { viewModel.updatePageFlipAnimation(anim) }
                .padding(vertical = 6.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = anim.name.take(4),
                color = if (sel) Color(0xFF0F172A) else TvTextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TvButton(text = "Apply", onClick = onDismiss)
    }
  )
}

@Composable
private fun ReaderThemeSwatchCard(
  theme: ReaderThemeType,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .heightIn(min = 66.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(Color(theme.backgroundColor))
      .border(
        width = if (isSelected) 2.5.dp else 1.dp,
        color = if (isSelected) TvAmberGlow else Color(theme.textColor).copy(alpha = 0.22f),
        shape = RoundedCornerShape(10.dp)
      )
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 8.dp)
      .testTag("reader_theme_${theme.name.lowercase()}")
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Aa",
          color = Color(theme.textColor),
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Serif
        )
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(theme.accentColor).copy(alpha = 0.22f))
            .padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
          Text(
            text = "${theme.formattedContrast()} ${theme.wcagGrade}",
            color = Color(theme.textColor),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
          )
        }
      }
      Text(
        text = theme.displayName,
        color = Color(theme.textColor),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = "${theme.badgeLabel} • ${theme.description}",
        color = Color(theme.secondaryTextColor),
        fontSize = 9.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun ThumbnailGridDialog(
  totalPages: Int,
  currentPage: Int,
  onPageSelect: (Int) -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TvSurface,
    title = {
      Text("Page Skimmer Grid ($totalPages pages)", color = TvTextPrimary, fontWeight = FontWeight.Bold)
    },
    text = {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 64.dp),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(340.dp)
      ) {
        items(totalPages) { idx ->
          val p = idx + 1
          val isCur = p == currentPage
          Box(
            modifier = Modifier
              .height(84.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(if (isCur) TvAmberPrimary else TvSurfaceHighlight)
              .border(1.dp, if (isCur) TvFocusRing else TvBorderSubtle, RoundedCornerShape(6.dp))
              .clickable { onPageSelect(p) }
              .padding(4.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "Pg",
                color = if (isCur) Color(0xFF0F172A) else TvTextMuted,
                fontSize = 10.sp
              )
              Text(
                text = "$p",
                color = if (isCur) Color(0xFF0F172A) else TvTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TvButton(text = "Close", onClick = onDismiss)
    }
  )
}

@Composable
private fun TextOptimizationDialog(
  viewModel: AppViewModel,
  onDismiss: () -> Unit
) {
  val settings by viewModel.readerSettings.collectAsState()

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TvSurface,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.FormatSize, contentDescription = null, tint = TvAmberGlow)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Text & Margins Optimization",
            color = TvTextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(32.dp).testTag("reader_format_dialog_close")
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close", tint = TvTextMuted)
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 520.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // --- 1. FONT SIZE SCALING ---
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("Font Size Scaling", color = TvTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
              Spacer(modifier = Modifier.width(6.dp))
              Text("(${settings.fontSizeSp} sp)", color = TvAmberGlow, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Text(
              text = when {
                settings.fontSizeSp <= 16 -> "Compact"
                settings.fontSizeSp <= 22 -> "Standard"
                settings.fontSizeSp <= 30 -> "Large"
                else -> "Jumbo"
              },
              color = TvTextSecondary,
              fontSize = 11.sp
            )
          }

          Slider(
            value = settings.fontSizeSp.toFloat(),
            onValueChange = { viewModel.setFontSize(it.toInt()) },
            valueRange = 12f..44f,
            steps = 15,
            modifier = Modifier.testTag("reader_font_size_slider"),
            colors = SliderDefaults.colors(thumbColor = TvAmberGlow, activeTrackColor = TvAmberPrimary)
          )

          // Quick Font Size Presets
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf(
              14 to "14sp",
              18 to "18sp",
              22 to "22sp",
              28 to "28sp",
              36 to "36sp"
            ).forEach { (size, label) ->
              val isSelected = settings.fontSizeSp == size
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (isSelected) TvAmberPrimary else TvSurfaceHighlight)
                  .clickable { viewModel.setFontSize(size) }
                  .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = label,
                  color = if (isSelected) Color(0xFF0F172A) else TvTextPrimary,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        // --- 2. ADJUSTABLE HORIZONTAL MARGINS ---
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("Page Margins", color = TvTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
              Spacer(modifier = Modifier.width(6.dp))
              Text("(${settings.horizontalMarginDp} dp)", color = TvAmberGlow, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Text(
              text = when {
                settings.horizontalMarginDp <= 16 -> "Narrow"
                settings.horizontalMarginDp <= 32 -> "Handheld"
                settings.horizontalMarginDp <= 48 -> "Novel"
                else -> "Wide Focus"
              },
              color = TvTextSecondary,
              fontSize = 11.sp
            )
          }

          Slider(
            value = settings.horizontalMarginDp.toFloat(),
            onValueChange = { viewModel.setHorizontalMargin(it.toInt()) },
            valueRange = 8f..72f,
            steps = 15,
            modifier = Modifier.testTag("reader_margin_slider"),
            colors = SliderDefaults.colors(thumbColor = TvAmberGlow, activeTrackColor = TvAmberPrimary)
          )

          // Margin Presets (FlowRow 2x2 or 4-up)
          @OptIn(ExperimentalLayoutApi::class)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = 2,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf(
              12 to "Narrow (12)",
              24 to "Normal (24)",
              36 to "Novel (36)",
              52 to "Wide (52)"
            ).forEach { (margin, label) ->
              val isSelected = settings.horizontalMarginDp == margin
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (isSelected) TvAmberPrimary else TvSurfaceHighlight)
                  .clickable { viewModel.setHorizontalMargin(margin) }
                  .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = label,
                  color = if (isSelected) Color(0xFF0F172A) else TvTextPrimary,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1
                )
              }
            }
          }
        }

        // --- 3. LINE SPACING MULTIPLIER ---
        Column {
          Text("Line Spacing Multiplier", color = TvTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
          Spacer(modifier = Modifier.height(6.dp))
          @OptIn(ExperimentalLayoutApi::class)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = 2,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf(
              1.2f to "Tight 1.2x",
              1.4f to "Normal 1.4x",
              1.7f to "Relaxed 1.7x",
              2.0f to "Double 2.0x"
            ).forEach { (spacing, label) ->
              val isSelected = kotlin.math.abs(settings.lineSpacingMultiplier - spacing) < 0.05f
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (isSelected) TvAmberPrimary else TvSurfaceHighlight)
                  .clickable { viewModel.setLineSpacing(spacing) }
                  .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = label,
                  color = if (isSelected) Color(0xFF0F172A) else TvTextPrimary,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1
                )
              }
            }
          }
        }

        // --- 4. FONT FAMILY SELECTION ---
        Column {
          Text("Typeface / Font Family", color = TvTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(
              "Serif" to "Serif (Novel)",
              "Sans" to "Sans (Modern)",
              "Monospace" to "Monospace"
            ).forEach { (fam, label) ->
              val isSelected = settings.fontFamily == fam
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (isSelected) TvAmberPrimary else TvSurfaceHighlight)
                  .clickable { viewModel.setFontFamily(fam) }
                  .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = label,
                  color = if (isSelected) Color(0xFF0F172A) else TvTextPrimary,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        // --- 5. TEXT STYLES (BOLD, ITALIC, JUSTIFIED, INDENT) ---
        Column {
          Text("Typographic Styling", color = TvTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
          Spacer(modifier = Modifier.height(6.dp))
          @OptIn(ExperimentalLayoutApi::class)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = 2,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            // Bold Toggle
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (settings.isBold) TvAmberPrimary else TvSurfaceHighlight)
                .clickable { viewModel.toggleBold() }
                .padding(vertical = 8.dp)
                .testTag("reader_toggle_bold"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "Bold",
                color = if (settings.isBold) Color(0xFF0F172A) else TvTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1
              )
            }

            // Italic Toggle
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (settings.isItalic) TvAmberPrimary else TvSurfaceHighlight)
                .clickable { viewModel.toggleItalic() }
                .padding(vertical = 8.dp)
                .testTag("reader_toggle_italic"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "Italic",
                color = if (settings.isItalic) Color(0xFF0F172A) else TvTextPrimary,
                fontStyle = FontStyle.Italic,
                fontSize = 11.sp,
                maxLines = 1
              )
            }

            // Justify Toggle
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (settings.isJustified) TvAmberPrimary else TvSurfaceHighlight)
                .clickable { viewModel.toggleJustified() }
                .padding(vertical = 8.dp)
                .testTag("reader_toggle_justify"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (settings.isJustified) "Justified" else "Left Align",
                color = if (settings.isJustified) Color(0xFF0F172A) else TvTextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }

            // Paragraph Indent Toggle
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (settings.paragraphIndentDp > 0) TvAmberPrimary else TvSurfaceHighlight)
                .clickable {
                  viewModel.setParagraphIndent(if (settings.paragraphIndentDp > 0) 0 else 16)
                }
                .padding(vertical = 8.dp)
                .testTag("reader_toggle_indent"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (settings.paragraphIndentDp > 0) "Indent: ON" else "Indent: OFF",
                color = if (settings.paragraphIndentDp > 0) Color(0xFF0F172A) else TvTextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }
          }
        }

        // --- 5B. ACCESSIBILITY & READING EXPERIENCE TOGGLES ---
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Accessibility & Screen Controls", color = TvTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Bionic Reading Mode", color = TvTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              Text("Bold opening letters on words to accelerate eye fixation", color = TvTextMuted, fontSize = 10.sp)
            }
            Switch(
              checked = settings.isBionicReadingEnabled,
              onCheckedChange = { viewModel.toggleBionicReading() },
              colors = SwitchDefaults.colors(checkedThumbColor = TvAmberGlow, checkedTrackColor = TvAmberPrimary),
              modifier = Modifier.testTag("reader_bionic_reading_switch")
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Keep Screen On", color = TvTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              Text("Prevent display from dimming or sleeping while reading", color = TvTextMuted, fontSize = 10.sp)
            }
            Switch(
              checked = settings.keepScreenOn,
              onCheckedChange = { viewModel.toggleKeepScreenOn() },
              colors = SwitchDefaults.colors(checkedThumbColor = TvAmberGlow, checkedTrackColor = TvAmberPrimary),
              modifier = Modifier.testTag("reader_keep_screen_on_switch")
            )
          }

          @OptIn(ExperimentalLayoutApi::class)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = 2,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (settings.gestureDoubleTapFullscreen) TvAmberPrimary else TvSurfaceHighlight)
                .clickable { viewModel.toggleDoubleTapFullscreen() }
                .padding(vertical = 8.dp, horizontal = 6.dp)
                .testTag("reader_gesture_double_tap_toggle"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (settings.gestureDoubleTapFullscreen) "Double-Tap: ON" else "Double-Tap: OFF",
                color = if (settings.gestureDoubleTapFullscreen) Color(0xFF0F172A) else TvTextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (settings.gesturePinchToZoom) TvAmberPrimary else TvSurfaceHighlight)
                .clickable { viewModel.togglePinchToZoom() }
                .padding(vertical = 8.dp, horizontal = 6.dp)
                .testTag("reader_gesture_pinch_toggle"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (settings.gesturePinchToZoom) "Pinch Zoom: ON" else "Pinch Zoom: OFF",
                color = if (settings.gesturePinchToZoom) Color(0xFF0F172A) else TvTextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }
          }
        }

        // --- 6. LIVE TYPOGRAPHIC SAMPLE PREVIEW ---
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(TvSurfaceVariant)
            .border(1.dp, TvBorderSubtle, RoundedCornerShape(8.dp))
            .padding(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Live Sample Preview", color = TvAmberGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("${settings.fontSizeSp}sp • ${settings.horizontalMarginDp}dp margin", color = TvTextMuted, fontSize = 10.sp)
          }

          Spacer(modifier = Modifier.height(8.dp))

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(Color(settings.theme.backgroundColor))
              .padding(horizontal = (settings.horizontalMarginDp / 2).coerceIn(8, 28).dp, vertical = 10.dp)
          ) {
            val previewSample = "The sun rose slowly over the quiet harbor. Every word on this page adapts dynamically to your preferred typography and margin spacing for effortless, comfortable reading."
            val previewFamily = when (settings.fontFamily) {
              "Sans" -> FontFamily.SansSerif
              "Monospace" -> FontFamily.Monospace
              else -> FontFamily.Serif
            }
            val previewIndent = TextStyle(
              textIndent = TextIndent(
                firstLine = if (settings.paragraphIndentDp > 0) (settings.paragraphIndentDp * 0.8f).sp else 0.sp
              )
            )
            if (settings.isBionicReadingEnabled) {
              Text(
                text = BionicReadingFormatter.formatBionicText(previewSample),
                color = Color(settings.theme.textColor),
                fontSize = settings.fontSizeSp.sp,
                lineHeight = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp,
                fontStyle = if (settings.isItalic) FontStyle.Italic else FontStyle.Normal,
                textAlign = if (settings.isJustified) TextAlign.Justify else TextAlign.Start,
                style = previewIndent,
                fontFamily = previewFamily
              )
            } else {
              Text(
                text = previewSample,
                color = Color(settings.theme.textColor),
                fontSize = settings.fontSizeSp.sp,
                lineHeight = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp,
                fontWeight = if (settings.isBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (settings.isItalic) FontStyle.Italic else FontStyle.Normal,
                textAlign = if (settings.isJustified) TextAlign.Justify else TextAlign.Start,
                style = previewIndent,
                fontFamily = previewFamily
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TvButton(
        text = "Apply Settings",
        onClick = onDismiss
      )
    }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParagraphContextMenuDialog(
  paragraph: String,
  onLookupWord: (String) -> Unit,
  onHighlightParagraph: () -> Unit,
  onDismiss: () -> Unit
) {
  val words = remember(paragraph) {
    paragraph.split(Regex("\\s+"))
      .map { token -> token.trim { !it.isLetter() } }
      .filter { it.length >= 2 }
      .distinctBy { it.lowercase() }
      .take(24)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TvSurface,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Translate, contentDescription = null, tint = TvCyanSecondary)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Word Lookup & Context Menu", color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Default.Close, contentDescription = "Close", tint = TvTextMuted)
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 380.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = "Select any word from this paragraph to view its dictionary definition and pronunciation:",
          color = TvTextSecondary,
          fontSize = 12.sp
        )

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          words.forEach { w ->
            FilterChip(
              selected = false,
              onClick = { onLookupWord(w) },
              label = { Text(w, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
              colors = FilterChipDefaults.filterChipColors(
                containerColor = TvSurfaceHighlight,
                labelColor = TvAmberGlow
              ),
              modifier = Modifier.testTag("context_word_chip_${w.lowercase()}")
            )
          }
        }
      }
    },
    confirmButton = {
      TvButton(
        text = "Highlight / Add Note",
        icon = Icons.Default.Highlight,
        onClick = onHighlightParagraph,
        testTag = "context_menu_highlight_btn"
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TvTextSecondary)
      }
    }
  )
}

