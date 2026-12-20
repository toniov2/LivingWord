package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query("SELECT * FROM books WHERE isDownloaded = 1 ORDER BY lastReadAt DESC, createdAt DESC")
    fun observeDownloadedBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBook(bookId: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBook(book: BookEntity)

    @Query("UPDATE books SET currentChapterIndex = :chapterIndex, currentParagraphIndex = :paragraphIndex, lastReadAt = :timestamp WHERE id = :bookId")
    suspend fun updateProgress(bookId: String, chapterIndex: Int, paragraphIndex: Int, timestamp: Long)

    @Query("UPDATE books SET isFavorite = :favorite WHERE id = :bookId")
    suspend fun setBookFavorite(bookId: String, favorite: Boolean)

    @Query("UPDATE books SET isFinished = :finished WHERE id = :bookId")
    suspend fun setBookFinished(bookId: String, finished: Boolean)

    @Query("UPDATE books SET rating = :rating WHERE id = :bookId")
    suspend fun setBookRating(bookId: String, rating: Int)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBookById(bookId: String)

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY chapterIndex ASC")
    suspend fun getChapters(bookId: String): List<ChapterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapters(chapters: List<ChapterEntity>)

    @Query("DELETE FROM chapters WHERE bookId = :bookId")
    suspend fun deleteChaptersForBook(bookId: String)

    @Query("UPDATE chapters SET isCompleted = :completed WHERE bookId = :bookId AND chapterIndex = :chapterIndex")
    suspend fun markChapterCompleted(bookId: String, chapterIndex: Int, completed: Boolean)

    @Query("UPDATE chapters SET content = :content, originalContent = :originalContent, isAiEnhanced = :isAiEnhanced WHERE bookId = :bookId AND chapterIndex = :chapterIndex")
    suspend fun updateChapterContent(
        bookId: String,
        chapterIndex: Int,
        content: String,
        originalContent: String?,
        isAiEnhanced: Boolean
    )

    @Query("UPDATE chapters SET aiNotesJson = :aiNotesJson WHERE bookId = :bookId AND chapterIndex = :chapterIndex")
    suspend fun updateChapterAiNotes(
        bookId: String,
        chapterIndex: Int,
        aiNotesJson: String?
    )

    @Query("UPDATE chapters SET translationNotesJson = :translationNotesJson WHERE bookId = :bookId AND chapterIndex = :chapterIndex")
    suspend fun updateChapterTranslations(
        bookId: String,
        chapterIndex: Int,
        translationNotesJson: String?
    )

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY chapterIndex ASC, paragraphIndex ASC")
    fun observeBookmarksForBook(bookId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :bookmarkId")
    suspend fun deleteBookmarkById(bookmarkId: Long)

    @Query("SELECT * FROM reading_sessions ORDER BY dateKey DESC LIMIT 30")
    fun observeRecentSessions(): Flow<List<ReadingSessionEntity>>

    @Query("SELECT * FROM reading_sessions WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getSession(dateKey: String): ReadingSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ReadingSessionEntity)

    @Query("SELECT * FROM vocab_words ORDER BY mastered ASC, createdAt DESC")
    fun observeVocabWords(): Flow<List<VocabWordEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVocabWord(word: VocabWordEntity): Long

    @Query("UPDATE vocab_words SET mastered = :mastered WHERE id = :wordId")
    suspend fun setVocabWordMastered(wordId: Long, mastered: Boolean)

    @Query("DELETE FROM vocab_words WHERE id = :wordId")
    suspend fun deleteVocabWord(wordId: Long)
}
