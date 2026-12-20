package com.example

import com.example.data.catalog.ClassicCatalog
import com.example.data.local.BookCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassicCatalogTest {

    @Test
    fun curatedBooks_hasLargeCatalogWithoutDuplicateIds() {
        val books = ClassicCatalog.curatedBooks
        assertTrue("Expected at least 190 curated books, got ${books.size}", books.size >= 190)

        val duplicateIds = books.groupBy { it.id }
            .filter { it.value.size > 1 }
            .keys
        assertEquals("Duplicate catalog book IDs found: $duplicateIds", emptySet<String>(), duplicateIds)
    }

    @Test
    fun curatedBooks_allHaveValidMetadataAndDiverseCategories() {
        val books = ClassicCatalog.curatedBooks
        books.forEach { book ->
            assertTrue("Blank id for ${book.title}", book.id.isNotBlank())
            assertTrue("Blank title for ${book.id}", book.title.isNotBlank())
            assertTrue("Blank author for ${book.id}", book.author.isNotBlank())
            assertTrue("Blank sourceRef for ${book.id}", book.sourceRef.isNotBlank())
            assertTrue("Blank description for ${book.id}", book.description.isNotBlank())
            assertTrue("Invalid estimatedPages for ${book.id}: ${book.estimatedPages}", book.estimatedPages > 0)
        }

        val ids = books.map { it.id }.toSet()
        listOf(
            "ws_tolstoy_war_peace",
            "ws_dumas_monte_cristo",
            "ws_dostoevsky_adolescent",
            "ws_goethe_faust",
            "ws_homer_iliad",
            "ws_london_martin_eden"
        ).forEach { expectedId ->
            assertTrue("Missing expected golden classic $expectedId", expectedId in ids)
        }

        val scienceBooks = books.filter { it.category == BookCategory.SCIENCE }
        val worldBooks = books.filter { it.category == BookCategory.WORLD }
        assertTrue("Expected at least 12 science/education books, got ${scienceBooks.size}", scienceBooks.size >= 12)
        assertTrue("Expected at least 20 world classic books, got ${worldBooks.size}", worldBooks.size >= 20)

        val withRealCovers = books.count { !it.coverImageUrl.isNullOrBlank() }
        assertTrue("Expected verified cover art URLs on classic editions, got $withRealCovers", withRealCovers >= 28)
    }

    @Test
    fun dailyHelpers_returnValidItems() {
        val quote = ClassicCatalog.quoteOfTheDay()
        assertTrue(quote.text.isNotBlank())
        assertTrue(quote.author.isNotBlank())

        val book = ClassicCatalog.bookOfTheDay()
        assertTrue(book.title.isNotBlank())
        assertTrue(book.estimatedPages > 0)
        assertTrue(ClassicCatalog.topAuthors.isNotEmpty())
    }
}
