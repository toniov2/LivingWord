package com.example.ui.screens

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookEntity
import com.example.data.local.BookSource
import com.example.data.local.BookmarkEntity
import com.example.data.local.ReadingSessionEntity
import com.example.ui.components.BookCoverArt
import com.example.ui.components.ClassicWoodenShelfRow
import com.example.ui.components.DailyGoalRing
import com.example.ui.components.ShelfBookItem
import com.example.ui.theme.LocalExpressiveShapes
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class ShelfFilter(val label: String) {
    ALL("Все"),
    READING("Читаю"),
    FAVORITES("Избранное"),
    FINISHED("Прочитано")
}

@Composable
fun ShelfScreen(
    books: List<BookEntity>,
    bookmarks: List<BookmarkEntity>,
    sessions: List<ReadingSessionEntity>,
    dailyGoalMinutes: Int,
    themeMode: ThemeMode,
    onOpenBook: (bookId: String, chapterIndex: Int?, paragraphIndex: Int?) -> Unit,
    onToggleBookFavorite: (bookId: String, nextFavorite: Boolean) -> Unit,
    onDeleteBook: (String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onBrowseLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shapes = LocalExpressiveShapes.current
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var shelfFilter by remember { mutableStateOf(ShelfFilter.ALL) }
    var quoteSearch by remember { mutableStateOf("") }
    var pendingDeleteBook by remember { mutableStateOf<BookEntity?>(null) }

    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayKey = remember { fmt.format(Date()) }
    val minutesToday = remember(sessions, todayKey) {
        ((sessions.firstOrNull { it.dateKey == todayKey }?.secondsRead ?: 0L) / 60L).toInt()
    }
    val totalMinutes = remember(sessions) {
        (sessions.sumOf { it.secondsRead } / 60L).toInt()
    }
    val streakDays = remember(sessions) {
        val map = sessions.associate { it.dateKey to it.secondsRead }
        val cal = Calendar.getInstance()
        var count = 0
        for (i in 0..29) {
            val k = fmt.format(cal.time)
            if ((map[k] ?: 0L) >= 60L) {
                count++
            } else if (i > 0) {
                break
            }
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        count
    }
    val weekBars = remember(sessions) {
        val map = sessions.associate { it.dateKey to (it.secondsRead / 60L).toInt() }
        val dayLabelFmt = SimpleDateFormat("EE", Locale.forLanguageTag("ru"))
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
        (0..6).map {
            val key = fmt.format(cal.time)
            val label = dayLabelFmt.format(cal.time).replace(".", "").take(2)
            val mins = map[key] ?: 0
            cal.add(Calendar.DAY_OF_YEAR, 1)
            label to mins
        }
    }

    val filteredBooks = remember(books, shelfFilter) {
        when (shelfFilter) {
            ShelfFilter.ALL -> books
            ShelfFilter.READING -> books.filter { !it.isFinished }
            ShelfFilter.FAVORITES -> books.filter { it.isFavorite }
            ShelfFilter.FINISHED -> books.filter { it.isFinished }
        }
    }
    val filteredBookmarks = remember(bookmarks, quoteSearch) {
        val q = quoteSearch.trim()
        if (q.isEmpty()) bookmarks
        else bookmarks.filter {
            it.quoteText.contains(q, ignoreCase = true) || it.bookTitle.contains(q, ignoreCase = true)
        }
    }

    val goalProgress = (minutesToday.toFloat() / dailyGoalMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val continueBook = books.firstOrNull { it.downloadedChapters > 0 && !it.isFinished } ?: books.firstOrNull { it.downloadedChapters > 0 }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 600.dp
        val shelfColumns = when {
            maxWidth >= 960.dp -> 5
            maxWidth >= 760.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isTablet) 24.dp else 16.dp,
                end = if (isTablet) 24.dp else 16.dp,
                top = 12.dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Моя полка", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text("Книги без интернета, статистика и цитаты", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (streakDays > 0) {
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = shapes.badge) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                Text("$streakDays дн.", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            }
                        }
                    }
                }
            }

            // Daily reading progress + 7-day chart card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
                    shape = shapes.cardHero,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            DailyGoalRing(
                                progress = goalProgress,
                                minutesToday = minutesToday,
                                goalMinutes = dailyGoalMinutes,
                                size = 84.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (minutesToday >= dailyGoalMinutes) "Цель дня выполнена!" else "Ритм чтения сегодня",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Всего: $totalMinutes мин · Книг: ${books.size} · Прочитано: ${books.count { it.isFinished }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "Закладок с цитатами: ${bookmarks.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                        WeeklyReadingBarChart(
                            bars = weekBars,
                            goalMinutes = dailyGoalMinutes
                        )
                    }
                }
            }

            // Continue reading hero card
            if (continueBook != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = shapes.card,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.card)
                            .clickable { onOpenBook(continueBook.id, null, null) }
                            .testTag("continue_reading_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val continueCatalog = com.example.data.catalog.ClassicCatalog.findById(continueBook.id)
                            BookCoverArt(
                                title = continueBook.title,
                                author = continueBook.author,
                                variant = continueBook.coverVariant,
                                coverImageUrl = continueBook.coverImageUrl ?: continueCatalog?.coverImageUrl,
                                editionStyle = continueCatalog?.editionStyle ?: com.example.data.catalog.EditionStyle.CLASSIC,
                                modifier = Modifier
                                    .width(74.dp)
                                    .height(104.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Продолжить чтение", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(continueBook.title, fontFamily = LoraFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Глава ${continueBook.currentChapterIndex + 1} из ${continueBook.downloadedChapters.coerceAtLeast(1)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val chProgress = ((continueBook.currentChapterIndex + 1).toFloat() / continueBook.downloadedChapters.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                                LinearProgressIndicator(progress = { chProgress }, modifier = Modifier.fillMaxWidth())
                            }
                            Surface(color = MaterialTheme.colorScheme.primary, shape = shapes.badge, modifier = Modifier.size(48.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.PlayArrow, "Открыть книгу", tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                    }
                }
            }

            if (books.isEmpty()) {
                item {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = shapes.card, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.LibraryBooks, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                            Text("Ваша полка пока пуста", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Скачайте рассказ, пьесу или большой роман из библиотеки — книги сохранятся для чтения без интернета.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onBrowseLibrary, shape = shapes.button, modifier = Modifier.testTag("empty_shelf_browse_button")) {
                                Text("Выбрать первую книгу")
                            }
                        }
                    }
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Мои книги (${filteredBooks.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ShelfFilter.entries) { f ->
                                FilterChip(
                                    selected = shelfFilter == f,
                                    onClick = { shelfFilter = f },
                                    label = { Text(f.label) }
                                )
                            }
                        }
                    }
                }

                if (filteredBooks.isEmpty()) {
                    item {
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = shapes.card, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "В разделе «${shelfFilter.label}» пока нет книг.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else if (isTablet) {
                    val shelfRows = filteredBooks.chunked(shelfColumns)
                    items(shelfRows, key = { row -> "shelf_${row.joinToString("_") { it.id }}" }) { rowBooks ->
                        val shelfItems = rowBooks.map { b ->
                            val cat = com.example.data.catalog.ClassicCatalog.findById(b.id)
                            ShelfBookItem(
                                id = b.id,
                                title = b.title,
                                author = b.author,
                                coverVariant = b.coverVariant,
                                isDownloaded = true,
                                subtitle = if (b.isFinished) "Прочитано" else "Гл. ${b.currentChapterIndex + 1}/${b.downloadedChapters.coerceAtLeast(1)}",
                                coverImageUrl = b.coverImageUrl ?: cat?.coverImageUrl,
                                editionStyle = cat?.editionStyle ?: com.example.data.catalog.EditionStyle.CLASSIC
                            )
                        }
                        ClassicWoodenShelfRow(
                            items = shelfItems,
                            columns = shelfColumns,
                            darkWood = isDark,
                            onItemClick = { item ->
                                val target = rowBooks.firstOrNull { it.id == item.id } ?: return@ClassicWoodenShelfRow
                                if (target.downloadedChapters > 0) onOpenBook(target.id, null, null)
                            }
                        )
                    }
                } else {
                    items(filteredBooks, key = { it.id }) { book ->
                        val srcLabel = runCatching { BookSource.valueOf(book.source).displayLabel }.getOrDefault("Книга")
                        val progress = ((book.currentChapterIndex + 1).toFloat() / book.downloadedChapters.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        val bookCat = com.example.data.catalog.ClassicCatalog.findById(book.id)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = shapes.card,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shapes.card)
                                .clickable { if (book.downloadedChapters > 0) onOpenBook(book.id, null, null) }
                                .testTag("shelf_book_${book.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BookCoverArt(
                                    title = book.title,
                                    author = book.author,
                                    variant = book.coverVariant,
                                    coverImageUrl = book.coverImageUrl ?: bookCat?.coverImageUrl,
                                    editionStyle = bookCat?.editionStyle ?: com.example.data.catalog.EditionStyle.CLASSIC,
                                    modifier = Modifier.width(60.dp).height(84.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(book.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${book.author} · $srcLabel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    LinearProgressIndicator(progress = { if (book.isFinished) 1f else progress }, modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (book.isFinished) {
                                            Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                                            Text("Прочитано", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        } else {
                                            Text("Гл. ${book.currentChapterIndex + 1}/${book.downloadedChapters.coerceAtLeast(1)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (book.rating > 0) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Star, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(13.dp))
                                                Text("${book.rating}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                            }
                                        }
                                    }
                                }
                                Column {
                                    IconButton(onClick = { onToggleBookFavorite(book.id, !book.isFavorite) }) {
                                        Icon(
                                            imageVector = if (book.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Избранное",
                                            tint = if (book.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { pendingDeleteBook = book }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Удалить ${book.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bookmarks section with search + copy/share
            if (bookmarks.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Сохранённые цитаты (${filteredBookmarks.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        if (bookmarks.size >= 3) {
                            OutlinedTextField(
                                value = quoteSearch,
                                onValueChange = { quoteSearch = it },
                                placeholder = { Text("Найти цитату или книгу…") },
                                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                                trailingIcon = if (quoteSearch.isNotEmpty()) {
                                    { IconButton(onClick = { quoteSearch = "" }) { Icon(Icons.Rounded.Close, "Очистить") } }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                items(filteredBookmarks, key = { it.id }) { bm ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = shapes.card,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.card)
                            .clickable { onOpenBook(bm.bookId, bm.chapterIndex, bm.paragraphIndex) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "«${bm.quoteText}»",
                                fontFamily = LoraFontFamily,
                                fontStyle = FontStyle.Italic,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${bm.bookTitle} · ${bm.chapterTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(onClick = {
                                        scope.launch {
                                            clipboard.setClipEntry(
                                                ClipEntry(
                                                    ClipData.newPlainText("quote", "«${bm.quoteText}» — ${bm.bookTitle}")
                                                )
                                            )
                                        }
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, "Копировать", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "«${bm.quoteText}»\n— ${bm.bookTitle} (${bm.chapterTitle})")
                                        }
                                        context.startActivity(Intent.createChooser(send, "Поделиться цитатой"))
                                    }) {
                                        Icon(Icons.Rounded.Share, "Поделиться", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Удалить закладку", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteBook?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBook = null },
            title = { Text("Удалить книгу?") },
            text = { Text("«${target.title}» и её локальные главы будут удалены с устройства. При желании книгу можно скачать снова.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteBook(target.id)
                        pendingDeleteBook = null
                    }
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBook = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun WeeklyReadingBarChart(
    bars: List<Pair<String, Int>>,
    goalMinutes: Int
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val metGoalColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
    val labelColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    val maxVal = maxOf(goalMinutes, bars.maxOfOrNull { it.second } ?: 10, 10)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Активность за 7 дней", style = MaterialTheme.typography.labelSmall, color = labelColor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEach { (dayLabel, mins) ->
                val frac = (mins.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Canvas(modifier = Modifier.width(18.dp).height(44.dp)) {
                        drawRoundRect(
                            color = trackColor,
                            size = size,
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        val barH = (size.height * frac).coerceAtLeast(if (mins > 0) 6.dp.toPx() else 0f)
                        if (barH > 0f) {
                            drawRoundRect(
                                color = if (mins >= goalMinutes) metGoalColor else activeColor,
                                topLeft = Offset(0f, size.height - barH),
                                size = Size(size.width, barH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                    Text(dayLabel, fontSize = 10.sp, color = labelColor)
                }
            }
        }
    }
}
