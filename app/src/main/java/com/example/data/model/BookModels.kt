package com.example.data.model

import java.util.UUID

enum class BookFormat(
  val extension: String,
  val displayName: String,
  val category: String,
  val badgeColor: Long
) {
  // Standard Text
  EPUB("epub", "EPUB 3", "E-Book", 0xFF3B82F6),
  PDF("pdf", "PDF", "Document", 0xFFEF4444),
  TXT("txt", "TXT", "Text", 0xFFF59E0B),
  HTML("html", "HTML", "Web", 0xFF10B981),
  MHT("mht", "MHT / MHTML", "Web Archive", 0xFF14B8A6),
  MD("md", "Markdown", "Text", 0xFF06B6D4),

  // Kindle & E-Book
  MOBI("mobi", "Kindle MOBI", "E-Book", 0xFFF97316),
  AZW3("azw3", "Kindle AZW3", "E-Book", 0xFFEA580C),
  PRC("prc", "Mobipocket PRC", "E-Book", 0xFFC2410C),
  FB2("fb2", "FictionBook FB2", "E-Book", 0xFF84CC16),
  DJVU("djvu", "DjVu Document", "Document", 0xFF6366F1),
  CHM("chm", "Compiled HTML", "Help Book", 0xFF8B5CF6),
  UMD("umd", "UMD Mobile Book", "E-Book", 0xFFA855F7),

  // Office Documents
  DOCX("docx", "Word DOCX", "Office", 0xFF2563EB),
  DOC("doc", "Word DOC", "Office", 0xFF1D4ED8),
  ODT("odt", "OpenDocument ODT", "Office", 0xFF0284C7),
  RTF("rtf", "Rich Text RTF", "Office", 0xFF475569),

  // Comics & Graphic Novels
  CBZ("cbz", "Comic CBZ", "Comics", 0xFFEC4899),
  CBR("cbr", "Comic CBR", "Comics", 0xFFDB2777),
  WEBP("webp", "WebP Images", "Comics", 0xFFF43F5E),

  // Audiobooks & Media
  AUDIOBOOK("m4b", "Audiobook", "Audio", 0xFFEAB308),

  // Archives
  ZIP("zip", "ZIP Archive", "Archive", 0xFF64748B),
  RAR("rar", "RAR Archive", "Archive", 0xFF475569);

  companion object {
    fun fromFileName(name: String): BookFormat {
      val lower = name.lowercase().substringBefore('?').substringBefore('#').trim()
      return when {
        lower.endsWith(".epub") || lower.endsWith(".epub.images") ||
          lower.endsWith(".epub3.images") || lower.endsWith(".epub.noimages") -> EPUB
        lower.endsWith(".pdf") -> PDF
        lower.endsWith(".mobi") -> MOBI
        lower.endsWith(".azw3") -> AZW3
        lower.endsWith(".prc") -> PRC
        lower.endsWith(".fb2") || lower.endsWith(".fb2.zip") -> FB2
        lower.endsWith(".djvu") -> DJVU
        lower.endsWith(".chm") -> CHM
        lower.endsWith(".umd") -> UMD
        lower.endsWith(".docx") -> DOCX
        lower.endsWith(".doc") -> DOC
        lower.endsWith(".odt") -> ODT
        lower.endsWith(".rtf") -> RTF
        lower.endsWith(".cbz") -> CBZ
        lower.endsWith(".cbr") -> CBR
        lower.endsWith(".webp") -> WEBP
        lower.endsWith(".html") || lower.endsWith(".htm") -> HTML
        lower.endsWith(".mht") || lower.endsWith(".mhtml") -> MHT
        lower.endsWith(".md") -> MD
        lower.endsWith(".m4b") || lower.endsWith(".mp3") || lower.endsWith(".aac") -> AUDIOBOOK
        lower.endsWith(".zip") -> ZIP
        lower.endsWith(".rar") -> RAR
        else -> TXT
      }
    }

    fun isSupported(name: String): Boolean {
      val lower = name.lowercase().substringBefore('?').substringBefore('#').trim()
      return values().any { lower.endsWith(".${it.extension}") } ||
          lower.endsWith(".epub.images") ||
          lower.endsWith(".epub3.images") ||
          lower.endsWith(".epub.noimages") ||
          lower.endsWith(".fb2.zip") ||
          lower.endsWith(".mhtml") ||
          lower.endsWith(".htm") ||
          lower.endsWith(".mp3") ||
          lower.endsWith(".aac")
    }
  }
}

enum class BookSourceType(val displayName: String) {
  LOCAL("Local Storage"),
  USB("USB Drive"),
  SMB("SMB Network Share"),
  KODI("Kodi Media Center"),
  KVIEWER("K-Viewer Provider"),
  OPDS("Calibre / OPDS Server"),
  GUTENBERG("Project Gutenberg"),
  URL("Web Download"),
  WEBSITE("Website Source")
}

data class WebsiteSourceConfig(
  val id: String = java.util.UUID.randomUUID().toString(),
  val name: String,
  val url: String,
  val category: String = "E-Books",
  val description: String = "",
  val iconUrl: String? = null,
  val isBuiltIn: Boolean = false,
  val lastVisited: Long = 0L
)

data class WebScrapedEbook(
  val title: String,
  val url: String,
  val format: BookFormat,
  val fileSizeText: String = ""
)

data class WebArticleContent(
  val title: String,
  val author: String = "Web Article",
  val sourceUrl: String,
  val siteName: String,
  val textContent: String,
  val htmlContent: String,
  val discoveredEbooks: List<WebScrapedEbook> = emptyList(),
  val discoveredArticleLinks: List<Pair<String, String>> = emptyList()
)

data class Book(
  val id: String = UUID.randomUUID().toString(),
  val title: String,
  val author: String = "Unknown Author",
  val format: BookFormat = BookFormat.EPUB,
  val fileUri: String,
  val fileSize: Long = 0L,
  val coverColorHex: String = "#1E293B",
  val currentPage: Int = 1,
  val totalPages: Int = 1,
  val progress: Float = 0f,
  val lastReadTimestamp: Long = System.currentTimeMillis(),
  val source: BookSourceType = BookSourceType.LOCAL,
  val sourceDetails: String = "",
  val synopsis: String = "",
  val series: String = "",
  val seriesIndex: Int = 0,
  val language: String = "en",
  val collectionIds: List<String> = emptyList(),
  val genres: List<String> = emptyList(),
  val isAudiobook: Boolean = false,
  val hasDrmProtection: Boolean = false,
  val isLcpProtected: Boolean = false
)

enum class HighlightColor(val displayName: String, val hexColor: Long) {
  YELLOW("Yellow", 0xFFFACC15),
  GREEN("Mint Green", 0xFF4ADE80),
  BLUE("Sky Blue", 0xFF60A5FA),
  PINK("Rose Pink", 0xFFF472B6),
  ORANGE("Warm Amber", 0xFFFB923C)
}

data class Highlight(
  val id: String = UUID.randomUUID().toString(),
  val bookId: String,
  val bookTitle: String,
  val page: Int,
  val textSnippet: String,
  val note: String = "",
  val color: HighlightColor = HighlightColor.YELLOW,
  val timestamp: Long = System.currentTimeMillis(),
  val chapterTitle: String = ""
)

data class InkAnnotation(
  val id: String = UUID.randomUUID().toString(),
  val bookId: String,
  val page: Int,
  val strokeData: String = "", // serialized path points
  val strokeColorHex: String = "#F59E0B",
  val timestamp: Long = System.currentTimeMillis()
)

data class Bookmark(
  val id: String = UUID.randomUUID().toString(),
  val bookId: String,
  val page: Int,
  val title: String,
  val previewSnippet: String,
  val note: String = "",
  val timestamp: Long = System.currentTimeMillis()
)

data class CustomCollection(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val description: String = "",
  val iconName: String = "Bookmark",
  val colorHex: String = "#F59E0B",
  val bookIds: List<String> = emptyList()
)

data class Chapter(
  val id: String,
  val title: String,
  val startPage: Int,
  val content: String = ""
)

data class Footnote(
  val id: String,
  val number: Int,
  val title: String,
  val body: String
)

data class ParsedBook(
  val title: String,
  val author: String,
  val format: BookFormat,
  val totalPages: Int,
  val chapters: List<Chapter>,
  val pages: List<String>,
  val footnotes: List<Footnote> = emptyList(),
  val isDualPageCapable: Boolean = true,
  val pageImages: Map<Int, List<String>> = emptyMap(),
  val coverImagePath: String? = null
)

data class SmbShareConfig(
  val id: String = UUID.randomUUID().toString(),
  val name: String = "Home NAS",
  val host: String = "192.168.0.236",
  val shareName: String = "sambashare",
  val port: Int = 445,
  val username: String = "",
  val password: String = "",
  val domain: String = "WORKGROUP",
  val lastConnected: Long = 0L,
  val isVerified: Boolean = false
)

data class SmbFileItem(
  val name: String,
  val path: String,
  val isDirectory: Boolean,
  val size: Long = 0L,
  val lastModified: Long = 0L,
  val format: BookFormat? = null
)

data class OpdsFeed(
  val id: String = UUID.randomUUID().toString(),
  val name: String = "Calibre Server",
  val url: String = "http://192.168.0.200:8080/opds",
  val username: String = "",
  val password: String = "",
  val lastSynced: Long = 0L
)

data class OpdsBookEntry(
  val id: String,
  val title: String,
  val author: String,
  val summary: String,
  val coverUrl: String? = null,
  val downloadUrl: String? = null,
  val format: BookFormat = BookFormat.EPUB
)

data class KodiServerConfig(
  val id: String = UUID.randomUUID().toString(),
  val name: String = "Living Room Kodi",
  val host: String = "192.168.0.100",
  val port: Int = 8080,
  val username: String = "kodi",
  val password: String = "",
  val kodiVersion: String = "",
  val hasKodicsMax: Boolean = false,
  val hasKViewer: Boolean = false,
  val isVerified: Boolean = false,
  val lastConnected: Long = 0L
)

data class KodiAddonInfo(
  val addonId: String,
  val name: String,
  val version: String = "",
  val type: String = "",
  val summary: String = "",
  val enabled: Boolean = true,
  val thumbnailUrl: String? = null
)

data class KodiFileItem(
  val label: String,
  val file: String,
  val fileType: String = "file", // "directory" or "file"
  val mimeType: String = "",
  val size: Long = 0L,
  val thumbnailUrl: String? = null
) {
  val isDirectory: Boolean get() = fileType == "directory"
}

data class KViewerProviderConfig(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val language: String = "en",
  val baseUrl: String,
  val popularUrl: String = "",
  val searchUrlTemplate: String = "", // uses {query}
  val responseType: String = "HTML", // "HTML" or "JSON_ARCHIVE_ORG"
  val itemSelector: String = "a",
  val titleSelector: String = "",
  val linkSelector: String = "",
  val coverSelector: String = "img",
  val chapterSelector: String = "a",
  val pageImageSelector: String = "img",
  val isBuiltIn: Boolean = false
)

data class KViewerSeriesItem(
  val id: String,
  val title: String,
  val url: String,
  val coverUrl: String? = null,
  val subtitle: String = "",
  val providerId: String
)

data class KViewerChapterItem(
  val id: String,
  val title: String,
  val url: String,
  val seriesTitle: String,
  val providerId: String
)

enum class ReaderThemeType(
  val displayName: String,
  val backgroundColor: Long,
  val textColor: Long,
  val secondaryTextColor: Long,
  val accentColor: Long,
  val surfaceColor: Long,
  val isLowLight: Boolean,
  val badgeLabel: String,
  val description: String
) {
  LIGHT(
    displayName = "Light",
    backgroundColor = 0xFFFAF8F5,
    textColor = 0xFF18181B,
    secondaryTextColor = 0xFF52525B,
    accentColor = 0xFFD97706,
    surfaceColor = 0xFFEFECE6,
    isLowLight = false,
    badgeLabel = "Daylight",
    description = "Crisp daylight reading"
  ),
  DARK(
    displayName = "Dark Slate",
    backgroundColor = 0xFF0F172A,
    textColor = 0xFFF1F5F9,
    secondaryTextColor = 0xFF94A3B8,
    accentColor = 0xFFF59E0B,
    surfaceColor = 0xFF162033,
    isLowLight = true,
    badgeLabel = "Low-Light",
    description = "Soft midnight slate for TV"
  ),
  AMOLED(
    displayName = "OLED True Black",
    backgroundColor = 0xFF000000,
    textColor = 0xFFF1F5F9,
    secondaryTextColor = 0xFF94A3B8,
    accentColor = 0xFFF59E0B,
    surfaceColor = 0xFF0A0A0A,
    isLowLight = true,
    badgeLabel = "OLED",
    description = "Pure black, zero pixel glow"
  ),
  SEPIA(
    displayName = "Sepia",
    backgroundColor = 0xFFF4ECD8,
    textColor = 0xFF2E2113,
    secondaryTextColor = 0xFF6B5642,
    accentColor = 0xFFB45309,
    surfaceColor = 0xFFE9DFC6,
    isLowLight = false,
    badgeLabel = "Classic",
    description = "Warm high-contrast paper"
  ),
  SEPIA_DARK(
    displayName = "Sepia Dark",
    backgroundColor = 0xFF1C1610,
    textColor = 0xFFE8D8BE,
    secondaryTextColor = 0xFFB8A386,
    accentColor = 0xFFF59E0B,
    surfaceColor = 0xFF261E16,
    isLowLight = true,
    badgeLabel = "Low-Light",
    description = "Warm amber-free night page"
  ),
  SOLARIZED(
    displayName = "Solarized Dark",
    backgroundColor = 0xFF002B36,
    textColor = 0xFFCAD5D5,
    secondaryTextColor = 0xFF839496,
    accentColor = 0xFF2AA198,
    surfaceColor = 0xFF073642,
    isLowLight = true,
    badgeLabel = "Low-Light",
    description = "High-contrast teal & slate"
  ),
  SOLARIZED_LIGHT(
    displayName = "Solarized Light",
    backgroundColor = 0xFFFDF6E3,
    textColor = 0xFF073642,
    secondaryTextColor = 0xFF586E75,
    accentColor = 0xFF268BD2,
    surfaceColor = 0xFFEEE8D5,
    isLowLight = false,
    badgeLabel = "Daylight",
    description = "Balanced warm eye-care"
  ),
  HIGH_CONTRAST(
    displayName = "High-Contrast",
    backgroundColor = 0xFF000000,
    textColor = 0xFFFFFF00,
    secondaryTextColor = 0xFFFACC15,
    accentColor = 0xFFF59E0B,
    surfaceColor = 0xFF0D0D0D,
    isLowLight = true,
    badgeLabel = "Max",
    description = "Vivid yellow on pure black"
  ),
  WARM_PAPER(
    displayName = "Warm Paper",
    backgroundColor = 0xFFFFFDF5,
    textColor = 0xFF221F1A,
    secondaryTextColor = 0xFF635D53,
    accentColor = 0xFFD97706,
    surfaceColor = 0xFFF3F0E4,
    isLowLight = false,
    badgeLabel = "Classic",
    description = "Soft ivory matte finish"
  ),
  CONSOLE(
    displayName = "Console",
    backgroundColor = 0xFF060B08,
    textColor = 0xFF4ADE80,
    secondaryTextColor = 0xFF22C55E,
    accentColor = 0xFF10B981,
    surfaceColor = 0xFF0D1712,
    isLowLight = true,
    badgeLabel = "Low-Light",
    description = "Crisp green on obsidian"
  ),
  ASTIGMA(
    displayName = "Astigma Green",
    backgroundColor = 0xFF141B16,
    textColor = 0xFFD6E2D6,
    secondaryTextColor = 0xFF8C9E8E,
    accentColor = 0xFF84CC16,
    surfaceColor = 0xFF1D2620,
    isLowLight = true,
    badgeLabel = "Low-Light",
    description = "Anti-halation forest tint"
  );

  val contrastRatio: Float
    get() = computeContrastRatio(textColor, backgroundColor)

  val wcagGrade: String
    get() = when {
      contrastRatio >= 7.0f -> "AAA"
      contrastRatio >= 4.5f -> "AA"
      else -> "STD"
    }

  fun formattedContrast(): String = String.format(java.util.Locale.US, "%.1f:1", contrastRatio)

  companion object {
    private fun channelLuminance(channel: Int): Double {
      val c = channel / 255.0
      return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }

    fun relativeLuminance(argb: Long): Double {
      val r = ((argb shr 16) and 0xFF).toInt()
      val g = ((argb shr 8) and 0xFF).toInt()
      val b = (argb and 0xFF).toInt()
      return 0.2126 * channelLuminance(r) + 0.7152 * channelLuminance(g) + 0.0722 * channelLuminance(b)
    }

    fun computeContrastRatio(foregroundArgb: Long, backgroundArgb: Long): Float {
      val l1 = relativeLuminance(foregroundArgb)
      val l2 = relativeLuminance(backgroundArgb)
      val lighter = maxOf(l1, l2)
      val darker = minOf(l1, l2)
      return ((lighter + 0.05) / (darker + 0.05)).toFloat()
    }
  }
}

enum class PageFlipAnimation(val displayName: String) {
  SLIDE("Smooth Slide"),
  CURL("Realistic Page Curl"),
  FADE("Soft Cross-Fade"),
  ROLLING_BLIND("Rolling Blind"),
  INSTANT("Instant Flip (Fastest)")
}

enum class ReadingRulerStyle(val displayName: String) {
  OFF("Disabled"),
  BAR("Underline Focus Bar"),
  WINDOW("Reading Aperture Window"),
  TINTED("Tinted Background Focus")
}

enum class AutoScrollMode(val displayName: String) {
  OFF("Manual Turning"),
  PIXEL("Continuous Pixel Glide"),
  LINE("Line-by-Line Teleprompter"),
  PAGE("Automatic Page Timer")
}

data class VisualComfortSettings(
  val blueLightFilterPercent: Int = 0, // 0 to 95%
  val rulerStyle: ReadingRulerStyle = ReadingRulerStyle.OFF,
  val rulerHeightDp: Int = 48,
  val fadingTextEdges: Boolean = false,
  val screenBrightness: Float = 0.85f, // 0.1 to 1.0
  val invertPdfInLowLight: Boolean = true
)

enum class ComicReadingDirection(val displayName: String) {
  LTR("Left-to-Right (Comics)"),
  RTL("Right-to-Left (Manga)")
}

enum class ComicFitMode(val displayName: String) {
  FIT_PAGE("Fit Page"),
  FIT_WIDTH("Webtoon / Fit Width"),
  ORIGINAL("Original Size")
}

data class ReaderSettings(
  val theme: ReaderThemeType = ReaderThemeType.DARK,
  val fontSizeSp: Int = 22,
  val fontScale: Float = 1.0f,
  val isBold: Boolean = false,
  val isItalic: Boolean = false,
  val lineSpacingMultiplier: Float = 1.4f,
  val horizontalMarginDp: Int = 32,
  val paragraphIndentDp: Int = 16,
  val isJustified: Boolean = true,
  val hyphenation: Boolean = true,
  val continuousScroll: Boolean = false,
  val dualPageLandscape: Boolean = true,
  val focusMode: Boolean = false,
  val isBionicReadingEnabled: Boolean = false,
  val keepScreenOn: Boolean = true,
  val gestureDoubleTapFullscreen: Boolean = true,
  val gesturePinchToZoom: Boolean = true,
  val comicDirection: ComicReadingDirection = ComicReadingDirection.LTR,
  val comicFitMode: ComicFitMode = ComicFitMode.FIT_PAGE,
  val comicRollingCacheRadius: Int = 2,
  val fontFamily: String = "Serif",
  val customFontPath: String? = null,
  val flipAnimation: PageFlipAnimation = PageFlipAnimation.SLIDE,
  val animationDurationMs: Int = 240,
  val volumeKeyFlipping: Boolean = true,
  val tiltToTurn: Boolean = false,
  val autoScrollMode: AutoScrollMode = AutoScrollMode.OFF,
  val autoScrollSpeed: Float = 1.0f,
  val visualComfort: VisualComfortSettings = VisualComfortSettings()
)

data class TtsSettings(
  val speechRate: Float = 1.0f,
  val speechPitch: Float = 1.0f,
  val volumeBoost: Float = 1.0f,
  val language: String = "en",
  val voiceName: String = "",
  val offlineOnly: Boolean = false,
  val backgroundAudioEnabled: Boolean = true,
  val shakeToSpeak: Boolean = false,
  val autoScrollSync: Boolean = true
)

data class ReadingStatsData(
  val totalReadingTimeMinutes: Long = 185L,
  val booksCompletedCount: Int = 4,
  val currentStreakDays: Int = 7,
  val averagePagesPerSession: Float = 28.5f,
  val totalPagesRead: Int = 642,
  val dailyMinutes: Map<String, Int> = mapOf(
    "Mon" to 35,
    "Tue" to 42,
    "Wed" to 25,
    "Thu" to 55,
    "Fri" to 48,
    "Sat" to 70,
    "Sun" to 60
  ),
  val formatBreakdown: Map<String, Int> = mapOf(
    "EPUB" to 60,
    "PDF" to 25,
    "TXT" to 10,
    "CBZ" to 5
  )
)

data class DictionaryEntry(
  val word: String,
  val phonetic: String = "",
  val partOfSpeech: String = "noun",
  val definition: String,
  val example: String? = null
)

data class VoiceOptionInfo(
  val name: String,
  val displayName: String,
  val locale: String,
  val isNetworkRequired: Boolean = false,
  val quality: String = "Normal"
)

data class StorageVolumeInfo(
  val id: String,
  val name: String,
  val path: String,
  val isRemovable: Boolean,
  val totalSpaceBytes: Long = 0L,
  val freeSpaceBytes: Long = 0L
)

data class SecuritySettings(
  val isPinProtected: Boolean = false,
  val pinCode: String = "",
  val useBiometrics: Boolean = false
)

data class ReadingPosition(
  val bookId: String,
  val filePath: String,
  val lastPage: Int,
  val totalPages: Int,
  val progressPercentage: Float,
  val lastReadTimestamp: Long = System.currentTimeMillis(),
  val isFinished: Boolean = false
)

enum class AppThemeModeOption(val displayName: String) {
  SYSTEM("System Auto"),
  LIGHT("Light"),
  DARK("Dark")
}

data class AppGeneralSettings(
  val themeMode: AppThemeModeOption = AppThemeModeOption.DARK,
  val useDynamicColor: Boolean = false,
  val isOfflineMode: Boolean = false,
  val showProgressPercentage: Boolean = true,
  val batterySaverMode: Boolean = false,
  val autoBatterySaverOnLowPower: Boolean = true
)

