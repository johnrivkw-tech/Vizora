package com.example.animetracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.animetracker.viewmodel.WatchStats

/**
 * A compact row of at-a-glance stats over the whole watchlist (not affected
 * by the search box or status filter chips below it).
 */
@Composable
fun StatsRow(stats: WatchStats, modifier: Modifier = Modifier) {
    if (stats.totalAnime == 0) return // nothing meaningful to show on an empty list

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatChip(value = stats.totalAnime.toString(), label = "Titles", modifier = Modifier.weight(1f))
        StatChip(value = stats.watchingCount.toString(), label = "Watching", modifier = Modifier.weight(1f))
        StatChip(value = stats.totalEpisodesWatched.toString(), label = "Episodes", modifier = Modifier.weight(1f))
        StatChip(
            value = stats.averageRating?.let { "%.1f".format(it) } ?: "—",
            label = "Avg rating",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatChip(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
