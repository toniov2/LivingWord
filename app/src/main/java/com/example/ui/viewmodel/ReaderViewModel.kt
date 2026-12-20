package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.BookEnhancerAiRepository
import com.example.data.ai.ForeignPassageDetector
import com.example.data.ai.ForeignTranslationCodec
import com.example.data.ai.ForeignTranslationItem
import com.example.data.ai.ReadingGuideResult
import com.example.data.ai.TrickyWordItem
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.LibraryDao
import com.example.data.local.ReadingSessionEntity
import com.example.data.local.VocabWordEntity
import com.example.data.network.ClassicBooksRepository
import com.example.data.prefs.PreferencesRepository
import com.example.data.tts.SpeechTtsController
import com.example.data.tts.TtsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "ReaderViewModel"

sealed interface AiGuideUiState {
    data object Idle : AiGuideUiState
    data class Loading(val message: String) : AiGuideUiState
    data class Success(val guide: ReadingGuideResult) : AiGuideUiState
    data class Error(val message: String) : AiGuideUiState
}

data class BookSearchHit(
    val chapterIndex: Int,
    val chapterTitle: String,
    val paragraphIndex: Int,
    val snippet: String
)

data class ReaderUiState(
    val book: BookEntity? = null,
    val chapters: List<ChapterEntity> = emptyList(),
    val bookBookmarks: List<BookmarkEntity> = emptyList(),
    val currentChapterIndex: Int = 0,
    val paragraphs: List<String> = emptyList(),
    val isLoading: Boolean = true,
    val showControls: Boolean = false,
    val showTtsBar: Boolean = false,
    val showChaptersSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showAiSheet: Boolean = false,
    val showSearchSheet: Boolean = false,
    val showTranslationSheet: Boolean = false,
    val searchQuery: String = "",
    val searchHits: List<BookSearchHit> = emptyList(),
    val isPolishingWithAi: Boolean = false,
    val polishStatusMessage: String? = null,
    val polishError: String? = null,
    val aiGuideState: AiGuideUiState = AiGuideUiState.Idle,
    val foreignPassages: List<String> = emptyList(),
    val foreignTranslations: List<ForeignTranslationItem> = emptyList(),
    val isTranslatingForeign: Boolean = false,
    val translationError: String? = null,
    val initialParagraphHint: Int = 0,
    val ttsSleepRemainingSec: Int = 0,
    val toastMessage: String? = null
) {
    val currentChapter: ChapterEntity? get() = chapters.getOrNull(currentChapterIndex)
    val isCurrentChapterAiEnhanced: Boolean get() = currentChapter?.isAiEnhanced == true
    val canRevertCurrentChapter: Boolean get() = !currentChapter?.originalContent.isNullOrBlank()
    val hasForeignPassages: Boolean get() = foreignPassages.isNotEmpty() || foreignTranslations.isNotEmpty()
}

class ReaderViewModel(
    private val dao: LibraryDao,
    private val prefs: PreferencesRepository,
    private val aiRepository: BookEnhancerAiRepository,
    val ttsController: SpeechTtsController
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    val ttsState: StateFlow<TtsUiState> = ttsController.state

    private var timerJob: Job? = null
    private var bookmarksJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var searchJob: Job? = null
    private var currentBookId: String? = null

    fun openBook(bookId: String, initialChapter: Int? = null, initialParagraph: Int? = null) {
        currentBookId = bookId
        ttsController.stop()
        bookmarksJob?.cancel()
        bookmarksJob = viewModelScope.launch {
            dao.observeBookmarksForBook(bookId).collect { list ->
                _uiState.update { it.copy(bookBookmarks = list) }
            }
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    polishError = null,
                    aiGuideState = AiGuideUiState.Idle,
                    searchQuery = "",
                    searchHits = emptyList(),
                    showSearchSheet = false
                )
            }
            val book = dao.getBook(bookId)
            val rawChapters = dao.getChapters(bookId)
            // Automatically sanitize any legacy chapters from older app versions (raw HTML entities or edition titles)
            val chapters = if (book != null && rawChapters.isNotEmpty()) {
                var repairedAny = false
                val cleanedList = rawChapters.mapIndexed { idx, ch ->
                    val needsTitleFix = ClassicBooksRepository.isEditionSubpageName(ch.title) ||
                        ch.title.contains("ПСС", ignoreCase = true) ||
                        ch.title.contains("(ВТ)", ignoreCase = true)
                    val needsContentFix = ch.content.contains("&#") || ch.content.contains("&mdash;") ||
                        ch.content.contains("&thinsp;") || ch.content.contains("&nbsp;")
                    if (needsTitleFix || needsContentFix) {
                        repairedAny = true
                        val newTitle = ClassicBooksRepository.sanitizeStoredChapterTitle(
                            storedTitle = ch.title,
                            bookTitle = book.title,
                            chapterIndex = ch.chapterIndex,
                            totalChapters = rawChapters.size
                        )
                        val newContent = ClassicBooksRepository.sanitizeStoredChapterContent(ch.content, book.title)
                        ch.copy(title = newTitle, content = newContent)
                    } else {
                        ch
                    }
                }
                if (repairedAny) {
                    dao.upsertChapters(cleanedList)
                }
                cleanedList
            } else {
                rawChapters
            }

            val targetChapter = (initialChapter ?: book?.currentChapterIndex ?: 0)
                .coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
            val chapter = chapters.getOrNull(targetChapter)
            val paragraphs = chapter?.content?.let { splitParagraphs(it) }.orEmpty()
            val pHint = (initialParagraph ?: book?.currentParagraphIndex ?: 0)
                .coerceIn(0, (paragraphs.size - 1).coerceAtLeast(0))

            val cachedGuide = chapter?.aiNotesJson?.let { raw ->
                runCatching { ReadingGuideResult.fromJsonString(raw) }.getOrNull()
            }
            val detectedForeign = ForeignPassageDetector.detectPassages(paragraphs)
            val cachedTranslations = chapter?.translationNotesJson?.let { raw ->
                runCatching { ForeignTranslationCodec.fromJsonString(raw) }.getOrNull()
            } ?: ForeignPassageDetector.matchBuiltInClassicNotes(detectedForeign)

            _uiState.update {
                it.copy(
                    book = book,
                    chapters = chapters,
                    currentChapterIndex = targetChapter,
                    paragraphs = paragraphs,
                    isLoading = false,
                    showControls = false,
                    showTtsBar = false,
                    showAiSheet = false,
                    showTranslationSheet = false,
                    initialParagraphHint = pHint,
                    aiGuideState = if (cachedGuide != null) AiGuideUiState.Success(cachedGuide) else AiGuideUiState.Idle,
                    foreignPassages = detectedForeign,
                    foreignTranslations = cachedTranslations,
                    isTranslatingForeign = false,
                    translationError = null
                )
            }

            ttsController.setParagraphs(paragraphs, resetIndex = true)
            if (pHint > 0 && paragraphs.isNotEmpty()) {
                ttsController.skipToIdle(pHint)
            }
            if (book != null && chapters.isNotEmpty()) {
                dao.updateProgress(bookId, targetChapter, pHint, System.currentTimeMillis())
            }
        }
        startSessionTimer()
    }

    private fun SpeechTtsController.skipToIdle(index: Int) {
        playFrom(index)
        pause()
    }

    fun selectChapter(index: Int, paragraphIndex: Int = 0) {
        val state = _uiState.value
        val chapter = state.chapters.getOrNull(index) ?: return
        val paragraphs = splitParagraphs(chapter.content)
        val pHint = paragraphIndex.coerceIn(0, (paragraphs.size - 1).coerceAtLeast(0))
        val cachedGuide = chapter.aiNotesJson?.let { raw ->
            runCatching { ReadingGuideResult.fromJsonString(raw) }.getOrNull()
        }
        val detectedForeign = ForeignPassageDetector.detectPassages(paragraphs)
        val cachedTranslations = chapter.translationNotesJson?.let { raw ->
            runCatching { ForeignTranslationCodec.fromJsonString(raw) }.getOrNull()
        } ?: ForeignPassageDetector.matchBuiltInClassicNotes(detectedForeign)
        ttsController.stop()
        ttsController.setParagraphs(paragraphs, resetIndex = true)

        _uiState.update {
            it.copy(
                currentChapterIndex = index,
                paragraphs = paragraphs,
                initialParagraphHint = pHint,
                showChaptersSheet = false,
                showSearchSheet = false,
                showTranslationSheet = false,
                polishError = null,
                aiGuideState = if (cachedGuide != null) AiGuideUiState.Success(cachedGuide) else AiGuideUiState.Idle,
                foreignPassages = detectedForeign,
                foreignTranslations = cachedTranslations,
                isTranslatingForeign = false,
                translationError = null
            )
        }
        val bookId = currentBookId ?: return
        viewModelScope.launch {
            dao.updateProgress(bookId, index, pHint, System.currentTimeMillis())
        }
    }

    fun goNextChapter() {
        val next = _uiState.value.currentChapterIndex + 1
        if (next < _uiState.value.chapters.size) {
            val bookId = currentBookId
            if (bookId != null) {
                viewModelScope.launch {
                    dao.markChapterCompleted(bookId, _uiState.value.currentChapterIndex, true)
                }
            }
            selectChapter(next)
        }
    }

    fun goPreviousChapter() {
        val prev = _uiState.value.currentChapterIndex - 1
        if (prev >= 0) {
            selectChapter(prev)
        }
    }

    fun saveParagraphProgress(paragraphIndex: Int) {
        val bookId = currentBookId ?: return
        val chapterIdx = _uiState.value.currentChapterIndex
        viewModelScope.launch {
            dao.updateProgress(bookId, chapterIdx, paragraphIndex.coerceAtLeast(0), System.currentTimeMillis())
        }
    }

    fun toggleControls() {
        _uiState.update { it.copy(showControls = !it.showControls) }
    }

    fun setControlsVisible(visible: Boolean) {
        _uiState.update { it.copy(showControls = visible) }
    }

    fun toggleTtsBar() {
        val nextShow = !_uiState.value.showTtsBar
        _uiState.update { it.copy(showTtsBar = nextShow, showControls = true) }
        if (!nextShow) {
            ttsController.stop()
            cancelSleepTimer()
        }
    }

    fun hideTtsBar() {
        ttsController.stop()
        cancelSleepTimer()
        _uiState.update { it.copy(showTtsBar = false) }
    }

    fun startTtsSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _uiState.update { it.copy(ttsSleepRemainingSec = 0) }
            viewModelScope.launch { prefs.setTtsSleepMinutes(0) }
            return
        }
        viewModelScope.launch { prefs.setTtsSleepMinutes(minutes) }
        _uiState.update { it.copy(ttsSleepRemainingSec = minutes * 60, toastMessage = "Таймер сна озвучки: $minutes мин") }
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes * 60
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining -= 1
                _uiState.update { it.copy(ttsSleepRemainingSec = remaining) }
            }
            if (remaining <= 0) {
                ttsController.stop()
                _uiState.update {
                    it.copy(
                        ttsSleepRemainingSec = 0,
                        toastMessage = "Таймер сна сработал — озвучка остановлена"
                    )
                }
            }
        }
    }

    private fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _uiState.update { it.copy(ttsSleepRemainingSec = 0) }
    }

    fun setChaptersSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showChaptersSheet = visible) }
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
    }

    fun setAiSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showAiSheet = visible, polishError = if (visible) it.polishError else null) }
    }

    fun setSearchSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSearchSheet = visible) }
    }

    fun setTranslationSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showTranslationSheet = visible, translationError = if (visible) it.translationError else null) }
    }

    fun translateForeignPassagesInChapter(forceRefresh: Boolean = false) {
        val state = _uiState.value
        val book = state.book ?: return
        val chapter = state.currentChapter ?: return
        val passages = state.foreignPassages
        if (passages.isEmpty()) {
            _uiState.update { it.copy(translationError = "В этом разделе не найдено иноязычных фрагментов.") }
            return
        }
        if (state.isTranslatingForeign) return
        if (!forceRefresh && chapter.translationNotesJson != null && state.foreignTranslations.isNotEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isTranslatingForeign = true, translationError = null) }
            try {
                val items = aiRepository.translateForeignPassages(
                    bookTitle = book.title,
                    author = book.author,
                    passages = passages
                )
                val finalItems = items.ifEmpty { ForeignPassageDetector.matchBuiltInClassicNotes(passages) }
                if (finalItems.isNotEmpty()) {
                    val jsonStr = ForeignTranslationCodec.toJsonString(finalItems)
                    dao.updateChapterTranslations(book.id, chapter.chapterIndex, jsonStr)
                    val updatedChapters = _uiState.value.chapters.map { ch ->
                        if (ch.chapterIndex == chapter.chapterIndex) ch.copy(translationNotesJson = jsonStr) else ch
                    }
                    _uiState.update {
                        it.copy(
                            chapters = updatedChapters,
                            foreignTranslations = finalItems,
                            isTranslatingForeign = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isTranslatingForeign = false,
                            translationError = "Не удалось получить перевод фрагментов."
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Foreign passage translation timed out", e)
                _uiState.update {
                    it.copy(
                        isTranslatingForeign = false,
                        translationError = "ИИ не успел перевести фрагменты. Проверьте подключение."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Foreign passage translation failed", e)
                val offlineNotes = ForeignPassageDetector.matchBuiltInClassicNotes(passages)
                _uiState.update {
                    it.copy(
                        foreignTranslations = offlineNotes.ifEmpty { it.foreignTranslations },
                        isTranslatingForeign = false,
                        translationError = if (offlineNotes.isEmpty()) {
                            e.localizedMessage ?: "Не удалось перевести иноязычный текст."
                        } else null
                    )
                }
            }
        }
    }

    fun updateBookSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(searchHits = emptyList()) }
            return
        }
        val chaptersSnapshot = _uiState.value.chapters
        searchJob = viewModelScope.launch {
            delay(180L)
            val hits = withContext(Dispatchers.Default) {
                val results = mutableListOf<BookSearchHit>()
                val ruLocale = Locale.forLanguageTag("ru")
                val lower = trimmed.lowercase(ruLocale)
                for ((chIdx, ch) in chaptersSnapshot.withIndex()) {
                    val paras = splitParagraphs(ch.content)
                    for ((pIdx, p) in paras.withIndex()) {
                        if (p.startsWith("[[ILLUST:")) continue
                        val pos = p.lowercase(ruLocale).indexOf(lower)
                        if (pos >= 0) {
                            val start = (pos - 36).coerceAtLeast(0)
                            val end = (pos + trimmed.length + 64).coerceAtMost(p.length)
                            val prefix = if (start > 0) "…" else ""
                            val suffix = if (end < p.length) "…" else ""
                            results += BookSearchHit(
                                chapterIndex = chIdx,
                                chapterTitle = ch.title,
                                paragraphIndex = pIdx,
                                snippet = prefix + p.substring(start, end).trim() + suffix
                            )
                            if (results.size >= 40) return@withContext results
                        }
                    }
                }
                results
            }
            _uiState.update { it.copy(searchHits = hits) }
        }
    }

    fun toggleBookFavorite() {
        val book = _uiState.value.book ?: return
        val next = !book.isFavorite
        _uiState.update { it.copy(book = book.copy(isFavorite = next), toastMessage = if (next) "Добавлено в избранное" else "Убрано из избранного") }
        viewModelScope.launch {
            dao.setBookFavorite(book.id, next)
            prefs.toggleFavoriteBookId(book.id)
        }
    }

    fun toggleBookFinished() {
        val book = _uiState.value.book ?: return
        val next = !book.isFinished
        _uiState.update { it.copy(book = book.copy(isFinished = next), toastMessage = if (next) "Книга отмечена прочитанной!" else "Возвращено в чтение") }
        viewModelScope.launch {
            dao.setBookFinished(book.id, next)
        }
    }

    fun setBookRating(rating: Int) {
        val book = _uiState.value.book ?: return
        val clamped = rating.coerceIn(0, 5)
        _uiState.update { it.copy(book = book.copy(rating = clamped), toastMessage = if (clamped > 0) "Оценка: $clamped из 5" else "Оценка сброшена") }
        viewModelScope.launch {
            dao.setBookRating(book.id, clamped)
        }
    }

    fun saveTrickyWordToVocab(item: TrickyWordItem) {
        val bookTitle = _uiState.value.book?.title.orEmpty()
        viewModelScope.launch {
            val inserted = dao.insertVocabWord(
                VocabWordEntity(
                    word = item.word.trim(),
                    stressed = item.stressed.trim(),
                    meaning = item.meaning.trim(),
                    sourceBookTitle = bookTitle
                )
            )
            _uiState.update {
                it.copy(toastMessage = if (inserted > 0) "Слово «${item.stressed}» добавлено в словарь" else "Слово уже есть в вашем словаре")
            }
        }
    }

    fun onParagraphTapped(index: Int) {
        if (_uiState.value.showTtsBar) {
            ttsController.playFrom(index)
        }
        saveParagraphProgress(index)
    }

    fun polishCurrentChapterWithAi() {
        val state = _uiState.value
        val book = state.book ?: return
        val chapter = state.currentChapter ?: return
        if (state.isPolishingWithAi) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isPolishingWithAi = true,
                    polishStatusMessage = "Подготавливаем текст к вёрстке…",
                    polishError = null
                )
            }
            try {
                val baseText = chapter.originalContent ?: chapter.content
                val polished = aiRepository.polishChapterText(
                    bookTitle = book.title,
                    author = book.author,
                    chapterTitle = chapter.title,
                    rawText = baseText,
                    onProgress = { msg ->
                        _uiState.update { it.copy(polishStatusMessage = msg) }
                    }
                )
                val updatedOriginal = chapter.originalContent ?: chapter.content
                dao.updateChapterContent(
                    bookId = book.id,
                    chapterIndex = chapter.chapterIndex,
                    content = polished,
                    originalContent = updatedOriginal,
                    isAiEnhanced = true
                )

                val newParagraphs = splitParagraphs(polished)
                val updatedChapters = _uiState.value.chapters.map { ch ->
                    if (ch.chapterIndex == chapter.chapterIndex) {
                        ch.copy(
                            content = polished,
                            originalContent = updatedOriginal,
                            isAiEnhanced = true
                        )
                    } else ch
                }
                ttsController.setParagraphs(newParagraphs, resetIndex = false)
                _uiState.update {
                    it.copy(
                        chapters = updatedChapters,
                        paragraphs = newParagraphs,
                        isPolishingWithAi = false,
                        polishStatusMessage = null,
                        toastMessage = "Вёрстка и типографика страницы улучшены"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI polish timed out", e)
                _uiState.update {
                    it.copy(
                        isPolishingWithAi = false,
                        polishStatusMessage = null,
                        polishError = "ИИ не успел обработать главу. Проверьте сеть и попробуйте ещё раз."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI polish failed", e)
                _uiState.update {
                    it.copy(
                        isPolishingWithAi = false,
                        polishStatusMessage = null,
                        polishError = e.localizedMessage ?: "Не удалось улучшить оформление главы."
                    )
                }
            }
        }
    }

    fun revertCurrentChapterToOriginal() {
        val state = _uiState.value
        val book = state.book ?: return
        val chapter = state.currentChapter ?: return
        val original = chapter.originalContent ?: return

        viewModelScope.launch {
            dao.updateChapterContent(
                bookId = book.id,
                chapterIndex = chapter.chapterIndex,
                content = original,
                originalContent = null,
                isAiEnhanced = false
            )
            val restoredParagraphs = splitParagraphs(original)
            val updatedChapters = _uiState.value.chapters.map { ch ->
                if (ch.chapterIndex == chapter.chapterIndex) {
                    ch.copy(content = original, originalContent = null, isAiEnhanced = false)
                } else ch
            }
            ttsController.setParagraphs(restoredParagraphs, resetIndex = false)
            _uiState.update {
                it.copy(
                    chapters = updatedChapters,
                    paragraphs = restoredParagraphs,
                    polishError = null,
                    toastMessage = "Возвращён исходный текст произведения"
                )
            }
        }
    }

    fun generateReadingGuideWithAi(forceRefresh: Boolean = false) {
        val state = _uiState.value
        val book = state.book ?: return
        val chapter = state.currentChapter ?: return
        if (!forceRefresh && state.aiGuideState is AiGuideUiState.Success) return

        viewModelScope.launch {
            _uiState.update { it.copy(aiGuideState = AiGuideUiState.Loading("Подбираем ударения и вопросы для беседы…")) }
            try {
                val guide = aiRepository.generateReadingGuide(
                    bookTitle = book.title,
                    author = book.author,
                    chapterTitle = chapter.title,
                    chapterText = chapter.content
                )
                val jsonStr = guide.toJsonString()
                dao.updateChapterAiNotes(book.id, chapter.chapterIndex, jsonStr)
                val updatedChapters = _uiState.value.chapters.map { ch ->
                    if (ch.chapterIndex == chapter.chapterIndex) ch.copy(aiNotesJson = jsonStr) else ch
                }
                _uiState.update {
                    it.copy(
                        chapters = updatedChapters,
                        aiGuideState = AiGuideUiState.Success(guide)
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI reading guide timed out", e)
                _uiState.update {
                    it.copy(aiGuideState = AiGuideUiState.Error("Превышено время ожидания. Попробуйте снова."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI reading guide failed", e)
                _uiState.update {
                    it.copy(
                        aiGuideState = AiGuideUiState.Error(
                            e.localizedMessage ?: "Не удалось создать памятку по произношению."
                        )
                    )
                }
            }
        }
    }

    fun addBookmark(paragraphIndex: Int) {
        val state = _uiState.value
        val book = state.book ?: return
        val chapter = state.chapters.getOrNull(state.currentChapterIndex) ?: return
        val startIdx = paragraphIndex.coerceIn(0, (state.paragraphs.size - 1).coerceAtLeast(0))
        val targetIdx = (startIdx until state.paragraphs.size)
            .firstOrNull { !state.paragraphs[it].trim().startsWith("[[ILLUST:") }
            ?: startIdx
        val quote = state.paragraphs.getOrNull(targetIdx)
            ?.takeIf { !it.trim().startsWith("[[ILLUST:") }
            ?.take(320) ?: return
        viewModelScope.launch {
            dao.insertBookmark(
                BookmarkEntity(
                    bookId = book.id,
                    bookTitle = book.title,
                    chapterIndex = state.currentChapterIndex,
                    chapterTitle = chapter.title,
                    paragraphIndex = targetIdx,
                    quoteText = quote
                )
            )
            _uiState.update { it.copy(toastMessage = "Цитата сохранена в закладки") }
        }
    }

    fun deleteBookmark(bookmarkId: Long) {
        viewModelScope.launch {
            dao.deleteBookmarkById(bookmarkId)
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun setTtsRate(rate: Float) {
        ttsController.setRate(rate)
        viewModelScope.launch { prefs.setTtsRate(rate) }
    }

    fun setTtsPitch(pitch: Float) {
        ttsController.setPitch(pitch)
        viewModelScope.launch { prefs.setTtsPitch(pitch) }
    }

    fun closeReader() {
        ttsController.stop()
        cancelSleepTimer()
        timerJob?.cancel()
        bookmarksJob?.cancel()
        val bookId = currentBookId
        val pIdx = ttsState.value.currentParagraphIndex
        if (bookId != null) {
            viewModelScope.launch {
                dao.updateProgress(bookId, _uiState.value.currentChapterIndex, pIdx, System.currentTimeMillis())
            }
        }
    }

    private fun startSessionTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            while (isActive) {
                delay(15_000L)
                val existing = dao.getSession(todayKey)
                val updated = (existing ?: ReadingSessionEntity(dateKey = todayKey))
                dao.upsertSession(
                    updated.copy(
                        secondsRead = updated.secondsRead + 15L,
                        wordsRead = updated.wordsRead + 45
                    )
                )
            }
        }
    }

    private fun splitParagraphs(content: String): List<String> {
        return content
            .split(Regex("\\n{2,}"))
            .flatMap { block ->
                if (block.contains("\n—") || block.contains("\n–") || block.contains("\n- ")) {
                    block.split("\n")
                } else {
                    listOf(block.replace("\n", " "))
                }
            }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    override fun onCleared() {
        super.onCleared()
        ttsController.stop()
        timerJob?.cancel()
        bookmarksJob?.cancel()
        sleepTimerJob?.cancel()
        searchJob?.cancel()
    }
}
