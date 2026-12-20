package com.example.ui.reader

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class FlipDirection {
    NONE, FORWARD, BACKWARD
}

/**
 * Interactive book page-turn container inspired by classic Apple Books:
 *
 * - On tablets (two-page spread): smooth, distortion-free 3D spine fold from 0° to 180°
 *   around the center binding hinge, with realistic cylindrical highlight & underlying cast shadow.
 * - On phones (single page): crisp, fluid Apple Books horizontal sheet peel with an anchored
 *   page-edge highlight and soft cast shadow onto the revealed page underneath.
 */
@Composable
fun BookPageFlipContainer(
    currentIndex: Int,
    itemCount: Int,
    isSpread: Boolean,
    onIndexCommitted: (Int) -> Unit,
    onRequestNextChapter: () -> Unit,
    onRequestPrevChapter: () -> Unit,
    onCenterTap: () -> Unit,
    modifier: Modifier = Modifier,
    renderLeftPage: @Composable (index: Int) -> Unit,
    renderRightPage: @Composable (index: Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density

    val safeIndex = currentIndex.coerceIn(0, (itemCount - 1).coerceAtLeast(0))
    val currentIndexState by rememberUpdatedState(safeIndex)
    val itemCountState by rememberUpdatedState(itemCount)
    val onCommittedState by rememberUpdatedState(onIndexCommitted)
    val onNextChapterState by rememberUpdatedState(onRequestNextChapter)
    val onPrevChapterState by rememberUpdatedState(onRequestPrevChapter)
    val onCenterTapState by rememberUpdatedState(onCenterTap)

    var direction by remember { androidx.compose.runtime.mutableStateOf(FlipDirection.NONE) }
    val progress = remember { Animatable(0f) }
    var containerWidthPx by remember { mutableFloatStateOf(1f) }

    fun animateFlip(dir: FlipDirection) {
        if (dir == FlipDirection.NONE) return
        val cur = currentIndexState
        val count = itemCountState
        if (dir == FlipDirection.FORWARD && cur >= count - 1) {
            onNextChapterState()
            return
        }
        if (dir == FlipDirection.BACKWARD && cur <= 0) {
            onPrevChapterState()
            return
        }
        if (progress.isRunning) return

        scope.launch {
            direction = dir
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = if (isSpread) 320 else 230, easing = FastOutSlowInEasing)
            )
            val nextIdx = if (dir == FlipDirection.FORWARD) cur + 1 else cur - 1
            onCommittedState(nextIdx.coerceIn(0, (count - 1).coerceAtLeast(0)))
            direction = FlipDirection.NONE
            progress.snapTo(0f)
        }
    }

    val p = progress.value.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { containerWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(isSpread) {
                detectTapGestures { offset ->
                    val w = size.width
                    when {
                        offset.x < w * 0.22f -> animateFlip(FlipDirection.BACKWARD)
                        offset.x > w * 0.78f -> animateFlip(FlipDirection.FORWARD)
                        else -> onCenterTapState()
                    }
                }
            }
            .pointerInput(isSpread) {
                var dragAccum = 0f
                var activeDragDir = FlipDirection.NONE
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragAccum = 0f
                        activeDragDir = FlipDirection.NONE
                    },
                    onDragCancel = {
                        scope.launch {
                            progress.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
                            direction = FlipDirection.NONE
                            activeDragDir = FlipDirection.NONE
                        }
                    },
                    onDragEnd = {
                        val cur = currentIndexState
                        val count = itemCountState
                        val dir = activeDragDir
                        if (dir == FlipDirection.NONE) {
                            direction = FlipDirection.NONE
                            return@detectHorizontalDragGestures
                        }
                        val shouldCommit = progress.value >= 0.22f
                        scope.launch {
                            if (shouldCommit) {
                                progress.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                                val nextIdx = if (dir == FlipDirection.FORWARD) cur + 1 else cur - 1
                                onCommittedState(nextIdx.coerceIn(0, (count - 1).coerceAtLeast(0)))
                            } else {
                                progress.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
                            }
                            direction = FlipDirection.NONE
                            progress.snapTo(0f)
                            activeDragDir = FlipDirection.NONE
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccum += dragAmount
                        val cur = currentIndexState
                        val count = itemCountState

                        if (activeDragDir == FlipDirection.NONE) {
                            if (dragAccum < -10f && cur < count - 1) {
                                activeDragDir = FlipDirection.FORWARD
                                direction = FlipDirection.FORWARD
                            } else if (dragAccum > 10f && cur > 0) {
                                activeDragDir = FlipDirection.BACKWARD
                                direction = FlipDirection.BACKWARD
                            }
                        }

                        if (activeDragDir != FlipDirection.NONE) {
                            val dragDistance = size.width * if (isSpread) 0.56f else 0.72f
                            val nextP = if (activeDragDir == FlipDirection.FORWARD) {
                                (-dragAccum / dragDistance).coerceIn(0f, 1f)
                            } else {
                                (dragAccum / dragDistance).coerceIn(0f, 1f)
                            }
                            scope.launch { progress.snapTo(nextP) }
                        }
                    }
                )
            }
    ) {
        if (isSpread) {
            // ================= TABLET TWO-PAGE SPREAD CLEAN 3D SPINE TURN =================
            Row(modifier = Modifier.fillMaxSize()) {
                // LEFT BASE SLOT
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val leftBaseIndex = when (direction) {
                        FlipDirection.BACKWARD -> (safeIndex - 1).coerceAtLeast(0)
                        else -> safeIndex
                    }
                    renderLeftPage(leftBaseIndex)

                    if (direction == FlipDirection.BACKWARD) {
                        val shadowAlpha = ((1f - p) * 0.30f).coerceIn(0f, 0.30f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color.Transparent,
                                        0.55f to Color.Black.copy(alpha = shadowAlpha * 0.45f),
                                        1.0f to Color.Black.copy(alpha = shadowAlpha)
                                    )
                                )
                        )
                    } else if (direction == FlipDirection.FORWARD && p > 0.5f) {
                        val shadowAlpha = ((1f - p) * 2f * 0.22f).coerceIn(0f, 0.22f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = shadowAlpha))
                        )
                    }
                }

                // RIGHT BASE SLOT
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val rightBaseIndex = when (direction) {
                        FlipDirection.FORWARD -> (safeIndex + 1).coerceAtMost((itemCount - 1).coerceAtLeast(0))
                        else -> safeIndex
                    }
                    renderRightPage(rightBaseIndex)

                    if (direction == FlipDirection.FORWARD) {
                        val shadowAlpha = ((1f - p) * 0.32f).coerceIn(0f, 0.32f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color.Black.copy(alpha = shadowAlpha),
                                        0.45f to Color.Black.copy(alpha = shadowAlpha * 0.35f),
                                        1.0f to Color.Transparent
                                    )
                                )
                        )
                    } else if (direction == FlipDirection.BACKWARD && p > 0.5f) {
                        val shadowAlpha = ((1f - p) * 2f * 0.22f).coerceIn(0f, 0.22f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = shadowAlpha))
                        )
                    }
                }
            }

            // Distortion-free 3D turning leaf (no rotationZ tilt, no scaleY stretch, no detached ribbon)
            val bendFactor = sin(p * PI).toFloat().coerceIn(0f, 1f)
            if (direction == FlipDirection.FORWARD) {
                val targetIndex = (safeIndex + 1).coerceAtMost((itemCount - 1).coerceAtLeast(0))
                if (p <= 0.5f) {
                    val angle = -(p * 180f)
                    val shadeAlpha = (p * 0.40f).coerceIn(0f, 0.40f)
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight())
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    cameraDistance = 28f * density
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    rotationY = angle
                                }
                        ) {
                            renderRightPage(safeIndex)
                            CurvedPageHighlightOverlay(
                                bendFactor = bendFactor,
                                shadeAlpha = shadeAlpha,
                                isRightEdgeBending = true
                            )
                        }
                    }
                } else {
                    val angle = (1f - p) * 180f
                    val shadeAlpha = ((1f - p) * 0.40f).coerceIn(0f, 0.40f)
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    cameraDistance = 28f * density
                                    transformOrigin = TransformOrigin(1f, 0.5f)
                                    rotationY = angle
                                }
                        ) {
                            renderLeftPage(targetIndex)
                            CurvedPageHighlightOverlay(
                                bendFactor = bendFactor,
                                shadeAlpha = shadeAlpha,
                                isRightEdgeBending = false
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            } else if (direction == FlipDirection.BACKWARD) {
                val targetIndex = (safeIndex - 1).coerceAtLeast(0)
                if (p <= 0.5f) {
                    val angle = p * 180f
                    val shadeAlpha = (p * 0.40f).coerceIn(0f, 0.40f)
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    cameraDistance = 28f * density
                                    transformOrigin = TransformOrigin(1f, 0.5f)
                                    rotationY = angle
                                }
                        ) {
                            renderLeftPage(safeIndex)
                            CurvedPageHighlightOverlay(
                                bendFactor = bendFactor,
                                shadeAlpha = shadeAlpha,
                                isRightEdgeBending = false
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    val angle = -((1f - p) * 180f)
                    val shadeAlpha = ((1f - p) * 0.40f).coerceIn(0f, 0.40f)
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight())
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    cameraDistance = 28f * density
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    rotationY = angle
                                }
                        ) {
                            renderRightPage(targetIndex)
                            CurvedPageHighlightOverlay(
                                bendFactor = bendFactor,
                                shadeAlpha = shadeAlpha,
                                isRightEdgeBending = true
                            )
                        }
                    }
                }
            }
        } else {
            // ================= PHONE SINGLE-PAGE FLUID SLIDE-PEEL =================
            when (direction) {
                FlipDirection.NONE -> {
                    renderLeftPage(safeIndex)
                }
                FlipDirection.FORWARD -> {
                    val nextIdx = (safeIndex + 1).coerceAtMost((itemCount - 1).coerceAtLeast(0))
                    val underScale = 0.975f + 0.025f * p
                    // Revealed page underneath with subtle depth settle & receding shadow
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = underScale
                                scaleY = underScale
                            }
                    ) {
                        renderLeftPage(nextIdx)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = ((1f - p) * 0.24f).coerceIn(0f, 0.24f)))
                        )
                    }
                    // Top sliding sheet with anchored trailing edge highlight & cast shadow
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = -containerWidthPx * p
                                shadowElevation = 18f * (1f - p * 0.4f)
                            }
                    ) {
                        renderLeftPage(safeIndex)
                        // Subtle highlight + crisp spine edge on right edge of moving page
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(18.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color.Transparent,
                                        0.72f to Color.White.copy(alpha = 0.16f),
                                        0.94f to Color.Black.copy(alpha = 0.18f),
                                        1.0f to Color.Black.copy(alpha = 0.30f)
                                    )
                                )
                        )
                    }
                }
                FlipDirection.BACKWARD -> {
                    val prevIdx = (safeIndex - 1).coerceAtLeast(0)
                    val underScale = 1f - 0.025f * p
                    // Current page recedes slightly underneath
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = underScale
                                scaleY = underScale
                            }
                    ) {
                        renderLeftPage(safeIndex)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = (p * 0.24f).coerceIn(0f, 0.24f)))
                        )
                    }
                    // Incoming previous page slides smoothly in from left
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = -containerWidthPx * (1f - p)
                                shadowElevation = 18f * (1f - p * 0.4f)
                            }
                    ) {
                        renderLeftPage(prevIdx)
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(18.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color.Transparent,
                                        0.72f to Color.White.copy(alpha = 0.16f),
                                        0.94f to Color.Black.copy(alpha = 0.18f),
                                        1.0f to Color.Black.copy(alpha = 0.30f)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Cylindrical paper highlight & crease shadow across the rotating 3D leaf on tablets.
 */
@Composable
private fun CurvedPageHighlightOverlay(
    bendFactor: Float,
    shadeAlpha: Float,
    isRightEdgeBending: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val grad = if (isRightEdgeBending) {
            Brush.horizontalGradient(
                0.0f to Color.Black.copy(alpha = shadeAlpha * 0.28f),
                0.56f to Color.Transparent,
                0.78f to Color.White.copy(alpha = bendFactor * 0.18f),
                0.93f to Color.Black.copy(alpha = shadeAlpha * 0.65f),
                1.0f to Color.Black.copy(alpha = shadeAlpha * 0.88f)
            )
        } else {
            Brush.horizontalGradient(
                0.0f to Color.Black.copy(alpha = shadeAlpha * 0.88f),
                0.07f to Color.Black.copy(alpha = shadeAlpha * 0.65f),
                0.22f to Color.White.copy(alpha = bendFactor * 0.18f),
                0.44f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = shadeAlpha * 0.28f)
            )
        }
        drawRect(brush = grad, size = size)
    }
}
