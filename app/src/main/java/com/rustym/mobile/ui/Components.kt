package com.rustym.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.rustym.mobile.data.Track
import com.rustym.mobile.data.thumbnailFor

@Composable
fun Art(url: String, size: Dp, modifier: Modifier = Modifier, corner: Dp = 8.dp, thumbPx: Int = 240) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Surface2),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isEmpty()) Icon(Icons.Filled.MusicNote, null, tint = Dim)
        else AsyncImage(model = url.thumbnailFor(thumbPx), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
    }
}

fun fmtTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun TrackRow(
    t: Track,
    isCurrent: Boolean,
    isFav: Boolean,
    onClick: () -> Unit,
    onFav: () -> Unit,
    onQueue: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick, onLongClick = onLongClick),
        colors = ListItemDefaults.colors(
            containerColor = when {
                isCurrent -> Accent.copy(alpha = 0.10f)
                selected -> Accent.copy(alpha = 0.16f)
                else -> Color.Transparent
            },
            headlineColor = if (isCurrent) Accent else MaterialTheme.colorScheme.onSurface,
            supportingColor = Dim,
        ),
        leadingContent = { Art(t.thumb, 52.dp, corner = 12.dp) },
        headlineContent = {
            Text(
                t.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        supportingContent = {
            Text(
                listOfNotNull(t.artist.ifEmpty { null }, if (t.durationSec > 0) fmtTime(t.durationSec * 1000) else null).joinToString(" • "),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onQueue != null) {
                    IconButton(onClick = onQueue) { Icon(Icons.Filled.PlaylistAdd, "Add to queue", tint = Dim) }
                }
                if (onPlayNext != null) {
                    IconButton(onClick = onPlayNext) { Icon(Icons.Filled.PlaylistAdd, "Play next", tint = Dim) }
                }
                if (onRemove != null) {
                    IconButton(onClick = onRemove) { Icon(Icons.Filled.Delete, "Remove from queue", tint = Dim) }
                }
                IconButton(onClick = onFav) {
                    Icon(
                        if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        if (isFav) "Remove from favourites" else "Add to favourites",
                        tint = if (isFav) Accent else Dim,
                    )
                }
            }
        },
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(Accent, CircleShape))
        Text(
            text,
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
fun EmptyNote(text: String) {
    Text(
        text,
        color = Dim,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 28.dp),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}
