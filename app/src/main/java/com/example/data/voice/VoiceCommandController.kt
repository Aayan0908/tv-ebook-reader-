package com.example.data.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed class VoiceCommand {
  object NextPage : VoiceCommand()
  object PrevPage : VoiceCommand()
  data class JumpToPage(val page: Int) : VoiceCommand()
  object PlayTts : VoiceCommand()
  object PauseTts : VoiceCommand()
  object StopTts : VoiceCommand()
  object FasterTts : VoiceCommand()
  object SlowerTts : VoiceCommand()
  object VolumeBoost : VoiceCommand()
  object VolumeMax : VoiceCommand()
  object ToggleBookmark : VoiceCommand()
  object ToggleNightMode : VoiceCommand()
  object ToggleOledTrueBlackMode : VoiceCommand()
  object ToggleSepiaMode : VoiceCommand()
  object ToggleSepiaDarkMode : VoiceCommand()
  object ToggleSolarizedDarkMode : VoiceCommand()
  object ToggleSolarizedLightMode : VoiceCommand()
  object ToggleHighContrastMode : VoiceCommand()
  object ToggleLightMode : VoiceCommand()
  object ToggleBionicReading : VoiceCommand()
  object OpenTableOfContents : VoiceCommand()
  object OpenBookmarks : VoiceCommand()
  object ToggleAutoScroll : VoiceCommand()
  data class Unknown(val rawText: String) : VoiceCommand()
}

enum class SpeechRecognitionState {
  IDLE,
  LISTENING,
  PROCESSING,
  SUCCESS,
  ERROR
}

class VoiceCommandController(private val context: Context) {

  companion object {
    private const val TAG = "TVReader_VoiceCmd"
  }

  private var speechRecognizer: SpeechRecognizer? = null

  private val _state = MutableStateFlow(SpeechRecognitionState.IDLE)
  val state: StateFlow<SpeechRecognitionState> = _state.asStateFlow()

  private val _lastRecognizedText = MutableStateFlow("")
  val lastRecognizedText: StateFlow<String> = _lastRecognizedText.asStateFlow()

  private val _lastCommand = MutableStateFlow<VoiceCommand?>(null)
  val lastCommand: StateFlow<VoiceCommand?> = _lastCommand.asStateFlow()

  var onCommandRecognized: ((VoiceCommand) -> Unit)? = null

  fun isAvailable(): Boolean {
    return SpeechRecognizer.isRecognitionAvailable(context)
  }

  fun startListening() {
    if (!isAvailable()) {
      _state.value = SpeechRecognitionState.ERROR
      _lastRecognizedText.value = "Speech recognition is not available on this device"
      return
    }

    stopListening()

    try {
      speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
        setRecognitionListener(object : RecognitionListener {
          override fun onReadyForSpeech(params: Bundle?) {
            _state.value = SpeechRecognitionState.LISTENING
          }

          override fun onBeginningOfSpeech() {
            _state.value = SpeechRecognitionState.LISTENING
          }

          override fun onRmsChanged(rmsdB: Float) {}

          override fun onBufferReceived(buffer: ByteArray?) {}

          override fun onEndOfSpeech() {
            _state.value = SpeechRecognitionState.PROCESSING
          }

          override fun onError(error: Int) {
            val message = when (error) {
              SpeechRecognizer.ERROR_NO_MATCH -> "No command detected"
              SpeechRecognizer.ERROR_NETWORK -> "Network required for speech engine"
              SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out"
              SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
              else -> "Voice recognition error ($error)"
            }
            _state.value = SpeechRecognitionState.ERROR
            _lastRecognizedText.value = message
          }

          override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val topText = matches?.firstOrNull() ?: ""
            _lastRecognizedText.value = topText

            if (topText.isNotBlank()) {
              val command = parseCommand(topText)
              _lastCommand.value = command
              _state.value = SpeechRecognitionState.SUCCESS
              onCommandRecognized?.invoke(command)
            } else {
              _state.value = SpeechRecognitionState.IDLE
            }
          }

          override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            matches?.firstOrNull()?.let { _lastRecognizedText.value = it }
          }

          override fun onEvent(eventType: Int, params: Bundle?) {}
        })
      }

      val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a reading command (e.g. Next Page, Read, Boost Volume)...")
      }

      speechRecognizer?.startListening(intent)
      _state.value = SpeechRecognitionState.LISTENING
    } catch (e: Exception) {
      Log.e(TAG, "Error starting SpeechRecognizer", e)
      _state.value = SpeechRecognitionState.ERROR
      _lastRecognizedText.value = "Failed to start speech listener"
    }
  }

  fun stopListening() {
    try {
      speechRecognizer?.stopListening()
      speechRecognizer?.destroy()
    } catch (e: Exception) {
      Log.w(TAG, "Error destroying SpeechRecognizer", e)
    }
    speechRecognizer = null
    _state.value = SpeechRecognitionState.IDLE
  }

  fun parseCommand(text: String): VoiceCommand {
    val clean = text.lowercase(Locale.ROOT).trim()

    // Page navigation
    if (clean.contains("next") || clean.contains("forward") || clean.contains("turn page")) {
      return VoiceCommand.NextPage
    }
    if (clean.contains("previous") || clean.contains("back") || clean.contains("prev")) {
      return VoiceCommand.PrevPage
    }

    // Jump to page: "page 15", "jump to page 20", "go to page 5"
    val pageMatch = Regex("(?:page|go to page|jump to page)\\s+(\\d+)").find(clean)
    if (pageMatch != null) {
      val pageNum = pageMatch.groupValues[1].toIntOrNull()
      if (pageNum != null && pageNum > 0) {
        return VoiceCommand.JumpToPage(pageNum)
      }
    }

    // TTS Commands
    if (clean.contains("read") || clean.contains("speak") || clean.contains("start reading") || clean.contains("play audio")) {
      return VoiceCommand.PlayTts
    }
    if (clean.contains("pause") || clean.contains("pause reading")) {
      return VoiceCommand.PauseTts
    }
    if (clean.contains("stop audio") || clean.contains("stop reading") || clean.contains("silence")) {
      return VoiceCommand.StopTts
    }
    if (clean.contains("faster") || clean.contains("speed up")) {
      return VoiceCommand.FasterTts
    }
    if (clean.contains("slower") || clean.contains("slow down")) {
      return VoiceCommand.SlowerTts
    }

    // Volume commands
    if (clean.contains("volume boost") || clean.contains("boost volume") || clean.contains("amplify") || clean.contains("louder")) {
      return VoiceCommand.VolumeBoost
    }
    if (clean.contains("max volume") || clean.contains("full volume")) {
      return VoiceCommand.VolumeMax
    }

    // Reader toggles
    if (clean.contains("bookmark") || clean.contains("save page")) {
      return VoiceCommand.ToggleBookmark
    }
    if (clean.contains("high contrast")) {
      return VoiceCommand.ToggleHighContrastMode
    }
    if (clean.contains("oled") || clean.contains("amoled") || clean.contains("true black")) {
      return VoiceCommand.ToggleOledTrueBlackMode
    }
    if (clean.contains("solarized light")) {
      return VoiceCommand.ToggleSolarizedLightMode
    }
    if (clean.contains("solarized")) {
      return VoiceCommand.ToggleSolarizedDarkMode
    }
    if (clean.contains("sepia dark") || clean.contains("dark sepia") || clean.contains("warm night")) {
      return VoiceCommand.ToggleSepiaDarkMode
    }
    if (clean.contains("sepia") || clean.contains("warm mode")) {
      return VoiceCommand.ToggleSepiaMode
    }
    if (clean.contains("night mode") || clean.contains("dark mode") || clean.contains("black")) {
      return VoiceCommand.ToggleNightMode
    }
    if (clean.contains("light mode") || clean.contains("day mode")) {
      return VoiceCommand.ToggleLightMode
    }
    if (clean.contains("bionic") || clean.contains("bionic reading")) {
      return VoiceCommand.ToggleBionicReading
    }
    if (clean.contains("table of contents") || clean.contains("chapters") || clean.contains("chapter list")) {
      return VoiceCommand.OpenTableOfContents
    }
    if (clean.contains("bookmarks") || clean.contains("show bookmarks")) {
      return VoiceCommand.OpenBookmarks
    }
    if (clean.contains("auto scroll") || clean.contains("hands free")) {
      return VoiceCommand.ToggleAutoScroll
    }

    return VoiceCommand.Unknown(text)
  }
}
