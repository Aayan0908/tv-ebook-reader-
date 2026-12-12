package com.example.data.tts

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.VoiceOptionInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

class TtsPlaybackService : Service(), TextToSpeech.OnInitListener {

  companion object {
    private const val TAG = "TVReader_TtsService"
    private const val NOTIFICATION_ID = 2001
    private const val CHANNEL_ID = "tv_reader_tts_media_channel"

    const val ACTION_START = "com.example.tts.ACTION_START"
    const val ACTION_PLAY = "com.example.tts.ACTION_PLAY"
    const val ACTION_PAUSE = "com.example.tts.ACTION_PAUSE"
    const val ACTION_PLAY_PAUSE = "com.example.tts.ACTION_PLAY_PAUSE"
    const val ACTION_NEXT = "com.example.tts.ACTION_NEXT"
    const val ACTION_PREV = "com.example.tts.ACTION_PREV"
    const val ACTION_STOP = "com.example.tts.ACTION_STOP"
    const val ACTION_UPDATE_SETTINGS = "com.example.tts.ACTION_UPDATE_SETTINGS"

    const val EXTRA_BOOK_TITLE = "extra_book_title"
    const val EXTRA_BOOK_AUTHOR = "extra_book_author"
    const val EXTRA_PAGE_NUMBER = "extra_page_number"
    const val EXTRA_TOTAL_PAGES = "extra_total_pages"
    const val EXTRA_PAGE_TEXT = "extra_page_text"
    const val EXTRA_SPEECH_RATE = "extra_speech_rate"
    const val EXTRA_SPEECH_PITCH = "extra_speech_pitch"
    const val EXTRA_VOLUME_BOOST = "extra_volume_boost"
    const val EXTRA_VOICE_NAME = "extra_voice_name"
    const val EXTRA_OFFLINE_ONLY = "extra_offline_only"

    // Observable States for Jetpack Compose UI
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentSentence = MutableStateFlow("")
    val currentSentence: StateFlow<String> = _currentSentence.asStateFlow()

    private val _currentSentenceIndex = MutableStateFlow(0)
    val currentSentenceIndex: StateFlow<Int> = _currentSentenceIndex.asStateFlow()

    private val _totalSentences = MutableStateFlow(0)
    val totalSentences: StateFlow<Int> = _totalSentences.asStateFlow()

    private val _bookTitle = MutableStateFlow("")
    val bookTitle: StateFlow<String> = _bookTitle.asStateFlow()

    private val _bookAuthor = MutableStateFlow("")
    val bookAuthor: StateFlow<String> = _bookAuthor.asStateFlow()

    private val _currentPage = MutableStateFlow(1)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _totalPages = MutableStateFlow(1)
    val totalPages: StateFlow<Int> = _totalPages.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOptionInfo>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOptionInfo>> = _availableVoices.asStateFlow()

    internal fun setDiscoveredVoices(voices: List<VoiceOptionInfo>) {
      if (voices.isNotEmpty()) {
        _availableVoices.value = voices
      }
    }

    // Page advance callback
    var onPageFinishedListener: (() -> Unit)? = null

    /**
     * Splits arbitrary page text (EPUB paragraphs, PDF extracted text, or OCR comic panels)
     * into speakable sentence chunks within Android's TextToSpeech utterance limit.
     */
    fun splitIntoSpeakableSentences(text: String, maxChunkChars: Int = 450): List<String> {
      val trimmed = text.trim()
      if (trimmed.isBlank()) return listOf("End of section.")

      val chunks = mutableListOf<String>()
      val lines = trimmed.split(Regex("\\n+")).map { it.trim() }.filter { it.isNotBlank() }
      for (line in lines) {
        val rawSentences = line.split(Regex("(?<=[.!?])\\s+"))
          .map { it.trim() }
          .filter { it.isNotBlank() }
        for (sentence in rawSentences) {
          if (sentence.length <= maxChunkChars) {
            chunks.add(sentence)
          } else {
            val words = sentence.split(Regex("\\s+"))
            val current = StringBuilder()
            for (word in words) {
              if (current.isNotEmpty() && current.length + 1 + word.length > maxChunkChars) {
                chunks.add(current.toString())
                current.clear()
              }
              if (current.isNotEmpty()) current.append(' ')
              current.append(word)
            }
            if (current.isNotEmpty()) {
              chunks.add(current.toString())
            }
          }
        }
      }
      return chunks.ifEmpty { listOf(trimmed) }
    }

    fun startReading(
      context: Context,
      bookTitle: String,
      bookAuthor: String,
      pageNumber: Int,
      totalPages: Int,
      pageText: String,
      speechRate: Float = 1.0f,
      speechPitch: Float = 1.0f,
      volumeBoost: Float = 1.0f,
      voiceName: String = "",
      offlineOnly: Boolean = false
    ) {
      val intent = Intent(context, TtsPlaybackService::class.java).apply {
        action = ACTION_START
        putExtra(EXTRA_BOOK_TITLE, bookTitle)
        putExtra(EXTRA_BOOK_AUTHOR, bookAuthor)
        putExtra(EXTRA_PAGE_NUMBER, pageNumber)
        putExtra(EXTRA_TOTAL_PAGES, totalPages)
        putExtra(EXTRA_PAGE_TEXT, pageText)
        putExtra(EXTRA_SPEECH_RATE, speechRate)
        putExtra(EXTRA_SPEECH_PITCH, speechPitch)
        putExtra(EXTRA_VOLUME_BOOST, volumeBoost)
        putExtra(EXTRA_VOICE_NAME, voiceName)
        putExtra(EXTRA_OFFLINE_ONLY, offlineOnly)
      }
      ContextCompat.startForegroundService(context, intent)
    }

    fun play(context: Context) {
      val intent = Intent(context, TtsPlaybackService::class.java).apply { action = ACTION_PLAY }
      ContextCompat.startForegroundService(context, intent)
    }

    fun pause(context: Context) {
      val intent = Intent(context, TtsPlaybackService::class.java).apply { action = ACTION_PAUSE }
      context.startService(intent)
    }

    fun playPause(context: Context) {
      val intent = Intent(context, TtsPlaybackService::class.java).apply { action = ACTION_PLAY_PAUSE }
      ContextCompat.startForegroundService(context, intent)
    }

    fun nextSentence(context: Context) {
      val intent = Intent(context, TtsPlaybackService::class.java).apply { action = ACTION_NEXT }
      context.startService(intent)
    }

    fun prevSentence(context: Context) {
      val intent = Intent(context, TtsPlaybackService::class.java).apply { action = ACTION_PREV }
      context.startService(intent)
    }

    fun stop(context: Context) {
      val intent = Intent(context, TtsPlaybackService::class.java).apply { action = ACTION_STOP }
      context.startService(intent)
    }

    fun updateVoiceSettings(
      context: Context,
      speechRate: Float? = null,
      speechPitch: Float? = null,
      volumeBoost: Float? = null,
      voiceName: String? = null,
      offlineOnly: Boolean? = null
    ) {
      val intent = Intent(context, TtsPlaybackService::class.java).apply {
        action = ACTION_UPDATE_SETTINGS
        speechRate?.let { putExtra(EXTRA_SPEECH_RATE, it) }
        speechPitch?.let { putExtra(EXTRA_SPEECH_PITCH, it) }
        volumeBoost?.let { putExtra(EXTRA_VOLUME_BOOST, it) }
        voiceName?.let { putExtra(EXTRA_VOICE_NAME, it) }
        offlineOnly?.let { putExtra(EXTRA_OFFLINE_ONLY, it) }
      }
      context.startService(intent)
    }

    fun previewVoice(
      context: Context,
      sampleText: String,
      speechRate: Float,
      speechPitch: Float,
      volumeBoost: Float = 1.0f
    ) {
      val intent = Intent(context, TtsPlaybackService::class.java).apply {
        action = ACTION_UPDATE_SETTINGS
        putExtra(EXTRA_PAGE_TEXT, sampleText)
        putExtra(EXTRA_SPEECH_RATE, speechRate)
        putExtra(EXTRA_SPEECH_PITCH, speechPitch)
        putExtra(EXTRA_VOLUME_BOOST, volumeBoost)
      }
      context.startService(intent)
    }

    fun installOfflineTtsData(context: Context) {
      val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      try {
        context.startActivity(intent)
      } catch (e: Exception) {
        Log.e(TAG, "Cannot launch ACTION_INSTALL_TTS_DATA", e)
      }
    }
  }

  private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
  private var tts: TextToSpeech? = null
  private var isTtsReady = false

  private lateinit var mediaSession: MediaSession
  private lateinit var notificationManager: NotificationManager

  private var sentences: List<String> = emptyList()
  private var sentenceIndex = 0
  private var currentRate = 1.0f
  private var currentPitch = 1.0f
  private var currentVolumeBoost = 1.0f
  private var currentVoiceName = ""
  private var isOfflineOnly = false
  private var loudnessEnhancer: LoudnessEnhancer? = null
  private var pendingStartText: String? = null
  private var settingsRestartJob: Job? = null

  private fun applyVolumeBoost(boost: Float) {
    currentVolumeBoost = boost.coerceIn(1.0f, 3.0f)
    try {
      val gainMilliBels = ((currentVolumeBoost - 1.0f) * 1000f).toInt().coerceIn(0, 2000)
      if (loudnessEnhancer == null && gainMilliBels > 0) {
        loudnessEnhancer = LoudnessEnhancer(0)
      }
      loudnessEnhancer?.apply {
        setTargetGain(gainMilliBels)
        enabled = (gainMilliBels > 0)
      }
    } catch (e: Exception) {
      Log.w(TAG, "LoudnessEnhancer volume boost unavailable", e)
    }
  }

  private fun applyVoiceSelection(voiceName: String) {
    currentVoiceName = voiceName
    try {
      val voices = tts?.voices.orEmpty()
      val candidate = when {
        voiceName.isNotBlank() -> voices.firstOrNull {
          it.name == voiceName && (!isOfflineOnly || !it.isNetworkConnectionRequired)
        }
        isOfflineOnly -> voices.firstOrNull {
          !it.isNetworkConnectionRequired && it.locale.language == Locale.getDefault().language
        } ?: voices.firstOrNull { !it.isNetworkConnectionRequired }
        else -> null
      }
      if (candidate != null) {
        tts?.voice = candidate
      }
    } catch (e: Exception) {
      Log.w(TAG, "Setting TTS voice failed: $voiceName", e)
    }
  }

  private fun populateDiscoveredVoices() {
    try {
      val list = tts?.voices
        ?.filter { !isOfflineOnly || !it.isNetworkConnectionRequired }
        ?.sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.locale.displayName }, { it.name }))
        ?.take(30)
        ?.map { voice ->
          val qualityLabel = when {
            voice.quality >= android.speech.tts.Voice.QUALITY_VERY_HIGH -> "Studio"
            voice.quality >= android.speech.tts.Voice.QUALITY_HIGH -> "High"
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
      setDiscoveredVoices(list)
    } catch (e: Exception) {
      Log.w(TAG, "Unable to enumerate TTS voices", e)
    }
  }

  override fun onCreate() {
    super.onCreate()
    notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    createNotificationChannel()
    setupMediaSession()
    tts = TextToSpeech(applicationContext, this)
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onInit(status: Int) {
    if (status == TextToSpeech.SUCCESS) {
      isTtsReady = true
      tts?.language = Locale.getDefault()
      populateDiscoveredVoices()
      applyVoiceSelection(currentVoiceName)
      tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
          _isPlaying.value = true
          updatePlaybackState()
          updateNotification()
        }

        override fun onDone(utteranceId: String?) {
          serviceScope.launch {
            if (sentenceIndex < sentences.size - 1) {
              sentenceIndex++
              speakCurrentSentence()
            } else {
              // Page completed
              _isPlaying.value = false
              updatePlaybackState()
              updateNotification()
              onPageFinishedListener?.invoke()
            }
          }
        }

        override fun onError(utteranceId: String?) {
          _isPlaying.value = false
          updatePlaybackState()
          updateNotification()
        }
      })

      // If text was queued before TTS completed init, speak it now
      pendingStartText?.let { text ->
        pendingStartText = null
        loadAndSpeakPage(text, 0)
      }
    } else {
      Log.e(TAG, "TextToSpeech init failed with code $status")
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_START -> {
        val title = intent.getStringExtra(EXTRA_BOOK_TITLE) ?: "TV Reader Book"
        val author = intent.getStringExtra(EXTRA_BOOK_AUTHOR) ?: "Unknown Author"
        val page = intent.getIntExtra(EXTRA_PAGE_NUMBER, 1)
        val total = intent.getIntExtra(EXTRA_TOTAL_PAGES, 1)
        val text = intent.getStringExtra(EXTRA_PAGE_TEXT) ?: ""
        currentRate = intent.getFloatExtra(EXTRA_SPEECH_RATE, 1.0f)
        currentPitch = intent.getFloatExtra(EXTRA_SPEECH_PITCH, 1.0f)
        val boost = intent.getFloatExtra(EXTRA_VOLUME_BOOST, 1.0f)
        val voice = intent.getStringExtra(EXTRA_VOICE_NAME) ?: ""
        isOfflineOnly = intent.getBooleanExtra(EXTRA_OFFLINE_ONLY, isOfflineOnly)

        applyVolumeBoost(boost)
        applyVoiceSelection(voice)

        _bookTitle.value = title
        _bookAuthor.value = author
        _currentPage.value = page
        _totalPages.value = total

        updateMetadata()
        startForegroundWithNotification()

        if (isTtsReady) {
          loadAndSpeakPage(text, 0)
        } else {
          pendingStartText = text
        }
      }

      ACTION_PLAY -> resumePlayback()
      ACTION_PAUSE -> pausePlayback()
      ACTION_PLAY_PAUSE -> {
        if (_isPlaying.value) pausePlayback() else resumePlayback()
      }
      ACTION_NEXT -> advanceSentence()
      ACTION_PREV -> rewindSentence()
      ACTION_STOP -> stopPlaybackAndService()
      ACTION_UPDATE_SETTINGS -> {
        var settingsChanged = false
        if (intent.hasExtra(EXTRA_SPEECH_RATE)) {
          currentRate = intent.getFloatExtra(EXTRA_SPEECH_RATE, currentRate)
          tts?.setSpeechRate(currentRate)
          settingsChanged = true
        }
        if (intent.hasExtra(EXTRA_SPEECH_PITCH)) {
          currentPitch = intent.getFloatExtra(EXTRA_SPEECH_PITCH, currentPitch)
          tts?.setPitch(currentPitch)
          settingsChanged = true
        }
        if (intent.hasExtra(EXTRA_VOLUME_BOOST)) {
          val boost = intent.getFloatExtra(EXTRA_VOLUME_BOOST, currentVolumeBoost)
          applyVolumeBoost(boost)
          settingsChanged = true
        }
        if (intent.hasExtra(EXTRA_OFFLINE_ONLY)) {
          isOfflineOnly = intent.getBooleanExtra(EXTRA_OFFLINE_ONLY, isOfflineOnly)
          populateDiscoveredVoices()
          applyVoiceSelection(currentVoiceName)
          settingsChanged = true
        }
        if (intent.hasExtra(EXTRA_VOICE_NAME)) {
          val voice = intent.getStringExtra(EXTRA_VOICE_NAME) ?: ""
          applyVoiceSelection(voice)
          settingsChanged = true
        }
        val sample = intent.getStringExtra(EXTRA_PAGE_TEXT)
        if (!sample.isNullOrBlank()) {
          val previewParams = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
          }
          tts?.speak(sample, TextToSpeech.QUEUE_FLUSH, previewParams, "tv_reader_pitch_preview")
        } else if (settingsChanged) {
          updatePlaybackState()
          if (_isPlaying.value) {
            settingsRestartJob?.cancel()
            val immediate = intent.hasExtra(EXTRA_VOICE_NAME) || intent.hasExtra(EXTRA_OFFLINE_ONLY)
            settingsRestartJob = serviceScope.launch {
              if (!immediate) delay(180)
              if (_isPlaying.value) {
                speakCurrentSentence()
              }
            }
          }
        }
      }
    }

    return START_NOT_STICKY
  }

  private fun loadAndSpeakPage(text: String, startIndex: Int) {
    settingsRestartJob?.cancel()
    sentences = splitIntoSpeakableSentences(text)
    _totalSentences.value = sentences.size
    sentenceIndex = startIndex.coerceIn(0, sentences.lastIndex)
    speakCurrentSentence()
  }

  private fun speakCurrentSentence() {
    if (!isTtsReady || sentences.isEmpty() || sentenceIndex !in sentences.indices) return

    val sentence = sentences[sentenceIndex]
    _currentSentence.value = sentence
    _currentSentenceIndex.value = sentenceIndex
    _isPlaying.value = true

    tts?.setSpeechRate(currentRate)
    tts?.setPitch(currentPitch)

    val params = Bundle().apply {
      putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
    }
    tts?.speak(sentence, TextToSpeech.QUEUE_FLUSH, params, "tv_reader_sent_$sentenceIndex")
    updatePlaybackState()
    updateNotification()
  }

  private fun resumePlayback() {
    if (sentences.isNotEmpty() && sentenceIndex in sentences.indices) {
      speakCurrentSentence()
    }
  }

  private fun pausePlayback() {
    tts?.stop()
    _isPlaying.value = false
    updatePlaybackState()
    updateNotification()
  }

  private fun advanceSentence() {
    if (sentenceIndex < sentences.size - 1) {
      sentenceIndex++
      speakCurrentSentence()
    }
  }

  private fun rewindSentence() {
    if (sentenceIndex > 0) {
      sentenceIndex--
      speakCurrentSentence()
    }
  }

  private fun stopPlaybackAndService() {
    settingsRestartJob?.cancel()
    pendingStartText = null
    tts?.stop()
    _isPlaying.value = false
    _currentSentence.value = ""
    _currentSentenceIndex.value = 0
    _totalSentences.value = 0
    mediaSession.isActive = false
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun setupMediaSession() {
    mediaSession = MediaSession(applicationContext, "TVReaderMediaSession").apply {
      setCallback(object : MediaSession.Callback() {
        override fun onPlay() { resumePlayback() }
        override fun onPause() { pausePlayback() }
        override fun onSkipToNext() { advanceSentence() }
        override fun onSkipToPrevious() { rewindSentence() }
        override fun onStop() { stopPlaybackAndService() }
      })
      isActive = true
    }
    updatePlaybackState()
    updateMetadata()
  }

  private fun updatePlaybackState() {
    val state = if (_isPlaying.value) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
    val playbackState = PlaybackState.Builder()
      .setActions(
        PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_STOP
      )
      .setState(state, sentenceIndex.toLong(), currentRate)
      .build()

    mediaSession.setPlaybackState(playbackState)
  }

  private fun updateMetadata() {
    val metadata = MediaMetadata.Builder()
      .putString(MediaMetadata.METADATA_KEY_TITLE, _bookTitle.value.ifBlank { "TV Reader" })
      .putString(MediaMetadata.METADATA_KEY_ARTIST, _bookAuthor.value.ifBlank { "Narration Engine" })
      .putString(MediaMetadata.METADATA_KEY_ALBUM, "TV Reader • Page ${_currentPage.value}")
      .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, _currentSentence.value)
      .build()

    mediaSession.setMetadata(metadata)
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        "E-Book Narration",
        NotificationManager.IMPORTANCE_LOW
      ).apply {
        description = "Background speech synthesis controls and reading updates"
        setShowBadge(false)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      }
      notificationManager.createNotificationChannel(channel)
    }
  }

  private fun buildMediaNotification(): Notification {
    val isReading = _isPlaying.value

    val openAppIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
      this,
      0,
      openAppIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val prevIntent = Intent(this, TtsPlaybackService::class.java).apply { action = ACTION_PREV }
    val prevPending = PendingIntent.getService(this, 1, prevIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    val playPauseIntent = Intent(this, TtsPlaybackService::class.java).apply { action = ACTION_PLAY_PAUSE }
    val playPausePending = PendingIntent.getService(this, 2, playPauseIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    val nextIntent = Intent(this, TtsPlaybackService::class.java).apply { action = ACTION_NEXT }
    val nextPending = PendingIntent.getService(this, 3, nextIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    val stopIntent = Intent(this, TtsPlaybackService::class.java).apply { action = ACTION_STOP }
    val stopPending = PendingIntent.getService(this, 4, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    val mediaStyle = Notification.MediaStyle()
      .setMediaSession(mediaSession.sessionToken)
      .setShowActionsInCompactView(0, 1, 2)

    val playPauseIcon = if (isReading) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
    val playPauseText = if (isReading) "Pause" else "Play"

    val builder = Notification.Builder(this, CHANNEL_ID)
      .setStyle(mediaStyle)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(_bookTitle.value.ifBlank { "TV Reader Narration" })
      .setContentText(_currentSentence.value.ifBlank { "Page ${_currentPage.value} of ${_totalPages.value}" })
      .setSubText("Page ${_currentPage.value} • ${_bookAuthor.value}")
      .setContentIntent(contentPendingIntent)
      .setOngoing(isReading)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .addAction(Notification.Action.Builder(android.R.drawable.ic_media_previous, "Previous", prevPending).build())
      .addAction(Notification.Action.Builder(playPauseIcon, playPauseText, playPausePending).build())
      .addAction(Notification.Action.Builder(android.R.drawable.ic_media_next, "Next", nextPending).build())
      .addAction(Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPending).build())

    return builder.build()
  }

  private fun startForegroundWithNotification() {
    val notification = buildMediaNotification()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun updateNotification() {
    val notification = buildMediaNotification()
    notificationManager.notify(NOTIFICATION_ID, notification)
  }

  override fun onDestroy() {
    super.onDestroy()
    try {
      loudnessEnhancer?.enabled = false
      loudnessEnhancer?.release()
    } catch (_: Exception) {}
    loudnessEnhancer = null
    tts?.stop()
    tts?.shutdown()
    tts = null
    mediaSession.isActive = false
    mediaSession.release()
  }
}
