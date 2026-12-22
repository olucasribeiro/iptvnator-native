package com.lucas.iptvnator.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lucas.iptvnator.core.model.EpisodeItem
import com.lucas.iptvnator.core.model.SeriesItem
import com.lucas.iptvnator.core.model.VodItem
import com.lucas.iptvnator.core.model.XtreamCredentials
import com.lucas.iptvnator.core.network.XtreamLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SurfaceDark = Color(0xFF1C212E)
private val AccentPurple = Color(0xFF7C4DFF)
private val AccentLight = Color(0xFF9E7AFF)

@Composable
fun MobileVodBrowser(
    credentials: XtreamCredentials,
    searchQuery: String,
    onPlayStream: (name: String, streamUrl: String) -> Unit
) {
    var items by remember { mutableStateOf<List<VodItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedGroup by remember { mutableStateOf("Todos") }

    LaunchedEffect(credentials) {
        isLoading = true
        items = withContext(Dispatchers.IO) {
            try {
                XtreamLoader.loadVodWithCategories(credentials)
            } catch (_: Exception) {
                emptyList()
            }
        }
        isLoading = false
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AccentPurple)
        }
        return
    }

    val groups = remember(items) { listOf("Todos") + items.map { it.group }.distinct().sorted() }
    val filtered = remember(items, selectedGroup, searchQuery) {
        items.filter { vod ->
            (selectedGroup == "Todos" || vod.group == selectedGroup) &&
                (searchQuery.isBlank() || vod.name.contains(searchQuery, ignoreCase = true))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(groups) { group ->
                FilterChip(
                    selected = selectedGroup == group,
                    onClick = { selectedGroup = group },
                    label = { Text(group, maxLines = 1) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { vod ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayStream(vod.name, vod.streamUrl) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = vod.logoUrl,
                            contentDescription = vod.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 48.dp, height = 68.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0F1117))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(vod.name, color = Color.White, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                            Text(
                                text = listOfNotNull(vod.group, vod.rating?.let { "★ $it" }).joinToString(" • "),
                                color = Color(0xFF9AA4B2),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MobileSeriesBrowser(
    credentials: XtreamCredentials,
    searchQuery: String,
    onPlayStream: (name: String, streamUrl: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var seriesList by remember { mutableStateOf<List<SeriesItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedGroup by remember { mutableStateOf("Todos") }

    var activeSeries by remember { mutableStateOf<SeriesItem?>(null) }
    var episodesBySeason by remember { mutableStateOf(emptyMap<Int, List<EpisodeItem>>()) }
    var selectedSeason by remember { mutableStateOf<Int?>(null) }
    var isLoadingEpisodes by remember { mutableStateOf(false) }

    LaunchedEffect(credentials) {
        isLoading = true
        seriesList = withContext(Dispatchers.IO) {
            try {
                XtreamLoader.loadSeriesWithCategories(credentials)
            } catch (_: Exception) {
                emptyList()
            }
        }
        isLoading = false
    }

    // Tela de episódios da série selecionada
    activeSeries?.let { series ->
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = {
                    activeSeries = null
                    episodesBySeason = emptyMap()
                    selectedSeason = null
                }) {
                    Text("← Voltar às Séries", color = AccentLight)
                }
                Text(series.name, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            }

            if (isLoadingEpisodes) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AccentPurple)
                }
                return@Column
            }

            val seasons = episodesBySeason.keys.sorted()
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(seasons) { sNum ->
                    FilterChip(
                        selected = selectedSeason == sNum,
                        onClick = { selectedSeason = sNum },
                        label = { Text("Temp. $sNum") }
                    )
                }
            }

            val episodes = selectedSeason?.let { episodesBySeason[it] }.orEmpty()
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(episodes, key = { it.id }) { ep ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayStream("${series.name} - T${ep.seasonNumber}E${ep.episodeNumber}", ep.streamUrl) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = ep.thumbnailUrl ?: series.coverUrl,
                                contentDescription = ep.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 72.dp, height = 44.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF0F1117))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("E${ep.episodeNumber} • ${ep.title}", color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                ep.duration?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, color = Color(0xFF9AA4B2), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AccentPurple)
        }
        return
    }

    val groups = remember(seriesList) { listOf("Todos") + seriesList.map { it.group }.distinct().sorted() }
    val filtered = remember(seriesList, selectedGroup, searchQuery) {
        seriesList.filter { s ->
            (selectedGroup == "Todos" || s.group == selectedGroup) &&
                (searchQuery.isBlank() || s.name.contains(searchQuery, ignoreCase = true))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(groups) { group ->
                FilterChip(
                    selected = selectedGroup == group,
                    onClick = { selectedGroup = group },
                    label = { Text(group, maxLines = 1) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { series ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            activeSeries = series
                            isLoadingEpisodes = true
                            scope.launch {
                                val loaded = withContext(Dispatchers.IO) {
                                    try {
                                        val sId = series.id.toIntOrNull() ?: 0
                                        XtreamLoader.loadSeriesEpisodes(credentials, sId)
                                    } catch (_: Exception) {
                                        emptyMap()
                                    }
                                }
                                episodesBySeason = loaded
                                selectedSeason = loaded.keys.minOrNull()
                                isLoadingEpisodes = false
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = series.coverUrl,
                            contentDescription = series.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 48.dp, height = 68.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0F1117))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(series.name, color = Color.White, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                            Text(
                                text = listOfNotNull(series.group, series.rating?.let { "★ $it" }).joinToString(" • "),
                                color = Color(0xFF9AA4B2),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}
