package com.example

import android.content.Context
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BookFormat
import com.example.data.model.SmbShareConfig
import com.example.data.smb.SmbManager
import com.example.ui.components.AppWindowSize
import com.example.ui.components.TvButton
import com.example.ui.components.TvSectionHeader
import com.example.ui.components.rememberWindowSize
import com.example.ui.components.windowSizeFromWidth
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("TV Reader", appName)
  }

  @Test
  fun `test book format detection for standard and kindle formats`() {
    assertEquals(BookFormat.EPUB, BookFormat.fromFileName("novel.epub"))
    assertEquals(BookFormat.PDF, BookFormat.fromFileName("manual.pdf"))
    assertEquals(BookFormat.MOBI, BookFormat.fromFileName("book.mobi"))
    assertEquals(BookFormat.AZW3, BookFormat.fromFileName("book.azw3"))
    assertEquals(BookFormat.FB2, BookFormat.fromFileName("book.fb2"))
    assertEquals(BookFormat.DOCX, BookFormat.fromFileName("doc.docx"))
    assertEquals(BookFormat.CBZ, BookFormat.fromFileName("comic.cbz"))
    assertEquals(BookFormat.TXT, BookFormat.fromFileName("notes.txt"))
  }

  @Test
  fun `test SMB diagnostics handles path in share name gracefully`() = runBlocking {
    val config = SmbShareConfig(
      host = "192.168.0.236:445",
      shareName = "/home/saerdis/sambashare",
      username = "saerdis"
    )
    val report = SmbManager.runDiagnostics(config)
    // Host should be cleaned of :445
    assertEquals("192.168.0.236", report.resolvedHost)
    assertEquals("sambashare", report.resolvedShare)
  }

  @Test
  fun `test TtsPlaybackService action constants and manager initialization`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val ttsManager = com.example.data.tts.TtsManager(context)
    assertEquals(false, ttsManager.isPlaying.value)
    assertEquals(com.example.data.tts.TtsPlaybackService.ACTION_START, "com.example.tts.ACTION_START")
    assertEquals(com.example.data.tts.TtsPlaybackService.ACTION_PLAY_PAUSE, "com.example.tts.ACTION_PLAY_PAUSE")
    assertEquals(com.example.data.tts.TtsPlaybackService.ACTION_UPDATE_SETTINGS, "com.example.tts.ACTION_UPDATE_SETTINGS")
  }

  @Test
  fun `test TTS pitch and rate customization and persistence in repository`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.repository.BookRepository(context)

    // Initial default pitch
    assertEquals(1.0f, repo.ttsSettings.value.speechPitch, 0.01f)

    // Customize voice pitch to deep (0.7f)
    repo.updateTtsSettings(repo.ttsSettings.value.copy(speechPitch = 0.7f, speechRate = 1.25f))
    assertEquals(0.7f, repo.ttsSettings.value.speechPitch, 0.01f)
    assertEquals(1.25f, repo.ttsSettings.value.speechRate, 0.01f)

    // New instance loads persisted values from SharedPreferences
    val freshRepo = com.example.data.repository.BookRepository(context)
    assertEquals(0.7f, freshRepo.ttsSettings.value.speechPitch, 0.01f)
    assertEquals(1.25f, freshRepo.ttsSettings.value.speechRate, 0.01f)
  }

  @Test
  fun `test reader font size scaling and adjustable margins persistence`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.repository.BookRepository(context)

    // Check defaults
    assertEquals(22, repo.readerSettings.value.fontSizeSp)
    assertEquals(32, repo.readerSettings.value.horizontalMarginDp)

    // Customize typography and margins
    val updated = repo.readerSettings.value.copy(
      fontSizeSp = 28,
      horizontalMarginDp = 48,
      lineSpacingMultiplier = 1.7f,
      isBold = true,
      fontFamily = "Sans",
      paragraphIndentDp = 24
    )
    repo.updateReaderSettings(updated)

    assertEquals(28, repo.readerSettings.value.fontSizeSp)
    assertEquals(48, repo.readerSettings.value.horizontalMarginDp)
    assertEquals(1.7f, repo.readerSettings.value.lineSpacingMultiplier, 0.01f)
    assertTrue(repo.readerSettings.value.isBold)
    assertEquals("Sans", repo.readerSettings.value.fontFamily)
    assertEquals(24, repo.readerSettings.value.paragraphIndentDp)

    // Verify persistence across repository instances
    val freshRepo = com.example.data.repository.BookRepository(context)
    assertEquals(28, freshRepo.readerSettings.value.fontSizeSp)
    assertEquals(48, freshRepo.readerSettings.value.horizontalMarginDp)
    assertEquals(1.7f, freshRepo.readerSettings.value.lineSpacingMultiplier, 0.01f)
    assertTrue(freshRepo.readerSettings.value.isBold)
    assertEquals("Sans", freshRepo.readerSettings.value.fontFamily)
    assertEquals(24, freshRepo.readerSettings.value.paragraphIndentDp)
  }

  @Test
  fun `test Room ebook metadata entities and last read position persistence`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.local.AppDatabase.createInMemory(context)
    try {
      val bookDao = db.libraryBookDao()
      val positionDao = db.readingPositionDao()

      val entity = com.example.data.local.LibraryBookEntity(
        id = "ebook_dune",
        title = "Dune",
        author = "Frank Herbert",
        format = BookFormat.EPUB.name,
        filePath = "/storage/emulated/0/Books/Dune.epub",
        lastReadPosition = 1,
        totalPages = 420,
        progress = 0.0f
      )
      bookDao.insertBook(entity)

      val fetchedByPath = bookDao.getBookByFilePath("/storage/emulated/0/Books/Dune.epub")
      assertEquals("Dune", fetchedByPath?.title)
      assertEquals("Frank Herbert", fetchedByPath?.author)
      assertEquals(1, fetchedByPath?.lastReadPosition)

      bookDao.updateLastReadPosition(
        bookId = "ebook_dune",
        position = 84,
        totalPages = 420,
        progress = 0.2f
      )
      positionDao.saveReadingPosition(
        com.example.data.local.ReadingPositionEntity(
          bookId = "ebook_dune",
          filePath = "/storage/emulated/0/Books/Dune.epub",
          lastPage = 84,
          totalPages = 420,
          progressPercentage = 20f
        )
      )

      val updated = bookDao.getBookById("ebook_dune")
      assertEquals(84, updated?.lastReadPosition)
      assertEquals(84, updated?.currentPage)
      assertEquals(84, positionDao.getReadingPositionByFilePath("/storage/emulated/0/Books/Dune.epub")?.lastPage)
    } finally {
      db.close()
    }
  }

  @Test
  fun `test SmbShareService sanitizes share inputs and returns failure on invalid config`() = runBlocking {
    val service = com.example.data.smb.SmbShareService()
    assertEquals("192.168.1.50", service.sanitizeHost(" 192.168.1.50:445 "))
    assertEquals("ebooks", service.sanitizeShareName("/home/nas/ebooks/"))
    assertEquals("SciFi\\Classics", service.sanitizeRemoteSubdir("/SciFi/Classics/"))

    val missingHostResult = service.listFiles(SmbShareConfig(host = "", shareName = "ebooks"))
    assertTrue(missingHostResult.isFailure)

    val blankFileResult = service.retrieveFile(
      config = SmbShareConfig(host = "192.168.1.50", shareName = "ebooks"),
      remoteFilePath = "",
      destLocalFile = java.io.File.createTempFile("smb_test", ".epub")
    )
    assertTrue(blankFileResult.isFailure)
  }

  @Test
  fun `test EPUB parser extracts text chapters metadata and embedded images`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val epubFile = java.io.File.createTempFile("sample_smb_book", ".epub")
    try {
      // Minimal valid 1x1 transparent PNG bytes
      val pngBytes = android.util.Base64.decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
        android.util.Base64.DEFAULT
      )

      java.util.zip.ZipOutputStream(java.io.FileOutputStream(epubFile)).use { zos ->
        fun addEntry(name: String, bytes: ByteArray, stored: Boolean = false) {
          val entry = java.util.zip.ZipEntry(name)
          if (stored) {
            entry.method = java.util.zip.ZipEntry.STORED
            entry.size = bytes.size.toLong()
            entry.compressedSize = bytes.size.toLong()
            val crc = java.util.zip.CRC32().apply { update(bytes) }
            entry.crc = crc.value
          }
          zos.putNextEntry(entry)
          zos.write(bytes)
          zos.closeEntry()
        }

        addEntry("mimetype", "application/epub+zip".toByteArray(), stored = true)
        addEntry(
          "META-INF/container.xml",
          """<?xml version="1.0"?>
            <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
              <rootfiles>
                <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
              </rootfiles>
            </container>
          """.trimIndent().toByteArray()
        )
        addEntry(
          "OEBPS/content.opf",
          """<?xml version="1.0" encoding="utf-8"?>
            <package xmlns="http://www.idpf.org/2007/opf" unique-identifier="BookId" version="2.0">
              <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                <dc:title>Cosmic Horizons</dc:title>
                <dc:creator>Ada Lovelace</dc:creator>
                <dc:language>en</dc:language>
                <dc:identifier id="BookId">urn:uuid:123456</dc:identifier>
              </metadata>
              <manifest>
                <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
                <item id="ch1" href="chapter1.xhtml" media-type="application/xhtml+xml"/>
                <item id="img1" href="images/diagram.png" media-type="image/png"/>
              </manifest>
              <spine toc="ncx">
                <itemref idref="ch1"/>
              </spine>
            </package>
          """.trimIndent().toByteArray()
        )
        addEntry(
          "OEBPS/toc.ncx",
          """<?xml version="1.0" encoding="UTF-8"?>
            <ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
              <head><meta name="dtb:uid" content="urn:uuid:123456"/></head>
              <docTitle><text>Cosmic Horizons</text></docTitle>
              <navMap>
                <navPoint id="navPoint-1" playOrder="1">
                  <navLabel><text>Chapter 1: Starlight</text></navLabel>
                  <content src="chapter1.xhtml"/>
                </navPoint>
              </navMap>
            </ncx>
          """.trimIndent().toByteArray()
        )
        addEntry(
          "OEBPS/chapter1.xhtml",
          """<?xml version="1.0" encoding="utf-8"?>
            <html xmlns="http://www.w3.org/1999/xhtml">
              <head><title>Starlight</title></head>
              <body>
                <h1>Chapter 1: Starlight</h1>
                <p>Light from distant galaxies travels billions of years before reaching our sensors.</p>
                <img src="images/diagram.png" alt="Starlight diagram"/>
              </body>
            </html>
          """.trimIndent().toByteArray()
        )
        addEntry("OEBPS/images/diagram.png", pngBytes)
      }

      val parsed = com.example.data.parser.EbookParser.parseBook(context, epubFile, BookFormat.EPUB)
      assertEquals("Cosmic Horizons", parsed.title)
      assertEquals("Ada Lovelace", parsed.author)
      assertTrue(parsed.pages.isNotEmpty())
      assertTrue(parsed.pages.first().contains("distant galaxies"))
      assertEquals("Chapter 1: Starlight", parsed.chapters.first().title)

      val page1Images = parsed.pageImages[1].orEmpty()
      assertTrue("Expected extracted image on page 1", page1Images.isNotEmpty())
      assertTrue("Extracted image file should exist on disk", java.io.File(page1Images.first()).exists())

      val (quickTitle, quickAuthor) = com.example.data.parser.EbookParser.extractEpubQuickMetadata(epubFile)
      assertEquals("Cosmic Horizons", quickTitle)
      assertEquals("Ada Lovelace", quickAuthor)
    } finally {
      epubFile.delete()
    }
  }

  @Test
  fun `test KodiManager host sanitization URL builders and blank host failure`() = runBlocking {
    assertEquals("192.168.1.42", com.example.data.kodi.KodiManager.sanitizeHost("http://192.168.1.42:8080/jsonrpc"))
    assertEquals("livingroom.local", com.example.data.kodi.KodiManager.sanitizeHost("https://livingroom.local/"))

    val cfg = com.example.data.model.KodiServerConfig(host = "192.168.1.42", port = 8080)
    val vfsUrl = com.example.data.kodi.KodiManager.buildVfsUrl(cfg, "smb://nas/comics/issue 1.cbz")
    assertTrue(vfsUrl.startsWith("http://192.168.1.42:8080/vfs/"))
    assertTrue(vfsUrl.contains("%20"))

    val imgUrl = com.example.data.kodi.KodiManager.buildImageUrl(cfg, "image://special://home/thumb.png")
    assertTrue(imgUrl != null && imgUrl.startsWith("http://192.168.1.42:8080/image/"))

    val failResult = com.example.data.kodi.KodiManager.verifyAndInspectServer(
      com.example.data.model.KodiServerConfig(host = "")
    )
    assertTrue(failResult.isFailure)
  }

  @Test
  fun `test KViewerProviderEngine parses single array and keyed map provider JSON manifests`() {
    val defaults = com.example.data.kodi.KViewerProviderEngine.defaultProviders()
    assertTrue(defaults.any { it.responseType == "JSON_ARCHIVE_ORG" })

    val singleJson = """{"name":"Manga Hub","baseUrl":"https://example.org","searchUrlTemplate":"https://example.org/s?q={query}","itemSelector":"div.card"}"""
    val singleRes = com.example.data.kodi.KViewerProviderEngine.parseProviderJson(singleJson)
    assertTrue(singleRes.isSuccess)
    assertEquals("Manga Hub", singleRes.getOrThrow().first().name)

    val arrayJson = """[{"name":"Provider A","baseUrl":"https://a.example.org"},{"name":"Provider B","baseUrl":"https://b.example.org"}]"""
    val arrayRes = com.example.data.kodi.KViewerProviderEngine.parseProviderJson(arrayJson)
    assertTrue(arrayRes.isSuccess)
    assertEquals(2, arrayRes.getOrThrow().size)

    val mapJson = """{"alpha":{"name":"Alpha Comics","base_url":"https://alpha.example.org","lang":"es"}}"""
    val mapRes = com.example.data.kodi.KViewerProviderEngine.parseProviderJson(mapJson)
    assertTrue(mapRes.isSuccess)
    assertEquals("alpha", mapRes.getOrThrow().first().id)
    assertEquals("es", mapRes.getOrThrow().first().language)

    assertTrue(com.example.data.kodi.KViewerProviderEngine.parseProviderJson("not json").isFailure)
  }

  @Test
  fun `test KodicsMAX CBZ rolling page cache extraction and eviction`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cbzFile = java.io.File.createTempFile("kodics_rolling", ".cbz")
    try {
      val pngBytes = android.util.Base64.decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
        android.util.Base64.DEFAULT
      )
      java.util.zip.ZipOutputStream(java.io.FileOutputStream(cbzFile)).use { zos ->
        for (i in 1..6) {
          zos.putNextEntry(java.util.zip.ZipEntry("page_0$i.png"))
          zos.write(pngBytes)
          zos.closeEntry()
        }
      }

      val parsed = com.example.data.parser.EbookParser.parseBook(context, cbzFile, BookFormat.CBZ)
      assertEquals(6, parsed.totalPages)
      assertTrue(parsed.pageImages[1]?.firstOrNull()?.let { java.io.File(it).exists() } == true)

      val entries = parsed.pages.map { it.removePrefix("CBZ_IMAGE:") }
      // Focus on page 5 (index 4) with radius 1 -> pages 4, 5, 6 (1-based)
      val window = com.example.data.parser.EbookParser.extractComicPageWindow(
        context = context,
        file = cbzFile,
        entryNames = entries,
        currentPageIndex = 4,
        radius = 1
      )
      assertEquals(setOf(4, 5, 6), window.keys)
      assertTrue(window.values.all { java.io.File(it).exists() })

      // Verify page 2 cache was not extracted/kept while cover (page_0_) and window exist
      val cacheDir = java.io.File(context.cacheDir, "comic_cache/${cbzFile.nameWithoutExtension}_${cbzFile.length()}")
      val cachedNames = cacheDir.listFiles()?.map { it.name }.orEmpty()
      assertTrue(cachedNames.none { it.startsWith("page_1_") })
      assertTrue(cachedNames.any { it.startsWith("page_4_") })
    } finally {
      cbzFile.delete()
    }
  }

  @Test
  fun `test BookRepository persists Kodi servers K-Viewer providers and comic reader preferences`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.repository.BookRepository(context)

    repo.updateReaderSettings(
      repo.readerSettings.value.copy(
        comicDirection = com.example.data.model.ComicReadingDirection.RTL,
        comicFitMode = com.example.data.model.ComicFitMode.FIT_WIDTH,
        comicRollingCacheRadius = 4
      )
    )
    repo.saveKodiServerConfig(
      com.example.data.model.KodiServerConfig(id = "kodi_1", name = "Bedroom Kodi", host = "192.168.1.99")
    )
    repo.saveKViewerProviders(
      listOf(
        com.example.data.model.KViewerProviderConfig(
          id = "kv_custom",
          name = "Custom Manga Feed",
          baseUrl = "https://manga.example.org"
        )
      )
    )

    val freshRepo = com.example.data.repository.BookRepository(context)
    assertEquals(com.example.data.model.ComicReadingDirection.RTL, freshRepo.readerSettings.value.comicDirection)
    assertEquals(com.example.data.model.ComicFitMode.FIT_WIDTH, freshRepo.readerSettings.value.comicFitMode)
    assertEquals(4, freshRepo.readerSettings.value.comicRollingCacheRadius)
    assertTrue(freshRepo.kodiServers.value.any { it.id == "kodi_1" && it.host == "192.168.1.99" })
    assertTrue(freshRepo.kViewerProviders.value.any { it.id == "kv_custom" })
  }

  @Test
  fun `test EPUB and PDF detection from URLs MIME types magic bytes and plain-text sample fallback`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. Gutenberg .epub.images and query-string URLs
    assertEquals(BookFormat.EPUB, BookFormat.fromFileName("https://www.gutenberg.org/ebooks/11.epub.images"))
    assertEquals(BookFormat.PDF, BookFormat.fromFileName("https://example.org/manual.pdf?download=1"))
    assertTrue(BookFormat.isSupported("11.epub.images"))

    // 2. Magic header detection for extensionless PDF and EPUB files
    val pdfTmp = java.io.File.createTempFile("header_test", ".bin")
    val epubTmp = java.io.File.createTempFile("header_epub", ".bin")
    val textEpub = java.io.File.createTempFile("sample_alice", ".txt")
    try {
      pdfTmp.writeBytes("%PDF-1.7\n1 0 obj\n".toByteArray())
      assertEquals(BookFormat.PDF, com.example.data.parser.EbookParser.detectFormatFromFileContent(pdfTmp, "download"))
      assertEquals(BookFormat.PDF, com.example.data.parser.EbookParser.detectFormatFromFileContent(textEpub, "doc", "application/pdf"))

      java.util.zip.ZipOutputStream(java.io.FileOutputStream(epubTmp)).use { zos ->
        zos.putNextEntry(java.util.zip.ZipEntry("mimetype"))
        zos.write("application/epub+zip".toByteArray())
        zos.closeEntry()
      }
      assertEquals(BookFormat.EPUB, com.example.data.parser.EbookParser.detectFormatFromFileContent(epubTmp, "kodi_stream"))

      // 3. Plain-text starter sample tagged as EPUB preserves real text instead of generic placeholder
      textEpub.writeText("Down the rabbit-hole went Alice without considering how in the world she was to get out again.")
      val parsed = com.example.data.parser.EbookParser.parseBook(context, textEpub, BookFormat.EPUB)
      assertTrue(parsed.pages.first().contains("rabbit-hole"))

      // 4. Built-in K-Viewer Archive Ebooks (EPUB & PDF) provider present
      val defaults = com.example.data.kodi.KViewerProviderEngine.defaultProviders()
      assertTrue(defaults.any { it.id == "kviewer_archive_ebooks" })
    } finally {
      pdfTmp.delete()
      epubTmp.delete()
      textEpub.delete()
    }
  }

  @Test
  fun `test WebsiteSourceManager sanitizeUrl and curated websites list`() {
    assertEquals("https://royalroad.com", com.example.data.web.WebsiteSourceManager.sanitizeUrl("royalroad.com"))
    assertEquals("https://standardebooks.org", com.example.data.web.WebsiteSourceManager.sanitizeUrl("https://standardebooks.org"))
    assertEquals("http://archive.org", com.example.data.web.WebsiteSourceManager.sanitizeUrl("http://archive.org"))
    assertEquals("", com.example.data.web.WebsiteSourceManager.sanitizeUrl("   "))

    val curated = com.example.data.web.WebsiteSourceManager.curatedWebsites()
    assertTrue(curated.any { it.name == "Standard Ebooks" && it.category == "E-Books" })
    assertTrue(curated.any { it.name == "Royal Road" && it.category == "Web Serials" })
    assertTrue(curated.any { it.name == "Project Gutenberg" })
    assertTrue(curated.any { it.name == "Wikisource Library" && it.category == "Public Domain" })
  }

  @Test
  fun `test WebsiteSourceManager converts web article to readable book format`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sampleArticle = com.example.data.model.WebArticleContent(
      title = "The Sidereus Nuncius Observations",
      author = "Galileo Galilei",
      sourceUrl = "https://example.org/astronomy/sidereus",
      siteName = "Astronomy Classics",
      textContent = "In this short treatise I present great and remarkable spectacles for the contemplation of all who observe nature.\n\nThe surface of the Moon is not smooth and uniform, but rough and covered in craters and immense cavities.",
      htmlContent = "<h1>The Sidereus Nuncius Observations</h1><p>In this short treatise I present great and remarkable spectacles.</p><p>The surface of the Moon is not smooth and uniform.</p>",
      discoveredEbooks = listOf(
        com.example.data.model.WebScrapedEbook(
          title = "Sidereus Nuncius Complete Edition",
          url = "https://example.org/sidereus.epub",
          format = BookFormat.EPUB
        )
      )
    )

    val book = com.example.data.web.WebsiteSourceManager.saveWebArticleAsBook(
      context = context,
      article = sampleArticle,
      sourceName = "Astronomy Classics"
    )

    assertEquals("The Sidereus Nuncius Observations", book.title)
    assertEquals("Galileo Galilei", book.author)
    assertEquals(BookFormat.HTML, book.format)
    assertEquals(com.example.data.model.BookSourceType.WEBSITE, book.source)
    assertEquals("https://example.org/astronomy/sidereus", book.sourceDetails)
    assertTrue("Saved HTML file should exist on device", java.io.File(book.fileUri).exists())

    // Ensure EbookParser parses this web article smoothly into pages and text for the reader
    val parsed = com.example.data.parser.EbookParser.parseBook(context, java.io.File(book.fileUri), BookFormat.HTML)
    assertEquals("The Sidereus Nuncius Observations", parsed.title)
    assertTrue(parsed.pages.isNotEmpty())
    assertTrue(parsed.pages.first().contains("surface of the Moon"))
  }

  @Test
  fun `test BookRepository website sources CRUD persistence and web article addition`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.repository.BookRepository(context)

    // Curated websites should be initialized
    assertTrue(repo.websiteSources.value.isNotEmpty())
    assertTrue(repo.websiteSources.value.any { it.name == "Standard Ebooks" })

    // Add a custom website source
    val customSource = com.example.data.model.WebsiteSourceConfig(
      id = "custom_serial_hub",
      name = "Progression Fantasy Serials",
      url = "https://progfantasy.example.org",
      category = "Web Serials",
      description = "Community serialized stories with weekly updates",
      isBuiltIn = false
    )
    repo.saveWebsiteSource(customSource)
    assertTrue(repo.websiteSources.value.any { it.id == "custom_serial_hub" })

    // Verify persistence across new repository instance
    val freshRepo = com.example.data.repository.BookRepository(context)
    val fetched = freshRepo.websiteSources.value.firstOrNull { it.id == "custom_serial_hub" }
    assertEquals("Progression Fantasy Serials", fetched?.name)
    assertEquals("https://progfantasy.example.org", fetched?.url)
    assertEquals("Web Serials", fetched?.category)

    // Delete custom source
    freshRepo.deleteWebsiteSource("custom_serial_hub")
    assertTrue(freshRepo.websiteSources.value.none { it.id == "custom_serial_hub" })
  }

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `test adaptive window size classification for phones foldables tablets and TV`() {
    assertEquals(AppWindowSize.COMPACT, windowSizeFromWidth(360.dp))
    assertEquals(AppWindowSize.COMPACT, windowSizeFromWidth(599.dp))
    assertEquals(AppWindowSize.MEDIUM, windowSizeFromWidth(600.dp))
    assertEquals(AppWindowSize.MEDIUM, windowSizeFromWidth(839.dp))
    assertEquals(AppWindowSize.EXPANDED, windowSizeFromWidth(840.dp))
    assertEquals(AppWindowSize.EXPANDED, windowSizeFromWidth(1280.dp))
  }

  @Test
  @Config(sdk = [34], qualifiers = "w360dp-h800dp")
  fun `test Compose BoxWithConstraints resolves compact phone layout`() {
    var observedSize: AppWindowSize? = null

    composeTestRule.setContent {
      MyApplicationTheme {
        BoxWithConstraints {
          observedSize = rememberWindowSize()
          Column {
            TvSectionHeader(
              title = "Phone Section",
              actionText = "Open",
              onActionClick = {}
            )
            TvButton(
              text = "Read Now",
              onClick = {},
              testTag = "adaptive_read_btn"
            )
          }
        }
      }
    }

    composeTestRule.waitForIdle()
    assertEquals(AppWindowSize.COMPACT, observedSize)
    composeTestRule.onNodeWithText("Phone Section").assertExists()
    composeTestRule.onNodeWithTag("adaptive_read_btn").assertExists()
  }

  @Test
  @Config(sdk = [34], qualifiers = "w720dp-h1024dp")
  fun `test Compose BoxWithConstraints resolves medium tablet layout`() {
    var observedSize: AppWindowSize? = null

    composeTestRule.setContent {
      MyApplicationTheme {
        BoxWithConstraints {
          observedSize = rememberWindowSize()
        }
      }
    }

    composeTestRule.waitForIdle()
    assertEquals(AppWindowSize.MEDIUM, observedSize)
  }

  @Test
  @Config(sdk = [34], qualifiers = "w1024dp-h768dp")
  fun `test Compose BoxWithConstraints resolves expanded tablet and TV layout`() {
    var observedSize: AppWindowSize? = null

    composeTestRule.setContent {
      MyApplicationTheme {
        BoxWithConstraints {
          observedSize = rememberWindowSize()
          TvButton(
            text = "Read Now",
            onClick = {},
            testTag = "adaptive_tablet_read_btn"
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    assertEquals(AppWindowSize.EXPANDED, observedSize)
    composeTestRule.onNodeWithTag("adaptive_tablet_read_btn").assertExists()
  }

  @Test
  fun `test TtsPlaybackService splits multi-paragraph and oversized text into speakable chunks`() {
    val blankResult = com.example.data.tts.TtsPlaybackService.splitIntoSpeakableSentences("   \n  ")
    assertEquals(listOf("End of section."), blankResult)

    val longSentence = (1..90).joinToString(" ") { "word$it" }
    val multiPara = "First chapter opens.\n\nSecond line arrives! Ready?\n$longSentence"
    val chunks = com.example.data.tts.TtsPlaybackService.splitIntoSpeakableSentences(multiPara, maxChunkChars = 120)

    assertEquals("First chapter opens.", chunks[0])
    assertEquals("Second line arrives!", chunks[1])
    assertEquals("Ready?", chunks[2])
    assertTrue("All chunks must stay within maxChunkChars", chunks.all { it.length <= 120 })
    assertTrue("Oversized sentence should preserve all words across chunks", chunks.drop(3).joinToString(" ").contains("word90"))
  }

  @Test
  fun `test ReaderTtsTextExtractor orders comic speech blocks for LTR and RTL and normalizes PDF hyphens`() {
    data class BoxBlock(val label: String, val left: Int, val top: Int, val right: Int, val bottom: Int)

    val blocks = listOf(
      BoxBlock("RightPanel", left = 420, top = 40, right = 700, bottom = 140),
      BoxBlock("LeftPanel", left = 40, top = 52, right = 300, bottom = 152),
      BoxBlock("BottomPanel", left = 100, top = 320, right = 500, bottom = 420)
    )

    val ltrOrder = com.example.data.parser.ReaderTtsTextExtractor.sortBlocksForReading(
      items = blocks,
      topOf = { it.top },
      bottomOf = { it.bottom },
      leftOf = { it.left },
      rightOf = { it.right },
      isRtl = false
    ).map { it.label }
    assertEquals(listOf("LeftPanel", "RightPanel", "BottomPanel"), ltrOrder)

    val rtlOrder = com.example.data.parser.ReaderTtsTextExtractor.sortBlocksForReading(
      items = blocks,
      topOf = { it.top },
      bottomOf = { it.bottom },
      leftOf = { it.left },
      rightOf = { it.right },
      isRtl = true
    ).map { it.label }
    assertEquals(listOf("RightPanel", "LeftPanel", "BottomPanel"), rtlOrder)

    val cleaned = com.example.data.parser.ReaderTtsTextExtractor.normalizeText("astrono-\nmical   data\r\n\r\n\r\npage two")
    assertEquals("astronomical data\n\npage two", cleaned)
  }

  @Test
  fun `test ReaderTtsTextExtractor resolves speakable text for EPUB PDF CBZ and CBR without raw tokens`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. EPUB cleans illustration markers
    val epubBook = com.example.data.model.Book(
      id = "b_epub",
      title = "Sample EPUB",
      author = "Author",
      format = BookFormat.EPUB,
      fileUri = ""
    )
    val parsedEpub = com.example.data.model.ParsedBook(
      title = "Sample EPUB",
      author = "Author",
      format = BookFormat.EPUB,
      totalPages = 1,
      chapters = emptyList(),
      pages = listOf("[Illustration Page: Star Map]\n\nThe vessel crossed the nebula.")
    )
    val epubSpoken = com.example.data.parser.ReaderTtsTextExtractor.resolvePageTextForTts(
      context = context,
      book = epubBook,
      parsedBook = parsedEpub,
      pageNumber = 1
    )
    assertTrue(epubSpoken.contains("Illustration: Star Map."))
    assertTrue(epubSpoken.contains("The vessel crossed the nebula."))

    // 2. CBZ never returns raw CBZ_IMAGE token
    val cbzFile = java.io.File.createTempFile("tts_cbz_test", ".cbz")
    val pdfFile = java.io.File.createTempFile("tts_pdf_test", ".pdf")
    try {
      val pngBytes = android.util.Base64.decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
        android.util.Base64.DEFAULT
      )
      java.util.zip.ZipOutputStream(java.io.FileOutputStream(cbzFile)).use { zos ->
        zos.putNextEntry(java.util.zip.ZipEntry("page_01.png"))
        zos.write(pngBytes)
        zos.closeEntry()
      }
      val cbzBook = com.example.data.model.Book(
        id = "b_cbz",
        title = "Sample CBZ",
        author = "Artist",
        format = BookFormat.CBZ,
        fileUri = cbzFile.absolutePath
      )
      val parsedCbz = com.example.data.model.ParsedBook(
        title = "Sample CBZ",
        author = "Artist",
        format = BookFormat.CBZ,
        totalPages = 1,
        chapters = emptyList(),
        pages = listOf("CBZ_IMAGE:page_01.png")
      )
      val cbzSpoken = com.example.data.parser.ReaderTtsTextExtractor.resolvePageTextForTts(
        context = context,
        book = cbzBook,
        parsedBook = parsedCbz,
        pageNumber = 1,
        isRtlManga = false
      )
      assertTrue("CBZ TTS must not leak raw CBZ_IMAGE token", !cbzSpoken.contains("CBZ_IMAGE"))
      assertTrue(cbzSpoken.isNotBlank())

      // 3. CBR RAR info text preserved for speech
      val cbrBook = com.example.data.model.Book(
        id = "b_cbr",
        title = "Sample CBR",
        author = "Artist",
        format = BookFormat.CBR,
        fileUri = "/nonexistent/issue1.cbr"
      )
      val parsedCbr = com.example.data.model.ParsedBook(
        title = "Sample CBR",
        author = "Artist",
        format = BookFormat.CBR,
        totalPages = 1,
        chapters = emptyList(),
        pages = listOf("Comic archive ready for page viewing.")
      )
      val cbrSpoken = com.example.data.parser.ReaderTtsTextExtractor.resolvePageTextForTts(
        context = context,
        book = cbrBook,
        parsedBook = parsedCbr,
        pageNumber = 1
      )
      assertEquals("Comic archive ready for page viewing.", cbrSpoken)

      // 4. PDF with embedded text created via PDFBox reads real page text (and never emits PDF_PAGE_1)
      com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(context)
      com.tom_roush.pdfbox.pdmodel.PDDocument().use { doc ->
        val page = com.tom_roush.pdfbox.pdmodel.PDPage()
        doc.addPage(page)
        com.tom_roush.pdfbox.pdmodel.PDPageContentStream(doc, page).use { stream ->
          stream.beginText()
          stream.setFont(com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA, 12f)
          stream.newLineAtOffset(50f, 700f)
          stream.showText("Chapter One: The Signal Beyond Orion.")
          stream.endText()
        }
        doc.save(pdfFile)
      }
      val pdfBook = com.example.data.model.Book(
        id = "b_pdf",
        title = "Orion Manual",
        author = "Researcher",
        format = BookFormat.PDF,
        fileUri = pdfFile.absolutePath
      )
      val parsedPdf = com.example.data.model.ParsedBook(
        title = "Orion Manual",
        author = "Researcher",
        format = BookFormat.PDF,
        totalPages = 1,
        chapters = emptyList(),
        pages = listOf("PDF_PAGE_1")
      )
      val pdfSpoken = com.example.data.parser.ReaderTtsTextExtractor.resolvePageTextForTts(
        context = context,
        book = pdfBook,
        parsedBook = parsedPdf,
        pageNumber = 1
      )
      assertTrue("PDF TTS must not read PDF_PAGE_1 token", !pdfSpoken.contains("PDF_PAGE_"))
      assertTrue("Expected extracted PDF text in: $pdfSpoken", pdfSpoken.contains("The Signal Beyond Orion"))
    } finally {
      cbzFile.delete()
      pdfFile.delete()
    }
  }

  @Test
  fun `test BookRepository persists tts autoScrollSync setting and speech rate adjustments`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.repository.BookRepository(context)

    assertTrue("autoScrollSync should default to true", repo.ttsSettings.value.autoScrollSync)

    repo.updateTtsSettings(
      repo.ttsSettings.value.copy(
        speechRate = 1.75f,
        autoScrollSync = false
      )
    )

    val freshRepo = com.example.data.repository.BookRepository(context)
    assertEquals(1.75f, freshRepo.ttsSettings.value.speechRate, 0.01f)
    assertEquals(false, freshRepo.ttsSettings.value.autoScrollSync)
  }

  @Test
  fun `test high-contrast reading themes meet WCAG AAA contrast and OLED true black spec`() {
    val themes = listOf(
      com.example.data.model.ReaderThemeType.SEPIA,
      com.example.data.model.ReaderThemeType.SEPIA_DARK,
      com.example.data.model.ReaderThemeType.AMOLED,
      com.example.data.model.ReaderThemeType.SOLARIZED,
      com.example.data.model.ReaderThemeType.SOLARIZED_LIGHT,
      com.example.data.model.ReaderThemeType.HIGH_CONTRAST
    )
    themes.forEach { theme ->
      assertTrue(
        "Expected ${theme.displayName} contrast (${theme.contrastRatio}) >= 7.0:1 (AAA)",
        theme.contrastRatio >= 7.0f
      )
      assertEquals("AAA", theme.wcagGrade)
    }

    val oled = com.example.data.model.ReaderThemeType.AMOLED
    assertEquals("OLED True Black", oled.displayName)
    assertEquals(0xFF000000L, oled.backgroundColor)
    assertTrue(oled.isLowLight)

    assertTrue(com.example.data.model.ReaderThemeType.SEPIA_DARK.isLowLight)
    assertTrue(com.example.data.model.ReaderThemeType.SOLARIZED.isLowLight)
    assertEquals(false, com.example.data.model.ReaderThemeType.SEPIA.isLowLight)
    assertEquals(false, com.example.data.model.ReaderThemeType.SOLARIZED_LIGHT.isLowLight)
  }

  @Test
  fun `test BookRepository persists reading theme and PDF low-light filter setting`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.repository.BookRepository(context)

    repo.updateReaderSettings(
      repo.readerSettings.value.copy(
        theme = com.example.data.model.ReaderThemeType.SOLARIZED,
        visualComfort = repo.readerSettings.value.visualComfort.copy(invertPdfInLowLight = false)
      )
    )

    val freshRepo = com.example.data.repository.BookRepository(context)
    assertEquals(com.example.data.model.ReaderThemeType.SOLARIZED, freshRepo.readerSettings.value.theme)
    assertEquals(false, freshRepo.readerSettings.value.visualComfort.invertPdfInLowLight)

    freshRepo.updateReaderSettings(
      freshRepo.readerSettings.value.copy(
        theme = com.example.data.model.ReaderThemeType.AMOLED,
        visualComfort = freshRepo.readerSettings.value.visualComfort.copy(invertPdfInLowLight = true)
      )
    )

    val reloaded = com.example.data.repository.BookRepository(context)
    assertEquals(com.example.data.model.ReaderThemeType.AMOLED, reloaded.readerSettings.value.theme)
    assertTrue(reloaded.readerSettings.value.visualComfort.invertPdfInLowLight)
  }

  @Test
  fun `test VoiceCommandController parses OLED True Black Sepia Dark Solarized and High-Contrast commands`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val controller = com.example.data.voice.VoiceCommandController(context)

    assertEquals(
      com.example.data.voice.VoiceCommand.ToggleOledTrueBlackMode,
      controller.parseCommand("switch to OLED true black")
    )
    assertEquals(
      com.example.data.voice.VoiceCommand.ToggleSolarizedDarkMode,
      controller.parseCommand("enable solarized theme")
    )
    assertEquals(
      com.example.data.voice.VoiceCommand.ToggleSolarizedLightMode,
      controller.parseCommand("solarized light mode")
    )
    assertEquals(
      com.example.data.voice.VoiceCommand.ToggleSepiaDarkMode,
      controller.parseCommand("sepia dark mode")
    )
    assertEquals(
      com.example.data.voice.VoiceCommand.ToggleSepiaMode,
      controller.parseCommand("turn on sepia")
    )
    assertEquals(
      com.example.data.voice.VoiceCommand.ToggleHighContrastMode,
      controller.parseCommand("high contrast mode")
    )
  }
}
