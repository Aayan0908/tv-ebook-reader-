package com.example.data.kodi

import android.util.Log
import com.example.data.model.KViewerChapterItem
import com.example.data.model.KViewerProviderConfig
import com.example.data.model.KViewerSeriesItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Native Kotlin implementation of addon-rajada/plugin.image.k-viewer's JSON-driven provider architecture.
 * Supports importing JSON provider manifests (single provider JSON, JSON arrays, or remote URLs),
 * browsing/searching catalogs, resolving chapters, and loading comic/manga page images on demand.
 */
object KViewerProviderEngine {
  private const val TAG = "TVReader_KViewer"

  private val client = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .followRedirects(true)
    .build()

  fun defaultProviders(): List<KViewerProviderConfig> = listOf(
    KViewerProviderConfig(
      id = "kviewer_archive_ebooks",
      name = "Internet Archive Ebooks (EPUB & PDF)",
      language = "en",
      baseUrl = "https://archive.org",
      popularUrl = "https://archive.org/advancedsearch.php?q=mediatype:texts+AND+(format:%22EPUB%22+OR+format:%22Text+PDF%22)&fl[]=identifier,title,creator,description&sort[]=downloads+desc&rows=24&page=1&output=json",
      searchUrlTemplate = "https://archive.org/advancedsearch.php?q=mediatype:texts+AND+({query})+AND+(format:%22EPUB%22+OR+format:%22Text+PDF%22)&fl[]=identifier,title,creator,description&sort[]=downloads+desc&rows=24&page=1&output=json",
      responseType = "JSON_ARCHIVE_ORG",
      isBuiltIn = true
    ),
    KViewerProviderConfig(
      id = "kviewer_archive_comics",
      name = "Internet Archive Comics (CBZ & PDF)",
      language = "en",
      baseUrl = "https://archive.org",
      popularUrl = "https://archive.org/advancedsearch.php?q=mediatype:texts+AND+(collection:comics+OR+subject:comics)&fl[]=identifier,title,creator,description&sort[]=downloads+desc&rows=24&page=1&output=json",
      searchUrlTemplate = "https://archive.org/advancedsearch.php?q=mediatype:texts+AND+({query})+AND+(comics+OR+manga+OR+graphic)&fl[]=identifier,title,creator,description&sort[]=downloads+desc&rows=24&page=1&output=json",
      responseType = "JSON_ARCHIVE_ORG",
      isBuiltIn = true
    ),
    KViewerProviderConfig(
      id = "kviewer_dcm_golden_age",
      name = "Digital Comic Museum (Golden Age)",
      language = "en",
      baseUrl = "https://digitalcomicmuseum.com",
      popularUrl = "https://digitalcomicmuseum.com/index.php?cid=344",
      searchUrlTemplate = "https://digitalcomicmuseum.com/index.php?dlsearch={query}",
      responseType = "HTML",
      itemSelector = "a[href*='dlid='], div.file-row a, table a[href*='index.php?dlid=']",
      titleSelector = "",
      linkSelector = "",
      coverSelector = "img",
      chapterSelector = "a[href*='dlid=']",
      pageImageSelector = "img",
      isBuiltIn = true
    )
  )

  /**
   * Parses K-Viewer JSON provider configuration(s). Accepts either a single JSON object,
   * a JSON array of provider objects, or a keyed JSON map (`{ "provider_key": { ... } }`).
   */
  fun parseProviderJson(rawJson: String): Result<List<KViewerProviderConfig>> = runCatching {
    val trimmed = rawJson.trim()
    require(trimmed.isNotBlank()) { "Provider JSON is empty." }

    val parsed = mutableListOf<KViewerProviderConfig>()
    when {
      trimmed.startsWith("[") -> {
        val arr = JSONArray(trimmed)
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          parsed.add(jsonObjectToProvider(obj))
        }
      }
      trimmed.startsWith("{") -> {
        val obj = JSONObject(trimmed)
        if (obj.has("baseUrl") || obj.has("base_url") || obj.has("url") || obj.has("name")) {
          parsed.add(jsonObjectToProvider(obj))
        } else {
          // Keyed map like { "mangadex": { ... }, "tcb": { ... } }
          val keys = obj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            val inner = obj.optJSONObject(k) ?: continue
            parsed.add(jsonObjectToProvider(inner, fallbackId = k))
          }
        }
      }
      else -> throw IllegalArgumentException("Expected a JSON object or JSON array.")
    }

    require(parsed.isNotEmpty()) { "No valid K-Viewer provider entries found in JSON." }
    parsed
  }

  private fun jsonObjectToProvider(obj: JSONObject, fallbackId: String? = null): KViewerProviderConfig {
    val name = obj.optString("name").ifBlank { fallbackId ?: "Custom K-Viewer Provider" }
    val base = obj.optString("baseUrl")
      .ifBlank { obj.optString("base_url") }
      .ifBlank { obj.optString("url") }
      .trim()
    require(base.startsWith("http://") || base.startsWith("https://")) {
      "Provider '$name' must define a valid http/https baseUrl."
    }

    val popular = obj.optString("popularUrl")
      .ifBlank { obj.optString("popular_url") }
      .ifBlank { obj.optString("popular") }
      .ifBlank { base }
    val search = obj.optString("searchUrlTemplate")
      .ifBlank { obj.optString("search_url") }
      .ifBlank { obj.optString("search") }
    val lang = obj.optString("language")
      .ifBlank { obj.optString("lang") }
      .ifBlank { "en" }

    return KViewerProviderConfig(
      id = obj.optString("id").ifBlank { fallbackId ?: "kv_${name.lowercase().replace(Regex("[^a-z0-9]"), "_")}" },
      name = name,
      language = lang,
      baseUrl = base,
      popularUrl = popular,
      searchUrlTemplate = search,
      responseType = obj.optString("responseType").ifBlank { "HTML" },
      itemSelector = obj.optString("itemSelector").ifBlank { obj.optString("item_selector") }.ifBlank { "a" },
      titleSelector = obj.optString("titleSelector").ifBlank { obj.optString("title_selector") },
      linkSelector = obj.optString("linkSelector").ifBlank { obj.optString("link_selector") },
      coverSelector = obj.optString("coverSelector").ifBlank { obj.optString("cover_selector") }.ifBlank { "img" },
      chapterSelector = obj.optString("chapterSelector").ifBlank { obj.optString("chapter_selector") }.ifBlank { "a" },
      pageImageSelector = obj.optString("pageImageSelector").ifBlank { obj.optString("page_selector") }.ifBlank { "img" },
      isBuiltIn = false
    )
  }

  suspend fun importProvidersFromUrl(url: String): Result<List<KViewerProviderConfig>> = withContext(Dispatchers.IO) {
    runCatching {
      val req = Request.Builder()
        .url(url.trim())
        .header("User-Agent", "TVReader-KViewer/1.0")
        .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          throw IllegalStateException("HTTP ${resp.code} fetching provider JSON")
        }
        val text = resp.body?.string().orEmpty()
        parseProviderJson(text).getOrThrow()
      }
    }
  }

  suspend fun fetchSeriesList(
    provider: KViewerProviderConfig,
    query: String = ""
  ): Result<List<KViewerSeriesItem>> = withContext(Dispatchers.IO) {
    runCatching {
      val targetUrl = if (query.isNotBlank() && provider.searchUrlTemplate.isNotBlank()) {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        provider.searchUrlTemplate.replace("{query}", encoded)
      } else {
        provider.popularUrl.ifBlank { provider.baseUrl }
      }

      val req = Request.Builder()
        .url(targetUrl)
        .header("User-Agent", "Mozilla/5.0 TVReader-KViewer/1.0")
        .build()

      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          throw IllegalStateException("Provider HTTP ${resp.code} from ${provider.name}")
        }
        val body = resp.body?.string().orEmpty()
        if (provider.responseType == "JSON_ARCHIVE_ORG" || targetUrl.contains("archive.org/advancedsearch.php")) {
          parseArchiveOrgSearchResponse(provider.id, body)
        } else {
          parseHtmlSeriesList(provider, targetUrl, body)
        }
      }
    }
  }

  private fun parseArchiveOrgSearchResponse(providerId: String, jsonText: String): List<KViewerSeriesItem> {
    val root = JSONObject(jsonText)
    val docs = root.optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
    return buildList {
      for (i in 0 until docs.length()) {
        val doc = docs.optJSONObject(i) ?: continue
        val identifier = doc.optString("identifier")
        if (identifier.isBlank()) continue
        val title = doc.optString("title").ifBlank { identifier }
        val creator = doc.opt("creator")?.toString()?.removeSurrounding("[", "]")?.replace("\"", "") ?: "Public Domain"
        add(
          KViewerSeriesItem(
            id = identifier,
            title = title,
            url = "https://archive.org/metadata/$identifier",
            coverUrl = "https://archive.org/services/img/$identifier",
            subtitle = creator,
            providerId = providerId
          )
        )
      }
    }
  }

  private fun parseHtmlSeriesList(
    provider: KViewerProviderConfig,
    pageUrl: String,
    html: String
  ): List<KViewerSeriesItem> {
    val doc = Jsoup.parse(html, pageUrl)
    val elements = doc.select(provider.itemSelector.ifBlank { "a" })
    val items = mutableListOf<KViewerSeriesItem>()
    val seenUrls = hashSetOf<String>()

    for (el in elements) {
      val linkEl = if (provider.linkSelector.isNotBlank()) el.selectFirst(provider.linkSelector) ?: el else el
      val href = linkEl.absUrl("href").ifBlank { resolveUrl(pageUrl, linkEl.attr("href")) }
      if (href.isBlank() || href == pageUrl || !seenUrls.add(href)) continue

      val title = if (provider.titleSelector.isNotBlank()) {
        el.selectFirst(provider.titleSelector)?.text()?.trim().orEmpty()
      } else {
        el.text().trim().ifBlank { el.attr("title").trim() }
      }
      if (title.length < 2) continue

      val coverUrl = if (provider.coverSelector.isNotBlank()) {
        el.selectFirst(provider.coverSelector)?.let { img ->
          img.absUrl("src").ifBlank { resolveUrl(pageUrl, img.attr("src")) }
        }
      } else null

      items.add(
        KViewerSeriesItem(
          id = "${provider.id}_${href.hashCode()}",
          title = title,
          url = href,
          coverUrl = coverUrl,
          subtitle = provider.name,
          providerId = provider.id
        )
      )
      if (items.size >= 40) break
    }
    return items
  }

  suspend fun fetchChapters(
    provider: KViewerProviderConfig,
    series: KViewerSeriesItem
  ): Result<List<KViewerChapterItem>> = withContext(Dispatchers.IO) {
    runCatching {
      val req = Request.Builder()
        .url(series.url)
        .header("User-Agent", "Mozilla/5.0 TVReader-KViewer/1.0")
        .build()

      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          throw IllegalStateException("HTTP ${resp.code} loading chapters")
        }
        val body = resp.body?.string().orEmpty()
        if (provider.responseType == "JSON_ARCHIVE_ORG" || series.url.contains("archive.org/metadata/")) {
          parseArchiveOrgChapters(provider.id, series, body)
        } else {
          val doc = Jsoup.parse(body, series.url)
          val links = doc.select(provider.chapterSelector.ifBlank { "a" })
          val seen = hashSetOf<String>()
          links.mapNotNull { a ->
            val href = a.absUrl("href").ifBlank { resolveUrl(series.url, a.attr("href")) }
            val title = a.text().trim().ifBlank { "Chapter / Issue" }
            if (href.isBlank() || !seen.add(href)) null
            else KViewerChapterItem(
              id = "${series.id}_${href.hashCode()}",
              title = title,
              url = href,
              seriesTitle = series.title,
              providerId = provider.id
            )
          }.take(50).ifEmpty {
            listOf(
              KViewerChapterItem(
                id = "${series.id}_direct",
                title = "${series.title} (Full Reader)",
                url = series.url,
                seriesTitle = series.title,
                providerId = provider.id
              )
            )
          }
        }
      }
    }
  }

  private fun parseArchiveOrgChapters(
    providerId: String,
    series: KViewerSeriesItem,
    metadataJson: String
  ): List<KViewerChapterItem> {
    val root = JSONObject(metadataJson)
    val files = root.optJSONArray("files") ?: return emptyList()
    val identifier = series.id
    val out = mutableListOf<KViewerChapterItem>()

    for (i in 0 until files.length()) {
      val f = files.optJSONObject(i) ?: continue
      val name = f.optString("name")
      val lower = name.lowercase()
      if (lower.endsWith(".epub") || lower.endsWith(".pdf") || lower.endsWith(".cbz") ||
        lower.endsWith(".cbr") || lower.endsWith("_jp2.zip")
      ) {
        val extTag = lower.substringAfterLast('.').uppercase()
        val encodedName = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
        out.add(
          KViewerChapterItem(
            id = "${identifier}_${name.hashCode()}",
            title = "[$extTag] ${name.substringBeforeLast('.').replace('_', ' ')}",
            url = "https://archive.org/download/$identifier/$encodedName",
            seriesTitle = series.title,
            providerId = providerId
          )
        )
      }
    }

    if (out.isEmpty()) {
      // Fallback: collect direct image files inside item directory
      val hasImages = (0 until files.length()).any { idx ->
        val n = files.optJSONObject(idx)?.optString("name")?.lowercase().orEmpty()
        n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp")
      }
      if (hasImages) {
        out.add(
          KViewerChapterItem(
            id = "${identifier}_images",
            title = "${series.title} (Image Pages)",
            url = "https://archive.org/metadata/$identifier",
            seriesTitle = series.title,
            providerId = providerId
          )
        )
      }
    }
    return out
  }

  /**
   * Fetches page image URLs for a K-Viewer chapter so ReaderScreen can stream pages on-demand
   * without pre-downloading the whole gallery directory upfront.
   */
  suspend fun fetchChapterPageImageUrls(
    provider: KViewerProviderConfig,
    chapter: KViewerChapterItem
  ): Result<List<String>> = withContext(Dispatchers.IO) {
    runCatching {
      val req = Request.Builder()
        .url(chapter.url)
        .header("User-Agent", "Mozilla/5.0 TVReader-KViewer/1.0")
        .build()

      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          throw IllegalStateException("HTTP ${resp.code} loading chapter images")
        }
        val body = resp.body?.string().orEmpty()
        if (chapter.url.contains("archive.org/metadata/")) {
          val root = JSONObject(body)
          val files = root.optJSONArray("files") ?: return@use emptyList()
          val identifier = chapter.url.substringAfterLast('/')
          buildList {
            for (i in 0 until files.length()) {
              val name = files.optJSONObject(i)?.optString("name").orEmpty()
              val lower = name.lowercase()
              if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")) {
                val enc = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
                add("https://archive.org/download/$identifier/$enc")
              }
            }
          }.sorted()
        } else {
          val doc = Jsoup.parse(body, chapter.url)
          doc.select(provider.pageImageSelector.ifBlank { "img" })
            .mapNotNull { img ->
              val src = img.absUrl("data-src")
                .ifBlank { img.absUrl("src") }
                .ifBlank { resolveUrl(chapter.url, img.attr("src")) }
              val lower = src.lowercase()
              if (src.isNotBlank() && !lower.contains("avatar") && !lower.contains("logo") && !lower.contains("icon")) {
                src
              } else null
            }
            .distinct()
        }
      }
    }
  }

  private fun resolveUrl(baseUrl: String, relative: String): String {
    if (relative.isBlank()) return ""
    return runCatching {
      URI(baseUrl).resolve(relative.trim()).toString()
    }.getOrDefault("")
  }
}
