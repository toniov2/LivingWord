package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Refined Material 3 Expressive scalloped cookie/flower badge shape.
 * Use sparingly for hero emblems, stat seals, and onboarding medallions.
 */
class ScallopedBadgeShape(
    private val lobes: Int = 8,
    private val depthFraction: Float = 0.085f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = min(cx, cy) * (1f - depthFraction)
        val amp = min(cx, cy) * depthFraction
        val steps = 120
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps.toDouble()) * 2.0 * PI
            val r = baseRadius + amp * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Tasteful editorial arch card shape with softly curved top corners and crisp rounded base.
 */
val SoftArchCardShape: Shape = RoundedCornerShape(
    topStart = CornerSize(28),
    topEnd = CornerSize(28),
    bottomStart = CornerSize(20.dp),
    bottomEnd = CornerSize(20.dp)
)

/**
 * Asymmetric leafy squircle shape — balanced pair for editorial bento cards.
 */
fun LeafCardShape(flipHorizontal: Boolean = false): Shape = if (flipHorizontal) {
    RoundedCornerShape(topStart = 28.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 28.dp)
} else {
    RoundedCornerShape(topStart = 10.dp, topEnd = 28.dp, bottomStart = 28.dp, bottomEnd = 10.dp)
}

/**
 * Material 3 Expressive button whose corners smoothly morph from a pill into a tactile
 * squircle when pressed, using crisp spring physics.
 */
@Composable
fun MorphingCornerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restingCorner: Dp = 28.dp,
    pressedCorner: Dp = 12.dp,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val animatedCorner by animateDpAsState(
        targetValue = if (pressed) pressedCorner else restingCorner,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "morphBtnCorner"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(animatedCorner),
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        modifier = modifier
    ) {
        content()
    }
}

/**
 * Animated Material 3 Expressive pager dot indicator that stretches into a pill for the active page.
 */
@Composable
fun MorphingPagerIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.outlineVariant
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (selected) 28.dp else 9.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                label = "dotW_$index"
            )
            val corner by animateDpAsState(
                targetValue = if (selected) 8.dp else 50.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "dotC_$index"
            )
            val color by animateColorAsState(
                targetValue = if (selected) activeColor else inactiveColor,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "dotClr_$index"
            )
            Box(
                modifier = Modifier
                    .height(9.dp)
                    .width(width)
                    .clip(RoundedCornerShape(corner))
                    .background(color)
            )
        }
    }
}
