package com.example.ui.screens.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

object BionicReadingFormatter {

  /**
   * Transforms raw text into an AnnotatedString with bold fixation prefixes
   * on each word to guide the eye and improve reading velocity and focus.
   */
  fun formatBionicText(text: String): AnnotatedString {
    return buildAnnotatedString {
      val length = text.length
      var i = 0

      while (i < length) {
        val char = text[i]
        if (char.isLetter()) {
          val wordStart = i
          while (i < length && (text[i].isLetter() || text[i] == '-' || text[i] == '\'')) {
            i++
          }
          val word = text.substring(wordStart, i)
          val boldCount = calculateBoldLetterCount(word.length)

          val boldPart = word.take(boldCount)
          val restPart = word.drop(boldCount)

          withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
            append(boldPart)
          }
          withStyle(SpanStyle(fontWeight = FontWeight.Normal)) {
            append(restPart)
          }
        } else {
          append(char)
          i++
        }
      }
    }
  }

  private fun calculateBoldLetterCount(wordLength: Int): Int {
    return when (wordLength) {
      1 -> 1
      2, 3 -> 1
      4, 5 -> 2
      6, 7, 8 -> 3
      else -> (wordLength * 0.42f).toInt().coerceAtLeast(3)
    }
  }
}
