package com.example.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.EditionStyle
import com.example.ui.theme.LoraFontFamily

/**
 * Unique vintage accent palette for each book's title page, derived deterministically
 * from the book's edition style and title so every volume feels like a real distinct edition.
 */
private fun editionAccentColor(style: EditionStyle, basePalette: BookVisualPalette, bookTitle: String): Color {
    if (basePalette.isDark) return basePalette.accent
    return when (style) {
        EditionStyle.IMPERIAL -> if (bookTitle.hashCode() % 2 == 0) Color(0xFF7B2121) else Color(0xFF8C621C)
        EditionStyle.BOTANICAL -> Color(0xFF285847)
        EditionStyle.THEATRE -> Color(0xFF6B2A3E)
        EditionStyle.ROMANTIC -> Color(0xFF364572)
        EditionStyle.SCIENCE -> Color(0xFF1F5478)
        EditionStyle.WORLD -> Color(0xFF285950)
        EditionStyle.CLASSIC -> basePalette.accent
    }
}

/**
 * Authentic classic printed Title Page (Титульный лист) displayed as the opening page
 * of every book, customized per book's author, publication year, and EditionStyle.
 */
@Composable
fun BookTitlePageSheet(
    title: String,
    author: String,
    yearLabel: String,
    editionStyle: EditionStyle,
    palette: BookVisualPalette,
    isLeftPageInSpread: Boolean?,
    modifier: Modifier = Modifier
) {
    val accent = remember(editionStyle, palette, title) { editionAccentColor(editionStyle, palette, title) }
    val bgBrush = remember(palette, isLeftPageInSpread) {
        pageSurfaceBrush(palette, isLeftPageInSpread)
    }

    val startPadding = if (isLeftPageInSpread == false) 24.dp else 18.dp
    val endPadding = if (isLeftPageInSpread == true) 24.dp else 18.dp

    val vignetteBrush = remember(palette) {
        Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                palette.paperEdge.copy(alpha = if (palette.isDark) 0.22f else 0.34f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .background(vignetteBrush)
            .padding(start = startPadding, end = endPadding, top = 18.dp, bottom = 18.dp)
    ) {
        // Ornate vintage double-rule border unique to edition style
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawEditionBorder(editionStyle = editionStyle, accent = accent, ruleColor = palette.ruleColor)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top edition imprint
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = editionStyle.seriesLabel,
                    fontFamily = LoraFontFamily,
                    fontSize = 9.5.sp,
                    letterSpacing = 2.4.sp,
                    color = palette.mutedInk,
                    textAlign = TextAlign.Center
                )
                HorizontalDivider(
                    modifier = Modifier.width(48.dp),
                    thickness = 0.8.dp,
                    color = accent.copy(alpha = 0.6f)
                )
            }

            // Centerpiece: Author, Ornamental Rule, Large Title, Bespoke Vignette Emblem
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = author.uppercase(),
                    fontFamily = LoraFontFamily,
                    fontSize = 13.sp,
                    letterSpacing = 2.8.sp,
                    color = accent,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )

                Text(
                    text = title,
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (title.length > 26) 24.sp else 29.sp,
                    lineHeight = if (title.length > 26) 30.sp else 36.sp,
                    color = palette.ink,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    HorizontalDivider(
                        modifier = Modifier.width(28.dp),
                        thickness = 0.8.dp,
                        color = accent.copy(alpha = 0.55f)
                    )
                    Text(
                        text = "  ✦  ",
                        fontSize = 10.sp,
                        color = accent
                    )
                    HorizontalDivider(
                        modifier = Modifier.width(28.dp),
                        thickness = 0.8.dp,
                        color = accent.copy(alpha = 0.55f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Bespoke vintage woodcut-style vector emblem unique to edition style
                Canvas(modifier = Modifier.size(64.dp)) {
                    drawEditionVignette(editionStyle = editionStyle, accent = accent)
                }
            }

            // Bottom publisher imprint & original publication year
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (yearLabel.isNotBlank() && yearLabel != "Викитека" && yearLabel != "Gutenberg") {
                    Text(
                        text = "Впервые издано в $yearLabel г.",
                        fontFamily = LoraFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 11.5.sp,
                        color = palette.mutedInk,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = "ИЗДАТЕЛЬСТВО «ЖИВОЕ СЛОВО»",
                    fontFamily = LoraFontFamily,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp,
                    color = palette.mutedInk.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Matching Left-Page Frontispiece / Ex-Libris card shown opposite the Title Page on tablets.
 */
@Composable
fun BookFrontispieceSheet(
    title: String,
    author: String,
    categoryLabel: String,
    description: String,
    speechBenefit: String,
    estimatedPages: Int,
    editionStyle: EditionStyle,
    palette: BookVisualPalette,
    modifier: Modifier = Modifier,
    coverImageUrl: String? = null
) {
    val accent = remember(editionStyle, palette, title) { editionAccentColor(editionStyle, palette, title) }
    val bgBrush = remember(palette) { pageSurfaceBrush(palette, isLeftPageInSpread = true) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val frontispieceVignette = remember(palette) {
        Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                palette.paperEdge.copy(alpha = if (palette.isDark) 0.20f else 0.30f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .background(frontispieceVignette)
            .padding(start = 20.dp, end = 26.dp, top = 18.dp, bottom = 18.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outer = 8.dp.toPx()
            val inset = 13.dp.toPx()
            drawRect(
                color = accent.copy(alpha = 0.38f),
                topLeft = Offset(outer, outer),
                size = Size(size.width - outer * 2, size.height - outer * 2),
                style = Stroke(width = 0.9.dp.toPx())
            )
            drawRect(
                color = palette.ruleColor.copy(alpha = 0.72f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                style = Stroke(width = 0.7.dp.toPx())
            )
            val tick = 9.dp.toPx()
            listOf(
                Offset(outer, outer) to Offset(1f, 1f),
                Offset(size.width - outer, outer) to Offset(-1f, 1f),
                Offset(outer, size.height - outer) to Offset(1f, -1f),
                Offset(size.width - outer, size.height - outer) to Offset(-1f, -1f)
            ).forEach { (pt, dir) ->
                drawCircle(
                    color = accent.copy(alpha = 0.55f),
                    radius = 2.1.dp.toPx(),
                    center = Offset(pt.x + dir.x * tick * 0.55f, pt.y + dir.y * tick * 0.55f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Ex-Libris crest
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "EX LIBRIS",
                    fontFamily = LoraFontFamily,
                    fontSize = 11.sp,
                    letterSpacing = 3.2.sp,
                    color = accent
                )
                Text(
                    text = categoryLabel.uppercase(),
                    fontFamily = LoraFontFamily,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp,
                    color = palette.mutedInk
                )
            }

            // Historical/original cover plate (if available) + Editorial annotation
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!coverImageUrl.isNullOrBlank()) {
                    androidx.compose.material3.Surface(
                        color = palette.paperBase,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                        border = androidx.compose.foundation.BorderStroke(0.9.dp, accent.copy(alpha = 0.5f)),
                        shadowElevation = 2.dp
                    ) {
                        coil.compose.AsyncImage(
                            model = coil.request.ImageRequest.Builder(context)
                                .data(coverImageUrl)
                                .size(440, 620)
                                .precision(coil.size.Precision.INEXACT)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Фронтиспис книги $title",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .padding(4.dp)
                                .width(104.dp)
                                .height(142.dp)
                        )
                    }
                }
                Text(
                    text = "«$title»",
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = palette.ink,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        fontFamily = LoraFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = if (!coverImageUrl.isNullOrBlank()) 12.5.sp else 13.5.sp,
                        lineHeight = if (!coverImageUrl.isNullOrBlank()) 18.sp else 21.sp,
                        color = palette.ink.copy(alpha = 0.86f),
                        textAlign = TextAlign.Center,
                        maxLines = if (!coverImageUrl.isNullOrBlank()) 4 else 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.width(64.dp),
                    thickness = 0.7.dp,
                    color = accent.copy(alpha = 0.45f)
                )
                if (speechBenefit.isNotBlank()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "ПОЛЬЗА ДЛЯ РЕЧИ",
                            fontFamily = LoraFontFamily,
                            fontSize = 9.sp,
                            letterSpacing = 2.sp,
                            color = accent
                        )
                        Text(
                            text = speechBenefit,
                            fontFamily = LoraFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = palette.mutedInk,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom subtle page hint
            val approxMin = (estimatedPages * 1.4f).toInt().coerceAtLeast(3)
            Text(
                text = "Около $estimatedPages стр. · ~$approxMin мин чтения\nЛистайте страницу вправо →",
                fontFamily = LoraFontFamily,
                fontSize = 10.5.sp,
                lineHeight = 16.sp,
                color = palette.mutedInk.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun DrawScope.drawEditionBorder(
    editionStyle: EditionStyle,
    accent: Color,
    ruleColor: Color
) {
    val w = size.width
    val h = size.height
    val outer = 6.dp.toPx()
    val inner = 13.dp.toPx()

    // Outer frame
    drawRect(
        color = accent.copy(alpha = 0.65f),
        topLeft = Offset(outer, outer),
        size = Size(w - outer * 2, h - outer * 2),
        style = Stroke(width = if (editionStyle == EditionStyle.IMPERIAL) 1.6.dp.toPx() else 1.1.dp.toPx())
    )
    // Inner hairline frame
    drawRect(
        color = ruleColor.copy(alpha = 0.9f),
        topLeft = Offset(inner, inner),
        size = Size(w - inner * 2, h - inner * 2),
        style = Stroke(width = 0.8.dp.toPx())
    )

    // Bespoke corner ornaments
    val cornerSize = 14.dp.toPx()
    val corners = listOf(
        Offset(outer, outer) to Offset(1f, 1f),
        Offset(w - outer, outer) to Offset(-1f, 1f),
        Offset(outer, h - outer) to Offset(1f, -1f),
        Offset(w - outer, h - outer) to Offset(-1f, -1f)
    )
    corners.forEach { (pt, dir) ->
        // Subtle filigree L-bracket hugging the inner corner
        val bracketLen = 11.dp.toPx()
        val bx = pt.x + dir.x * 3.5.dp.toPx()
        val by = pt.y + dir.y * 3.5.dp.toPx()
        drawLine(
            color = accent.copy(alpha = 0.45f),
            start = Offset(bx, by),
            end = Offset(bx + dir.x * bracketLen, by),
            strokeWidth = 0.85.dp.toPx()
        )
        drawLine(
            color = accent.copy(alpha = 0.45f),
            start = Offset(bx, by),
            end = Offset(bx, by + dir.y * bracketLen),
            strokeWidth = 0.85.dp.toPx()
        )
        when (editionStyle) {
            EditionStyle.IMPERIAL, EditionStyle.WORLD -> {
                // Classic diamond corner rosette
                val cx = pt.x + dir.x * cornerSize * 0.55f
                val cy = pt.y + dir.y * cornerSize * 0.55f
                val d = 4.dp.toPx()
                val p = Path().apply {
                    moveTo(cx, cy - d)
                    lineTo(cx + d, cy)
                    lineTo(cx, cy + d)
                    lineTo(cx - d, cy)
                    close()
                }
                drawPath(p, color = accent.copy(alpha = 0.72f))
            }
            EditionStyle.THEATRE -> {
                // Stepped theatrical proscenium corners
                drawRect(
                    color = accent.copy(alpha = 0.55f),
                    topLeft = Offset(
                        if (dir.x > 0) pt.x else pt.x - cornerSize * 0.55f,
                        if (dir.y > 0) pt.y else pt.y - cornerSize * 0.55f
                    ),
                    size = Size(cornerSize * 0.55f, cornerSize * 0.55f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            else -> {
                // Small delicate corner circle
                drawCircle(
                    color = accent.copy(alpha = 0.55f),
                    radius = 2.6.dp.toPx(),
                    center = Offset(pt.x + dir.x * 7.dp.toPx(), pt.y + dir.y * 7.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawEditionVignette(editionStyle: EditionStyle, accent: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)

    // Soft outer medallion ring
    drawCircle(
        color = accent.copy(alpha = 0.25f),
        radius = w * 0.44f,
        center = Offset(cx, cy),
        style = Stroke(width = 0.9.dp.toPx())
    )

    when (editionStyle) {
        EditionStyle.THEATRE -> {
            // Stylized theatrical curtain arch + star
            val arch = Path().apply {
                moveTo(w * 0.22f, h * 0.72f)
                quadraticTo(w * 0.22f, h * 0.24f, cx, h * 0.24f)
                quadraticTo(w * 0.78f, h * 0.24f, w * 0.78f, h * 0.72f)
            }
            drawPath(arch, color = accent.copy(alpha = 0.85f), style = stroke)
            drawLine(
                color = accent.copy(alpha = 0.85f),
                start = Offset(w * 0.16f, h * 0.72f),
                end = Offset(w * 0.84f, h * 0.72f),
                strokeWidth = 1.4.dp.toPx()
            )
            drawCircle(color = accent, radius = 3.dp.toPx(), center = Offset(cx, cy + h * 0.04f))
        }
        EditionStyle.BOTANICAL -> {
            // Minimal botanical sprig / olive stem
            drawLine(
                color = accent.copy(alpha = 0.85f),
                start = Offset(cx - w * 0.24f, cy + h * 0.18f),
                end = Offset(cx + w * 0.22f, cy - h * 0.18f),
                strokeWidth = 1.3.dp.toPx(),
                cap = StrokeCap.Round
            )
            listOf(
                Offset(cx - w * 0.10f, cy + h * 0.02f) to Offset(cx - w * 0.22f, cy - h * 0.10f),
                Offset(cx + w * 0.02f, cy - h * 0.04f) to Offset(cx - w * 0.06f, cy - h * 0.22f),
                Offset(cx + w * 0.06f, cy - h * 0.02f) to Offset(cx + w * 0.24f, cy + h * 0.02f),
                Offset(cx - w * 0.02f, cy + h * 0.06f) to Offset(cx + w * 0.12f, cy + h * 0.18f)
            ).forEach { (start, end) ->
                drawLine(color = accent.copy(alpha = 0.75f), start = start, end = end, strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        EditionStyle.ROMANTIC -> {
            // Fine starlight / compass rose
            val r = w * 0.28f
            val star = Path().apply {
                moveTo(cx, cy - r)
                quadraticTo(cx, cy, cx + r, cy)
                quadraticTo(cx, cy, cx, cy + r)
                quadraticTo(cx, cy, cx - r, cy)
                quadraticTo(cx, cy, cx, cy - r)
                close()
            }
            drawPath(star, color = accent.copy(alpha = 0.82f), style = stroke)
            drawCircle(color = accent, radius = 2.5.dp.toPx(), center = Offset(cx, cy))
        }
        EditionStyle.SCIENCE -> {
            // Ringed planet & scientific orbit
            drawOval(
                color = accent.copy(alpha = 0.80f),
                topLeft = Offset(cx - w * 0.34f, cy - h * 0.11f),
                size = Size(w * 0.68f, h * 0.22f),
                style = stroke
            )
            drawCircle(color = accent.copy(alpha = 0.85f), radius = w * 0.14f, center = Offset(cx, cy))
        }
        EditionStyle.WORLD -> {
            // Globe meridians & equator
            val gr = w * 0.26f
            drawCircle(color = accent.copy(alpha = 0.82f), radius = gr, center = Offset(cx, cy), style = stroke)
            drawOval(
                color = accent.copy(alpha = 0.65f),
                topLeft = Offset(cx - gr * 0.45f, cy - gr),
                size = Size(gr * 0.9f, gr * 2f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawLine(accent.copy(alpha = 0.72f), Offset(cx - gr, cy), Offset(cx + gr, cy), 1.dp.toPx())
        }
        else -> {
            // Classic open book crest
            val leftPage = Path().apply {
                moveTo(cx, h * 0.66f)
                quadraticTo(cx - w * 0.16f, h * 0.60f, w * 0.20f, h * 0.64f)
                lineTo(w * 0.20f, h * 0.34f)
                quadraticTo(cx - w * 0.16f, h * 0.30f, cx, h * 0.38f)
                close()
            }
            val rightPage = Path().apply {
                moveTo(cx, h * 0.66f)
                quadraticTo(cx + w * 0.16f, h * 0.60f, w * 0.80f, h * 0.64f)
                lineTo(w * 0.80f, h * 0.34f)
                quadraticTo(cx + w * 0.16f, h * 0.30f, cx, h * 0.38f)
                close()
            }
            drawPath(leftPage, color = accent.copy(alpha = 0.85f), style = stroke)
            drawPath(rightPage, color = accent.copy(alpha = 0.85f), style = stroke)
        }
    }
}

fun pageSurfaceBrush(palette: BookVisualPalette, isLeftPageInSpread: Boolean?): Brush = when (isLeftPageInSpread) {
    true -> Brush.horizontalGradient(
        0.0f to palette.paperBase,
        0.86f to palette.paperTop,
        0.965f to palette.paperEdge.copy(alpha = 0.55f),
        1.0f to palette.spineShadow.copy(alpha = if (palette.isDark) 0.58f else 0.24f)
    )
    false -> Brush.horizontalGradient(
        0.0f to palette.spineShadow.copy(alpha = if (palette.isDark) 0.52f else 0.20f),
        0.035f to palette.paperEdge.copy(alpha = 0.55f),
        0.14f to palette.paperTop,
        1.0f to palette.paperBase
    )
    null -> Brush.horizontalGradient(
        0.0f to palette.spineShadow.copy(alpha = if (palette.isDark) 0.26f else 0.09f),
        0.04f to palette.paperTop,
        0.96f to palette.paperTop,
        1.0f to palette.paperBase
    )
}
