package com.lucas.iptvnator.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private val BgDark = Color(0xFF0D1117)
private val SurfaceDark = Color(0xFF181E29)
private val SelectedDark = Color(0xFF232D3F)
private val AccentBlue = Color(0xFF60A5FA)
private val BadgeBg = Color(0xCC0F141D)
private val StarYellow = Color(0xFFFACC15)
private val MutedText = Color(0xFF94A3B8)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvPosterCard(
    title: String,
    imageUrl: String?,
    rating: String?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        colors = ClickableSurfaceDefaults.colors(
            containerColor = SurfaceDark,
            focusedContainerColor = SelectedDark,
            contentColor = Color.White
        ),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(4.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(BgDark)
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                rating?.takeIf { it.isNotBlank() && it != "0" && it != "0.0" }?.let { score ->
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BadgeBg)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("★", color = StarYellow, fontSize = 9.sp)
                        Text(score.take(3), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                color = Color(0xFFE2E8F0),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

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
        Text("Carregando filmes...", color = MutedText, modifier = Modifier.padding(12.dp))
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
                        containerColor = if (selectedGroup == group) SelectedDark else SurfaceDark,
                        focusedContainerColor = AccentBlue,
                        contentColor = if (selectedGroup == group) AccentBlue else Color.White
                    ),
                    shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(6.dp))
                ) {
                    Text(group, maxLines = 1, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { vod ->
                TvPosterCard(
                    title = vod.name,
                    imageUrl = vod.logoUrl,
                    rating = vod.rating,
                    onClick = { onPlayStream(vod.streamUrl) }
                )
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
                    containerColor = SurfaceDark,
                    focusedContainerColor = AccentBlue,
                    contentColor = Color.White
                ),
                shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(6.dp)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("← Voltar (${series.name})", maxLines = 1, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }

            if (isLoadingEpisodes) {
                Text("Carregando episódios...", color = MutedText)
                return@Column
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(episodesBySeason.keys.sorted()) { sNum ->
                    Surface(
                        onClick = { selectedSeason = sNum },
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = if (selectedSeason == sNum) SelectedDark else SurfaceDark,
                            focusedContainerColor = AccentBlue,
                            contentColor = if (selectedSeason == sNum) AccentBlue else Color.White
                        ),
                        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(6.dp))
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
                            focusedContainerColor = SelectedDark,
                            contentColor = Color.White
                        ),
                        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(6.dp)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "E${ep.episodeNumber} • ${ep.title}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
        Text("Carregando séries...", color = MutedText, modifier = Modifier.padding(12.dp))
        return
    }

    val filtered = remember(seriesList, searchQuery) {
        seriesList.filter { s ->
            searchQuery.isBlank() || s.name.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(filtered, key = { it.id }) { series ->
            TvPosterCard(
                title = series.name,
                imageUrl = series.coverUrl,
                rating = series.rating,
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
                }
            )
        }
    }
}
