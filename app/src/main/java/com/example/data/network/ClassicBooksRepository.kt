package com.example.data.network

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.catalog.CatalogBook
import com.example.data.local.BookCategory
import com.example.data.local.BookEntity
import com.example.data.local.BookSource
import com.example.data.local.ChapterEntity
import com.example.data.local.LibraryDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max

private const val TAG = "ClassicBooksRepo"
private const val WIKISOURCE_API = "https://ru.wikisource.org/w/api.php"
private const val WIKIPEDIA_API = "https://ru.wikipedia.org/w/api.php"
private const val GUTENDEX_API = "https://gutendex.com/books"
private const val USER_AGENT = "ZhivoeSlovoAndroid/2.1 (literary-reading-app)"
private const val COVER_CACHE_PREFS = "zhivoe_slovo_cover_cache"

data class DownloadProgress(
    val bookId: String,
    val message: String,
    val current: Int,
    val total: Int
)

class ClassicBooksRepository(
    private val dao: LibraryDao,
    private val appContext: Context? = null,
    sharedClient: OkHttpClient? = null
) {
    private val client: OkHttpClient = sharedClient ?: OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(24, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val coverPrefs: SharedPreferences? by lazy {
        appContext?.getSharedPreferences(COVER_CACHE_PREFS, Context.MODE_PRIVATE)
    }

    fun getCachedCoverMap(books: List<CatalogBook>): Map<String, String> {
        val prefs = coverPrefs ?: return emptyMap()
        val result = HashMap<String, String>(books.size)
        for (book in books) {
            val cached = prefs.getString(book.id, null)
            if (!cached.isNullOrBlank()) {
                result[book.id] = cached
            }
        }
        return result
    }

    /**
     * Batch-resolves authentic cover/portrait thumbnails from Russian Wikipedia for any catalog
     * books without an explicit coverImageUrl, persisting URLs on disk so subsequent opens are instant.
     */
    suspend fun batchResolveMissingCoverUrls(books: List<CatalogBook>): Map<String, String> =
        withContext(Dispatchers.IO) {
            val prefs = coverPrefs
            val resolved = HashMap<String, String>(books.size)
            val missingBooks = mutableListOf<CatalogBook>()

            for (book in books) {
                val explicit = book.coverImageUrl
                if (!explicit.isNullOrBlank()) {
                    resolved[book.id] = explicit
                    continue
                }
                val cached = prefs?.getString(book.id, null)
                if (!cached.isNullOrBlank()) {
                    resolved[book.id] = cached
                } else {
                    missingBooks += book
                }
            }

            if (missingBooks.isEmpty()) return@withContext resolved

            // Step 1: Resolve work titles in batches of 40 titles per Wikipedia API request
            val workTitleMap = mutableMapOf<String, String>()
            val workQueries = missingBooks
                .map { cleanQueryTitle(it.title) }
                .filter { it.length >= 3 }
                .distinct()

            val sem = Semaphore(2)
            coroutineScope {
                workQueries.chunked(40).map { batch ->
                    async {
                        sem.withPermit {
                            fetchWikipediaThumbnailsBatch(batch)
                        }
                    }
                }.awaitAll().forEach { partial ->
                    workTitleMap.putAll(partial)
                }
            }

            // Step 2: For works that did not have their own Wikipedia article thumbnail, batch author portraits
            val stillMissingAuthors = missingBooks
                .filter { book -> workTitleMap[cleanQueryTitle(book.title)] == null }
                .map { cleanAuthorForWiki(it.author) }
                .filter { it.length >= 3 }
                .distinct()

            val authorThumbMap = mutableMapOf<String, String>()
            if (stillMissingAuthors.isNotEmpty()) {
                coroutineScope {
                    stillMissingAuthors.chunked(40).map { batch ->
                        async {
                            sem.withPermit {
                                fetchWikipediaThumbnailsBatch(batch)
                            }
                        }
                    }.awaitAll().forEach { partial ->
                        authorThumbMap.putAll(partial)
                    }
                }
            }

            val editor = prefs?.edit()
            var anyAdded = false
            for (book in missingBooks) {
                val byWork = workTitleMap[cleanQueryTitle(book.title)]
                val byAuthor = authorThumbMap[cleanAuthorForWiki(book.author)]
                val finalUrl = byWork ?: byAuthor
                if (!finalUrl.isNullOrBlank()) {
                    resolved[book.id] = finalUrl
                    editor?.putString(book.id, finalUrl)
                    anyAdded = true
                }
            }
            if (anyAdded) {
                editor?.apply()
            }
            resolved
        }

    private fun cleanQueryTitle(title: String): String {
        return title.substringBefore("(")
            .substringBefore("/")
            .replace("«", "")
            .replace("»", "")
            .trim()
    }

    private fun cleanAuthorForWiki(author: String): String {
        return author.substringBefore(",")
            .substringBefore(";")
            .substringBefore("(")
            .trim()
    }

    private fun fetchWikipediaThumbnailsBatch(titles: List<String>): Map<String, String> {
        if (titles.isEmpty()) return emptyMap()
        return runCatching {
            val url = WIKIPEDIA_API.toHttpUrl().newBuilder()
                .addQueryParameter("action", "query")
                .addQueryParameter("format", "json")
                .addQueryParameter("titles", titles.joinToString("|"))
                .addQueryParameter("prop", "pageimages")
                .addQueryParameter("pithumbsize", "320")
                .addQueryParameter("redirects", "1")
                .build()
            val body = executeGet(url.toString())
            val query = JSONObject(body).optJSONObject("query") ?: return@runCatching emptyMap()
            val pages = query.optJSONObject("pages") ?: return@runCatching emptyMap()

            val normalizedFrom = mutableMapOf<String, String>()
            query.optJSONArray("normalized")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    normalizedFrom[obj.optString("to")] = obj.optString("from")
                }
            }
            val redirectFrom = mutableMapOf<String, String>()
            query.optJSONArray("redirects")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    redirectFrom[obj.optString("to")] = obj.optString("from")
                }
            }

            val pageThumbByTitle = mutableMapOf<String, String>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key == "-1") continue
                val pageObj = pages.optJSONObject(key) ?: continue
                val pageTitle = pageObj.optString("title")
                val src = pageObj.optJSONObject("thumbnail")?.optString("source")
                    ?.substringBefore("?")
                if (!src.isNullOrBlank() && isValidRasterThumb(src)) {
                    pageThumbByTitle[pageTitle] = src
                    val viaRedirect = redirectFrom[pageTitle]
                    if (viaRedirect != null) {
                        pageThumbByTitle[viaRedirect] = src
                        normalizedFrom[viaRedirect]?.let { orig -> pageThumbByTitle[orig] = src }
                    }
                    normalizedFrom[pageTitle]?.let { orig -> pageThumbByTitle[orig] = src }
                }
            }

            val matched = mutableMapOf<String, String>()
            for (q in titles) {
                val direct = pageThumbByTitle[q]
                    ?: pageThumbByTitle.entries.firstOrNull { it.key.equals(q, ignoreCase = true) }?.value
                if (direct != null) {
                    matched[q] = direct
                }
            }
            matched
        }.getOrDefault(emptyMap())
    }

    suspend fun searchOnline(query: String): List<CatalogBook> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        val results = mutableListOf<CatalogBook>()

        // 1. Search Russian Wikisource (modern orthography classics)
        runCatching {
            val wsUrl = WIKISOURCE_API.toHttpUrl().newBuilder()
                .addQueryParameter("action", "query")
                .addQueryParameter("format", "json")
                .addQueryParameter("list", "search")
                .addQueryParameter("srnamespace", "0")
                .addQueryParameter("srlimit", "12")
                .addQueryParameter("srsearch", trimmed)
                .build()
            val body = executeGet(wsUrl.toString())
            val searchArr = JSONObject(body)
                .optJSONObject("query")
                ?.optJSONArray("search")

            if (searchArr != null) {
                for (i in 0 until searchArr.length()) {
                    val item = searchArr.getJSONObject(i)
                    val title = item.getString("title")
                    if (title.contains("/")) continue
                    val snippet = stripHtml(item.optString("snippet", ""))
                    val parsed = parseWikisourceTitle(title)
                    val id = "ws_search_${title.hashCode().toUInt()}"
                    results += CatalogBook(
                        id = id,
                        title = parsed.first,
                        author = parsed.second,
                        description = snippet.ifBlank { "Произведение из открытой библиотеки Русской Викитеки." },
                        speechBenefit = "Живой литературный русский язык для чтения вслух.",
                        category = BookCategory.STORIES,
                        source = BookSource.WIKISOURCE,
                        sourceRef = title,
                        coverVariant = listOf("dialogues", "novel", "emerald", "amber", "lavender", "indigo", "terracotta")[i % 7],
                        estimatedPages = max(5, item.optInt("wordcount", 3000) / 250),
                        yearLabel = "Викитека"
                    )
                }
            }
        }.onFailure { Log.w(TAG, "Wikisource search failed", it) }

        // 2. Search Project Gutenberg via Gutendex (Russian public-domain plain text)
        runCatching {
            val gUrl = GUTENDEX_API.toHttpUrl().newBuilder()
                .addQueryParameter("languages", "ru")
                .addQueryParameter("copyright", "false")
                .addQueryParameter("mime_type", "text/plain")
                .addQueryParameter("search", trimmed)
                .build()
            val body = executeGet(gUrl.toString())
            val arr = JSONObject(body).optJSONArray("results")
            if (arr != null) {
                val limit = arr.length().coerceAtMost(6)
                for (i in 0 until limit) {
                    val bookObj = arr.getJSONObject(i)
                    val formats = bookObj.optJSONObject("formats") ?: continue
                    val txtUrl = formats.optString("text/plain; charset=utf-8")
                        .ifBlank { formats.optString("text/plain") }
                    if (txtUrl.isBlank()) continue

                    val authorsArr = bookObj.optJSONArray("authors")
                    val authorName = if (authorsArr != null && authorsArr.length() > 0) {
                        authorsArr.getJSONObject(0).optString("name", "Автор")
                    } else {
                        "Классика"
                    }
                    val gId = bookObj.getInt("id")
                    val title = bookObj.getString("title")
                    val coverImg = formats.optString("image/jpeg").ifBlank { null }
                    results += CatalogBook(
                        id = "gutendex_$gId",
                        title = title,
                        author = authorName,
                        description = "Книга из открытого архива Project Gutenberg (полный текст UTF-8).",
                        speechBenefit = "Подходит для чтения вслух и расширения словарного запаса.",
                        category = BookCategory.BIG_NOVELS,
                        source = BookSource.GUTENDEX,
                        sourceRef = txtUrl,
                        coverVariant = listOf("indigo", "novel", "terracotta", "emerald")[i % 4],
                        estimatedPages = 220,
                        yearLabel = "Gutenberg",
                        coverImageUrl = coverImg
                    )
                }
            }
        }.onFailure { Log.w(TAG, "Gutendex search failed", it) }

        results
    }

    suspend fun downloadAndSaveBook(
        catalogBook: CatalogBook,
        onProgress: (DownloadProgress) -> Unit
    ): BookEntity = withContext(Dispatchers.IO) {
        var chapters: List<ChapterEntity> = when (catalogBook.source) {
            BookSource.WIKISOURCE -> fetchWikisourceBook(catalogBook, onProgress)
            BookSource.GUTENDEX -> fetchGutendexBook(catalogBook, onProgress)
        }

        if (chapters.isEmpty()) {
            throw IOException("Не удалось получить чистый текст «${catalogBook.title}». Попробуйте другое произведение.")
        }

        // Enrich opening chapter with authentic book illustrations from Wikipedia if none were embedded
        val hasAnyIllustration = chapters.any { it.content.contains(ILLUSTRATION_PREFIX) }
        if (!hasAnyIllustration) {
            val wikiIllustrations = fetchWikipediaIllustrations(
                title = cleanQueryTitle(catalogBook.title),
                author = cleanAuthorForWiki(catalogBook.author)
            )
            if (wikiIllustrations.isNotEmpty()) {
                chapters = chapters.mapIndexed { idx, ch ->
                    if (idx == 0) {
                        val enriched = insertIllustrationIntoChapter(ch.content, wikiIllustrations.first())
                        ch.copy(content = enriched)
                    } else if (idx == (chapters.size / 2).coerceAtLeast(1) && wikiIllustrations.size > 1) {
                        val enriched = insertIllustrationIntoChapter(ch.content, wikiIllustrations[1])
                        ch.copy(content = enriched)
                    } else ch
                }
            }
        }

        val resolvedCoverUrl = catalogBook.coverImageUrl
            ?: coverPrefs?.getString(catalogBook.id, null)
            ?: resolveWikipediaCoverUrl(catalogBook.title, catalogBook.author)?.also { url ->
                coverPrefs?.edit()?.putString(catalogBook.id, url)?.apply()
            }

        val totalWords = chapters.sumOf { it.wordCount }
        val estimatedPages = max(1, totalWords / 250)
        val entity = BookEntity(
            id = catalogBook.id,
            title = catalogBook.title,
            author = catalogBook.author,
            description = catalogBook.description,
            speechBenefit = catalogBook.speechBenefit,
            category = catalogBook.category.name,
            source = catalogBook.source.name,
            sourceRef = catalogBook.sourceRef,
            coverVariant = catalogBook.coverVariant,
            estimatedPages = estimatedPages,
            wordCount = totalWords,
            totalChapters = chapters.size,
            downloadedChapters = chapters.size,
            currentChapterIndex = 0,
            currentParagraphIndex = 0,
            lastReadAt = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            isDownloaded = true,
            coverImageUrl = resolvedCoverUrl
        )

        dao.upsertBook(entity)
        dao.deleteChaptersForBook(entity.id)
        dao.upsertChapters(chapters)
        entity
    }

    private fun resolveWikipediaCoverUrl(title: String, author: String): String? {
        val candidates = listOf(
            cleanQueryTitle(title),
            cleanAuthorForWiki(author)
        ).filter { it.length >= 3 }
        for (queryTitle in candidates) {
            val found = fetchWikipediaThumbnailsBatch(listOf(queryTitle))[queryTitle]
            if (found != null) return found
        }
        return null
    }

    private fun fetchWikipediaIllustrations(title: String, author: String): List<Pair<String, String>> {
        if (title.length < 3) return emptyList()
        return runCatching {
            val listUrl = WIKIPEDIA_API.toHttpUrl().newBuilder()
                .addQueryParameter("action", "query")
                .addQueryParameter("format", "json")
                .addQueryParameter("titles", title)
                .addQueryParameter("prop", "images")
                .addQueryParameter("imlimit", "14")
                .addQueryParameter("redirects", "1")
                .build()
            val body = executeGet(listUrl.toString())
            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages")
                ?: return@runCatching emptyList()

            val imageTitles = mutableListOf<String>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key == "-1") continue
                val imagesArr = pages.optJSONObject(key)?.optJSONArray("images") ?: continue
                for (i in 0 until imagesArr.length()) {
                    val imgTitle = imagesArr.optJSONObject(i)?.optString("title").orEmpty()
                    val lower = imgTitle.lowercase()
                    if (imgTitle.isBlank()) continue
                    if (IGNORED_IMAGE_KEYWORDS.any { it in lower }) continue
                    if (!lower.endsWith(".jpg") && !lower.endsWith(".jpeg") && !lower.endsWith(".png")) continue
                    if ("portrait" in lower && imageTitles.isNotEmpty()) continue
                    imageTitles += imgTitle
                    if (imageTitles.size >= 4) break
                }
            }
            if (imageTitles.isEmpty()) return@runCatching emptyList()

            val infoUrl = WIKIPEDIA_API.toHttpUrl().newBuilder()
                .addQueryParameter("action", "query")
                .addQueryParameter("format", "json")
                .addQueryParameter("titles", imageTitles.joinToString("|"))
                .addQueryParameter("prop", "imageinfo")
                .addQueryParameter("iiprop", "url|size")
                .addQueryParameter("iiurlwidth", "760")
                .build()
            val infoBody = executeGet(infoUrl.toString())
            val infoPages = JSONObject(infoBody).optJSONObject("query")?.optJSONObject("pages")
                ?: return@runCatching emptyList()

            val results = mutableListOf<Pair<String, String>>()
            val infoKeys = infoPages.keys()
            while (infoKeys.hasNext()) {
                val key = infoKeys.next()
                val page = infoPages.optJSONObject(key) ?: continue
                val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val width = info.optInt("width", 0)
                val height = info.optInt("height", 0)
                if (width < 240 || height < 180) continue
                val thumbUrl = info.optString("thumburl")
                    .ifBlank { info.optString("url") }
                    .takeIf { isValidRasterThumb(it) } ?: continue
                val rawCaption = page.optString("title")
                    .removePrefix("File:")
                    .removePrefix("Файл:")
                    .substringBeforeLast(".")
                    .replace("_", " ")
                    .replace("|", "/")
                    .trim()
                val caption = if (rawCaption.length in 4..80 && !rawCaption.all { it.isDigit() }) {
                    rawCaption
                } else {
                    "Иллюстрация к произведению «$title» ($author)"
                }
                results += thumbUrl to caption
                if (results.size >= 2) break
            }
            results
        }.getOrDefault(emptyList())
    }

    private fun insertIllustrationIntoChapter(content: String, illustration: Pair<String, String>): String {
        val marker = "$ILLUSTRATION_PREFIX${illustration.first}|${illustration.second}$ILLUSTRATION_SUFFIX"
        val paragraphs = content.split(Regex("\\n{2,}")).toMutableList()
        if (paragraphs.isEmpty()) return marker
        val insertIndex = if (paragraphs.size >= 3) 2 else 1.coerceAtMost(paragraphs.size)
        paragraphs.add(insertIndex, marker)
        return paragraphs.joinToString("\n\n")
    }

    private suspend fun fetchWikisourceBook(
        book: CatalogBook,
        onProgress: (DownloadProgress) -> Unit
    ): List<ChapterEntity> {
        val rootTitle = book.sourceRef
        val isSingleStory = book.category == BookCategory.STORIES
        onProgress(DownloadProgress(book.id, "Ищем главы в Викитеке…", 0, 1))

        // Discover subpages thoroughly using full prefix pagination + direct index links
        val allPagesSubpages = findWikisourceSubpages(rootTitle)
        val linkedSubpages = findLinkedChapterPages(rootTitle)
        val combinedRaw = (allPagesSubpages + linkedSubpages).distinct()
        val literaryChapters = filterLiterarySubpages(rootTitle, combinedRaw)
            .sortedWith { a, b -> compareNaturalPath(rootTitle, a, b) }

        if (isSingleStory) {
            val rootText = stripLeadingDuplicateTitle(fetchWikisourcePagePlainText(rootTitle), book.title)
            val looksLikeEditionChooser = rootText.length < 900 &&
                combinedRaw.any { isEditionSubpageName(it.removePrefix("$rootTitle/")) }

            if (rootText.length >= 900 && !looksLikeEditionChooser) {
                onProgress(DownloadProgress(book.id, "Оформляем страницы…", 2, 2))
                return splitIntoReadableChapters(book.id, rootText, singleChapterTitle = book.title)
            }
            if (combinedRaw.isNotEmpty()) {
                val chosenPage = if (literaryChapters.size == 1) {
                    literaryChapters.first()
                } else {
                    pickBestEditionSubpage(combinedRaw)
                }
                onProgress(DownloadProgress(book.id, "Загружаем чистое издание…", 1, 2))
                val cleanText = stripLeadingDuplicateTitle(fetchWikisourcePagePlainText(chosenPage), book.title)
                if (cleanText.length >= 250) {
                    onProgress(DownloadProgress(book.id, "Оформляем страницы…", 2, 2))
                    return splitIntoReadableChapters(book.id, cleanText, singleChapterTitle = book.title)
                }
            }
            if (rootText.length >= 250) {
                onProgress(DownloadProgress(book.id, "Оформляем страницы…", 2, 2))
                return splitIntoReadableChapters(book.id, rootText, singleChapterTitle = book.title)
            }
        }

        // Multi-chapter works (novels, novellas, plays, science, philosophy)
        var targetPages = literaryChapters
        if (targetPages.isEmpty() && combinedRaw.isNotEmpty()) {
            val bestEdition = pickBestEditionSubpage(combinedRaw)
            val nestedFromEdition = filterLiterarySubpages(
                bestEdition,
                findWikisourceSubpages(bestEdition) + findLinkedChapterPages(bestEdition)
            ).sortedWith { a, b -> compareNaturalPath(bestEdition, a, b) }
            targetPages = if (nestedFromEdition.isNotEmpty()) nestedFromEdition else listOf(bestEdition)
        }

        if (targetPages.isNotEmpty()) {
            val maxChapters = when (book.category) {
                BookCategory.BIG_NOVELS -> 160
                BookCategory.NOVELLAS, BookCategory.WORLD -> 96
                else -> 64
            }
            val capped = targetPages.take(maxChapters)
            val completedCount = AtomicInteger(0)
            val semaphore = Semaphore(6)

            val fetchedPairs: List<Pair<String, String>> = coroutineScope {
                capped.map { pageTitle ->
                    async {
                        semaphore.withPermit {
                            val text = runCatching {
                                stripLeadingDuplicateTitle(fetchWikisourcePagePlainText(pageTitle), book.title)
                            }.getOrDefault("")
                            val done = completedCount.incrementAndGet()
                            if (done == 1 || done == capped.size || done % 3 == 0) {
                                onProgress(
                                    DownloadProgress(
                                        book.id,
                                        "Загружаем раздел $done из ${capped.size}…",
                                        done,
                                        capped.size
                                    )
                                )
                            }
                            pageTitle to text
                        }
                    }
                }.awaitAll()
            }

            // Expand up to 1 level deeper if any page turned out to be a short TOC hub with nested sub-chapters
            val expandedTexts = mutableListOf<Pair<String, String>>()
            for ((pageTitle, text) in fetchedPairs) {
                if (text.length < 280) {
                    val nested = filterLiterarySubpages(
                        pageTitle,
                        findWikisourceSubpages(pageTitle) + findLinkedChapterPages(pageTitle)
                    ).sortedWith { a, b -> compareNaturalPath(pageTitle, a, b) }
                    if (nested.isNotEmpty()) {
                        coroutineScope {
                            nested.take(24).map { childTitle ->
                                async {
                                    semaphore.withPermit {
                                        childTitle to runCatching {
                                            stripLeadingDuplicateTitle(fetchWikisourcePagePlainText(childTitle), book.title)
                                        }.getOrDefault("")
                                    }
                                }
                            }.awaitAll()
                        }.forEach { expandedTexts += it }
                        continue
                    }
                }
                if (text.length >= 100) {
                    expandedTexts += (pageTitle to text)
                }
            }

            val result = mutableListOf<ChapterEntity>()
            expandedTexts.forEach { (pageTitle, cleanText) ->
                if (cleanText.length >= 100) {
                    val titleCandidate = cleanChapterTitle(
                        rawSuffix = pageTitle.removePrefix("$rootTitle/"),
                        fallbackIndex = result.size + 1
                    )
                    val words = countWords(cleanText)
                    if (words >= 30 || expandedTexts.size == 1) {
                        result += ChapterEntity(
                            bookId = book.id,
                            chapterIndex = result.size,
                            title = if (expandedTexts.size == 1 && isEditionSubpageName(pageTitle.removePrefix("$rootTitle/"))) {
                                book.title
                            } else {
                                titleCandidate
                            },
                            content = cleanText,
                            wordCount = words
                        )
                    }
                }
            }

            if (result.size == 1 && result.first().wordCount > 2200) {
                return splitIntoReadableChapters(
                    bookId = book.id,
                    rawText = result.first().content,
                    singleChapterTitle = result.first().title
                )
            }

            val totalWords = result.sumOf { it.wordCount }
            if (result.isNotEmpty() && totalWords >= 300) return result
        }

        // Single-page work fallback
        onProgress(DownloadProgress(book.id, "Загружаем текст произведения…", 1, 2))
        val fullText = stripLeadingDuplicateTitle(fetchWikisourcePagePlainText(rootTitle), book.title)
        if (fullText.length < 150) {
            throw IOException("Страница «$rootTitle» не содержит полного текста. Попробуйте найти другое издание.")
        }
        onProgress(DownloadProgress(book.id, "Оформляем страницы…", 2, 2))
        return splitIntoReadableChapters(book.id, fullText, singleChapterTitle = book.title)
    }

    private fun findLinkedChapterPages(rootTitle: String): List<String> {
        val parseUrl = WIKISOURCE_API.toHttpUrl().newBuilder()
            .addQueryParameter("action", "parse")
            .addQueryParameter("format", "json")
            .addQueryParameter("prop", "links")
            .addQueryParameter("redirects", "1")
            .addQueryParameter("page", rootTitle)
            .build()
        val body = runCatching { executeGet(parseUrl.toString()) }.getOrNull() ?: return emptyList()
        val links = JSONObject(body).optJSONObject("parse")?.optJSONArray("links") ?: return emptyList()
        val prefix = "$rootTitle/"
        val rawTitles = mutableListOf<String>()
        for (i in 0 until links.length()) {
            val obj = links.optJSONObject(i) ?: continue
            if (obj.optInt("ns", -1) != 0) continue
            if (!obj.has("exists")) continue
            val t = obj.optString("*")
            if (t.startsWith(prefix)) rawTitles += t
        }
        return rawTitles.distinct()
    }

    private fun findWikisourceSubpages(rootTitle: String): List<String> {
        val rawTitles = mutableListOf<String>()
        val prefix = "$rootTitle/"
        var apContinue: String? = null
        var pageLoops = 0

        do {
            val urlBuilder = WIKISOURCE_API.toHttpUrl().newBuilder()
                .addQueryParameter("action", "query")
                .addQueryParameter("format", "json")
                .addQueryParameter("list", "allpages")
                .addQueryParameter("apnamespace", "0")
                .addQueryParameter("aplimit", "500")
                .addQueryParameter("apprefix", prefix)
            if (!apContinue.isNullOrBlank()) {
                urlBuilder.addQueryParameter("apcontinue", apContinue)
            }
            val body = runCatching { executeGet(urlBuilder.build().toString()) }.getOrNull() ?: break
            val json = JSONObject(body)
            val arr = json.optJSONObject("query")?.optJSONArray("allpages") ?: break
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i)?.optString("title").orEmpty()
                if (t.startsWith(prefix)) rawTitles += t
            }
            apContinue = json.optJSONObject("continue")?.optString("apcontinue")?.takeIf { it.isNotBlank() }
            pageLoops++
        } while (apContinue != null && pageLoops < 3)

        if (rawTitles.isEmpty()) {
            val url = WIKISOURCE_API.toHttpUrl().newBuilder()
                .addQueryParameter("action", "query")
                .addQueryParameter("format", "json")
                .addQueryParameter("list", "prefixsearch")
                .addQueryParameter("psnamespace", "0")
                .addQueryParameter("pslimit", "100")
                .addQueryParameter("pssearch", prefix)
                .build()
            val body = runCatching { executeGet(url.toString()) }.getOrNull()
            val arr = body?.let { JSONObject(it).optJSONObject("query")?.optJSONArray("prefixsearch") }
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val t = arr.optJSONObject(i)?.optString("title").orEmpty()
                    if (t.startsWith(prefix)) rawTitles += t
                }
            }
        }
        return rawTitles.distinct()
    }

    private fun fetchWikisourcePagePlainText(pageTitle: String): String {
        val parseUrl = WIKISOURCE_API.toHttpUrl().newBuilder()
            .addQueryParameter("action", "parse")
            .addQueryParameter("format", "json")
            .addQueryParameter("prop", "text")
            .addQueryParameter("redirects", "1")
            .addQueryParameter("page", pageTitle)
            .build()

        val parseBody = runCatching { executeGet(parseUrl.toString()) }.getOrNull()
        if (parseBody != null) {
            val html = JSONObject(parseBody)
                .optJSONObject("parse")
                ?.optJSONObject("text")
                ?.optString("*", "")
                .orEmpty()
            val cleaned = cleanWikisourceHtml(html)
            if (cleaned.length >= 120) return cleaned
        }

        val extUrl = WIKISOURCE_API.toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("format", "json")
            .addQueryParameter("prop", "extracts")
            .addQueryParameter("explaintext", "1")
            .addQueryParameter("redirects", "1")
            .addQueryParameter("titles", pageTitle)
            .build()

        val extBody = executeGet(extUrl.toString())
        val pages = JSONObject(extBody).optJSONObject("query")?.optJSONObject("pages")
            ?: return ""
        val keys = pages.keys()
        if (keys.hasNext()) {
            val first = pages.getJSONObject(keys.next())
            return filterBoilerplateParagraphs(first.optString("extract", "").trim())
        }
        return ""
    }

    private fun fetchGutendexBook(
        book: CatalogBook,
        onProgress: (DownloadProgress) -> Unit
    ): List<ChapterEntity> {
        onProgress(DownloadProgress(book.id, "Скачиваем книгу из Project Gutenberg…", 1, 2))
        val raw = executeGet(book.sourceRef)
        val stripped = filterBoilerplateParagraphs(stripGutenbergBoilerplate(raw))
        onProgress(DownloadProgress(book.id, "Формируем главы…", 2, 2))
        return splitIntoReadableChapters(book.id, stripped, singleChapterTitle = book.title)
    }

    private fun splitIntoReadableChapters(
        bookId: String,
        rawText: String,
        singleChapterTitle: String = "Полный текст"
    ): List<ChapterEntity> {
        val paragraphs = rawText
            .split(Regex("\\n{2,}"))
            .map { it.replace(Regex("[ \\t]+"), " ").trim() }
            .filter { it.length >= 2 }

        if (paragraphs.isEmpty()) return emptyList()

        val totalWords = paragraphs.sumOf { countWords(it) }
        if (totalWords <= 2000) {
            return listOf(
                ChapterEntity(
                    bookId = bookId,
                    chapterIndex = 0,
                    title = cleanChapterTitle(singleChapterTitle, 1),
                    content = paragraphs.joinToString("\n\n"),
                    wordCount = totalWords
                )
            )
        }

        val chapters = mutableListOf<ChapterEntity>()
        val buffer = mutableListOf<String>()
        var bufferWords = 0
        var activeHeading: String? = null
        val targetWords = 1500

        fun flushChapter() {
            if (buffer.isEmpty()) return
            val title = activeHeading ?: "Часть ${chapters.size + 1}"
            chapters += ChapterEntity(
                bookId = bookId,
                chapterIndex = chapters.size,
                title = title,
                content = buffer.joinToString("\n\n"),
                wordCount = bufferWords
            )
            buffer.clear()
            bufferWords = 0
            activeHeading = null
        }

        for (p in paragraphs) {
            val w = countWords(p)
            val looksLikeHeading = p.length < 64 && (
                p.startsWith("Глава ", ignoreCase = true) ||
                    p.startsWith("Действие ", ignoreCase = true) ||
                    p.startsWith("Часть ", ignoreCase = true) ||
                    p.startsWith("Явление ", ignoreCase = true) ||
                    p.startsWith("Письмо ", ignoreCase = true) ||
                    Regex("^[IVXLC]+\\.?$").matches(p) ||
                    Regex("^\\d+\\.$").matches(p)
                )

            if (looksLikeHeading) {
                if (bufferWords >= 450) {
                    flushChapter()
                }
                if (activeHeading == null) {
                    activeHeading = p.trimEnd('.')
                    continue
                }
            }

            buffer += p
            bufferWords += w

            if (bufferWords >= targetWords && buffer.size >= 4) {
                flushChapter()
            }
        }

        flushChapter()
        return chapters
    }

    private fun executeGet(url: String): String {
        var lastError: IOException? = null
        for (attempt in 0..1) {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val ioe = IOException("Ошибка сети (${response.code}). Проверьте подключение к интернету.")
                        if (response.code in 500..599 && attempt == 0) {
                            lastError = ioe
                        } else {
                            throw ioe
                        }
                    } else {
                        return response.body?.string() ?: ""
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                lastError = e
                if (attempt == 1) throw e
            }
        }
        throw (lastError ?: IOException("Не удалось выполнить сетевой запрос."))
    }

    companion object {
        private val BLOCK_ATTR_KEYWORDS = listOf(
            "headertemplate", "ws-header", "headercontainer", "license", "otd-box",
            "sister-projects", "sisterprojects", "navbox", "infobox", "toc",
            "metadata", "noprint", "mw-editsection", "reference", "reflist",
            "catlinks", "plainlinks", "hlist", "navigation", "subpages",
            "ws-noexport", "ambox", "ombox", "tmbox", "mbox", "printfooter",
            "boilerplate", "wikisource-header", "mw-collapsible-toggle"
        )

        private val BOILERPLATE_SUBSTRINGS = listOf(
            "общественное достояние",
            "ст. 1281 гк рф",
            "срок охраны авторского права",
            "обнародовано анонимно",
            "является переводом или иным производным",
            "источник:",
            "опубл.:",
            "дата создания:",
            "материал из викитеки",
            "эта страница в последний раз",
            "энциклопедииивнешние",
            "энциклопедии и внешние ссылки",
            "внешние ссылки",
            "лаборатория фантастики",
            "store norske leksikon",
            "britannica online",
            "википроекты",
            "викитека",
            "википедия",
            "викицитатник",
            "викисклад",
            "фото, аудио и видео",
            "цитаты и афоризмы",
            "az.lib.ru",
            "фэб со ссылкой",
            "полное собрание сочинений и писем"
        )

        private val EXACT_NOISE_LINES = setOf(
            "содержание",
            "новости",
            "данные",
            "примечания",
            "комментарии",
            "версия 1",
            "версия 2",
            "версия 3",
            "энциклопедии",
            "внешние ссылки",
            "оглавление",
            "вверх"
        )

        private val STRICT_LEGAL_SUBSTRINGS = listOf(
            "общественное достояние",
            "ст. 1281 гк рф",
            "срок охраны авторского права",
            "обнародовано анонимно",
            "является переводом или иным производным",
            "материал из викитеки",
            "эта страница в последний раз"
        )

        const val ILLUSTRATION_PREFIX = "[[ILLUST:"
        const val ILLUSTRATION_SUFFIX = "]]"

        private val IGNORED_IMAGE_KEYWORDS = listOf(
            ".svg", "icon", "logo", "button", "arrow", "flag", "seal", "badge",
            "padlock", "disambig", "pd-icon", "commons-", "wikisource", "wikipedia",
            "wikiquote", "wiktionary", "wikivoyage", "wikimedia", "stub", "ambox",
            "emblem", "star", "medal", "question_book", "oojs", "crystal_clear",
            "nuvola_", "gutenberg_logo"
        )

        private val FOOTNOTE_BRACKET_REGEX = Regex("\\s*\\[(?:\\d+|прим\\.?\\s*\\d*|ред\\.?|править|источник\\??|к\\.?|сн\\.?)]", RegexOption.IGNORE_CASE)
        private val SEPARATOR_LINE_REGEX = Regex("^[-_*─—·\\s]{3,}$")
        private val EDITION_TITLE_NOISE_REGEX = Regex("\\s*(?:/|·)?\\s*(?:ПСС(?:\\s+\\d{4})?|\\(ВТ\\)|\\(ДО\\)|\\(ОРФ\\))", RegexOption.IGNORE_CASE)

        fun isValidRasterThumb(url: String): Boolean {
            if (!url.startsWith("https://")) return false
            val lower = url.lowercase()
            if (IGNORED_IMAGE_KEYWORDS.any { it in lower }) return false
            return lower.contains(".jpg") || lower.contains(".jpeg") || lower.contains(".png") || lower.contains(".webp")
        }

        fun cleanChapterTitle(rawSuffix: String, fallbackIndex: Int): String {
            val cleaned = rawSuffix
                .replace("/", " · ")
                .replace(EDITION_TITLE_NOISE_REGEX, "")
                .replace(Regex("\\s*·\\s*$"), "")
                .replace(Regex("^\\s*·\\s*"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
            return if (cleaned.isBlank() || isEditionSubpageName(cleaned)) {
                "Глава $fallbackIndex"
            } else {
                cleaned
            }
        }

        /**
         * Cleans already-saved legacy chapter titles (e.g. "ПСС 1903 (ВТ)") from older DB versions.
         */
        fun sanitizeStoredChapterTitle(storedTitle: String, bookTitle: String, chapterIndex: Int, totalChapters: Int): String {
            val trimmed = storedTitle.trim()
            if (trimmed.isEmpty()) return if (totalChapters <= 1) bookTitle else "Глава ${chapterIndex + 1}"
            if (isEditionSubpageName(trimmed)) {
                return if (totalChapters <= 1) bookTitle else "Глава ${chapterIndex + 1}"
            }
            val cleaned = EDITION_TITLE_NOISE_REGEX.replace(trimmed, "")
                .replace(Regex("\\s+"), " ")
                .trim(' ', '·', '/')
            return cleaned.ifEmpty { if (totalChapters <= 1) bookTitle else "Глава ${chapterIndex + 1}" }
        }

        /**
         * Repairs legacy cached chapter text containing raw HTML entities (e.g. "&#x2007;") or trailing footnotes.
         */
        fun sanitizeStoredChapterContent(rawContent: String, bookTitle: String): String {
            val decoded = decodeHtmlEntities(rawContent)
            val cleaned = filterBoilerplateParagraphs(decoded)
            return stripLeadingDuplicateTitle(cleaned, bookTitle)
        }

        private fun hasBlockedClassOrId(attrs: String): Boolean {
            val attrValMatches = Regex("""(?is)\b(?:class|id)\s*=\s*["']([^"']+)["']""").findAll(attrs)
            for (m in attrValMatches) {
                val tokens = m.groupValues[1].lowercase().split(Regex("[\\s,]+"))
                for (tok in tokens) {
                    if (tok in BLOCK_ATTR_KEYWORDS) return true
                }
            }
            return false
        }

        private fun extractInlineIllustrations(html: String): String {
            var working = html
            val figureRegex = Regex("(?is)<figure\\b[^>]*>(.*?)</figure>")
            working = figureRegex.replace(working) { match ->
                val inner = match.groupValues[1]
                val imgTag = Regex("(?is)<img\\b[^>]*>").find(inner)?.value ?: return@replace ""
                val url = extractBestImageUrl(imgTag) ?: return@replace ""
                val captionRaw = Regex("(?is)<figcaption[^>]*>(.*?)</figcaption>").find(inner)?.groupValues?.get(1).orEmpty()
                val caption = decodeHtmlEntities(captionRaw.replace(Regex("(?is)<[^>]+>"), " "))
                    .replace(Regex("\\s+"), " ").replace("|", "/").trim().take(120)
                "\n\n$ILLUSTRATION_PREFIX$url|$caption$ILLUSTRATION_SUFFIX\n\n"
            }

            val imgRegex = Regex("(?is)<img\\b[^>]*>")
            working = imgRegex.replace(working) { match ->
                val imgTag = match.value
                val url = extractBestImageUrl(imgTag) ?: return@replace ""
                val alt = Regex("""(?is)\balt\s*=\s*["']([^"']*)["']""").find(imgTag)?.groupValues?.get(1).orEmpty()
                val caption = decodeHtmlEntities(alt).replace("|", "/").trim().take(100)
                "\n\n$ILLUSTRATION_PREFIX$url|$caption$ILLUSTRATION_SUFFIX\n\n"
            }
            return working
        }

        private fun extractBestImageUrl(imgTag: String): String? {
            val width = Regex("""(?is)\bwidth\s*=\s*["']?(\d+)""").find(imgTag)?.groupValues?.get(1)?.toIntOrNull()
            val height = Regex("""(?is)\bheight\s*=\s*["']?(\d+)""").find(imgTag)?.groupValues?.get(1)?.toIntOrNull()
            if (width != null && width < 80) return null
            if (height != null && height < 64) return null

            val rawSrc = Regex("""(?is)\bdata-src\s*=\s*["']([^"']+)["']""").find(imgTag)?.groupValues?.get(1)
                ?: Regex("""(?is)\bsrc\s*=\s*["']([^"']+)["']""").find(imgTag)?.groupValues?.get(1)
                ?: return null
            val lower = rawSrc.lowercase()
            if (IGNORED_IMAGE_KEYWORDS.any { it in lower }) return null
            if (!lower.contains(".jpg") && !lower.contains(".jpeg") && !lower.contains(".png") && !lower.contains(".webp")) {
                return null
            }

            val normalized = when {
                rawSrc.startsWith("//") -> "https:$rawSrc"
                rawSrc.startsWith("http://") -> rawSrc.replaceFirst("http://", "https://")
                rawSrc.startsWith("https://") -> rawSrc
                else -> return null
            }
            return normalized.replace(Regex("/\\d+px-"), "/760px-")
        }

        fun cleanWikisourceHtml(rawHtml: String): String {
            if (rawHtml.isBlank()) return ""

            var working = rawHtml
                .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
                .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")

            working = removeBalancedBlocks(working, "table") { attrs -> hasBlockedClassOrId(attrs) }
            working = removeBalancedBlocks(working, "div") { attrs -> hasBlockedClassOrId(attrs) }
            working = removeBalancedBlocks(working, "sup") { attrs -> hasBlockedClassOrId(attrs) }
            working = removeBalancedBlocks(working, "span") { attrs -> hasBlockedClassOrId(attrs) }

            val outerPlainLen = working.replace(Regex("(?is)<[^>]+>"), "").trim().length

            val textDivs = extractBalancedBlocks(working, "div") { attrs ->
                val lower = attrs.lowercase()
                Regex("""\b(class|id)\s*=\s*["'][^"']*\btext\b""").containsMatchIn(lower)
            }
            if (textDivs.isNotEmpty()) {
                val longest = textDivs.maxByOrNull { it.length }
                val modernLong = textDivs
                    .filter { it.count { ch -> ch == 'ѣ' || ch == 'ѳ' } <= 1 }
                    .maxByOrNull { it.length }
                val candidate = if (modernLong != null && longest != null && modernLong.length >= longest.length * 0.72) {
                    modernLong
                } else {
                    longest
                }
                val candidatePlainLen = candidate?.replace(Regex("(?is)<[^>]+>"), "")?.trim()?.length ?: 0
                if (!candidate.isNullOrBlank() && candidatePlainLen >= outerPlainLen * 0.40 && candidatePlainLen >= 300) {
                    working = candidate
                }
            }

            working = extractInlineIllustrations(working)

            val text = decodeHtmlEntities(
                working
                    .replace(Regex("(?is)<br\\s*/?>"), "\n")
                    .replace(Regex("(?is)</p>|</div>|</li>|</h[1-6]>|</tr>"), "\n\n")
                    .replace(Regex("(?is)<[^>]+>"), "")
            )

            return filterBoilerplateParagraphs(text)
        }

        private val CHAPTER_HEADING_KEYWORDS = listOf(
            "глава", "часть", "действие", "акт", "явление", "книга",
            "том", "письмо", "ночь", "песнь", "сцена", "пролог", "эпилог",
            "предисловие", "введение", "послесловие", "томъ"
        )

        private val EDITION_KEYWORDS = listOf(
            "(вт)", "(до)", "дореф", "/до", "псс", "осколки", "журнал",
            "газета", "альманах", "собр", "изд", "редакц", "версия",
            "рукопис", "вариант", "черновик", "примечан", "комментар",
            "иллюстрац", "критик", "действующие лица", "оглавление",
            "перевод", "стрекоза", "будильник", "новое время", "русская мысль",
            "нива", "современник", "отечественные записки", "вестник европы"
        )

        private val YEAR_REGEX = Regex("\\b(17|18|19|20)\\d{2}\\b")
        private val EXACT_EDITION_TAGS = setOf("до", "вт", "орф", "совр", "д", "а", "б")

        fun isEditionSubpageName(suffix: String): Boolean {
            val lower = suffix.lowercase().trim()
            if (lower in EXACT_EDITION_TAGS) return true
            if (CHAPTER_HEADING_KEYWORDS.any { lower.startsWith(it) || " $it " in lower }) {
                return false
            }
            if (EDITION_KEYWORDS.any { it in lower }) return true
            if (YEAR_REGEX.containsMatchIn(lower) && !lower.contains("глава") && !lower.contains("часть")) {
                return true
            }
            return false
        }

        fun filterLiterarySubpages(rootTitle: String, rawTitles: List<String>): List<String> {
            val prefix = "$rootTitle/"
            val distinct = rawTitles.filter { it.startsWith(prefix) }.distinct()
            val nonNoise = distinct.filter { t ->
                val lower = t.removePrefix(prefix).lowercase()
                !lower.contains("примечан") &&
                    !lower.contains("комментар") &&
                    !lower.contains("дореф") &&
                    !lower.contains("/до") &&
                    !lower.endsWith("/до") &&
                    !lower.contains("(до)") &&
                    !lower.contains("вариант") &&
                    !lower.contains("иллюстрац") &&
                    !lower.contains("критик") &&
                    !lower.contains("действующие лица") &&
                    !lower.contains("оглавление")
            }

            // Drop ancestor hub pages if deeper leaf sub-chapters exist under them
            val leavesOnly = nonNoise.filter { candidate ->
                val childPrefix = "$candidate/"
                nonNoise.none { other -> other != candidate && other.startsWith(childPrefix) }
            }

            val trueChapters = leavesOnly.filter { t ->
                val segments = t.removePrefix(prefix).split("/")
                val leaf = segments.lastOrNull().orEmpty()
                if (segments.size == 1) {
                    !isEditionSubpageName(leaf)
                } else {
                    !isEditionSubpageName(leaf) || CHAPTER_HEADING_KEYWORDS.any { kw ->
                        leaf.lowercase().contains(kw)
                    }
                }
            }
            return trueChapters
        }

        fun pickBestEditionSubpage(subpages: List<String>): String {
            return subpages.sortedWith(
                compareBy<String>(
                    { if (it.contains("(ВТ)", ignoreCase = true) || it.endsWith("/ВТ", ignoreCase = true)) 0 else 1 },
                    { if (it.contains("(ДО)", ignoreCase = true) || it.contains("дореф", ignoreCase = true) || it.endsWith("/ДО", ignoreCase = true)) 1 else 0 },
                    { if (it.count { ch -> ch == '/' } == 1) 0 else 1 },
                    { -(YEAR_REGEX.find(it)?.value?.toIntOrNull() ?: 0) }
                )
            ).first()
        }

        fun stripLeadingDuplicateTitle(rawText: String, bookTitle: String): String {
            val normalizedBookTitle = normalizeForTitleCompare(bookTitle)
            if (normalizedBookTitle.isEmpty()) return rawText

            val paragraphs = rawText.split(Regex("\\n{2,}")).toMutableList()
            while (paragraphs.isNotEmpty()) {
                val first = paragraphs.first().trim()
                val normalizedFirst = normalizeForTitleCompare(first)
                if (normalizedFirst == normalizedBookTitle ||
                    (first.length < 44 && first.equals(bookTitle.trim(), ignoreCase = true))
                ) {
                    paragraphs.removeAt(0)
                } else {
                    break
                }
            }
            return paragraphs.joinToString("\n\n").trim()
        }

        private fun normalizeForTitleCompare(input: String): String {
            return input.lowercase()
                .replace(Regex("[«»\"'„“()\\[\\].,!?:;—–\\-]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        fun filterBoilerplateParagraphs(rawText: String): String {
            val normalized = normalizeUnicodeSpaces(rawText)
            val paragraphs = normalized
                .replace("\r\n", "\n")
                .split(Regex("\\n{2,}"))
                .mapNotNull { block ->
                    val trimmedBlock = block.trim()
                    if (trimmedBlock.startsWith(ILLUSTRATION_PREFIX) && trimmedBlock.endsWith(ILLUSTRATION_SUFFIX)) {
                        return@mapNotNull trimmedBlock
                    }
                    if (SEPARATOR_LINE_REGEX.matches(trimmedBlock)) {
                        return@mapNotNull "✦"
                    }
                    block.lines()
                        .map { line ->
                            val withoutFootnotes = FOOTNOTE_BRACKET_REGEX.replace(line, "")
                            val cleanedLine = withoutFootnotes
                                .replace('\uFFFD', ' ')
                                .replace(Regex("[ \\t]+"), " ")
                                .trim()
                            when {
                                cleanedLine.startsWith("— ") -> "—\u00A0" + cleanedLine.substring(2).trimStart()
                                cleanedLine.startsWith("– ") -> "—\u00A0" + cleanedLine.substring(2).trimStart()
                                cleanedLine.startsWith("- ") && cleanedLine.length > 3 -> "—\u00A0" + cleanedLine.substring(2).trimStart()
                                else -> cleanedLine
                            }
                        }
                        .filter { it.isNotEmpty() }
                        .joinToString("\n")
                }
                .filter { p ->
                    val trimmed = p.trim()
                    if (trimmed.isEmpty()) return@filter false
                    if (trimmed.startsWith(ILLUSTRATION_PREFIX) && trimmed.endsWith(ILLUSTRATION_SUFFIX)) {
                        return@filter true
                    }
                    val lower = trimmed.lowercase()
                    if (lower in EXACT_NOISE_LINES) return@filter false
                    if (lower.startsWith("←") || lower.endsWith("→") || lower.startsWith("↑")) return@filter false
                    if (lower.startsWith("автор ") && lower.length < 65) return@filter false
                    if (Regex("^\\d{4}\\)\\s*(действие|глава|часть).*").matches(lower)) return@filter false
                    if (STRICT_LEGAL_SUBSTRINGS.any { it in lower }) return@filter false
                    if (lower.length < 240 && BOILERPLATE_SUBSTRINGS.any { it in lower }) return@filter false
                    true
                }

            val finalList = paragraphs.toMutableList()
            while (finalList.isNotEmpty() && finalList.last() == "✦") {
                finalList.removeAt(finalList.lastIndex)
            }

            return finalList
                .joinToString("\n\n")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
        }

        private fun removeBalancedBlocks(
            html: String,
            tagName: String,
            shouldRemove: (attrs: String) -> Boolean
        ): String {
            val openRegex = Regex("(?is)<$tagName\\b([^>]*)>")
            val tagTokenRegex = Regex("(?is)<(/?)$tagName\\b[^>]*>")
            val sb = StringBuilder(html.length)
            var cursor = 0

            while (cursor < html.length) {
                val match = openRegex.find(html, cursor)
                if (match == null) {
                    sb.append(html, cursor, html.length)
                    break
                }
                val attrs = match.groupValues[1]
                val selfClosing = match.value.endsWith("/>")
                if (!selfClosing && shouldRemove(attrs)) {
                    sb.append(html, cursor, match.range.first)
                    var depth = 1
                    var scanPos = match.range.last + 1
                    while (depth > 0 && scanPos < html.length) {
                        val nextTag = tagTokenRegex.find(html, scanPos) ?: break
                        if (nextTag.groupValues[1] == "/") {
                            depth--
                        } else if (!nextTag.value.endsWith("/>")) {
                            depth++
                        }
                        scanPos = nextTag.range.last + 1
                    }
                    cursor = scanPos
                } else {
                    sb.append(html, cursor, match.range.last + 1)
                    cursor = match.range.last + 1
                }
            }
            return sb.toString()
        }

        private fun extractBalancedBlocks(
            html: String,
            tagName: String,
            matchesTarget: (attrs: String) -> Boolean
        ): List<String> {
            val openRegex = Regex("(?is)<$tagName\\b([^>]*)>")
            val tagTokenRegex = Regex("(?is)<(/?)$tagName\\b[^>]*>")
            val results = mutableListOf<String>()
            var cursor = 0

            while (cursor < html.length) {
                val match = openRegex.find(html, cursor) ?: break
                val attrs = match.groupValues[1]
                val selfClosing = match.value.endsWith("/>")
                if (!selfClosing && matchesTarget(attrs)) {
                    var depth = 1
                    var scanPos = match.range.last + 1
                    var innerEnd = html.length
                    while (depth > 0 && scanPos < html.length) {
                        val nextTag = tagTokenRegex.find(html, scanPos) ?: break
                        if (nextTag.groupValues[1] == "/") {
                            depth--
                            if (depth == 0) {
                                innerEnd = nextTag.range.first
                            }
                        } else if (!nextTag.value.endsWith("/>")) {
                            depth++
                        }
                        scanPos = nextTag.range.last + 1
                    }
                    results += html.substring(match.range.last + 1, innerEnd)
                    cursor = scanPos
                } else {
                    cursor = match.range.last + 1
                }
            }
            return results
        }

        /**
         * Compares multi-segment paths like "Том 1/Часть 2/Глава IX" vs "Том 1/Часть 2/Глава X"
         * in true numerical & Roman-numeral order on every segment level.
         */
        fun compareNaturalPath(rootTitle: String, pathA: String, pathB: String): Int {
            val segsA = pathA.removePrefix("$rootTitle/").split("/")
            val segsB = pathB.removePrefix("$rootTitle/").split("/")
            val maxLen = max(segsA.size, segsB.size)
            for (i in 0 until maxLen) {
                val a = segsA.getOrNull(i) ?: return -1
                val b = segsB.getOrNull(i) ?: return 1
                val cmpOrder = extractNaturalOrder(a).compareTo(extractNaturalOrder(b))
                if (cmpOrder != 0) return cmpOrder
                val cmpLex = a.compareTo(b)
                if (cmpLex != 0) return cmpLex
            }
            return 0
        }

        fun extractNaturalOrder(title: String): Int {
            val lower = title.lowercase()
            if ("пролог" in lower || "предисловие" in lower || "введение" in lower) return 0
            if ("эпилог" in lower || "послесловие" in lower) return 9998

            val russianOrdinals = listOf(
                "перв" to 1, "втор" to 2, "трет" to 3, "четв" to 4, "пят" to 5,
                "шест" to 6, "седьм" to 7, "восьм" to 8, "девят" to 9, "десят" to 10,
                "одиннадцат" to 11, "двенадцат" to 12, "тринадцат" to 13, "четырнадцат" to 14,
                "пятнадцат" to 15, "шестнадцат" to 16, "семнадцат" to 17, "восемнадцат" to 18,
                "девятнадцат" to 19, "двадцат" to 20
            )
            for ((stem, num) in russianOrdinals.sortedByDescending { it.first.length }) {
                if (stem in lower) return num
            }

            val digits = Regex("(\\d+)").find(title)?.groupValues?.get(1)?.toIntOrNull()
            if (digits != null) return digits

            val roman = Regex("\\b([IVXLC]+)\\b").find(title)?.groupValues?.get(1)
            if (roman != null) return romanToInt(roman)

            return 999
        }

        private fun romanToInt(s: String): Int {
            if (s.isEmpty()) return 999
            val map = mapOf('I' to 1, 'V' to 5, 'X' to 10, 'L' to 50, 'C' to 100)
            var total = 0
            var prev = 0
            for (c in s.reversed()) {
                val v = map[c] ?: return 999
                if (v < prev) total -= v else total += v
                prev = v
            }
            return total
        }

        private val UNICODE_SPACE_REGEX = Regex("[\\u00A0\\u2000-\\u200A\\u202F\\u205F\\u3000]")
        private val ZERO_WIDTH_REGEX = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\uFEFF\\u00AD]")

        fun normalizeUnicodeSpaces(input: String): String {
            return input
                .replace(ZERO_WIDTH_REGEX, "")
                .replace(UNICODE_SPACE_REGEX, " ")
        }

        fun decodeHtmlEntities(input: String): String {
            val namedReplaced = input
                .replace("&nbsp;", " ")
                .replace("&thinsp;", " ")
                .replace("&ensp;", " ")
                .replace("&emsp;", " ")
                .replace("&numsp;", " ")
                .replace("&puncsp;", " ")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&lsquo;", "‘")
                .replace("&rsquo;", "’")
                .replace("&sbquo;", "‚")
                .replace("&laquo;", "«")
                .replace("&raquo;", "»")
                .replace("&bdquo;", "„")
                .replace("&ldquo;", "“")
                .replace("&rdquo;", "”")
                .replace("&mdash;", "—")
                .replace("&ndash;", "–")
                .replace("&minus;", "−")
                .replace("&hellip;", "…")
                .replace("&deg;", "°")
                .replace("&bull;", "•")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&copy;", "©")
                .replace("&sect;", "§")
                .replace("&times;", "×")
                .replace("&#39;", "'")
                .replace("&#160;", " ")
                .replace("&#8212;", "—")
                .replace("&#8211;", "–")
                .replace("&#8230;", "…")
                .replace("&#171;", "«")
                .replace("&#187;", "»")

            val hexDecoded = Regex("&#[xX]([0-9a-fA-F]+);").replace(namedReplaced) { m ->
                val cp = m.groupValues[1].toIntOrNull(16)
                if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else ""
            }
            val decDecoded = Regex("&#(\\d+);").replace(hexDecoded) { m ->
                val cp = m.groupValues[1].toIntOrNull(10)
                if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else ""
            }
            val ampFixed = decDecoded.replace("&amp;", "&")
            val secondPassHex = Regex("&#[xX]([0-9a-fA-F]+);").replace(ampFixed) { m ->
                val cp = m.groupValues[1].toIntOrNull(16)
                if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else ""
            }
            val secondPassDec = Regex("&#(\\d+);").replace(secondPassHex) { m ->
                val cp = m.groupValues[1].toIntOrNull(10)
                if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else ""
            }
            return normalizeUnicodeSpaces(secondPassDec)
        }
    }

    private fun stripHtml(html: String): String {
        return decodeHtmlEntities(html.replace(Regex("(?is)<[^>]+>"), " "))
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun stripGutenbergBoilerplate(raw: String): String {
        val startMarker = Regex("\\*\\*\\*\\s*START OF (THE|THIS) PROJECT GUTENBERG.*?\\*\\*\\*", RegexOption.IGNORE_CASE)
        val endMarker = Regex("\\*\\*\\*\\s*END OF (THE|THIS) PROJECT GUTENBERG.*?\\*\\*\\*", RegexOption.IGNORE_CASE)
        val afterStart = startMarker.find(raw)?.let { raw.substring(it.range.last + 1) } ?: raw
        val beforeEnd = endMarker.find(afterStart)?.let { afterStart.substring(0, it.range.first) } ?: afterStart
        return beforeEnd.replace("\r\n", "\n").trim()
    }

    private fun parseWikisourceTitle(rawTitle: String): Pair<String, String> {
        val match = Regex("^(.+?)\\s*\\(([^)]+)\\)$").find(rawTitle.trim())
        return if (match != null) {
            match.groupValues[1].trim() to match.groupValues[2].trim()
        } else {
            rawTitle.trim() to "Викитека"
        }
    }

    private fun countWords(text: String): Int {
        if (text.isBlank()) return 0
        return text
            .replace(Regex("\\[\\[ILLUST:[^\\]]+]]"), " ")
            .trim()
            .split(Regex("\\s+"))
            .count { it.isNotBlank() }
    }
}
