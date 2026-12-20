package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class AppPalette(val title: String, val subtitle: String, val previewPrimary: Color, val previewSecondary: Color, val previewTertiary: Color) {
    TERRACOTTA(
        title = "Терракота",
        subtitle = "Тёплый крем и обожжённая глина",
        previewPrimary = Color(0xFFC8553D),
        previewSecondary = Color(0xFF2F6F64),
        previewTertiary = Color(0xFFE0A458)
    ),
    EMERALD(
        title = "Изумруд",
        subtitle = "Ботанический зелёный и мёд",
        previewPrimary = Color(0xFF1E6F5C),
        previewSecondary = Color(0xFFCC704B),
        previewTertiary = Color(0xFF4B6B94)
    ),
    INDIGO(
        title = "Индиго",
        subtitle = "Петербургские сумерки и янтарь",
        previewPrimary = Color(0xFF3E4C9A),
        previewSecondary = Color(0xFFBF6D43),
        previewTertiary = Color(0xFF3D8B82)
    ),
    AMBER(
        title = "Янтарь",
        subtitle = "Солнечная охра и эспрессо",
        previewPrimary = Color(0xFFB56E18),
        previewSecondary = Color(0xFF6B4E71),
        previewTertiary = Color(0xFF2E7D6F)
    ),
    LAVENDER(
        title = "Лаванда",
        subtitle = "Вечерний вереск и коралл",
        previewPrimary = Color(0xFF7B4B94),
        previewSecondary = Color(0xFFD16666),
        previewTertiary = Color(0xFF3A7D7C)
    ),
    SAGE(
        title = "Шалфей",
        subtitle = "Тихий сад и тёплый песок",
        previewPrimary = Color(0xFF4F6F52),
        previewSecondary = Color(0xFFA97142),
        previewTertiary = Color(0xFF5D7B93)
    ),
    SLATE(
        title = "Графит",
        subtitle = "Морская сталь и бронза",
        previewPrimary = Color(0xFF335C67),
        previewSecondary = Color(0xFFB56B45),
        previewTertiary = Color(0xFF7E6B8F)
    ),
    ROSE(
        title = "Роза",
        subtitle = "Бархат заката и сливки",
        previewPrimary = Color(0xFFA8425E),
        previewSecondary = Color(0xFF496A81),
        previewTertiary = Color(0xFFC48B3F)
    )
}

enum class ThemeMode(val title: String) {
    SYSTEM("Системный"),
    LIGHT("Светлый"),
    DARK("Ночной")
}

enum class ReaderBackground(
    val title: String,
    val outerBg: Color,
    val surface: Color,
    val onSurface: Color,
    val muted: Color,
    val highlight: Color
) {
    AUTO("Авто", Color(0xFF121116), Color(0xFF1A1820), Color(0xFFECE5DA), Color(0xFF9F968B), Color(0xFF332722)),
    PAPER("Бумага", Color(0xFFEDE4D4), Color(0xFFFFFBF3), Color(0xFF231D18), Color(0xFF6E6055), Color(0xFFFFE5CC)),
    SEPIA("Сепия", Color(0xFFE5D4BC), Color(0xFFF4E8D4), Color(0xFF332619), Color(0xFF78624B), Color(0xFFE6C99E)),
    NIGHT("Ночь", Color(0xFF121116), Color(0xFF1B1921), Color(0xFFECE5DA), Color(0xFFA39A8F), Color(0xFF362923)),
    OLED("OLED", Color(0xFF000000), Color(0xFF0A0A0C), Color(0xFFE5DFD8), Color(0xFF9A928A), Color(0xFF261D17));

    fun resolve(isDarkTheme: Boolean): ReaderBackground = when (this) {
        AUTO -> if (isDarkTheme) NIGHT else PAPER
        else -> this
    }
}

val TerracottaLight = lightColorScheme(
    primary = Color(0xFFC8553D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD2),
    onPrimaryContainer = Color(0xFF410D03),
    secondary = Color(0xFF2F6F64),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB9EFE3),
    onSecondaryContainer = Color(0xFF042620),
    tertiary = Color(0xFF9E6B24),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE0B2),
    onTertiaryContainer = Color(0xFF331F00),
    background = Color(0xFFFFF8F3),
    onBackground = Color(0xFF231916),
    surface = Color(0xFFFFF8F3),
    onSurface = Color(0xFF231916),
    surfaceVariant = Color(0xFFF5E3DB),
    onSurfaceVariant = Color(0xFF56433D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1EA),
    surfaceContainer = Color(0xFFFAEAE2),
    surfaceContainerHigh = Color(0xFFF4E2D9),
    surfaceContainerHighest = Color(0xFFEEDBD1),
    outline = Color(0xFF8A726A),
    outlineVariant = Color(0xFFDCC1B7)
)

val TerracottaDark = darkColorScheme(
    primary = Color(0xFFFFB4A3),
    onPrimary = Color(0xFF5F1A0A),
    primaryContainer = Color(0xFF8E2F1B),
    onPrimaryContainer = Color(0xFFFFDAD2),
    secondary = Color(0xFF97D5C7),
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF15564C),
    onSecondaryContainer = Color(0xFFB9EFE3),
    tertiary = Color(0xFFF4BF71),
    onTertiary = Color(0xFF4C2E00),
    tertiaryContainer = Color(0xFF70480D),
    onTertiaryContainer = Color(0xFFFFE0B2),
    background = Color(0xFF191210),
    onBackground = Color(0xFFF2DFD9),
    surface = Color(0xFF191210),
    onSurface = Color(0xFFF2DFD9),
    surfaceVariant = Color(0xFF44332D),
    onSurfaceVariant = Color(0xFFD7C2B9),
    surfaceContainerLowest = Color(0xFF130D0B),
    surfaceContainerLow = Color(0xFF221A17),
    surfaceContainer = Color(0xFF271E1B),
    surfaceContainerHigh = Color(0xFF322723),
    surfaceContainerHighest = Color(0xFF3D312C),
    outline = Color(0xFFA18B83),
    outlineVariant = Color(0xFF53413B)
)

val EmeraldLight = lightColorScheme(
    primary = Color(0xFF1E6F5C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA9F2DC),
    onPrimaryContainer = Color(0xFF002119),
    secondary = Color(0xFFBA5D3B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBCF),
    onSecondaryContainer = Color(0xFF3E1302),
    tertiary = Color(0xFF4B6B94),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD4E3FF),
    onTertiaryContainer = Color(0xFF052040),
    background = Color(0xFFF5FBF7),
    onBackground = Color(0xFF171D1A),
    surface = Color(0xFFF5FBF7),
    onSurface = Color(0xFF171D1A),
    surfaceVariant = Color(0xFFDAE6E0),
    onSurfaceVariant = Color(0xFF404D47),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF6F0),
    surfaceContainer = Color(0xFFE5F0EA),
    surfaceContainerHigh = Color(0xFFDCEAE2),
    surfaceContainerHighest = Color(0xFFD3E3DA),
    outline = Color(0xFF6F7E77),
    outlineVariant = Color(0xFFBFCAC4)
)

val EmeraldDark = darkColorScheme(
    primary = Color(0xFF8CD5BF),
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF005242),
    onPrimaryContainer = Color(0xFFA9F2DC),
    secondary = Color(0xFFFFB59C),
    onSecondary = Color(0xFF5C2109),
    secondaryContainer = Color(0xFF883C20),
    onSecondaryContainer = Color(0xFFFFDBCF),
    tertiary = Color(0xFFB2CAFA),
    onTertiary = Color(0xFF173157),
    tertiaryContainer = Color(0xFF334C74),
    onTertiaryContainer = Color(0xFFD4E3FF),
    background = Color(0xFF101513),
    onBackground = Color(0xFFE0E9E4),
    surface = Color(0xFF101513),
    onSurface = Color(0xFFE0E9E4),
    surfaceVariant = Color(0xFF31403A),
    onSurfaceVariant = Color(0xFFBCCBC4),
    surfaceContainerLowest = Color(0xFF0B100E),
    surfaceContainerLow = Color(0xFF181F1C),
    surfaceContainer = Color(0xFF1C2421),
    surfaceContainerHigh = Color(0xFF262F2B),
    surfaceContainerHighest = Color(0xFF313B36),
    outline = Color(0xFF87968E),
    outlineVariant = Color(0xFF3F4E47)
)

val IndigoLight = lightColorScheme(
    primary = Color(0xFF3E4C9A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDE1FF),
    onPrimaryContainer = Color(0xFF071554),
    secondary = Color(0xFFBF6D43),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCCB),
    onSecondaryContainer = Color(0xFF3F1602),
    tertiary = Color(0xFF2F7D75),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB2EFE7),
    onTertiaryContainer = Color(0xFF002421),
    background = Color(0xFFF7F8FD),
    onBackground = Color(0xFF191B24),
    surface = Color(0xFFF7F8FD),
    onSurface = Color(0xFF191B24),
    surfaceVariant = Color(0xFFE1E2F0),
    onSurfaceVariant = Color(0xFF454656),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F2FA),
    surfaceContainer = Color(0xFFE9ECF6),
    surfaceContainerHigh = Color(0xFFE1E5F0),
    surfaceContainerHighest = Color(0xFFD8DDEA),
    outline = Color(0xFF757688),
    outlineVariant = Color(0xFFC5C6D7)
)

val IndigoDark = darkColorScheme(
    primary = Color(0xFFB8C3FF),
    onPrimary = Color(0xFF13226F),
    primaryContainer = Color(0xFF273580),
    onPrimaryContainer = Color(0xFFDDE1FF),
    secondary = Color(0xFFFFB690),
    onSecondary = Color(0xFF5D2608),
    secondaryContainer = Color(0xFF8C4521),
    onSecondaryContainer = Color(0xFFFFDCCB),
    tertiary = Color(0xFF93D4CC),
    onTertiary = Color(0xFF003732),
    tertiaryContainer = Color(0xFF145952),
    onTertiaryContainer = Color(0xFFB2EFE7),
    background = Color(0xFF11131B),
    onBackground = Color(0xFFE3E5F0),
    surface = Color(0xFF11131B),
    onSurface = Color(0xFFE3E5F0),
    surfaceVariant = Color(0xFF333647),
    onSurfaceVariant = Color(0xFFC4C6D7),
    surfaceContainerLowest = Color(0xFF0C0D14),
    surfaceContainerLow = Color(0xFF191B25),
    surfaceContainer = Color(0xFF1D202B),
    surfaceContainerHigh = Color(0xFF282A36),
    surfaceContainerHighest = Color(0xFF333644),
    outline = Color(0xFF8E90A2),
    outlineVariant = Color(0xFF424455)
)

val AmberLight = lightColorScheme(
    primary = Color(0xFFB56E18),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDFB4),
    onPrimaryContainer = Color(0xFF361D00),
    secondary = Color(0xFF6B4E71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6D9FA),
    onSecondaryContainer = Color(0xFF2B1130),
    tertiary = Color(0xFF2E7D6F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB3F0E2),
    onTertiaryContainer = Color(0xFF00231D),
    background = Color(0xFFFFF9F0),
    onBackground = Color(0xFF221B11),
    surface = Color(0xFFFFF9F0),
    onSurface = Color(0xFF221B11),
    surfaceVariant = Color(0xFFF3E2C8),
    onSurfaceVariant = Color(0xFF534532),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDF3E5),
    surfaceContainer = Color(0xFFF7ECDC),
    surfaceContainerHigh = Color(0xFFF0E4D2),
    surfaceContainerHighest = Color(0xFFE8DAC6),
    outline = Color(0xFF86755E),
    outlineVariant = Color(0xFFD6C4A9)
)

val AmberDark = darkColorScheme(
    primary = Color(0xFFFBB967),
    onPrimary = Color(0xFF4E2B00),
    primaryContainer = Color(0xFF7B4806),
    onPrimaryContainer = Color(0xFFFFDFB4),
    secondary = Color(0xFFDABCE0),
    onSecondary = Color(0xFF3D2242),
    secondaryContainer = Color(0xFF543759),
    onSecondaryContainer = Color(0xFFF6D9FA),
    tertiary = Color(0xFF93D4C6),
    onTertiary = Color(0xFF00382F),
    tertiaryContainer = Color(0xFF14594E),
    onTertiaryContainer = Color(0xFFB3F0E2),
    background = Color(0xFF18130B),
    onBackground = Color(0xFFEFE2D0),
    surface = Color(0xFF18130B),
    onSurface = Color(0xFFEFE2D0),
    surfaceVariant = Color(0xFF433726),
    onSurfaceVariant = Color(0xFFD6C5AE),
    surfaceContainerLowest = Color(0xFF120D07),
    surfaceContainerLow = Color(0xFF211B12),
    surfaceContainer = Color(0xFF261F16),
    surfaceContainerHigh = Color(0xFF31291F),
    surfaceContainerHighest = Color(0xFF3C3428),
    outline = Color(0xFF9F8F79),
    outlineVariant = Color(0xFF504230)
)

val LavenderLight = lightColorScheme(
    primary = Color(0xFF7B4B94),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF3DAFF),
    onPrimaryContainer = Color(0xFF2D0A41),
    secondary = Color(0xFFC4555D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDADE),
    onSecondaryContainer = Color(0xFF40000F),
    tertiary = Color(0xFF327C7A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB4EFEA),
    onTertiaryContainer = Color(0xFF002423),
    background = Color(0xFFFDF7FF),
    onBackground = Color(0xFF1E1922),
    surface = Color(0xFFFDF7FF),
    onSurface = Color(0xFF1E1922),
    surfaceVariant = Color(0xFFECDEF1),
    onSurfaceVariant = Color(0xFF4D4253),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F0FA),
    surfaceContainer = Color(0xFFF1E8F4),
    surfaceContainerHigh = Color(0xFFEBE0EE),
    surfaceContainerHighest = Color(0xFFE3D7E8),
    outline = Color(0xFF7F7286),
    outlineVariant = Color(0xFFCFC0D6)
)

val LavenderDark = darkColorScheme(
    primary = Color(0xFFE1B5FA),
    onPrimary = Color(0xFF451B5C),
    primaryContainer = Color(0xFF61327A),
    onPrimaryContainer = Color(0xFFF3DAFF),
    secondary = Color(0xFFFFB2B7),
    onSecondary = Color(0xFF5E1620),
    secondaryContainer = Color(0xFF8B2E38),
    onSecondaryContainer = Color(0xFFFFDADE),
    tertiary = Color(0xFF94D4CE),
    onTertiary = Color(0xFF003735),
    tertiaryContainer = Color(0xFF155A57),
    onTertiaryContainer = Color(0xFFB4EFEA),
    background = Color(0xFF151118),
    onBackground = Color(0xFFE9E0EE),
    surface = Color(0xFF151118),
    onSurface = Color(0xFFE9E0EE),
    surfaceVariant = Color(0xFF3E3345),
    onSurfaceVariant = Color(0xFFCFBFDA),
    surfaceContainerLowest = Color(0xFF100C13),
    surfaceContainerLow = Color(0xFF1E1922),
    surfaceContainer = Color(0xFF231D27),
    surfaceContainerHigh = Color(0xFF2E2733),
    surfaceContainerHighest = Color(0xFF39313F),
    outline = Color(0xFF998AA2),
    outlineVariant = Color(0xFF4B3F52)
)

val SageLight = lightColorScheme(
    primary = Color(0xFF4F6F52),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1E8D0),
    onPrimaryContainer = Color(0xFF0E2010),
    secondary = Color(0xFF9A663A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCC2),
    onSecondaryContainer = Color(0xFF331B04),
    tertiary = Color(0xFF476985),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD1E4FA),
    onTertiaryContainer = Color(0xFF031F36),
    background = Color(0xFFF6FAF4),
    onBackground = Color(0xFF1A1D19),
    surface = Color(0xFFF6FAF4),
    onSurface = Color(0xFF1A1D19),
    surfaceVariant = Color(0xFFDFE5DB),
    onSurfaceVariant = Color(0xFF444B42),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F5ED),
    surfaceContainer = Color(0xFFE8EFE5),
    surfaceContainerHigh = Color(0xFFE0E8DC),
    surfaceContainerHighest = Color(0xFFD8E1D4),
    outline = Color(0xFF737C71),
    outlineVariant = Color(0xFFC2CBBF)
)

val SageDark = darkColorScheme(
    primary = Color(0xFFB5D1B3),
    onPrimary = Color(0xFF213622),
    primaryContainer = Color(0xFF374F39),
    onPrimaryContainer = Color(0xFFD1E8D0),
    secondary = Color(0xFFF2BF94),
    onSecondary = Color(0xFF4C2B0C),
    secondaryContainer = Color(0xFF714823),
    onSecondaryContainer = Color(0xFFFFDCC2),
    tertiary = Color(0xFFADC9E5),
    onTertiary = Color(0xFF17334C),
    tertiaryContainer = Color(0xFF2F4B66),
    onTertiaryContainer = Color(0xFFD1E4FA),
    background = Color(0xFF121511),
    onBackground = Color(0xFFE2E6DF),
    surface = Color(0xFF121511),
    onSurface = Color(0xFFE2E6DF),
    surfaceVariant = Color(0xFF333B31),
    onSurfaceVariant = Color(0xFFC0C9BC),
    surfaceContainerLowest = Color(0xFF0D0F0C),
    surfaceContainerLow = Color(0xFF1A1E19),
    surfaceContainer = Color(0xFF1F231D),
    surfaceContainerHigh = Color(0xFF292E27),
    surfaceContainerHighest = Color(0xFF343A32),
    outline = Color(0xFF8A9486),
    outlineVariant = Color(0xFF444C42)
)

val SlateLight = lightColorScheme(
    primary = Color(0xFF335C67),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC6E7F2),
    onPrimaryContainer = Color(0xFF001F27),
    secondary = Color(0xFFAA613D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBCB),
    onSecondaryContainer = Color(0xFF3A1402),
    tertiary = Color(0xFF6B587A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF2DAFF),
    onTertiaryContainer = Color(0xFF251433),
    background = Color(0xFFF5F9FA),
    onBackground = Color(0xFF171D1F),
    surface = Color(0xFFF5F9FA),
    onSurface = Color(0xFF171D1F),
    surfaceVariant = Color(0xFFDCE4E7),
    onSurfaceVariant = Color(0xFF40484B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF3F5),
    surfaceContainer = Color(0xFFE5ECEF),
    surfaceContainerHigh = Color(0xFFDDE5E9),
    surfaceContainerHighest = Color(0xFFD5DFE3),
    outline = Color(0xFF6F787C),
    outlineVariant = Color(0xFFBFC8CC)
)

val SlateDark = darkColorScheme(
    primary = Color(0xFF9ACBD9),
    onPrimary = Color(0xFF043541),
    primaryContainer = Color(0xFF1C4551),
    onPrimaryContainer = Color(0xFFC6E7F2),
    secondary = Color(0xFFFFB692),
    onSecondary = Color(0xFF562006),
    secondaryContainer = Color(0xFF7D3D1E),
    onSecondaryContainer = Color(0xFFFFDBCB),
    tertiary = Color(0xFFD7BEEB),
    onTertiary = Color(0xFF3B294A),
    tertiaryContainer = Color(0xFF524061),
    onTertiaryContainer = Color(0xFFF2DAFF),
    background = Color(0xFF0F1416),
    onBackground = Color(0xFFDFE4E6),
    surface = Color(0xFF0F1416),
    onSurface = Color(0xFFDFE4E6),
    surfaceVariant = Color(0xFF313B3F),
    onSurfaceVariant = Color(0xFFBCC7CB),
    surfaceContainerLowest = Color(0xFF0A0F11),
    surfaceContainerLow = Color(0xFF171D1F),
    surfaceContainer = Color(0xFF1C2326),
    surfaceContainerHigh = Color(0xFF262D31),
    surfaceContainerHighest = Color(0xFF31393E),
    outline = Color(0xFF879296),
    outlineVariant = Color(0xFF404A4E)
)

val RoseLight = lightColorScheme(
    primary = Color(0xFFA8425E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9E1),
    onPrimaryContainer = Color(0xFF3E0018),
    secondary = Color(0xFF496A81),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE5F8),
    onSecondaryContainer = Color(0xFF021E30),
    tertiary = Color(0xFF9F6E27),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDFB1),
    onTertiaryContainer = Color(0xFF311E00),
    background = Color(0xFFFFF7F8),
    onBackground = Color(0xFF22191B),
    surface = Color(0xFFFFF7F8),
    onSurface = Color(0xFF22191B),
    surfaceVariant = Color(0xFFF3DFE3),
    onSurfaceVariant = Color(0xFF534246),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDF0F2),
    surfaceContainer = Color(0xFFF7E9EC),
    surfaceContainerHigh = Color(0xFFF1E1E5),
    surfaceContainerHighest = Color(0xFFEBD9DD),
    outline = Color(0xFF867277),
    outlineVariant = Color(0xFFD8C0C5)
)

val RoseDark = darkColorScheme(
    primary = Color(0xFFFFB1C3),
    onPrimary = Color(0xFF5E122B),
    primaryContainer = Color(0xFF862A46),
    onPrimaryContainer = Color(0xFFFFD9E1),
    secondary = Color(0xFFABC9E1),
    onSecondary = Color(0xFF173549),
    secondaryContainer = Color(0xFF304F64),
    onSecondaryContainer = Color(0xFFCDE5F8),
    tertiary = Color(0xFFF3BE70),
    onTertiary = Color(0xFF4B2E00),
    tertiaryContainer = Color(0xFF6F480B),
    onTertiaryContainer = Color(0xFFFFDFB1),
    background = Color(0xFF181113),
    onBackground = Color(0xFFF0DFE2),
    surface = Color(0xFF181113),
    onSurface = Color(0xFFF0DFE2),
    surfaceVariant = Color(0xFF443337),
    onSurfaceVariant = Color(0xFFD6C0C5),
    surfaceContainerLowest = Color(0xFF120C0E),
    surfaceContainerLow = Color(0xFF21181B),
    surfaceContainer = Color(0xFF271D20),
    surfaceContainerHigh = Color(0xFF32272A),
    surfaceContainerHighest = Color(0xFF3D3134),
    outline = Color(0xFF9F898E),
    outlineVariant = Color(0xFF534045)
)

fun paletteColorScheme(palette: AppPalette, darkTheme: Boolean): ColorScheme {
    return when (palette) {
        AppPalette.TERRACOTTA -> if (darkTheme) TerracottaDark else TerracottaLight
        AppPalette.EMERALD -> if (darkTheme) EmeraldDark else EmeraldLight
        AppPalette.INDIGO -> if (darkTheme) IndigoDark else IndigoLight
        AppPalette.AMBER -> if (darkTheme) AmberDark else AmberLight
        AppPalette.LAVENDER -> if (darkTheme) LavenderDark else LavenderLight
        AppPalette.SAGE -> if (darkTheme) SageDark else SageLight
        AppPalette.SLATE -> if (darkTheme) SlateDark else SlateLight
        AppPalette.ROSE -> if (darkTheme) RoseDark else RoseLight
    }
}
