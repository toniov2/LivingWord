package com.example.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LoraFontFamily
import kotlin.math.roundToInt

/**
 * Refined classic iOS 6 Apple Books-style ultra-thin page scrubber.
 * Replaces bulky Material 3 sliders with a warm 3dp brass track and delicate circular thumb.
 */
@Composable
fun ClassicBookScrubber(
    currentSpreadIndex: Int,
    spreadCount: Int,
    displayPageLabel: String,
    hasChapters: Boolean,
    canGoPrevChapter: Boolean,
    canGoNextChapter: Boolean,
    accentColor: Color,
    onSpreadSelected: (Int) -> Unit,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val maxIndex = (spreadCount - 1).coerceAtLeast(1)
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val activeFraction = if (isDragging) {
        dragFraction
    } else {
        (currentSpreadIndex.toFloat() / maxIndex.toFloat()).coerceIn(0f, 1f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (hasChapters) {
            TextButton(
                onClick = onPrevChapter,
                enabled = canGoPrevChapter,
                modifier = Modifier.testTag("scrubber_prev_chapter")
            ) {
                Text(
                    text = "‹ Пред.",
                    fontFamily = LoraFontFamily,
                    fontSize = 12.sp,
                    color = if (canGoPrevChapter) Color(0xFFF0E6D8) else Color(0xFF7A6D60)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(maxIndex) {
                    detectTapGestures { offset ->
                        val f = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        onSpreadSelected((f * maxIndex).roundToInt())
                    }
                }
                .pointerInput(maxIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFraction = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            onSpreadSelected((dragFraction * maxIndex).roundToInt())
                            isDragging = false
                        },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val f = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                            dragFraction = f
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            ) {
                val trackH = 3.dp.toPx()
                val cy = size.height / 2f
                val thumbRadius = if (isDragging) 8.dp.toPx() else 6.dp.toPx()
                val usableW = (size.width - thumbRadius * 2f).coerceAtLeast(1f)
                val thumbX = thumbRadius + usableW * activeFraction

                // Unfilled hairline track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(thumbRadius, cy - trackH / 2f),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                // Warm brass/terracotta filled track
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(thumbRadius, cy - trackH / 2f),
                    size = Size((thumbX - thumbRadius).coerceAtLeast(0f), trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                // Outer subtle glow around thumb
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = thumbRadius + 1.5.dp.toPx(),
                    center = Offset(thumbX, cy + 1.dp.toPx())
                )
                // Crisp ivory-brass thumb knob
                drawCircle(
                    color = Color(0xFFFBF3E6),
                    radius = thumbRadius,
                    center = Offset(thumbX, cy)
                )
                drawCircle(
                    color = accentColor,
                    radius = thumbRadius * 0.42f,
                    center = Offset(thumbX, cy)
                )
            }
        }

        Text(
            text = displayPageLabel,
            fontFamily = LoraFontFamily,
            fontSize = 11.5.sp,
            color = Color(0xFFE5DAC8),
            modifier = Modifier.padding(end = if (hasChapters) 0.dp else 4.dp)
        )

        if (hasChapters) {
            TextButton(
                onClick = onNextChapter,
                enabled = canGoNextChapter,
                modifier = Modifier.testTag("scrubber_next_chapter")
            ) {
                Text(
                    text = "След. ›",
                    fontFamily = LoraFontFamily,
                    fontSize = 12.sp,
                    color = if (canGoNextChapter) Color(0xFFF0E6D8) else Color(0xFF7A6D60)
                )
            }
        }
    }
}
