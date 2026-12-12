package com.example.data.web

import android.content.Context
import com.example.data.model.Book
import com.example.data.model.BookFormat
import com.example.data.model.BookSourceType
import com.example.data.model.WebArticleContent
import com.example.data.model.WebScrapedEbook
import com.example.data.model.WebsiteSourceConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit

object WebsiteSourceManager {

  private val defaultHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .followRedirects(true)
    .followSslRedirects(true)
    .build()

  fun curatedWebsites(): List<WebsiteSourceConfig> {
    return listOf(
      WebsiteSourceConfig(
        id = "site_standard_ebooks",
        name = "Standard Ebooks",
        url = "https://standardebooks.org",
        category = "E-Books",
        description = "Free, carefully formatted, and beautifully typeset public domain e-books.",
        isBuiltIn = true
      ),
      WebsiteSourceConfig(
        id = "site_gutenberg",
        name = "Project Gutenberg",
        url = "https://www.gutenberg.org",
        category = "E-Books",
        description = "Over 70,000 free digital e-books in EPUB, Kindle, and plain text formats.",
        isBuiltIn = true
      ),
      WebsiteSourceConfig(
        id = "site_wikisource",
        name = "Wikisource Library",
        url = "https://en.wikisource.org",
        category = "Public Domain",
        description = "Online library of free-content source texts, historical documents, and literature.",
        isBuiltIn = true
      ),
      WebsiteSourceConfig(
        id = "site_planet_ebook",
        name = "Planet eBook",
        url = "https://www.planetebook.com",
        category = "E-Books",
        description = "Free classic literature masterpieces downloadable in clean multi-device formats.",
        isBuiltIn = true
      ),
      WebsiteSourceConfig(
        id = "site_royal_road",
        name = "Royal Road",
        url = "https://www.royalroad.com",
        category = "Web Serials",
        description = "Leading platform for serialized web novels, fantasy, sci-fi, and independent fiction.",
        isBuiltIn = true
      ),
      WebsiteSourceConfig(
        id = "site_feedbooks",
        name = "Feedbooks Classics",
        url = "https://www.feedbooks.com/publicdomain",
        category = "E-Books",
        description = "High quality public domain and classic books formatted for e-readers.",
        isBuiltIn = true
      ),
      WebsiteSourceConfig(
        id = "site_wikipedia_featured",
        name = "Wikipedia Essays & Articles",
        url = "https://en.wikipedia.org/wiki/Wikipedia:Featured_articles",
        category = "Articles & Essays",
        description = "Comprehensive, peer-reviewed longform knowledge articles and essays.",
        isBuiltIn = true
      )
    )
  }

  fun sanitizeUrl(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isBlank()) return ""
    return if (!trimmed.startsWith("http://", ignoreCase = true) &&
      !trimmed.startsWith("https://", ignoreCase = true)
    ) {
      "https://$trimmed"
    } else {
      trimmed
    }
  }

  suspend fun fetchAndExtractPage(
    rawUrl: String,
    client: OkHttpClient = defaultHttpClient
  ): Result<WebArticleContent> = withContext(Dispatchers.IO) {
    runCatching {
      val validUrl = sanitizeUrl(rawUrl)
      if (validUrl.isBlank()) {
        throw IllegalArgumentException("URL cannot be empty")
      }

      val request = Request.Builder()
        .url(validUrl)
        .header(
          "User-Agent",
          "Mozilla/5.0 (Linux; Android 14; TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
        )
        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        .build()

      val response = client.newCall(request).execute()
      if (!response.isSuccessful) {
        throw IllegalStateException("HTTP ${response.code}: ${response.message}")
      }

      val finalUrl = response.request.url.toString()
      val host = runCatching { URI(finalUrl).host }.getOrNull().orEmpty().removePrefix("www.")
      val contentType = response.header("Content-Type").orEmpty().lowercase()
      val responseBytes = response.body?.bytes() ?: ByteArray(0)
      val bodyString = String(responseBytes, Charsets.UTF_8)

      // Direct downloadable ebook check
      val directFormat = BookFormat.fromFileName(finalUrl)
      if (directFormat == BookFormat.EPUB || directFormat == BookFormat.PDF ||
        directFormat == BookFormat.CBZ || directFormat == BookFormat.CBR ||
        contentType.contains("application/epub") || contentType.contains("application/pdf")
      ) {
        val fileName = finalUrl.substringAfterLast('/').substringBefore('?').ifBlank { "downloaded_ebook" }
        return@runCatching WebArticleContent(
          title = fileName.replace('_', ' ').replace('-', ' '),
          author = host.ifBlank { "Direct Download" },
          sourceUrl = finalUrl,
          siteName = host.ifBlank { "Direct Web File" },
          textContent = "Direct downloadable book found at this address.\nFormat: ${directFormat.displayName}\nURL: $finalUrl",
          htmlContent = "<p>Direct downloadable file available.</p>",
          discoveredEbooks = listOf(
            WebScrapedEbook(
              title = fileName,
              url = finalUrl,
              format = directFormat,
              fileSizeText = if (responseBytes.isNotEmpty()) "${responseBytes.size / 1024} KB" else ""
            )
          )
        )
      }

      // Parse HTML with Jsoup
      val doc = Jsoup.parse(bodyString, finalUrl)

      // Metadata extraction
      val ogTitle = doc.select("meta[property=og:title]").attr("content").trim()
      val docTitle = doc.title().trim()
      val h1Title = doc.select("h1").firstOrNull()?.text()?.trim()
      val title = listOf(ogTitle, docTitle, h1Title)
        .firstOrNull { !it.isNullOrBlank() }
        ?.take(160)
        ?: "Web Article (${host.ifBlank { "Source" }})"

      val ogSiteName = doc.select("meta[property=og:site_name]").attr("content").trim()
      val siteName = ogSiteName.ifBlank { host.ifBlank { "Website" } }

      val author = doc.select("meta[name=author], meta[property=article:author], .author, .byline")
        .firstOrNull()?.let { elem ->
          val content = elem.attr("content").trim()
          if (content.isNotBlank()) content else elem.text().trim()
        }?.take(80)?.ifBlank { null } ?: siteName

      // Extract downloadable ebook links (.epub, .pdf, .cbz, .mobi, etc.)
      val discoveredEbooks = mutableListOf<WebScrapedEbook>()
      val seenUrls = mutableSetOf<String>()
      val links = doc.select("a[href]")

      for (link in links) {
        val absHref = link.absUrl("href").trim()
        if (absHref.isBlank() || !seenUrls.add(absHref)) continue

        val linkText = link.text().trim()
        val format = when {
          absHref.contains(".epub", ignoreCase = true) -> BookFormat.EPUB
          absHref.contains(".pdf", ignoreCase = true) -> BookFormat.PDF
          absHref.contains(".cbz", ignoreCase = true) -> BookFormat.CBZ
          absHref.contains(".cbr", ignoreCase = true) -> BookFormat.CBR
          absHref.contains(".mobi", ignoreCase = true) -> BookFormat.MOBI
          else -> null
        }

        if (format != null) {
          val ebookTitle = linkText.ifBlank {
            absHref.substringAfterLast('/').substringBefore('?')
          }.take(100)
          discoveredEbooks.add(
            WebScrapedEbook(
              title = ebookTitle,
              url = absHref,
              format = format,
              fileSizeText = link.attr("data-size").ifBlank { "" }
            )
          )
        }
      }

      // Discover chapter or article sub-links (especially for web serials)
      val discoveredArticleLinks = mutableListOf<Pair<String, String>>()
      val seenArticleUrls = mutableSetOf<String>()
      val articleLinkCandidates = doc.select(
        "a[rel=next], a.next-link, a.nav-next, .chapter-list a, .table-of-contents a, li.chapter-item a, a:matchesOwn((?i)(chapter|next|part)\\s*\\d*)"
      )
      for (candidate in articleLinkCandidates.take(30)) {
        val href = candidate.absUrl("href").trim()
        val text = candidate.text().trim()
        if (href.isNotBlank() && text.isNotBlank() && href != finalUrl && seenArticleUrls.add(href)) {
          discoveredArticleLinks.add(text.take(80) to href)
        }
      }

      // Clean HTML: Remove clutter, ads, navigation, and scripts
      doc.select(
        "script, style, noscript, iframe, nav, header, footer, aside, " +
            ".advertisement, .ad, .ads, .cookie-banner, .social-share, .comments, " +
            "#comments, .sidebar, .popup, .newsletter"
      ).remove()

      // Target main article content
      val contentElement = doc.select("article, [role=main], .entry-content, .post-content, .story-text, .chapter-content, main")
        .firstOrNull() ?: doc.body()

      val cleanText = contentElement?.text()?.trim().orEmpty()
      val cleanHtml = contentElement?.html()?.trim().orEmpty()

      val fallbackText = if (cleanText.length < 60) {
        "Website Source: $title\n\nURL: $finalUrl\n\nNo longform body text detected on this page. " +
            if (discoveredEbooks.isNotEmpty()) "Found ${discoveredEbooks.size} downloadable e-book(s) below."
            else "Visit the website or check another article link."
      } else {
        cleanText
      }

      WebArticleContent(
        title = title,
        author = author,
        sourceUrl = finalUrl,
        siteName = siteName,
        textContent = fallbackText,
        htmlContent = if (cleanHtml.isNotBlank()) cleanHtml else "<p>$fallbackText</p>",
        discoveredEbooks = discoveredEbooks.take(20),
        discoveredArticleLinks = discoveredArticleLinks.take(20)
      )
    }
  }

  fun saveWebArticleAsBook(
    context: Context,
    article: WebArticleContent,
    sourceName: String = "Website"
  ): Book {
    val dir = File(context.filesDir, "saved_web_articles")
    if (!dir.exists()) dir.mkdirs()

    val safeTitle = article.title.take(32).replace(Regex("[^a-zA-Z0-9_-]"), "_")
    val file = File(dir, "web_${System.currentTimeMillis()}_$safeTitle.html")

    val htmlDoc = """
      <!DOCTYPE html>
      <html>
      <head>
        <meta charset="utf-8">
        <title>${article.title}</title>
        <style>
          body { font-family: sans-serif; line-height: 1.6; margin: 24px; }
          header { border-bottom: 2px solid #ccc; padding-bottom: 12px; margin-bottom: 24px; }
          h1 { margin: 0 0 8px 0; font-size: 28px; }
          .byline { color: #666; font-size: 14px; margin-bottom: 8px; }
          .source-link { color: #0284c7; font-size: 12px; }
          article { font-size: 18px; }
          p { margin-bottom: 16px; }
        </style>
      </head>
      <body>
        <header>
          <h1>${article.title}</h1>
          <div class="byline">By ${article.author} • Source: ${article.siteName}</div>
          <div class="source-link">${article.sourceUrl}</div>
        </header>
        <article>
          ${article.htmlContent}
        </article>
      </body>
      </html>
    """.trimIndent()

    file.writeText(htmlDoc, Charsets.UTF_8)

    val wordCount = article.textContent.split("\\s+".toRegex()).size
    val totalPages = (wordCount / 280).coerceAtLeast(1)

    return Book(
      title = article.title,
      author = article.author,
      format = BookFormat.HTML,
      fileUri = file.absolutePath,
      fileSize = file.length(),
      totalPages = totalPages,
      coverColorHex = "#0D9488",
      source = BookSourceType.WEBSITE,
      sourceDetails = article.sourceUrl,
      synopsis = article.textContent.take(250) + if (article.textContent.length > 250) "..." else ""
    )
  }
}
