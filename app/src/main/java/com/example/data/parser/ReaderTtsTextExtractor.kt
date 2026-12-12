package com.example.data.parser

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.example.data.model.Book
import com.example.data.model.BookFormat
import com.example.data.model.Chapter
import com.example.data.model.ParsedBook
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/**
 * Unified on-device TTS text extraction across EPUB, PDF (embedded text + scanned OCR),
 * and CBR/CBZ comic archives (panel & speech-bubble OCR ordered LTR or RTL).
 */
object ReaderTtsTextExtractor {
  private const val TAG = "TVReader_TtsExtract"
  private const val MAX_CACHE_ENTRIES = 120

  @Volatile
  private var pdfBoxInitialized = false

  private val extractedPageCache = ConcurrentHashMap<String, String>()

  private fun ensurePdfBoxInitialized(context: Context) {
    if (!pdfBoxInitialized) {
      synchronized(this) {
        if (!pdfBoxInitialized) {
          runCatching {
            PDFBoxResourceLoader.init(context.applicationContext)
            pdfBoxInitialized = true
          }.onFailure { e ->
            Log.w(TAG, "PDFBoxResourceLoader init skipped: ${e.message}")
          }
        }
      }
    }
  }

  fun clearCacheForFile(filePath: String) {
    val prefix = "$filePath|"
    extractedPageCache.keys.filter { it.startsWith(prefix) }.forEach { extractedPageCache.remove(it) }
  }

  private fun putCache(key: String, value: String) {
    if (extractedPageCache.size >= MAX_CACHE_ENTRIES) {
      extractedPageCache.keys.take(24).forEach { extractedPageCache.remove(it) }
    }
    extractedPageCache[key] = value
  }

  suspend fun resolvePageTextForTts(
    context: Context,
    book: Book,
    parsedBook: ParsedBook,
    pageNumber: Int,
    isRtlManga: Boolean = false
  ): String = withContext(Dispatchers.IO) {
    val total = parsedBook.totalPages.coerceAtLeast(1)
    val safePage = pageNumber.coerceIn(1, total)

    when (book.format) {
      BookFormat.PDF -> {
        val cacheKey = "${book.fileUri}|pdf|$safePage"
        extractedPageCache[cacheKey]?.let { return@withContext it }

        val file = File(book.fileUri)
        val extracted = extractPdfPageText(context, file, safePage)
        val spoken = extracted.ifBlank {
          "Page $safePage of $total. No readable text detected on this PDF page."
        }
        putCache(cacheKey, spoken)
        spoken
      }

      BookFormat.CBZ, BookFormat.CBR, BookFormat.WEBP -> {
        val dirKey = if (isRtlManga) "rtl" else "ltr"
        val cacheKey = "${book.fileUri}|comic|$dirKey|$safePage"
        extractedPageCache[cacheKey]?.let { return@withContext it }

        val rawToken = parsedBook.pages.getOrNull(safePage - 1).orEmpty()
        // RAR-backed CBR info pages contain plain descriptive text rather than CBZ_IMAGE tokens
        if (rawToken.isNotBlank() &&
          !rawToken.startsWith("CBZ_IMAGE:") &&
          !rawToken.startsWith("KVIEWER_IMAGE:") &&
          !rawToken.startsWith("PDF_PAGE_")
        ) {
          val cleaned = normalizeText(rawToken)
          putCache(cacheKey, cleaned)
          return@withContext cleaned
        }

        val comicFile = File(book.fileUri)
        val imagePath = parsedBook.pageImages[safePage]?.firstOrNull()
          ?: rawToken.takeIf { it.startsWith("CBZ_IMAGE:") }?.removePrefix("CBZ_IMAGE:")?.let { entryName ->
            EbookParser.extractSingleComicPage(context, comicFile, entryName, safePage - 1)
          }
          ?: rawToken.takeIf { it.startsWith("KVIEWER_IMAGE:") }?.removePrefix("KVIEWER_IMAGE:")

        val ocrText = if (!imagePath.isNullOrBlank() && !imagePath.startsWith("http")) {
          val imgFile = File(imagePath)
          if (imgFile.exists()) {
            recognizeComicImageText(context, imgFile, isRtlManga)
          } else ""
        } else ""

        val spoken = ocrText.ifBlank {
          "Page $safePage of $total. Visual comic panel with no dialogue text."
        }
        putCache(cacheKey, spoken)
        spoken
      }

      else -> {
        val raw = parsedBook.pages.getOrNull(safePage - 1).orEmpty()
        val cleaned = normalizeText(
          raw.replace(Regex("\\[Illustration Page:\\s*(.*?)]")) { match ->
            "Illustration: ${match.groupValues[1]}."
          }
        )
        cleaned.ifBlank { "Page $safePage of $total." }
      }
    }
  }

  /**
   * Extracts embedded selectable text from a PDF page using PDFBox; if the page is a scanned
   * image without an embedded text layer, falls back to rendering a bitmap and running ML Kit OCR.
   */
  suspend fun extractPdfPageText(
    context: Context,
    file: File,
    pageNumber1Based: Int
  ): String = withContext(Dispatchers.IO) {
    if (!file.exists() || file.length() == 0L) return@withContext ""
    ensurePdfBoxInitialized(context)

    val embeddedText = runCatching {
      PDDocument.load(file).use { doc ->
        val total = doc.numberOfPages
        if (pageNumber1Based in 1..total) {
          val stripper = PDFTextStripper().apply {
            startPage = pageNumber1Based
            endPage = pageNumber1Based
            sortByPosition = true
          }
          normalizeText(stripper.getText(doc))
        } else ""
      }
    }.getOrElse { e ->
      Log.w(TAG, "PDFBox text extraction failed for page $pageNumber1Based: ${e.message}")
      ""
    }

    if (embeddedText.length >= 8) {
      return@withContext embeddedText
    }

    // Fallback for scanned/image-only PDFs: render with PdfRenderer and recognize with on-device ML Kit OCR
    val bitmap = runCatching {
      EbookParser.renderPdfPage(file, pageNumber1Based - 1)
    }.getOrNull() ?: return@withContext embeddedText

    try {
      val ocrText = recognizeBitmapText(bitmap, isRtlManga = false)
      ocrText.ifBlank { embeddedText }
    } finally {
      if (!bitmap.isRecycled) {
        bitmap.recycle()
      }
    }
  }

  /**
   * Extracts Table of Contents chapters from a PDF's document outline when available.
   */
  fun extractPdfOutlineChapters(context: Context, file: File): List<Chapter> {
    if (!file.exists() || file.length() == 0L) return emptyList()
    ensurePdfBoxInitialized(context)

    return runCatching {
      PDDocument.load(file).use { doc ->
        val outline = doc.documentCatalog?.documentOutline ?: return@use emptyList()
        val result = mutableListOf<Chapter>()
        var item = outline.firstChild
        var index = 1
        while (item != null && index <= 60) {
          val title = item.title?.trim().orEmpty()
          val dest = runCatching { item.destination }.getOrNull()
          val pageNum = if (dest is PDPageDestination) {
            val zeroBased = dest.retrievePageNumber()
            if (zeroBased >= 0) zeroBased + 1 else 1
          } else {
            val resolved = runCatching { item.findDestinationPage(doc) }.getOrNull()
            val idx = if (resolved != null) doc.pages.indexOf(resolved) else -1
            if (idx >= 0) idx + 1 else 1
          }
          if (title.isNotBlank()) {
            result.add(Chapter(id = "pdf_toc_$index", title = title, startPage = pageNum))
            index++
          }
          item = item.nextSibling
        }
        result
      }
    }.getOrDefault(emptyList())
  }

  private suspend fun recognizeComicImageText(
    context: Context,
    imageFile: File,
    isRtlManga: Boolean
  ): String {
    val inputImage = runCatching {
      InputImage.fromFilePath(context.applicationContext, Uri.fromFile(imageFile))
    }.getOrNull() ?: return ""

    return runTextRecognition(inputImage, isRtlManga)
  }

  private suspend fun recognizeBitmapText(
    bitmap: Bitmap,
    isRtlManga: Boolean
  ): String {
    val inputImage = runCatching {
      InputImage.fromBitmap(bitmap, 0)
    }.getOrNull() ?: return ""

    return runTextRecognition(inputImage, isRtlManga)
  }

  private suspend fun runTextRecognition(
    inputImage: InputImage,
    isRtlManga: Boolean
  ): String {
    return withTimeoutOrNull(4500L) {
      runCatching {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
          val visionText = recognizer.process(inputImage).awaitResult()
          formatComicOrderedBlocks(visionText, isRtlManga)
        } finally {
          runCatching { recognizer.close() }
        }
      }.getOrDefault("")
    } ?: ""
  }

  /**
   * Orders recognized comic/document blocks into reading bands: top-to-bottom vertically,
   * and left-to-right (Western comics / PDF) or right-to-left (Manga) within horizontal bands.
   */
  internal fun formatComicOrderedBlocks(visionText: Text, isRtlManga: Boolean): String {
    val blocks = visionText.textBlocks.filter { it.text.isNotBlank() }
    if (blocks.isEmpty()) return normalizeText(visionText.text)

    val sorted = sortBlocksForReading(
      items = blocks,
      topOf = { it.boundingBox?.top ?: 0 },
      bottomOf = { it.boundingBox?.bottom ?: 0 },
      leftOf = { it.boundingBox?.left ?: 0 },
      rightOf = { it.boundingBox?.right ?: 0 },
      isRtl = isRtlManga
    )
    return normalizeText(sorted.joinToString("\n\n") { it.text })
  }

  internal fun <T> sortBlocksForReading(
    items: List<T>,
    topOf: (T) -> Int,
    bottomOf: (T) -> Int,
    leftOf: (T) -> Int,
    rightOf: (T) -> Int,
    isRtl: Boolean
  ): List<T> {
    if (items.size <= 1) return items
    val sortedByTop = items.sortedBy { topOf(it) }
    val bands = mutableListOf<MutableList<T>>()

    for (item in sortedByTop) {
      val itemTop = topOf(item)
      val itemHeight = (bottomOf(item) - itemTop).coerceAtLeast(20)
      val lastBand = bands.lastOrNull()
      if (lastBand == null) {
        bands.add(mutableListOf(item))
      } else {
        val bandAnchorTop = topOf(lastBand.first())
        val bandAnchorHeight = (bottomOf(lastBand.first()) - bandAnchorTop).coerceAtLeast(20)
        val bandTolerance = ((bandAnchorHeight + itemHeight) * 0.35f).toInt().coerceAtLeast(18)
        if (kotlin.math.abs(itemTop - bandAnchorTop) <= bandTolerance) {
          lastBand.add(item)
        } else {
          bands.add(mutableListOf(item))
        }
      }
    }

    return bands.flatMap { band ->
      if (isRtl) band.sortedByDescending { rightOf(it) }
      else band.sortedBy { leftOf(it) }
    }
  }

  fun normalizeText(raw: String): String {
    return raw
      .replace("\r\n", "\n")
      .replace(Regex("-\n([a-z])")) { it.groupValues[1] } // Re-join hyphenated PDF line breaks
      .replace(Regex("[ \\t]+"), " ")
      .replace(Regex("\n{3,}"), "\n\n")
      .lines()
      .joinToString("\n") { it.trim() }
      .trim()
  }

  private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
      if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
      if (cont.isActive) cont.resumeWith(Result.failure(exc))
    }
    addOnCanceledListener {
      if (cont.isActive) cont.cancel()
    }
  }
}
