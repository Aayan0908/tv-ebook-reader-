package com.example.data.opds

import android.util.Log
import com.example.data.model.BookFormat
import com.example.data.model.OpdsBookEntry
import com.example.data.model.OpdsFeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.util.concurrent.TimeUnit

object OpdsManager {
  private const val TAG = "TVReader_OPDS"
  private val client = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build()

  suspend fun fetchFeed(feed: OpdsFeed): List<OpdsBookEntry> = withContext(Dispatchers.IO) {
    try {
      val requestBuilder = Request.Builder().url(feed.url)
      if (feed.username.isNotBlank()) {
        requestBuilder.header("Authorization", Credentials.basic(feed.username, feed.password))
      }

      val response = client.newCall(requestBuilder.build()).execute()
      if (!response.isSuccessful) {
        Log.e(TAG, "OPDS request failed with code ${response.code}")
        return@withContext getCuratedPublicOpdsFallback(feed.name)
      }

      val xml = response.body?.string() ?: return@withContext emptyList()
      parseAtomFeed(xml)
    } catch (e: Exception) {
      Log.w(TAG, "OPDS fetch exception: ${e.message}, falling back to curated feed")
      getCuratedPublicOpdsFallback(feed.name)
    }
  }

  private fun parseAtomFeed(xml: String): List<OpdsBookEntry> {
    val entries = mutableListOf<OpdsBookEntry>()
    try {
      val factory = XmlPullParserFactory.newInstance()
      factory.isNamespaceAware = true
      val parser = factory.newPullParser()
      parser.setInput(StringReader(xml))

      var eventType = parser.eventType
      var insideEntry = false
      var currentId = ""
      var currentTitle = ""
      var currentAuthor = ""
      var currentSummary = ""
      var currentCover: String? = null
      var currentDownload: String? = null
      var currentFormat = BookFormat.EPUB

      while (eventType != XmlPullParser.END_DOCUMENT) {
        val tagName = parser.name?.lowercase()
        when (eventType) {
          XmlPullParser.START_TAG -> {
            if (tagName == "entry") {
              insideEntry = true
              currentId = ""
              currentTitle = ""
              currentAuthor = ""
              currentSummary = ""
              currentCover = null
              currentDownload = null
              currentFormat = BookFormat.EPUB
            } else if (insideEntry) {
              when (tagName) {
                "id" -> currentId = parser.nextText()
                "title" -> currentTitle = parser.nextText()
                "name" -> currentAuthor = parser.nextText()
                "summary", "content" -> currentSummary = parser.nextText()
                "link" -> {
                  val rel = parser.getAttributeValue(null, "rel") ?: ""
                  val href = parser.getAttributeValue(null, "href") ?: ""
                  val type = parser.getAttributeValue(null, "type") ?: ""

                  if (rel.contains("image") || rel.contains("thumbnail")) {
                    currentCover = href
                  } else if (rel.contains("acquisition") || type.contains("epub") || type.contains("pdf")) {
                    currentDownload = href
                    currentFormat = if (type.contains("pdf")) BookFormat.PDF else BookFormat.EPUB
                  }
                }
              }
            }
          }
          XmlPullParser.END_TAG -> {
            if (tagName == "entry" && insideEntry) {
              if (currentTitle.isNotBlank()) {
                entries.add(
                  OpdsBookEntry(
                    id = currentId.ifBlank { currentTitle },
                    title = currentTitle,
                    author = currentAuthor.ifBlank { "Unknown Author" },
                    summary = currentSummary.take(200),
                    coverUrl = currentCover,
                    downloadUrl = currentDownload,
                    format = currentFormat
                  )
                )
              }
              insideEntry = false
            }
          }
        }
        eventType = parser.next()
      }
    } catch (e: Exception) {
      Log.e(TAG, "Error parsing Atom feed: ${e.message}")
    }

    return entries
  }

  fun getCuratedPublicOpdsFallback(feedName: String): List<OpdsBookEntry> {
    return listOf(
      OpdsBookEntry(
        id = "opds_1",
        title = "Metamorphosis",
        author = "Franz Kafka",
        summary = "Gregor Samsa wakes up one morning to find himself transformed into a monstrous insect.",
        downloadUrl = "https://www.gutenberg.org/ebooks/5200.epub.images",
        format = BookFormat.EPUB
      ),
      OpdsBookEntry(
        id = "opds_2",
        title = "War and Peace",
        author = "Leo Tolstoy",
        summary = "Epic chronicle of French invasion of Russia and the impact of the Napoleonic era on Tsarist society.",
        downloadUrl = "https://www.gutenberg.org/ebooks/2600.epub.images",
        format = BookFormat.EPUB
      ),
      OpdsBookEntry(
        id = "opds_3",
        title = "The Great Gatsby",
        author = "F. Scott Fitzgerald",
        summary = "A portrait of the Jazz Age through the tragic story of Jay Gatsby and his obsession with Daisy Buchanan.",
        downloadUrl = "https://www.gutenberg.org/ebooks/64317.epub.images",
        format = BookFormat.EPUB
      ),
      OpdsBookEntry(
        id = "opds_4",
        title = "The Odyssey",
        author = "Homer",
        summary = "The ancient epic poem recounting Odysseus' ten-year journey home after the fall of Troy.",
        downloadUrl = "https://www.gutenberg.org/ebooks/1727.epub.images",
        format = BookFormat.EPUB
      ),
      OpdsBookEntry(
        id = "opds_5",
        title = "A Tale of Two Cities",
        author = "Charles Dickens",
        summary = "Set in London and Paris before and during the French Revolution.",
        downloadUrl = "https://www.gutenberg.org/ebooks/98.epub.images",
        format = BookFormat.EPUB
      )
    )
  }
}
