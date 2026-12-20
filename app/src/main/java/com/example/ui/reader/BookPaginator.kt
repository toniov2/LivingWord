package com.example.ui.reader

import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

data class PageSegment(
    val paragraphIndex: Int,
    val text: String,
    val isDialogue: Boolean,
    val isContinuation: Boolean,
    val isDropCapCandidate: Boolean,
    val isLastOfParagraph: Boolean,
    val imageUrl: String? = null,
    val imageCaption: String? = null
)

sealed interface BookPageContent {
    data class TitlePage(val isFrontispieceLeft: Boolean = false) : BookPageContent
    data class BodyPage(
        val globalPageIndex: Int,
        val chapterIndex: Int,
        val chapterTitle: String,
        val isChapterStartPage: Boolean,
        val segments: List<PageSegment>
    ) : BookPageContent
    data object EndPage : BookPageContent
}

data class BookPage(
    val globalPageIndex: Int,
    val chapterIndex: Int,
    val chapterTitle: String,
    val isChapterStartPage: Boolean,
    val segments: List<PageSegment>
)

/**
 * High-speed Compose TextMeasurer pagination engine with Russian LocaleList("ru")
 * hyphenation so justified serif text never creates ugly white river gaps.
 */
object BookPaginator {

    private val RussianLocale = LocaleList("ru")

    fun paginateChapter(
        textMeasurer: TextMeasurer,
        chapterIndex: Int,
        chapterTitle: String,
        paragraphs: List<String>,
        baseTextStyle: TextStyle,
        pageContentWidthPx: Int,
        pageContentHeightPx: Int,
        chapterHeaderHeightPx: Int,
        paragraphSpacingPx: Int,
        dialogueSpacingPx: Int,
        firstLineIndentSp: Float = 20f
    ): List<BookPage> {
        if (paragraphs.isEmpty() || pageContentWidthPx <= 60 || pageContentHeightPx <= 80) {
            return listOf(
                BookPage(
                    globalPageIndex = 0,
                    chapterIndex = chapterIndex,
                    chapterTitle = chapterTitle,
                    isChapterStartPage = true,
                    segments = emptyList()
                )
            )
        }

        val localizedStyle = baseTextStyle.copy(localeList = RussianLocale)
        val pages = mutableListOf<BookPage>()
        var currentSegments = mutableListOf<PageSegment>()
        var isStartOfChapterPage = true
        var usedHeightPx = chapterHeaderHeightPx.coerceAtMost(pageContentHeightPx / 2)
        var dropCapAssigned = false

        fun flushPage() {
            pages += BookPage(
                globalPageIndex = pages.size,
                chapterIndex = chapterIndex,
                chapterTitle = chapterTitle,
                isChapterStartPage = isStartOfChapterPage,
                segments = currentSegments.toList()
            )
            currentSegments = mutableListOf()
            isStartOfChapterPage = false
            usedHeightPx = 0
        }

        val narrativeIndent = TextIndent(firstLine = firstLineIndentSp.sp)
        val noIndent = TextIndent.None

        paragraphs.forEachIndexed { pIdx, rawParagraph ->
            val trimmed = rawParagraph.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            // Handle inline book illustrations extracted from Wikisource
            if (trimmed.startsWith("[[ILLUST:") && trimmed.endsWith("]]")) {
                val payload = trimmed.removePrefix("[[ILLUST:").removeSuffix("]]")
                val sep = payload.indexOf('|')
                val imgUrl = (if (sep >= 0) payload.substring(0, sep) else payload).trim()
                val imgCaption = (if (sep >= 0) payload.substring(sep + 1) else "").trim()
                if (imgUrl.startsWith("https://")) {
                    val plateHeightPx = (pageContentHeightPx * 0.44f).toInt().coerceIn(180, (pageContentHeightPx * 0.70f).toInt())
                    val spacingBefore = if (currentSegments.isEmpty()) 0 else paragraphSpacingPx
                    if (currentSegments.isNotEmpty() && usedHeightPx + spacingBefore + plateHeightPx > pageContentHeightPx) {
                        flushPage()
                    }
                    currentSegments += PageSegment(
                        paragraphIndex = pIdx,
                        text = "",
                        isDialogue = false,
                        isContinuation = false,
                        isDropCapCandidate = false,
                        isLastOfParagraph = true,
                        imageUrl = imgUrl,
                        imageCaption = imgCaption.ifBlank { null }
                    )
                    usedHeightPx += (if (currentSegments.size > 1) paragraphSpacingPx else 0) + plateHeightPx
                    return@forEachIndexed
                }
            }

            val isDialogue = trimmed.startsWith("—") || trimmed.startsWith("–") || trimmed.startsWith("- ")
            var remaining = trimmed
            var isContinuation = false

            while (remaining.isNotEmpty()) {
                val availableHeight = pageContentHeightPx - usedHeightPx
                val minLineHeight = ceil(localizedStyle.lineHeight.value * 2.2f).toInt().coerceAtLeast(32)
                if (availableHeight < minLineHeight && currentSegments.isNotEmpty()) {
                    flushPage()
                    continue
                }

                val canUseDropCap = !dropCapAssigned &&
                    !isDialogue &&
                    !isContinuation &&
                    isStartOfChapterPage &&
                    remaining.length > 55 &&
                    remaining.first().isLetter()

                val spacingBefore = if (currentSegments.isEmpty()) {
                    0
                } else if (isDialogue) dialogueSpacingPx else paragraphSpacingPx

                val effectiveAvailable = (pageContentHeightPx - usedHeightPx - spacingBefore)
                    .coerceAtLeast(1)

                val pStyle = ParagraphStyle(
                    textAlign = if (trimmed.length < 52 && !isDialogue) TextAlign.Start else TextAlign.Justify,
                    textIndent = if (!isDialogue && !isContinuation && !canUseDropCap) narrativeIndent else noIndent,
                    hyphens = Hyphens.Auto,
                    lineBreak = LineBreak.Paragraph
                )

                val styledString = buildAnnotatedString {
                    pushStyle(pStyle)
                    append(remaining)
                    pop()
                }

                val measured = textMeasurer.measure(
                    text = styledString,
                    style = localizedStyle,
                    constraints = Constraints(maxWidth = pageContentWidthPx)
                )

                val extraDropCapPx = if (canUseDropCap) 10 else 0
                if (measured.size.height + extraDropCapPx <= effectiveAvailable) {
                    currentSegments += PageSegment(
                        paragraphIndex = pIdx,
                        text = remaining,
                        isDialogue = isDialogue,
                        isContinuation = isContinuation,
                        isDropCapCandidate = canUseDropCap,
                        isLastOfParagraph = true
                    )
                    if (canUseDropCap) dropCapAssigned = true
                    usedHeightPx += spacingBefore + measured.size.height + extraDropCapPx
                    remaining = ""
                } else {
                    var lastFittingLine = -1
                    for (lineIdx in 0 until measured.lineCount) {
                        val bottom = ceil(measured.getLineBottom(lineIdx)).toInt() + extraDropCapPx
                        if (bottom <= effectiveAvailable) {
                            lastFittingLine = lineIdx
                        } else {
                            break
                        }
                    }

                    if (lastFittingLine < 0) {
                        if (currentSegments.isNotEmpty()) {
                            flushPage()
                            continue
                        } else {
                            lastFittingLine = 0
                        }
                    }

                    val cutEnd = measured.getLineEnd(lastFittingLine, visibleEnd = true)
                        .coerceIn(1, remaining.length)

                    val fittingSlice = remaining.substring(0, cutEnd).trimEnd()
                    val leftover = remaining.substring(cutEnd).trimStart()

                    if (fittingSlice.isNotEmpty()) {
                        currentSegments += PageSegment(
                            paragraphIndex = pIdx,
                            text = fittingSlice,
                            isDialogue = isDialogue,
                            isContinuation = isContinuation,
                            isDropCapCandidate = canUseDropCap,
                            isLastOfParagraph = leftover.isEmpty()
                        )
                        if (canUseDropCap) dropCapAssigned = true
                    }

                    remaining = leftover
                    isContinuation = true
                    if (remaining.isNotEmpty()) {
                        flushPage()
                    } else {
                        val usedLineBottom = ceil(measured.getLineBottom(lastFittingLine)).toInt() + extraDropCapPx
                        usedHeightPx += spacingBefore + usedLineBottom
                    }
                }
            }
        }

        if (currentSegments.isNotEmpty() || pages.isEmpty()) {
            flushPage()
        }

        return pages
    }
}
