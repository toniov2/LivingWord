package com.example.data.catalog

import com.example.data.local.BookCategory
import com.example.data.local.BookSource
import java.util.Calendar

enum class EditionStyle(val seriesLabel: String) {
    IMPERIAL("АКАДЕМИЧЕСКОЕ ИЗДАНИЕ"),
    BOTANICAL("СОБРАНИЕ РАССКАЗОВ"),
    THEATRE("ТЕАТРАЛЬНАЯ БИБЛИОТЕКА"),
    ROMANTIC("ЛИТЕРАТУРНАЯ ПОВЕСТЬ"),
    SCIENCE("НАУЧНАЯ БИБЛИОТЕКА"),
    WORLD("МИРОВАЯ КЛАССИКА"),
    CLASSIC("ЗОЛОТАЯ КЛАССИКА")
}

data class DailyQuote(
    val text: String,
    val author: String,
    val bookTitle: String,
    val bookId: String
)

data class CatalogBook(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val speechBenefit: String,
    val category: BookCategory,
    val source: BookSource,
    val sourceRef: String,
    val coverVariant: String,
    val estimatedPages: Int,
    val yearLabel: String,
    val isFeatured: Boolean = false,
    val editionStyle: EditionStyle = EditionStyle.CLASSIC,
    val coverImageUrl: String? = null
) {
    /** Approximate reading time in minutes at a comfortable aloud-reading pace (~180 words/min, ~250 words/page). */
    val estimatedMinutes: Int get() = ((estimatedPages * 250) / 180).coerceAtLeast(3)

    val readingTimeLabel: String
        get() = when {
            estimatedMinutes < 60 -> "$estimatedMinutes мин"
            estimatedMinutes % 60 == 0 -> "${estimatedMinutes / 60} ч"
            else -> "${estimatedMinutes / 60} ч ${estimatedMinutes % 60} мин"
        }
}

/**
 * Curated collection of 175+ authentic, human-written Russian & world classics, popular science,
 * rhetoric, education, humor, plays, novellas, philosophy, and monumental novels tailored for
 * spoken Russian, clarity, dialogue, and broad worldview.
 */
object ClassicCatalog {
    val curatedBooks: List<CatalogBook> =
        curatedStoriesAndHumorBooks +
            curatedScienceAndWorldBooks +
            curatedNovelsAndNovellasBooks +
            curatedDramaAndWorldviewBooks

    val topAuthors: List<String> by lazy {
        curatedBooks
            .groupingBy { it.author }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
    }

    val dailyQuotes: List<DailyQuote> = listOf(
        DailyQuote(
            text = "В человеке должно быть всё прекрасно: и лицо, и одежда, и душа, и мысли.",
            author = "Антон Чехов",
            bookTitle = "Дядя Ваня",
            bookId = "ws_chekhov_uncle_vanya"
        ),
        DailyQuote(
            text = "Земля — колыбель человечества, но нельзя вечно оставаться в колыбели.",
            author = "Константин Циолковский",
            bookTitle = "Грёзы о Земле и небе",
            bookId = "ws_tsiolkovsky_dreams"
        ),
        DailyQuote(
            text = "Говорить нужно не так, чтобы тебя поняли, а так, чтобы тебя не могли не понять.",
            author = "Анатолий Кони",
            bookTitle = "Советы лекторам",
            bookId = "ws_koni_lecturers"
        ),
        DailyQuote(
            text = "Береги честь смолоду.",
            author = "Александр Пушкин",
            bookTitle = "Капитанская дочка",
            bookId = "ws_pushkin_captain_daughter"
        ),
        DailyQuote(
            text = "Счастлив тот, кто умеет делать чудеса своими руками.",
            author = "Александр Грин",
            bookTitle = "Алые паруса",
            bookId = "ws_grin_scarlet_sails"
        ),
        DailyQuote(
            text = "Во дни сомнений, во дни тягостных раздумий, — ты один мне поддержка и опора, о великий, могучий русский язык!",
            author = "Иван Тургенев",
            bookTitle = "Стихотворения в прозе",
            bookId = "ws_turgenev_poems_prose"
        ),
        DailyQuote(
            text = "Красота спасёт мир.",
            author = "Фёдор Достоевский",
            bookTitle = "Идиот",
            bookId = "ws_dostoevsky_idiot"
        ),
        DailyQuote(
            text = "Наука и просвещение — вот прочнейший фундамент человеческого благородства.",
            author = "Николай Пирогов",
            bookTitle = "Вопросы жизни",
            bookId = "ws_pirogov_questions"
        ),
        DailyQuote(
            text = "Нет величия там, где нет простоты, добра и правды.",
            author = "Лев Толстой",
            bookTitle = "Война и мир",
            bookId = "ws_tolstoy_war_peace"
        )
    )

    fun quoteOfTheDay(): DailyQuote {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return dailyQuotes[day % dailyQuotes.size]
    }

    fun bookOfTheDay(): CatalogBook {
        val featured = curatedBooks.filter { it.isFeatured }.ifEmpty { curatedBooks }
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return featured[day % featured.size]
    }

    fun findById(id: String?): CatalogBook? = id?.let { key -> curatedBooks.firstOrNull { it.id == key } }

    fun findByTitleAuthor(title: String, author: String): CatalogBook? =
        curatedBooks.firstOrNull { it.title.equals(title, ignoreCase = true) && it.author.equals(author, ignoreCase = true) }
}
