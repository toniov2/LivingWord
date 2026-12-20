package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.CatalogBook
import com.example.data.catalog.ClassicCatalog
import com.example.data.local.BookCategory
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.LibraryDao
import com.example.data.local.ReadingSessionEntity
import com.example.data.local.VocabWordEntity
import com.example.data.network.ClassicBooksRepository
import com.example.data.network.DownloadProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BookLengthFilter(val label: String) {
    ALL("Любой объём"),
    SHORT("До 20 стр."),
    MEDIUM("20–120 стр."),
    LONG("120+ стр.")
}

enum class BookSortMode(val label: String) {
    DEFAULT("Популярные"),
    SHORTEST("Короче"),
    YEAR_DESC("Новее"),
    TITLE_ASC("По названию")
}

data class LibraryUiState(
    val selectedCategory: BookCategory = BookCategory.ALL,
    val selectedAuthor: String? = null,
    val lengthFilter: BookLengthFilter = BookLengthFilter.ALL,
    val sortMode: BookSortMode = BookSortMode.DEFAULT,
    val onlyFavorites: Boolean = false,
    val searchQuery: String = "",
    val onlineResults: List<CatalogBook> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val curatedBooks: List<CatalogBook> = ClassicCatalog.curatedBooks,
    val selectedDetailBook: CatalogBook? = null,
    val downloadProgress: DownloadProgress? = null,
    val downloadError: String? = null,
    val lastDownloadedBookId: String? = null,
    val resolvedCoverUrls: Map<String, String> = emptyMap()
)

class LibraryViewModel(
    private val dao: LibraryDao,
    private val classicBooks: ClassicBooksRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        LibraryUiState(
            resolvedCoverUrls = classicBooks.getCachedCoverMap(ClassicCatalog.curatedBooks)
        )
    )
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    val downloadedBooks: StateFlow<List<BookEntity>> = dao.observeDownloadedBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookmarks: StateFlow<List<BookmarkEntity>> = dao.observeAllBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSessions: StateFlow<List<ReadingSessionEntity>> = dao.observeRecentSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vocabWords: StateFlow<List<VocabWordEntity>> = dao.observeVocabWords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching { classicBooks.batchResolveMissingCoverUrls(ClassicCatalog.curatedBooks) }
                .onSuccess { resolved ->
                    if (resolved.isNotEmpty()) {
                        _uiState.update { state ->
                            state.copy(resolvedCoverUrls = state.resolvedCoverUrls + resolved)
                        }
                    }
                }
        }
    }

    fun selectCategory(category: BookCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectAuthor(author: String?) {
        _uiState.update { it.copy(selectedAuthor = if (it.selectedAuthor == author) null else author) }
    }

    fun selectLengthFilter(filter: BookLengthFilter) {
        _uiState.update { it.copy(lengthFilter = filter) }
    }

    fun selectSortMode(mode: BookSortMode) {
        _uiState.update { it.copy(sortMode = mode) }
    }

    fun toggleOnlyFavorites() {
        _uiState.update { it.copy(onlyFavorites = !it.onlyFavorites) }
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                selectedCategory = BookCategory.ALL,
                selectedAuthor = null,
                lengthFilter = BookLengthFilter.ALL,
                sortMode = BookSortMode.DEFAULT,
                onlyFavorites = false
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(onlineResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(450L)
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            try {
                val results = classicBooks.searchOnline(query)
                _uiState.update {
                    it.copy(
                        onlineResults = results,
                        isSearching = false,
                        searchError = if (results.isEmpty()) "По запросу «${query.trim()}» ничего не нашлось." else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchError = e.localizedMessage ?: "Не удалось выполнить поиск."
                    )
                }
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(searchQuery = "", onlineResults = emptyList(), isSearching = false, searchError = null) }
    }

    fun openBookDetail(book: CatalogBook) {
        _uiState.update { it.copy(selectedDetailBook = book, downloadError = null) }
    }

    fun dismissBookDetail() {
        _uiState.update { it.copy(selectedDetailBook = null, downloadError = null) }
    }

    fun downloadBook(book: CatalogBook, onReadyToRead: (String) -> Unit) {
        if (_uiState.value.downloadProgress != null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadProgress = DownloadProgress(book.id, "Подключаемся к библиотеке…", 0, 1),
                    downloadError = null
                )
            }
            try {
                val saved = classicBooks.downloadAndSaveBook(book) { progress ->
                    _uiState.update { it.copy(downloadProgress = progress) }
                }
                _uiState.update {
                    it.copy(
                        downloadProgress = null,
                        selectedDetailBook = null,
                        lastDownloadedBookId = saved.id
                    )
                }
                onReadyToRead(saved.id)
            } catch (e: CancellationException) {
                _uiState.update { it.copy(downloadProgress = null) }
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        downloadProgress = null,
                        downloadError = e.localizedMessage ?: "Не удалось скачать книгу. Проверьте интернет."
                    )
                }
            }
        }
    }

    fun deleteDownloadedBook(bookId: String) {
        viewModelScope.launch {
            dao.deleteBookById(bookId)
        }
    }

    fun setBookFavorite(bookId: String, favorite: Boolean) {
        viewModelScope.launch {
            dao.setBookFavorite(bookId, favorite)
        }
    }

    fun setBookFinished(bookId: String, finished: Boolean) {
        viewModelScope.launch {
            dao.setBookFinished(bookId, finished)
        }
    }

    fun setBookRating(bookId: String, rating: Int) {
        viewModelScope.launch {
            dao.setBookRating(bookId, rating.coerceIn(0, 5))
        }
    }

    fun deleteBookmark(bookmarkId: Long) {
        viewModelScope.launch {
            dao.deleteBookmarkById(bookmarkId)
        }
    }

    fun addVocabWord(word: String, stressed: String, meaning: String, sourceBookTitle: String = "") {
        val clean = word.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            dao.insertVocabWord(
                VocabWordEntity(
                    word = clean,
                    stressed = stressed.trim().ifEmpty { clean },
                    meaning = meaning.trim(),
                    sourceBookTitle = sourceBookTitle.trim()
                )
            )
        }
    }

    fun toggleVocabMastered(word: VocabWordEntity) {
        viewModelScope.launch {
            dao.setVocabWordMastered(word.id, !word.mastered)
        }
    }

    fun deleteVocabWord(wordId: Long) {
        viewModelScope.launch {
            dao.deleteVocabWord(wordId)
        }
    }
}
