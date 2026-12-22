package com.lucas.iptvnator.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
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

@Composable
private fun PosterCard(
    title: String,
    imageUrl: String?,
    rating: String?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceDark)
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
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(BadgeBg)
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("★", color = StarYellow, fontSize = 10.sp)
                    Text(score.take(3), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            color = Color(0xFFE2E8F0),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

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
        Box(modifier = Modifier.fillMaxSize().background(BgDark), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AccentBlue)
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

    Column(modifier = Modifier.fillMaxSize().background(BgDark)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(groups) { group ->
                val isSelected = selectedGroup == group
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedGroup = group },
                    label = { Text(group, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = SurfaceDark,
                        labelColor = MutedText,
                        selectedContainerColor = SelectedDark,
                        selectedLabelColor = AccentBlue
                    )
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(filtered, key = { it.id }) { vod ->
                PosterCard(
                    title = vod.name,
                    imageUrl = vod.logoUrl,
                    rating = vod.rating,
                    onClick = { onPlayStream(vod.name, vod.streamUrl) }
                )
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

    activeSeries?.let { series ->
        Column(modifier = Modifier.fillMaxSize().background(BgDark).padding(horizontal = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = {
                    activeSeries = null
                    episodesBySeason = emptyMap()
                    selectedSeason = null
                }) {
                    Text("← Voltar às Séries", color = AccentBlue)
                }
                Text(series.name, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            if (isLoadingEpisodes) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AccentBlue)
                }
                return@Column
            }

            val seasons = episodesBySeason.keys.sorted()
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                items(seasons) { sNum ->
                    val isSelected = selectedSeason == sNum
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedSeason = sNum },
                        label = { Text("Temp. $sNum") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceDark,
                            labelColor = MutedText,
                            selectedContainerColor = SelectedDark,
                            selectedLabelColor = AccentBlue
                        )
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
                                    .size(width = 80.dp, height = 46.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(BgDark)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("E${ep.episodeNumber} • ${ep.title}", color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                ep.duration?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, color = MutedText, style = MaterialTheme.typography.bodySmall)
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
        Box(modifier = Modifier.fillMaxSize().background(BgDark), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AccentBlue)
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

    Column(modifier = Modifier.fillMaxSize().background(BgDark)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(groups) { group ->
                val isSelected = selectedGroup == group
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedGroup = group },
                    label = { Text(group, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = SurfaceDark,
                        labelColor = MutedText,
                        selectedContainerColor = SelectedDark,
                        selectedLabelColor = AccentBlue
                    )
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(filtered, key = { it.id }) { series ->
                PosterCard(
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
}
