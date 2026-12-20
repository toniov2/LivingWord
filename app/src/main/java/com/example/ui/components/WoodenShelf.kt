package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

data class ShelfBookItem(
    val id: String,
    val title: String,
    val author: String,
    val coverVariant: String,
    val isDownloaded: Boolean = false,
    val subtitle: String? = null,
    val coverImageUrl: String? = null,
    val editionStyle: com.example.data.catalog.EditionStyle = com.example.data.catalog.EditionStyle.CLASSIC
)

/**
 * Classic iOS 6 Apple Books / iBooks-inspired wooden bookshelf ledge with standing hardcover
 * books, soft cast shadows onto the shelf surface, and a warm walnut bevel edge.
 */
@Composable
fun ClassicWoodenShelfRow(
    items: List<ShelfBookItem>,
    columns: Int,
    onItemClick: (ShelfBookItem) -> Unit,
    modifier: Modifier = Modifier,
    darkWood: Boolean = isSystemInDarkTheme()
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Standing hardcover books resting directly on the shelf surface
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            for (i in 0 until columns) {
                val book = items.getOrNull(i)
                if (book != null) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onItemClick(book) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            BookCoverArt(
                                title = book.title,
                                author = book.author,
                                variant = book.coverVariant,
                                showTypography = true,
                                coverImageUrl = book.coverImageUrl,
                                editionStyle = book.editionStyle,
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(180.dp)
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = RoundedCornerShape(4.dp),
                                        ambientColor = Color.Black.copy(alpha = 0.55f),
                                        spotColor = Color.Black.copy(alpha = 0.65f)
                                    )
                            )
                            if (book.isDownloaded) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondary,
                                    shape = CircleShape,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "На полке",
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier
                                            .padding(3.dp)
                                            .size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        WoodenShelfBeam(darkWood = darkWood)

        // Subtle caption strip underneath shelf for quick scanning
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            for (i in 0 until columns) {
                val book = items.getOrNull(i)
                if (book != null) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = book.subtitle ?: book.author,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun WoodenShelfBeam(
    darkWood: Boolean,
    modifier: Modifier = Modifier
) {
    val shelfTop = if (darkWood) Color(0xFF4D3729) else Color(0xFFC99F72)
    val shelfFront = if (darkWood) Color(0xFF2D1E15) else Color(0xFF9A6F45)
    val shelfShadow = if (darkWood) Color(0xFF120B07) else Color(0xFF5B3E23)

    Column(modifier = modifier.fillMaxWidth()) {
        // Top ledge surface of the wooden shelf
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(shelfTop.copy(alpha = 0.85f), shelfTop)
                    )
                )
        )
        // Front bevel edge of the wooden shelf
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (darkWood) 0.09f else 0.28f),
                            shelfFront,
                            shelfShadow.copy(alpha = 0.92f)
                        )
                    )
                )
        )
        // Soft drop shadow beneath the shelf beam
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.32f), Color.Transparent)
                    )
                )
        )
    }
}
