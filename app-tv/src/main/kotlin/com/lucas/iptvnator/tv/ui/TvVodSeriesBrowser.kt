package com.lucas.iptvnator.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.tv.material3.*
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvVodBrowser(
    credentials: XtreamCredentials,
    searchQuery: String,
    onPlayStream: (streamUrl: String) -> Unit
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
        Text("Carregando filmes...", color = Color(0xFF9AA4B2), modifier = Modifier.padding(12.dp))
        return
    }

    val groups = remember(items) { listOf("Todos") + items.map { it.group }.distinct().sorted() }
    val filtered = remember(items, selectedGroup, searchQuery) {
        items.filter { vod ->
            (selectedGroup == "Todos" || vod.group == selectedGroup) &&
                (searchQuery.isBlank() || vod.name.contains(searchQuery, ignoreCase = true))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(groups) { group ->
                Surface(
                    onClick = { selectedGroup = group },
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (selectedGroup == group) AccentPurple else SurfaceDark,
                        focusedContainerColor = AccentLight,
                        contentColor = Color.White
                    ),
                    shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small)
                ) {
                    Text(group, maxLines = 1, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.id }) { vod ->
                Surface(
                    onClick = { onPlayStream(vod.streamUrl) },
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = SurfaceDark,
                        focusedContainerColor = AccentPurple,
                        contentColor = Color.White
                    ),
                    shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.medium),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AsyncImage(
                            model = vod.logoUrl,
                            contentDescription = vod.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 36.dp, height = 50.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF0F1117))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(vod.name, maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                            Text(vod.group, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvSeriesBrowser(
    credentials: XtreamCredentials,
    searchQuery: String,
    onPlayStream: (streamUrl: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var seriesList by remember { mutableStateOf<List<SeriesItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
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

    activeSeries?.let { series ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = {
                    activeSeries = null
                    episodesBySeason = emptyMap()
                    selectedSeason = null
                },
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color(0xFF2D3548),
                    focusedContainerColor = AccentPurple,
                    contentColor = Color.White
                ),
                shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("← Voltar (${series.name})", maxLines = 1, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }

            if (isLoadingEpisodes) {
                Text("Carregando episódios...", color = Color(0xFF9AA4B2))
                return@Column
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(episodesBySeason.keys.sorted()) { sNum ->
                    Surface(
                        onClick = { selectedSeason = sNum },
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = if (selectedSeason == sNum) AccentPurple else SurfaceDark,
                            focusedContainerColor = AccentLight,
                            contentColor = Color.White
                        ),
                        shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small)
                    ) {
                        Text("T$sNum", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }

            val episodes = selectedSeason?.let { episodesBySeason[it] }.orEmpty()
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(episodes, key = { it.id }) { ep ->
                    Surface(
                        onClick = { onPlayStream(ep.streamUrl) },
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = SurfaceDark,
                            focusedContainerColor = AccentPurple,
                            contentColor = Color.White
                        ),
                        shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.medium),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "E${ep.episodeNumber} • ${ep.title}",
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
        return
    }

    if (isLoading) {
        Text("Carregando séries...", color = Color(0xFF9AA4B2), modifier = Modifier.padding(12.dp))
        return
    }

    val filtered = remember(seriesList, searchQuery) {
        seriesList.filter { s ->
            searchQuery.isBlank() || s.name.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(filtered, key = { it.id }) { series ->
            Surface(
                onClick = {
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
                },
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = SurfaceDark,
                    focusedContainerColor = AccentPurple,
                    contentColor = Color.White
                ),
                shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.medium),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AsyncImage(
                        model = series.coverUrl,
                        contentDescription = series.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 36.dp, height = 50.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF0F1117))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(series.name, maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                        Text(series.group, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                    }
                }
            }
        }
    }
}
