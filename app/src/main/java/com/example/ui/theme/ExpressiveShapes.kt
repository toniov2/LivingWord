package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

enum class ExpressiveShapeStyle(val title: String, val subtitle: String) {
    CLASSIC_BOOK("Книжный переплёт", "Прямой корешок слева и мягкий край страниц"),
    ROUNDED_M3("Material 3", "Сбалансированные скругления Material You"),
    EDITORIAL("Издательский", "Чёткие строгие углы с лёгким акцентом"),
    SOFT_PILLOW("Мягкий уют", "Плавные тёплые карточки и кнопки")
}

@Immutable
data class AppExpressiveShapes(
    val style: ExpressiveShapeStyle,
    val card: Shape,
    val cardHero: Shape,
    val cover: Shape,
    val button: Shape,
    val chip: Shape,
    val sheet: Shape,
    val badge: Shape
)

fun expressiveShapesFor(style: ExpressiveShapeStyle): AppExpressiveShapes = when (style) {
    ExpressiveShapeStyle.CLASSIC_BOOK -> AppExpressiveShapes(
        style = style,
        card = RoundedCornerShape(16.dp),
        cardHero = RoundedCornerShape(22.dp),
        // Real book binding: crisp 3dp spine corners on left, smooth 12dp outer corners on right
        cover = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 12.dp, bottomEnd = 12.dp),
        button = RoundedCornerShape(14.dp),
        chip = RoundedCornerShape(10.dp),
        sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        badge = RoundedCornerShape(8.dp)
    )
    ExpressiveShapeStyle.ROUNDED_M3 -> AppExpressiveShapes(
        style = style,
        card = RoundedCornerShape(20.dp),
        cardHero = RoundedCornerShape(28.dp),
        cover = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 14.dp, bottomEnd = 14.dp),
        button = RoundedCornerShape(50),
        chip = RoundedCornerShape(12.dp),
        sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        badge = RoundedCornerShape(50)
    )
    ExpressiveShapeStyle.EDITORIAL -> AppExpressiveShapes(
        style = style,
        card = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp),
        cardHero = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp, topEnd = 6.dp, bottomStart = 6.dp),
        cover = RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 6.dp, bottomEnd = 6.dp),
        button = RoundedCornerShape(8.dp),
        chip = RoundedCornerShape(8.dp),
        sheet = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        badge = RoundedCornerShape(6.dp)
    )
    ExpressiveShapeStyle.SOFT_PILLOW -> AppExpressiveShapes(
        style = style,
        card = RoundedCornerShape(24.dp),
        cardHero = RoundedCornerShape(30.dp),
        cover = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 18.dp, bottomEnd = 18.dp),
        button = RoundedCornerShape(20.dp),
        chip = RoundedCornerShape(14.dp),
        sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        badge = RoundedCornerShape(12.dp)
    )
}

fun materialShapesFor(style: ExpressiveShapeStyle): Shapes = when (style) {
    ExpressiveShapeStyle.CLASSIC_BOOK -> Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp)
    )
    ExpressiveShapeStyle.ROUNDED_M3 -> Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp)
    )
    ExpressiveShapeStyle.EDITORIAL -> Shapes(
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(18.dp)
    )
    ExpressiveShapeStyle.SOFT_PILLOW -> Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(24.dp),
        large = RoundedCornerShape(30.dp)
    )
}

val LocalExpressiveShapes = staticCompositionLocalOf {
    expressiveShapesFor(ExpressiveShapeStyle.CLASSIC_BOOK)
}
