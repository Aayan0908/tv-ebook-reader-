package com.example.data.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.example.data.model.TtsSettings
import com.example.data.model.VoiceOptionInfo
import kotlinx.coroutines.flow.StateFlow

class TtsManager(private val context: Context) {

  val isPlaying: StateFlow<Boolean> = TtsPlaybackService.isPlaying
  val currentSentence: StateFlow<String> = TtsPlaybackService.currentSentence
  val currentSentenceIndex: StateFlow<Int> = TtsPlaybackService.currentSentenceIndex
  val totalSentences: StateFlow<Int> = TtsPlaybackService.totalSentences
  val currentPage: StateFlow<Int> = TtsPlaybackService.currentPage
  val availableVoices: StateFlow<List<VoiceOptionInfo>> = TtsPlaybackService.availableVoices

  private var probeTts: TextToSpeech? = null

  fun refreshVoicesNow() {
    if (availableVoices.value.isNotEmpty()) return
    try {
      probeTts?.shutdown()
      probeTts = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          val list = probeTts?.voices
            ?.sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.locale.displayName }, { it.name }))
            ?.take(30)
            ?.map { voice ->
              val qualityLabel = when {
                voice.quality >= Voice.QUALITY_VERY_HIGH -> "Studio"
                voice.quality >= Voice.QUALITY_HIGH -> "High"
                else -> "Standard"
              }
              VoiceOptionInfo(
                name = voice.name,
                displayName = voice.name.substringAfterLast('-').replaceFirstChar { it.uppercase() },
                locale = voice.locale.displayName,
                isNetworkRequired = voice.isNetworkConnectionRequired,
                quality = qualityLabel
              )
            }.orEmpty()
          TtsPlaybackService.setDiscoveredVoices(list)
        }
        runCatching { probeTts?.shutdown() }
        probeTts = null
      }
    } catch (_: Exception) {}
  }

  fun startSpeakingPage(
    bookTitle: String,
    bookAuthor: String,
    page: Int,
    totalPages: Int,
    pageText: String,
    settings: TtsSettings
  ) {
    TtsPlaybackService.startReading(
      context = context,
      bookTitle = bookTitle,
      bookAuthor = bookAuthor,
      pageNumber = page,
      totalPages = totalPages,
      pageText = pageText,
      speechRate = settings.speechRate,
      speechPitch = settings.speechPitch,
      volumeBoost = settings.volumeBoost,
      voiceName = settings.voiceName,
      offlineOnly = settings.offlineOnly
    )
  }

  fun play() {
    TtsPlaybackService.play(context)
  }

  fun resume(settings: TtsSettings? = null) {
    TtsPlaybackService.play(context)
  }

  fun pause() {
    TtsPlaybackService.pause(context)
  }

  fun playPause() {
    TtsPlaybackService.playPause(context)
  }

  fun nextSentence() {
    TtsPlaybackService.nextSentence(context)
  }

  fun previousSentence() {
    TtsPlaybackService.prevSentence(context)
  }

  fun stop() {
    TtsPlaybackService.stop(context)
  }

  fun updateSpeechRate(rate: Float) {
    TtsPlaybackService.updateVoiceSettings(context, speechRate = rate)
  }

  fun updateSpeechPitch(pitch: Float) {
    TtsPlaybackService.updateVoiceSettings(context, speechPitch = pitch)
  }

  fun updateVolumeBoost(boost: Float) {
    TtsPlaybackService.updateVoiceSettings(context, volumeBoost = boost)
  }

  fun updateVoice(voiceName: String) {
    TtsPlaybackService.updateVoiceSettings(context, voiceName = voiceName)
  }

  fun setOfflineOnly(offlineOnly: Boolean) {
    TtsPlaybackService.updateVoiceSettings(context, offlineOnly = offlineOnly)
  }

  fun updateVoiceSettings(settings: TtsSettings) {
    TtsPlaybackService.updateVoiceSettings(
      context,
      speechRate = settings.speechRate,
      speechPitch = settings.speechPitch,
      volumeBoost = settings.volumeBoost,
      voiceName = settings.voiceName,
      offlineOnly = settings.offlineOnly
    )
  }

  fun previewVoice(sampleText: String, settings: TtsSettings) {
    TtsPlaybackService.previewVoice(
      context,
      sampleText,
      settings.speechRate,
      settings.speechPitch,
      settings.volumeBoost
    )
  }

  fun installOfflineTtsData() {
    TtsPlaybackService.installOfflineTtsData(context)
  }

  fun setOnPageFinishedListener(listener: () -> Unit) {
    TtsPlaybackService.onPageFinishedListener = listener
  }

  fun shutdown() {
    runCatching { probeTts?.shutdown() }
    probeTts = null
    stop()
  }
}
