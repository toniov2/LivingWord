package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.prefs.UserPreferences
import com.example.di.AppContainer
import com.example.ui.components.LivingAmbientBackground
import com.example.ui.screens.BookDetailSheet
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.ShelfScreen
import com.example.ui.screens.StyleStudioScreen
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ZhivoeSlovoTheme
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.ReaderViewModel
import kotlinx.coroutines.launch

private enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DISCOVER("discover", "Библиотека", Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    SHELF("shelf", "Полка", Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks),
    PRACTICE("practice", "Практика", Icons.Rounded.RecordVoiceOver, Icons.Outlined.RecordVoiceOver),
    SETTINGS("settings", "Настройки", Icons.Rounded.Tune, Icons.Outlined.Tune)
}

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run first with launch intent before UI, ViewModels, or Firebase AI calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        appContainer = AppContainer(applicationContext)

        setContent {
            ZhivoeSlovoApp(container = appContainer)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::appContainer.isInitialized) {
            appContainer.release()
        }
    }
}

@Composable
private fun ZhivoeSlovoApp(container: AppContainer) {
    val scope = rememberCoroutineScope()
    val preferences by container.preferences.preferences
        .collectAsStateWithLifecycle(initialValue = UserPreferences())

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(900)
        container.ttsController.preload()
    }

    LaunchedEffect(preferences.ttsRate, preferences.ttsPitch) {
        container.ttsController.setRate(preferences.ttsRate)
        container.ttsController.setPitch(preferences.ttsPitch)
    }

    val libraryViewModel: LibraryViewModel = viewModel(
        factory = remember {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return LibraryViewModel(container.dao, container.classicBooks) as T
                }
            }
        }
    )

    val readerViewModel: ReaderViewModel = viewModel(
        factory = remember {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ReaderViewModel(
                        container.dao,
                        container.preferences,
                        container.bookEnhancerAi,
                        container.ttsController
                    ) as T
                }
            }
        }
    )

    val libraryUiState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val downloadedBooks by libraryViewModel.downloadedBooks.collectAsStateWithLifecycle()
    val allBookmarks by libraryViewModel.allBookmarks.collectAsStateWithLifecycle()
    val recentSessions by libraryViewModel.recentSessions.collectAsStateWithLifecycle()
    val vocabWords by libraryViewModel.vocabWords.collectAsStateWithLifecycle()
    val readerUiState by readerViewModel.uiState.collectAsStateWithLifecycle()
    val ttsState by readerViewModel.ttsState.collectAsStateWithLifecycle()

    val downloadedIds = remember(downloadedBooks) { downloadedBooks.map { it.id }.toSet() }
    val combinedFavoriteIds = remember(preferences.favoriteBookIds, downloadedBooks) {
        preferences.favoriteBookIds + downloadedBooks.filter { it.isFavorite }.map { it.id }
    }
    val totalMinutesRead = remember(recentSessions) {
        (recentSessions.sumOf { it.secondsRead } / 60L).toInt()
    }

    var currentTabName by rememberSaveable { mutableStateOf(AppTab.DISCOVER.name) }
    val currentTab = remember(currentTabName) { AppTab.valueOf(currentTabName) }
    var activeReaderBookId by rememberSaveable { mutableStateOf<String?>(null) }
    var replayOnboarding by rememberSaveable { mutableStateOf(false) }
    val showOnboarding = !preferences.hasCompletedOnboarding || replayOnboarding

    val isSystemDark = isSystemInDarkTheme()

    fun toggleFavoriteSynced(bookId: String, explicitNext: Boolean? = null) {
        val nextFav = explicitNext ?: (bookId !in combinedFavoriteIds)
        scope.launch {
            if ((bookId in preferences.favoriteBookIds) != nextFav) {
                container.preferences.toggleFavoriteBookId(bookId)
            }
        }
        if (bookId in downloadedIds) {
            libraryViewModel.setBookFavorite(bookId, nextFav)
        }
    }

    fun openReader(bookId: String, chapterIndex: Int? = null, paragraphIndex: Int? = null) {
        activeReaderBookId = bookId
        readerViewModel.openBook(bookId, chapterIndex, paragraphIndex)
    }

    fun closeReader() {
        readerViewModel.closeReader()
        activeReaderBookId = null
    }

    if (activeReaderBookId == null && currentTab != AppTab.DISCOVER) {
        BackHandler { currentTabName = AppTab.DISCOVER.name }
    }

    ZhivoeSlovoTheme(
        palette = preferences.palette,
        themeMode = preferences.themeMode,
        shapeStyle = preferences.shapeStyle,
        useDynamicColors = preferences.useDynamicColors
    ) {
        AnimatedContent(
            targetState = if (showOnboarding) "ONBOARDING" else activeReaderBookId,
            transitionSpec = {
                if (targetState != null && targetState != "ONBOARDING") {
                    (slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it / 6 } + fadeIn(tween(240)))
                        .togetherWith(fadeOut(tween(180)))
                } else {
                    fadeIn(tween(260)).togetherWith(fadeOut(tween(200)))
                }
            },
            label = "rootReaderTransition"
        ) { stateKey ->
            if (stateKey == "ONBOARDING") {
                OnboardingScreen(
                    themeMode = preferences.themeMode,
                    shapeStyle = preferences.shapeStyle,
                    onThemeModeChange = { m -> scope.launch { container.preferences.setThemeMode(m) } },
                    onShapeStyleChange = { s -> scope.launch { container.preferences.setShapeStyle(s) } },
                    onFinish = {
                        replayOnboarding = false
                        scope.launch { container.preferences.setOnboardingCompleted(true) }
                    }
                )
            } else if (stateKey != null) {
                ReaderScreen(
                    uiState = readerUiState,
                    ttsState = ttsState,
                    preferences = preferences,
                    onBack = { closeReader() },
                    onToggleControls = readerViewModel::toggleControls,
                    onToggleTtsBar = readerViewModel::toggleTtsBar,
                    onHideTtsBar = readerViewModel::hideTtsBar,
                    onSleepTimerSelect = readerViewModel::startTtsSleepTimer,
                    onSelectChapter = readerViewModel::selectChapter,
                    onNextChapter = readerViewModel::goNextChapter,
                    onPrevChapter = readerViewModel::goPreviousChapter,
                    onParagraphTap = readerViewModel::onParagraphTapped,
                    onSaveParagraphProgress = readerViewModel::saveParagraphProgress,
                    onBookmarkParagraph = readerViewModel::addBookmark,
                    onDeleteBookmark = readerViewModel::deleteBookmark,
                    onToggleFavorite = {
                        val book = readerUiState.book
                        if (book != null) {
                            toggleFavoriteSynced(book.id, !book.isFavorite)
                        } else {
                            readerViewModel.toggleBookFavorite()
                        }
                    },
                    onToggleFinished = readerViewModel::toggleBookFinished,
                    onRatingChange = readerViewModel::setBookRating,
                    onSaveTrickyWord = readerViewModel::saveTrickyWordToVocab,
                    onTogglePlayPause = container.ttsController::togglePlayPause,
                    onSkipPrevParagraph = container.ttsController::skipPrevious,
                    onSkipNextParagraph = container.ttsController::skipNext,
                    onRateChange = readerViewModel::setTtsRate,
                    onPitchChange = readerViewModel::setTtsPitch,
                    onShowChapters = readerViewModel::setChaptersSheetVisible,
                    onShowSettings = readerViewModel::setSettingsSheetVisible,
                    onShowAiSheet = readerViewModel::setAiSheetVisible,
                    onShowSearchSheet = readerViewModel::setSearchSheetVisible,
                    onShowTranslationSheet = readerViewModel::setTranslationSheetVisible,
                    onSearchQueryChange = readerViewModel::updateBookSearchQuery,
                    onPolishChapterWithAi = readerViewModel::polishCurrentChapterWithAi,
                    onRevertChapterToOriginal = readerViewModel::revertCurrentChapterToOriginal,
                    onGenerateReadingGuide = readerViewModel::generateReadingGuideWithAi,
                    onTranslateForeignPassages = readerViewModel::translateForeignPassagesInChapter,
                    onSpeakTranslation = { text ->
                        container.ttsController.speakOneShot(text, preferences.ttsRate)
                    },
                    onReaderBgChange = { bg -> scope.launch { container.preferences.setReaderBackground(bg) } },
                    onReaderFontChange = { f -> scope.launch { container.preferences.setReaderFont(f) } },
                    onReaderFontSizeChange = { s -> scope.launch { container.preferences.setReaderFontSize(s) } },
                    onReaderLineHeightChange = { lh -> scope.launch { container.preferences.setReaderLineHeight(lh) } },
                    onReaderParagraphSpacingChange = { ps -> scope.launch { container.preferences.setReaderParagraphSpacing(ps) } },
                    onReaderJustifyChange = { j -> scope.launch { container.preferences.setReaderJustify(j) } },
                    onReaderDimAlphaChange = { a -> scope.launch { container.preferences.setReaderDimAlpha(a) } },
                    onReaderPageModeChange = { m -> scope.launch { container.preferences.setReaderPageMode(m) } },
                    onClearToast = readerViewModel::clearToast,
                    onClearTtsStatus = container.ttsController::clearStatusMessage
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Box(modifier = Modifier.fillMaxSize()) {
                        LivingAmbientBackground(modifier = Modifier.fillMaxSize())

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        windowInsets = WindowInsets.navigationBars
                                    ) {
                                        AppTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTabName = tab.name },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag("nav_${tab.route}")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (useRail) Modifier.statusBarsPadding().windowInsetsPadding(WindowInsets.navigationBars)
                                        else Modifier
                                    )
                            ) {
                                if (useRail) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                                    ) {
                                        AppTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { currentTabName = tab.name },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag("rail_${tab.route}")
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(innerPadding),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    AnimatedContent(
                                        targetState = currentTab,
                                        transitionSpec = {
                                            val forward = targetState.ordinal >= initialState.ordinal
                                            (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { w ->
                                                if (forward) w / 10 else -w / 10
                                            } + fadeIn(tween(220))).togetherWith(
                                                slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { w ->
                                                    if (forward) -w / 10 else w / 10
                                                } + fadeOut(tween(150))
                                            )
                                        },
                                        modifier = Modifier.widthIn(max = 1200.dp),
                                        label = "tabTransition"
                                    ) { tab ->
                                        when (tab) {
                                            AppTab.DISCOVER -> DiscoverScreen(
                                                searchQuery = libraryUiState.searchQuery,
                                                selectedCategory = libraryUiState.selectedCategory,
                                                selectedAuthor = libraryUiState.selectedAuthor,
                                                lengthFilter = libraryUiState.lengthFilter,
                                                sortMode = libraryUiState.sortMode,
                                                onlyFavorites = libraryUiState.onlyFavorites,
                                                favoriteBookIds = combinedFavoriteIds,
                                                resolvedCoverUrls = libraryUiState.resolvedCoverUrls,
                                                curatedBooks = libraryUiState.curatedBooks,
                                                onlineResults = libraryUiState.onlineResults,
                                                isSearching = libraryUiState.isSearching,
                                                searchError = libraryUiState.searchError,
                                                downloadedBooks = downloadedBooks,
                                                themeMode = preferences.themeMode,
                                                onSearchChange = libraryViewModel::updateSearchQuery,
                                                onClearSearch = libraryViewModel::clearSearch,
                                                onCategorySelected = libraryViewModel::selectCategory,
                                                onAuthorSelected = libraryViewModel::selectAuthor,
                                                onLengthFilterSelected = libraryViewModel::selectLengthFilter,
                                                onSortModeSelected = libraryViewModel::selectSortMode,
                                                onToggleOnlyFavorites = libraryViewModel::toggleOnlyFavorites,
                                                onToggleFavoriteBook = { id -> toggleFavoriteSynced(id) },
                                                onResetFilters = libraryViewModel::resetFilters,
                                                onBookClicked = libraryViewModel::openBookDetail,
                                                onOpenDownloadedBook = { id -> openReader(id) },
                                                onToggleNightMode = {
                                                    val currentlyDark = when (preferences.themeMode) {
                                                        ThemeMode.DARK -> true
                                                        ThemeMode.LIGHT -> false
                                                        ThemeMode.SYSTEM -> isSystemDark
                                                    }
                                                    scope.launch {
                                                        container.preferences.setThemeMode(
                                                            if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
                                                        )
                                                    }
                                                },
                                                onOpenStyleStudio = { currentTabName = AppTab.SETTINGS.name }
                                            )

                                            AppTab.SHELF -> ShelfScreen(
                                                books = downloadedBooks,
                                                bookmarks = allBookmarks,
                                                sessions = recentSessions,
                                                dailyGoalMinutes = preferences.dailyGoalMinutes,
                                                themeMode = preferences.themeMode,
                                                onOpenBook = { id, ch, p -> openReader(id, ch, p) },
                                                onToggleBookFavorite = { id, nextFav -> toggleFavoriteSynced(id, nextFav) },
                                                onDeleteBook = libraryViewModel::deleteDownloadedBook,
                                                onDeleteBookmark = libraryViewModel::deleteBookmark,
                                                onBrowseLibrary = { currentTabName = AppTab.DISCOVER.name }
                                            )

                                            AppTab.PRACTICE -> PracticeScreen(
                                                vocabWords = vocabWords,
                                                practicedTwisterCount = preferences.practicedTwisterCount,
                                                accentBestStreak = preferences.accentBestStreak,
                                                onSpeakSample = { text, rate ->
                                                    container.ttsController.speakOneShot(text, rate)
                                                },
                                                onIncrementTwisterCount = {
                                                    scope.launch { container.preferences.incrementTwisterCount() }
                                                },
                                                onUpdateBestStreak = { streak ->
                                                    scope.launch { container.preferences.updateAccentBestStreak(streak) }
                                                },
                                                onAddVocabWord = { word, stressed, meaning ->
                                                    libraryViewModel.addVocabWord(word, stressed, meaning)
                                                },
                                                onToggleVocabMastered = libraryViewModel::toggleVocabMastered,
                                                onDeleteVocabWord = libraryViewModel::deleteVocabWord
                                            )

                                            AppTab.SETTINGS -> StyleStudioScreen(
                                                preferences = preferences,
                                                downloadedBookCount = downloadedBooks.size,
                                                totalMinutesRead = totalMinutesRead,
                                                vocabWordCount = vocabWords.size,
                                                onPaletteChange = { p -> scope.launch { container.preferences.setPalette(p) } },
                                                onThemeModeChange = { m -> scope.launch { container.preferences.setThemeMode(m) } },
                                                onShapeStyleChange = { s -> scope.launch { container.preferences.setShapeStyle(s) } },
                                                onDynamicColorsChange = { e -> scope.launch { container.preferences.setDynamicColors(e) } },
                                                onReaderBackgroundChange = { bg -> scope.launch { container.preferences.setReaderBackground(bg) } },
                                                onReaderFontChange = { f -> scope.launch { container.preferences.setReaderFont(f) } },
                                                onReaderFontSizeChange = { sz -> scope.launch { container.preferences.setReaderFontSize(sz) } },
                                                onReaderLineHeightChange = { lh -> scope.launch { container.preferences.setReaderLineHeight(lh) } },
                                                onReaderParagraphSpacingChange = { ps -> scope.launch { container.preferences.setReaderParagraphSpacing(ps) } },
                                                onReaderJustifyChange = { j -> scope.launch { container.preferences.setReaderJustify(j) } },
                                                onReaderDimAlphaChange = { a -> scope.launch { container.preferences.setReaderDimAlpha(a) } },
                                                onReaderPageModeChange = { m -> scope.launch { container.preferences.setReaderPageMode(m) } },
                                                onTtsRateChange = { r ->
                                                    container.ttsController.setRate(r)
                                                    scope.launch { container.preferences.setTtsRate(r) }
                                                },
                                                onTtsPitchChange = { p ->
                                                    container.ttsController.setPitch(p)
                                                    scope.launch { container.preferences.setTtsPitch(p) }
                                                },
                                                onDailyGoalChange = { g -> scope.launch { container.preferences.setDailyGoalMinutes(g) } },
                                                onTestVoice = { container.ttsController.speakPreviewSample() },
                                                onReplayOnboarding = { replayOnboarding = true }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        libraryUiState.selectedDetailBook?.let { detailBook ->
                            val isDownloaded = detailBook.id in downloadedIds
                            val resolvedDetailBook = detailBook.copy(
                                coverImageUrl = detailBook.coverImageUrl
                                    ?: libraryUiState.resolvedCoverUrls[detailBook.id]
                            )
                            BookDetailSheet(
                                book = resolvedDetailBook,
                                isDownloaded = isDownloaded,
                                isFavorite = detailBook.id in combinedFavoriteIds,
                                downloadProgress = libraryUiState.downloadProgress,
                                downloadError = libraryUiState.downloadError,
                                onToggleFavorite = { toggleFavoriteSynced(detailBook.id) },
                                onDismiss = libraryViewModel::dismissBookDetail,
                                onOpenDownloaded = {
                                    libraryViewModel.dismissBookDetail()
                                    openReader(detailBook.id)
                                },
                                onDownloadClick = {
                                    libraryViewModel.downloadBook(detailBook) { savedBookId ->
                                        openReader(savedBookId)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
