package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.CatalogBook
import com.example.data.network.DownloadProgress
import com.example.ui.components.BookCoverArt
import com.example.ui.theme.LocalExpressiveShapes
import com.example.ui.theme.LoraFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailSheet(
    book: CatalogBook,
    isDownloaded: Boolean,
    isFavorite: Boolean,
    downloadProgress: DownloadProgress?,
    downloadError: String?,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onOpenDownloaded: () -> Unit,
    onDownloadClick: () -> Unit
) {
    val shapes = LocalExpressiveShapes.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDownloading = downloadProgress?.bookId == book.id

    ModalBottomSheet(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        sheetState = sheetState,
        shape = shapes.sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BookCoverArt(
                    title = book.title,
                    author = book.author,
                    variant = book.coverVariant,
                    coverImageUrl = book.coverImageUrl,
                    editionStyle = book.editionStyle,
                    modifier = Modifier
                        .width(104.dp)
                        .height(146.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = shapes.badge
                    ) {
                        Text(
                            text = "${book.source.displayLabel} · ${book.yearLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = book.title,
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = book.author,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.AutoStories, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                            Text("~${book.estimatedPages} с.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Schedule, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                            Text(book.readingTimeLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = shapes.card,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Column {
                        Text("Польза для речи", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(book.speechBenefit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }

            Text(text = book.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)

            if (downloadError != null) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = shapes.chip, modifier = Modifier.fillMaxWidth()) {
                    Text(downloadError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                }
            }

            if (isDownloading) {
                val activeProgress = downloadProgress
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(activeProgress.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    val fraction = if (activeProgress.total > 0) activeProgress.current.toFloat() / activeProgress.total.toFloat() else 0f
                    if (fraction > 0f && activeProgress.total > 1) {
                        LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedIconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedIconButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Читаю «${book.title}» (${book.author}) в приложении «Живое Слово» — ${book.speechBenefit}")
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Поделиться книгой"))
                        },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(Icons.Rounded.Share, "Поделиться", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = if (isDownloaded) onOpenDownloaded else onDownloadClick,
                        shape = shapes.button,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("download_and_read_button")
                    ) {
                        Icon(if (isDownloaded) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.Download, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isDownloaded) "Открыть книгу" else "Скачать и читать", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
