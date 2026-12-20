package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VocabWordEntity
import com.example.data.practice.BreathingExercise
import com.example.data.practice.SpeechPracticeData
import com.example.data.practice.TongueTwister
import com.example.ui.components.ExpressiveFilterPill
import com.example.ui.components.ScallopedBadgeShape
import com.example.ui.theme.LocalExpressiveShapes
import com.example.ui.theme.LoraFontFamily
import kotlinx.coroutines.delay

private enum class PracticeMode(val label: String) {
    ACCENTS("Ударения"),
    TWISTERS("Дикция"),
    BREATH("Дыхание"),
    VOCAB("Словарь")
}

@Composable
fun PracticeScreen(
    vocabWords: List<VocabWordEntity>,
    practicedTwisterCount: Int,
    accentBestStreak: Int,
    onSpeakSample: (String, Float) -> Unit,
    onIncrementTwisterCount: () -> Unit,
    onUpdateBestStreak: (Int) -> Unit,
    onAddVocabWord: (word: String, stressed: String, meaning: String) -> Unit,
    onToggleVocabMastered: (VocabWordEntity) -> Unit,
    onDeleteVocabWord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val shapes = LocalExpressiveShapes.current
    var mode by remember { mutableStateOf(PracticeMode.ACCENTS) }
    var showAddWordDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Практика речи",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Ударения, скороговорки, дыхание и личный словарь",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Quick stats banner
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PracticeStatChip(
                    label = "Рекорд ударений",
                    value = "$accentBestStreak",
                    icon = Icons.Rounded.LocalFireDepartment,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                PracticeStatChip(
                    label = "Скороговорок",
                    value = "$practicedTwisterCount",
                    icon = Icons.Rounded.RecordVoiceOver,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
                PracticeStatChip(
                    label = "В словаре",
                    value = "${vocabWords.size}",
                    icon = Icons.Rounded.AutoAwesome,
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                PracticeMode.entries.forEachIndexed { idx, m ->
                    SegmentedButton(
                        selected = mode == m,
                        onClick = { mode = m },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = PracticeMode.entries.size),
                        icon = {},
                        modifier = Modifier.testTag("practice_tab_${m.name.lowercase()}")
                    ) {
                        Text(m.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(140))) },
                label = "practiceModeContent"
            ) { activeMode ->
                when (activeMode) {
                    PracticeMode.ACCENTS -> AccentsQuizSection(
                        bestStreak = accentBestStreak,
                        onSpeak = { word -> onSpeakSample(word, 0.92f) },
                        onBestStreakUpdate = onUpdateBestStreak
                    )
                    PracticeMode.TWISTERS -> TongueTwistersSection(
                        onSpeak = { text, rate -> onSpeakSample(text, rate) },
                        onCompleted = onIncrementTwisterCount
                    )
                    PracticeMode.BREATH -> BreathingTrainerSection()
                    PracticeMode.VOCAB -> VocabDictionarySection(
                        words = vocabWords,
                        onSpeak = { word -> onSpeakSample(word, 0.92f) },
                        onAddClick = { showAddWordDialog = true },
                        onToggleMastered = onToggleVocabMastered,
                        onDelete = onDeleteVocabWord
                    )
                }
            }
        }
    }

    if (showAddWordDialog) {
        AddVocabWordDialog(
            onDismiss = { showAddWordDialog = false },
            onSave = { word, stressed, meaning ->
                onAddVocabWord(word, stressed, meaning)
                showAddWordDialog = false
            }
        )
    }
}

@Composable
private fun PracticeStatChip(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    val shapes = LocalExpressiveShapes.current
    Surface(color = container, shape = shapes.card, modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, null, tint = content, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = content)
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun AccentsQuizSection(
    bestStreak: Int,
    onSpeak: (String) -> Unit,
    onBestStreakUpdate: (Int) -> Unit
) {
    val shapes = LocalExpressiveShapes.current
    val cards = remember { SpeechPracticeData.orthoepyCards }
    var cardIndex by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var shuffledCorrectFirst by remember { mutableStateOf(true) }

    val card = cards[cardIndex % cards.size]
    val options = remember(cardIndex, shuffledCorrectFirst) {
        if (shuffledCorrectFirst) listOf(card.correct, card.wrongOption)
        else listOf(card.wrongOption, card.correct)
    }
    val answered = selectedOption != null
    val isCorrect = selectedOption == card.correct

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ElevatedCard(
            shape = shapes.cardHero,
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = shapes.badge) {
                        Text(
                            text = "Слово ${(cardIndex % cards.size) + 1} из ${cards.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Серия: $streak · Рекорд: $bestStreak",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "Где правильно стоит ударение?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = card.word,
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    options.forEach { option ->
                        val pickedThis = selectedOption == option
                        val bgColor by animateColorAsState(
                            targetValue = when {
                                !answered -> MaterialTheme.colorScheme.surfaceContainerHigh
                                option == card.correct -> MaterialTheme.colorScheme.secondaryContainer
                                pickedThis -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "accentOptionBg"
                        )
                        val fgColor by animateColorAsState(
                            targetValue = when {
                                !answered -> MaterialTheme.colorScheme.onSurface
                                option == card.correct -> MaterialTheme.colorScheme.onSecondaryContainer
                                pickedThis -> MaterialTheme.colorScheme.onErrorContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "accentOptionFg"
                        )
                        Surface(
                            color = bgColor,
                            shape = shapes.card,
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .clip(shapes.card)
                                .clickable(enabled = !answered) {
                                    selectedOption = option
                                    if (option == card.correct) {
                                        val nextStreak = streak + 1
                                        streak = nextStreak
                                        onBestStreakUpdate(nextStreak)
                                    } else {
                                        streak = 0
                                    }
                                    onSpeak(card.word)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = option,
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = fgColor
                                )
                            }
                        }
                    }
                }

                if (answered) {
                    Surface(
                        color = if (isCorrect) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        shape = shapes.card,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isCorrect) "Верно! Правильно: ${card.correct}" else "Почти! Правильно: ${card.correct}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isCorrect) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = card.tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCorrect) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSpeak(card.word) },
                            shape = shapes.button,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Послушать")
                        }
                        Button(
                            onClick = {
                                cardIndex = (cardIndex + 1) % cards.size
                                selectedOption = null
                                shuffledCorrectFirst = (cardIndex % 3 == 0) || (cardIndex % 2 == 1)
                            },
                            shape = shapes.button,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Следующее")
                        }
                    }
                } else {
                    TextButton(onClick = { onSpeak(card.word) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Прослушать слово")
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                cardIndex = (0 until cards.size).random()
                selectedOption = null
                shuffledCorrectFirst = listOf(true, false).random()
            },
            shape = shapes.button,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Случайное слово")
        }
    }
}

@Composable
private fun TongueTwistersSection(
    onSpeak: (String, Float) -> Unit,
    onCompleted: () -> Unit
) {
    val shapes = LocalExpressiveShapes.current
    var levelFilter by remember { mutableIntStateOf(0) } // 0 = all
    var speedRate by remember { mutableStateOf(0.95f) }
    val filtered = remember(levelFilter) {
        if (levelFilter == 0) SpeechPracticeData.tongueTwisters
        else SpeechPracticeData.tongueTwisters.filter { it.level == levelFilter }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ExpressiveFilterPill("Все", levelFilter == 0, { levelFilter = 0 }) }
            item { ExpressiveFilterPill("Лёгкие", levelFilter == 1, { levelFilter = 1 }) }
            item { ExpressiveFilterPill("Средние", levelFilter == 2, { levelFilter = 2 }) }
            item { ExpressiveFilterPill("Сложные", levelFilter == 3, { levelFilter = 3 }) }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Темп озвучки:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(0.75f to "0.75×", 1.0f to "1.0×", 1.3f to "1.3×").forEach { (rate, label) ->
                ExpressiveFilterPill(label = label, selected = speedRate == rate, onClick = { speedRate = rate })
            }
        }

        filtered.forEach { twister ->
            TongueTwisterCard(
                twister = twister,
                onListen = { onSpeak(twister.text, speedRate) },
                onDone = onCompleted
            )
        }
    }
}

@Composable
private fun TongueTwisterCard(
    twister: TongueTwister,
    onListen: () -> Unit,
    onDone: () -> Unit
) {
    val shapes = LocalExpressiveShapes.current
    var localDone by remember(twister.id) { mutableIntStateOf(0) }
    val levelLabel = when (twister.level) {
        1 -> "Лёгкая"
        2 -> "Средняя"
        else -> "Сложная"
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shapes.card,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = shapes.badge) {
                        Text(
                            twister.focusSound,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = shapes.badge) {
                        Text(
                            levelLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (localDone > 0) {
                    Text(
                        "×$localDone",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Text(
                text = twister.text,
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onListen, shape = shapes.button) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Слушать")
                }
                FilledTonalButton(
                    onClick = {
                        localDone += 1
                        onDone()
                    },
                    shape = shapes.button,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Проговорил")
                }
            }
        }
    }
}

@Composable
private fun BreathingTrainerSection() {
    val shapes = LocalExpressiveShapes.current
    var selectedExercise by remember { mutableStateOf(SpeechPracticeData.breathingExercises.first()) }
    var isRunning by remember { mutableStateOf(false) }
    var phaseLabel by remember { mutableStateOf("Готовы?") }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var targetScale by remember { mutableStateOf(0.58f) }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "breathRing"
    )

    LaunchedEffect(isRunning, selectedExercise) {
        if (!isRunning) {
            phaseLabel = "Готовы?"
            secondsLeft = 0
            targetScale = 0.58f
            return@LaunchedEffect
        }
        while (isRunning) {
            // Inhale
            phaseLabel = "Вдох"
            targetScale = 1.0f
            for (s in selectedExercise.inhaleSec downTo 1) {
                secondsLeft = s
                delay(1000L)
            }
            // Hold
            if (selectedExercise.holdSec > 0) {
                phaseLabel = "Пауза"
                for (s in selectedExercise.holdSec downTo 1) {
                    secondsLeft = s
                    delay(1000L)
                }
            }
            // Exhale
            phaseLabel = "Плавный выдох"
            targetScale = 0.50f
            for (s in selectedExercise.exhaleSec downTo 1) {
                secondsLeft = s
                delay(1000L)
            }
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.tertiary

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SpeechPracticeData.breathingExercises) { ex ->
                ExpressiveFilterPill(
                    label = ex.title,
                    selected = selectedExercise.id == ex.id,
                    onClick = {
                        selectedExercise = ex
                        isRunning = false
                    }
                )
            }
        }

        ElevatedCard(
            shape = shapes.cardHero,
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = selectedExercise.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Box(
                    modifier = Modifier.size(196.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.14f),
                            radius = maxR,
                            center = center
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(secondaryColor.copy(alpha = 0.65f), primaryColor.copy(alpha = 0.85f)),
                                center = center,
                                radius = (maxR * animatedScale).coerceAtLeast(10f)
                            ),
                            radius = maxR * animatedScale,
                            center = center
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isRunning) "$secondsLeft" else "${selectedExercise.inhaleSec}-${selectedExercise.holdSec}-${selectedExercise.exhaleSec}",
                            fontSize = if (isRunning) 42.sp else 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = phaseLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
                Button(
                    onClick = { isRunning = !isRunning },
                    shape = shapes.button,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isRunning) "Остановить" else "Начать разминку")
                }
            }
        }
    }
}

@Composable
private fun VocabDictionarySection(
    words: List<VocabWordEntity>,
    onSpeak: (String) -> Unit,
    onAddClick: () -> Unit,
    onToggleMastered: (VocabWordEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    val shapes = LocalExpressiveShapes.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onAddClick,
            shape = shapes.button,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Add, null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Добавить слово с ударением")
        }

        if (words.isEmpty()) {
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
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = ScallopedBadgeShape(lobes = 8, depthFraction = 0.08f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Air, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Text("Ваш словарь пока пуст", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Сохраняйте трудные слова из памятки ИИ во время чтения или добавляйте их вручную.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            words.forEach { w ->
                Surface(
                    color = if (w.mastered) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = shapes.card,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(onClick = { onToggleMastered(w) }) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = if (w.mastered) "Снять отметку выучено" else "Отметить выученным",
                                tint = if (w.mastered) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = w.stressed,
                                fontFamily = LoraFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (w.mastered) TextDecoration.LineThrough else TextDecoration.None,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (w.meaning.isNotBlank()) {
                                Text(
                                    text = w.meaning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (w.sourceBookTitle.isNotBlank()) {
                                Text(
                                    text = "Из книги «${w.sourceBookTitle}»",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = { onSpeak(w.word) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Произнести", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDelete(w.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Удалить", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddVocabWordDialog(
    onDismiss: () -> Unit,
    onSave: (word: String, stressed: String, meaning: String) -> Unit
) {
    var word by remember { mutableStateOf("") }
    var stressed by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новое слово в словарь") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text("Слово") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stressed,
                    onValueChange = { stressed = it },
                    label = { Text("С ударением (напр. звонИт)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text("Значение или подсказка") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(word, stressed.ifBlank { word }, meaning) },
                enabled = word.isNotBlank()
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
