package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ShortText
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.CatalogBook
import com.example.data.catalog.ClassicCatalog
import com.example.data.local.BookCategory
import com.example.data.local.BookEntity
import com.example.ui.components.BookCoverArt
import com.example.ui.components.ClassicWoodenShelfRow
import com.example.ui.components.LeafCardShape
import com.example.ui.components.ScallopedBadgeShape
import com.example.ui.components.ShelfBookItem
import com.example.ui.components.SoftArchCardShape
import com.example.ui.theme.LocalExpressiveShapes
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.BookLengthFilter
import com.example.ui.viewmodel.BookSortMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    searchQuery: String,
    selectedCategory: BookCategory,
    selectedAuthor: String?,
    lengthFilter: BookLengthFilter,
    sortMode: BookSortMode,
    onlyFavorites: Boolean,
    favoriteBookIds: Set<String>,
    resolvedCoverUrls: Map<String, String> = emptyMap(),
    curatedBooks: List<CatalogBook>,
    onlineResults: List<CatalogBook>,
    isSearching: Boolean,
    searchError: String?,
    downloadedBooks: List<BookEntity>,
    themeMode: ThemeMode,
    onSearchChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onCategorySelected: (BookCategory) -> Unit,
    onAuthorSelected: (String?) -> Unit,
    onLengthFilterSelected: (BookLengthFilter) -> Unit,
    onSortModeSelected: (BookSortMode) -> Unit,
    onToggleOnlyFavorites: () -> Unit,
    onToggleFavoriteBook: (String) -> Unit,
    onResetFilters: () -> Unit,
    onBookClicked: (CatalogBook) -> Unit,
    onOpenDownloadedBook: (String) -> Unit,
    onToggleNightMode: () -> Unit,
    onOpenStyleStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shapes = LocalExpressiveShapes.current
    val listState = rememberLazyListState()
    val downloadedIds = remember(downloadedBooks) { downloadedBooks.map { it.id }.toSet() }
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val hasActiveFilters = selectedCategory != BookCategory.ALL ||
        selectedAuthor != null ||
        lengthFilter != BookLengthFilter.ALL ||
        sortMode != BookSortMode.DEFAULT ||
        onlyFavorites

    val filteredCurated = remember(curatedBooks, selectedCategory, selectedAuthor, lengthFilter, sortMode, onlyFavorites, favoriteBookIds) {
        val base = curatedBooks.filter { book ->
            val catOk = selectedCategory == BookCategory.ALL || book.category == selectedCategory
            val authorOk = selectedAuthor == null || book.author == selectedAuthor
            val favOk = !onlyFavorites || book.id in favoriteBookIds
            val lenOk = when (lengthFilter) {
                BookLengthFilter.ALL -> true
                BookLengthFilter.SHORT -> book.estimatedPages <= 20
                BookLengthFilter.MEDIUM -> book.estimatedPages in 21..120
                BookLengthFilter.LONG -> book.estimatedPages > 120
            }
            catOk && authorOk && favOk && lenOk
        }
        when (sortMode) {
            BookSortMode.DEFAULT -> base
            BookSortMode.SHORTEST -> base.sortedBy { it.estimatedPages }
            BookSortMode.YEAR_DESC -> base.sortedByDescending { it.yearLabel.toIntOrNull() ?: 0 }
            BookSortMode.TITLE_ASC -> base.sortedBy { it.title }
        }
    }

    val featuredShelfIds = remember {
        listOf(
            "ws_tolstoy_war_peace",
            "ws_dumas_monte_cristo",
            "ws_tolstoy_anna_karenina",
            "ws_dostoevsky_karamazov",
            "ws_pushkin_onegin",
            "ws_hugo_notre_dame",
            "ws_dostoevsky_crime",
            "ws_turgenev_sportsman",
            "ws_london_martin_eden",
            "ws_goethe_faust",
            "ws_pushkin_belkin",
            "ws_tsiolkovsky_dreams"
        )
    }
    val featuredBooks = remember(curatedBooks, featuredShelfIds) {
        val byId = curatedBooks.associateBy { it.id }
        val handPicked = featuredShelfIds.mapNotNull { byId[it] }
        val extraFeatured = curatedBooks.filter { it.isFeatured && it.id !in featuredShelfIds }
        (handPicked + interleaveByAuthor(extraFeatured)).distinctBy { it.id }.take(12)
    }
    val featuredIds = remember(featuredBooks) { featuredBooks.map { it.id }.toSet() }
    val greatNovelsList = remember(curatedBooks) {
        interleaveByAuthor(curatedBooks.filter { it.category == BookCategory.BIG_NOVELS })
    }
    val scienceList = remember(curatedBooks) {
        curatedBooks.filter { it.category == BookCategory.SCIENCE }
    }
    val worldList = remember(curatedBooks) {
        curatedBooks.filter { it.category == BookCategory.WORLD }
    }
    val storiesList = remember(curatedBooks) {
        interleaveByAuthor(curatedBooks.filter { it.category == BookCategory.STORIES })
    }
    val humorAndDialoguesList = remember(curatedBooks) {
        interleaveByAuthor(
            curatedBooks.filter { it.category == BookCategory.HUMOR || it.category == BookCategory.DIALOGUES }
        )
    }
    val topAuthors = remember { ClassicCatalog.topAuthors.take(14) }
    val dailyQuote = remember { ClassicCatalog.quoteOfTheDay() }
    val bookOfDay = remember { ClassicCatalog.bookOfTheDay() }

    val fabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 120 }
    }

    val ambientTransition = rememberInfiniteTransition(label = "discoverEmblem")
    val gentleTilt by ambientTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(4600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "emblemTilt"
    )

    val latestDownloaded = downloadedBooks.firstOrNull { it.downloadedChapters > 0 }
    var filterSheetOpen by remember { mutableStateOf(false) }
    val sheetFilterCount = listOfNotNull(
        selectedAuthor,
        lengthFilter.takeIf { it != BookLengthFilter.ALL },
        sortMode.takeIf { it != BookSortMode.DEFAULT },
        onlyFavorites.takeIf { it }
    ).size

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 600.dp
        val shelfColumns = when {
            maxWidth >= 960.dp -> 5
            maxWidth >= 760.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isTablet) 24.dp else 16.dp,
                end = if (isTablet) 24.dp else 16.dp,
                top = 12.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = ScallopedBadgeShape(lobes = 8, depthFraction = 0.085f),
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer { rotationZ = gentleTilt }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Живое Слово",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${curatedBooks.size} книг: классика, наука и мир",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MorphingCircleAction(
                            icon = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isDark) "Дневной режим" else "Ночной режим",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            onClick = onToggleNightMode,
                            modifier = Modifier.testTag("quick_night_toggle")
                        )
                        MorphingCircleAction(
                            icon = Icons.Rounded.Palette,
                            contentDescription = "Оформление и настройки",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onOpenStyleStudio,
                            modifier = Modifier.testTag("quick_style_button")
                        )
                    }
                }
            }

            // Editorial Hero Banner -> Book of the Day with tactile book showcase
            if (searchQuery.isBlank() && !hasActiveFilters) {
                item {
                    val heroOverlayStart = MaterialTheme.colorScheme.surfaceContainerHigh
                    ElevatedCard(
                        onClick = {
                            if (bookOfDay.id in downloadedIds) onOpenDownloadedBook(bookOfDay.id)
                            else onBookClicked(bookOfDay)
                        },
                        shape = SoftArchCardShape,
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isTablet) 196.dp else 184.dp)
                            .testTag("hero_banner_card")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_library),
                                contentDescription = "Читальный зал с классическими книгами",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            0.0f to heroOverlayStart.copy(alpha = 0.97f),
                                            0.56f to heroOverlayStart.copy(alpha = 0.90f),
                                            1.0f to heroOverlayStart.copy(alpha = 0.35f)
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(if (isTablet) 0.68f else 0.62f)
                                    .align(Alignment.CenterStart)
                                    .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "Книга дня · ${bookOfDay.readingTimeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = bookOfDay.title,
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${bookOfDay.author} — ${bookOfDay.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = if (isTablet) 24.dp else 16.dp)
                                    .rotate(2.5f)
                            ) {
                                BookCoverArt(
                                    title = bookOfDay.title,
                                    author = bookOfDay.author,
                                    variant = bookOfDay.coverVariant,
                                    showTypography = true,
                                    coverImageUrl = bookOfDay.coverImageUrl ?: resolvedCoverUrls[bookOfDay.id],
                                    editionStyle = bookOfDay.editionStyle,
                                    modifier = Modifier
                                        .width(if (isTablet) 106.dp else 94.dp)
                                        .height(if (isTablet) 152.dp else 134.dp)
                                )
                            }
                        }
                    }
                }

                // Quote of the day editorial strip
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = shapes.card,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.card)
                            .clickable {
                                val target = ClassicCatalog.findById(dailyQuote.bookId) ?: return@clickable
                                if (target.id in downloadedIds) onOpenDownloadedBook(target.id)
                                else onBookClicked(target)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FormatQuote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "«${dailyQuote.text}»",
                                    fontFamily = LoraFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${dailyQuote.author} · «${dailyQuote.bookTitle}»",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                // Compact Continue Reading bar if a book is already on device
                if (latestDownloaded != null) {
                    item {
                        val catMatch = ClassicCatalog.findById(latestDownloaded.id)
                        val progressFrac = ((latestDownloaded.currentChapterIndex + 1).toFloat() /
                            latestDownloaded.downloadedChapters.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = shapes.card,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shapes.card)
                                .clickable { onOpenDownloadedBook(latestDownloaded.id) }
                                .testTag("discover_continue_reading_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BookCoverArt(
                                    title = latestDownloaded.title,
                                    author = latestDownloaded.author,
                                    variant = latestDownloaded.coverVariant,
                                    coverImageUrl = latestDownloaded.coverImageUrl
                                        ?: catMatch?.coverImageUrl
                                        ?: resolvedCoverUrls[latestDownloaded.id],
                                    editionStyle = catMatch?.editionStyle ?: com.example.data.catalog.EditionStyle.CLASSIC,
                                    modifier = Modifier
                                        .width(50.dp)
                                        .height(72.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "ПРОДОЛЖИТЬ ЧТЕНИЕ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = latestDownloaded.title,
                                        fontFamily = LoraFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Глава ${latestDownloaded.currentChapterIndex + 1} из ${latestDownloaded.downloadedChapters.coerceAtLeast(1)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LinearProgressIndicator(
                                        progress = { progressFrac },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = shapes.badge,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Продолжить чтение",
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bento Quick-Start Pair (concise labels so titles never truncate)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BentoQuickCard(
                            title = "Рассказ дня",
                            subtitle = "${storiesList.size} историй",
                            icon = Icons.Rounded.Bolt,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            onAccentColor = MaterialTheme.colorScheme.onSecondary,
                            shape = LeafCardShape(flipHorizontal = false),
                            onClick = {
                                val pick = storiesList.filter { it.id !in downloadedIds }.randomOrNull()
                                    ?: storiesList.firstOrNull()
                                if (pick != null) {
                                    if (pick.id in downloadedIds) onOpenDownloadedBook(pick.id)
                                    else onBookClicked(pick)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bento_quick_story")
                        )
                        BentoQuickCard(
                            title = "Наука и речь",
                            subtitle = "${scienceList.size} книг",
                            icon = Icons.Rounded.Science,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onAccentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = LeafCardShape(flipHorizontal = true),
                            onClick = { onCategorySelected(BookCategory.SCIENCE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bento_science_books")
                        )
                    }
                }
            }

            // Search Field
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            "Поиск по Викитеке и Gutenberg…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Поиск") },
                    trailingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = onClearSearch) {
                                Icon(Icons.Rounded.Close, contentDescription = "Очистить поиск")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_search_input")
                )
            }

            // Online Search Results
            item {
                AnimatedVisibility(
                    visible = searchQuery.trim().length >= 2,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
                    exit = fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Public, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text("Результаты из интернета", style = MaterialTheme.typography.titleLarge)
                        }
                        if (searchError != null && !isSearching) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = shapes.card,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = searchError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            onlineResults.forEach { result ->
                                CatalogBookRowCard(
                                    book = result,
                                    isDownloaded = result.id in downloadedIds,
                                    isFavorite = result.id in favoriteBookIds,
                                    resolvedCoverUrl = resolvedCoverUrls[result.id],
                                    onToggleFavorite = { onToggleFavoriteBook(result.id) },
                                    onClick = {
                                        if (result.id in downloadedIds) onOpenDownloadedBook(result.id)
                                        else onBookClicked(result)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Single Unified Category + Filters Bar (replaces 3 stacked filter rows!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            val hasSheetFilters = sheetFilterCount > 0
                            val bg by animateColorAsState(
                                targetValue = if (hasSheetFilters) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                label = "filterPillBg"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (hasSheetFilters) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface,
                                label = "filterPillFg"
                            )
                            Surface(
                                color = bg,
                                contentColor = fg,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { filterSheetOpen = true }
                                    .testTag("open_filters_sheet_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(17.dp))
                                    Text(
                                        text = if (hasSheetFilters) "Фильтры ($sheetFilterCount)" else "Фильтры",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        items(BookCategory.entries) { category ->
                            val selected = selectedCategory == category
                            val corner by animateDpAsState(
                                targetValue = if (selected) 24.dp else 10.dp,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                                label = "chipCorner_${category.name}"
                            )
                            val container by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "chipBg_${category.name}"
                            )
                            val contentColor by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "chipFg_${category.name}"
                            )
                            Surface(
                                color = container,
                                contentColor = contentColor,
                                shape = RoundedCornerShape(corner),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(corner))
                                    .clickable { onCategorySelected(category) }
                                    .testTag("category_${category.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Rounded.Check else categoryIcon(category),
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(category.shortTitle, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                        }
                    }

                    // Active secondary filter summary bar (only shown when filters from sheet are set)
                    if (sheetFilterCount > 0 || selectedCategory != BookCategory.ALL) {
                        val activeParts = buildList {
                            if (selectedCategory != BookCategory.ALL) add(selectedCategory.shortTitle)
                            selectedAuthor?.let { add(it.substringAfterLast(" ")) }
                            if (lengthFilter != BookLengthFilter.ALL) add(lengthFilter.label)
                            if (onlyFavorites) add("Избранное")
                            if (sortMode != BookSortMode.DEFAULT) add(sortMode.label)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Выбрано: ${activeParts.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onResetFilters) {
                                Text("Сбросить")
                            }
                        }
                    }
                }
            }

            // Curated Diverse Non-Overlapping Horizontal Shelves
            if (!hasActiveFilters && searchQuery.isBlank()) {
                item {
                    HorizontalBookShelfSection(
                        title = "Золотая полка",
                        books = featuredBooks,
                        downloadedIds = downloadedIds,
                        favoriteIds = favoriteBookIds,
                        resolvedCoverUrls = resolvedCoverUrls,
                        darkWood = isDark,
                        onBookClick = { book ->
                            if (book.id in downloadedIds) onOpenDownloadedBook(book.id)
                            else onBookClicked(book)
                        }
                    )
                }

                item {
                    HorizontalBookShelfSection(
                        title = "Великие романы и эпопеи",
                        actionLabel = "Все (${greatNovelsList.size})",
                        books = greatNovelsList.filter { it.id !in featuredIds }.take(12),
                        downloadedIds = downloadedIds,
                        favoriteIds = favoriteBookIds,
                        resolvedCoverUrls = resolvedCoverUrls,
                        darkWood = isDark,
                        onActionClick = { onCategorySelected(BookCategory.BIG_NOVELS) },
                        onBookClick = { book ->
                            if (book.id in downloadedIds) onOpenDownloadedBook(book.id)
                            else onBookClicked(book)
                        }
                    )
                }

                item {
                    HorizontalBookShelfSection(
                        title = "Мировая классика",
                        actionLabel = "Все (${worldList.size})",
                        books = worldList.filter { it.id !in featuredIds }.take(12),
                        downloadedIds = downloadedIds,
                        favoriteIds = favoriteBookIds,
                        resolvedCoverUrls = resolvedCoverUrls,
                        darkWood = isDark,
                        onActionClick = { onCategorySelected(BookCategory.WORLD) },
                        onBookClick = { book ->
                            if (book.id in downloadedIds) onOpenDownloadedBook(book.id)
                            else onBookClicked(book)
                        }
                    )
                }

                item {
                    HorizontalBookShelfSection(
                        title = "Наука, психология и речь",
                        actionLabel = "Все (${scienceList.size})",
                        books = scienceList.filter { it.id !in featuredIds }.take(12),
                        downloadedIds = downloadedIds,
                        favoriteIds = favoriteBookIds,
                        resolvedCoverUrls = resolvedCoverUrls,
                        darkWood = isDark,
                        onActionClick = { onCategorySelected(BookCategory.SCIENCE) },
                        onBookClick = { book ->
                            if (book.id in downloadedIds) onOpenDownloadedBook(book.id)
                            else onBookClicked(book)
                        }
                    )
                }

                item {
                    HorizontalBookShelfSection(
                        title = "Рассказы на вечер",
                        actionLabel = "Все (${storiesList.size})",
                        books = storiesList.filter { it.id !in featuredIds }.take(12),
                        downloadedIds = downloadedIds,
                        favoriteIds = favoriteBookIds,
                        resolvedCoverUrls = resolvedCoverUrls,
                        darkWood = isDark,
                        onActionClick = { onCategorySelected(BookCategory.STORIES) },
                        onBookClick = { book ->
                            if (book.id in downloadedIds) onOpenDownloadedBook(book.id)
                            else onBookClicked(book)
                        }
                    )
                }

                item {
                    HorizontalBookShelfSection(
                        title = "Юмор и живые диалоги",
                        actionLabel = "Все (${humorAndDialoguesList.size})",
                        books = humorAndDialoguesList.filter { it.id !in featuredIds }.take(12),
                        downloadedIds = downloadedIds,
                        favoriteIds = favoriteBookIds,
                        resolvedCoverUrls = resolvedCoverUrls,
                        darkWood = isDark,
                        onActionClick = { onCategorySelected(BookCategory.HUMOR) },
                        onBookClick = { book ->
                            if (book.id in downloadedIds) onOpenDownloadedBook(book.id)
                            else onBookClicked(book)
                        }
                    )
                }
            }

            // Full Filtered List Header
            item {
                val heading = when {
                    onlyFavorites -> "Избранное · ${filteredCurated.size}"
                    selectedAuthor != null -> "${selectedAuthor} · ${filteredCurated.size}"
                    selectedCategory != BookCategory.ALL -> "${selectedCategory.title} · ${filteredCurated.size}"
                    else -> "Вся библиотека · ${filteredCurated.size}"
                }
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (filteredCurated.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = shapes.card,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("По выбранным фильтрам книг нет", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onResetFilters) {
                                Text("Показать все книги")
                            }
                        }
                    }
                }
            } else if (isTablet) {
                val shelfRows = filteredCurated.chunked(shelfColumns)
                items(shelfRows, key = { row -> row.joinToString("_") { it.id } }) { rowBooks ->
                    val shelfItems = rowBooks.map { b ->
                        ShelfBookItem(
                            id = b.id,
                            title = b.title,
                            author = b.author,
                            coverVariant = b.coverVariant,
                            isDownloaded = b.id in downloadedIds,
                            subtitle = "${b.author.substringAfterLast(" ")} · ${b.readingTimeLabel}",
                            coverImageUrl = b.coverImageUrl ?: resolvedCoverUrls[b.id],
                            editionStyle = b.editionStyle
                        )
                    }
                    ClassicWoodenShelfRow(
                        items = shelfItems,
                        columns = shelfColumns,
                        darkWood = isDark,
                        onItemClick = { item ->
                            val book = rowBooks.firstOrNull { it.id == item.id } ?: return@ClassicWoodenShelfRow
                            if (book.id in downloadedIds) onOpenDownloadedBook(book.id)
                            else onBookClicked(book)
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            } else {
                items(filteredCurated, key = { it.id }) { book ->
                    CatalogBookRowCard(
                        book = book,
                        isDownloaded = book.id in downloadedIds,
                        isFavorite = book.id in favoriteBookIds,
                        resolvedCoverUrl = resolvedCoverUrls[book.id],
                        onToggleFavorite = { onToggleFavoriteBook(book.id) },
                        onClick = {
                            if (book.id in downloadedIds) onOpenDownloadedBook(book.id)
                            else onBookClicked(book)
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        val fabCorner by animateDpAsState(
            targetValue = if (fabExpanded) 20.dp else 16.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "fabCorner"
        )
        ExtendedFloatingActionButton(
            onClick = {
                if (latestDownloaded != null) {
                    onOpenDownloadedBook(latestDownloaded.id)
                } else {
                    val pool = storiesList.ifEmpty { curatedBooks }
                    val pick = pool.randomOrNull()
                    if (pick != null) onBookClicked(pick)
                }
            },
            expanded = fabExpanded,
            shape = RoundedCornerShape(fabCorner),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
            icon = {
                Icon(
                    imageVector = if (latestDownloaded != null) Icons.Rounded.PlayArrow else Icons.Rounded.Shuffle,
                    contentDescription = if (latestDownloaded != null) "Продолжить чтение" else "Случайный рассказ"
                )
            },
            text = { Text(if (latestDownloaded != null) "Продолжить" else "Случайный", maxLines = 1) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("discover_quick_fab")
        )
    }

    if (filterSheetOpen) {
        ModalBottomSheet(onDismissRequest = { filterSheetOpen = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Фильтры библиотеки", style = MaterialTheme.typography.titleLarge)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (onlyFavorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Только избранное", style = MaterialTheme.typography.titleSmall)
                    }
                    Switch(checked = onlyFavorites, onCheckedChange = { onToggleOnlyFavorites() })
                }

                HorizontalDivider()

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Объём чтения", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BookLengthFilter.entries.forEach { lf ->
                            FilterChip(
                                selected = lengthFilter == lf,
                                onClick = { onLengthFilterSelected(lf) },
                                label = { Text(lf.label) },
                                leadingIcon = if (lengthFilter == lf) {
                                    { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                                } else {
                                    { Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(16.dp)) }
                                }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Сортировка", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BookSortMode.entries.forEach { sm ->
                            FilterChip(
                                selected = sortMode == sm,
                                onClick = { onSortModeSelected(sm) },
                                label = { Text(sm.label) },
                                leadingIcon = if (sortMode == sm) {
                                    { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Автор", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedAuthor == null,
                            onClick = { if (selectedAuthor != null) onAuthorSelected(selectedAuthor) },
                            label = { Text("Все авторы") }
                        )
                        topAuthors.forEach { author ->
                            val selected = selectedAuthor == author
                            FilterChip(
                                selected = selected,
                                onClick = { onAuthorSelected(author) },
                                label = { Text(author.substringAfterLast(" ")) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (hasActiveFilters) {
                        OutlinedButton(
                            onClick = {
                                onResetFilters()
                                filterSheetOpen = false
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Сбросить")
                        }
                    }
                    Button(
                        onClick = { filterSheetOpen = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Показать (${filteredCurated.size})")
                    }
                }
            }
        }
    }
}

@Composable
private fun MorphingCircleAction(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 12.dp else 26.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "actionMorph"
    )
    Surface(color = containerColor, shape = RoundedCornerShape(corner), modifier = modifier) {
        IconButton(onClick = onClick, interactionSource = interactionSource) {
            Icon(imageVector = icon, contentDescription = contentDescription, tint = contentColor)
        }
    }
}

@Composable
private fun BentoQuickCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    accentColor: Color,
    onAccentColor: Color,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "bentoScale"
    )

    Surface(
        color = containerColor,
        shape = shape,
        tonalElevation = 1.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = accentColor,
                shape = ScallopedBadgeShape(lobes = 8, depthFraction = 0.085f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = onAccentColor, modifier = Modifier.size(19.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = contentColor.copy(alpha = 0.8f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun HorizontalBookShelfSection(
    title: String,
    books: List<CatalogBook>,
    downloadedIds: Set<String>,
    favoriteIds: Set<String>,
    resolvedCoverUrls: Map<String, String>,
    darkWood: Boolean,
    onBookClick: (CatalogBook) -> Unit,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val shapes = LocalExpressiveShapes.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            if (actionLabel != null && onActionClick != null) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(shapes.badge)
                        .clickable(onClick = onActionClick)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            // Warm wooden bookshelf ledge running underneath the standing volumes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 186.dp)
            ) {
                com.example.ui.components.WoodenShelfBeam(darkWood = darkWood)
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                items(books, key = { it.id }) { book ->
                    FeaturedHardcoverBookCard(
                        book = book,
                        isDownloaded = book.id in downloadedIds,
                        isFavorite = book.id in favoriteIds,
                        resolvedCoverUrl = resolvedCoverUrls[book.id],
                        onClick = { onBookClick(book) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedHardcoverBookCard(
    book: CatalogBook,
    isDownloaded: Boolean,
    isFavorite: Boolean,
    resolvedCoverUrl: String? = null,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick)
            .testTag("featured_book_${book.id}"),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        Box {
            BookCoverArt(
                title = book.title,
                author = book.author,
                variant = book.coverVariant,
                showTypography = true,
                coverImageUrl = book.coverImageUrl ?: resolvedCoverUrl,
                editionStyle = book.editionStyle,
                modifier = Modifier
                    .width(136.dp)
                    .height(194.dp)
            )
            if (isDownloaded) {
                Surface(
                    color = MaterialTheme.colorScheme.secondary,
                    shape = ScallopedBadgeShape(lobes = 8, depthFraction = 0.08f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, "Скачано", tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.padding(5.dp).size(16.dp))
                }
            } else if (isFavorite) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = ScallopedBadgeShape(lobes = 8, depthFraction = 0.08f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Icon(Icons.Rounded.Favorite, "Избранное", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(5.dp).size(15.dp))
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(book.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${book.author.substringAfterLast(" ")} · ${book.readingTimeLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun CatalogBookRowCard(
    book: CatalogBook,
    isDownloaded: Boolean,
    isFavorite: Boolean = false,
    resolvedCoverUrl: String? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shapes = LocalExpressiveShapes.current
    ElevatedCard(
        onClick = onClick,
        shape = shapes.card,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("catalog_book_${book.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCoverArt(
                title = book.title,
                author = book.author,
                variant = book.coverVariant,
                coverImageUrl = book.coverImageUrl ?: resolvedCoverUrl,
                editionStyle = book.editionStyle,
                modifier = Modifier
                    .width(66.dp)
                    .height(94.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                        Text(
                            text = book.category.shortTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "~${book.estimatedPages} с. · ${book.readingTimeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    if (isDownloaded) {
                        Icon(Icons.Rounded.CheckCircle, "На полке", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    }
                }
                Text(book.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${book.author} · ${book.yearLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                Text(book.speechBenefit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (onToggleFavorite != null) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun categoryIcon(category: BookCategory): ImageVector = when (category) {
    BookCategory.ALL -> Icons.AutoMirrored.Rounded.MenuBook
    BookCategory.STORIES -> Icons.AutoMirrored.Rounded.ShortText
    BookCategory.DIALOGUES -> Icons.Rounded.Forum
    BookCategory.NOVELLAS -> Icons.Rounded.AutoStories
    BookCategory.BIG_NOVELS -> Icons.AutoMirrored.Rounded.MenuBook
    BookCategory.HUMOR -> Icons.Rounded.SentimentSatisfiedAlt
    BookCategory.PHILOSOPHY -> Icons.Rounded.Spa
    BookCategory.SCIENCE -> Icons.Rounded.Science
    BookCategory.WORLD -> Icons.Rounded.Public
}

private fun interleaveByAuthor(books: List<CatalogBook>): List<CatalogBook> {
    if (books.size <= 2) return books
    val queues = books.groupBy { it.author }.values.map { it.toMutableList() }.toMutableList()
    val result = ArrayList<CatalogBook>(books.size)
    while (queues.isNotEmpty()) {
        val it = queues.iterator()
        while (it.hasNext()) {
            val q = it.next()
            result.add(q.removeAt(0))
            if (q.isEmpty()) it.remove()
        }
    }
    return result
}
