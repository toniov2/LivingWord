package com.example.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "BookEnhancerAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ForeignTranslationItem(
    val original: String,
    val language: String,
    val russian: String
)

object ForeignTranslationCodec {
    fun toJsonString(items: List<ForeignTranslationItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("original", item.original)
                    .put("language", item.language)
                    .put("russian", item.russian)
            )
        }
        return arr.toString()
    }

    fun fromJsonString(jsonStr: String): List<ForeignTranslationItem> {
        val arr = JSONArray(jsonStr)
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val orig = obj.optString("original").trim()
            val lang = obj.optString("language", "Французский").trim()
            val ru = obj.optString("russian").trim()
            if (orig.isEmpty() || ru.isEmpty()) null else ForeignTranslationItem(orig, lang, ru)
        }
    }
}

object ForeignPassageDetector {
    private val LATIN_SPAN_REGEX = Regex("""[A-Za-zÀ-ÖØ-öø-ÿŒœ][A-Za-zÀ-ÖØ-öø-ÿŒœ0-9\s,'’.\-;:!?«»"—–]{6,}[A-Za-zÀ-ÖØ-öø-ÿŒœ.!?»"']""")
    private val ROMAN_NUMERAL_REGEX = Regex("""^[IVXLCDM]+$""")
    private val NOISE_WORDS = setOf("ex libris", "http", "https", "www", "isbn")

    fun detectPassages(paragraphs: List<String>, maxItems: Int = 12): List<String> {
        val results = LinkedHashSet<String>()
        for (p in paragraphs) {
            if (p.startsWith("[[ILLUST:")) continue
            for (match in LATIN_SPAN_REGEX.findAll(p)) {
                val raw = match.value.trim(' ', ',', ';', '«', '»', '"', '\'')
                val letterCount = raw.count { it in 'A'..'Z' || it in 'a'..'z' || it in 'À'..'ÿ' }
                val wordCount = raw.split(Regex("\\s+")).count { it.isNotBlank() }
                if (letterCount < 10 || wordCount < 2) continue
                if (ROMAN_NUMERAL_REGEX.matches(raw.replace(".", "").trim())) continue
                if (NOISE_WORDS.any { raw.lowercase().startsWith(it) }) continue
                results += raw.take(360)
                if (results.size >= maxItems) return results.toList()
            }
        }
        return results.toList()
    }

    fun matchBuiltInClassicNotes(passages: List<String>): List<ForeignTranslationItem> {
        val knownSnippets = listOf(
            "gênes et lucques" to ForeignTranslationItem(
                original = "Eh bien, mon prince. Gênes et Lucques ne sont plus que des apanages…",
                language = "Французский",
                russian = "Ну, мой князь. Генуя и Лукка — не более как поместья фамилии Бонапарте. Нет, я вас предупреждаю: если вы мне не скажете, что у нас война… вот мой приём, я вас знаю, вы мой верный раб."
            ),
            "mon cher" to ForeignTranslationItem(
                original = "Mon cher / Eh bien, mon prince",
                language = "Французский",
                russian = "Мой дорогой / Ну, мой князь — традиционное светское обращение в русском дворянском обществе XIX века."
            ),
            "ma tante" to ForeignTranslationItem(
                original = "Ma tante",
                language = "Французский",
                russian = "Тётушка — принятое в аристократических салонах обращение на французском языке."
            ),
            "c'est" to ForeignTranslationItem(
                original = "C'est / Il faut",
                language = "Французский",
                russian = "Это / Нужно (вставные французские обороты светской речи героев романа)."
            ),
            "noblesse oblige" to ForeignTranslationItem(
                original = "Noblesse oblige",
                language = "Французский",
                russian = "Положение обязывает."
            ),
            "enfin" to ForeignTranslationItem(
                original = "Enfin",
                language = "Французский",
                russian = "Наконец / Одним словом."
            )
        )

        val matched = mutableListOf<ForeignTranslationItem>()
        for (passage in passages) {
            val lower = passage.lowercase()
            val hit = knownSnippets.firstOrNull { (key, _) -> key in lower }
            if (hit != null) {
                matched += ForeignTranslationItem(
                    original = passage,
                    language = hit.second.language,
                    russian = hit.second.russian
                )
            }
        }
        return matched.distinctBy { it.original }.take(6)
    }
}

data class TrickyWordItem(
    val word: String,
    val stressed: String,
    val meaning: String
)

data class ReadingGuideResult(
    val mood: String,
    val summary: String,
    val trickyWords: List<TrickyWordItem>,
    val discussionPrompts: List<String>
) {
    fun toJsonString(): String {
        val root = JSONObject()
        root.put("mood", mood)
        root.put("summary", summary)
        val wordsArr = JSONArray()
        trickyWords.forEach { w ->
            wordsArr.put(
                JSONObject()
                    .put("word", w.word)
                    .put("stressed", w.stressed)
                    .put("meaning", w.meaning)
            )
        }
        root.put("trickyWords", wordsArr)
        val promptsArr = JSONArray()
        discussionPrompts.forEach { promptsArr.put(it) }
        root.put("discussionPrompts", promptsArr)
        return root.toString()
    }

    companion object {
        fun fromJsonString(jsonStr: String): ReadingGuideResult {
            val json = JSONObject(jsonStr)
            val mood = json.optString("mood", "Классическая проза")
            val summary = json.optString("summary", "")
            val wordsArr = json.optJSONArray("trickyWords") ?: JSONArray()
            val words = (0 until wordsArr.length()).mapNotNull { i ->
                val obj = wordsArr.optJSONObject(i) ?: return@mapNotNull null
                val word = obj.optString("word").trim()
                val stressed = obj.optString("stressed").trim()
                val meaning = obj.optString("meaning").trim()
                if (word.isEmpty()) null else TrickyWordItem(word, stressed.ifEmpty { word }, meaning)
            }
            val promptsArr = json.optJSONArray("discussionPrompts") ?: JSONArray()
            val prompts = (0 until promptsArr.length())
                .mapNotNull { i -> promptsArr.optString(i).trim().takeIf { it.isNotEmpty() } }
            return ReadingGuideResult(
                mood = mood,
                summary = summary,
                trickyWords = words,
                discussionPrompts = prompts
            )
        }
    }
}

/**
 * Uses Firebase AI Logic exclusively to enhance, clean up typography, and prepare
 * pronunciation/discussion aids for authentic human-written Russian literature.
 */
class BookEnhancerAiRepository {

    private val polishSystemInstruction = content {
        text(
            """
            Ты — опытный литературный редактор и корректор русского книжного издательства.
            Твоя задача: аккуратно улучшить оформление и типографику фрагмента классического русского текста для комфортного чтения в книге.
            Строгие правила:
            1. НЕ меняй сюжет, смысл, реплики героев и авторский стиль. Не сокращай и не переписывай текст своими словами.
            2. Удали остаточный технический мусор (коды HTML вроде &#x2007;, дублирующий заголовок в начале, пометки изданий вроде ПСС/ВТ/ДО).
            3. Исправь явные опечатки сканирования и расставь букву «ё» там, где она помогает правильному произношению при чтении вслух.
            4. Оформи прямую речь по правилам русской книжной вёрстки: каждая реплика с нового абзаца, начинается с «— » (длинное тире и пробел). Разделяй абзацы одной пустой строкой (\n\n).
            5. Верни ТОЛЬКО готовый чистый текст без комментариев, без кавычек вокруг ответа и без markdown-разметки.
            """.trimIndent()
        )
    }

    private fun createPolishModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = polishSystemInstruction,
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryPolishModel by lazy {
        createPolishModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackPolishModel by lazy {
        createPolishModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val guideSchema = Schema.obj(
        properties = mapOf(
            "mood" to Schema.string(description = "Короткая характеристика настроения главы (2-4 слова на русском)"),
            "summary" to Schema.string(description = "Тёплое и ясное краткое содержание главы (2-3 предложения на русском)"),
            "trickyWords" to Schema.array(
                description = "До 6 выразительных или сложных для произношения слов из главы",
                items = Schema.obj(
                    properties = mapOf(
                        "word" to Schema.string(description = "Слово из текста в начальной или текстовой форме"),
                        "stressed" to Schema.string(description = "То же слово с выделенной ударной гласной прописной буквой, например: хере́сом -> херЕсом или с акутом"),
                        "meaning" to Schema.string(description = "Короткое понятное объяснение (до 10 слов)")
                    )
                )
            ),
            "discussionPrompts" to Schema.array(
                items = Schema.string(),
                description = "3 естественных вопроса или темы для живого разговора по этой главе на русском"
            )
        )
    )

    private fun createGuideModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = guideSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryGuideModel by lazy {
        createGuideModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackGuideModel by lazy {
        createGuideModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translations" to Schema.array(
                description = "Литературный перевод каждого иноязычного фрагмента на русский язык",
                items = Schema.obj(
                    properties = mapOf(
                        "original" to Schema.string(description = "Исходная иноязычная фраза из книги"),
                        "language" to Schema.string(description = "Язык фразы на русском, например: Французский, Латынь, Немецкий"),
                        "russian" to Schema.string(description = "Точный и живой литературный перевод на русский язык")
                    )
                )
            )
        )
    )

    private fun createTranslationModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTranslationModel by lazy {
        createTranslationModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTranslationModel by lazy {
        createTranslationModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Polishes typography, dialogue formatting, stray OCR/HTML artifacts, and helpful «ё» marks.
     * Long chapters are processed cleanly in balanced paragraph chunks so nothing is truncated.
     */
    suspend fun polishChapterText(
        bookTitle: String,
        author: String,
        chapterTitle: String,
        rawText: String,
        onProgress: (String) -> Unit = {}
    ): String {
        val paragraphs = rawText.split(Regex("\\n{2,}")).filter { it.isNotBlank() }
        val chunks = mutableListOf<String>()
        val current = StringBuilder()
        for (p in paragraphs) {
            if (current.length + p.length > 3600 && current.isNotEmpty()) {
                chunks += current.toString().trim()
                current.clear()
            }
            if (current.isNotEmpty()) current.append("\n\n")
            current.append(p)
        }
        if (current.isNotEmpty()) chunks += current.toString().trim()

        val polishedParts = mutableListOf<String>()
        // Keep chunk cap reasonable so a single tap completes quickly
        val maxChunksToPolish = chunks.size.coerceAtMost(4)
        for (i in 0 until maxChunksToPolish) {
            onProgress(
                if (maxChunksToPolish > 1) "Оформляем часть ${i + 1} из $maxChunksToPolish…"
                else "Улучшаем вёрстку и типографику…"
            )
            val prompt = """
                Произведение: «$bookTitle» ($author), раздел: «$chapterTitle».
                Отредактируй ТОЛЬКО оформление и типографику следующего фрагмента (текст и авторский стиль оставь без изменений):

                ${chunks[i]}
            """.trimIndent()

            val result = runWithFallback(primaryPolishModel, fallbackPolishModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }
            if (result.isBlank()) {
                throw IllegalStateException("ИИ вернул пустой ответ при оформлении текста.")
            }
            // Bind dialogue dashes with non-breaking space for clean book layout
            val normalized = result
                .replace(Regex("(?m)^—\\s+"), "—\u00A0")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
            polishedParts += normalized
        }

        // Preserve any remaining tail chunks untouched if chapter is very long
        if (chunks.size > maxChunksToPolish) {
            polishedParts += chunks.drop(maxChunksToPolish)
        }

        return polishedParts.joinToString("\n\n")
    }

    /**
     * Generates a structured pronunciation guide (tricky words + stress) and conversation prompts
     * for the current chapter.
     */
    suspend fun generateReadingGuide(
        bookTitle: String,
        author: String,
        chapterTitle: String,
        chapterText: String
    ): ReadingGuideResult {
        val excerpt = chapterText.take(6500)
        val prompt = """
            Проанализируй фрагмент произведения «$bookTitle» ($author), раздел «$chapterTitle».
            Отвечай строго на русском языке, доброжелательно и ясно, как хороший преподаватель культуры речи.
            Выбери до 6 действительно выразительных, редких или сложных для произношения слов прямо из этого текста и покажи в них правильное ударение (обозначь ударную гласную прописной буквой, например: портмОнЭ или вИшневый, чтобы сразу было видно на экране).
            Затем предложи 3 живых вопроса, которые помогут обсудить прочитанное в разговоре и развить кругозор.

            Текст:
            $excerpt
        """.trimIndent()

        val jsonString = runWithFallback(primaryGuideModel, fallbackGuideModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("ИИ вернул пустой ответ при разборе главы.")
        }
        return ReadingGuideResult.fromJsonString(jsonString)
    }

    /**
     * Translates foreign-language passages (e.g. French salon dialogue in War & Peace)
     * into natural literary Russian.
     */
    suspend fun translateForeignPassages(
        bookTitle: String,
        author: String,
        passages: List<String>
    ): List<ForeignTranslationItem> {
        if (passages.isEmpty()) return emptyList()
        val numbered = passages.take(10).mapIndexed { idx, p -> "${idx + 1}. $p" }.joinToString("\n")
        val prompt = """
            Ты — литературный переводчик и знаток классической литературы.
            В произведении «$bookTitle» ($author) встречаются следующие иноязычные фрагменты (чаще всего французские, немецкие, латинские или английские).
            Переведи каждый фрагмент на естественный, живой литературный русский язык в стиле классических изданий.

            Фрагменты:
            $numbered
        """.trimIndent()

        val jsonStr = runWithFallback(primaryTranslationModel, fallbackTranslationModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) {
            throw IllegalStateException("ИИ не вернул перевод фрагментов.")
        }
        val root = JSONObject(jsonStr)
        val arr = root.optJSONArray("translations") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val orig = obj.optString("original").trim()
            val lang = obj.optString("language", "Иностранный").trim()
            val ru = obj.optString("russian").trim()
            if (orig.isEmpty() || ru.isEmpty()) null else ForeignTranslationItem(orig, lang, ru)
        }
    }
}
