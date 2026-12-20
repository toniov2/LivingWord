package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalExpressiveShapes
import com.example.ui.theme.LoraFontFamily

/**
 * Clean Material 3 subtle tonal background without distracting neon blobs.
 */
@Composable
fun LivingAmbientBackground(
    modifier: Modifier = Modifier
) {
    val bg = MaterialTheme.colorScheme.background
    val topTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f)
    Box(
        modifier = modifier
            .background(bg)
            .background(
                Brush.verticalGradient(
                    0.0f to topTint,
                    0.35f to Color.Transparent
                )
            )
    )
}

/**
 * Tactile hardcover book representation with real historical/editorial cover plates (via Coil),
 * bespoke vector cloth-and-foil illustrations per EditionStyle, spine crease, and crisp Russian typography.
 */
@Composable
fun BookCoverArt(
    title: String,
    author: String,
    variant: String,
    modifier: Modifier = Modifier,
    showTypography: Boolean = false,
    coverImageUrl: String? = null,
    editionStyle: com.example.data.catalog.EditionStyle = com.example.data.catalog.EditionStyle.CLASSIC
) {
    val shapes = LocalExpressiveShapes.current
    val context = androidx.compose.ui.platform.LocalContext.current

    val artRes = when (variant) {
        "dialogues" -> R.drawable.img_cover_dialogues
        "novel" -> R.drawable.img_cover_novel
        else -> null
    }

    val paletteIdx = (kotlin.math.abs(title.hashCode()) % 6)
    val (topColor, bottomColor, foilColor) = when (variant) {
        "emerald" -> if (paletteIdx % 2 == 0) Triple(Color(0xFF1E5D4F), Color(0xFF0E332B), Color(0xFFEBD09E))
        else Triple(Color(0xFF285943), Color(0xFF132E22), Color(0xFFF2DAA8))
        "amber" -> if (paletteIdx % 2 == 0) Triple(Color(0xFF9F601E), Color(0xFF5A310B), Color(0xFFFFE5B8))
        else Triple(Color(0xFF8C5320), Color(0xFF4D290D), Color(0xFFF4D49C))
        "indigo" -> if (paletteIdx % 2 == 0) Triple(Color(0xFF263E6B), Color(0xFF141E3B), Color(0xFFF0CB9A))
        else Triple(Color(0xFF224259), Color(0xFF112333), Color(0xFFEBD09E))
        "lavender" -> if (paletteIdx % 2 == 0) Triple(Color(0xFF5F3A6E), Color(0xFF311B3C), Color(0xFFF5D8E2))
        else Triple(Color(0xFF6B3755), Color(0xFF381A2C), Color(0xFFF2D4BA))
        "terracotta" -> if (paletteIdx % 2 == 0) Triple(Color(0xFF8F3426), Color(0xFF4E1911), Color(0xFFFFE0C2))
        else Triple(Color(0xFF7B2828), Color(0xFF421212), Color(0xFFF6D4A5))
        else -> Triple(Color(0xFF2A4658), Color(0xFF152530), Color(0xFFEBD09E))
    }

    Box(modifier = modifier) {
        // Cream paper page block underneath
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 4.dp, top = 3.dp)
                .clip(shapes.cover)
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xFFD5C8AE),
                        0.85f to Color(0xFFEAE1CE),
                        1.0f to Color(0xFFCBBBA0)
                    )
                )
        )

        // Hardcover binding on top
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 3.dp, bottom = 3.dp)
                .shadow(5.dp, shapes.cover, clip = false)
                .clip(shapes.cover)
                .background(Brush.linearGradient(listOf(topColor, bottomColor)))
        ) {
            // 1. Always render rich bespoke cloth + engraved foil illustration underneath as base & fallback
            if (artRes != null) {
                Image(
                    painter = painterResource(id = artRes),
                    contentDescription = "Обложка книги $title",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                BespokeBookCoverArtwork(
                    editionStyle = editionStyle,
                    foilColor = foilColor,
                    hasTitleBlockBelow = showTypography,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 2. When a verified Wikimedia / Gutendex book cover plate is present, crossfade it cleanly over the binding
            if (!coverImageUrl.isNullOrBlank()) {
                coil.compose.AsyncImage(
                    model = coil.request.ImageRequest.Builder(context)
                        .data(coverImageUrl)
                        .size(320, 460)
                        .precision(coil.size.Precision.INEXACT)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Иллюстрация книги $title",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 3. Protective vignette scrim when showing cover typography or plate photo
            if (showTypography) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.16f),
                                0.42f to Color.Transparent,
                                0.72f to Color.Black.copy(alpha = 0.56f),
                                1.0f to Color.Black.copy(alpha = 0.88f)
                            )
                        )
                )
            }

            // 4. Realistic book spine shadow, hinge highlight & golden pinstripe
            Box(
                modifier = Modifier
                    .width(11.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Black.copy(alpha = 0.48f),
                            0.42f to Color.White.copy(alpha = 0.18f),
                            0.68f to Color.Black.copy(alpha = 0.30f),
                            1.0f to Color.Transparent
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .padding(start = 10.dp)
                    .width(0.8.dp)
                    .fillMaxHeight()
                    .background(foilColor.copy(alpha = 0.28f))
            )

            // Collector's subtle outer foil edge sheen across all covers (including photo plates)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.5.dp)
                    .clip(shapes.cover)
                    .background(Color.Transparent)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        color = foilColor.copy(alpha = 0.22f),
                        style = Stroke(width = 0.7.dp.toPx())
                    )
                }
            }

            // 5. Crisp Russian cover typography (never breaks words awkwardly, never shows bare lone monogram letters)
            if (showTypography) {
                val longestWordLen = title.trim().split(Regex("\\s+")).maxOfOrNull { it.length } ?: 0
                val titleFontSize = when {
                    longestWordLen >= 13 || title.length >= 28 -> 10.5.sp
                    longestWordLen >= 10 || title.length >= 19 -> 11.5.sp
                    else -> 12.8.sp
                }
                val titleLineHeight = (titleFontSize.value + 3f).sp

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 10.dp, bottom = 12.dp, top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = author.substringAfterLast(" ").uppercase(),
                        fontFamily = LoraFontFamily,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.1.sp,
                        color = foilColor.copy(alpha = 0.94f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = title,
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = titleFontSize,
                        lineHeight = titleLineHeight,
                        style = androidx.compose.ui.text.TextStyle(
                            localeList = androidx.compose.ui.text.intl.LocaleList("ru"),
                            hyphens = androidx.compose.ui.text.style.Hyphens.Auto
                        ),
                        color = Color(0xFFFFF8EE),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BespokeBookCoverArtwork(
    editionStyle: com.example.data.catalog.EditionStyle,
    foilColor: Color,
    hasTitleBlockBelow: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leftInset = (w * 0.12f).coerceIn(8.dp.toPx(), 15.dp.toPx())
        val margin = (w * 0.085f).coerceAtLeast(5.dp.toPx())

        // Fine diagonal linen cloth weave texture (lightweight stride for 60fps on low-RAM devices)
        val stepPx = 14.dp.toPx()
        var d = -h
        while (d < w + h) {
            drawLine(
                color = Color.White.copy(alpha = 0.032f),
                start = Offset(d, 0f),
                end = Offset(d + h * 0.45f, h),
                strokeWidth = 0.6.dp.toPx()
            )
            d += stepPx
        }

        // Top silk sheen & subtle edge depth
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.12f),
                0.45f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.27f)
            ),
            size = size
        )

        // Outer gold-foil frame
        val frameLeft = leftInset + margin * 0.35f
        val frameW = (w - frameLeft - margin * 0.9f).coerceAtLeast(10f)
        val frameH = (h - margin * 2f).coerceAtLeast(10f)
        drawRect(
            color = foilColor.copy(alpha = 0.48f),
            topLeft = Offset(frameLeft, margin),
            size = androidx.compose.ui.geometry.Size(frameW, frameH),
            style = Stroke(width = 0.95.dp.toPx())
        )
        // Inner fine rule + corner rosettes
        val innerPad = 3.dp.toPx()
        if (frameW > innerPad * 4f && frameH > innerPad * 4f) {
            drawRect(
                color = foilColor.copy(alpha = 0.25f),
                topLeft = Offset(frameLeft + innerPad, margin + innerPad),
                size = androidx.compose.ui.geometry.Size(frameW - innerPad * 2f, frameH - innerPad * 2f),
                style = Stroke(width = 0.6.dp.toPx())
            )
            val cornerR = 1.6.dp.toPx()
            val insetDot = 6.dp.toPx()
            listOf(
                Offset(frameLeft + insetDot, margin + insetDot),
                Offset(frameLeft + frameW - insetDot, margin + insetDot),
                Offset(frameLeft + insetDot, margin + frameH - insetDot),
                Offset(frameLeft + frameW - insetDot, margin + frameH - insetDot)
            ).forEach { pt ->
                drawCircle(color = foilColor.copy(alpha = 0.55f), radius = cornerR, center = pt)
            }
        }

        // Raised spine bands
        listOf(0.16f, 0.20f, 0.80f, 0.84f).forEach { frac ->
            drawLine(
                color = foilColor.copy(alpha = 0.38f),
                start = Offset(0f, h * frac),
                end = Offset(leftInset * 0.82f, h * frac),
                strokeWidth = 0.9.dp.toPx()
            )
        }

        // Bespoke illustrated emblem centered in the upper artwork area (or mid when thumbnail)
        val cx = frameLeft + frameW * 0.5f
        val cy = h * if (hasTitleBlockBelow) 0.31f else 0.48f
        val r = (minOf(frameW, h) * 0.28f).coerceAtLeast(8.dp.toPx())
        val stroke = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)

        when (editionStyle) {
            com.example.data.catalog.EditionStyle.SCIENCE -> {
                // Orbital cosmos + ringed planet + bright stars
                drawCircle(color = foilColor.copy(alpha = 0.16f), radius = r * 1.15f, center = Offset(cx, cy))
                drawOval(
                    color = foilColor.copy(alpha = 0.68f),
                    topLeft = Offset(cx - r * 1.1f, cy - r * 0.34f),
                    size = androidx.compose.ui.geometry.Size(r * 2.2f, r * 0.68f),
                    style = stroke
                )
                drawCircle(color = foilColor.copy(alpha = 0.85f), radius = r * 0.45f, center = Offset(cx, cy))
                listOf(
                    Offset(cx - r * 0.95f, cy - r * 0.72f),
                    Offset(cx + r * 0.88f, cy - r * 0.62f),
                    Offset(cx + r * 0.75f, cy + r * 0.66f)
                ).forEach { pt ->
                    drawCircle(color = foilColor.copy(alpha = 0.8f), radius = 1.6.dp.toPx(), center = pt)
                }
            }
            com.example.data.catalog.EditionStyle.WORLD -> {
                // Compass rose & ocean horizon waves
                val compass = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx, cy - r * 0.95f)
                    lineTo(cx + r * 0.24f, cy - r * 0.24f)
                    lineTo(cx + r * 0.95f, cy)
                    lineTo(cx + r * 0.24f, cy + r * 0.24f)
                    lineTo(cx, cy + r * 0.95f)
                    lineTo(cx - r * 0.24f, cy + r * 0.24f)
                    lineTo(cx - r * 0.95f, cy)
                    lineTo(cx - r * 0.24f, cy - r * 0.24f)
                    close()
                }
                drawPath(compass, color = foilColor.copy(alpha = 0.28f))
                drawPath(compass, color = foilColor.copy(alpha = 0.82f), style = stroke)
                drawCircle(color = foilColor.copy(alpha = 0.35f), radius = r * 0.82f, center = Offset(cx, cy), style = Stroke(0.8.dp.toPx()))
            }
            com.example.data.catalog.EditionStyle.THEATRE -> {
                // Classical stage curtain arch & spotlight star
                val curtain = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx - r * 0.9f, cy + r * 0.7f)
                    quadraticTo(cx - r * 0.95f, cy - r * 0.75f, cx, cy - r * 0.85f)
                    quadraticTo(cx + r * 0.95f, cy - r * 0.75f, cx + r * 0.9f, cy + r * 0.7f)
                }
                drawPath(curtain, color = foilColor.copy(alpha = 0.8f), style = stroke)
                drawLine(foilColor.copy(alpha = 0.72f), Offset(cx - r, cy + r * 0.7f), Offset(cx + r, cy + r * 0.7f), 1.3.dp.toPx())
                drawCircle(color = foilColor.copy(alpha = 0.85f), radius = r * 0.24f, center = Offset(cx, cy))
            }
            com.example.data.catalog.EditionStyle.BOTANICAL -> {
                // Golden laurel sprig & crescent moon
                drawLine(foilColor.copy(alpha = 0.85f), Offset(cx - r * 0.75f, cy + r * 0.55f), Offset(cx + r * 0.75f, cy - r * 0.55f), 1.4.dp.toPx(), StrokeCap.Round)
                listOf(
                    Offset(cx - r * 0.35f, cy + r * 0.25f) to Offset(cx - r * 0.72f, cy - r * 0.22f),
                    Offset(cx, cy) to Offset(cx - r * 0.22f, cy - r * 0.65f),
                    Offset(cx + r * 0.28f, cy - r * 0.22f) to Offset(cx + r * 0.78f, cy - r * 0.12f),
                    Offset(cx - r * 0.08f, cy + r * 0.08f) to Offset(cx + r * 0.42f, cy + r * 0.48f)
                ).forEach { (s, e) ->
                    drawLine(foilColor.copy(alpha = 0.76f), s, e, 1.2.dp.toPx(), StrokeCap.Round)
                }
            }
            com.example.data.catalog.EditionStyle.ROMANTIC -> {
                // Moonlit arch & horizon shimmer
                drawArc(
                    color = foilColor.copy(alpha = 0.85f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.75f, cy - r * 0.55f),
                    size = androidx.compose.ui.geometry.Size(r * 1.5f, r * 1.5f),
                    style = stroke
                )
                drawCircle(color = foilColor.copy(alpha = 0.82f), radius = r * 0.22f, center = Offset(cx + r * 0.22f, cy - r * 0.15f))
                drawLine(foilColor.copy(alpha = 0.68f), Offset(cx - r * 0.88f, cy + r * 0.35f), Offset(cx + r * 0.88f, cy + r * 0.35f), 1.1.dp.toPx())
                drawLine(foilColor.copy(alpha = 0.45f), Offset(cx - r * 0.52f, cy + r * 0.56f), Offset(cx + r * 0.52f, cy + r * 0.56f), 0.9.dp.toPx())
            }
            else -> {
                // Open classic tome + sunburst rays
                for (deg in -60..60 step 30) {
                    val rad = Math.toRadians(deg.toDouble() - 90.0)
                    val sx = cx + (r * 0.5f * kotlin.math.cos(rad)).toFloat()
                    val sy = cy - r * 0.1f + (r * 0.5f * kotlin.math.sin(rad)).toFloat()
                    val ex = cx + (r * 1.05f * kotlin.math.cos(rad)).toFloat()
                    val ey = cy - r * 0.1f + (r * 1.05f * kotlin.math.sin(rad)).toFloat()
                    drawLine(foilColor.copy(alpha = 0.48f), Offset(sx, sy), Offset(ex, ey), 0.9.dp.toPx(), StrokeCap.Round)
                }
                val tome = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx, cy + r * 0.62f)
                    quadraticTo(cx - r * 0.45f, cy + r * 0.38f, cx - r * 0.92f, cy + r * 0.52f)
                    lineTo(cx - r * 0.92f, cy - r * 0.22f)
                    quadraticTo(cx - r * 0.45f, cy - r * 0.36f, cx, cy - r * 0.14f)
                    quadraticTo(cx + r * 0.45f, cy - r * 0.36f, cx + r * 0.92f, cy - r * 0.22f)
                    lineTo(cx + r * 0.92f, cy + r * 0.52f)
                    quadraticTo(cx + r * 0.45f, cy + r * 0.38f, cx, cy + r * 0.62f)
                    close()
                }
                drawPath(tome, color = foilColor.copy(alpha = 0.24f))
                drawPath(tome, color = foilColor.copy(alpha = 0.85f), style = stroke)
                drawLine(foilColor.copy(alpha = 0.65f), Offset(cx, cy - r * 0.14f), Offset(cx, cy + r * 0.62f), 1.dp.toPx())
            }
        }
    }
}

/**
 * Compact animated equalizer wave bars for the top TTS bar.
 */
@Composable
fun AudioWaveVisualizer(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "ttsWave")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.20f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )

    val heights = if (isPlaying) listOf(bar1, bar2, bar3) else listOf(0.3f, 0.55f, 0.35f)
    Row(
        modifier = modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        heights.forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(fraction.coerceIn(0.2f, 1f))
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun DailyGoalRing(
    progress: Float,
    minutesToday: Int,
    goalMinutes: Int,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "goalRing"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 9.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$minutesToday",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "из $goalMinutes м",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ExpressiveFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val shape = RoundedCornerShape(50)
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillFg"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick),
        color = bgColor,
        contentColor = contentColor,
        shape = shape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}
