package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.ReaderPageMode
import com.example.data.prefs.UserPreferences
import com.example.ui.components.BookCoverArt
import com.example.ui.components.ExpressiveFilterPill
import com.example.ui.theme.AppPalette
import com.example.ui.theme.ExpressiveShapeStyle
import com.example.ui.theme.LocalExpressiveShapes
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.ReaderBackground
import com.example.ui.theme.ReaderFontFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.expressiveShapesFor
import kotlin.math.roundToInt

@Composable
fun StyleStudioScreen(
    preferences: UserPreferences,
    downloadedBookCount: Int = 0,
    totalMinutesRead: Int = 0,
    vocabWordCount: Int = 0,
    onPaletteChange: (AppPalette) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onShapeStyleChange: (ExpressiveShapeStyle) -> Unit,
    onDynamicColorsChange: (Boolean) -> Unit,
    onReaderBackgroundChange: (ReaderBackground) -> Unit,
    onReaderFontChange: (ReaderFontFamily) -> Unit,
    onReaderFontSizeChange: (Float) -> Unit,
    onReaderLineHeightChange: (Float) -> Unit = {},
    onReaderParagraphSpacingChange: (Float) -> Unit = {},
    onReaderJustifyChange: (Boolean) -> Unit = {},
    onReaderDimAlphaChange: (Float) -> Unit = {},
    onReaderPageModeChange: (ReaderPageMode) -> Unit,
    onTtsRateChange: (Float) -> Unit,
    onTtsPitchChange: (Float) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onTestVoice: () -> Unit,
    onReplayOnboarding: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val shapes = LocalExpressiveShapes.current
    val isAppDark = when (preferences.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val previewBg = preferences.readerBackground.resolve(isAppDark)
    val previewFont: FontFamily = preferences.readerFont.asFontFamily()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Настройки и оформление",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Тёмный режим, палитры Material 3, книги и голос",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Quick Summary Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioStatPill(
                    icon = Icons.Rounded.AutoStories,
                    value = "$downloadedBookCount",
                    label = "на полке",
                    modifier = Modifier.weight(1f)
                )
                StudioStatPill(
                    icon = Icons.Rounded.Timer,
                    value = "$totalMinutesRead",
                    label = "мин. чтения",
                    modifier = Modifier.weight(1f)
                )
                StudioStatPill(
                    icon = Icons.Rounded.Translate,
                    value = "$vocabWordCount",
                    label = "в словаре",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Live Material 3 Preview with real hardcover book
        item {
            ElevatedCard(
                shape = shapes.cardHero,
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val previewBook = com.example.data.catalog.ClassicCatalog.findById("ws_chekhov_cherry_orchard")
                    BookCoverArt(
                        title = "Вишнёвый сад",
                        author = "А. Чехов",
                        variant = "terracotta",
                        coverImageUrl = previewBook?.coverImageUrl,
                        editionStyle = com.example.data.catalog.EditionStyle.THEATRE,
                        modifier = Modifier
                            .width(66.dp)
                            .height(94.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = shapes.badge
                        ) {
                            Text(
                                text = "${preferences.palette.title} · ${preferences.themeMode.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "Ваш стиль чтения",
                            fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Шрифт ${preferences.readerFontSizeSp.roundToInt()} sp · страница: ${preferences.readerBackground.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Theme Mode (Day / Night / System)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Тема приложения",
                    style = MaterialTheme.typography.titleMedium
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = ThemeMode.entries
                    modes.forEachIndexed { index, mode ->
                        val icon = when (mode) {
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                            ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                        }
                        SegmentedButton(
                            selected = preferences.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                        ) {
                            Text(mode.title, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Color Palettes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Цветовая палитра",
                    style = MaterialTheme.typography.titleMedium
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(AppPalette.entries) { palette ->
                        val selected = !preferences.useDynamicColors && preferences.palette == palette
                        ElevatedCard(
                            onClick = {
                                onDynamicColorsChange(false)
                                onPaletteChange(palette)
                            },
                            shape = shapes.card,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier
                                .width(138.dp)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = shapes.card
                                )
                                .testTag("palette_${palette.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        palette.previewPrimary,
                                        palette.previewSecondary,
                                        palette.previewTertiary
                                    ).forEach { swatch ->
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(swatch),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected && swatch == palette.previewPrimary) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Column {
                                    Text(text = palette.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = palette.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = shapes.card,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Цвета системы (Material You)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Подстраивает интерфейс под ваши обои",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.useDynamicColors,
                                onCheckedChange = onDynamicColorsChange
                            )
                        }
                    }
                }
            }
        }

        // Clean Book & Card Shapes Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Форма книг и карточек",
                    style = MaterialTheme.typography.titleMedium
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressiveShapeStyle.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { style ->
                                val selected = preferences.shapeStyle == style
                                val previewShapes = expressiveShapesFor(style)
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = previewShapes.card,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(previewShapes.card)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = previewShapes.card
                                        )
                                        .clickable { onShapeStyleChange(style) }
                                        .testTag("shape_${style.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(26.dp)
                                                .height(36.dp)
                                                .clip(previewShapes.cover)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Text(text = style.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = style.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Book Reader Preferences
        item {
            ElevatedCard(
                shape = shapes.card,
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Настройки читалки", style = MaterialTheme.typography.titleMedium)

                    Text("Фон страницы", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReaderBackground.entries.forEach { bg ->
                            val selected = preferences.readerBackground == bg
                            Surface(
                                color = if (bg == ReaderBackground.AUTO) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else bg.surface,
                                shape = shapes.chip,
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(shapes.chip)
                                    .clickable { onReaderBackgroundChange(bg) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = bg.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (bg == ReaderBackground.AUTO) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else bg.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Live Mini Reader Preview Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.card)
                            .background(previewBg.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shapes.card)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy((preferences.readerParagraphSpacing * 18).dp)
                        ) {
                            val align = if (preferences.readerJustify) TextAlign.Justify else TextAlign.Start
                            val lineHeightSp = (preferences.readerFontSizeSp * preferences.readerLineHeightMultiplier).sp
                            Text(
                                text = "В каждом человеке должно быть всё прекрасно: и лицо, и одежда, и душа, и мысли.",
                                fontFamily = previewFont,
                                fontSize = preferences.readerFontSizeSp.coerceAtMost(21f).sp,
                                lineHeight = lineHeightSp,
                                textAlign = align,
                                color = previewBg.onSurface
                            )
                            Text(
                                text = "— А. П. Чехов, «Дядя Ваня»",
                                fontFamily = previewFont,
                                fontSize = 12.sp,
                                color = previewBg.onSurface.copy(alpha = 0.65f)
                            )
                        }
                        if (preferences.readerDimAlpha > 0f) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Color.Black.copy(alpha = preferences.readerDimAlpha))
                            )
                        }
                    }

                    Text("Шрифт книги", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReaderFontFamily.entries.forEach { font ->
                            ExpressiveFilterPill(
                                label = font.title,
                                selected = preferences.readerFont == font,
                                onClick = { onReaderFontChange(font) }
                            )
                        }
                    }

                    Text("Выравнивание текста", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = preferences.readerJustify,
                            onClick = { onReaderJustifyChange(true) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            icon = { Icon(Icons.Rounded.FormatAlignJustify, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        ) {
                            Text("По ширине")
                        }
                        SegmentedButton(
                            selected = !preferences.readerJustify,
                            onClick = { onReaderJustifyChange(false) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            icon = { Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        ) {
                            Text("По левому")
                        }
                    }

                    Text("Режим страниц (планшеты)", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReaderPageMode.entries.forEach { mode ->
                            ExpressiveFilterPill(
                                label = mode.shortTitle,
                                selected = preferences.readerPageMode == mode,
                                onClick = { onReaderPageModeChange(mode) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Размер шрифта", style = MaterialTheme.typography.titleSmall)
                        Text("${preferences.readerFontSizeSp.roundToInt()} sp", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = preferences.readerFontSizeSp,
                        onValueChange = onReaderFontSizeChange,
                        valueRange = 14f..26f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Межстрочный интервал", style = MaterialTheme.typography.titleSmall)
                        Text(String.format("%.2f×", preferences.readerLineHeightMultiplier), color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = preferences.readerLineHeightMultiplier,
                        onValueChange = onReaderLineHeightChange,
                        valueRange = 1.25f..2.0f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Отступ между абзацами", style = MaterialTheme.typography.titleSmall)
                        Text("${(preferences.readerParagraphSpacing * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = preferences.readerParagraphSpacing,
                        onValueChange = onReaderParagraphSpacingChange,
                        valueRange = 0.18f..0.9f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ночное приглушение экрана", style = MaterialTheme.typography.titleSmall)
                        Text("${(preferences.readerDimAlpha * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = preferences.readerDimAlpha,
                        onValueChange = onReaderDimAlphaChange,
                        valueRange = 0f..0.55f
                    )

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Дневная цель чтения", style = MaterialTheme.typography.titleSmall)
                        Text("${preferences.dailyGoalMinutes} мин", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = preferences.dailyGoalMinutes.toFloat(),
                        onValueChange = { onDailyGoalChange(it.roundToInt()) },
                        valueRange = 5f..90f,
                        steps = 16
                    )
                }
            }
        }

        // TTS Voice Tuning Card
        item {
            ElevatedCard(
                shape = shapes.card,
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Озвучка текста", style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Скорость речи", style = MaterialTheme.typography.labelLarge)
                        Text(String.format("%.2f×", preferences.ttsRate), color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = preferences.ttsRate,
                        onValueChange = onTtsRateChange,
                        valueRange = 0.5f..1.75f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Тембр голоса", style = MaterialTheme.typography.labelLarge)
                        Text(String.format("%.2f", preferences.ttsPitch), color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = preferences.ttsPitch,
                        onValueChange = onTtsPitchChange,
                        valueRange = 0.8f..1.25f
                    )

                    FilledTonalButton(
                        onClick = onTestVoice,
                        shape = shapes.button,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Проверить голос")
                    }
                }
            }
        }

        // Replay Welcome Tour
        item {
            FilledTonalButton(
                onClick = onReplayOnboarding,
                shape = shapes.button,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("replay_onboarding_button")
            ) {
                Text("Показать приветственный экран снова")
            }
        }
    }
}

@Composable
private fun StudioStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val shapes = LocalExpressiveShapes.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shapes.card,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
