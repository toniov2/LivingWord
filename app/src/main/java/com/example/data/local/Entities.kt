package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class BookSource(val displayLabel: String) {
    WIKISOURCE("Викитека"),
    GUTENDEX("Project Gutenberg")
}

enum class BookCategory(val title: String, val shortTitle: String) {
    ALL("Все книги", "Все"),
    STORIES("Рассказы", "Рассказы"),
    SCIENCE("Наука и кругозор", "Наука"),
    WORLD("Мировая классика", "Мировая"),
    DIALOGUES("Пьесы и диалоги", "Диалоги"),
    NOVELLAS("Повести", "Повести"),
    BIG_NOVELS("Большие романы", "Романы"),
    HUMOR("Юмор и ирония", "Юмор"),
    PHILOSOPHY("Мировоззрение", "Философия")
}

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val description: String,
    val speechBenefit: String,
    val category: String,
    val source: String,
    val sourceRef: String,
    val coverVariant: String,
    val estimatedPages: Int,
    val wordCount: Int = 0,
    val totalChapters: Int = 0,
    val downloadedChapters: Int = 0,
    val currentChapterIndex: Int = 0,
    val currentParagraphIndex: Int = 0,
    val lastReadAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val isDownloaded: Boolean = false,
    val isFavorite: Boolean = false,
    val isFinished: Boolean = false,
    val rating: Int = 0,
    val coverImageUrl: String? = null
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("bookId"), Index(value = ["bookId", "chapterIndex"], unique = true)]
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val chapterIndex: Int,
    val title: String,
    val content: String,
    val wordCount: Int,
    val isCompleted: Boolean = false,
    val originalContent: String? = null,
    val isAiEnhanced: Boolean = false,
    val aiNotesJson: String? = null,
    val translationNotesJson: String? = null
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("bookId")]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val bookTitle: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val paragraphIndex: Int,
    val quoteText: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_sessions")
data class ReadingSessionEntity(
    @PrimaryKey val dateKey: String,
    val secondsRead: Long = 0L,
    val wordsRead: Int = 0
)

@Entity(
    tableName = "vocab_words",
    indices = [Index(value = ["word"], unique = true)]
)
data class VocabWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val stressed: String,
    val meaning: String = "",
    val sourceBookTitle: String = "",
    val mastered: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
