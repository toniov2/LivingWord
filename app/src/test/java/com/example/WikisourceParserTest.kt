package com.example

import com.example.data.network.ClassicBooksRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WikisourceParserTest {

    @Test
    fun cleanWikisourceHtml_stripsHeaderLicenseAndSisterProjects() {
        val sampleHtml = """
            <div class="mw-parser-output">
              <div class="headertemplate">
                <div>1904) Действие третье →</div>
                <div>Опубл.: 1899. Источник: az.lib.ru</div>
                <div>Дата создания: 1903, опубл.: 1904.</div>
              </div>
              <div class="license">
                <div class="license-inner">
                  Это произведение перешло в общественное достояние в России согласно ст. 1281 ГК РФ.
                </div>
              </div>
              <div class="text">
                <p>Дуняша (смущенно). Хорошо... только сначала принесите мне мою тальмочку...</p>
                <p>Епиходов. Хорошо-с... принесу-с...</p>
              </div>
              <table class="sister-projects">
                <tr><td>Энциклопедии и внешние ссылки</td></tr>
                <tr><td>Лаборатория Фантастики</td><td>Store norske leksikon</td><td>Britannica Online</td></tr>
                <tr><td>Википедия</td><td>Цитаты и афоризмы</td></tr>
              </table>
            </div>
        """.trimIndent()

        val cleaned = ClassicBooksRepository.cleanWikisourceHtml(sampleHtml)

        assertTrue(cleaned.contains("Дуняша (смущенно)"))
        assertTrue(cleaned.contains("Епиходов. Хорошо-с..."))
        assertFalse(cleaned.contains("ст. 1281 ГК РФ"))
        assertFalse(cleaned.contains("az.lib.ru"))
        assertFalse(cleaned.contains("Store norske leksikon"))
        assertFalse(cleaned.contains("Britannica"))
        assertFalse(cleaned.contains("Лаборатория Фантастики"))
        assertFalse(cleaned.contains("Действие третье →"))
    }

    @Test
    fun extractNaturalOrder_sortsRussianPlayActsInTrueOrder() {
        val acts = listOf(
            "Действие четвёртое",
            "Действие второе",
            "Действие первое",
            "Действие третье"
        )
        val sorted = acts.sortedBy { ClassicBooksRepository.extractNaturalOrder(it) }
        assertEquals(
            listOf("Действие первое", "Действие второе", "Действие третье", "Действие четвёртое"),
            sorted
        )
    }

    @Test
    fun cleanWikisourceHtml_decodesHexFigureSpaceAndNormalizesDialogueDash() {
        val html = """
            <div class="text">
              <p>—&#x2007;Порфирий! — воскликнул толстый.</p>
              <p>—&#x2007;Батюшки! &mdash;&thinsp;изумился тонкий.</p>
              <p>—&amp;#x2007;Ну, как живешь, друг?</p>
            </div>
        """.trimIndent()

        val cleaned = ClassicBooksRepository.cleanWikisourceHtml(html)

        assertFalse(cleaned.contains("&#x2007;"))
        assertFalse(cleaned.contains("&thinsp;"))
        assertFalse(cleaned.contains("&mdash;"))
        assertTrue(cleaned.contains("—\u00A0Порфирий!"))
        assertTrue(cleaned.contains("—\u00A0Батюшки!"))
        assertTrue(cleaned.contains("—\u00A0Ну, как живешь, друг?"))
    }

    @Test
    fun filterLiterarySubpages_excludesEditionSubpagesLikePss1903() {
        val root = "Толстый и тонкий (Чехов)"
        val subpages = listOf(
            "$root/ПСС 1903 (ВТ)",
            "$root/ПСС 1974 (ВТ)",
            "$root/Осколки 1883",
            "$root/ДО"
        )
        val result = ClassicBooksRepository.filterLiterarySubpages(root, subpages)
        assertTrue(result.isEmpty())

        val novelRoot = "Отцы и дети (Тургенев)"
        val novelSubs = listOf(
            "$novelRoot/Глава I",
            "$novelRoot/Глава II",
            "$novelRoot/ПСС 1978 (ВТ)",
            "$novelRoot/Примечания"
        )
        val novelResult = ClassicBooksRepository.filterLiterarySubpages(novelRoot, novelSubs)
        assertEquals(
            listOf("$novelRoot/Глава I", "$novelRoot/Глава II"),
            novelResult
        )
    }

    @Test
    fun stripLeadingDuplicateTitle_removesLowercaseTitleLine() {
        val raw = "толстый и тонкий.\n\nНа вокзале Николаевской железной дороги встретились два приятеля."
        val stripped = ClassicBooksRepository.stripLeadingDuplicateTitle(raw, "Толстый и тонкий")
        assertFalse(stripped.lowercase().startsWith("толстый и тонкий"))
        assertTrue(stripped.startsWith("На вокзале"))
    }

    @Test
    fun filterLiterarySubpages_dropsAncestorHubPagesAndKeepsMultiSegmentNaturalOrder() {
        val root = "Война и мир (Толстой)"
        val raw = listOf(
            "$root/ДО",
            "$root/Том 1",
            "$root/Том 1/Часть 1",
            "$root/Том 1/Часть 1/Глава X",
            "$root/Том 1/Часть 1/Глава I",
            "$root/Том 1/Часть 1/Глава IX",
            "$root/Том 2/Часть 1/Глава I",
            "$root/Примечания"
        )
        val filtered = ClassicBooksRepository.filterLiterarySubpages(root, raw)
            .sortedWith { a, b -> ClassicBooksRepository.compareNaturalPath(root, a, b) }

        assertEquals(
            listOf(
                "$root/Том 1/Часть 1/Глава I",
                "$root/Том 1/Часть 1/Глава IX",
                "$root/Том 1/Часть 1/Глава X",
                "$root/Том 2/Часть 1/Глава I"
            ),
            filtered
        )
    }

    @Test
    fun sanitizeStoredChapterTitleAndContent_removesArtifacts() {
        assertEquals(
            "Том 1 · Глава I",
            ClassicBooksRepository.cleanChapterTitle("ПСС 1903/Том 1/Глава I", 1)
        )
        assertEquals(
            "Толстый и тонкий",
            ClassicBooksRepository.sanitizeStoredChapterTitle("ПСС 1903 (ВТ)", "Толстый и тонкий", 0, 1)
        )
        val dirty = "Война и мир\n\n—&#x2007;Князь![12] Поедемте?\n\n✦\n\nВикитека не гарантирует точность"
        val cleaned = ClassicBooksRepository.sanitizeStoredChapterContent(dirty, "Война и мир")
        assertFalse(cleaned.contains("&#x2007;"))
        assertFalse(cleaned.contains("[12]"))
        assertFalse(cleaned.contains("Викитека"))
        assertFalse(cleaned.endsWith("✦"))
        assertTrue(cleaned.contains("—\u00A0Князь! Поедемте?"))
    }

    @Test
    fun splitIntoExpressivePhrases_appliesPunctuationIntonationAndCleansFootnotes() {
        val paragraph = "— Разве вы не слышите[4]? Это удивительно! Подождите немного…"
        val phrases = com.example.data.tts.SpeechTtsController.splitIntoExpressivePhrases(paragraph)

        assertEquals(3, phrases.size)
        assertFalse(phrases[0].text.contains("[4]"))
        assertTrue("Question should raise pitch", phrases[0].pitchMultiplier > 1.04f)
        assertTrue("Exclamation should brighten pitch", phrases[1].pitchMultiplier > 1.03f)
        assertTrue("Ellipsis should slow down and pause longer", phrases[2].rateMultiplier < 0.95f && phrases[2].pauseAfterMs >= 350L)
    }

    @Test
    fun foreignPassageDetector_detectsFrenchTextAndIgnoresRomanNumerals() {
        val paragraphs = listOf(
            "Глава XIV. В гостиной.",
            "— Eh bien, mon prince. Gênes et Lucques ne sont plus que des apanages, — сказала Анна Павловна.",
            "[[ILLUST:https://example.org/img.jpg|Иллюстрация]]"
        )
        val detected = com.example.data.ai.ForeignPassageDetector.detectPassages(paragraphs)
        assertEquals(1, detected.size)
        assertTrue(detected.first().contains("Gênes et Lucques"))

        val builtIn = com.example.data.ai.ForeignPassageDetector.matchBuiltInClassicNotes(detected)
        assertTrue(builtIn.isNotEmpty())
        assertTrue(builtIn.first().russian.contains("Генуя"))
    }
}
