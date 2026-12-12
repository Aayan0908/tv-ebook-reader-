package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.Book
import com.example.data.model.BookFormat
import com.example.data.model.BookSourceType
import com.example.data.model.Bookmark
import com.example.data.model.CustomCollection
import com.example.data.model.Highlight
import com.example.data.model.HighlightColor
import com.example.data.model.KViewerProviderConfig
import com.example.data.model.KodiServerConfig
import com.example.data.model.OpdsFeed
import com.example.data.model.ReaderSettings
import com.example.data.model.ReaderThemeType
import com.example.data.model.SecuritySettings
import com.example.data.model.SmbShareConfig
import com.example.data.model.TtsSettings
import com.example.data.model.VisualComfortSettings
import com.example.data.model.ComicFitMode
import com.example.data.model.ComicReadingDirection
import com.example.data.model.WebsiteSourceConfig
import com.example.data.model.WebArticleContent
import com.example.data.web.WebsiteSourceManager
import com.example.data.kodi.KViewerProviderEngine
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.example.data.local.AppDatabase
import com.example.data.local.BookmarkDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.LibraryBookDao
import com.example.data.local.LibraryBookEntity
import com.example.data.local.LocalEbookWithPosition
import com.example.data.local.ReadingPositionDao
import com.example.data.local.ReadingPositionEntity
import com.example.data.local.toDomainModel
import com.example.data.local.toEntity
import com.example.data.model.AppGeneralSettings
import com.example.data.model.AppThemeModeOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class GutenbergBook(
  val id: Int,
  val title: String,
  val author: String,
  val epubUrl: String,
  val coverColor: String,
  val description: String
)

class BookRepository(
  private val context: Context,
  val userId: String = "",
  private val db: AppDatabase = AppDatabase.getInstance(context, userId),
  val bookmarkDao: BookmarkDao = db.bookmarkDao(),
  val readingPositionDao: ReadingPositionDao = db.readingPositionDao(),
  val libraryBookDao: LibraryBookDao = db.libraryBookDao()
) {
  private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
  private val safeUserKey = userId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
  private val prefsName = if (safeUserKey.isBlank()) "tv_reader_prefs" else "tv_reader_prefs_$safeUserKey"
  private val prefs: SharedPreferences = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
  private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

  private val _books = MutableStateFlow<List<Book>>(emptyList())
  val books: StateFlow<List<Book>> = _books.asStateFlow()

  val readingPositions: Flow<List<ReadingPositionEntity>> = readingPositionDao.getAllReadingPositions()

  private val _generalSettings = MutableStateFlow(AppGeneralSettings())
  val generalSettings: StateFlow<AppGeneralSettings> = _generalSettings.asStateFlow()

  val bookmarks: Flow<List<Bookmark>> = bookmarkDao.getAllBookmarks().map { entities ->
    entities.map { it.toDomainModel() }
  }

  private val _cachedBookmarks = MutableStateFlow<List<Bookmark>>(emptyList())

  private val _highlights = MutableStateFlow<List<Highlight>>(emptyList())
  val highlights: StateFlow<List<Highlight>> = _highlights.asStateFlow()

  private val _collections = MutableStateFlow<List<CustomCollection>>(emptyList())
  val collections: StateFlow<List<CustomCollection>> = _collections.asStateFlow()

  private val _smbShares = MutableStateFlow<List<SmbShareConfig>>(emptyList())
  val smbShares: StateFlow<List<SmbShareConfig>> = _smbShares.asStateFlow()

  private val _opdsFeeds = MutableStateFlow<List<OpdsFeed>>(emptyList())
  val opdsFeeds: StateFlow<List<OpdsFeed>> = _opdsFeeds.asStateFlow()

  private val _kodiServers = MutableStateFlow<List<KodiServerConfig>>(emptyList())
  val kodiServers: StateFlow<List<KodiServerConfig>> = _kodiServers.asStateFlow()

  private val _kViewerProviders = MutableStateFlow<List<KViewerProviderConfig>>(emptyList())
  val kViewerProviders: StateFlow<List<KViewerProviderConfig>> = _kViewerProviders.asStateFlow()

  private val _websiteSources = MutableStateFlow<List<WebsiteSourceConfig>>(emptyList())
  val websiteSources: StateFlow<List<WebsiteSourceConfig>> = _websiteSources.asStateFlow()

  private val _readerSettings = MutableStateFlow(ReaderSettings())
  val readerSettings: StateFlow<ReaderSettings> = _readerSettings.asStateFlow()

  private val _ttsSettings = MutableStateFlow(TtsSettings())
  val ttsSettings: StateFlow<TtsSettings> = _ttsSettings.asStateFlow()

  private val _securitySettings = MutableStateFlow(SecuritySettings())
  val securitySettings: StateFlow<SecuritySettings> = _securitySettings.asStateFlow()

  private val okHttpClient = OkHttpClient.Builder().build()

  init {
    loadSavedData()
    repositoryScope.launch {
      bookmarkDao.getAllBookmarks().collect { entities ->
        _cachedBookmarks.value = entities.map { it.toDomainModel() }
      }
    }
  }

  private fun loadSavedData() {
    // Books
    val booksJson = prefs.getString("saved_books", null)
    if (!booksJson.isNullOrBlank()) {
      try {
        val type = Types.newParameterizedType(List::class.java, Book::class.java)
        val adapter = moshi.adapter<List<Book>>(type)
        _books.value = adapter.fromJson(booksJson) ?: emptyList()
      } catch (_: Exception) {
        _books.value = emptyList()
      }
    }

    if (_books.value.isEmpty()) {
      initStarterBooks()
    }

    // Bookmarks migration from legacy SharedPreferences into Room
    val bookmarksJson = prefs.getString("saved_bookmarks", null)
    if (!bookmarksJson.isNullOrBlank()) {
      try {
        val type = Types.newParameterizedType(List::class.java, Bookmark::class.java)
        val adapter = moshi.adapter<List<Bookmark>>(type)
        val legacy = adapter.fromJson(bookmarksJson) ?: emptyList()
        if (legacy.isNotEmpty()) {
          repositoryScope.launch {
            bookmarkDao.insertBookmarks(legacy.map { it.toEntity() })
          }
        }
        prefs.edit().remove("saved_bookmarks").apply()
      } catch (_: Exception) {}
    }

    // Highlights
    val highlightsJson = prefs.getString("saved_highlights", null)
    if (!highlightsJson.isNullOrBlank()) {
      try {
        val type = Types.newParameterizedType(List::class.java, Highlight::class.java)
        val adapter = moshi.adapter<List<Highlight>>(type)
        _highlights.value = adapter.fromJson(highlightsJson) ?: emptyList()
      } catch (_: Exception) {}
    }

    // Collections
    val collectionsJson = prefs.getString("saved_collections", null)
    if (!collectionsJson.isNullOrBlank()) {
      try {
        val type = Types.newParameterizedType(List::class.java, CustomCollection::class.java)
        val adapter = moshi.adapter<List<CustomCollection>>(type)
        _collections.value = adapter.fromJson(collectionsJson) ?: emptyList()
      } catch (_: Exception) {}
    }

    if (_collections.value.isEmpty()) {
      _collections.value = listOf(
        CustomCollection(id = "fav", name = "Favorites", colorHex = "#F59E0B", description = "Must-read masterpieces"),
        CustomCollection(id = "sci-fi", name = "Sci-Fi & Fantasy", colorHex = "#3B82F6", description = "Time travel and futuristic tales"),
        CustomCollection(id = "classics", name = "World Classics", colorHex = "#10B981", description = "Literature heritage")
      )
      saveCollections()
    }

    // SMB Shares
    val sharesJson = prefs.getString("saved_smb_shares", null)
    if (!sharesJson.isNullOrBlank()) {
      try {
        val type = Types.newParameterizedType(List::class.java, SmbShareConfig::class.java)
        val adapter = moshi.adapter<List<SmbShareConfig>>(type)
        _smbShares.value = adapter.fromJson(sharesJson) ?: emptyList()
      } catch (_: Exception) {}
    }

    if (_smbShares.value.isEmpty()) {
      val defaultShare = SmbShareConfig(
        id = "default_smb",
        name = "Home Linux Server",
        host = "192.168.0.236",
        shareName = "sambashare",
        port = 445,
        username = "saerdis",
        password = "",
        domain = "WORKGROUP"
      )
      _smbShares.value = listOf(defaultShare)
      saveSmbShares()
    }

    // OPDS Feeds
    val opdsJson = prefs.getString("saved_opds_feeds", null)
    if (!opdsJson.isNullOrBlank()) {
      try {
        val type = Types.newParameterizedType(List::class.java, OpdsFeed::class.java)
        val adapter = moshi.adapter<List<OpdsFeed>>(type)
        _opdsFeeds.value = adapter.fromJson(opdsJson) ?: emptyList()
      } catch (_: Exception) {}
    }

    if (_opdsFeeds.value.isEmpty()) {
      _opdsFeeds.value = listOf(
        OpdsFeed(
          id = "opds_calibre",
          name = "Home Calibre Server",
          url = "http://192.168.0.200:8080/opds"
        ),
        OpdsFeed(
          id = "opds_gutenberg",
          name = "Project Gutenberg OPDS",
          url = "https://m.gutenberg.org/ebooks.opds"
        ),
        OpdsFeed(
          id = "opds_standard_ebooks",
          name = "Standard Ebooks Feed",
          url = "https://standardebooks.org/opds/all"
        )
      )
      saveOpdsFeeds()
    }

    // Kodi Servers
    val kodiJson = prefs.getString("saved_kodi_servers", null)
    if (!kodiJson.isNullOrBlank()) {
      try {
        val type = Types.newParameterizedType(List::class.java, KodiServerConfig::class.java)
        val adapter = moshi.adapter<List<KodiServerConfig>>(type)
        _kodiServers.value = adapter.fromJson(kodiJson) ?: emptyList()
      } catch (_: Exception) {}
    }

    // K-Viewer Providers
    val kvJson = prefs.getString("saved_kviewer_providers", null)
    if (!kvJson.isNullOrBlank()) {
      try {
        val type = Types.newParameterizedType(List::class.java, KViewerProviderConfig::class.java)
        val adapter = moshi.adapter<List<KViewerProviderConfig>>(type)
        _kViewerProviders.value = adapter.fromJson(kvJson) ?: emptyList()
      } catch (_: Exception) {}
    }
    if (_kViewerProviders.value.isEmpty()) {
      _kViewerProviders.value = KViewerProviderEngine.defaultProviders()
      saveKViewerProviders()
    }

    // Website Sources
    val websitesJson = prefs.getString("saved_website_sources", null)
    if (!websitesJson.isNullOrBlank()) {
      try {
        val type = Types.newParameterizedType(List::class.java, WebsiteSourceConfig::class.java)
        val adapter = moshi.adapter<List<WebsiteSourceConfig>>(type)
        _websiteSources.value = adapter.fromJson(websitesJson) ?: emptyList()
      } catch (_: Exception) {}
    }
    if (_websiteSources.value.isEmpty()) {
      _websiteSources.value = WebsiteSourceManager.curatedWebsites()
      saveWebsiteSources()
    }

    // Settings
    val themeName = prefs.getString("reader_theme", ReaderThemeType.DARK.name) ?: ReaderThemeType.DARK.name
    val fontSize = prefs.getInt("reader_font_size", 22)
    val lineSpacing = prefs.getFloat("reader_line_spacing", 1.4f)
    val horizontalMargin = prefs.getInt("reader_margin", 32)
    val continuous = prefs.getBoolean("reader_continuous", false)
    val dualPage = prefs.getBoolean("reader_dual_page", true)
    val blueLight = prefs.getInt("visual_blue_light", 0)
    val invertPdfLowLight = prefs.getBoolean("visual_invert_pdf_low_light", true)
    val isBold = prefs.getBoolean("reader_is_bold", false)
    val isItalic = prefs.getBoolean("reader_is_italic", false)
    val fontFamily = prefs.getString("reader_font_family", "Serif") ?: "Serif"
    val isJustified = prefs.getBoolean("reader_is_justified", true)
    val paragraphIndent = prefs.getInt("reader_paragraph_indent", 16)
    val isBionic = prefs.getBoolean("reader_bionic_reading", false)
    val keepScreenOn = prefs.getBoolean("reader_keep_screen_on", true)
    val gestureDoubleTap = prefs.getBoolean("reader_gesture_double_tap", true)
    val gesturePinch = prefs.getBoolean("reader_gesture_pinch_zoom", true)
    val comicDirName = prefs.getString("reader_comic_direction", ComicReadingDirection.LTR.name) ?: ComicReadingDirection.LTR.name
    val comicFitName = prefs.getString("reader_comic_fit_mode", ComicFitMode.FIT_PAGE.name) ?: ComicFitMode.FIT_PAGE.name
    val comicCacheRadius = prefs.getInt("reader_comic_cache_radius", 2)

    _readerSettings.value = ReaderSettings(
      theme = runCatching { ReaderThemeType.valueOf(themeName) }.getOrDefault(ReaderThemeType.DARK),
      fontSizeSp = fontSize,
      lineSpacingMultiplier = lineSpacing,
      horizontalMarginDp = horizontalMargin,
      continuousScroll = continuous,
      dualPageLandscape = dualPage,
      isBold = isBold,
      isItalic = isItalic,
      fontFamily = fontFamily,
      isJustified = isJustified,
      paragraphIndentDp = paragraphIndent,
      isBionicReadingEnabled = isBionic,
      keepScreenOn = keepScreenOn,
      gestureDoubleTapFullscreen = gestureDoubleTap,
      gesturePinchToZoom = gesturePinch,
      comicDirection = runCatching { ComicReadingDirection.valueOf(comicDirName) }.getOrDefault(ComicReadingDirection.LTR),
      comicFitMode = runCatching { ComicFitMode.valueOf(comicFitName) }.getOrDefault(ComicFitMode.FIT_PAGE),
      comicRollingCacheRadius = comicCacheRadius.coerceIn(1, 5),
      visualComfort = VisualComfortSettings(
        blueLightFilterPercent = blueLight,
        invertPdfInLowLight = invertPdfLowLight
      )
    )

    val pinCode = prefs.getString("security_pin", "") ?: ""
    val isPinLocked = prefs.getBoolean("security_pin_enabled", false)
    _securitySettings.value = SecuritySettings(isPinProtected = isPinLocked, pinCode = pinCode)

    val speechRate = prefs.getFloat("tts_speech_rate", 1.0f)
    val speechPitch = prefs.getFloat("tts_speech_pitch", 1.0f)
    val volumeBoost = prefs.getFloat("tts_volume_boost", 1.0f)
    val voiceName = prefs.getString("tts_voice_name", "") ?: ""
    val ttsOfflineOnly = prefs.getBoolean("tts_offline_only", false)
    val bgAudio = prefs.getBoolean("tts_bg_audio", true)
    val autoScrollSync = prefs.getBoolean("tts_auto_scroll_sync", true)
    _ttsSettings.value = TtsSettings(
      speechRate = speechRate,
      speechPitch = speechPitch,
      volumeBoost = volumeBoost,
      voiceName = voiceName,
      offlineOnly = ttsOfflineOnly,
      backgroundAudioEnabled = bgAudio,
      autoScrollSync = autoScrollSync
    )

    // General & Display Settings
    val themeModeName = prefs.getString("app_theme_mode", AppThemeModeOption.DARK.name) ?: AppThemeModeOption.DARK.name
    val dynamicColor = prefs.getBoolean("app_dynamic_color", false)
    val offlineMode = prefs.getBoolean("app_offline_mode", false)
    val showProgress = prefs.getBoolean("app_show_progress", true)
    val batterySaver = prefs.getBoolean("app_battery_saver", false)
    val autoBatterySaver = prefs.getBoolean("app_auto_battery_saver", true)
    _generalSettings.value = AppGeneralSettings(
      themeMode = runCatching { AppThemeModeOption.valueOf(themeModeName) }.getOrDefault(AppThemeModeOption.DARK),
      useDynamicColor = dynamicColor,
      isOfflineMode = offlineMode,
      showProgressPercentage = showProgress,
      batterySaverMode = batterySaver,
      autoBatterySaverOnLowPower = autoBatterySaver
    )

    // Sync in-memory books to Room library_books table
    repositoryScope.launch {
      if (_books.value.isNotEmpty()) {
        libraryBookDao.insertBooks(_books.value.map { it.toEntity() })
      }
    }
  }

  private fun initStarterBooks() {
    val starter = listOf(
      Book(
        id = "book_alice",
        title = "Alice's Adventures in Wonderland",
        author = "Lewis Carroll",
        format = BookFormat.EPUB,
        fileUri = createInternalSampleBook("alice.txt", sampleAliceText),
        coverColorHex = "#1E3A8A",
        currentPage = 1,
        totalPages = 38,
        progress = 0.05f,
        lastReadTimestamp = System.currentTimeMillis() - 3600000,
        source = BookSourceType.GUTENBERG,
        sourceDetails = "Project Gutenberg #11",
        synopsis = "Follow Alice as she falls down a rabbit hole into a whimsical, nonsensical underground realm filled with peculiar anthropomorphic creatures.",
        series = "Wonderland Series",
        seriesIndex = 1
      ),
      Book(
        id = "book_time_machine",
        title = "The Time Machine",
        author = "H. G. Wells",
        format = BookFormat.EPUB,
        fileUri = createInternalSampleBook("time_machine.txt", sampleTimeMachineText),
        coverColorHex = "#831843",
        currentPage = 12,
        totalPages = 42,
        progress = 0.28f,
        lastReadTimestamp = System.currentTimeMillis() - 1800000,
        source = BookSourceType.GUTENBERG,
        sourceDetails = "Project Gutenberg #35",
        synopsis = "A Victorian scientist invents a machine capable of traveling through time, journeying to the year 802,701 AD where humanity has split into Eloi and Morlocks.",
        series = "Science Romances",
        seriesIndex = 1
      ),
      Book(
        id = "book_sherlock",
        title = "The Adventures of Sherlock Holmes",
        author = "Arthur Conan Doyle",
        format = BookFormat.TXT,
        fileUri = createInternalSampleBook("sherlock.txt", sampleSherlockText),
        coverColorHex = "#14532D",
        currentPage = 1,
        totalPages = 56,
        progress = 0.02f,
        lastReadTimestamp = System.currentTimeMillis() - 7200000,
        source = BookSourceType.LOCAL,
        sourceDetails = "Classic Detective",
        synopsis = "Twelve classic detective stories featuring the brilliant Baker Street consulting detective Sherlock Holmes and his steadfast companion Dr. John Watson.",
        series = "Sherlock Holmes",
        seriesIndex = 1
      ),
      Book(
        id = "book_frankenstein",
        title = "Frankenstein",
        author = "Mary Wollstonecraft Shelley",
        format = BookFormat.EPUB,
        fileUri = createInternalSampleBook("frankenstein.txt", sampleFrankensteinText),
        coverColorHex = "#312E81",
        currentPage = 1,
        totalPages = 48,
        progress = 0.0f,
        lastReadTimestamp = System.currentTimeMillis() - 14400000,
        source = BookSourceType.GUTENBERG,
        sourceDetails = "Project Gutenberg #84",
        synopsis = "The legendary gothic tale of young scientist Victor Frankenstein who creates a sapient creature in an unorthodox scientific experiment."
      ),
      Book(
        id = "book_pride",
        title = "Pride and Prejudice",
        author = "Jane Austen",
        format = BookFormat.TXT,
        fileUri = createInternalSampleBook("pride.txt", samplePrideText),
        coverColorHex = "#701A75",
        currentPage = 1,
        totalPages = 64,
        progress = 0.0f,
        lastReadTimestamp = System.currentTimeMillis() - 28800000,
        source = BookSourceType.LOCAL,
        sourceDetails = "Regency Romance",
        synopsis = "A sharp-witted masterpiece detailing the romantic clash between the spirited Elizabeth Bennet and the proud aristocrat Fitzwilliam Darcy."
      ),
      Book(
        id = "book_sample_docx",
        title = "Project Architecture Brief",
        author = "Engineering Team",
        format = BookFormat.DOCX,
        fileUri = createInternalSampleBook("project_brief.txt", "Document Overview\n\nThis project overview covers the multi-format reading engine and cloud sync capabilities."),
        coverColorHex = "#1E40AF",
        currentPage = 1,
        totalPages = 8,
        progress = 0.0f,
        lastReadTimestamp = System.currentTimeMillis() - 50000000,
        source = BookSourceType.LOCAL,
        sourceDetails = "Office DOCX"
      ),
      Book(
        id = "book_sample_comic",
        title = "Chronicles of Adventure #1",
        author = "Graphic Studio",
        format = BookFormat.CBZ,
        fileUri = createInternalSampleBook("comic_intro.txt", "Comic Sequence Issue 1 - Cover to Page 24."),
        coverColorHex = "#9333EA",
        currentPage = 1,
        totalPages = 24,
        progress = 0.0f,
        lastReadTimestamp = System.currentTimeMillis() - 60000000,
        source = BookSourceType.LOCAL,
        sourceDetails = "Comic Archive"
      )
    )
    _books.value = starter
    saveBooks()
  }

  private fun createInternalSampleBook(fileName: String, content: String): String {
    val dir = File(context.filesDir, "sample_books")
    dir.mkdirs()
    val file = File(dir, fileName)
    if (!file.exists()) {
      file.writeText(content)
    }
    return file.absolutePath
  }

  fun updateBookProgress(bookId: String, page: Int, total: Int) {
    val currentList = _books.value.toMutableList()
    val index = currentList.indexOfFirst { it.id == bookId }
    if (index != -1) {
      val existing = currentList[index]
      val safeTotal = total.coerceAtLeast(1)
      val safePage = page.coerceIn(1, safeTotal)
      val newProgress = (safePage.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
      val updatedBook = existing.copy(
        currentPage = safePage,
        totalPages = safeTotal,
        progress = newProgress,
        lastReadTimestamp = System.currentTimeMillis()
      )
      currentList[index] = updatedBook
      _books.value = currentList
      saveBooks()

      // Persist reading position to Room database
      repositoryScope.launch {
        readingPositionDao.saveReadingPosition(
          ReadingPositionEntity(
            bookId = bookId,
            filePath = existing.fileUri,
            lastPage = safePage,
            totalPages = safeTotal,
            progressPercentage = newProgress * 100f,
            lastReadTimestamp = System.currentTimeMillis(),
            isFinished = safePage >= safeTotal
          )
        )
        libraryBookDao.insertBook(updatedBook.toEntity())
      }
    }
  }

  fun addBook(book: Book) {
    val current = _books.value.toMutableList()
    current.removeAll { it.fileUri == book.fileUri || it.id == book.id }
    current.add(0, book)
    _books.value = current
    saveBooks()
    repositoryScope.launch {
      libraryBookDao.insertBook(book.toEntity())
    }
  }

  fun removeBook(bookId: String) {
    val current = _books.value.toMutableList()
    current.removeAll { it.id == bookId }
    _books.value = current
    saveBooks()
    repositoryScope.launch {
      libraryBookDao.deleteBookById(bookId)
      readingPositionDao.deleteReadingPosition(bookId)
    }
  }

  fun searchBooksInRoom(query: String): Flow<List<Book>> {
    return if (query.isBlank()) {
      libraryBookDao.getAllBooks().map { entities -> entities.map { it.toDomainModel() } }
    } else {
      libraryBookDao.searchBooks(query.trim()).map { entities -> entities.map { it.toDomainModel() } }
    }
  }

  fun getBooksWithReadingPositions(): Flow<List<LocalEbookWithPosition>> {
    return libraryBookDao.getBooksWithReadingPositions()
  }

  suspend fun getBookByFilePath(filePath: String): Book? {
    return libraryBookDao.getBookByFilePath(filePath)?.toDomainModel()
  }

  suspend fun getReadingPosition(bookId: String): ReadingPositionEntity? {
    return readingPositionDao.getReadingPosition(bookId)
  }

  fun renameBook(bookId: String, newTitle: String) {
    val current = _books.value.toMutableList()
    val index = current.indexOfFirst { it.id == bookId }
    if (index != -1) {
      current[index] = current[index].copy(title = newTitle)
      _books.value = current
      saveBooks()
    }
  }

  fun updateBookGenres(bookId: String, genres: List<String>) {
    val current = _books.value.toMutableList()
    val index = current.indexOfFirst { it.id == bookId }
    if (index != -1) {
      current[index] = current[index].copy(genres = genres)
      _books.value = current
      saveBooks()
    }
  }

  // Highlights & Notes
  fun addHighlight(highlight: Highlight) {
    val current = _highlights.value.toMutableList()
    current.add(0, highlight)
    _highlights.value = current
    saveHighlights()
  }

  fun removeHighlight(highlightId: String) {
    val current = _highlights.value.toMutableList()
    current.removeAll { it.id == highlightId }
    _highlights.value = current
    saveHighlights()
  }

  // Cloud Merge Helpers (called by CloudSyncManager)
  fun mergeBooksFromCloud(remoteBooks: List<Book>) {
    if (remoteBooks.isEmpty()) return
    val byId = _books.value.associateBy { it.id }.toMutableMap()
    var changed = false
    for (remote in remoteBooks) {
      val local = byId[remote.id]
      if (local == null) {
        // Keep local fileUri if another local sample matches by title/format, otherwise adopt remote metadata
        byId[remote.id] = remote
        changed = true
      } else {
        val preferRemoteProgress = remote.lastReadTimestamp > local.lastReadTimestamp
        val mergedGenres = if (local.genres.isNotEmpty()) local.genres else remote.genres
        val merged = local.copy(
          title = remote.title.ifBlank { local.title },
          author = remote.author.ifBlank { local.author },
          genres = mergedGenres,
          currentPage = if (preferRemoteProgress) remote.currentPage else local.currentPage,
          totalPages = if (preferRemoteProgress) remote.totalPages.coerceAtLeast(local.totalPages) else local.totalPages,
          progress = if (preferRemoteProgress) remote.progress else local.progress,
          lastReadTimestamp = maxOf(local.lastReadTimestamp, remote.lastReadTimestamp)
        )
        if (merged != local) {
          byId[remote.id] = merged
          changed = true
        }
      }
    }
    if (changed) {
      _books.value = byId.values.sortedByDescending { it.lastReadTimestamp }
      saveBooks()
    }
  }

  fun mergeBookmarksFromCloud(remote: List<Bookmark>) {
    if (remote.isEmpty()) return
    repositoryScope.launch {
      bookmarkDao.insertBookmarks(remote.map { it.toEntity() })
    }
  }

  fun mergeReadingPositionsFromCloud(remote: List<ReadingPositionEntity>) {
    if (remote.isEmpty()) return
    repositoryScope.launch {
      val currentBooks = _books.value.toMutableList()
      var booksUpdated = false
      for (pos in remote) {
        val local = readingPositionDao.getReadingPosition(pos.bookId)
        if (local == null || pos.lastReadTimestamp > local.lastReadTimestamp) {
          readingPositionDao.saveReadingPosition(pos)
          val idx = currentBooks.indexOfFirst { it.id == pos.bookId }
          if (idx != -1) {
            val existing = currentBooks[idx]
            val safeTotal = pos.totalPages.coerceAtLeast(1)
            val safePage = pos.lastPage.coerceIn(1, safeTotal)
            val updated = existing.copy(
              currentPage = safePage,
              totalPages = safeTotal,
              progress = (pos.progressPercentage / 100f).coerceIn(0f, 1f),
              lastReadTimestamp = pos.lastReadTimestamp
            )
            currentBooks[idx] = updated
            booksUpdated = true
          }
        }
      }
      if (booksUpdated) {
        _books.value = currentBooks
        saveBooks()
      }
    }
  }

  fun mergeHighlightsFromCloud(remote: List<Highlight>) {
    if (remote.isEmpty()) return
    val byId = _highlights.value.associateBy { it.id }.toMutableMap()
    for (hl in remote) {
      val existing = byId[hl.id]
      if (existing == null || hl.timestamp > existing.timestamp) {
        byId[hl.id] = hl
      }
    }
    _highlights.value = byId.values.sortedByDescending { it.timestamp }
    saveHighlights()
  }

  fun getBookmarksForBook(bookId: String): Flow<List<Bookmark>> {
    return bookmarkDao.getBookmarksForBook(bookId).map { entities ->
      entities.map { it.toDomainModel() }
    }
  }

  suspend fun isPageBookmarked(bookId: String, page: Int): Boolean {
    return bookmarkDao.isPageBookmarked(bookId, page)
  }

  suspend fun addBookmark(
    bookId: String,
    page: Int,
    snippet: String,
    title: String? = null,
    note: String = ""
  ) {
    val entity = BookmarkEntity(
      bookId = bookId,
      page = page,
      title = title ?: "Bookmark at Page $page",
      previewSnippet = snippet.take(120),
      note = note,
      createdAt = System.currentTimeMillis()
    )
    bookmarkDao.insertBookmark(entity)
  }

  suspend fun removeBookmark(bookmarkId: String) {
    bookmarkDao.deleteBookmarkById(bookmarkId)
  }

  suspend fun removeBookmarkByPage(bookId: String, page: Int) {
    bookmarkDao.deleteBookmarkByBookAndPage(bookId, page)
  }

  suspend fun updateBookmarkNote(bookmarkId: String, note: String) {
    bookmarkDao.updateBookmarkNote(bookmarkId, note)
  }

  // Collections
  fun createCollection(name: String, description: String = "", colorHex: String = "#F59E0B") {
    val current = _collections.value.toMutableList()
    current.add(CustomCollection(name = name, description = description, colorHex = colorHex))
    _collections.value = current
    saveCollections()
  }

  fun toggleBookInCollection(collectionId: String, bookId: String) {
    val current = _collections.value.toMutableList()
    val index = current.indexOfFirst { it.id == collectionId }
    if (index != -1) {
      val existing = current[index]
      val bookList = existing.bookIds.toMutableList()
      if (bookList.contains(bookId)) {
        bookList.remove(bookId)
      } else {
        bookList.add(bookId)
      }
      current[index] = existing.copy(bookIds = bookList)
      _collections.value = current
      saveCollections()
    }
  }

  // SMB
  fun saveSmbShareConfig(config: SmbShareConfig) {
    val current = _smbShares.value.toMutableList()
    val index = current.indexOfFirst { it.id == config.id }
    if (index != -1) {
      current[index] = config
    } else {
      current.add(config)
    }
    _smbShares.value = current
    saveSmbShares()
  }

  fun deleteSmbShareConfig(shareId: String) {
    val current = _smbShares.value.toMutableList()
    current.removeAll { it.id == shareId }
    _smbShares.value = current
    saveSmbShares()
  }

  // OPDS
  fun saveOpdsFeed(feed: OpdsFeed) {
    val current = _opdsFeeds.value.toMutableList()
    val index = current.indexOfFirst { it.id == feed.id }
    if (index != -1) {
      current[index] = feed
    } else {
      current.add(feed)
    }
    _opdsFeeds.value = current
    saveOpdsFeeds()
  }

  fun deleteOpdsFeed(feedId: String) {
    val current = _opdsFeeds.value.toMutableList()
    current.removeAll { it.id == feedId }
    _opdsFeeds.value = current
    saveOpdsFeeds()
  }

  // Kodi Servers
  fun saveKodiServerConfig(config: KodiServerConfig) {
    val current = _kodiServers.value.toMutableList()
    val index = current.indexOfFirst { it.id == config.id }
    if (index != -1) {
      current[index] = config
    } else {
      current.add(config)
    }
    _kodiServers.value = current
    saveKodiServers()
  }

  fun deleteKodiServerConfig(serverId: String) {
    val current = _kodiServers.value.toMutableList()
    current.removeAll { it.id == serverId }
    _kodiServers.value = current
    saveKodiServers()
  }

  // K-Viewer JSON Providers
  fun saveKViewerProviders(providers: List<KViewerProviderConfig>) {
    val current = _kViewerProviders.value.toMutableList()
    for (p in providers) {
      val idx = current.indexOfFirst { it.id == p.id || it.name.equals(p.name, ignoreCase = true) }
      if (idx != -1) {
        current[idx] = p
      } else {
        current.add(p)
      }
    }
    _kViewerProviders.value = current
    saveKViewerProviders()
  }

  fun deleteKViewerProvider(providerId: String) {
    val current = _kViewerProviders.value.toMutableList()
    current.removeAll { it.id == providerId && !it.isBuiltIn }
    _kViewerProviders.value = current
    saveKViewerProviders()
  }

  // Website Sources
  fun saveWebsiteSource(config: WebsiteSourceConfig) {
    val current = _websiteSources.value.toMutableList()
    val idx = current.indexOfFirst { it.id == config.id }
    if (idx != -1) {
      current[idx] = config
    } else {
      current.add(0, config)
    }
    _websiteSources.value = current
    saveWebsiteSources()
  }

  fun deleteWebsiteSource(sourceId: String) {
    val current = _websiteSources.value.toMutableList()
    current.removeAll { it.id == sourceId && !it.isBuiltIn }
    _websiteSources.value = current
    saveWebsiteSources()
  }

  fun saveWebArticle(article: WebArticleContent, sourceName: String = "Website"): Book {
    val book = WebsiteSourceManager.saveWebArticleAsBook(context, article, sourceName)
    addBook(book)
    return book
  }

  fun updateReaderSettings(settings: ReaderSettings) {
    _readerSettings.value = settings
    prefs.edit()
      .putString("reader_theme", settings.theme.name)
      .putInt("reader_font_size", settings.fontSizeSp)
      .putFloat("reader_line_spacing", settings.lineSpacingMultiplier)
      .putInt("reader_margin", settings.horizontalMarginDp)
      .putBoolean("reader_continuous", settings.continuousScroll)
      .putBoolean("reader_dual_page", settings.dualPageLandscape)
      .putInt("visual_blue_light", settings.visualComfort.blueLightFilterPercent)
      .putBoolean("visual_invert_pdf_low_light", settings.visualComfort.invertPdfInLowLight)
      .putBoolean("reader_is_bold", settings.isBold)
      .putBoolean("reader_is_italic", settings.isItalic)
      .putString("reader_font_family", settings.fontFamily)
      .putBoolean("reader_is_justified", settings.isJustified)
      .putInt("reader_paragraph_indent", settings.paragraphIndentDp)
      .putBoolean("reader_bionic_reading", settings.isBionicReadingEnabled)
      .putBoolean("reader_keep_screen_on", settings.keepScreenOn)
      .putBoolean("reader_gesture_double_tap", settings.gestureDoubleTapFullscreen)
      .putBoolean("reader_gesture_pinch_zoom", settings.gesturePinchToZoom)
      .putString("reader_comic_direction", settings.comicDirection.name)
      .putString("reader_comic_fit_mode", settings.comicFitMode.name)
      .putInt("reader_comic_cache_radius", settings.comicRollingCacheRadius)
      .apply()
  }

  fun updateTtsSettings(settings: TtsSettings) {
    _ttsSettings.value = settings
    prefs.edit()
      .putFloat("tts_speech_rate", settings.speechRate)
      .putFloat("tts_speech_pitch", settings.speechPitch)
      .putFloat("tts_volume_boost", settings.volumeBoost)
      .putString("tts_voice_name", settings.voiceName)
      .putBoolean("tts_offline_only", settings.offlineOnly)
      .putBoolean("tts_bg_audio", settings.backgroundAudioEnabled)
      .putBoolean("tts_auto_scroll_sync", settings.autoScrollSync)
      .apply()
  }

  fun updateSecuritySettings(settings: SecuritySettings) {
    _securitySettings.value = settings
    prefs.edit()
      .putBoolean("security_pin_enabled", settings.isPinProtected)
      .putString("security_pin", settings.pinCode)
      .apply()
  }

  fun updateGeneralSettings(settings: AppGeneralSettings) {
    _generalSettings.value = settings
    prefs.edit()
      .putString("app_theme_mode", settings.themeMode.name)
      .putBoolean("app_dynamic_color", settings.useDynamicColor)
      .putBoolean("app_offline_mode", settings.isOfflineMode)
      .putBoolean("app_show_progress", settings.showProgressPercentage)
      .putBoolean("app_battery_saver", settings.batterySaverMode)
      .putBoolean("app_auto_battery_saver", settings.autoBatterySaverOnLowPower)
      .apply()
  }

  fun setOfflineMode(enabled: Boolean) {
    updateGeneralSettings(_generalSettings.value.copy(isOfflineMode = enabled))
  }

  fun setThemeMode(mode: AppThemeModeOption) {
    updateGeneralSettings(_generalSettings.value.copy(themeMode = mode))
  }

  fun setDynamicColor(enabled: Boolean) {
    updateGeneralSettings(_generalSettings.value.copy(useDynamicColor = enabled))
  }

  fun setShowProgressPercentage(enabled: Boolean) {
    updateGeneralSettings(_generalSettings.value.copy(showProgressPercentage = enabled))
  }

  fun setBatterySaverMode(enabled: Boolean) {
    updateGeneralSettings(_generalSettings.value.copy(batterySaverMode = enabled))
  }

  private fun saveBooks() {
    try {
      val type = Types.newParameterizedType(List::class.java, Book::class.java)
      val adapter = moshi.adapter<List<Book>>(type)
      prefs.edit().putString("saved_books", adapter.toJson(_books.value)).apply()
      repositoryScope.launch {
        libraryBookDao.insertBooks(_books.value.map { it.toEntity() })
      }
    } catch (_: Exception) {}
  }

  private fun saveHighlights() {
    try {
      val type = Types.newParameterizedType(List::class.java, Highlight::class.java)
      val adapter = moshi.adapter<List<Highlight>>(type)
      prefs.edit().putString("saved_highlights", adapter.toJson(_highlights.value)).apply()
    } catch (_: Exception) {}
  }

  private fun saveCollections() {
    try {
      val type = Types.newParameterizedType(List::class.java, CustomCollection::class.java)
      val adapter = moshi.adapter<List<CustomCollection>>(type)
      prefs.edit().putString("saved_collections", adapter.toJson(_collections.value)).apply()
    } catch (_: Exception) {}
  }

  private fun saveSmbShares() {
    try {
      val type = Types.newParameterizedType(List::class.java, SmbShareConfig::class.java)
      val adapter = moshi.adapter<List<SmbShareConfig>>(type)
      prefs.edit().putString("saved_smb_shares", adapter.toJson(_smbShares.value)).apply()
    } catch (_: Exception) {}
  }

  private fun saveOpdsFeeds() {
    try {
      val type = Types.newParameterizedType(List::class.java, OpdsFeed::class.java)
      val adapter = moshi.adapter<List<OpdsFeed>>(type)
      prefs.edit().putString("saved_opds_feeds", adapter.toJson(_opdsFeeds.value)).apply()
    } catch (_: Exception) {}
  }

  private fun saveKodiServers() {
    try {
      val type = Types.newParameterizedType(List::class.java, KodiServerConfig::class.java)
      val adapter = moshi.adapter<List<KodiServerConfig>>(type)
      prefs.edit().putString("saved_kodi_servers", adapter.toJson(_kodiServers.value)).apply()
    } catch (_: Exception) {}
  }

  private fun saveKViewerProviders() {
    try {
      val type = Types.newParameterizedType(List::class.java, KViewerProviderConfig::class.java)
      val adapter = moshi.adapter<List<KViewerProviderConfig>>(type)
      prefs.edit().putString("saved_kviewer_providers", adapter.toJson(_kViewerProviders.value)).apply()
    } catch (_: Exception) {}
  }

  private fun saveWebsiteSources() {
    try {
      val type = Types.newParameterizedType(List::class.java, WebsiteSourceConfig::class.java)
      val adapter = moshi.adapter<List<WebsiteSourceConfig>>(type)
      prefs.edit().putString("saved_website_sources", adapter.toJson(_websiteSources.value)).apply()
    } catch (_: Exception) {}
  }

  // Backup & Restore
  fun exportLibraryBackupJson(): String {
    return buildString {
      append("{")
      append("\"exportedAt\": ${System.currentTimeMillis()},")
      append("\"booksCount\": ${_books.value.size},")
      append("\"highlightsCount\": ${_highlights.value.size},")
      append("\"bookmarksCount\": ${_cachedBookmarks.value.size},")
      append("\"collectionsCount\": ${_collections.value.size}")
      append("}")
    }
  }

  suspend fun downloadBookFromUrl(
    url: String,
    customTitle: String? = null,
    source: BookSourceType = BookSourceType.URL
  ): Book? = withContext(Dispatchers.IO) {
    try {
      val request = Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 TVReader/1.0")
        .build()
      val response = okHttpClient.newCall(request).execute()
      if (!response.isSuccessful) {
        response.close()
        return@withContext null
      }

      val contentType = response.header("Content-Type")
      val disposition = response.header("Content-Disposition").orEmpty()
      val dispositionFile = Regex("filename\\*?=(?:UTF-8''|\"?)([^\";\\r\\n]+)", RegexOption.IGNORE_CASE)
        .find(disposition)?.groupValues?.getOrNull(1)?.trim()?.trim('"')

      val rawName = dispositionFile?.takeIf { it.isNotBlank() }
        ?: url.substringAfterLast('/').substringBefore('?').substringBefore('#')
          .ifBlank { "downloaded_book_${System.currentTimeMillis()}" }
      val safeBaseName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")

      val targetDir = File(context.filesDir, "downloaded_books")
      targetDir.mkdirs()
      val tempFile = File(targetDir, safeBaseName)

      response.use { resp ->
        resp.body?.byteStream()?.use { input ->
          FileOutputStream(tempFile).use { output ->
            input.copyTo(output)
          }
        }
      }

      if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null

      val detectedFormat = com.example.data.parser.EbookParser.detectFormatFromFileContent(
        file = tempFile,
        fallbackName = rawName,
        mimeType = contentType
      )
      val expectedExt = ".${detectedFormat.extension}"
      val finalFile = if (!tempFile.name.lowercase().endsWith(expectedExt)) {
        val renamed = File(targetDir, "${tempFile.name.substringBeforeLast('.')}_${System.currentTimeMillis()}$expectedExt")
        if (tempFile.renameTo(renamed)) renamed else tempFile
      } else {
        tempFile
      }

      var resolvedTitle = customTitle?.takeIf { it.isNotBlank() }
        ?: rawName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').ifBlank { "Downloaded Book" }
      var resolvedAuthor = if (source == BookSourceType.WEBSITE) "Website Source" else "Web Source"
      var totalPages = 1

      if (detectedFormat == BookFormat.EPUB) {
        val (epubTitle, epubAuthor) = com.example.data.parser.EbookParser.extractEpubQuickMetadata(finalFile)
        if (!epubTitle.isNullOrBlank() && customTitle.isNullOrBlank()) resolvedTitle = epubTitle
        if (!epubAuthor.isNullOrBlank()) resolvedAuthor = epubAuthor
      } else if (detectedFormat == BookFormat.PDF) {
        totalPages = com.example.data.parser.EbookParser.extractPdfPageCount(finalFile)
      }

      val book = Book(
        title = resolvedTitle,
        author = resolvedAuthor,
        format = detectedFormat,
        fileUri = finalFile.absolutePath,
        fileSize = finalFile.length(),
        totalPages = totalPages,
        coverColorHex = when (detectedFormat) {
          BookFormat.PDF -> "#B91C1C"
          BookFormat.EPUB -> "#1D4ED8"
          BookFormat.CBZ, BookFormat.CBR -> "#9333EA"
          else -> "#047857"
        },
        source = source,
        sourceDetails = url
      )
      addBook(book)
      book
    } catch (_: Exception) {
      null
    }
  }

  fun getCuratedGutenbergBooks(): List<GutenbergBook> {
    return listOf(
      GutenbergBook(
        id = 11,
        title = "Alice's Adventures in Wonderland",
        author = "Lewis Carroll",
        epubUrl = "https://www.gutenberg.org/ebooks/11.epub.images",
        coverColor = "#1E3A8A",
        description = "A young girl named Alice falls through a rabbit hole into a fantasy world of anthropomorphic creatures."
      ),
      GutenbergBook(
        id = 35,
        title = "The Time Machine",
        author = "H. G. Wells",
        epubUrl = "https://www.gutenberg.org/ebooks/35.epub.images",
        coverColor = "#831843",
        description = "The classic science fiction novella that popularized the concept of time travel using a vehicle."
      ),
      GutenbergBook(
        id = 84,
        title = "Frankenstein",
        author = "Mary Wollstonecraft Shelley",
        epubUrl = "https://www.gutenberg.org/ebooks/84.epub.images",
        coverColor = "#312E81",
        description = "Victor Frankenstein creates a sapient creature in an unorthodox scientific experiment."
      ),
      GutenbergBook(
        id = 1342,
        title = "Pride and Prejudice",
        author = "Jane Austen",
        epubUrl = "https://www.gutenberg.org/ebooks/1342.epub.images",
        coverColor = "#701A75",
        description = "Romantic comedy of manners following Elizabeth Bennet and Fitzwilliam Darcy."
      ),
      GutenbergBook(
        id = 1661,
        title = "The Adventures of Sherlock Holmes",
        author = "Arthur Conan Doyle",
        epubUrl = "https://www.gutenberg.org/ebooks/1661.epub.images",
        coverColor = "#14532D",
        description = "A collection of twelve short stories featuring detective Sherlock Holmes."
      ),
      GutenbergBook(
        id = 345,
        title = "Dracula",
        author = "Bram Stoker",
        epubUrl = "https://www.gutenberg.org/ebooks/345.epub.images",
        coverColor = "#7F1D1D",
        description = "Count Dracula's attempt to move from Transylvania to England to spread the undead curse."
      ),
      GutenbergBook(
        id = 2701,
        title = "Moby Dick; or The Whale",
        author = "Herman Melville",
        epubUrl = "https://www.gutenberg.org/ebooks/2701.epub.images",
        coverColor = "#0F766E",
        description = "The sailor Ishmael's narrative of the obsessive quest of Captain Ahab for revenge on Moby Dick."
      )
    )
  }

  companion object {
    private val sampleAliceText = """
CHAPTER I. Down the Rabbit-Hole

Alice was beginning to get very tired of sitting by her sister on the bank, and of having nothing to do: once or twice she had peeped into the book her sister was reading, but it had no pictures or conversations in it, "and what is the use of a book," thought Alice "without pictures or conversations?"

So she was considering in her own mind (as well as she could, for the hot day made her feel very sleepy and stupid), whether the pleasure of making a daisy-chain would be worth the trouble of getting up and picking the daisies, when suddenly a White Rabbit with pink eyes ran close by her.

There was nothing so VERY remarkable in that; nor did Alice think it so VERY much out of the way to hear the Rabbit say to itself, "Oh dear! Oh dear! I shall be late!" (when she thought it over afterwards, it occurred to her that she ought to have wondered at this, but at the time it all seemed quite natural); but when the Rabbit actually TOOK A WATCH OUT OF ITS WAISTCOAT-POCKET, and looked at it, and then hurried on, Alice started to her feet, for it flashed across her mind that she had never before seen a rabbit with either a waistcoat-pocket, or a watch to take out of it, and burning with curiosity, she ran across the field after it, and fortunately was just in time to see it pop down a large rabbit-hole under the hedge.

In another moment down went Alice after it, never once considering how in the world she was to get out again.

The rabbit-hole went straight on like a tunnel for some way, and then dipped suddenly down, so suddenly that Alice had not a moment to think about stopping herself before she found herself falling down a very deep well.

Either the well was very deep, or she fell very slowly, for she had plenty of time as she went down to look about her and to wonder what was going to happen next. First, she tried to look down and make out what she was coming to, but it was too dark to see anything; then she looked at the sides of the well, and noticed that they were filled with cupboards and book-shelves; here and there she saw maps and pictures hung upon pegs. She took down a jar from one of the shelves as she passed; it was labelled "ORANGE MARMALADE", but to her great disappointment it was empty: she did not like to drop the jar for fear of killing somebody underneath, so managed to put it into one of the cupboards as she fell past it.

CHAPTER II. The Pool of Tears

"Curiouser and curiouser!" cried Alice (she was so much surprised, that for the moment she quite forgot how to speak good English); "now I'm opening out like the largest telescope that ever was! Good-bye, feet!" (for when she looked down at her feet, they seemed to be almost out of sight, they were getting so far off). "Oh, my poor little feet, I wonder who will put on your shoes and stockings for you now, dears? I'm sure I shank't be able! I shall be a great deal too far off to trouble myself about you: you must manage the best way you can;—but I must be kind to them," thought Alice, "or perhaps they won't walk the way I want to go! Let me see: I'll give them a new pair of boots every Christmas."
    """.trimIndent()

    private val sampleTimeMachineText = """
CHAPTER I

The Time Traveller (for so it will be convenient to speak of him) was expounding a recondite matter to us. His grey eyes shone and twinkled, and his usually pale face was flushed and animated. The fire burnt brightly, and the soft radiance of the incandescent lights in the lilies of silver caught the bubbles that flashed and passed in our glasses. Our chairs, being his patents, embraced and caressed us rather than submitted to be sat upon; and there was that luxurious after-dinner atmosphere when thought roams gracefully free of the trammels of precision. And he put it to us in this way—marking the points with a lean forefinger—as we sat and lazily admired his earnestness over this new paradox (as we thought it) and his fecundity.

"You must follow me carefully. I shall have to controvert one or two ideas that are almost universally accepted. The geometry, for instance, they taught you at school is founded on a misconception."

"Is not that rather a large thing to expect us to begin upon?" said Filby, an argumentative person with red hair.

"I do not mean to ask you to accept anything without reasonable ground for it. You will soon admit as much as I need from you. You know of course that a mathematical line, a line of thickness nil, has no real existence. They taught you that? Neither has a mathematical plane. These things are mere abstractions."

"That is all right," said the Psychologist.

"Nor, having only length, breadth, and thickness, can a cube have a real existence."

"There I object," said Filby. "Of course a solid body may exist. All real things—"

"So most people think. But wait a moment. Can an instantaneous cube exist?"

"Don't follow you," said Filby.

"Can a cube that does not last for any time at all, have a real existence?"
    """.trimIndent()

    private val sampleSherlockText = """
A SCANDAL IN BOHEMIA

I.

To Sherlock Holmes she is always THE woman. I have seldom heard him mention her under any other name. In his eyes she eclipses and predominates the whole of her sex. It was not that he felt any emotion akin to love for Irene Adler. All emotions, and that one particularly, were abhorrent to his cold, precise but admirably balanced mind. He was, I take it, the most perfect reasoning and observing machine that the world has seen, but as a lover he would have placed himself in a false position. He never spoke of the softer passions, save with a gibe and a sneer. They were admirable things for the observer—excellent for drawing the veil from men's motives and actions. But for the trained reasoner to admit such intrusions into his own delicate and finely adjusted temperament was to introduce a distracting factor which might throw a doubt upon all his mental results. Grit in a sensitive instrument, or a crack in one of his own high-power lenses, would not be more disturbing than a strong emotion in a nature such as his. And yet there was but one woman to him, and that woman was the late Irene Adler, of dubious and questionable memory.

I had seen little of Holmes lately. My marriage had drifted us away from each other. My own complete happiness, and the home-centred interests which rise up around the man who first finds himself master of his own establishment, were sufficient to absorb all my attention, while Holmes, who loathed every form of society with his whole Bohemian soul, remained in our lodgings in Baker Street, buried among his old books, and alternating from week to week between cocaine and ambition, the drowsiness of the drug, and the fierce energy of his own keen nature.
    """.trimIndent()

    private val sampleFrankensteinText = """
Letter 1

To Mrs. Saville, England.
St. Petersburgh, Dec. 11th, 17—.

You will rejoice to hear that no disaster has accompanied the commencement of an enterprise which you have regarded with such evil forebodings. I arrived here yesterday, and my first task is to assure my dear sister of my welfare and increasing confidence in the success of my undertaking.

I am already far north of London, and as I walk in the streets of Petersburgh, I feel a cold northern breeze play upon my cheeks, which braces my nerves and fills me with delight. Do you understand this feeling? This breeze, which has travelled from the regions towards which I am advancing, gives me a foretaste of those icy climes. Inspirited by this wind of promise, my daydreams become more fervent and vivid. I try in vain to be persuaded that the pole is the seat of frost and desolation; it ever presents itself to my imagination as the region of beauty and delight. There, Margaret, the sun is for ever visible, its broad disk just skirting the horizon and diffusing a perpetual splendour.
    """.trimIndent()

    private val samplePrideText = """
Chapter 1

It is a truth universally acknowledged, that a single man in possession of a good fortune, must be in want of a wife.

However little known the feelings or views of such a man may be on his first entering a neighbourhood, this truth is so well fixed in the minds of the surrounding families, that he is considered the rightful property of some one or other of their daughters.

"My dear Mr. Bennet," said his lady to him one day, "have you heard that Netherfield Park is let at last?"

Mr. Bennet replied that he had not.

"But it is," returned she; "for Mrs. Long has just been here, and she told me all about it."

Mr. Bennet made no answer.

"Do you not want to know who has taken it?" cried his wife impatiently.

"You want to tell me, and I have no objection to hearing it."

This was invitation enough.

"Why, my dear, you must know, Mrs. Long says that Netherfield is taken by a young man of large fortune from the north of England; that he came down on Monday in a chaise and four to see the place, and was so much delighted with it, that he agreed with Mr. Morris immediately; that he is to take possession before Michaelmas, and some of his servants are to be in the house by the end of next week."
    """.trimIndent()
  }
}
