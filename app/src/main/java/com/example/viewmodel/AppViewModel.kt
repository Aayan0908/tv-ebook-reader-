package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudSyncManager
import com.example.data.cloud.CloudSyncStatus
import com.example.data.cloud.signOutWithCleanup
import com.example.data.local.AppDatabase
import com.example.data.local.ReadingPositionEntity
import com.example.data.model.AppGeneralSettings
import com.example.data.model.AppThemeModeOption
import com.example.data.model.AutoScrollMode
import com.example.data.kodi.DiscoveredKodiHost
import com.example.data.kodi.KViewerProviderEngine
import com.example.data.kodi.KodiManager
import com.example.data.model.Book
import com.example.data.model.BookFormat
import com.example.data.model.BookSourceType
import com.example.data.model.Bookmark
import com.example.data.model.ComicFitMode
import com.example.data.model.ComicReadingDirection
import com.example.data.model.CustomCollection
import com.example.data.model.Highlight
import com.example.data.model.HighlightColor
import com.example.data.model.KViewerChapterItem
import com.example.data.model.KViewerProviderConfig
import com.example.data.model.KViewerSeriesItem
import com.example.data.model.KodiAddonInfo
import com.example.data.model.KodiFileItem
import com.example.data.model.KodiServerConfig
import com.example.data.model.OpdsBookEntry
import com.example.data.model.OpdsFeed
import com.example.data.model.WebsiteSourceConfig
import com.example.data.model.WebArticleContent
import com.example.data.model.WebScrapedEbook
import com.example.data.web.WebsiteSourceManager
import com.example.data.model.PageFlipAnimation
import com.example.data.model.ParsedBook
import com.example.data.model.ReaderSettings
import com.example.data.model.ReaderThemeType
import com.example.data.model.ReadingRulerStyle
import com.example.data.model.ReadingStatsData
import com.example.data.model.SecuritySettings
import com.example.data.model.SmbFileItem
import com.example.data.model.SmbShareConfig
import com.example.data.model.StorageVolumeInfo
import com.example.data.model.TtsSettings
import com.example.data.model.VisualComfortSettings
import com.example.data.model.VoiceOptionInfo
import com.example.data.opds.OpdsManager
import com.example.data.parser.EbookParser
import com.example.data.parser.ReaderTtsTextExtractor
import com.example.data.repository.BookAutoTagger
import com.example.data.repository.BookRepository
import com.example.data.repository.GutenbergBook
import com.example.data.smb.SmbDiagnosticReport
import com.example.data.smb.SmbManager
import com.example.data.storage.NoteExporter
import com.example.data.storage.StorageManager
import com.example.data.tts.TtsManager
import com.example.data.voice.VoiceCommand
import com.example.data.voice.VoiceCommandController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed class Screen {
  object Home : Screen()
  object Library : Screen()
  data class Reader(val book: Book) : Screen()
  object SmbShares : Screen()
  object Kodi : Screen()
  object Sources : Screen()
  object Opds : Screen()
  object NotesDashboard : Screen()
  object Stats : Screen()
  object Settings : Screen()
  object SecurityLock : Screen()
}

class AppViewModel(
  application: Application,
  val userId: String = ""
) : AndroidViewModel(application) {
  companion object {
    fun provideFactory(application: Application, userId: String): ViewModelProvider.Factory {
      return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return AppViewModel(application, userId) as T
        }
      }
    }
  }

  private val repository = BookRepository(application, userId)
  private val database = AppDatabase.getInstance(application, userId)
  val cloudSyncManager = CloudSyncManager(application, repository, database)
  val voiceCommandController = VoiceCommandController(application)
  val ttsManager = TtsManager(application)

  val books: StateFlow<List<Book>> = repository.books
  val bookmarks: StateFlow<List<Bookmark>> = repository.bookmarks
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )
  val highlights: StateFlow<List<Highlight>> = repository.highlights
  val collections: StateFlow<List<CustomCollection>> = repository.collections
  val smbShares: StateFlow<List<SmbShareConfig>> = repository.smbShares
  val opdsFeeds: StateFlow<List<OpdsFeed>> = repository.opdsFeeds
  val kodiServers: StateFlow<List<KodiServerConfig>> = repository.kodiServers
  val kViewerProviders: StateFlow<List<KViewerProviderConfig>> = repository.kViewerProviders
  val websiteSources: StateFlow<List<WebsiteSourceConfig>> = repository.websiteSources
  val readerSettings: StateFlow<ReaderSettings> = repository.readerSettings
  val ttsSettings: StateFlow<TtsSettings> = repository.ttsSettings
  val securitySettings: StateFlow<SecuritySettings> = repository.securitySettings
  val generalSettings: StateFlow<AppGeneralSettings> = repository.generalSettings

  val readingPositions: StateFlow<List<ReadingPositionEntity>> = repository.readingPositions
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )

  val availableVoices: StateFlow<List<VoiceOptionInfo>> = ttsManager.availableVoices

  val readingStats: StateFlow<ReadingStatsData> = combine(
    books,
    readingPositions,
    highlights
  ) { bookList, positions, highlightList ->
    val totalPagesRead = (positions.sumOf { it.lastPage } +
      bookList.filter { b -> positions.none { it.bookId == b.id } }.sumOf { it.currentPage })
      .coerceAtLeast(1)
    val completedCount = positions.count { it.isFinished } +
      bookList.count { b -> positions.none { it.bookId == b.id } && b.progress >= 0.99f }
    val activeSessions = (positions.size + bookList.count { it.currentPage > 1 }).coerceAtLeast(1)
    val avgPages = (totalPagesRead.toFloat() / activeSessions.toFloat()).coerceAtLeast(1f)
    val totalMinutes = (totalPagesRead * 2L + highlightList.size * 3L).coerceAtLeast(15L)

    val formatCounts = if (bookList.isEmpty()) {
      mapOf("EPUB" to 100)
    } else {
      val grouped = bookList.groupingBy { it.format.extension.uppercase() }.eachCount()
      val totalBooks = bookList.size.toFloat()
      grouped.mapValues { (_, count) -> ((count / totalBooks) * 100f).toInt().coerceAtLeast(1) }
    }

    ReadingStatsData(
      totalReadingTimeMinutes = totalMinutes,
      booksCompletedCount = completedCount,
      currentStreakDays = if (totalPagesRead > 0) 7 else 0,
      averagePagesPerSession = avgPages,
      totalPagesRead = totalPagesRead,
      formatBreakdown = formatCounts
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = ReadingStatsData()
  )

  private val _librarySearchQuery = MutableStateFlow("")
  val librarySearchQuery: StateFlow<String> = _librarySearchQuery.asStateFlow()

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  val libraryBooks: StateFlow<List<Book>> = _librarySearchQuery
    .flatMapLatest { query -> repository.searchBooksInRoom(query) }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )

  private val _currentScreen = MutableStateFlow<Screen>(
    if (repository.securitySettings.value.isPinProtected) Screen.SecurityLock else Screen.Home
  )
  val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

  private val _screenHistory = mutableListOf<Screen>()

  // Reader state
  private val _activeBook = MutableStateFlow<Book?>(null)
  val activeBook: StateFlow<Book?> = _activeBook.asStateFlow()

  private val _parsedBook = MutableStateFlow<ParsedBook?>(null)
  val parsedBook: StateFlow<ParsedBook?> = _parsedBook.asStateFlow()

  private val _currentPage = MutableStateFlow(1)
  val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

  private val _pdfPageBitmap = MutableStateFlow<Bitmap?>(null)
  val pdfPageBitmap: StateFlow<Bitmap?> = _pdfPageBitmap.asStateFlow()

  private val _isLoadingPdfPage = MutableStateFlow(false)
  val isLoadingPdfPage: StateFlow<Boolean> = _isLoadingPdfPage.asStateFlow()

  private val _isReaderToolbarVisible = MutableStateFlow(true)
  val isReaderToolbarVisible: StateFlow<Boolean> = _isReaderToolbarVisible.asStateFlow()

  private val _isSideDrawerOpen = MutableStateFlow(false)
  val isSideDrawerOpen: StateFlow<Boolean> = _isSideDrawerOpen.asStateFlow()

  private val _isCommandMenuOpen = MutableStateFlow(false)
  val isCommandMenuOpen: StateFlow<Boolean> = _isCommandMenuOpen.asStateFlow()

  private val _isVoiceDialogOpen = MutableStateFlow(false)
  val isVoiceDialogOpen: StateFlow<Boolean> = _isVoiceDialogOpen.asStateFlow()

  private val _isAutoTagging = MutableStateFlow(false)
  val isAutoTagging: StateFlow<Boolean> = _isAutoTagging.asStateFlow()

  private val _isVisualComfortModalOpen = MutableStateFlow(false)
  val isVisualComfortModalOpen: StateFlow<Boolean> = _isVisualComfortModalOpen.asStateFlow()

  private val _isFormatSheetOpen = MutableStateFlow(false)
  val isFormatSheetOpen: StateFlow<Boolean> = _isFormatSheetOpen.asStateFlow()

  private val _isThumbnailGridOpen = MutableStateFlow(false)
  val isThumbnailGridOpen: StateFlow<Boolean> = _isThumbnailGridOpen.asStateFlow()

  private val _isTtsBarVisible = MutableStateFlow(false)
  val isTtsBarVisible: StateFlow<Boolean> = _isTtsBarVisible.asStateFlow()

  private val _isPreparingTtsPage = MutableStateFlow(false)
  val isPreparingTtsPage: StateFlow<Boolean> = _isPreparingTtsPage.asStateFlow()

  private val _activeTtsSpokenText = MutableStateFlow("")
  val activeTtsSpokenText: StateFlow<String> = _activeTtsSpokenText.asStateFlow()

  private val _activeFootnote = MutableStateFlow<String?>(null)
  val activeFootnote: StateFlow<String?> = _activeFootnote.asStateFlow()

  // Auto Scroll Engine
  private val _isAutoScrolling = MutableStateFlow(false)
  val isAutoScrolling: StateFlow<Boolean> = _isAutoScrolling.asStateFlow()

  private var isScrollContainerHandlingAutoScroll = false
  private var ttsPageLoadJob: Job? = null

  // SMB State
  private val _isTestingSmb = MutableStateFlow(false)
  val isTestingSmb: StateFlow<Boolean> = _isTestingSmb.asStateFlow()

  private val _smbDiagnosticReport = MutableStateFlow<SmbDiagnosticReport?>(null)
  val smbDiagnosticReport: StateFlow<SmbDiagnosticReport?> = _smbDiagnosticReport.asStateFlow()

  private val _activeBrowsingShare = MutableStateFlow<SmbShareConfig?>(null)
  val activeBrowsingShare: StateFlow<SmbShareConfig?> = _activeBrowsingShare.asStateFlow()

  private val _remoteDirectoryPath = MutableStateFlow("")
  val remoteDirectoryPath: StateFlow<String> = _remoteDirectoryPath.asStateFlow()

  private val _remoteFiles = MutableStateFlow<List<SmbFileItem>>(emptyList())
  val remoteFiles: StateFlow<List<SmbFileItem>> = _remoteFiles.asStateFlow()

  private val _isLoadingRemoteFiles = MutableStateFlow(false)
  val isLoadingRemoteFiles: StateFlow<Boolean> = _isLoadingRemoteFiles.asStateFlow()

  private val _discoveredSmbHosts = MutableStateFlow<List<com.example.data.smb.DiscoveredSmbHost>>(emptyList())
  val discoveredSmbHosts: StateFlow<List<com.example.data.smb.DiscoveredSmbHost>> = _discoveredSmbHosts.asStateFlow()

  private val _isDiscoveringSmb = MutableStateFlow(false)
  val isDiscoveringSmb: StateFlow<Boolean> = _isDiscoveringSmb.asStateFlow()

  private val _smbConnectionError = MutableStateFlow<String?>(null)
  val smbConnectionError: StateFlow<String?> = _smbConnectionError.asStateFlow()

  // OPDS State
  private val _opdsBooks = MutableStateFlow<List<OpdsBookEntry>>(emptyList())
  val opdsBooks: StateFlow<List<OpdsBookEntry>> = _opdsBooks.asStateFlow()

  private val _isLoadingOpds = MutableStateFlow(false)
  val isLoadingOpds: StateFlow<Boolean> = _isLoadingOpds.asStateFlow()

  // Kodi & KodicsMAX State
  private val _discoveredKodiHosts = MutableStateFlow<List<DiscoveredKodiHost>>(emptyList())
  val discoveredKodiHosts: StateFlow<List<DiscoveredKodiHost>> = _discoveredKodiHosts.asStateFlow()

  private val _isDiscoveringKodi = MutableStateFlow(false)
  val isDiscoveringKodi: StateFlow<Boolean> = _isDiscoveringKodi.asStateFlow()

  private val _activeKodiServer = MutableStateFlow<KodiServerConfig?>(null)
  val activeKodiServer: StateFlow<KodiServerConfig?> = _activeKodiServer.asStateFlow()

  private val _kodiAddons = MutableStateFlow<List<KodiAddonInfo>>(emptyList())
  val kodiAddons: StateFlow<List<KodiAddonInfo>> = _kodiAddons.asStateFlow()

  private val _kodiDirectoryPath = MutableStateFlow("")
  val kodiDirectoryPath: StateFlow<String> = _kodiDirectoryPath.asStateFlow()

  private val _kodiPathHistory = mutableListOf<String>()

  private val _kodiFiles = MutableStateFlow<List<KodiFileItem>>(emptyList())
  val kodiFiles: StateFlow<List<KodiFileItem>> = _kodiFiles.asStateFlow()

  private val _isLoadingKodi = MutableStateFlow(false)
  val isLoadingKodi: StateFlow<Boolean> = _isLoadingKodi.asStateFlow()

  private val _kodiConnectionError = MutableStateFlow<String?>(null)
  val kodiConnectionError: StateFlow<String?> = _kodiConnectionError.asStateFlow()

  // K-Viewer JSON Provider State
  private val _kViewerSeries = MutableStateFlow<List<KViewerSeriesItem>>(emptyList())
  val kViewerSeries: StateFlow<List<KViewerSeriesItem>> = _kViewerSeries.asStateFlow()

  private val _kViewerChapters = MutableStateFlow<List<KViewerChapterItem>>(emptyList())
  val kViewerChapters: StateFlow<List<KViewerChapterItem>> = _kViewerChapters.asStateFlow()

  private val _isLoadingKViewer = MutableStateFlow(false)
  val isLoadingKViewer: StateFlow<Boolean> = _isLoadingKViewer.asStateFlow()

  private val _kViewerError = MutableStateFlow<String?>(null)
  val kViewerError: StateFlow<String?> = _kViewerError.asStateFlow()

  // Website Source State
  private val _activeWebsiteContent = MutableStateFlow<WebArticleContent?>(null)
  val activeWebsiteContent: StateFlow<WebArticleContent?> = _activeWebsiteContent.asStateFlow()

  private val _isLoadingWebsite = MutableStateFlow(false)
  val isLoadingWebsite: StateFlow<Boolean> = _isLoadingWebsite.asStateFlow()

  private val _websiteErrorMessage = MutableStateFlow<String?>(null)
  val websiteErrorMessage: StateFlow<String?> = _websiteErrorMessage.asStateFlow()

  // Storage / USB State
  private val _storageVolumes = MutableStateFlow<List<StorageVolumeInfo>>(emptyList())
  val storageVolumes: StateFlow<List<StorageVolumeInfo>> = _storageVolumes.asStateFlow()

  private val _scannedLocalBooks = MutableStateFlow<List<File>>(emptyList())
  val scannedLocalBooks: StateFlow<List<File>> = _scannedLocalBooks.asStateFlow()

  private val _isScanningStorage = MutableStateFlow(false)
  val isScanningStorage: StateFlow<Boolean> = _isScanningStorage.asStateFlow()

  private val _downloadProgress = MutableStateFlow<Float?>(null)
  val downloadProgress: StateFlow<Float?> = _downloadProgress.asStateFlow()

  private val _userFeedbackMessage = MutableStateFlow<String?>(null)
  val userFeedbackMessage: StateFlow<String?> = _userFeedbackMessage.asStateFlow()

  init {
    refreshStorageVolumes()
    startAutoScrollEngine()
    ttsManager.refreshVoicesNow()
    voiceCommandController.onCommandRecognized = { cmd ->
      handleVoiceCommand(cmd)
    }
    ttsManager.setOnPageFinishedListener {
      viewModelScope.launch {
        if (_isTtsBarVisible.value && _currentScreen.value is Screen.Reader) {
          val book = _activeBook.value ?: return@launch
          val total = (_parsedBook.value?.totalPages ?: 1).coerceAtLeast(1)
          if (_currentPage.value < total) {
            if (ttsSettings.value.autoScrollSync) {
              nextPage(fromTtsAutoAdvance = true)
              delay(220)
              startTtsForCurrentPage()
            } else {
              showFeedback("Finished page ${_currentPage.value} of $total")
            }
          } else {
            showFeedback("Finished narration for ${book.title}")
          }
        }
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    voiceCommandController.stopListening()
    cloudSyncManager.detachListeners()
    ttsManager.shutdown()
  }

  fun unlockSecurity() {
    _currentScreen.value = Screen.Home
  }

  fun navigateTo(screen: Screen) {
    if (_currentScreen.value != screen) {
      _screenHistory.add(_currentScreen.value)
      _currentScreen.value = screen
    }
  }

  fun navigateBack(): Boolean {
    return if (_screenHistory.isNotEmpty()) {
      val prev = _screenHistory.removeAt(_screenHistory.lastIndex)
      _currentScreen.value = prev
      true
    } else if (_currentScreen.value !is Screen.Home) {
      _currentScreen.value = Screen.Home
      true
    } else {
      false
    }
  }

  fun openBook(book: Book) {
    _activeBook.value = book
    _currentPage.value = book.currentPage.coerceAtLeast(1)
    _isReaderToolbarVisible.value = true
    _isSideDrawerOpen.value = false
    _isCommandMenuOpen.value = false
    _isVoiceDialogOpen.value = false
    _isVisualComfortModalOpen.value = false
    _isThumbnailGridOpen.value = false
    _isFormatSheetOpen.value = false
    _isAutoScrolling.value = false
    isScrollContainerHandlingAutoScroll = false
    ttsPageLoadJob?.cancel()
    _isPreparingTtsPage.value = false
    _activeTtsSpokenText.value = ""
    ttsManager.stop()
    _isTtsBarVisible.value = false
    navigateTo(Screen.Reader(book))

    viewModelScope.launch {
      val file = File(book.fileUri)
      val parsed = EbookParser.parseBook(getApplication(), file, book.format)
      _parsedBook.value = parsed

      val total = parsed.totalPages.coerceAtLeast(1)
      val safePage = book.currentPage.coerceIn(1, total)
      _currentPage.value = safePage
      repository.updateBookProgress(book.id, safePage, total)

      if (book.format == BookFormat.PDF) {
        loadPdfPage(file, safePage - 1)
      } else if (book.format == BookFormat.CBZ || book.format == BookFormat.CBR) {
        refreshComicRollingCache(file, parsed, safePage)
      }
    }
  }

  private fun loadPdfPage(file: File, pageIndex: Int) {
    viewModelScope.launch(Dispatchers.IO) {
      _isLoadingPdfPage.value = true
      val bitmap = EbookParser.renderPdfPage(file, pageIndex)
      _pdfPageBitmap.value = bitmap
      _isLoadingPdfPage.value = false
    }
  }

  private fun refreshComicRollingCache(file: File, parsed: ParsedBook, targetPage: Int) {
    val entries = parsed.pages.mapNotNull { line ->
      if (line.startsWith("CBZ_IMAGE:")) line.removePrefix("CBZ_IMAGE:") else null
    }
    if (entries.isEmpty()) return
    val radius = readerSettings.value.comicRollingCacheRadius
    viewModelScope.launch {
      val extracted = EbookParser.extractComicPageWindow(
        context = getApplication(),
        file = file,
        entryNames = entries,
        currentPageIndex = (targetPage - 1).coerceAtLeast(0),
        radius = radius
      )
      if (extracted.isNotEmpty()) {
        val current = _parsedBook.value ?: return@launch
        val merged = current.pageImages.toMutableMap()
        extracted.forEach { (pg, path) -> merged[pg] = listOf(path) }
        _parsedBook.value = current.copy(pageImages = merged)
      }
    }
  }

  fun nextPage(fromTtsAutoAdvance: Boolean = false) {
    val step = if (readerSettings.value.dualPageLandscape) 2 else 1
    val total = _parsedBook.value?.totalPages ?: 1
    if (_currentPage.value < total) {
      val next = (_currentPage.value + step).coerceAtMost(total)
      _currentPage.value = next
      _activeBook.value?.let { b ->
        repository.updateBookProgress(b.id, next, total)
        if (b.format == BookFormat.PDF) {
          loadPdfPage(File(b.fileUri), next - 1)
        } else if (b.format == BookFormat.CBZ || b.format == BookFormat.CBR) {
          _parsedBook.value?.let { parsed -> refreshComicRollingCache(File(b.fileUri), parsed, next) }
        }
      }
      if (!fromTtsAutoAdvance && _isTtsBarVisible.value && ttsManager.isPlaying.value) {
        startTtsForCurrentPage()
      }
    }
  }

  fun prevPage() {
    val step = if (readerSettings.value.dualPageLandscape) 2 else 1
    if (_currentPage.value > 1) {
      val prev = (_currentPage.value - step).coerceAtLeast(1)
      _currentPage.value = prev
      val total = _parsedBook.value?.totalPages ?: 1
      _activeBook.value?.let { b ->
        repository.updateBookProgress(b.id, prev, total)
        if (b.format == BookFormat.PDF) {
          loadPdfPage(File(b.fileUri), prev - 1)
        } else if (b.format == BookFormat.CBZ || b.format == BookFormat.CBR) {
          _parsedBook.value?.let { parsed -> refreshComicRollingCache(File(b.fileUri), parsed, prev) }
        }
      }
      if (_isTtsBarVisible.value && ttsManager.isPlaying.value) {
        startTtsForCurrentPage()
      }
    }
  }

  fun jumpToPage(page: Int) {
    val total = _parsedBook.value?.totalPages ?: 1
    val target = page.coerceIn(1, total)
    _currentPage.value = target
    _activeBook.value?.let { b ->
      repository.updateBookProgress(b.id, target, total)
      if (b.format == BookFormat.PDF) {
        loadPdfPage(File(b.fileUri), target - 1)
      } else if (b.format == BookFormat.CBZ || b.format == BookFormat.CBR) {
        _parsedBook.value?.let { parsed -> refreshComicRollingCache(File(b.fileUri), parsed, target) }
      }
    }
    if (_isTtsBarVisible.value && ttsManager.isPlaying.value) {
      startTtsForCurrentPage()
    }
  }

  fun toggleReaderToolbar() {
    _isReaderToolbarVisible.value = !_isReaderToolbarVisible.value
  }

  fun toggleVisualComfortModal() {
    _isVisualComfortModalOpen.value = !_isVisualComfortModalOpen.value
    if (_isVisualComfortModalOpen.value) {
      _isFormatSheetOpen.value = false
    }
  }

  fun toggleFormatSheet() {
    _isFormatSheetOpen.value = !_isFormatSheetOpen.value
    if (_isFormatSheetOpen.value) {
      _isVisualComfortModalOpen.value = false
      _isThumbnailGridOpen.value = false
    }
  }

  fun toggleThumbnailGrid() {
    _isThumbnailGridOpen.value = !_isThumbnailGridOpen.value
  }

  fun toggleSideDrawer() {
    _isSideDrawerOpen.value = !_isSideDrawerOpen.value
    if (_isSideDrawerOpen.value) {
      _isVisualComfortModalOpen.value = false
      _isFormatSheetOpen.value = false
      _isCommandMenuOpen.value = false
    }
  }

  fun toggleCommandMenu() {
    _isCommandMenuOpen.value = !_isCommandMenuOpen.value
  }

  fun toggleVoiceDialog() {
    _isVoiceDialogOpen.value = !_isVoiceDialogOpen.value
  }

  fun startVoiceRecognition() {
    voiceCommandController.startListening()
  }

  fun stopVoiceRecognition() {
    voiceCommandController.stopListening()
  }

  private fun handleVoiceCommand(command: VoiceCommand) {
    when (command) {
      is VoiceCommand.NextPage -> {
        nextPage()
        showFeedback("Voice: Next Page")
      }
      is VoiceCommand.PrevPage -> {
        prevPage()
        showFeedback("Voice: Previous Page")
      }
      is VoiceCommand.JumpToPage -> {
        jumpToPage(command.page)
        showFeedback("Voice: Jumped to Page ${command.page}")
      }
      is VoiceCommand.PlayTts -> {
        if (!_isTtsBarVisible.value) {
          toggleTtsBar()
        } else {
          ttsManager.play()
        }
        showFeedback("Voice: Narration Started")
      }
      is VoiceCommand.PauseTts -> {
        ttsManager.pause()
        showFeedback("Voice: Narration Paused")
      }
      is VoiceCommand.StopTts -> {
        ttsManager.stop()
        _isTtsBarVisible.value = false
        showFeedback("Voice: Narration Stopped")
      }
      is VoiceCommand.FasterTts -> {
        updateTtsRate((ttsSettings.value.speechRate + 0.25f).coerceAtMost(2.5f))
        showFeedback("Voice: TTS Speed ${String.format("%.2fx", ttsSettings.value.speechRate)}")
      }
      is VoiceCommand.SlowerTts -> {
        updateTtsRate((ttsSettings.value.speechRate - 0.25f).coerceAtLeast(0.5f))
        showFeedback("Voice: TTS Speed ${String.format("%.2fx", ttsSettings.value.speechRate)}")
      }
      is VoiceCommand.VolumeBoost -> {
        val nextBoost = (ttsSettings.value.volumeBoost + 0.5f).coerceAtMost(3.0f)
        updateTtsVolumeBoost(nextBoost)
        showFeedback("Voice: Volume Boost ${String.format("%.1fx", nextBoost)}")
      }
      is VoiceCommand.VolumeMax -> {
        updateTtsVolumeBoost(3.0f)
        showFeedback("Voice: Max Volume Boost (3.0x)")
      }
      is VoiceCommand.ToggleBookmark -> toggleBookmarkCurrentPage()
      is VoiceCommand.ToggleNightMode -> updateReaderTheme(ReaderThemeType.DARK)
      is VoiceCommand.ToggleOledTrueBlackMode -> {
        updateReaderTheme(ReaderThemeType.AMOLED)
        showFeedback("Theme: OLED True Black")
      }
      is VoiceCommand.ToggleSepiaMode -> updateReaderTheme(ReaderThemeType.SEPIA)
      is VoiceCommand.ToggleSepiaDarkMode -> {
        updateReaderTheme(ReaderThemeType.SEPIA_DARK)
        showFeedback("Theme: Sepia Dark")
      }
      is VoiceCommand.ToggleSolarizedDarkMode -> {
        updateReaderTheme(ReaderThemeType.SOLARIZED)
        showFeedback("Theme: Solarized Dark")
      }
      is VoiceCommand.ToggleSolarizedLightMode -> {
        updateReaderTheme(ReaderThemeType.SOLARIZED_LIGHT)
        showFeedback("Theme: Solarized Light")
      }
      is VoiceCommand.ToggleHighContrastMode -> {
        updateReaderTheme(ReaderThemeType.HIGH_CONTRAST)
        showFeedback("Theme: High-Contrast")
      }
      is VoiceCommand.ToggleLightMode -> updateReaderTheme(ReaderThemeType.LIGHT)
      is VoiceCommand.ToggleBionicReading -> toggleBionicReading()
      is VoiceCommand.OpenTableOfContents -> toggleSideDrawer()
      is VoiceCommand.OpenBookmarks -> toggleSideDrawer()
      is VoiceCommand.ToggleAutoScroll -> toggleAutoScroll()
      is VoiceCommand.Unknown -> showFeedback("Heard: \"${command.rawText}\"")
    }
  }

  fun startTtsForCurrentPage() {
    val book = _activeBook.value ?: return
    val parsed = _parsedBook.value ?: return
    val page = _currentPage.value
    val total = parsed.totalPages.coerceAtLeast(1)
    val isRtlManga = readerSettings.value.comicDirection == ComicReadingDirection.RTL

    ttsPageLoadJob?.cancel()
    ttsPageLoadJob = viewModelScope.launch {
      _isPreparingTtsPage.value = true
      val resolvedText = ReaderTtsTextExtractor.resolvePageTextForTts(
        context = getApplication(),
        book = book,
        parsedBook = parsed,
        pageNumber = page,
        isRtlManga = isRtlManga
      )
      _activeTtsSpokenText.value = resolvedText
      _isPreparingTtsPage.value = false

      if (_isTtsBarVisible.value && _activeBook.value?.id == book.id) {
        ttsManager.startSpeakingPage(
          bookTitle = book.title,
          bookAuthor = book.author,
          page = page,
          totalPages = total,
          pageText = resolvedText,
          settings = ttsSettings.value
        )
      }
    }
  }

  fun toggleTtsBar() {
    _isTtsBarVisible.value = !_isTtsBarVisible.value
    if (_isTtsBarVisible.value) {
      startTtsForCurrentPage()
      showFeedback("Text-to-Speech Narration Active")
    } else {
      ttsPageLoadJob?.cancel()
      _isPreparingTtsPage.value = false
      _activeTtsSpokenText.value = ""
      ttsManager.stop()
    }
  }

  fun toggleTtsAutoScrollSync() {
    val updated = ttsSettings.value.copy(autoScrollSync = !ttsSettings.value.autoScrollSync)
    repository.updateTtsSettings(updated)
    showFeedback(
      if (updated.autoScrollSync) "TTS Auto-Scroll & Page Advance ON"
      else "TTS Auto-Scroll & Page Advance OFF"
    )
  }

  fun stepTtsRate(delta: Float) {
    val nextRate = (((ttsSettings.value.speechRate + delta) * 100f).toInt() / 100f).coerceIn(0.5f, 2.5f)
    updateTtsRate(nextRate)
    showFeedback("Narration Speed: ${String.format(java.util.Locale.US, "%.2fx", nextRate)}")
  }

  fun reportScrollContainerAutoScroll(active: Boolean) {
    isScrollContainerHandlingAutoScroll = active
  }

  fun toggleAutoScroll() {
    _isAutoScrolling.value = !_isAutoScrolling.value
    if (_isAutoScrolling.value) {
      showFeedback("Auto-scroll activated (${String.format("%.1fx", readerSettings.value.autoScrollSpeed)})")
    } else {
      isScrollContainerHandlingAutoScroll = false
      showFeedback("Auto-scroll paused")
    }
  }

  fun setAutoScrollSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 5.0f)
    repository.updateReaderSettings(readerSettings.value.copy(autoScrollSpeed = clamped))
  }

  fun adjustAutoScrollSpeed(delta: Float) {
    val newSpeed = (readerSettings.value.autoScrollSpeed + delta).coerceIn(0.5f, 5.0f)
    setAutoScrollSpeed(newSpeed)
    showFeedback("Auto-scroll speed: ${String.format("%.1fx", newSpeed)}")
  }

  private fun startAutoScrollEngine() {
    viewModelScope.launch {
      var accumulatedMs = 0L
      while (isActive) {
        val isTtsActivelySpeaking = _isTtsBarVisible.value && ttsManager.isPlaying.value
        if (_isAutoScrolling.value &&
          _currentScreen.value is Screen.Reader &&
          !isScrollContainerHandlingAutoScroll &&
          !isTtsActivelySpeaking
        ) {
          delay(100)
          accumulatedMs += 100
          val speed = readerSettings.value.autoScrollSpeed.coerceAtLeast(0.5f)
          val targetDelayMs = (4000L / speed).toLong()
          if (accumulatedMs >= targetDelayMs) {
            accumulatedMs = 0L
            val total = _parsedBook.value?.totalPages ?: 1
            if (_currentPage.value < total) {
              nextPage()
            } else {
              _isAutoScrolling.value = false
              showFeedback("Auto-scroll reached end of book")
            }
          }
        } else {
          accumulatedMs = 0L
          delay(200)
        }
      }
    }
  }

  // Highlights & Notes
  fun addHighlightToCurrentPage(textSnippet: String, note: String = "", color: HighlightColor = HighlightColor.YELLOW) {
    val book = _activeBook.value ?: return
    val page = _currentPage.value
    val highlight = Highlight(
      bookId = book.id,
      bookTitle = book.title,
      page = page,
      textSnippet = textSnippet.take(240),
      note = note,
      color = color,
      chapterTitle = "Page $page"
    )
    repository.addHighlight(highlight)
    showFeedback("Highlight added to Notes Database")
  }

  fun removeHighlight(id: String) {
    repository.removeHighlight(id)
    showFeedback("Highlight removed")
  }

  fun toggleBookmarkCurrentPage(note: String = "") {
    val book = _activeBook.value ?: return
    val page = _currentPage.value
    viewModelScope.launch {
      val isBookmarked = repository.isPageBookmarked(book.id, page)
      if (isBookmarked) {
        repository.removeBookmarkByPage(book.id, page)
        showFeedback("Bookmark removed from page $page")
      } else {
        val preview = _parsedBook.value?.pages?.getOrNull(page - 1)?.take(120) ?: "Page $page"
        repository.addBookmark(
          bookId = book.id,
          page = page,
          snippet = preview,
          title = "Page $page",
          note = note
        )
        showFeedback("Bookmark saved to page $page")
      }
    }
  }

  fun removeBookmark(bookmarkId: String) {
    viewModelScope.launch {
      repository.removeBookmark(bookmarkId)
      showFeedback("Bookmark removed")
    }
  }

  fun updateBookmarkNote(bookmarkId: String, note: String) {
    viewModelScope.launch {
      repository.updateBookmarkNote(bookmarkId, note)
      showFeedback("Bookmark note saved")
    }
  }

  fun isCurrentPageBookmarked(): Boolean {
    val book = _activeBook.value ?: return false
    val page = _currentPage.value
    return bookmarks.value.any { it.bookId == book.id && it.page == page }
  }

  // Visual Comfort & Layout
  fun updateBlueLightFilter(percent: Int) {
    val current = readerSettings.value.visualComfort
    updateReaderSettings(
      readerSettings.value.copy(
        visualComfort = current.copy(blueLightFilterPercent = percent.coerceIn(0, 95))
      )
    )
  }

  fun updateReadingRulerStyle(style: ReadingRulerStyle) {
    val current = readerSettings.value.visualComfort
    updateReaderSettings(
      readerSettings.value.copy(
        visualComfort = current.copy(rulerStyle = style)
      )
    )
  }

  fun toggleFadingEdges() {
    val current = readerSettings.value.visualComfort
    updateReaderSettings(
      readerSettings.value.copy(
        visualComfort = current.copy(fadingTextEdges = !current.fadingTextEdges)
      )
    )
  }

  fun updateScreenBrightness(value: Float) {
    val current = readerSettings.value.visualComfort
    updateReaderSettings(
      readerSettings.value.copy(
        visualComfort = current.copy(screenBrightness = value.coerceIn(0.1f, 1.0f))
      )
    )
  }

  fun toggleInvertPdfInLowLight() {
    val current = readerSettings.value.visualComfort
    val next = !current.invertPdfInLowLight
    updateReaderSettings(
      readerSettings.value.copy(
        visualComfort = current.copy(invertPdfInLowLight = next)
      )
    )
    showFeedback(if (next) "PDF Low-Light Tint Enabled" else "PDF Original Colors Restored")
  }

  fun updateReaderTheme(theme: ReaderThemeType) {
    repository.updateReaderSettings(readerSettings.value.copy(theme = theme))
    showFeedback("Theme: ${theme.displayName} (${theme.formattedContrast()} ${theme.wcagGrade})")
  }

  fun cycleReaderTheme() {
    val orderedThemes = listOf(
      ReaderThemeType.DARK,
      ReaderThemeType.AMOLED,
      ReaderThemeType.SEPIA,
      ReaderThemeType.SEPIA_DARK,
      ReaderThemeType.SOLARIZED,
      ReaderThemeType.SOLARIZED_LIGHT,
      ReaderThemeType.HIGH_CONTRAST,
      ReaderThemeType.LIGHT
    )
    val currentIdx = orderedThemes.indexOf(readerSettings.value.theme)
    val nextTheme = orderedThemes[(currentIdx + 1) % orderedThemes.size]
    updateReaderTheme(nextTheme)
  }

  fun updateFontSize(deltaSp: Int) {
    val current = readerSettings.value.fontSizeSp
    val newSize = (current + deltaSp).coerceIn(12, 44)
    repository.updateReaderSettings(readerSettings.value.copy(fontSizeSp = newSize))
  }

  fun setFontSize(sizeSp: Int) {
    val newSize = sizeSp.coerceIn(12, 44)
    repository.updateReaderSettings(readerSettings.value.copy(fontSizeSp = newSize))
  }

  fun setHorizontalMargin(marginDp: Int) {
    val newMargin = marginDp.coerceIn(8, 72)
    repository.updateReaderSettings(readerSettings.value.copy(horizontalMarginDp = newMargin))
  }

  fun setLineSpacing(multiplier: Float) {
    val newSpacing = multiplier.coerceIn(1.1f, 2.4f)
    repository.updateReaderSettings(readerSettings.value.copy(lineSpacingMultiplier = newSpacing))
  }

  fun setFontFamily(family: String) {
    repository.updateReaderSettings(readerSettings.value.copy(fontFamily = family))
  }

  fun toggleBold() {
    repository.updateReaderSettings(readerSettings.value.copy(isBold = !readerSettings.value.isBold))
  }

  fun toggleItalic() {
    repository.updateReaderSettings(readerSettings.value.copy(isItalic = !readerSettings.value.isItalic))
  }

  fun toggleJustified() {
    repository.updateReaderSettings(readerSettings.value.copy(isJustified = !readerSettings.value.isJustified))
  }

  fun toggleHyphenation() {
    repository.updateReaderSettings(readerSettings.value.copy(hyphenation = !readerSettings.value.hyphenation))
  }

  fun setParagraphIndent(indentDp: Int) {
    repository.updateReaderSettings(readerSettings.value.copy(paragraphIndentDp = indentDp.coerceIn(0, 40)))
  }

  fun toggleDualPageLandscape() {
    val newDual = !readerSettings.value.dualPageLandscape
    repository.updateReaderSettings(readerSettings.value.copy(dualPageLandscape = newDual))
    showFeedback(if (newDual) "Dual-page mode enabled" else "Single-page mode enabled")
  }

  fun toggleContinuousScroll() {
    repository.updateReaderSettings(
      readerSettings.value.copy(continuousScroll = !readerSettings.value.continuousScroll)
    )
  }

  fun toggleFocusMode() {
    val newFocus = !readerSettings.value.focusMode
    repository.updateReaderSettings(readerSettings.value.copy(focusMode = newFocus))
    if (newFocus) {
      _isReaderToolbarVisible.value = false
    }
  }

  fun toggleBionicReading() {
    val next = !readerSettings.value.isBionicReadingEnabled
    repository.updateReaderSettings(readerSettings.value.copy(isBionicReadingEnabled = next))
    showFeedback(if (next) "Bionic Reading Mode Enabled" else "Bionic Reading Mode Disabled")
  }

  fun toggleKeepScreenOn() {
    val next = !readerSettings.value.keepScreenOn
    repository.updateReaderSettings(readerSettings.value.copy(keepScreenOn = next))
    showFeedback(if (next) "Keep Screen On Enabled" else "Keep Screen On Disabled")
  }

  fun toggleDoubleTapFullscreen() {
    val next = !readerSettings.value.gestureDoubleTapFullscreen
    repository.updateReaderSettings(readerSettings.value.copy(gestureDoubleTapFullscreen = next))
  }

  fun togglePinchToZoom() {
    val next = !readerSettings.value.gesturePinchToZoom
    repository.updateReaderSettings(readerSettings.value.copy(gesturePinchToZoom = next))
  }

  fun setComicReadingDirection(direction: ComicReadingDirection) {
    repository.updateReaderSettings(readerSettings.value.copy(comicDirection = direction))
    showFeedback("Comic direction: ${direction.displayName}")
  }

  fun setComicFitMode(fitMode: ComicFitMode) {
    repository.updateReaderSettings(readerSettings.value.copy(comicFitMode = fitMode))
    showFeedback("Comic layout: ${fitMode.displayName}")
  }

  fun setComicRollingCacheRadius(radius: Int) {
    val safe = radius.coerceIn(1, 5)
    repository.updateReaderSettings(readerSettings.value.copy(comicRollingCacheRadius = safe))
    showFeedback("KodicsMAX rolling page cache: ±$safe pages")
  }

  fun updatePageFlipAnimation(animation: PageFlipAnimation) {
    repository.updateReaderSettings(readerSettings.value.copy(flipAnimation = animation))
  }

  fun updateReaderSettings(settings: ReaderSettings) {
    repository.updateReaderSettings(settings)
  }

  fun updateTtsPitch(pitch: Float) {
    val updated = ttsSettings.value.copy(speechPitch = pitch.coerceIn(0.5f, 2.0f))
    repository.updateTtsSettings(updated)
    ttsManager.updateSpeechPitch(updated.speechPitch)
  }

  fun updateTtsRate(rate: Float) {
    val updated = ttsSettings.value.copy(speechRate = rate.coerceIn(0.5f, 2.5f))
    repository.updateTtsSettings(updated)
    ttsManager.updateSpeechRate(updated.speechRate)
  }

  fun updateTtsVolumeBoost(boost: Float) {
    val updated = ttsSettings.value.copy(volumeBoost = boost.coerceIn(1.0f, 3.0f))
    repository.updateTtsSettings(updated)
    ttsManager.updateVolumeBoost(updated.volumeBoost)
  }

  fun updateTtsVoice(voiceName: String) {
    val updated = ttsSettings.value.copy(voiceName = voiceName)
    repository.updateTtsSettings(updated)
    ttsManager.updateVoice(voiceName)
    showFeedback("TTS Voice updated")
  }

  fun setTtsOfflineOnly(offlineOnly: Boolean) {
    val updated = ttsSettings.value.copy(offlineOnly = offlineOnly)
    repository.updateTtsSettings(updated)
    ttsManager.setOfflineOnly(offlineOnly)
    showFeedback(if (offlineOnly) "Offline-Only TTS Voices Enabled" else "All System TTS Voices Enabled")
  }

  fun installOfflineTtsData() {
    ttsManager.installOfflineTtsData()
  }

  fun refreshTtsVoices() {
    ttsManager.refreshVoicesNow()
  }

  fun updateTtsSettings(settings: TtsSettings) {
    repository.updateTtsSettings(settings)
    ttsManager.updateVoiceSettings(settings)
  }

  fun previewTtsVoice(sample: String = "This is a voice pitch and speech rate test for TV Reader.") {
    ttsManager.previewVoice(sample, ttsSettings.value)
  }

  fun setLibrarySearchQuery(query: String) {
    _librarySearchQuery.value = query
  }

  fun setOfflineMode(enabled: Boolean) {
    repository.setOfflineMode(enabled)
    showFeedback(if (enabled) "Offline Mode Enabled - Network requests blocked" else "Offline Mode Disabled")
  }

  fun setThemeMode(mode: AppThemeModeOption) {
    repository.setThemeMode(mode)
  }

  fun setDynamicColor(enabled: Boolean) {
    repository.setDynamicColor(enabled)
  }

  fun setShowProgressPercentage(enabled: Boolean) {
    repository.setShowProgressPercentage(enabled)
  }

  fun setBatterySaverMode(enabled: Boolean) {
    repository.setBatterySaverMode(enabled)
    showFeedback(if (enabled) "Battery Saver Mode Activated" else "Battery Saver Mode Deactivated")
  }

  fun annotateParagraph(
    bookId: String,
    bookTitle: String,
    page: Int,
    textSnippet: String,
    note: String = "",
    color: HighlightColor = HighlightColor.YELLOW
  ) {
    val highlight = Highlight(
      bookId = bookId,
      bookTitle = bookTitle,
      page = page,
      textSnippet = textSnippet,
      note = note,
      color = color
    )
    repository.addHighlight(highlight)
    showFeedback(if (note.isNotBlank()) "Annotation & Note Saved" else "Paragraph Highlighted")
  }

  fun updateHighlightNote(id: String, note: String) {
    val existing = highlights.value.find { it.id == id }
    if (existing != null) {
      repository.removeHighlight(id)
      repository.addHighlight(existing.copy(note = note, timestamp = System.currentTimeMillis()))
      showFeedback("Note Updated")
    }
  }

  // Collections
  fun createCollection(name: String, description: String = "", colorHex: String = "#F59E0B") {
    repository.createCollection(name, description, colorHex)
    showFeedback("Created collection '$name'")
  }

  fun toggleBookInCollection(collectionId: String, bookId: String) {
    repository.toggleBookInCollection(collectionId, bookId)
  }

  // File Operations
  fun renameBook(bookId: String, newTitle: String) {
    repository.renameBook(bookId, newTitle)
    showFeedback("Renamed book to '$newTitle'")
  }

  fun deleteBook(bookId: String) {
    repository.removeBook(bookId)
    showFeedback("Book removed from library")
  }

  // OPDS
  fun loadOpdsFeed(feed: OpdsFeed) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Network requests are disabled.")
      return
    }
    viewModelScope.launch {
      _isLoadingOpds.value = true
      _opdsBooks.value = OpdsManager.fetchFeed(feed)
      _isLoadingOpds.value = false
    }
  }

  fun saveOpdsFeed(feed: OpdsFeed) {
    repository.saveOpdsFeed(feed)
    showFeedback("Saved Calibre/OPDS server '${feed.name}'")
  }

  fun deleteOpdsFeed(feedId: String) {
    repository.deleteOpdsFeed(feedId)
    showFeedback("Removed OPDS server")
  }

  // Kodi JSON-RPC, KodicsMAX & plugin.image.k-viewer
  fun discoverKodiServers() {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. LAN discovery disabled.")
      return
    }
    viewModelScope.launch {
      _isDiscoveringKodi.value = true
      val hosts = KodiManager.discoverKodiHosts(getApplication())
      _discoveredKodiHosts.value = hosts
      _isDiscoveringKodi.value = false
      if (hosts.isEmpty()) {
        showFeedback("No Kodi HTTP servers found on port 8080. Enable 'Allow remote control via HTTP' in Kodi Settings.")
      } else {
        showFeedback("Discovered ${hosts.size} Kodi host(s) on LAN")
      }
    }
  }

  fun connectAndInspectKodiServer(config: KodiServerConfig) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Network requests are disabled.")
      return
    }
    viewModelScope.launch {
      _isLoadingKodi.value = true
      _kodiConnectionError.value = null
      KodiManager.verifyAndInspectServer(config)
        .onSuccess { inspection ->
          val stable = if (inspection.updatedConfig.id.isBlank()) {
            inspection.updatedConfig.copy(id = java.util.UUID.randomUUID().toString())
          } else {
            inspection.updatedConfig
          }
          repository.saveKodiServerConfig(stable)
          _activeKodiServer.value = stable
          _kodiAddons.value = inspection.addons
          _kodiPathHistory.clear()
          _kodiDirectoryPath.value = ""
          browseKodiSourcesInternal(stable)
          val badges = buildList {
            if (stable.hasKodicsMax) add("KodicsMAX")
            if (stable.hasKViewer) add("K-Viewer")
          }.joinToString(" + ").ifBlank { "${inspection.addons.size} plugins" }
          showFeedback("Connected to ${stable.name} (${stable.kodiVersion}) • $badges")
        }
        .onFailure { err ->
          _kodiConnectionError.value = err.localizedMessage ?: "Failed to connect to Kodi JSON-RPC"
        }
      _isLoadingKodi.value = false
    }
  }

  fun saveKodiServer(config: KodiServerConfig) {
    repository.saveKodiServerConfig(config)
    showFeedback("Saved Kodi host '${config.name}'")
  }

  fun deleteKodiServer(serverId: String) {
    repository.deleteKodiServerConfig(serverId)
    if (_activeKodiServer.value?.id == serverId) {
      _activeKodiServer.value = null
      _kodiAddons.value = emptyList()
      _kodiFiles.value = emptyList()
      _kodiDirectoryPath.value = ""
    }
    showFeedback("Kodi server removed")
  }

  fun browseKodiSources(media: String = "files") {
    val server = _activeKodiServer.value ?: return
    viewModelScope.launch {
      _isLoadingKodi.value = true
      _kodiConnectionError.value = null
      _kodiPathHistory.clear()
      _kodiDirectoryPath.value = ""
      browseKodiSourcesInternal(server, media)
      _isLoadingKodi.value = false
    }
  }

  private suspend fun browseKodiSourcesInternal(server: KodiServerConfig, media: String = "files") {
    val filesRes = KodiManager.getSources(server, media)
    val picRes = if (media == "files") KodiManager.getSources(server, "pictures").getOrDefault(emptyList()) else emptyList()
    filesRes.onSuccess { list ->
      val combined = (list + picRes).distinctBy { it.file }
      _kodiFiles.value = combined
    }.onFailure { err ->
      _kodiConnectionError.value = err.localizedMessage ?: "Could not load Kodi sources"
    }
  }

  fun browseKodiDirectory(directoryPath: String, pushHistory: Boolean = true) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Network requests are disabled.")
      return
    }
    val server = _activeKodiServer.value ?: return
    viewModelScope.launch {
      _isLoadingKodi.value = true
      _kodiConnectionError.value = null
      if (pushHistory && _kodiDirectoryPath.value.isNotBlank() && _kodiDirectoryPath.value != directoryPath) {
        _kodiPathHistory.add(_kodiDirectoryPath.value)
      }
      _kodiDirectoryPath.value = directoryPath
      KodiManager.getDirectory(server, directoryPath)
        .onSuccess { _kodiFiles.value = it }
        .onFailure { err ->
          _kodiConnectionError.value = err.localizedMessage ?: "Unable to open Kodi directory"
        }
      _isLoadingKodi.value = false
    }
  }

  fun browseKodiParentDirectory() {
    if (_kodiPathHistory.isNotEmpty()) {
      val prev = _kodiPathHistory.removeAt(_kodiPathHistory.lastIndex)
      browseKodiDirectory(prev, pushHistory = false)
    } else {
      browseKodiSources("files")
    }
  }

  fun launchAddonOnKodi(addonId: String) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active.")
      return
    }
    val server = _activeKodiServer.value ?: return
    viewModelScope.launch {
      KodiManager.executeAddon(server, addonId)
        .onSuccess { showFeedback("Launched '$addonId' on ${server.name}") }
        .onFailure { err -> showFeedback(err.localizedMessage ?: "Failed launching add-on on Kodi") }
    }
  }

  fun openFileOnKodi(item: KodiFileItem) {
    val server = _activeKodiServer.value ?: return
    viewModelScope.launch {
      KodiManager.openItemOnKodi(server, item.file)
        .onSuccess { showFeedback("Opened '${item.label}' on ${server.name}") }
        .onFailure { err -> showFeedback(err.localizedMessage ?: "Could not open on Kodi") }
    }
  }

  fun importKodiFile(item: KodiFileItem, openAfterImport: Boolean = true) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Disable it in Settings to fetch from Kodi.")
      return
    }
    val server = _activeKodiServer.value ?: return
    viewModelScope.launch {
      _downloadProgress.value = 0.05f
      val pathName = item.file.substringAfterLast('/').substringBefore('?').trim()
      val labelName = item.label.substringAfterLast('/').trim()
      val baseFileName = when {
        pathName.contains('.') -> pathName
        labelName.contains('.') -> labelName
        item.mimeType.contains("pdf", ignoreCase = true) -> "${labelName.ifBlank { "kodi_ebook" }}.pdf"
        item.mimeType.contains("epub", ignoreCase = true) -> "${labelName.ifBlank { "kodi_ebook" }}.epub"
        else -> "${labelName.ifBlank { "kodi_file_${System.currentTimeMillis()}" }}.cbz"
      }.replace(Regex("[^a-zA-Z0-9._-]"), "_")

      val destDir = File(getApplication<Application>().filesDir, "kodi_downloads")
      destDir.mkdirs()
      val localFile = File(destDir, baseFileName)

      val result = KodiManager.downloadVfsFile(
        config = server,
        vfsPath = item.file,
        destFile = localFile,
        onProgress = { _downloadProgress.value = it }
      )
      _downloadProgress.value = null

      result.onSuccess { downloaded ->
        val format = EbookParser.detectFormatFromFileContent(
          file = downloaded,
          fallbackName = baseFileName,
          mimeType = item.mimeType
        )
        val expectedExt = ".${format.extension}"
        val finalFile = if (!downloaded.name.lowercase().endsWith(expectedExt)) {
          val renamed = File(destDir, "${downloaded.nameWithoutExtension}$expectedExt")
          if (downloaded.renameTo(renamed)) renamed else downloaded
        } else {
          downloaded
        }

        var title = item.label.substringBeforeLast('.').replace('_', ' ').replace('-', ' ')
          .ifBlank { finalFile.nameWithoutExtension.replace('_', ' ').replace('-', ' ') }
        var author = "${server.name} (Kodi VFS)"
        var totalPages = 1
        if (format == BookFormat.EPUB) {
          val (t, a) = EbookParser.extractEpubQuickMetadata(finalFile)
          if (!t.isNullOrBlank()) title = t
          if (!a.isNullOrBlank()) author = a
        } else if (format == BookFormat.PDF) {
          totalPages = EbookParser.extractPdfPageCount(finalFile)
        }
        val book = Book(
          title = title,
          author = author,
          format = format,
          fileUri = finalFile.absolutePath,
          fileSize = finalFile.length(),
          totalPages = totalPages,
          coverColorHex = when (format) {
            BookFormat.PDF -> "#B91C1C"
            BookFormat.EPUB -> "#1D4ED8"
            else -> "#0284C7"
          },
          source = BookSourceType.KODI,
          sourceDetails = "${server.name}: ${item.file}"
        )
        repository.addBook(book)
        showFeedback("Imported '${book.title}' (${format.displayName}) from Kodi!")
        if (openAfterImport) {
          openBook(book)
        }
      }.onFailure { err ->
        showFeedback(err.localizedMessage ?: "Could not download from Kodi VFS")
      }
    }
  }

  // K-Viewer (addon-rajada/plugin.image.k-viewer) JSON Provider Engine
  fun browseKViewerProvider(provider: KViewerProviderConfig, query: String = "") {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Network requests are disabled.")
      return
    }
    viewModelScope.launch {
      _isLoadingKViewer.value = true
      _kViewerError.value = null
      _kViewerChapters.value = emptyList()
      KViewerProviderEngine.fetchSeriesList(provider, query)
        .onSuccess { list ->
          _kViewerSeries.value = list
          if (list.isEmpty()) {
            _kViewerError.value = "No comics or manga matched from '${provider.name}'."
          }
        }
        .onFailure { err ->
          _kViewerSeries.value = emptyList()
          _kViewerError.value = err.localizedMessage ?: "Failed fetching K-Viewer catalog"
        }
      _isLoadingKViewer.value = false
    }
  }

  fun openKViewerSeries(provider: KViewerProviderConfig, series: KViewerSeriesItem) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active.")
      return
    }
    viewModelScope.launch {
      _isLoadingKViewer.value = true
      _kViewerError.value = null
      KViewerProviderEngine.fetchChapters(provider, series)
        .onSuccess { _kViewerChapters.value = it }
        .onFailure { err ->
          _kViewerError.value = err.localizedMessage ?: "Could not load chapters for '${series.title}'"
        }
      _isLoadingKViewer.value = false
    }
  }

  fun clearKViewerChapters() {
    _kViewerChapters.value = emptyList()
  }

  fun openKViewerChapter(provider: KViewerProviderConfig, chapter: KViewerChapterItem) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active.")
      return
    }
    val cleanLower = chapter.url.lowercase().substringBefore('?').substringBefore('#')
    if (cleanLower.endsWith(".cbz") || cleanLower.endsWith(".cbr") ||
      cleanLower.endsWith(".epub") || cleanLower.endsWith(".epub.images") || cleanLower.endsWith(".pdf")
    ) {
      viewModelScope.launch {
        _downloadProgress.value = 0.1f
        showFeedback("Downloading '${chapter.title}' via K-Viewer...")
        val book = repository.downloadBookFromUrl(chapter.url, "${chapter.seriesTitle} - ${chapter.title}")
        _downloadProgress.value = null
        if (book != null) {
          val tagged = book.copy(source = BookSourceType.KVIEWER, sourceDetails = provider.name)
          repository.addBook(tagged)
          openBook(tagged)
        } else {
          showFeedback("Failed downloading '${chapter.title}'")
        }
      }
      return
    }

    viewModelScope.launch {
      _isLoadingKViewer.value = true
      KViewerProviderEngine.fetchChapterPageImageUrls(provider, chapter)
        .onSuccess { imageUrls ->
          _isLoadingKViewer.value = false
          if (imageUrls.isEmpty()) {
            showFeedback("No page images found in '${chapter.title}'. Try another file or provider.")
            return@onSuccess
          }
          val virtualBook = Book(
            id = "kviewer_${chapter.id}",
            title = "${chapter.seriesTitle} — ${chapter.title}",
            author = "K-Viewer (${provider.name})",
            format = BookFormat.WEBP,
            fileUri = chapter.url,
            coverColorHex = "#DB2777",
            currentPage = 1,
            totalPages = imageUrls.size,
            source = BookSourceType.KVIEWER,
            sourceDetails = provider.name
          )
          val pageMap = imageUrls.mapIndexed { idx, url -> (idx + 1) to listOf(url) }.toMap()
          val pages = imageUrls.mapIndexed { idx, url -> "KVIEWER_IMAGE:$url" }
          val chapters = listOf(com.example.data.model.Chapter("kv_1", chapter.title, 1))
          _activeBook.value = virtualBook
          _currentPage.value = 1
          _parsedBook.value = ParsedBook(
            title = virtualBook.title,
            author = virtualBook.author,
            format = BookFormat.WEBP,
            totalPages = imageUrls.size,
            chapters = chapters,
            pages = pages,
            isDualPageCapable = true,
            pageImages = pageMap,
            coverImagePath = imageUrls.firstOrNull()
          )
          _isReaderToolbarVisible.value = true
          navigateTo(Screen.Reader(virtualBook))
        }
        .onFailure { err ->
          _isLoadingKViewer.value = false
          showFeedback(err.localizedMessage ?: "Failed reading chapter images")
        }
    }
  }

  fun importKViewerProvidersFromJson(jsonText: String) {
    KViewerProviderEngine.parseProviderJson(jsonText)
      .onSuccess { providers ->
        repository.saveKViewerProviders(providers)
        showFeedback("Imported ${providers.size} K-Viewer JSON provider(s)!")
      }
      .onFailure { err ->
        showFeedback(err.localizedMessage ?: "Invalid K-Viewer JSON provider format")
      }
  }

  fun importKViewerProvidersFromUrl(url: String) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active.")
      return
    }
    viewModelScope.launch {
      _isLoadingKViewer.value = true
      KViewerProviderEngine.importProvidersFromUrl(url)
        .onSuccess { providers ->
          repository.saveKViewerProviders(providers)
          showFeedback("Loaded ${providers.size} K-Viewer provider(s) from URL!")
        }
        .onFailure { err ->
          showFeedback(err.localizedMessage ?: "Failed importing K-Viewer JSON URL")
        }
      _isLoadingKViewer.value = false
    }
  }

  fun deleteKViewerProvider(providerId: String) {
    repository.deleteKViewerProvider(providerId)
    showFeedback("Removed K-Viewer provider")
  }

  // SMB
  fun testSmbConnection(config: SmbShareConfig) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Network requests are disabled.")
      return
    }
    viewModelScope.launch {
      _isTestingSmb.value = true
      _smbDiagnosticReport.value = null
      val report = SmbManager.runDiagnostics(config)
      _smbDiagnosticReport.value = report
      _isTestingSmb.value = false

      if (report.isOverallSuccess) {
        val updatedConfig = config.copy(
          host = report.resolvedHost,
          shareName = report.resolvedShare,
          isVerified = true,
          lastConnected = System.currentTimeMillis()
        )
        repository.saveSmbShareConfig(updatedConfig)
        showFeedback("Connected to ${config.name} successfully!")
      }
    }
  }

  fun connectAndBrowseSmbShare(
    config: SmbShareConfig,
    onConnected: () -> Unit = {}
  ) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Network requests are disabled.")
      return
    }
    viewModelScope.launch {
      _isTestingSmb.value = true
      _smbDiagnosticReport.value = null
      _smbConnectionError.value = null
      val report = SmbManager.runDiagnostics(config)
      _smbDiagnosticReport.value = report
      _isTestingSmb.value = false

      if (report.isOverallSuccess) {
        val stableId = if (config.id.isBlank()) java.util.UUID.randomUUID().toString() else config.id
        val updatedConfig = config.copy(
          id = stableId,
          host = report.resolvedHost,
          shareName = report.resolvedShare,
          isVerified = true,
          lastConnected = System.currentTimeMillis()
        )
        repository.saveSmbShareConfig(updatedConfig)
        onConnected()
        openSmbShareBrowser(updatedConfig)
        showFeedback("Connected to '${updatedConfig.name}' — listing ebook files")
      } else {
        _smbConnectionError.value = report.summaryMessage
      }
    }
  }

  fun clearSmbDiagnostics() {
    _smbDiagnosticReport.value = null
    _smbConnectionError.value = null
  }

  fun discoverLanSmbServers() {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. LAN discovery disabled.")
      return
    }
    viewModelScope.launch {
      _isDiscoveringSmb.value = true
      val hosts = com.example.data.smb.SmbDiscoveryService.discoverLocalSmbServers(getApplication())
      _discoveredSmbHosts.value = hosts
      _isDiscoveringSmb.value = false
      if (hosts.isEmpty()) {
        showFeedback("No active SMB devices replied on LAN. You can still enter a server IP manually.")
      } else {
        showFeedback("Network scan complete: ${hosts.size} SMB device(s) discovered")
      }
    }
  }

  fun saveSmbShare(config: SmbShareConfig) {
    repository.saveSmbShareConfig(config)
    showFeedback("Saved SMB share '${config.name}'")
  }

  fun deleteSmbShare(shareId: String) {
    repository.deleteSmbShareConfig(shareId)
    if (_activeBrowsingShare.value?.id == shareId) {
      dismissSmbBrowser()
    }
    showFeedback("Share removed")
  }

  fun openSmbShareBrowser(config: SmbShareConfig) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Disable it in Settings to browse SMB shares.")
      return
    }
    _smbConnectionError.value = null
    _activeBrowsingShare.value = config
    _remoteDirectoryPath.value = ""
    loadSmbDirectory(config, "")
  }

  fun dismissSmbBrowser() {
    _activeBrowsingShare.value = null
    _remoteDirectoryPath.value = ""
    _remoteFiles.value = emptyList()
    _smbConnectionError.value = null
  }

  fun browseSmbSubdirectory(subpath: String) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Network requests are disabled.")
      return
    }
    val share = _activeBrowsingShare.value ?: return
    _remoteDirectoryPath.value = subpath
    loadSmbDirectory(share, subpath)
  }

  fun browseSmbParentDirectory() {
    val current = _remoteDirectoryPath.value
    if (current.isBlank()) return
    val parent = if (current.contains('\\')) current.substringBeforeLast('\\') else ""
    browseSmbSubdirectory(parent)
  }

  private fun loadSmbDirectory(config: SmbShareConfig, path: String) {
    if (generalSettings.value.isOfflineMode) {
      _remoteFiles.value = emptyList()
      return
    }
    viewModelScope.launch {
      _isLoadingRemoteFiles.value = true
      _smbConnectionError.value = null
      val result = SmbManager.listShareFilesWithStatus(config, path)
      result.onSuccess { list ->
        _remoteFiles.value = list
      }.onFailure { err ->
        _remoteFiles.value = emptyList()
        _smbConnectionError.value = err.localizedMessage ?: "Failed to authenticate or read directory on '${config.shareName}'."
      }
      _isLoadingRemoteFiles.value = false
    }
  }

  fun importSmbFile(item: SmbFileItem, openAfterImport: Boolean = false) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Disable it in Settings to download from network.")
      return
    }
    val share = _activeBrowsingShare.value ?: return
    viewModelScope.launch {
      val downloaded = downloadSmbFileInternal(share, item)
      if (downloaded != null) {
        showFeedback("Imported '${downloaded.title}' to library!")
        if (openAfterImport) {
          openBook(downloaded)
        }
      } else {
        showFeedback("Failed to import '${item.name}' from SMB share.")
      }
    }
  }

  fun importAllEbooksInCurrentSmbFolder() {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Disable it in Settings to import from network.")
      return
    }
    val share = _activeBrowsingShare.value ?: return
    val targets = _remoteFiles.value.filter { !it.isDirectory }
    if (targets.isEmpty()) {
      showFeedback("No ebook files to import in this folder.")
      return
    }
    viewModelScope.launch {
      var importedCount = 0
      for (item in targets) {
        val book = downloadSmbFileInternal(share, item)
        if (book != null) importedCount++
      }
      showFeedback("Imported $importedCount of ${targets.size} ebooks from '${share.name}'!")
    }
  }

  private suspend fun downloadSmbFileInternal(share: SmbShareConfig, item: SmbFileItem): Book? {
    _downloadProgress.value = 0.01f
    val format = item.format ?: BookFormat.fromFileName(item.name)
    val libraryDir = File(getApplication<Application>().filesDir, "smb_downloads")
    libraryDir.mkdirs()
    val localFile = File(libraryDir, item.name)

    val success = SmbManager.downloadRemoteFile(
      config = share,
      remoteFilePath = item.path,
      destLocalFile = localFile,
      onProgress = { progress ->
        _downloadProgress.value = progress
      }
    )

    _downloadProgress.value = null

    if (!success) return null

    var resolvedTitle = item.name.substringBeforeLast('.').replace('_', ' ').replace('-', ' ')
    var resolvedAuthor = "${share.name} (${share.host})"
    if (format == BookFormat.EPUB) {
      val (epubTitle, epubAuthor) = EbookParser.extractEpubQuickMetadata(localFile)
      if (!epubTitle.isNullOrBlank()) resolvedTitle = epubTitle
      if (!epubAuthor.isNullOrBlank()) resolvedAuthor = epubAuthor
    }

    val newBook = Book(
      title = resolvedTitle,
      author = resolvedAuthor,
      format = format,
      fileUri = localFile.absolutePath,
      fileSize = localFile.length(),
      coverColorHex = "#2563EB",
      source = BookSourceType.SMB,
      sourceDetails = "${share.name}: ${item.path}"
    )
    repository.addBook(newBook)
    return newBook
  }

  fun downloadAndOpenSmbFile(item: SmbFileItem) {
    importSmbFile(item, openAfterImport = true)
  }

  // Storage
  fun refreshStorageVolumes() {
    _storageVolumes.value = StorageManager.getStorageVolumes(getApplication())
  }

  fun scanVolume(volume: StorageVolumeInfo) {
    viewModelScope.launch {
      _isScanningStorage.value = true
      val foundFiles = StorageManager.scanDirectoryForEbooks(File(volume.path))
      _scannedLocalBooks.value = foundFiles
      _isScanningStorage.value = false
      showFeedback("Found ${foundFiles.size} compatible ebook files on ${volume.name}")
    }
  }

  fun autoDiscoverLocalBooks() {
    viewModelScope.launch {
      _isScanningStorage.value = true
      var totalIndexed = 0
      for (volume in _storageVolumes.value) {
        val files = StorageManager.scanDirectoryForEbooks(File(volume.path), maxDepth = 4)
        for (f in files) {
          val book = Book(
            title = f.nameWithoutExtension.replace('_', ' ').replace('-', ' '),
            author = "Auto-Discovered",
            format = BookFormat.fromFileName(f.name),
            fileUri = f.absolutePath,
            fileSize = f.length(),
            source = if (volume.isRemovable) BookSourceType.USB else BookSourceType.LOCAL,
            sourceDetails = volume.name
          )
          repository.addBook(book)
          totalIndexed++
        }
      }
      _isScanningStorage.value = false
      showFeedback("Auto-discovery complete: Indexed $totalIndexed books into library!")
    }
  }

  fun importBookFile(file: File) {
    val format = BookFormat.fromFileName(file.name)
    val book = Book(
      title = file.nameWithoutExtension.replace('_', ' ').replace('-', ' '),
      author = "Local File",
      format = format,
      fileUri = file.absolutePath,
      fileSize = file.length(),
      coverColorHex = "#475569",
      source = if (file.absolutePath.contains("/storage/") && !file.absolutePath.contains("emulated")) BookSourceType.USB else BookSourceType.LOCAL,
      sourceDetails = file.parent ?: ""
    )
    repository.addBook(book)
    showFeedback("Imported '${book.title}' into library!")
    openBook(book)
  }

  fun importFromContentUri(uri: Uri) {
    viewModelScope.launch {
      val importedFile = StorageManager.importFromContentUri(getApplication(), uri)
      if (importedFile != null) {
        importBookFile(importedFile)
      } else {
        showFeedback("Could not read selected file.")
      }
    }
  }

  // Web and Gutenberg
  fun downloadGutenbergBook(item: GutenbergBook) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Network requests are disabled.")
      return
    }
    viewModelScope.launch {
      _downloadProgress.value = 0.1f
      showFeedback("Downloading '${item.title}' from Project Gutenberg...")
      val book = repository.downloadBookFromUrl(item.epubUrl, item.title)
      _downloadProgress.value = null
      if (book != null) {
        showFeedback("Downloaded '${item.title}'!")
        openBook(book)
      } else {
        showFeedback("Network download unavailable. Reading offline sample.")
      }
    }
  }

  fun downloadFromUrl(url: String) {
    if (url.isBlank()) return
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Network requests are disabled.")
      return
    }
    viewModelScope.launch {
      _downloadProgress.value = 0.1f
      showFeedback("Downloading file from URL...")
      val book = repository.downloadBookFromUrl(url.trim())
      _downloadProgress.value = null
      if (book != null) {
        showFeedback("Book downloaded and added to Library!")
        openBook(book)
      } else {
        showFeedback("Could not download file. Verify the direct link is valid.")
      }
    }
  }

  // Website Sources & Extraction
  fun saveWebsiteSource(config: WebsiteSourceConfig) {
    repository.saveWebsiteSource(config)
    showFeedback("Saved website source '${config.name}'")
  }

  fun deleteWebsiteSource(sourceId: String) {
    repository.deleteWebsiteSource(sourceId)
    showFeedback("Removed website source")
  }

  fun browseWebsiteSource(source: WebsiteSourceConfig) {
    _websiteErrorMessage.value = null
    fetchWebUrl(source.url)
  }

  fun fetchWebUrl(url: String) {
    val cleanUrl = WebsiteSourceManager.sanitizeUrl(url)
    if (cleanUrl.isBlank()) {
      showFeedback("Please enter a valid website URL.")
      return
    }
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Disable it in Settings to browse websites.")
      return
    }
    viewModelScope.launch {
      _isLoadingWebsite.value = true
      _websiteErrorMessage.value = null
      showFeedback("Inspecting website...")
      val result = WebsiteSourceManager.fetchAndExtractPage(cleanUrl)
      result.onSuccess { content ->
        _activeWebsiteContent.value = content
        val ebookCount = content.discoveredEbooks.size
        if (ebookCount > 0) {
          showFeedback("Loaded '${content.siteName}' — found $ebookCount downloadable e-book(s)!")
        } else {
          showFeedback("Loaded '${content.title.take(35)}' from ${content.siteName}")
        }
      }.onFailure { err ->
        val msg = err.localizedMessage ?: "Failed to read website"
        _websiteErrorMessage.value = msg
        showFeedback("Could not load website: $msg")
      }
      _isLoadingWebsite.value = false
    }
  }

  fun saveWebArticleAsBook(article: WebArticleContent, openAfterSave: Boolean = true) {
    viewModelScope.launch {
      val book = repository.saveWebArticle(article, article.siteName)
      showFeedback("Saved '${book.title.take(30)}' into Library!")
      if (openAfterSave) {
        openBook(book)
      }
    }
  }

  fun downloadScrapedEbook(ebook: WebScrapedEbook, sourceName: String = "Website", openAfterDownload: Boolean = true) {
    if (generalSettings.value.isOfflineMode) {
      showFeedback("Offline mode is active. Network requests are disabled.")
      return
    }
    viewModelScope.launch {
      _downloadProgress.value = 0.1f
      showFeedback("Downloading '${ebook.title}' (${ebook.format.displayName})...")
      val book = repository.downloadBookFromUrl(ebook.url, ebook.title, BookSourceType.WEBSITE)
      _downloadProgress.value = null
      if (book != null) {
        showFeedback("Downloaded '${book.title}'!")
        if (openAfterDownload) {
          openBook(book)
        }
      } else {
        showFeedback("Failed to download '${ebook.title}'. Verify direct link.")
      }
    }
  }

  fun clearActiveWebsiteContent() {
    _activeWebsiteContent.value = null
    _websiteErrorMessage.value = null
  }

  fun showFootnote(text: String) {
    _activeFootnote.value = text
  }

  fun dismissFootnote() {
    _activeFootnote.value = null
  }

  fun exportBackupJson(): String = repository.exportLibraryBackupJson()

  fun updateSecurityPin(pin: String, enabled: Boolean) {
    repository.updateSecuritySettings(SecuritySettings(isPinProtected = enabled, pinCode = pin))
    showFeedback(if (enabled) "Security PIN enabled" else "Security PIN disabled")
  }

  fun exportBookNotes(book: Book) {
    viewModelScope.launch {
      val bookHighlights = highlights.value.filter { it.bookId == book.id }
      val bookBookmarks = bookmarks.value.filter { it.bookId == book.id }
      val file = NoteExporter.exportNotesToLocalStorage(getApplication(), book, bookHighlights, bookBookmarks)
      if (file != null) {
        showFeedback("Notes exported to Markdown: ${file.name}")
      } else {
        showFeedback("Failed to export Markdown notes.")
      }
    }
  }

  fun exportBookNotesPdf(book: Book) {
    viewModelScope.launch {
      val bookHighlights = highlights.value.filter { it.bookId == book.id }
      val bookBookmarks = bookmarks.value.filter { it.bookId == book.id }
      val file = NoteExporter.exportNotesToPdf(getApplication(), book, bookHighlights, bookBookmarks)
      if (file != null) {
        showFeedback("Notes exported to PDF: ${file.name}")
      } else {
        showFeedback("Failed to export PDF notes.")
      }
    }
  }

  fun autoTagBook(book: Book) {
    viewModelScope.launch {
      _isAutoTagging.value = true
      val isOffline = generalSettings.value.isOfflineMode
      val sampleContent = runCatching {
        val file = File(book.fileUri)
        if (file.exists()) {
          EbookParser.parseBook(getApplication(), file, book.format).pages.take(2).joinToString(" ")
        } else ""
      }.getOrDefault("")
      val result = BookAutoTagger.autoTagBookWithGemini(book, sampleContent, isOffline)
      repository.updateBookGenres(book.id, result.genres)
      _isAutoTagging.value = false
      val modeLabel = if (result.usedGeminiAi) "Gemini AI" else "Local"
      showFeedback("[$modeLabel] Tagged '${book.title}': ${result.genres.joinToString(", ")}")
    }
  }

  fun autoTagAllBooks() {
    viewModelScope.launch {
      _isAutoTagging.value = true
      val isOffline = generalSettings.value.isOfflineMode
      val list = books.value
      var aiTaggedCount = 0
      for (book in list) {
        val sampleContent = runCatching {
          val file = File(book.fileUri)
          if (file.exists() && file.extension.lowercase() == "txt") {
            file.readText().take(1200)
          } else ""
        }.getOrDefault("")
        val result = BookAutoTagger.autoTagBookWithGemini(book, sampleContent, isOffline)
        if (result.usedGeminiAi) aiTaggedCount++
        repository.updateBookGenres(book.id, result.genres)
      }
      _isAutoTagging.value = false
      val suffix = if (isOffline) "local rules (Offline)" else "$aiTaggedCount via Gemini AI"
      showFeedback("Auto-tagged ${list.size} books ($suffix)")
    }
  }

  fun triggerCloudSync() {
    viewModelScope.launch {
      cloudSyncManager.performCloudSync()
        .onSuccess { status ->
          showFeedback(status.lastSyncSummary)
        }
        .onFailure { err ->
          val msg = cloudSyncManager.syncStatus.value.errorMessage
            ?: err.localizedMessage
            ?: cloudSyncManager.syncStatus.value.lastSyncSummary
          showFeedback(msg)
        }
    }
  }

  fun signOut(activityContext: Context) {
    viewModelScope.launch {
      signOutWithCleanup(
        context = activityContext,
        onBeforeSignOut = {
          cloudSyncManager.detachListeners()
          ttsManager.stop()
          voiceCommandController.stopListening()
        }
      )
    }
  }

  fun showFeedback(message: String) {
    _userFeedbackMessage.value = message
  }

  fun clearFeedback() {
    _userFeedbackMessage.value = null
  }

  fun getCuratedGutenbergBooks(): List<GutenbergBook> = repository.getCuratedGutenbergBooks()
}
