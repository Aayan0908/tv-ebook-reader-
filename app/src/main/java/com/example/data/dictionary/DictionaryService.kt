package com.example.data.dictionary

import android.util.Log
import com.example.data.model.DictionaryEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

object DictionaryService {

  private const val TAG = "TVReader_Dictionary"

  // Quick offline literary dictionary cache
  private val offlineDictionary = mapOf(
    "ephemeral" to DictionaryEntry("ephemeral", "/ɪˈfɛm(ə)r(ə)l/", "adjective", "Lasting for a very short time; transitory.", "Fame in the digital world is often ephemeral."),
    "serendipity" to DictionaryEntry("serendipity", "/ˌsɛr(ə)nˈdɪpɪti/", "noun", "The occurrence and development of events by chance in a happy or beneficial way.", "A fortunate stroke of serendipity brought them together."),
    "quintessential" to DictionaryEntry("quintessential", "/ˌkwɪntɪˈsɛnʃ(ə)l/", "adjective", "Representing the most perfect or typical example of a quality or class.", "He was the quintessential English gentleman."),
    "solitude" to DictionaryEntry("solitude", "/ˈsɒlɪtjuːd/", "noun", "The state or situation of being alone, often by choice and peacefully.", "She savored her afternoon solitude with a cup of tea."),
    "melancholy" to DictionaryEntry("melancholy", "/ˈmɛlənkəli/", "noun", "A feeling of pensive sadness, typically with no obvious cause.", "A gentle melancholy pervaded the final chapter of the book."),
    "luminescent" to DictionaryEntry("luminescent", "/ˌluːmɪˈnɛs(ə)nt/", "adjective", "Emitting light not caused by heat; glowing softly.", "Luminescent jellyfish drifted through the dark water."),
    "resilience" to DictionaryEntry("resilience", "/rɪˈzɪlɪəns/", "noun", "The capacity to recover quickly from difficulties; toughness.", "The story celebrates human resilience in the face of hardship."),
    "nostalgia" to DictionaryEntry("nostalgia", "/nɒˈstældʒə/", "noun", "A sentimental longing or wistful affection for the past.", "The old bookstore evoked deep nostalgia for his childhood."),
    "paradigm" to DictionaryEntry("paradigm", "/ˈpærədaɪm/", "noun", "A typical example or pattern of something; a model.", "The scientific discovery established a completely new paradigm."),
    "labyrinth" to DictionaryEntry("labyrinth", "/ˈlæb(ə)rɪnθ/", "noun", "A complicated irregular network of passages or paths; a maze.", "They wandered through the dark labyrinth of ancient stone corridors.")
  )

  suspend fun lookupWord(rawWord: String, isOfflineMode: Boolean = false): DictionaryEntry = withContext(Dispatchers.IO) {
    val clean = rawWord.trim().trim(',', '.', ';', ':', '!', '?', '"', '\'', '(', ')', '[', ']').lowercase(Locale.ENGLISH)

    if (clean.isBlank()) {
      return@withContext DictionaryEntry(rawWord, "", "word", "Please select a valid word to define.")
    }

    // Check offline dictionary first
    offlineDictionary[clean]?.let { return@withContext it }

    if (isOfflineMode) {
      return@withContext DictionaryEntry(
        word = clean.replaceFirstChar { it.uppercase() },
        phonetic = "/$clean/",
        partOfSpeech = "offline mode",
        definition = "Offline Mode is enabled, so online dictionary lookup for \"$clean\" is paused. Disable Force Offline Mode in Settings to query online definitions.",
        example = "Offline dictionary cache active."
      )
    }

    // Fetch from Free Dictionary API: https://api.dictionaryapi.dev/api/v2/entries/en/{word}
    try {
      val url = URL("https://api.dictionaryapi.dev/api/v2/entries/en/$clean")
      val conn = url.openConnection() as HttpURLConnection
      conn.connectTimeout = 3000
      conn.readTimeout = 3000
      conn.requestMethod = "GET"

      if (conn.responseCode == 200) {
        val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
        val rootArray = JSONArray(jsonStr)
        if (rootArray.length() > 0) {
          val firstEntry = rootArray.getJSONObject(0)
          val word = firstEntry.optString("word", clean)
          val phonetic = firstEntry.optString("phonetic", "")
          val meanings = firstEntry.optJSONArray("meanings")

          if (meanings != null && meanings.length() > 0) {
            val firstMeaning = meanings.getJSONObject(0)
            val partOfSpeech = firstMeaning.optString("partOfSpeech", "definition")
            val definitions = firstMeaning.optJSONArray("definitions")
            if (definitions != null && definitions.length() > 0) {
              val firstDef = definitions.getJSONObject(0)
              val definition = firstDef.optString("definition", "No definition available.")
              val example = firstDef.optString("example", null)

              return@withContext DictionaryEntry(
                word = word.replaceFirstChar { it.uppercase() },
                phonetic = phonetic,
                partOfSpeech = partOfSpeech,
                definition = definition,
                example = example
              )
            }
          }
        }
      }
    } catch (e: Exception) {
      Log.w(TAG, "Online dictionary lookup failed for '$clean', using fallback", e)
    }

    // Fallback: Meaningful contextual response
    DictionaryEntry(
      word = clean.replaceFirstChar { it.uppercase() },
      phonetic = "/$clean/",
      partOfSpeech = "vocabulary term",
      definition = "A literary term from the text: \"$clean\". Offline definition not cached; connect to internet for live pronunciation and etymology.",
      example = "Encountered in current reading document."
    )
  }
}
