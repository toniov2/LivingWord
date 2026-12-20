package com.example.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import coil.compose.AsyncImage
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import coil.size.Precision
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.ReaderBackground

data class BookVisualPalette(
    val deskBg: Color,
    val deskAccent: Color,
    val coverBoard: Color,
    val coverBorder: Color,
    val paperTop: Color,
    val paperBase: Color,
    val paperEdge: Color,
    val paperEdgeDark: Color,
    val ink: Color,
    val mutedInk: Color,
    val ruleColor: Color,
    val accent: Color,
    val ttsHighlight: Color,
    val spineShadow: Color,
    val ribbonColor: Color,
    val isDark: Boolean
)

fun bookPaletteFor(resolvedBg: ReaderBackground): BookVisualPalette = when (resolvedBg) {
    ReaderBackground.PAPER -> BookVisualPalette(
        deskBg = Color(0xFFD5CAB7),
        deskAccent = Color(0xFFC4B79F),
        coverBoard = Color(0xFF473324),
        coverBorder = Color(0xFF312217),
        paperTop = Color(0xFFFFFDF8),
        paperBase = Color(0xFFFBF5EA),
        paperEdge = Color(0xFFE4D9C2),
        paperEdgeDark = Color(0xFFC9BA9E),
        ink = Color(0xFF211A14),
        mutedInk = Color(0xFF7B6B5A),
        ruleColor = Color(0xFFD6C8B0),
        accent = Color(0xFF9C3825),
        ttsHighlight = Color(0x28C8553D),
        spineShadow = Color(0xFF382A1E),
        ribbonColor = Color(0xFF91271F),
        isDark = false
    )
    ReaderBackground.SEPIA -> BookVisualPalette(
        deskBg = Color(0xFF332318),
        deskAccent = Color(0xFF483224),
        coverBoard = Color(0xFF26180F),
        coverBorder = Color(0xFF190F09),
        paperTop = Color(0xFFF7EEDB),
        paperBase = Color(0xFFEEDFC3),
        paperEdge = Color(0xFFD8C39C),
        paperEdgeDark = Color(0xFFB39B71),
        ink = Color(0xFF2D2014),
        mutedInk = Color(0xFF7A6146),
        ruleColor = Color(0xFFCEB78F),
        accent = Color(0xFF87351E),
        ttsHighlight = Color(0x30A85B28),
        spineShadow = Color(0xFF382411),
        ribbonColor = Color(0xFF8B241D),
        isDark = false
    )
    ReaderBackground.NIGHT -> BookVisualPalette(
        deskBg = Color(0xFF0E0D11),
        deskAccent = Color(0xFF17151D),
        coverBoard = Color(0xFF211C22),
        coverBorder = Color(0xFF110E12),
        paperTop = Color(0xFF1D1B22),
        paperBase = Color(0xFF16151B),
        paperEdge = Color(0xFF292630),
        paperEdgeDark = Color(0xFF0D0C10),
        ink = Color(0xFFE6DFD5),
        mutedInk = Color(0xFF90877D),
        ruleColor = Color(0xFF332F3A),
        accent = Color(0xFFE29D87),
        ttsHighlight = Color(0x33D97E62),
        spineShadow = Color(0xFF050407),
        ribbonColor = Color(0xFF9C463B),
        isDark = true
    )
    ReaderBackground.OLED -> BookVisualPalette(
        deskBg = Color(0xFF000000),
        deskAccent = Color(0xFF08080A),
        coverBoard = Color(0xFF141418),
        coverBorder = Color(0xFF0A0A0D),
        paperTop = Color(0xFF0A0A0D),
        paperBase = Color(0xFF060608),
        paperEdge = Color(0xFF18181E),
        paperEdgeDark = Color(0xFF020203),
        ink = Color(0xFFDDD7CE),
        mutedInk = Color(0xFF7D766F),
        ruleColor = Color(0xFF232229),
        accent = Color(0xFFE09F89),
        ttsHighlight = Color(0x38D97E62),
        spineShadow = Color(0xFF000000),
        ribbonColor = Color(0xFF8C3B31),
        isDark = true
    )
    ReaderBackground.AUTO -> bookPaletteFor(ReaderBackground.SEPIA)
}

/**
 * Renders the authentic classic Apple Books / iBooks iOS 6 open hardcover book shell:
 * outer binding cover lip, stacked paper page thickness edges on left and right,
 * and silk ribbon tassel peeking out of the spine.
 */
@Composable
fun OpenBookBindingShell(
    palette: BookVisualPalette,
    isSpread: Boolean,
    progressFraction: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val safeProgress = progressFraction.coerceIn(0f, 1f)
    val leftStackDp: Dp = if (isSpread) (5f + safeProgress * 7f).dp else (4f + safeProgress * 3f).dp
    val rightStackDp: Dp = if (isSpread) (5f + (1f - safeProgress) * 7f).dp else (5f + (1f - safeProgress) * 6f).dp

    Box(
        modifier = modifier
            .shadow(
                elevation = if (palette.isDark) 18.dp else 14.dp,
                shape = RoundedCornerShape(10.dp),
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.65f)
            )
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.coverBoard, palette.coverBorder)
                )
            )
            .drawBehind {
                // Subtle gold-tooled corner accents on outer leather binding lip
                val trim = Color(0xFFD6B478).copy(alpha = if (palette.isDark) 0.28f else 0.42f)
                val len = 16.dp.toPx()
                val pad = 3.dp.toPx()
                val stroke = 1.2.dp.toPx()
                drawLine(trim, Offset(pad, pad), Offset(pad + len, pad), stroke)
                drawLine(trim, Offset(pad, pad), Offset(pad, pad + len), stroke)
                drawLine(trim, Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), stroke)
                drawLine(trim, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), stroke)
                drawLine(trim, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), stroke)
                drawLine(trim, Offset(pad, size.height - pad), Offset(pad, size.height - pad - len), stroke)
                drawLine(trim, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - len, size.height - pad), stroke)
                drawLine(trim, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - len), stroke)
            }
            .padding(
                start = if (isSpread) 8.dp else 5.dp,
                end = if (isSpread) 8.dp else 5.dp,
                top = 4.dp,
                bottom = 8.dp
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(4.dp))
                .background(palette.paperEdge)
        ) {
            StackedPaperEdges(
                palette = palette,
                isLeftSide = true,
                modifier = Modifier
                    .width(leftStackDp)
                    .fillMaxHeight()
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(palette.paperBase)
            ) {
                content()

                if (isSpread) {
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(12.dp)
                            .height(22.dp)
                    ) {
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width, size.height)
                            lineTo(size.width / 2f, size.height - 5.dp.toPx())
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(path, color = palette.ribbonColor.copy(alpha = 0.88f))
                    }
                }
            }

            StackedPaperEdges(
                palette = palette,
                isLeftSide = false,
                modifier = Modifier
                    .width(rightStackDp)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun StackedPaperEdges(
    palette: BookVisualPalette,
    isLeftSide: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.horizontalGradient(
                colors = if (isLeftSide) {
                    listOf(palette.paperEdgeDark, palette.paperEdge, palette.paperTop)
                } else {
                    listOf(palette.paperTop, palette.paperEdge, palette.paperEdgeDark)
                }
            ),
            size = Size(w, h)
        )
        val lineCount = (w / 2.1.dp.toPx()).toInt().coerceIn(2, 6)
        val step = w / (lineCount + 1)
        for (i in 1..lineCount) {
            val x = step * i
            drawLine(
                color = palette.paperEdgeDark.copy(alpha = if (palette.isDark) 0.55f else 0.45f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 0.75.dp.toPx(),
                cap = StrokeCap.Butt
            )
        }
    }
}

private val RussianLocaleList = LocaleList("ru")

/**
 * Single crisp printed book page with running header, chapter opening ornament,
 * authentic non-stretching Drop Cap, justified Russian-hyphenated serif prose,
 * TTS paragraph highlight, and centered footer page number.
 */
@Composable
fun BookPageSheet(
    page: BookPage,
    bookTitle: String,
    author: String,
    displayPageNumber: Int,
    totalDisplayPages: Int,
    isLeftPageInSpread: Boolean?,
    isAiEnhanced: Boolean,
    palette: BookVisualPalette,
    fontFamily: FontFamily,
    baseTextStyle: TextStyle,
    paragraphSpacingDp: Dp,
    dialogueSpacingDp: Dp,
    activeTtsParagraphIndex: Int?,
    isTtsPlaying: Boolean,
    useJustify: Boolean = true,
    onParagraphTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pageBgBrush = remember(palette, isLeftPageInSpread) {
        pageSurfaceBrush(palette, isLeftPageInSpread)
    }

    val localizedStyle = remember(baseTextStyle, palette.ink) {
        baseTextStyle.copy(
            color = palette.ink,
            localeList = RussianLocaleList
        )
    }

    val startPadding = if (isLeftPageInSpread == false) 28.dp else 22.dp
    val endPadding = if (isLeftPageInSpread == true) 28.dp else 22.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBgBrush)
            .drawBehind {
                if (isLeftPageInSpread == true) {
                    drawLine(
                        color = palette.spineShadow.copy(alpha = if (palette.isDark) 0.65f else 0.28f),
                        start = Offset(size.width - 0.5f, 0f),
                        end = Offset(size.width - 0.5f, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                } else if (isLeftPageInSpread == false) {
                    drawLine(
                        color = Color.White.copy(alpha = if (palette.isDark) 0.05f else 0.35f),
                        start = Offset(1.dp.toPx(), 0f),
                        end = Offset(1.dp.toPx(), size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            .padding(start = startPadding, end = endPadding, top = 16.dp, bottom = 14.dp)
    ) {
        // Running Book Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            horizontalArrangement = if (isLeftPageInSpread == null) Arrangement.SpaceBetween else Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val headerText = when (isLeftPageInSpread) {
                true -> author.uppercase()
                false -> bookTitle.uppercase()
                null -> bookTitle.uppercase()
            }
            Text(
                text = headerText,
                fontFamily = LoraFontFamily,
                fontSize = 9.5.sp,
                letterSpacing = 1.5.sp,
                color = palette.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (isLeftPageInSpread == null) Modifier.weight(1f, fill = false) else Modifier
            )
            if (isLeftPageInSpread == null) {
                Text(
                    text = author.uppercase(),
                    fontFamily = LoraFontFamily,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.2.sp,
                    color = palette.mutedInk.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(top = 3.dp),
            thickness = 0.5.dp,
            color = palette.ruleColor.copy(alpha = 0.45f)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Main printable body area
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (page.isChapterStartPage) {
                ChapterOpeningHeader(
                    author = author,
                    chapterTitle = page.chapterTitle,
                    isAiEnhanced = isAiEnhanced,
                    palette = palette
                )
            }

            page.segments.forEachIndexed { idx, segment ->
                if (idx > 0) {
                    Spacer(
                        modifier = Modifier.height(
                            if (segment.isDialogue) dialogueSpacingDp else paragraphSpacingDp
                        )
                    )
                }

                if (segment.imageUrl != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .border(
                                    BorderStroke(0.9.dp, palette.ruleColor),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .background(palette.paperTop.copy(alpha = if (palette.isDark) 0.35f else 0.7f))
                                .padding(5.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val context = LocalContext.current
                            AsyncImage(
                                model = remember(segment.imageUrl) {
                                    ImageRequest.Builder(context)
                                        .data(segment.imageUrl)
                                        .size(820, 600)
                                        .precision(Precision.INEXACT)
                                        .crossfade(true)
                                        .build()
                                },
                                contentDescription = segment.imageCaption ?: "Иллюстрация из издания $bookTitle",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 90.dp, max = 210.dp)
                            )
                        }
                        if (!segment.imageCaption.isNullOrBlank()) {
                            Text(
                                text = segment.imageCaption,
                                fontFamily = LoraFontFamily,
                                fontStyle = FontStyle.Italic,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                color = palette.mutedInk,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    return@forEachIndexed
                }

                val isActiveTts = activeTtsParagraphIndex == segment.paragraphIndex && isTtsPlaying
                val highlightModifier = if (isActiveTts) {
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.ttsHighlight)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                } else {
                    Modifier
                }

                val noRipple = remember { MutableInteractionSource() }
                val tapModifier = if (isTtsPlaying) {
                    Modifier.clickable(
                        interactionSource = noRipple,
                        indication = null,
                        onClick = { onParagraphTap(segment.paragraphIndex) }
                    )
                } else {
                    Modifier
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(highlightModifier)
                        .then(tapModifier)
                ) {
                    if (segment.isDropCapCandidate && segment.text.length > 1) {
                        // Clean raised serif Drop Cap WITHOUT stretching line 1 gaps!
                        val firstChar = segment.text.first().uppercaseChar().toString()
                        val restText = segment.text.substring(1)
                        val dropCapAnnotated = buildAnnotatedString {
                            pushStyle(
                                ParagraphStyle(
                                    textAlign = TextAlign.Start,
                                    hyphens = Hyphens.Auto,
                                    lineBreak = LineBreak.Paragraph
                                )
                            )
                            pushStyle(
                                SpanStyle(
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (baseTextStyle.fontSize.value * 1.75f).sp,
                                    color = palette.accent,
                                    background = palette.accent.copy(alpha = if (palette.isDark) 0.14f else 0.07f)
                                )
                            )
                            append(firstChar)
                            pop()
                            append(restText)
                            pop()
                        }
                        Text(
                            text = dropCapAnnotated,
                            style = localizedStyle,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        val pStyle = ParagraphStyle(
                            textAlign = if (!useJustify || (segment.text.length < 52 && !segment.isDialogue)) {
                                TextAlign.Start
                            } else {
                                TextAlign.Justify
                            },
                            textIndent = if (!segment.isDialogue && !segment.isContinuation) {
                                TextIndent(firstLine = 20.sp)
                            } else {
                                TextIndent.None
                            },
                            hyphens = Hyphens.Auto,
                            lineBreak = LineBreak.Paragraph
                        )
                        val annotated = buildAnnotatedString {
                            pushStyle(pStyle)
                            append(segment.text)
                            pop()
                        }
                        Text(
                            text = annotated,
                            style = localizedStyle,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Running Book Footer with subtle flanking hairlines and centered page number
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.width(22.dp),
                thickness = 0.5.dp,
                color = palette.ruleColor.copy(alpha = 0.55f)
            )
            Text(
                text = if (isLeftPageInSpread == null) {
                    "  $displayPageNumber из $totalDisplayPages  "
                } else {
                    "  $displayPageNumber  "
                },
                fontFamily = LoraFontFamily,
                fontSize = 11.5.sp,
                color = palette.mutedInk,
                letterSpacing = 0.6.sp
            )
            HorizontalDivider(
                modifier = Modifier.width(22.dp),
                thickness = 0.5.dp,
                color = palette.ruleColor.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun ChapterOpeningHeader(
    author: String,
    chapterTitle: String,
    isAiEnhanced: Boolean,
    palette: BookVisualPalette
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "❦",
            fontSize = 13.sp,
            color = palette.accent.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = author.uppercase(),
            fontFamily = LoraFontFamily,
            fontSize = 9.5.sp,
            letterSpacing = 2.sp,
            color = palette.mutedInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = chapterTitle,
            fontFamily = LoraFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 25.sp,
            color = palette.ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(7.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            HorizontalDivider(
                modifier = Modifier.width(34.dp),
                thickness = 0.8.dp,
                color = palette.accent.copy(alpha = 0.55f)
            )
            Text(
                text = if (isAiEnhanced) "  ✦  " else "  ·  ",
                fontSize = 9.sp,
                color = palette.accent
            )
            HorizontalDivider(
                modifier = Modifier.width(34.dp),
                thickness = 0.8.dp,
                color = palette.accent.copy(alpha = 0.55f)
            )
        }
    }
}
