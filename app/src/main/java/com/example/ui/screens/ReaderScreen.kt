package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.TrickyWordItem
import com.example.data.catalog.ClassicCatalog
import com.example.data.catalog.EditionStyle
import com.example.data.local.BookCategory
import com.example.data.prefs.ReaderPageMode
import com.example.data.prefs.UserPreferences
import com.example.data.tts.TtsUiState
import com.example.ui.components.AudioWaveVisualizer
import com.example.ui.components.ExpressiveFilterPill
import com.example.ui.reader.BookFrontispieceSheet
import com.example.ui.reader.BookPage
import com.example.ui.reader.BookPageContent
import com.example.ui.reader.BookPageFlipContainer
import com.example.ui.reader.BookPageSheet
import com.example.ui.reader.BookPaginator
import com.example.ui.reader.BookTitlePageSheet
import com.example.ui.reader.ClassicBookScrubber
import com.example.ui.reader.OpenBookBindingShell
import com.example.ui.reader.bookPaletteFor
import com.example.ui.reader.pageSurfaceBrush
import com.example.ui.theme.LocalExpressiveShapes
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.ReaderBackground
import com.example.ui.theme.ReaderFontFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.AiGuideUiState
import com.example.ui.viewmodel.ReaderUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val RussianLocaleList = LocaleList("ru")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    uiState: ReaderUiState,
    ttsState: TtsUiState,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onToggleControls: () -> Unit,
    onToggleTtsBar: () -> Unit,
    onHideTtsBar: () -> Unit,
    onSleepTimerSelect: (Int) -> Unit,
    onSelectChapter: (Int, Int) -> Unit,
    onNextChapter: () -> Unit,
    onPrevChapter: () -> Unit,
    onParagraphTap: (Int) -> Unit,
    onSaveParagraphProgress: (Int) -> Unit,
    onBookmarkParagraph: (Int) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleFinished: () -> Unit,
    onRatingChange: (Int) -> Unit,
    onSaveTrickyWord: (TrickyWordItem) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevParagraph: () -> Unit,
    onSkipNextParagraph: () -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onShowChapters: (Boolean) -> Unit,
    onShowSettings: (Boolean) -> Unit,
    onShowAiSheet: (Boolean) -> Unit,
    onShowSearchSheet: (Boolean) -> Unit,
    onShowTranslationSheet: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPolishChapterWithAi: () -> Unit,
    onRevertChapterToOriginal: () -> Unit,
    onGenerateReadingGuide: (Boolean) -> Unit,
    onTranslateForeignPassages: (Boolean) -> Unit,
    onSpeakTranslation: (String) -> Unit,
    onReaderBgChange: (ReaderBackground) -> Unit,
    onReaderFontChange: (ReaderFontFamily) -> Unit,
    onReaderFontSizeChange: (Float) -> Unit,
    onReaderLineHeightChange: (Float) -> Unit,
    onReaderParagraphSpacingChange: (Float) -> Unit,
    onReaderJustifyChange: (Boolean) -> Unit,
    onReaderDimAlphaChange: (Float) -> Unit,
    onReaderPageModeChange: (ReaderPageMode) -> Unit,
    onClearToast: () -> Unit,
    onClearTtsStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val shapes = LocalExpressiveShapes.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val isAppDark = when (preferences.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val resolvedBg = preferences.readerBackground.resolve(isAppDark)
    val palette = remember(resolvedBg) { bookPaletteFor(resolvedBg) }

    val bodyFontFamily: FontFamily = when (preferences.readerFont) {
        ReaderFontFamily.SERIF -> LoraFontFamily
        ReaderFontFamily.SANS -> ManropeFontFamily
    }
    val bodyTextStyle = remember(bodyFontFamily, preferences.readerFontSizeSp, preferences.readerLineHeightMultiplier) {
        TextStyle(
            fontFamily = bodyFontFamily,
            fontSize = preferences.readerFontSizeSp.sp,
            lineHeight = (preferences.readerFontSizeSp * preferences.readerLineHeightMultiplier).sp,
            letterSpacing = 0.08.sp,
            localeList = RussianLocaleList
        )
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearToast()
        }
    }
    LaunchedEffect(ttsState.statusMessage) {
        val msg = ttsState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearTtsStatus()
        }
    }

    val book = uiState.book
    val catalogEntry = remember(book?.id, book?.title, book?.author) {
        ClassicCatalog.findById(book?.id)
            ?: if (book != null) ClassicCatalog.findByTitleAuthor(book.title, book.author) else null
    }
    val editionStyle = catalogEntry?.editionStyle ?: EditionStyle.CLASSIC
    val yearLabel = catalogEntry?.yearLabel ?: ""
    val categoryLabel = remember(book?.category) {
        book?.category?.let { raw -> runCatching { BookCategory.valueOf(raw).title }.getOrNull() }
            ?: "Классическая проза"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(colors = listOf(palette.deskAccent, palette.deskBg), radius = 1800f))
    ) {
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = palette.accent)
                    Text("Открываем издание…", fontFamily = LoraFontFamily, color = palette.ink.copy(alpha = 0.8f))
                }
            }
        } else {
            val currentChapter = uiState.currentChapter
            val bookTitle = book?.title ?: "Книга"
            val author = book?.author ?: "Классика"
            val chapterTitle = currentChapter?.title ?: bookTitle
            val showTopBar = uiState.showControls || uiState.showTtsBar

            var overflowOpen by remember { mutableStateOf(false) }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                val isWideToolbar = maxWidth >= 600.dp
                val useSpread = when (preferences.readerPageMode) {
                    ReaderPageMode.AUTO -> maxWidth >= 600.dp
                    ReaderPageMode.SINGLE -> false
                    ReaderPageMode.SPREAD -> maxWidth >= 480.dp
                }

                val topReserveDp = if (uiState.showTtsBar) 108.dp else 54.dp
                val bottomReserveDp = 56.dp
                val outerHorizPadding = if (useSpread) 16.dp else 8.dp
                val bookAreaWidthDp = (maxWidth - outerHorizPadding * 2).coerceAtLeast(220.dp)
                val bookAreaHeightDp = (maxHeight - topReserveDp - bottomReserveDp - 10.dp).coerceAtLeast(240.dp)

                val stackReserveDp = if (useSpread) 38.dp else 22.dp
                val singlePageWidthDp = if (useSpread) (bookAreaWidthDp - stackReserveDp) / 2f else (bookAreaWidthDp - stackReserveDp)
                val pageHorizInsetsDp = if (useSpread) 50.dp else 44.dp
                val pageVertChromeDp = 62.dp

                val contentWidthPx = with(density) { (singlePageWidthDp - pageHorizInsetsDp).coerceAtLeast(120.dp).roundToPx() }
                val contentHeightPx = with(density) { (bookAreaHeightDp - pageVertChromeDp - 14.dp).coerceAtLeast(140.dp).roundToPx() }
                val chapterHeaderPx = with(density) { 110.dp.roundToPx() }
                val paragraphSpacingDp = (preferences.readerFontSizeSp * preferences.readerParagraphSpacing).dp
                val dialogueSpacingDp = (preferences.readerFontSizeSp * (preferences.readerParagraphSpacing * 0.58f)).dp
                val paragraphSpacingPx = with(density) { paragraphSpacingDp.roundToPx() }
                val dialogueSpacingPx = with(density) { dialogueSpacingDp.roundToPx() }

                var bodyPages by remember { mutableStateOf<List<BookPage>>(emptyList()) }
                LaunchedEffect(
                    uiState.currentChapterIndex,
                    chapterTitle,
                    uiState.paragraphs,
                    bodyTextStyle,
                    contentWidthPx,
                    contentHeightPx,
                    paragraphSpacingPx,
                    dialogueSpacingPx
                ) {
                    val computed = withContext(Dispatchers.Default) {
                        BookPaginator.paginateChapter(
                            textMeasurer = textMeasurer,
                            chapterIndex = uiState.currentChapterIndex,
                            chapterTitle = chapterTitle,
                            paragraphs = uiState.paragraphs,
                            baseTextStyle = bodyTextStyle,
                            pageContentWidthPx = contentWidthPx,
                            pageContentHeightPx = contentHeightPx,
                            chapterHeaderHeightPx = chapterHeaderPx,
                            paragraphSpacingPx = paragraphSpacingPx,
                            dialogueSpacingPx = dialogueSpacingPx
                        )
                    }
                    bodyPages = computed
                }

                val includeTitleSpread = uiState.currentChapterIndex == 0
                val spreadItems: List<Pair<BookPageContent, BookPageContent?>> = remember(bodyPages, useSpread, includeTitleSpread) {
                    val list = mutableListOf<Pair<BookPageContent, BookPageContent?>>()
                    if (includeTitleSpread) {
                        if (useSpread) {
                            list += BookPageContent.TitlePage(isFrontispieceLeft = true) to BookPageContent.TitlePage(isFrontispieceLeft = false)
                        } else {
                            list += BookPageContent.TitlePage(isFrontispieceLeft = false) to null
                        }
                    }
                    if (bodyPages.isNotEmpty()) {
                        if (useSpread) {
                            bodyPages.chunked(2).forEach { pair ->
                                val left = BookPageContent.BodyPage(pair[0].globalPageIndex, pair[0].chapterIndex, pair[0].chapterTitle, pair[0].isChapterStartPage, pair[0].segments)
                                val right = pair.getOrNull(1)?.let {
                                    BookPageContent.BodyPage(it.globalPageIndex, it.chapterIndex, it.chapterTitle, it.isChapterStartPage, it.segments)
                                } ?: BookPageContent.EndPage
                                list += left to right
                            }
                        } else {
                            bodyPages.forEach { pg ->
                                list += BookPageContent.BodyPage(pg.globalPageIndex, pg.chapterIndex, pg.chapterTitle, pg.isChapterStartPage, pg.segments) to null
                            }
                        }
                    }
                    if (list.isEmpty()) {
                        list += BookPageContent.TitlePage(isFrontispieceLeft = useSpread) to if (useSpread) BookPageContent.TitlePage(isFrontispieceLeft = false) else null
                    }
                    list
                }

                var savedParagraphIndex by rememberSaveable(book?.id, uiState.currentChapterIndex) {
                    mutableIntStateOf(uiState.initialParagraphHint)
                }
                LaunchedEffect(uiState.initialParagraphHint) {
                    if (uiState.initialParagraphHint > 0) {
                        savedParagraphIndex = uiState.initialParagraphHint
                    }
                }

                var currentSpreadIndex by rememberSaveable(book?.id, uiState.currentChapterIndex) { mutableIntStateOf(0) }
                val safeSpreadIndex = currentSpreadIndex.coerceIn(0, (spreadItems.size - 1).coerceAtLeast(0))

                // Preserve exact reading position whenever tablet rotates or font/spread mode changes
                LaunchedEffect(spreadItems) {
                    if (bodyPages.isNotEmpty() && savedParagraphIndex > 0) {
                        val target = spreadItems.indexOfFirst { (left, right) ->
                            (left is BookPageContent.BodyPage && left.segments.any { it.paragraphIndex >= savedParagraphIndex }) ||
                                (right is BookPageContent.BodyPage && right.segments.any { it.paragraphIndex >= savedParagraphIndex })
                        }.coerceAtLeast(0)
                        currentSpreadIndex = target
                    }
                }

                LaunchedEffect(ttsState.currentParagraphIndex, ttsState.isPlaying) {
                    if (ttsState.isPlaying && spreadItems.isNotEmpty()) {
                        savedParagraphIndex = ttsState.currentParagraphIndex
                        val ttsSpread = spreadItems.indexOfFirst { (left, right) ->
                            (left is BookPageContent.BodyPage && left.segments.any { it.paragraphIndex == ttsState.currentParagraphIndex }) ||
                                (right is BookPageContent.BodyPage && right.segments.any { it.paragraphIndex == ttsState.currentParagraphIndex })
                        }
                        if (ttsSpread >= 0 && ttsSpread != safeSpreadIndex) currentSpreadIndex = ttsSpread
                    }
                }

                val currentBodyPageCount = bodyPages.size.coerceAtLeast(1)
                val currentDisplayLeftNumber = when (val item = spreadItems.getOrNull(safeSpreadIndex)?.first) {
                    is BookPageContent.BodyPage -> item.globalPageIndex + 1
                    else -> 0
                }
                val isMultiChapter = uiState.chapters.size > 1
                val bookEstimatedTotalPages = remember(uiState.chapters, book?.estimatedPages, currentBodyPageCount) {
                    val totalWords = uiState.chapters.sumOf { it.wordCount }
                    if (totalWords > 0) (totalWords / 250).coerceAtLeast(currentBodyPageCount)
                    else (book?.estimatedPages ?: currentBodyPageCount).coerceAtLeast(currentBodyPageCount)
                }
                val displayPageLabel = if (currentDisplayLeftNumber == 0) "Титул" else "$currentDisplayLeftNumber / $currentBodyPageCount"
                val progressFraction = if (isMultiChapter) {
                    val chFrac = (safeSpreadIndex + 1).toFloat() / spreadItems.size.coerceAtLeast(1).toFloat()
                    ((uiState.currentChapterIndex + chFrac) / uiState.chapters.size.toFloat()).coerceIn(0f, 1f)
                } else {
                    (safeSpreadIndex + 1).toFloat() / spreadItems.size.coerceAtLeast(1).toFloat()
                }

                fun currentFirstParagraph(): Int =
                    (spreadItems.getOrNull(safeSpreadIndex)?.first as? BookPageContent.BodyPage)
                        ?.segments?.firstOrNull()?.paragraphIndex ?: 0

                fun shareCurrentPassage() {
                    val pIdx = currentFirstParagraph()
                    val snippet = uiState.paragraphs.getOrNull(pIdx)?.takeIf { !it.startsWith("[[ILLUST:") }?.take(320) ?: bookTitle
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "«$snippet»\n— $bookTitle ($author)")
                    }
                    context.startActivity(Intent.createChooser(send, "Поделиться фрагментом"))
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. Clean Top Bar (spacious readable title on phones!)
                    AnimatedVisibility(visible = showTopBar, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        Surface(color = palette.coverBoard.copy(alpha = 0.98f), shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Назад в библиотеку", tint = Color(0xFFF6EFE6))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bookTitle,
                                            fontFamily = LoraFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp,
                                            color = Color(0xFFF6EFE6),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                if (currentDisplayLeftNumber == 0) append("Титул")
                                                else append("стр. $currentDisplayLeftNumber/$currentBodyPageCount")
                                                if (isMultiChapter) append(" · Гл. ${uiState.currentChapterIndex + 1}/${uiState.chapters.size} (~$bookEstimatedTotalPages с.)")
                                            },
                                            fontSize = 11.sp,
                                            color = Color(0xFFCBBFAD),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (uiState.hasForeignPassages) {
                                        IconButton(
                                            onClick = {
                                                onShowTranslationSheet(true)
                                                if (uiState.foreignTranslations.isEmpty()) {
                                                    onTranslateForeignPassages(false)
                                                }
                                            },
                                            modifier = Modifier.testTag("reader_translate_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Translate,
                                                contentDescription = "Перевод иноязычных фраз",
                                                tint = Color(0xFFB5E3CE)
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onShowAiSheet(true) }, modifier = Modifier.testTag("reader_ai_enhance_button")) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "ИИ-редактор и ударения",
                                            tint = if (uiState.isCurrentChapterAiEnhanced) Color(0xFFFFCF86) else Color(0xFFF6EFE6)
                                        )
                                    }
                                    IconButton(onClick = onToggleTtsBar, modifier = Modifier.testTag("reader_tts_toggle")) {
                                        Icon(
                                            imageVector = Icons.Rounded.Headphones,
                                            contentDescription = "Озвучка текста",
                                            tint = if (uiState.showTtsBar || ttsState.isPlaying) Color(0xFFFFB4A3) else Color(0xFFF6EFE6)
                                        )
                                    }
                                    if (isWideToolbar) {
                                        IconButton(onClick = { onShowSearchSheet(true) }, modifier = Modifier.testTag("reader_search_button")) {
                                            Icon(Icons.Rounded.Search, "Поиск в книге", tint = Color(0xFFF6EFE6))
                                        }
                                        IconButton(onClick = { onBookmarkParagraph(currentFirstParagraph()) }, modifier = Modifier.testTag("reader_bookmark_button")) {
                                            Icon(Icons.Rounded.BookmarkAdd, "Сохранить закладку", tint = Color(0xFFF6EFE6))
                                        }
                                        IconButton(onClick = { onShowChapters(true) }, modifier = Modifier.testTag("reader_chapters_button")) {
                                            Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, "Оглавление и закладки", tint = Color(0xFFF6EFE6))
                                        }
                                        IconButton(onClick = { onShowSettings(true) }, modifier = Modifier.testTag("reader_settings_button")) {
                                            Icon(Icons.Rounded.Tune, "Настройки книги", tint = Color(0xFFF6EFE6))
                                        }
                                    }
                                    Box {
                                        IconButton(onClick = { overflowOpen = true }) {
                                            Icon(Icons.Rounded.MoreVert, "Ещё", tint = Color(0xFFF6EFE6))
                                        }
                                        DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                                            if (!isWideToolbar) {
                                                DropdownMenuItem(
                                                    text = { Text("Поиск по книге") },
                                                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                                                    onClick = { overflowOpen = false; onShowSearchSheet(true) }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Сохранить закладку") },
                                                    leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null) },
                                                    onClick = { overflowOpen = false; onBookmarkParagraph(currentFirstParagraph()) }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Оглавление и закладки") },
                                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, null) },
                                                    onClick = { overflowOpen = false; onShowChapters(true) }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Оформление книги") },
                                                    leadingIcon = { Icon(Icons.Rounded.Tune, null) },
                                                    onClick = { overflowOpen = false; onShowSettings(true) }
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text(if (book?.isFavorite == true) "Убрать из избранного" else "В избранное") },
                                                leadingIcon = { Icon(if (book?.isFavorite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null) },
                                                onClick = { overflowOpen = false; onToggleFavorite() }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(if (book?.isFinished == true) "Снять отметку прочитано" else "Отметить прочитанной") },
                                                leadingIcon = { Icon(Icons.Rounded.CheckCircle, null) },
                                                onClick = { overflowOpen = false; onToggleFinished() }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(if (palette.isDark) "Дневная бумага" else "Ночной режим") },
                                                leadingIcon = { Icon(if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, null) },
                                                onClick = {
                                                    overflowOpen = false
                                                    onReaderBgChange(if (palette.isDark) ReaderBackground.SEPIA else ReaderBackground.NIGHT)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Поделиться фрагментом") },
                                                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                                onClick = { overflowOpen = false; shareCurrentPassage() }
                                            )
                                        }
                                    }
                                }

                                // Compact TTS Bar with Speed & Sleep Timer
                                AnimatedVisibility(visible = uiState.showTtsBar) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.24f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        AudioWaveVisualizer(isPlaying = ttsState.isPlaying, color = Color(0xFFFFB4A3), modifier = Modifier.height(18.dp))
                                        Text(
                                            text = if (uiState.ttsSleepRemainingSec > 0) {
                                                val m = uiState.ttsSleepRemainingSec / 60
                                                val s = uiState.ttsSleepRemainingSec % 60
                                                String.format("Сон %d:%02d", m, s)
                                            } else if (ttsState.isPlaying) {
                                                "${ttsState.currentParagraphIndex + 1}/${ttsState.totalParagraphs.coerceAtLeast(1)}"
                                            } else "Озвучка",
                                            fontSize = 12.sp,
                                            color = Color(0xFFEFE6D8),
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1
                                        )
                                        IconButton(onClick = onSkipPrevParagraph) {
                                            Icon(Icons.Rounded.SkipPrevious, "Назад", tint = Color(0xFFF6EFE6))
                                        }
                                        Surface(color = palette.accent, shape = CircleShape) {
                                            IconButton(onClick = onTogglePlayPause, modifier = Modifier.testTag("reader_tts_play_pause")) {
                                                Icon(if (ttsState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Воспроизвести/пауза", tint = Color.White)
                                            }
                                        }
                                        IconButton(onClick = onSkipNextParagraph) {
                                            Icon(Icons.Rounded.SkipNext, "Вперёд", tint = Color(0xFFF6EFE6))
                                        }
                                        Surface(
                                            color = Color.White.copy(alpha = 0.14f),
                                            shape = shapes.badge,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(shapes.badge)
                                                .clickable {
                                                    val speeds = listOf(0.75f, 0.9f, 1.0f, 1.15f, 1.3f, 1.5f)
                                                    val nextSpeed = speeds.firstOrNull { it > preferences.ttsRate + 0.04f } ?: speeds.first()
                                                    onRateChange(nextSpeed)
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(String.format("%.2f×", preferences.ttsRate), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF6EFE6))
                                        }
                                        IconButton(onClick = {
                                            val options = listOf(0, 15, 30, 45)
                                            val curMin = (uiState.ttsSleepRemainingSec + 59) / 60
                                            val nextMin = options.firstOrNull { it > curMin } ?: 0
                                            onSleepTimerSelect(nextMin)
                                        }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Timer,
                                                contentDescription = "Таймер сна озвучки",
                                                tint = if (uiState.ttsSleepRemainingSec > 0) Color(0xFFFFCF86) else Color(0xFFCBBFAD)
                                            )
                                        }
                                        IconButton(onClick = onHideTtsBar) {
                                            Icon(Icons.Rounded.Close, "Закрыть озвучку", tint = Color(0xFFCBBFAD))
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 0.8.dp, color = Color.White.copy(alpha = 0.10f))
                            }
                        }
                    }

                    // 2. Book Viewport
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = outerHorizPadding, vertical = 8.dp)
                    ) {
                        OpenBookBindingShell(palette = palette, isSpread = useSpread, progressFraction = progressFraction, modifier = Modifier.fillMaxSize()) {
                            BookPageFlipContainer(
                                currentIndex = safeSpreadIndex,
                                itemCount = spreadItems.size,
                                isSpread = useSpread,
                                onIndexCommitted = { nextIdx ->
                                    currentSpreadIndex = nextIdx
                                    val firstP = (spreadItems.getOrNull(nextIdx)?.first as? BookPageContent.BodyPage)
                                        ?.segments?.firstOrNull()?.paragraphIndex ?: 0
                                    savedParagraphIndex = firstP
                                    onSaveParagraphProgress(firstP)
                                },
                                onRequestNextChapter = { if (uiState.currentChapterIndex < uiState.chapters.lastIndex) onNextChapter() },
                                onRequestPrevChapter = { if (uiState.currentChapterIndex > 0) onPrevChapter() },
                                onCenterTap = onToggleControls,
                                renderLeftPage = { idx ->
                                    val content = spreadItems.getOrNull(idx)?.first ?: BookPageContent.EndPage
                                    RenderBookPageContent(
                                        content = content,
                                        bookTitle = bookTitle,
                                        author = author,
                                        yearLabel = yearLabel,
                                        categoryLabel = categoryLabel,
                                        description = book?.description.orEmpty(),
                                        speechBenefit = book?.speechBenefit.orEmpty(),
                                        estimatedPages = book?.estimatedPages ?: currentBodyPageCount,
                                        editionStyle = editionStyle,
                                        coverImageUrl = book?.coverImageUrl ?: catalogEntry?.coverImageUrl,
                                        totalBodyPages = currentBodyPageCount,
                                        isLeftPageInSpread = if (useSpread) true else null,
                                        isAiEnhanced = uiState.isCurrentChapterAiEnhanced,
                                        palette = palette,
                                        fontFamily = bodyFontFamily,
                                        baseTextStyle = bodyTextStyle,
                                        paragraphSpacingDp = paragraphSpacingDp,
                                        dialogueSpacingDp = dialogueSpacingDp,
                                        activeTtsParagraphIndex = ttsState.currentParagraphIndex,
                                        isTtsPlaying = ttsState.isPlaying || uiState.showTtsBar,
                                        useJustify = preferences.readerJustify,
                                        hasNextChapter = uiState.currentChapterIndex < uiState.chapters.lastIndex,
                                        onNextChapter = onNextChapter,
                                        onParagraphTap = { pIdx -> if (uiState.showTtsBar) onParagraphTap(pIdx) else onToggleControls() }
                                    )
                                },
                                renderRightPage = { idx ->
                                    val content = spreadItems.getOrNull(idx)?.second ?: BookPageContent.EndPage
                                    RenderBookPageContent(
                                        content = content,
                                        bookTitle = bookTitle,
                                        author = author,
                                        yearLabel = yearLabel,
                                        categoryLabel = categoryLabel,
                                        description = book?.description.orEmpty(),
                                        speechBenefit = book?.speechBenefit.orEmpty(),
                                        estimatedPages = book?.estimatedPages ?: currentBodyPageCount,
                                        editionStyle = editionStyle,
                                        coverImageUrl = book?.coverImageUrl ?: catalogEntry?.coverImageUrl,
                                        totalBodyPages = currentBodyPageCount,
                                        isLeftPageInSpread = false,
                                        isAiEnhanced = uiState.isCurrentChapterAiEnhanced,
                                        palette = palette,
                                        fontFamily = bodyFontFamily,
                                        baseTextStyle = bodyTextStyle,
                                        paragraphSpacingDp = paragraphSpacingDp,
                                        dialogueSpacingDp = dialogueSpacingDp,
                                        activeTtsParagraphIndex = ttsState.currentParagraphIndex,
                                        isTtsPlaying = ttsState.isPlaying || uiState.showTtsBar,
                                        useJustify = preferences.readerJustify,
                                        hasNextChapter = uiState.currentChapterIndex < uiState.chapters.lastIndex,
                                        onNextChapter = onNextChapter,
                                        onParagraphTap = { pIdx -> if (uiState.showTtsBar) onParagraphTap(pIdx) else onToggleControls() }
                                    )
                                }
                            )
                        }
                    }

                    // 3. Bottom Brass Scrubber
                    AnimatedVisibility(visible = uiState.showControls, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        Surface(color = palette.coverBoard.copy(alpha = 0.98f), shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                HorizontalDivider(thickness = 0.8.dp, color = Color.White.copy(alpha = 0.10f))
                                ClassicBookScrubber(
                                    currentSpreadIndex = safeSpreadIndex,
                                    spreadCount = spreadItems.size,
                                    displayPageLabel = displayPageLabel,
                                    hasChapters = uiState.chapters.size > 1,
                                    canGoPrevChapter = uiState.currentChapterIndex > 0,
                                    canGoNextChapter = uiState.currentChapterIndex < uiState.chapters.lastIndex,
                                    accentColor = if (palette.isDark) palette.accent else Color(0xFFD99A5B),
                                    onSpreadSelected = { target ->
                                        currentSpreadIndex = target
                                        val firstP = (spreadItems.getOrNull(target)?.first as? BookPageContent.BodyPage)
                                            ?.segments?.firstOrNull()?.paragraphIndex ?: 0
                                        savedParagraphIndex = firstP
                                        onSaveParagraphProgress(firstP)
                                    },
                                    onPrevChapter = onPrevChapter,
                                    onNextChapter = onNextChapter
                                )
                            }
                        }
                    }
                }
            }
        }

        // Software Dimmer Overlay (non-blocking)
        if (preferences.readerDimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF1A120A).copy(alpha = preferences.readerDimAlpha))
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 16.dp)
        )
    }

    // In-book Search Sheet
    if (uiState.showSearchSheet) {
        ModalBottomSheet(onDismissRequest = { onShowSearchSheet(false) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Поиск по книге", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Введите слово или фразу…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                        { IconButton(onClick = { onSearchQueryChange("") }) { Icon(Icons.Rounded.Close, "Очистить") } }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.searchQuery.trim().length >= 2 && uiState.searchHits.isEmpty()) {
                    Text("Совпадений не найдено.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.searchHits) { hit ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = shapes.card,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shapes.card)
                                    .clickable { onSelectChapter(hit.chapterIndex, hit.paragraphIndex) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(hit.chapterTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(hit.snippet, style = MaterialTheme.typography.bodySmall, fontFamily = LoraFontFamily, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Foreign Language Passages Translation Sheet
    if (uiState.showTranslationSheet) {
        ModalBottomSheet(onDismissRequest = { onShowTranslationSheet(false) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
                            Icon(Icons.Rounded.Translate, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(10.dp))
                        }
                        Column {
                            Text("Перевод иноязычных фраз", style = MaterialTheme.typography.titleLarge)
                            Text("Французские, латинские и немецкие реплики из этой главы", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { onTranslateForeignPassages(true) }) {
                        Icon(Icons.Rounded.Refresh, "Обновить перевод с ИИ")
                    }
                }

                if (uiState.isTranslatingForeign) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Переводим иноязычные фрагменты…", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                uiState.translationError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                if (uiState.foreignTranslations.isEmpty() && !uiState.isTranslatingForeign) {
                    Text(
                        "Нажмите кнопку ниже, чтобы перевести ${uiState.foreignPassages.size} найденных фраз на живой русский язык.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { onTranslateForeignPassages(true) },
                        shape = shapes.button,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Перевести с ИИ")
                    }
                } else {
                    uiState.foreignTranslations.forEach { item ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = shapes.card,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = shapes.badge) {
                                        Text(
                                            text = item.language,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    IconButton(onClick = { onSpeakTranslation(item.russian) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Озвучить перевод", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Text(
                                    text = "«${item.original}»",
                                    fontFamily = LoraFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = item.russian,
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    if (!uiState.isTranslatingForeign) {
                        OutlinedButton(
                            onClick = { onTranslateForeignPassages(true) },
                            shape = shapes.button,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Перевести все фразы главы точнее с ИИ")
                        }
                    }
                }
            }
        }
    }

    // AI Book Enhancement & Pronunciation Sheet
    if (uiState.showAiSheet) {
        ModalBottomSheet(onDismissRequest = { onShowAiSheet(false) }) {
            AiEnhancerSheetContent(
                uiState = uiState,
                onPolishChapter = onPolishChapterWithAi,
                onRevertOriginal = onRevertChapterToOriginal,
                onGenerateGuide = onGenerateReadingGuide,
                onSaveTrickyWord = onSaveTrickyWord
            )
        }
    }

    // Tabbed Table of Contents & Bookmarks Sheet
    if (uiState.showChaptersSheet) {
        var tocTab by remember { mutableIntStateOf(0) }
        ModalBottomSheet(onDismissRequest = { onShowChapters(false) }) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
                    SegmentedButton(
                        selected = tocTab == 0,
                        onClick = { tocTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = {}
                    ) { Text("Оглавление (${uiState.chapters.size})") }
                    SegmentedButton(
                        selected = tocTab == 1,
                        onClick = { tocTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = {}
                    ) { Text("Закладки (${uiState.bookBookmarks.size})") }
                }
                HorizontalDivider()
                if (tocTab == 0) {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                        itemsIndexed(uiState.chapters) { idx, chapter ->
                            val selected = idx == uiState.currentChapterIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectChapter(idx, 0) }
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent)
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(chapter.title, style = MaterialTheme.typography.titleSmall, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                    Text("${chapter.wordCount} слов" + if (chapter.isAiEnhanced) " · Вёрстка ИИ" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (chapter.isCompleted) {
                                    Icon(Icons.Rounded.CheckCircle, "Прочитано", tint = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                } else {
                    if (uiState.bookBookmarks.isEmpty()) {
                        Text(
                            "В этой книге пока нет закладок.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                            items(uiState.bookBookmarks, key = { it.id }) { bm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectChapter(bm.chapterIndex, bm.paragraphIndex) }
                                        .padding(horizontal = 20.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("«${bm.quoteText}»", fontFamily = LoraFontFamily, fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                        Text(bm.chapterTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Удалить", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Reader Settings Sheet
    if (uiState.showSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { onShowSettings(false) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Оформление книги", style = MaterialTheme.typography.titleLarge)

                Text("Бумага и свет", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderBackground.entries.forEach { bg ->
                        val selected = preferences.readerBackground == bg
                        Surface(
                            color = if (bg == ReaderBackground.AUTO) MaterialTheme.colorScheme.surfaceContainerHigh else bg.surface,
                            shape = shapes.chip,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f).height(48.dp).clip(shapes.chip).clickable { onReaderBgChange(bg) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(bg.title, style = MaterialTheme.typography.labelSmall, color = if (bg == ReaderBackground.AUTO) MaterialTheme.colorScheme.onSurface else bg.onSurface, maxLines = 1)
                            }
                        }
                    }
                }

                Text("Режим страниц (для планшетов)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderPageMode.entries.forEach { mode ->
                        ExpressiveFilterPill(label = mode.shortTitle, selected = preferences.readerPageMode == mode, onClick = { onReaderPageModeChange(mode) })
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Шрифт и выравнивание", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = { onReaderJustifyChange(true) }) {
                            Icon(Icons.Rounded.FormatAlignJustify, "По ширине", tint = if (preferences.readerJustify) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onReaderJustifyChange(false) }) {
                            Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, "По левому краю", tint = if (!preferences.readerJustify) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderFontFamily.entries.forEach { font ->
                        ExpressiveFilterPill(label = font.title, selected = preferences.readerFont == font, onClick = { onReaderFontChange(font) })
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Размер шрифта", style = MaterialTheme.typography.titleSmall)
                    Text("${preferences.readerFontSizeSp.roundToInt()} sp", color = MaterialTheme.colorScheme.primary)
                }
                Slider(value = preferences.readerFontSizeSp, onValueChange = onReaderFontSizeChange, valueRange = 14f..26f)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Межстрочный интервал", style = MaterialTheme.typography.titleSmall)
                    Text(String.format("%.2f", preferences.readerLineHeightMultiplier), color = MaterialTheme.colorScheme.primary)
                }
                Slider(value = preferences.readerLineHeightMultiplier, onValueChange = onReaderLineHeightChange, valueRange = 1.25f..1.9f)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Отступ между абзацами", style = MaterialTheme.typography.titleSmall)
                    Text(String.format("%.2f", preferences.readerParagraphSpacing), color = MaterialTheme.colorScheme.primary)
                }
                Slider(value = preferences.readerParagraphSpacing, onValueChange = onReaderParagraphSpacingChange, valueRange = 0.2f..0.85f)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Приглушить яркость (для ночи)", style = MaterialTheme.typography.titleSmall)
                    Text("${(preferences.readerDimAlpha * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                }
                Slider(value = preferences.readerDimAlpha, onValueChange = onReaderDimAlphaChange, valueRange = 0f..0.5f)

                HorizontalDivider()

                // Rate & Finished
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Моя оценка", style = MaterialTheme.typography.titleSmall)
                    Row {
                        (1..5).forEach { star ->
                            IconButton(onClick = { onRatingChange(if (book?.rating == star) 0 else star) }) {
                                Icon(
                                    imageVector = if ((book?.rating ?: 0) >= star) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Оценка $star",
                                    tint = if ((book?.rating ?: 0) >= star) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Отметить книгу прочитанной", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = book?.isFinished == true, onCheckedChange = { onToggleFinished() })
                }

                HorizontalDivider()

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Скорость озвучки", style = MaterialTheme.typography.titleSmall)
                    Text(String.format("%.2f×", preferences.ttsRate), color = MaterialTheme.colorScheme.primary)
                }
                Slider(value = preferences.ttsRate, onValueChange = onRateChange, valueRange = 0.5f..1.75f)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Тембр голоса", style = MaterialTheme.typography.titleSmall)
                    Text(String.format("%.2f", preferences.ttsPitch), color = MaterialTheme.colorScheme.primary)
                }
                Slider(value = preferences.ttsPitch, onValueChange = onPitchChange, valueRange = 0.8f..1.25f)
            }
        }
    }
}

@Composable
private fun RenderBookPageContent(
    content: BookPageContent,
    bookTitle: String,
    author: String,
    yearLabel: String,
    categoryLabel: String,
    description: String,
    speechBenefit: String,
    estimatedPages: Int,
    editionStyle: EditionStyle,
    coverImageUrl: String?,
    totalBodyPages: Int,
    isLeftPageInSpread: Boolean?,
    isAiEnhanced: Boolean,
    palette: com.example.ui.reader.BookVisualPalette,
    fontFamily: FontFamily,
    baseTextStyle: TextStyle,
    paragraphSpacingDp: Dp,
    dialogueSpacingDp: Dp,
    activeTtsParagraphIndex: Int?,
    isTtsPlaying: Boolean,
    useJustify: Boolean,
    hasNextChapter: Boolean,
    onNextChapter: () -> Unit,
    onParagraphTap: (Int) -> Unit
) {
    when (content) {
        is BookPageContent.TitlePage -> {
            if (content.isFrontispieceLeft) {
                BookFrontispieceSheet(
                    title = bookTitle,
                    author = author,
                    categoryLabel = categoryLabel,
                    description = description,
                    speechBenefit = speechBenefit,
                    estimatedPages = estimatedPages,
                    editionStyle = editionStyle,
                    palette = palette,
                    coverImageUrl = coverImageUrl
                )
            } else {
                BookTitlePageSheet(bookTitle, author, yearLabel, editionStyle, palette, isLeftPageInSpread)
            }
        }
        is BookPageContent.BodyPage -> {
            val page = BookPage(content.globalPageIndex, content.chapterIndex, content.chapterTitle, content.isChapterStartPage, content.segments)
            BookPageSheet(
                page = page,
                bookTitle = bookTitle,
                author = author,
                displayPageNumber = content.globalPageIndex + 1,
                totalDisplayPages = totalBodyPages,
                isLeftPageInSpread = isLeftPageInSpread,
                isAiEnhanced = isAiEnhanced,
                palette = palette,
                fontFamily = fontFamily,
                baseTextStyle = baseTextStyle,
                paragraphSpacingDp = paragraphSpacingDp,
                dialogueSpacingDp = dialogueSpacingDp,
                activeTtsParagraphIndex = activeTtsParagraphIndex,
                isTtsPlaying = isTtsPlaying,
                useJustify = useJustify,
                onParagraphTap = onParagraphTap
            )
        }
        is BookPageContent.EndPage -> {
            Box(
                modifier = Modifier.fillMaxSize().background(pageSurfaceBrush(palette, isLeftPageInSpread)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("❦", fontSize = 24.sp, color = palette.accent.copy(alpha = 0.6f))
                    if (hasNextChapter) {
                        FilledTonalButton(onClick = onNextChapter) { Text("Следующая глава") }
                    } else {
                        Text("Конец книги", fontFamily = LoraFontFamily, fontSize = 14.sp, color = palette.mutedInk)
                    }
                }
            }
        }
    }
}

@Composable
private fun AiEnhancerSheetContent(
    uiState: ReaderUiState,
    onPolishChapter: () -> Unit,
    onRevertOriginal: () -> Unit,
    onGenerateGuide: (Boolean) -> Unit,
    onSaveTrickyWord: (TrickyWordItem) -> Unit
) {
    val shapes = LocalExpressiveShapes.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(10.dp))
            }
            Column {
                Text("Улучшение книги с ИИ", style = MaterialTheme.typography.titleLarge)
                Text("ИИ не меняет автора — только чистит вёрстку и помогает с речью", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = shapes.card, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Типографика и оформление главы", style = MaterialTheme.typography.titleMedium)
                }
                Text("Убирает технический мусор, выравнивает реплики диалогов и аккуратно расставляет «ё» для красивого чтения вслух.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (uiState.isPolishingWithAi) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(uiState.polishStatusMessage ?: "Обрабатываем главу…", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onPolishChapter, shape = shapes.button, modifier = Modifier.weight(1f).testTag("ai_polish_chapter_button")) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (uiState.isCurrentChapterAiEnhanced) "Обновить вёрстку" else "Улучшить оформление")
                        }
                        if (uiState.canRevertCurrentChapter) {
                            OutlinedButton(onClick = onRevertOriginal, shape = shapes.button) {
                                Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Оригинал")
                            }
                        }
                    }
                }
                uiState.polishError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = shapes.card, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.RecordVoiceOver, null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Ударения и беседа по главе", style = MaterialTheme.typography.titleMedium)
                    }
                    if (uiState.aiGuideState is AiGuideUiState.Success) {
                        IconButton(onClick = { onGenerateGuide(true) }) {
                            Icon(Icons.Rounded.Refresh, "Обновить разбор")
                        }
                    }
                }

                when (val guideState = uiState.aiGuideState) {
                    is AiGuideUiState.Idle -> {
                        Text("Получите разбор сложных для произношения слов с ударениями и 3 живых вопроса для пересказа и беседы.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilledTonalButton(onClick = { onGenerateGuide(false) }, shape = shapes.button, modifier = Modifier.fillMaxWidth().testTag("ai_generate_guide_button")) {
                            Text("Показать ударения и вопросы")
                        }
                    }
                    is AiGuideUiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(guideState.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is AiGuideUiState.Error -> {
                        Text(guideState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = { onGenerateGuide(true) }) { Text("Повторить") }
                    }
                    is AiGuideUiState.Success -> {
                        val guide = guideState.guide
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f), shape = shapes.badge) {
                            Text(guide.mood, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        if (guide.summary.isNotBlank()) {
                            Text(guide.summary, style = MaterialTheme.typography.bodyMedium, fontFamily = LoraFontFamily)
                        }
                        if (guide.trickyWords.isNotEmpty()) {
                            Text("Слова для чёткой дикции:", style = MaterialTheme.typography.labelLarge)
                            guide.trickyWords.forEach { item ->
                                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.stressed, fontFamily = LoraFontFamily, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            if (item.meaning.isNotBlank()) {
                                                Text(item.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        IconButton(onClick = { onSaveTrickyWord(item) }) {
                                            Icon(Icons.Rounded.Add, "Сохранить слово в словарь", tint = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                            }
                        }
                        if (guide.discussionPrompts.isNotEmpty()) {
                            Text("Вопросы для практики речи:", style = MaterialTheme.typography.labelLarge)
                            guide.discussionPrompts.forEachIndexed { i, q ->
                                Text("${i + 1}. $q", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
