package com.example.animetracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.animetracker.data.Anime

/**
 * One browsable shelf on the Home / Browse tab, e.g. "Ongoing", "Popular",
 * or "Newly Added" — a section header followed by a horizontally scrolling
 * row of [PosterCard]s. Mirrors the shelf pattern used by streaming apps,
 * but every shelf here is just a different slice of the user's own
 * watchlist rather than a catalog feed.
 */
@Composable
fun AnimeRow(
    title: String,
    animeList: List<Anime>,
    onCardClick: (Anime) -> Unit,
    onCardLongClick: (Anime) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    if (animeList.isEmpty()) return

    Column(modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(animeList, key = { it.id }) { anime ->
                PosterCard(
                    anime = anime,
                    onClick = { onCardClick(anime) },
                    onLongClick = { onCardLongClick(anime) }
                )
            }
        }
    }
}
