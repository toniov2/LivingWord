package com.example.data.tts

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

private const val TAG = "SpeechTtsController"

data class TtsUiState(
    val isReady: Boolean = false,
    val isRussianAvailable: Boolean = true,
    val isPlaying: Boolean = false,
    val currentParagraphIndex: Int = 0,
    val totalParagraphs: Int = 0,
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val statusMessage: String? = null
)

data class ExpressiveSpeechPhrase(
    val text: String,
    val pitchMultiplier: Float,
    val rateMultiplier: Float,
    val pauseAfterMs: Long
)

class SpeechTtsController(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pauseAdvanceToken = Any()

    private var tts: TextToSpeech? = null
    private var isInitializing: Boolean = false
    private var paragraphs: List<String> = emptyList()
    private var activeIndex: Int = 0
    private var activePhrases: List<ExpressiveSpeechPhrase> = emptyList()
    private var activePhraseIndex: Int = 0
    private var continueSequentially: Boolean = false
    private var utteranceCounter: Long = 0L
    private var currentUtteranceId: String? = null
    private var pendingAction: (() -> Unit)? = null

    private val _state = MutableStateFlow(TtsUiState())
    val state: StateFlow<TtsUiState> = _state.asStateFlow()

    /**
     * Warm up the TTS Binder connection after the first UI frame so cold launch stays instant.
     */
    fun preload() {
        ensureEngineInitialized()
    }

    private fun ensureEngineInitialized(onReadyAction: (() -> Unit)? = null) {
        if (_state.value.isReady && tts != null) {
            onReadyAction?.invoke()
            return
        }
        if (onReadyAction != null) {
            pendingAction = onReadyAction
        }
        if (isInitializing) return
        isInitializing = true

        tts = TextToSpeech(appContext) { status ->
            isInitializing = false
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val ruLocale = Locale.forLanguageTag("ru-RU")
                val langResult = engine.setLanguage(ruLocale)
                val russianOk = langResult != TextToSpeech.LANG_MISSING_DATA &&
                    langResult != TextToSpeech.LANG_NOT_SUPPORTED

                if (russianOk) {
                    runCatching {
                        val bestRuVoice = engine.voices
                            ?.filter { it.locale.language.equals("ru", ignoreCase = true) }
                            ?.sortedWith(
                                compareBy<android.speech.tts.Voice>(
                                    { if (it.isNetworkConnectionRequired) 1 else 0 },
                                    { -it.quality }
                                )
                            )
                            ?.firstOrNull()
                        if (bestRuVoice != null) {
                            engine.voice = bestRuVoice
                        }
                    }
                }

                engine.setSpeechRate(_state.value.speechRate)
                engine.setPitch(_state.value.pitch)
                engine.setOnUtteranceProgressListener(progressListener)

                _state.update {
                    it.copy(
                        isReady = true,
                        isRussianAvailable = russianOk,
                        statusMessage = if (!russianOk) {
                            "Русский голос TTS не найден. Установите пакет русского языка в настройках синтеза речи Android."
                        } else null
                    )
                }

                val action = pendingAction
                pendingAction = null
                if (action != null) {
                    mainHandler.post { action() }
                }
            } else {
                pendingAction = null
                Log.e(TAG, "TextToSpeech init failed with status=$status")
                _state.update {
                    it.copy(
                        isReady = false,
                        statusMessage = "Не удалось запустить движок озвучки (TTS) на устройстве."
                    )
                }
            }
        }
    }

    private val progressListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            if (utteranceId == null || utteranceId != currentUtteranceId) return
            val pIdx = utteranceId.substringAfter("p_", "").substringBefore("_").toIntOrNull()
            if (pIdx != null) {
                activeIndex = pIdx
                _state.update { it.copy(isPlaying = true, currentParagraphIndex = pIdx) }
            }
        }

        override fun onDone(utteranceId: String?) {
            if (utteranceId == null || utteranceId != currentUtteranceId) return
            if (!continueSequentially) {
                _state.update { it.copy(isPlaying = false) }
                return
            }
            val finishedPhrase = activePhrases.getOrNull(activePhraseIndex)
            val pauseMs = finishedPhrase?.pauseAfterMs ?: 180L
            mainHandler.removeCallbacksAndMessages(pauseAdvanceToken)
            mainHandler.postAtTime(
                {
                    if (continueSequentially) {
                        advanceToNextPhraseOrParagraph()
                    }
                },
                pauseAdvanceToken,
                android.os.SystemClock.uptimeMillis() + pauseMs
            )
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            if (utteranceId != null && utteranceId != currentUtteranceId) return
            continueSequentially = false
            _state.update {
                it.copy(
                    isPlaying = false,
                    statusMessage = "Ошибка озвучки абзаца. Проверьте голосовой пакет в системе."
                )
            }
        }

        override fun onError(utteranceId: String?, errorCode: Int) {
            if (utteranceId != null && utteranceId != currentUtteranceId) return
            continueSequentially = false
            _state.update {
                it.copy(
                    isPlaying = false,
                    statusMessage = "Не удалось озвучить текст (код $errorCode)."
                )
            }
        }
    }

    fun setParagraphs(newParagraphs: List<String>, resetIndex: Boolean = false) {
        val wasPlaying = _state.value.isPlaying
        paragraphs = newParagraphs
        if (resetIndex) {
            activeIndex = 0
            activePhrases = emptyList()
            activePhraseIndex = 0
            stop()
        } else {
            activeIndex = activeIndex.coerceIn(0, (newParagraphs.size - 1).coerceAtLeast(0))
            if (wasPlaying) stop()
        }
        _state.update {
            it.copy(
                totalParagraphs = newParagraphs.size,
                currentParagraphIndex = activeIndex
            )
        }
    }

    fun playFrom(index: Int = activeIndex) {
        if (paragraphs.isEmpty()) return
        val clamped = index.coerceIn(0, paragraphs.lastIndex)
        activeIndex = clamped
        activePhraseIndex = 0
        continueSequentially = true
        if (!_state.value.isReady || tts == null) {
            _state.update { it.copy(statusMessage = null, currentParagraphIndex = clamped) }
            ensureEngineInitialized {
                if (continueSequentially) {
                    speakParagraphInternal(activeIndex, phraseStartIdx = 0)
                }
            }
            return
        }
        _state.update { it.copy(statusMessage = null) }
        speakParagraphInternal(clamped, phraseStartIdx = 0)
    }

    fun togglePlayPause() {
        if (_state.value.isPlaying) {
            pause()
        } else {
            playFrom(activeIndex)
        }
    }

    fun pause() {
        continueSequentially = false
        pendingAction = null
        mainHandler.removeCallbacksAndMessages(pauseAdvanceToken)
        currentUtteranceId = null
        tts?.stop()
        _state.update { it.copy(isPlaying = false) }
    }

    fun stop() {
        continueSequentially = false
        pendingAction = null
        mainHandler.removeCallbacksAndMessages(pauseAdvanceToken)
        currentUtteranceId = null
        tts?.stop()
        _state.update { it.copy(isPlaying = false) }
    }

    fun skipNext() {
        if (paragraphs.isEmpty()) return
        val next = (activeIndex + 1).coerceAtMost(paragraphs.lastIndex)
        if (_state.value.isPlaying) {
            playFrom(next)
        } else {
            activeIndex = next
            activePhraseIndex = 0
            _state.update { it.copy(currentParagraphIndex = next) }
        }
    }

    fun skipPrevious() {
        if (paragraphs.isEmpty()) return
        val prev = (activeIndex - 1).coerceAtLeast(0)
        if (_state.value.isPlaying) {
            playFrom(prev)
        } else {
            activeIndex = prev
            activePhraseIndex = 0
            _state.update { it.copy(currentParagraphIndex = prev) }
        }
    }

    fun setRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 1.75f)
        tts?.setSpeechRate(clamped)
        _state.update { it.copy(speechRate = clamped) }
        if (_state.value.isPlaying) {
            speakParagraphInternal(activeIndex, phraseStartIdx = activePhraseIndex)
        }
    }

    fun setPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.8f, 1.25f)
        tts?.setPitch(clamped)
        _state.update { it.copy(pitch = clamped) }
    }

    fun speakPreviewSample(sample: String = "Здравствуйте! Так звучит живая и выразительная русская речь.") {
        speakOneShot(sample, rate = _state.value.speechRate)
    }

    /**
     * Speaks a single utterance (e.g., tongue twister, stress quiz word, or translated phrase)
     * without overwriting the saved book reading speed.
     */
    fun speakOneShot(text: String, rate: Float? = null) {
        val clean = sanitizeForSpeech(text)
        if (clean.isEmpty()) return
        continueSequentially = false
        mainHandler.removeCallbacksAndMessages(pauseAdvanceToken)

        val executeSpeak = {
            val engine = tts
            if (engine != null && _state.value.isReady) {
                val id = "oneshot_${++utteranceCounter}"
                currentUtteranceId = id
                val effectiveRate = (rate ?: _state.value.speechRate).coerceIn(0.5f, 1.75f)
                engine.stop()
                engine.setSpeechRate(effectiveRate)
                engine.setPitch(_state.value.pitch)
                engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
            }
        }

        if (!_state.value.isReady || tts == null) {
            ensureEngineInitialized(executeSpeak)
        } else {
            executeSpeak()
        }
    }

    private fun advanceToNextPhraseOrParagraph() {
        val nextPhraseIdx = activePhraseIndex + 1
        if (nextPhraseIdx < activePhrases.size) {
            activePhraseIndex = nextPhraseIdx
            speakCurrentPhrase()
        } else {
            val nextParagraph = activeIndex + 1
            if (nextParagraph < paragraphs.size) {
                speakParagraphInternal(nextParagraph, phraseStartIdx = 0)
            } else {
                continueSequentially = false
                currentUtteranceId = null
                _state.update { it.copy(isPlaying = false) }
            }
        }
    }

    private fun speakParagraphInternal(index: Int, phraseStartIdx: Int) {
        var cursor = index
        while (cursor < paragraphs.size) {
            val raw = paragraphs[cursor].trim()
            if (raw.isNotEmpty() && !raw.startsWith("[[ILLUST:")) {
                val phrases = splitIntoExpressivePhrases(raw)
                if (phrases.isNotEmpty()) {
                    activeIndex = cursor
                    activePhrases = phrases
                    activePhraseIndex = phraseStartIdx.coerceIn(0, phrases.lastIndex)
                    speakCurrentPhrase()
                    return
                }
            }
            if (!continueSequentially) {
                _state.update { it.copy(isPlaying = false) }
                return
            }
            cursor++
        }
        continueSequentially = false
        currentUtteranceId = null
        _state.update { it.copy(isPlaying = false) }
    }

    private fun speakCurrentPhrase() {
        val engine = tts ?: return
        val phrase = activePhrases.getOrNull(activePhraseIndex) ?: return
        val id = "p_${activeIndex}_ph_${activePhraseIndex}_${++utteranceCounter}"
        currentUtteranceId = id

        val modulatedRate = (_state.value.speechRate * phrase.rateMultiplier).coerceIn(0.5f, 1.85f)
        val modulatedPitch = (_state.value.pitch * phrase.pitchMultiplier).coerceIn(0.75f, 1.35f)

        _state.update { it.copy(isPlaying = true, currentParagraphIndex = activeIndex) }
        engine.setSpeechRate(modulatedRate)
        engine.setPitch(modulatedPitch)
        engine.speak(phrase.text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    fun release() {
        continueSequentially = false
        pendingAction = null
        mainHandler.removeCallbacksAndMessages(null)
        currentUtteranceId = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    companion object {
        private val FOOTNOTE_REGEX = Regex("\\[\\s*(?:\\d+|прим\\.?\\s*\\d*|комм\\.?\\s*\\d*|ред\\.?|править)\\s*]", RegexOption.IGNORE_CASE)
        private val DECORATIVE_SYMBOLS_REGEX = Regex("[✦❦*◆◇•]+")
        private val SENTENCE_SPLIT_REGEX = Regex("(?<=[.!?…])\\s+(?=[А-ЯЁA-Z«\"—–\\-\\d])")
        private val CLAUSE_BREAK_REGEX = Regex("(?<=[;:])\\s+|,\\s+(?=но\\s+|однако\\s+|чтобы\\s+|потому\\s+что\\s+|когда\\s+)")

        fun sanitizeForSpeech(raw: String): String {
            return raw
                .replace(Regex("\\[\\[ILLUST:[^\\]]+]]"), " ")
                .replace(FOOTNOTE_REGEX, " ")
                .replace(DECORATIVE_SYMBOLS_REGEX, " ")
                .replace('\u00A0', ' ')
                .replace(Regex("(?<=\\d)\\s+г\\."), " года")
                .replace(Regex("\\bт\\.\\s*е\\.", RegexOption.IGNORE_CASE), "то есть")
                .replace(Regex("\\bт\\.\\s*д\\.", RegexOption.IGNORE_CASE), "так далее")
                .replace(Regex("\\bт\\.\\s*п\\.", RegexOption.IGNORE_CASE), "тому подобное")
                .replace(Regex("\\bг-н\\b", RegexOption.IGNORE_CASE), "господин")
                .replace(Regex("\\bг-жа\\b", RegexOption.IGNORE_CASE), "госпожа")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        /**
         * Splits a paragraph into natural spoken phrases with punctuation-aware intonation
         * (questions rise warmly, exclamations brighten, ellipses soften and pause, dialogue lifts).
         */
        fun splitIntoExpressivePhrases(rawParagraph: String): List<ExpressiveSpeechPhrase> {
            val trimmed = rawParagraph.trim()
            val isDialogueStart = trimmed.startsWith("—") || trimmed.startsWith("–") || trimmed.startsWith("- ")
            val clean = sanitizeForSpeech(trimmed)
                .removePrefix("—")
                .removePrefix("–")
                .trim()
            if (clean.isEmpty()) return emptyList()

            val sentences = clean.split(SENTENCE_SPLIT_REGEX)
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            val result = mutableListOf<ExpressiveSpeechPhrase>()
            sentences.forEachIndexed { sIdx, sentence ->
                val subClauses = if (sentence.length > 145) {
                    sentence.split(CLAUSE_BREAK_REGEX).map { it.trim() }.filter { it.isNotEmpty() }
                } else {
                    listOf(sentence)
                }

                subClauses.forEachIndexed { cIdx, clause ->
                    val isEndOfSentence = cIdx == subClauses.lastIndex
                    val isLastOverall = sIdx == sentences.lastIndex && isEndOfSentence
                    val isDialogue = isDialogueStart && sIdx == 0 && cIdx == 0
                    val lastChar = clause.lastOrNull()

                    val (pitchMult, rateMult, basePause) = when {
                        clause.endsWith("?!") || clause.endsWith("!?") -> Triple(1.09f, 1.03f, 290L)
                        lastChar == '?' -> Triple(1.08f, 0.97f, 280L)
                        lastChar == '!' -> Triple(1.06f, 1.04f, 250L)
                        clause.endsWith("…") || clause.endsWith("...") -> Triple(0.95f, 0.89f, 360L)
                        !isEndOfSentence -> Triple(if (isDialogue) 1.03f else 1.00f, 1.00f, 120L)
                        isDialogue -> Triple(1.03f, 1.02f, 230L)
                        else -> Triple(0.99f, 1.00f, 240L)
                    }

                    val finalPause = if (isLastOverall) (basePause + 80L) else basePause
                    result += ExpressiveSpeechPhrase(
                        text = clause,
                        pitchMultiplier = pitchMult,
                        rateMultiplier = rateMult,
                        pauseAfterMs = finalPause
                    )
                }
            }
            return result
        }
    }
}
