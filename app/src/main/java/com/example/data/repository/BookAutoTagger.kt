package com.example.data.repository

import android.util.Log
import com.example.data.model.Book
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

data class AutoTagResult(
  val genres: List<String>,
  val usedGeminiAi: Boolean,
  val errorMessage: String? = null
)

object BookAutoTagger {

  private const val TAG = "TVReader_BookAutoTagger"

  private val genresSchema = Schema.obj(
    properties = mapOf(
      "genres" to Schema.array(
        items = Schema.string(description = "A concise book genre label such as Sci-Fi, Non-Fiction, History, Fantasy, Mystery, Classics, Technology, Philosophy, Poetry, or Adventure"),
        description = "Up to 3 most accurate genre categories for the book"
      )
    )
  )

  private val generativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = genresSchema
      }
    )
  }

  private val genreKeywords = mapOf(
    "Sci-Fi" to listOf("space", "alien", "galaxy", "future", "star", "robot", "cyber", "mars", "quantum", "planet", "time travel", "dune", "asimov", "orbit", "cosmos"),
    "Fantasy" to listOf("magic", "dragon", "wizard", "sword", "kingdom", "elf", "dwarf", "spell", "sorcery", "myth", "lord of the rings", "hobbit", "witch", "castle", "wonderland"),
    "Non-Fiction" to listOf("guide", "analysis", "study", "research", "principles", "introduction", "manual", "handbook", "theory", "psychology", "business", "economics"),
    "History" to listOf("war", "empire", "revolution", "ancient", "century", "reign", "battle", "civil war", "medieval", "dynasty", "historical", "chronicle", "rome", "greece"),
    "Philosophy" to listOf("ethics", "truth", "morality", "reason", "consciousness", "nietzsche", "plato", "aristotle", "kant", "epistemology", "logic", "existential"),
    "Classics" to listOf("greatest", "illustrated", "edition", "novel", "classic", "pride and prejudice", "moby dick", "dracula", "frankenstein", "odyssey", "iliad", "shakespeare"),
    "Mystery" to listOf("detective", "murder", "clue", "crime", "investigation", "holmes", "poirot", "suspect", "mystery", "conspiracy", "thriller", "noir"),
    "Technology" to listOf("computer", "software", "android", "code", "programming", "algorithm", "digital", "network", "system", "hardware", "python", "kotlin", "linux"),
    "Poetry" to listOf("poem", "verses", "sonnet", "rhyme", "stanza", "ballad", "poet", "lyric", "poetic"),
    "Adventure" to listOf("journey", "island", "treasure", "expedition", "voyage", "wilderness", "survival", "sea", "pirate", "quest")
  )

  /**
   * Categorizes a book using Firebase AI Logic (Gemini 3.8 Flash) when online,
   * falling back to offline keyword analysis if Offline Mode is active or AI fails/times out.
   */
  suspend fun autoTagBookWithGemini(
    book: Book,
    sampleContent: String = "",
    isOfflineMode: Boolean = false
  ): AutoTagResult {
    if (isOfflineMode) {
      return AutoTagResult(
        genres = autoTagOfflineKeywords(book, sampleContent),
        usedGeminiAi = false,
        errorMessage = "Offline mode active; classified locally."
      )
    }

    return try {
      val prompt = buildString {
        appendLine("Categorize the following book into 1 to 3 concise genres (prefer standard categories like Sci-Fi, Fantasy, Non-Fiction, History, Philosophy, Classics, Mystery, Technology, Poetry, Adventure, Graphic Novel, Romance).")
        appendLine("Title: ${book.title}")
        appendLine("Author: ${book.author}")
        appendLine("Format: ${book.format.displayName}")
        if (book.synopsis.isNotBlank()) appendLine("Synopsis: ${book.synopsis.take(600)}")
        if (sampleContent.isNotBlank()) appendLine("Excerpt: ${sampleContent.take(1200)}")
      }

      val response = withTimeout(60_000L) {
        generativeModel.generateContent(prompt)
      }
      val jsonText = response.text ?: throw IllegalStateException("Gemini returned empty response.")
      val json = JSONObject(jsonText)
      val arr = json.getJSONArray("genres")
      val aiGenres = (0 until arr.length())
        .mapNotNull { idx -> arr.optString(idx).trim().takeIf { it.isNotBlank() } }
        .distinct()
        .take(3)

      if (aiGenres.isNotEmpty()) {
        AutoTagResult(genres = aiGenres, usedGeminiAi = true)
      } else {
        AutoTagResult(
          genres = autoTagOfflineKeywords(book, sampleContent),
          usedGeminiAi = false,
          errorMessage = "Gemini returned no genre tags."
        )
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Gemini AI genre tagging timed out after 60s", e)
      AutoTagResult(
        genres = autoTagOfflineKeywords(book, sampleContent),
        usedGeminiAi = false,
        errorMessage = "Gemini AI request timed out after 60 seconds; used local classification."
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Gemini AI genre tagging failed", e)
      AutoTagResult(
        genres = autoTagOfflineKeywords(book, sampleContent),
        usedGeminiAi = false,
        errorMessage = e.localizedMessage ?: "Gemini AI tagging failed"
      )
    }
  }

  suspend fun autoTagBook(
    book: Book,
    sampleContent: String = "",
    isOfflineMode: Boolean = false
  ): List<String> = autoTagBookWithGemini(book, sampleContent, isOfflineMode).genres

  private suspend fun autoTagOfflineKeywords(book: Book, sampleContent: String): List<String> =
    withContext(Dispatchers.Default) {
      val detectedGenres = mutableListOf<String>()
      val corpus = "${book.title} ${book.author} ${book.synopsis} ${sampleContent.take(1500)}".lowercase(Locale.ENGLISH)

      for ((genre, keywords) in genreKeywords) {
        val matchCount = keywords.count { keyword -> corpus.contains(keyword) }
        if (matchCount >= 2 || (matchCount >= 1 && (book.title.lowercase().contains(genre.lowercase()) || corpus.contains(genre.lowercase())))) {
          detectedGenres.add(genre)
        }
      }

      if (detectedGenres.isEmpty()) {
        when (book.format.category) {
          "Comics" -> detectedGenres.add("Graphic Novel")
          "Office" -> detectedGenres.add("Document")
          else -> detectedGenres.add("General Fiction")
        }
      }

      detectedGenres.distinct().take(3)
    }
}
