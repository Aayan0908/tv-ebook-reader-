package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.BookmarkDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.toDomainModel
import com.example.data.repository.BookRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BookmarkRoomTest {

  private lateinit var database: AppDatabase
  private lateinit var bookmarkDao: BookmarkDao
  private lateinit var repository: BookRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database = AppDatabase.createInMemory(context)
    bookmarkDao = database.bookmarkDao()
    repository = BookRepository(
      context = context,
      db = database,
      bookmarkDao = bookmarkDao
    )
  }

  @After
  fun teardown() {
    database.close()
  }

  @Test
  fun `test insert and query bookmarks via Room DAO`() = runBlocking {
    val entity = BookmarkEntity(
      id = "bm-1",
      bookId = "book_alice",
      page = 5,
      title = "Page 5",
      previewSnippet = "Down the rabbit hole she tumbled.",
      note = "Important quote about wonderland",
      createdAt = 1000L
    )

    bookmarkDao.insertBookmark(entity)

    // Check existence
    assertTrue(bookmarkDao.isPageBookmarked("book_alice", 5))
    assertFalse(bookmarkDao.isPageBookmarked("book_alice", 6))
    assertFalse(bookmarkDao.isPageBookmarked("other_book", 5))

    // Query by book
    val forAlice = bookmarkDao.getBookmarksForBook("book_alice").first()
    assertEquals(1, forAlice.size)
    assertEquals("bm-1", forAlice[0].id)
    assertEquals(5, forAlice[0].page)
    assertEquals("Down the rabbit hole she tumbled.", forAlice[0].previewSnippet)
    assertEquals("Important quote about wonderland", forAlice[0].note)

    // Query single by book and page
    val single = bookmarkDao.getBookmarkByBookAndPage("book_alice", 5)
    assertNotNull(single)
    assertEquals("bm-1", single?.id)
  }

  @Test
  fun `test duplicate page on conflict replaces or updates bookmark`() = runBlocking {
    val entity1 = BookmarkEntity(
      id = "bm-first",
      bookId = "book_time_machine",
      page = 12,
      title = "First Title",
      previewSnippet = "First snippet",
      note = "Initial Note"
    )
    bookmarkDao.insertBookmark(entity1)

    // Replace with updated note on same (bookId, page)
    val entity2 = BookmarkEntity(
      id = "bm-second",
      bookId = "book_time_machine",
      page = 12,
      title = "Updated Title",
      previewSnippet = "Updated snippet",
      note = "Updated Note"
    )
    bookmarkDao.insertBookmark(entity2)

    val list = bookmarkDao.getBookmarksForBook("book_time_machine").first()
    assertEquals(1, list.size)
    assertEquals("Updated Note", list[0].note)
  }

  @Test
  fun `test delete bookmark by ID and by page via Room DAO`() = runBlocking {
    bookmarkDao.insertBookmark(
      BookmarkEntity(id = "b1", bookId = "b", page = 1, title = "P1", previewSnippet = "S1")
    )
    bookmarkDao.insertBookmark(
      BookmarkEntity(id = "b2", bookId = "b", page = 2, title = "P2", previewSnippet = "S2")
    )

    assertEquals(2, bookmarkDao.getBookmarksForBook("b").first().size)

    // Delete by ID
    bookmarkDao.deleteBookmarkById("b1")
    assertEquals(1, bookmarkDao.getBookmarksForBook("b").first().size)
    assertFalse(bookmarkDao.isPageBookmarked("b", 1))
    assertTrue(bookmarkDao.isPageBookmarked("b", 2))

    // Delete by page
    bookmarkDao.deleteBookmarkByBookAndPage("b", 2)
    assertEquals(0, bookmarkDao.getBookmarksForBook("b").first().size)
    assertFalse(bookmarkDao.isPageBookmarked("b", 2))
  }

  @Test
  fun `test BookRepository bookmark methods persist into Room`() = runBlocking {
    // Initially empty
    assertFalse(repository.isPageBookmarked("book_sherlock", 10))

    // Add bookmark via repository
    repository.addBookmark(
      bookId = "book_sherlock",
      page = 10,
      snippet = "To Sherlock Holmes she is always THE woman.",
      title = "Irene Adler Intro",
      note = "Key character introduction"
    )

    assertTrue(repository.isPageBookmarked("book_sherlock", 10))

    // Expose via Flow
    val bookmarks = repository.getBookmarksForBook("book_sherlock").first()
    assertEquals(1, bookmarks.size)
    assertEquals(10, bookmarks[0].page)
    assertEquals("Irene Adler Intro", bookmarks[0].title)
    assertEquals("Key character introduction", bookmarks[0].note)

    // Update note
    repository.updateBookmarkNote(bookmarks[0].id, "Updated character note")
    val updated = repository.getBookmarksForBook("book_sherlock").first()
    assertEquals("Updated character note", updated[0].note)

    // Remove via repository
    repository.removeBookmarkByPage("book_sherlock", 10)
    assertFalse(repository.isPageBookmarked("book_sherlock", 10))
    assertEquals(0, repository.getBookmarksForBook("book_sherlock").first().size)
  }

  @Test
  fun `test entity to domain and domain to entity mapping`() {
    val entity = BookmarkEntity(
      id = "test-id",
      bookId = "book-99",
      page = 42,
      title = "Life Meaning",
      previewSnippet = "Answer is 42",
      note = "Deep Thought",
      createdAt = 123456789L
    )

    val domain = entity.toDomainModel()
    assertEquals(entity.id, domain.id)
    assertEquals(entity.bookId, domain.bookId)
    assertEquals(entity.page, domain.page)
    assertEquals(entity.title, domain.title)
    assertEquals(entity.previewSnippet, domain.previewSnippet)
    assertEquals(entity.note, domain.note)
    assertEquals(entity.createdAt, domain.timestamp)
  }
}
