package com.example.data.cloud

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.ReadingPositionEntity
import com.example.data.model.Book
import com.example.data.model.BookFormat
import com.example.data.model.BookSourceType
import com.example.data.model.Bookmark
import com.example.data.model.Highlight
import com.example.data.model.HighlightColor
import com.example.data.repository.BookRepository
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class UserAccountProfileDto(
  val userId: String = "",
  val email: String = "",
  val displayName: String = "",
  val photoUrl: String = "",
  val deviceName: String = "",
  val lastSyncTimestamp: Long = 0L,
  val syncedBooksCount: Long = 0L,
  val syncedBookmarksCount: Long = 0L,
  val syncedPositionsCount: Long = 0L,
  val syncedHighlightsCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLibraryBookDto(
  val userId: String = "",
  val bookId: String = "",
  val title: String = "",
  val author: String = "",
  val format: String = BookFormat.EPUB.name,
  val source: String = BookSourceType.LOCAL.name,
  val sourceDetails: String = "",
  val fileUri: String = "",
  val fileSize: Long = 0L,
  val coverColorHex: String = "#1E293B",
  val currentPage: Long = 1L,
  val totalPages: Long = 1L,
  val progress: Double = 0.0,
  val lastReadTimestamp: Long = 0L,
  val synopsis: String = "",
  val series: String = "",
  val seriesIndex: Long = 0L,
  val genres: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBookmarkDto(
  val userId: String = "",
  val bookId: String = "",
  val page: Long = 1L,
  val title: String = "",
  val previewSnippet: String = "",
  val note: String = "",
  val timestamp: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudReadingPositionDto(
  val userId: String = "",
  val bookId: String = "",
  val filePath: String = "",
  val lastPage: Long = 1L,
  val totalPages: Long = 1L,
  val progressPercentage: Double = 0.0,
  val lastReadTimestamp: Long = 0L,
  val finished: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudHighlightDto(
  val userId: String = "",
  val bookId: String = "",
  val bookTitle: String = "",
  val page: Long = 1L,
  val textSnippet: String = "",
  val note: String = "",
  val color: String = HighlightColor.YELLOW.name,
  val chapterTitle: String = "",
  val timestamp: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudSyncStatus(
  val isSyncing: Boolean = false,
  val lastSyncedTimestamp: Long = 0L,
  val lastSyncSummary: String = "Cloud Firestore ready for multi-device sync",
  val totalSyncedItems: Int = 0,
  val syncedBooksCount: Int = 0,
  val syncedBookmarksCount: Int = 0,
  val syncedPositionsCount: Int = 0,
  val syncedHighlightsCount: Int = 0,
  val isCloudConnected: Boolean = false,
  val accountUid: String = "",
  val accountEmail: String = "",
  val accountDisplayName: String = "",
  val accountPhotoUrl: String = "",
  val errorMessage: String? = null
)

class CloudSyncManager(
  private val context: Context,
  private val repository: BookRepository,
  private val database: AppDatabase,
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
    context.applicationContext.getString(R.string.firestore_database_id)
  ),
  private val auth: FirebaseAuth = Firebase.auth
) {

  companion object {
    private const val TAG = "TVReader_CloudSync"
    private const val KEY_LAST_SYNC = "last_sync_timestamp"
  }

  private val safeUserKey = repository.userId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
  private val prefsName = if (safeUserKey.isBlank()) "tv_reader_cloud_sync" else "tv_reader_cloud_sync_$safeUserKey"
  private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

  private var profileListener: ListenerRegistration? = null
  private var libraryBooksListener: ListenerRegistration? = null
  private var bookmarkListener: ListenerRegistration? = null
  private var positionListener: ListenerRegistration? = null
  private var highlightListener: ListenerRegistration? = null

  private val _syncStatus = MutableStateFlow(initialStatus())
  val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

  private fun initialStatus(): CloudSyncStatus {
    val lastTs = prefs.getLong(KEY_LAST_SYNC, 0L)
    val user = auth.currentUser
    return CloudSyncStatus(
      lastSyncedTimestamp = lastTs,
      lastSyncSummary = when {
        user == null -> "Local Guest Mode • Sign in optionally in Settings for cloud sync"
        lastTs > 0L -> "Last synced: " + SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(lastTs))
        else -> "Connected to personal Firebase account"
      },
      isCloudConnected = user != null,
      accountUid = user?.uid.orEmpty(),
      accountEmail = user?.email.orEmpty(),
      accountDisplayName = user?.displayName.orEmpty(),
      accountPhotoUrl = user?.photoUrl?.toString().orEmpty()
    )
  }

  private fun requireUserId(): String {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank()) {
      throw IllegalStateException("Google Sign-In is required before accessing Cloud Firestore.")
    }
    return uid
  }

  fun startRealtimeListeners(userId: String) {
    detachListeners()
    val user = auth.currentUser ?: return
    if (user.uid != userId || userId.isBlank()) return

    _syncStatus.value = _syncStatus.value.copy(
      isCloudConnected = true,
      accountUid = user.uid,
      accountEmail = user.email.orEmpty(),
      accountDisplayName = user.displayName.orEmpty(),
      accountPhotoUrl = user.photoUrl?.toString().orEmpty()
    )

    val userRoot = firestore.collection("users").document(userId)

    profileListener = userRoot.addSnapshotListener { snapshot, error ->
      if (error != null) {
        handleFirestoreError(error, OperationType.GET, "users/$userId")
        return@addSnapshotListener
      }
      if (snapshot != null && snapshot.exists()) {
        val dto = snapshot.toObject(UserAccountProfileDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (dto != null) {
          val syncedTs = dto.lastSyncTimestamp.coerceAtLeast(_syncStatus.value.lastSyncedTimestamp)
          if (syncedTs > 0L) {
            prefs.edit().putLong(KEY_LAST_SYNC, syncedTs).apply()
          }
          _syncStatus.value = _syncStatus.value.copy(
            lastSyncedTimestamp = syncedTs,
            syncedBooksCount = dto.syncedBooksCount.toInt(),
            syncedBookmarksCount = dto.syncedBookmarksCount.toInt(),
            syncedPositionsCount = dto.syncedPositionsCount.toInt(),
            syncedHighlightsCount = dto.syncedHighlightsCount.toInt(),
            accountDisplayName = dto.displayName.ifBlank { user.displayName.orEmpty() },
            accountEmail = dto.email.ifBlank { user.email.orEmpty() }
          )
        }
      }
    }

    val libraryPath = "users/$userId/library_books"
    libraryBooksListener = userRoot.collection("library_books")
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.LIST, libraryPath)
          _syncStatus.value = _syncStatus.value.copy(
            errorMessage = error.localizedMessage ?: "Failed listening to cloud library"
          )
          return@addSnapshotListener
        }
        snapshot?.let { qs ->
          val remoteBooks = qs.documents.mapNotNull { doc ->
            val dto = doc.toObject(CloudLibraryBookDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?: return@mapNotNull null
            Book(
              id = doc.id,
              title = dto.title.ifBlank { "Untitled Book" },
              author = dto.author.ifBlank { "Unknown Author" },
              format = enumValues<BookFormat>().firstOrNull { it.name == dto.format } ?: BookFormat.EPUB,
              fileUri = dto.fileUri,
              fileSize = dto.fileSize.coerceAtLeast(0L),
              coverColorHex = dto.coverColorHex.ifBlank { "#1E293B" },
              currentPage = dto.currentPage.toInt().coerceAtLeast(1),
              totalPages = dto.totalPages.toInt().coerceAtLeast(1),
              progress = dto.progress.toFloat().coerceIn(0f, 1f),
              lastReadTimestamp = dto.lastReadTimestamp,
              source = enumValues<BookSourceType>().firstOrNull { it.name == dto.source } ?: BookSourceType.LOCAL,
              sourceDetails = dto.sourceDetails,
              synopsis = dto.synopsis,
              series = dto.series,
              seriesIndex = dto.seriesIndex.toInt().coerceAtLeast(0),
              genres = dto.genres
            )
          }
          if (remoteBooks.isNotEmpty()) {
            repository.mergeBooksFromCloud(remoteBooks)
          }
        }
      }

    val bookmarksPath = "users/$userId/bookmarks"
    bookmarkListener = userRoot.collection("bookmarks")
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.LIST, bookmarksPath)
          _syncStatus.value = _syncStatus.value.copy(
            errorMessage = error.localizedMessage ?: "Failed listening to cloud bookmarks"
          )
          return@addSnapshotListener
        }
        snapshot?.let { qs ->
          val remoteBookmarks = qs.documents.mapNotNull { doc ->
            val dto = doc.toObject(CloudBookmarkDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?: return@mapNotNull null
            Bookmark(
              id = doc.id,
              bookId = dto.bookId,
              page = dto.page.toInt().coerceAtLeast(1),
              title = dto.title,
              previewSnippet = dto.previewSnippet,
              note = dto.note,
              timestamp = dto.timestamp
            )
          }
          if (remoteBookmarks.isNotEmpty()) {
            repository.mergeBookmarksFromCloud(remoteBookmarks)
          }
        }
      }

    val positionsPath = "users/$userId/reading_positions"
    positionListener = userRoot.collection("reading_positions")
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.LIST, positionsPath)
          _syncStatus.value = _syncStatus.value.copy(
            errorMessage = error.localizedMessage ?: "Failed listening to reading progress"
          )
          return@addSnapshotListener
        }
        snapshot?.let { qs ->
          val remotePositions = qs.documents.mapNotNull { doc ->
            val dto = doc.toObject(CloudReadingPositionDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?: return@mapNotNull null
            ReadingPositionEntity(
              bookId = doc.id,
              filePath = dto.filePath,
              lastPage = dto.lastPage.toInt().coerceAtLeast(1),
              totalPages = dto.totalPages.toInt().coerceAtLeast(1),
              progressPercentage = dto.progressPercentage.toFloat().coerceIn(0f, 100f),
              lastReadTimestamp = dto.lastReadTimestamp,
              isFinished = dto.finished
            )
          }
          if (remotePositions.isNotEmpty()) {
            repository.mergeReadingPositionsFromCloud(remotePositions)
          }
        }
      }

    val highlightsPath = "users/$userId/highlights"
    highlightListener = userRoot.collection("highlights")
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.LIST, highlightsPath)
          _syncStatus.value = _syncStatus.value.copy(
            errorMessage = error.localizedMessage ?: "Failed listening to cloud highlights"
          )
          return@addSnapshotListener
        }
        snapshot?.let { qs ->
          val remoteHighlights = qs.documents.mapNotNull { doc ->
            val dto = doc.toObject(CloudHighlightDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?: return@mapNotNull null
            Highlight(
              id = doc.id,
              bookId = dto.bookId,
              bookTitle = dto.bookTitle,
              page = dto.page.toInt().coerceAtLeast(1),
              textSnippet = dto.textSnippet,
              note = dto.note,
              color = enumValues<HighlightColor>().firstOrNull { it.name == dto.color } ?: HighlightColor.YELLOW,
              timestamp = dto.timestamp,
              chapterTitle = dto.chapterTitle
            )
          }
          if (remoteHighlights.isNotEmpty()) {
            repository.mergeHighlightsFromCloud(remoteHighlights)
          }
        }
      }
  }

  fun detachListeners() {
    profileListener?.remove()
    profileListener = null
    libraryBooksListener?.remove()
    libraryBooksListener = null
    bookmarkListener?.remove()
    bookmarkListener = null
    positionListener?.remove()
    positionListener = null
    highlightListener?.remove()
    highlightListener = null
  }

  /**
   * Bidirectional Cloud Firestore sync for library books, bookmarks, reading positions,
   * highlights/notes, and the user's personal account sync profile.
   */
  suspend fun performCloudSync(): Result<CloudSyncStatus> = withContext(Dispatchers.IO) {
    if (repository.generalSettings.value.isOfflineMode) {
      val offlineStatus = _syncStatus.value.copy(
        isSyncing = false,
        lastSyncSummary = "Cloud sync paused: Force Offline Mode is enabled.",
        errorMessage = null
      )
      _syncStatus.value = offlineStatus
      return@withContext Result.failure(IllegalStateException("Offline Mode enabled"))
    }

    val uid = try {
      requireUserId()
    } catch (e: IllegalStateException) {
      _syncStatus.value = _syncStatus.value.copy(
        isSyncing = false,
        isCloudConnected = false,
        lastSyncSummary = "Sign in with Google required to sync with Cloud Firestore.",
        errorMessage = e.message
      )
      return@withContext Result.failure(e)
    }

    val currentUser = auth.currentUser!!
    val displayAccount = currentUser.email ?: uid
    val displayName = currentUser.displayName.orEmpty().ifBlank { displayAccount }
    val photoUrl = currentUser.photoUrl?.toString().orEmpty()

    _syncStatus.value = _syncStatus.value.copy(
      isSyncing = true,
      isCloudConnected = true,
      accountUid = uid,
      accountEmail = displayAccount,
      accountDisplayName = displayName,
      accountPhotoUrl = photoUrl,
      errorMessage = null
    )

    try {
      val userRoot = firestore.collection("users").document(uid)
      val localBooks = repository.books.value
      val localBookmarks = repository.bookmarks.first()
      val localPositions = repository.readingPositions.first()
      val localHighlights = repository.highlights.value

      // 1. Push library catalog metadata to /users/{uid}/library_books
      val existingBookIds = try {
        userRoot.collection("library_books").get().await().documents.map { it.id }.toSet()
      } catch (e: Exception) {
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "users/$uid/library_books")
        throw e
      }

      for (book in localBooks) {
        val docId = sanitizeDocId(book.id)
        val path = "users/$uid/library_books/$docId"
        val docRef = userRoot.collection("library_books").document(docId)
        val safeTotal = book.totalPages.coerceIn(1, 100000)
        val safePage = book.currentPage.coerceIn(1, 100000)
        val safeProgress = book.progress.toDouble().coerceIn(0.0, 1.0)
        val safeGenres = book.genres.map { it.take(48) }.filter { it.isNotBlank() }.take(10)
        try {
          if (docId in existingBookIds) {
            docRef.update(
              mapOf(
                "title" to book.title.ifBlank { "Untitled Book" }.take(300),
                "author" to book.author.take(200),
                "format" to book.format.name.take(20),
                "source" to book.source.name.take(30),
                "sourceDetails" to book.sourceDetails.take(500),
                "fileUri" to book.fileUri.take(600),
                "fileSize" to book.fileSize.coerceAtLeast(0L),
                "coverColorHex" to book.coverColorHex.take(20),
                "currentPage" to safePage,
                "totalPages" to safeTotal,
                "progress" to safeProgress,
                "lastReadTimestamp" to book.lastReadTimestamp.coerceAtLeast(0L),
                "synopsis" to book.synopsis.take(2000),
                "series" to book.series.take(200),
                "seriesIndex" to book.seriesIndex.coerceAtLeast(0),
                "genres" to safeGenres,
                "updatedAt" to FieldValue.serverTimestamp()
              )
            ).await()
          } else {
            docRef.set(
              mapOf(
                "userId" to uid,
                "bookId" to docId,
                "title" to book.title.ifBlank { "Untitled Book" }.take(300),
                "author" to book.author.take(200),
                "format" to book.format.name.take(20),
                "source" to book.source.name.take(30),
                "sourceDetails" to book.sourceDetails.take(500),
                "fileUri" to book.fileUri.take(600),
                "fileSize" to book.fileSize.coerceAtLeast(0L),
                "coverColorHex" to book.coverColorHex.take(20),
                "currentPage" to safePage,
                "totalPages" to safeTotal,
                "progress" to safeProgress,
                "lastReadTimestamp" to book.lastReadTimestamp.coerceAtLeast(0L),
                "synopsis" to book.synopsis.take(2000),
                "series" to book.series.take(200),
                "seriesIndex" to book.seriesIndex.coerceAtLeast(0),
                "genres" to safeGenres,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
              )
            ).await()
          }
        } catch (e: Exception) {
          if (e is CancellationException) throw e
          handleFirestoreError(e, if (docId in existingBookIds) OperationType.UPDATE else OperationType.CREATE, path)
          throw e
        }
      }

      // 2. Push bookmarks cleanly (preserving immutable createdAt/userId)
      val existingBookmarkIds = try {
        userRoot.collection("bookmarks").get().await().documents.map { it.id }.toSet()
      } catch (e: Exception) {
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "users/$uid/bookmarks")
        throw e
      }

      for (bm in localBookmarks) {
        val docId = sanitizeDocId(bm.id)
        val path = "users/$uid/bookmarks/$docId"
        val docRef = userRoot.collection("bookmarks").document(docId)
        try {
          if (docId in existingBookmarkIds) {
            docRef.update(
              mapOf(
                "bookId" to sanitizeDocId(bm.bookId),
                "page" to bm.page.coerceIn(1, 100000),
                "title" to bm.title.take(200),
                "previewSnippet" to bm.previewSnippet.take(500),
                "note" to bm.note.take(1000),
                "timestamp" to bm.timestamp.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
              )
            ).await()
          } else {
            docRef.set(
              mapOf(
                "userId" to uid,
                "bookId" to sanitizeDocId(bm.bookId),
                "page" to bm.page.coerceIn(1, 100000),
                "title" to bm.title.take(200),
                "previewSnippet" to bm.previewSnippet.take(500),
                "note" to bm.note.take(1000),
                "timestamp" to bm.timestamp.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
              )
            ).await()
          }
        } catch (e: Exception) {
          if (e is CancellationException) throw e
          handleFirestoreError(e, if (docId in existingBookmarkIds) OperationType.UPDATE else OperationType.CREATE, path)
          throw e
        }
      }

      // 3. Push reading positions
      val existingPositionIds = try {
        userRoot.collection("reading_positions").get().await().documents.map { it.id }.toSet()
      } catch (e: Exception) {
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "users/$uid/reading_positions")
        throw e
      }

      for (pos in localPositions) {
        val docId = sanitizeDocId(pos.bookId)
        val path = "users/$uid/reading_positions/$docId"
        val docRef = userRoot.collection("reading_positions").document(docId)
        val safeTotal = pos.totalPages.coerceIn(1, 100000)
        val safeLast = pos.lastPage.coerceIn(1, 100000)
        val safePct = pos.progressPercentage.toDouble().coerceIn(0.0, 100.0)
        try {
          if (docId in existingPositionIds) {
            docRef.update(
              mapOf(
                "filePath" to pos.filePath.take(500),
                "lastPage" to safeLast,
                "totalPages" to safeTotal,
                "progressPercentage" to safePct,
                "lastReadTimestamp" to pos.lastReadTimestamp.coerceAtLeast(0L),
                "finished" to pos.isFinished,
                "updatedAt" to FieldValue.serverTimestamp()
              )
            ).await()
          } else {
            docRef.set(
              mapOf(
                "userId" to uid,
                "bookId" to docId,
                "filePath" to pos.filePath.take(500),
                "lastPage" to safeLast,
                "totalPages" to safeTotal,
                "progressPercentage" to safePct,
                "lastReadTimestamp" to pos.lastReadTimestamp.coerceAtLeast(0L),
                "finished" to pos.isFinished,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
              )
            ).await()
          }
        } catch (e: Exception) {
          if (e is CancellationException) throw e
          handleFirestoreError(e, if (docId in existingPositionIds) OperationType.UPDATE else OperationType.CREATE, path)
          throw e
        }
      }

      // 4. Push highlights & notes
      val existingHighlightIds = try {
        userRoot.collection("highlights").get().await().documents.map { it.id }.toSet()
      } catch (e: Exception) {
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "users/$uid/highlights")
        throw e
      }

      for (hl in localHighlights) {
        val docId = sanitizeDocId(hl.id)
        val path = "users/$uid/highlights/$docId"
        val docRef = userRoot.collection("highlights").document(docId)
        try {
          if (docId in existingHighlightIds) {
            docRef.update(
              mapOf(
                "bookId" to sanitizeDocId(hl.bookId),
                "bookTitle" to hl.bookTitle.take(300),
                "page" to hl.page.coerceIn(1, 100000),
                "textSnippet" to hl.textSnippet.take(1000),
                "note" to hl.note.take(2000),
                "color" to hl.color.name,
                "chapterTitle" to hl.chapterTitle.take(200),
                "timestamp" to hl.timestamp.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
              )
            ).await()
          } else {
            docRef.set(
              mapOf(
                "userId" to uid,
                "bookId" to sanitizeDocId(hl.bookId),
                "bookTitle" to hl.bookTitle.take(300),
                "page" to hl.page.coerceIn(1, 100000),
                "textSnippet" to hl.textSnippet.take(1000),
                "note" to hl.note.take(2000),
                "color" to hl.color.name,
                "chapterTitle" to hl.chapterTitle.take(200),
                "timestamp" to hl.timestamp.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
              )
            ).await()
          }
        } catch (e: Exception) {
          if (e is CancellationException) throw e
          handleFirestoreError(e, if (docId in existingHighlightIds) OperationType.UPDATE else OperationType.CREATE, path)
          throw e
        }
      }

      // 5. Pull & merge latest remote documents back into Repository / Room
      val pulledBooks = userRoot.collection("library_books").get().await().documents.mapNotNull { doc ->
        val dto = doc.toObject(CloudLibraryBookDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return@mapNotNull null
        Book(
          id = doc.id,
          title = dto.title.ifBlank { "Untitled Book" },
          author = dto.author.ifBlank { "Unknown Author" },
          format = enumValues<BookFormat>().firstOrNull { it.name == dto.format } ?: BookFormat.EPUB,
          fileUri = dto.fileUri,
          fileSize = dto.fileSize.coerceAtLeast(0L),
          coverColorHex = dto.coverColorHex.ifBlank { "#1E293B" },
          currentPage = dto.currentPage.toInt().coerceAtLeast(1),
          totalPages = dto.totalPages.toInt().coerceAtLeast(1),
          progress = dto.progress.toFloat().coerceIn(0f, 1f),
          lastReadTimestamp = dto.lastReadTimestamp,
          source = enumValues<BookSourceType>().firstOrNull { it.name == dto.source } ?: BookSourceType.LOCAL,
          sourceDetails = dto.sourceDetails,
          synopsis = dto.synopsis,
          series = dto.series,
          seriesIndex = dto.seriesIndex.toInt().coerceAtLeast(0),
          genres = dto.genres
        )
      }
      if (pulledBooks.isNotEmpty()) {
        repository.mergeBooksFromCloud(pulledBooks)
      }

      val pulledBookmarks = userRoot.collection("bookmarks").get().await().documents.mapNotNull { doc ->
        val dto = doc.toObject(CloudBookmarkDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return@mapNotNull null
        Bookmark(
          id = doc.id,
          bookId = dto.bookId,
          page = dto.page.toInt().coerceAtLeast(1),
          title = dto.title,
          previewSnippet = dto.previewSnippet,
          note = dto.note,
          timestamp = dto.timestamp
        )
      }
      if (pulledBookmarks.isNotEmpty()) {
        repository.mergeBookmarksFromCloud(pulledBookmarks)
      }

      val pulledPositions = userRoot.collection("reading_positions").get().await().documents.mapNotNull { doc ->
        val dto = doc.toObject(CloudReadingPositionDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return@mapNotNull null
        ReadingPositionEntity(
          bookId = doc.id,
          filePath = dto.filePath,
          lastPage = dto.lastPage.toInt().coerceAtLeast(1),
          totalPages = dto.totalPages.toInt().coerceAtLeast(1),
          progressPercentage = dto.progressPercentage.toFloat().coerceIn(0f, 100f),
          lastReadTimestamp = dto.lastReadTimestamp,
          isFinished = dto.finished
        )
      }
      if (pulledPositions.isNotEmpty()) {
        repository.mergeReadingPositionsFromCloud(pulledPositions)
      }

      val pulledHighlights = userRoot.collection("highlights").get().await().documents.mapNotNull { doc ->
        val dto = doc.toObject(CloudHighlightDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return@mapNotNull null
        Highlight(
          id = doc.id,
          bookId = dto.bookId,
          bookTitle = dto.bookTitle,
          page = dto.page.toInt().coerceAtLeast(1),
          textSnippet = dto.textSnippet,
          note = dto.note,
          color = enumValues<HighlightColor>().firstOrNull { it.name == dto.color } ?: HighlightColor.YELLOW,
          timestamp = dto.timestamp,
          chapterTitle = dto.chapterTitle
        )
      }
      if (pulledHighlights.isNotEmpty()) {
        repository.mergeHighlightsFromCloud(pulledHighlights)
      }

      val now = System.currentTimeMillis()
      val profileExists = runCatching { userRoot.get().await().exists() }.getOrDefault(false)
      try {
        if (profileExists) {
          userRoot.update(
            mapOf(
              "email" to displayAccount.take(320),
              "displayName" to displayName.take(200),
              "photoUrl" to photoUrl.take(500),
              "deviceName" to android.os.Build.MODEL.take(120),
              "lastSyncTimestamp" to now,
              "syncedBooksCount" to pulledBooks.size,
              "syncedBookmarksCount" to pulledBookmarks.size,
              "syncedPositionsCount" to pulledPositions.size,
              "syncedHighlightsCount" to pulledHighlights.size,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          ).await()
        } else {
          userRoot.set(
            mapOf(
              "userId" to uid,
              "email" to displayAccount.take(320),
              "displayName" to displayName.take(200),
              "photoUrl" to photoUrl.take(500),
              "deviceName" to android.os.Build.MODEL.take(120),
              "lastSyncTimestamp" to now,
              "syncedBooksCount" to pulledBooks.size,
              "syncedBookmarksCount" to pulledBookmarks.size,
              "syncedPositionsCount" to pulledPositions.size,
              "syncedHighlightsCount" to pulledHighlights.size,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp()
            )
          ).await()
        }
      } catch (e: Exception) {
        if (e is CancellationException) throw e
        handleFirestoreError(e, if (profileExists) OperationType.UPDATE else OperationType.CREATE, "users/$uid")
        throw e
      }

      writeLocalBackupSnapshot(displayAccount, localBooks, localBookmarks, localPositions, localHighlights)
      prefs.edit().putLong(KEY_LAST_SYNC, now).apply()

      val totalItems = pulledBooks.size + pulledBookmarks.size + pulledPositions.size + pulledHighlights.size
      val summary = "Synced ${pulledBooks.size} books, ${pulledBookmarks.size} bookmarks, ${pulledPositions.size} positions, ${pulledHighlights.size} notes."

      val updatedStatus = CloudSyncStatus(
        isSyncing = false,
        lastSyncedTimestamp = now,
        lastSyncSummary = summary,
        totalSyncedItems = totalItems,
        syncedBooksCount = pulledBooks.size,
        syncedBookmarksCount = pulledBookmarks.size,
        syncedPositionsCount = pulledPositions.size,
        syncedHighlightsCount = pulledHighlights.size,
        isCloudConnected = true,
        accountUid = uid,
        accountEmail = displayAccount,
        accountDisplayName = displayName,
        accountPhotoUrl = photoUrl,
        errorMessage = null
      )
      _syncStatus.value = updatedStatus
      Log.i(TAG, summary)
      Result.success(updatedStatus)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val root = generateSequence<Throwable>(e) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull() ?: e
      Log.e(TAG, "Cloud Firestore sync failed", root)
      _syncStatus.value = _syncStatus.value.copy(
        isSyncing = false,
        errorMessage = root.localizedMessage ?: "Cloud Firestore sync failed",
        lastSyncSummary = "Cloud sync error: ${root.localizedMessage ?: "Network or permission error"}"
      )
      Result.failure(root)
    }
  }

  private fun writeLocalBackupSnapshot(
    accountEmail: String,
    books: List<Book>,
    bookmarks: List<Bookmark>,
    positions: List<ReadingPositionEntity>,
    highlights: List<Highlight>
  ) {
    runCatching {
      val syncSnapshot = JSONObject().apply {
        put("version", 4)
        put("syncedAt", System.currentTimeMillis())
        put("deviceId", android.os.Build.MODEL)
        put("account", accountEmail)
        put("books", JSONArray().apply {
          books.forEach { b ->
            put(JSONObject().apply {
              put("id", b.id)
              put("title", b.title)
              put("author", b.author)
              put("format", b.format.name)
              put("source", b.source.name)
              put("progress", b.progress.toDouble())
            })
          }
        })
        put("bookmarks", JSONArray().apply {
          bookmarks.forEach { bm ->
            put(JSONObject().apply {
              put("id", bm.id)
              put("bookId", bm.bookId)
              put("page", bm.page)
              put("title", bm.title)
              put("note", bm.note)
              put("timestamp", bm.timestamp)
            })
          }
        })
        put("positions", JSONArray().apply {
          positions.forEach { pos ->
            put(JSONObject().apply {
              put("bookId", pos.bookId)
              put("lastPage", pos.lastPage)
              put("totalPages", pos.totalPages)
              put("progressPercentage", pos.progressPercentage.toDouble())
              put("lastReadTimestamp", pos.lastReadTimestamp)
            })
          }
        })
        put("highlights", JSONArray().apply {
          highlights.forEach { hl ->
            put(JSONObject().apply {
              put("id", hl.id)
              put("bookId", hl.bookId)
              put("page", hl.page)
              put("textSnippet", hl.textSnippet)
              put("note", hl.note)
              put("color", hl.color.name)
              put("timestamp", hl.timestamp)
            })
          }
        })
      }
      val cloudDir = File(context.filesDir, "cloud_sync_backup_${safeUserKey.ifBlank { "default" }}")
      cloudDir.mkdirs()
      File(cloudDir, "cloud_snapshot_latest.json").writeText(syncSnapshot.toString(2), Charsets.UTF_8)
    }
  }

  private fun sanitizeDocId(rawId: String): String {
    val clean = rawId.replace("/", "_").replace("\\", "_").trim()
    return clean.ifBlank { "item_${System.currentTimeMillis()}" }.take(128)
  }
}
