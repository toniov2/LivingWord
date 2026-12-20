package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppPalette
import com.example.ui.theme.ExpressiveShapeStyle
import com.example.ui.theme.ReaderBackground
import com.example.ui.theme.ReaderFontFamily
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zhivoe_slovo_prefs")

enum class ReaderPageMode(val title: String, val shortTitle: String) {
    AUTO("Авто (2 стр. на планшете)", "Авто"),
    SINGLE("Одна страница", "1 стр."),
    SPREAD("Разворот книги", "2 стр.")
}

data class UserPreferences(
    val palette: AppPalette = AppPalette.TERRACOTTA,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val shapeStyle: ExpressiveShapeStyle = ExpressiveShapeStyle.CLASSIC_BOOK,
    val useDynamicColors: Boolean = false,
    val readerBackground: ReaderBackground = ReaderBackground.SEPIA,
    val readerFont: ReaderFontFamily = ReaderFontFamily.SERIF,
    val readerFontSizeSp: Float = 18f,
    val readerLineHeightMultiplier: Float = 1.54f,
    val readerParagraphSpacing: Float = 0.42f,
    val readerJustify: Boolean = true,
    val readerDimAlpha: Float = 0f,
    val readerPageMode: ReaderPageMode = ReaderPageMode.AUTO,
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val ttsSleepMinutes: Int = 0,
    val dailyGoalMinutes: Int = 20,
    val hasCompletedOnboarding: Boolean = false,
    val favoriteBookIds: Set<String> = emptySet(),
    val practicedTwisterCount: Int = 0,
    val accentBestStreak: Int = 0
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val PALETTE = stringPreferencesKey("palette")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SHAPE_STYLE = stringPreferencesKey("shape_style")
        val DYNAMIC_COLORS = booleanPreferencesKey("use_dynamic_colors")
        val READER_BG = stringPreferencesKey("reader_background")
        val READER_FONT = stringPreferencesKey("reader_font")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size")
        val READER_LINE_HEIGHT = floatPreferencesKey("reader_line_height")
        val READER_PARAGRAPH_SPACING = floatPreferencesKey("reader_paragraph_spacing")
        val READER_JUSTIFY = booleanPreferencesKey("reader_justify")
        val READER_DIM_ALPHA = floatPreferencesKey("reader_dim_alpha")
        val READER_PAGE_MODE = stringPreferencesKey("reader_page_mode")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val TTS_SLEEP_MINUTES = intPreferencesKey("tts_sleep_minutes")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("has_completed_onboarding")
        val FAVORITE_BOOK_IDS = stringSetPreferencesKey("favorite_book_ids")
        val PRACTICED_TWISTER_COUNT = intPreferencesKey("practiced_twister_count")
        val ACCENT_BEST_STREAK = intPreferencesKey("accent_best_streak")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            palette = prefs[Keys.PALETTE]?.let { runCatching { AppPalette.valueOf(it) }.getOrNull() }
                ?: AppPalette.TERRACOTTA,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            shapeStyle = prefs[Keys.SHAPE_STYLE]?.let { runCatching { ExpressiveShapeStyle.valueOf(it) }.getOrNull() }
                ?: ExpressiveShapeStyle.CLASSIC_BOOK,
            useDynamicColors = prefs[Keys.DYNAMIC_COLORS] ?: false,
            readerBackground = prefs[Keys.READER_BG]?.let { runCatching { ReaderBackground.valueOf(it) }.getOrNull() }
                ?: ReaderBackground.SEPIA,
            readerFont = prefs[Keys.READER_FONT]?.let { runCatching { ReaderFontFamily.valueOf(it) }.getOrNull() }
                ?: ReaderFontFamily.SERIF,
            readerFontSizeSp = (prefs[Keys.READER_FONT_SIZE] ?: 18f).coerceIn(14f, 28f),
            readerLineHeightMultiplier = (prefs[Keys.READER_LINE_HEIGHT] ?: 1.54f).coerceIn(1.25f, 2.0f),
            readerParagraphSpacing = (prefs[Keys.READER_PARAGRAPH_SPACING] ?: 0.42f).coerceIn(0.18f, 0.9f),
            readerJustify = prefs[Keys.READER_JUSTIFY] ?: true,
            readerDimAlpha = (prefs[Keys.READER_DIM_ALPHA] ?: 0f).coerceIn(0f, 0.55f),
            readerPageMode = prefs[Keys.READER_PAGE_MODE]?.let { runCatching { ReaderPageMode.valueOf(it) }.getOrNull() }
                ?: ReaderPageMode.AUTO,
            ttsRate = (prefs[Keys.TTS_RATE] ?: 1.0f).coerceIn(0.5f, 1.75f),
            ttsPitch = (prefs[Keys.TTS_PITCH] ?: 1.0f).coerceIn(0.8f, 1.25f),
            ttsSleepMinutes = (prefs[Keys.TTS_SLEEP_MINUTES] ?: 0).coerceIn(0, 90),
            dailyGoalMinutes = (prefs[Keys.DAILY_GOAL_MINUTES] ?: 20).coerceIn(5, 120),
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            favoriteBookIds = prefs[Keys.FAVORITE_BOOK_IDS] ?: emptySet(),
            practicedTwisterCount = prefs[Keys.PRACTICED_TWISTER_COUNT] ?: 0,
            accentBestStreak = prefs[Keys.ACCENT_BEST_STREAK] ?: 0
        )
    }

    suspend fun setPalette(palette: AppPalette) = context.dataStore.edit { it[Keys.PALETTE] = palette.name }
    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setShapeStyle(style: ExpressiveShapeStyle) = context.dataStore.edit { it[Keys.SHAPE_STYLE] = style.name }
    suspend fun setDynamicColors(enabled: Boolean) = context.dataStore.edit { it[Keys.DYNAMIC_COLORS] = enabled }
    suspend fun setReaderBackground(bg: ReaderBackground) = context.dataStore.edit { it[Keys.READER_BG] = bg.name }
    suspend fun setReaderFont(font: ReaderFontFamily) = context.dataStore.edit { it[Keys.READER_FONT] = font.name }
    suspend fun setReaderFontSize(sizeSp: Float) = context.dataStore.edit { it[Keys.READER_FONT_SIZE] = sizeSp.coerceIn(14f, 28f) }
    suspend fun setReaderLineHeight(mult: Float) = context.dataStore.edit { it[Keys.READER_LINE_HEIGHT] = mult.coerceIn(1.25f, 2.0f) }
    suspend fun setReaderParagraphSpacing(mult: Float) = context.dataStore.edit { it[Keys.READER_PARAGRAPH_SPACING] = mult.coerceIn(0.18f, 0.9f) }
    suspend fun setReaderJustify(justify: Boolean) = context.dataStore.edit { it[Keys.READER_JUSTIFY] = justify }
    suspend fun setReaderDimAlpha(alpha: Float) = context.dataStore.edit { it[Keys.READER_DIM_ALPHA] = alpha.coerceIn(0f, 0.55f) }
    suspend fun setReaderPageMode(mode: ReaderPageMode) = context.dataStore.edit { it[Keys.READER_PAGE_MODE] = mode.name }
    suspend fun setTtsRate(rate: Float) = context.dataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.5f, 1.75f) }
    suspend fun setTtsPitch(pitch: Float) = context.dataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.8f, 1.25f) }
    suspend fun setTtsSleepMinutes(minutes: Int) = context.dataStore.edit { it[Keys.TTS_SLEEP_MINUTES] = minutes.coerceIn(0, 90) }
    suspend fun setDailyGoalMinutes(minutes: Int) = context.dataStore.edit { it[Keys.DAILY_GOAL_MINUTES] = minutes.coerceIn(5, 120) }
    suspend fun setOnboardingCompleted(completed: Boolean) = context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }

    suspend fun toggleFavoriteBookId(bookId: String) = context.dataStore.edit { prefs ->
        val current = prefs[Keys.FAVORITE_BOOK_IDS] ?: emptySet()
        prefs[Keys.FAVORITE_BOOK_IDS] = if (bookId in current) current - bookId else current + bookId
    }

    suspend fun incrementTwisterCount() = context.dataStore.edit { prefs ->
        prefs[Keys.PRACTICED_TWISTER_COUNT] = (prefs[Keys.PRACTICED_TWISTER_COUNT] ?: 0) + 1
    }

    suspend fun updateAccentBestStreak(streak: Int) = context.dataStore.edit { prefs ->
        val prev = prefs[Keys.ACCENT_BEST_STREAK] ?: 0
        if (streak > prev) prefs[Keys.ACCENT_BEST_STREAK] = streak
    }
}
