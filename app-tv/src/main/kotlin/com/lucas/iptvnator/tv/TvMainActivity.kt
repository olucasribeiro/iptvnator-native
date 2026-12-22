package com.lucas.iptvnator.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import androidx.tv.material3.*
import com.lucas.iptvnator.core.database.IptvDatabase
import com.lucas.iptvnator.core.database.entity.FavoriteEntity
import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.model.XtreamCredentials
import com.lucas.iptvnator.core.network.XtreamLoader
import com.lucas.iptvnator.core.player.IptvPlayerController
import com.lucas.iptvnator.core.database.prefs.AppSettings
import com.lucas.iptvnator.tv.ui.TvSeriesBrowser
import com.lucas.iptvnator.tv.ui.TvSettingsScreen
import com.lucas.iptvnator.tv.ui.TvVodBrowser
import com.lucas.iptvnator.tv.ui.TvXtreamLoginScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TvMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                TvHomeScreen()
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvHomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { IptvDatabase.getInstance(context) }
    val playerController = remember { IptvPlayerController(context) }

    val appSettings = remember { AppSettings(context) }
    var showSettings by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf("LIVE") } // LIVE | VOD | SERIES
    var currentCredentials by remember { mutableStateOf<com.lucas.iptvnator.core.model.XtreamCredentials?>(null) }
    var isCheckingSaved by remember { mutableStateOf(true) }
    var channels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var selectedChannel by remember { mutableStateOf<Channel?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }

    // Observa os favoritos salvos no Room em tempo real
    val favorites by db.favoriteDao().observeAll().collectAsState(initial = emptyList())
    val favoriteIds = remember(favorites) { favorites.map { it.channelId }.toSet() }

    val categories = remember(channels) {
        listOf("Todos", "★ Favoritos") + channels.map { it.group }.distinct().sorted()
    }

    val filteredChannels = remember(channels, searchQuery, selectedCategory, favoriteIds) {
        channels.filter { channel ->
            val matchesCategory = when (selectedCategory) {
                "Todos" -> true
                "★ Favoritos" -> channel.id in favoriteIds
                else -> channel.group == selectedCategory
            }
            val matchesSearch = searchQuery.isBlank() ||
                channel.name.contains(searchQuery.trim(), ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    fun toggleFavorite(channel: Channel) {
        scope.launch(Dispatchers.IO) {
            if (channel.id in favoriteIds) {
                db.favoriteDao().remove(channel.id)
            } else {
                db.favoriteDao().add(
                    FavoriteEntity(
                        channelId = channel.id,
                        name = channel.name,
                        streamUrl = channel.streamUrl,
                        logoUrl = channel.logoUrl,
                        group = channel.group
                    )
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            if (!appSettings.autoLoadLastPlaylist) return@withContext emptyList()
            val active = db.playlistDao().getActive() ?: return@withContext emptyList()
            if (active.type != "XTREAM" || active.username.isNullOrBlank() || active.password.isNullOrBlank()) {
                return@withContext emptyList()
            }
            try {
                val credentials = XtreamCredentials(
                    serverUrl = active.serverUrl,
                    username = active.username!!,
                    password = active.password!!,
                    userAgent = active.userAgent ?: "Iptvnator-Android/1.0"
                )
                XtreamLoader.loadLiveChannelsWithCategories(credentials)
            } catch (_: Exception) {
                emptyList()
            }
        }

        if (loaded.isNotEmpty()) {
            channels = loaded
            selectedChannel = loaded.first()
            playerController.play(loaded.first().streamUrl)
        }
        isCheckingSaved = false
    }

    DisposableEffect(Unit) {
        onDispose { playerController.release() }
    }

    when {
        showSettings -> {
            TvSettingsScreen(onBack = { showSettings = false })
        }

        isCheckingSaved -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F1117)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF9E7AFF))
            }
        }

        channels.isEmpty() -> {
            TvXtreamLoginScreen(
                onConnected = { loaded ->
                    channels = loaded
                    selectedCategory = "Todos"
                    searchQuery = ""
                    selectedChannel = loaded.firstOrNull()
                    selectedChannel?.let { playerController.play(it.streamUrl) }
                }
            )
        }

        else -> {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F1117))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Iptvnator for android",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar canal...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF9E7AFF),
                            unfocusedBorderColor = Color(0xFF3B4352),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color(0xFFE6EDF3),
                            cursorColor = Color(0xFF9E7AFF),
                            focusedContainerColor = Color(0xFF161B22),
                            unfocusedContainerColor = Color(0xFF12161C)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("LIVE" to "Ao Vivo", "VOD" to "Filmes", "SERIES" to "Séries").forEach { (key, label) ->
                            Surface(
                                onClick = { activeTab = key },
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = if (activeTab == key) Color(0xFF7C4DFF) else Color(0xFF1C212E),
                                    focusedContainerColor = Color(0xFF9E7AFF),
                                    contentColor = Color.White
                                ),
                                shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (activeTab == "VOD" && currentCredentials != null) {
                        Box(modifier = Modifier.weight(1f)) {
                            TvVodBrowser(
                                credentials = currentCredentials!!,
                                searchQuery = searchQuery,
                                onPlayStream = { streamUrl -> playerController.play(streamUrl) }
                            )
                        }
                    } else if (activeTab == "SERIES" && currentCredentials != null) {
                        Box(modifier = Modifier.weight(1f)) {
                            TvSeriesBrowser(
                                credentials = currentCredentials!!,
                                searchQuery = searchQuery,
                                onPlayStream = { streamUrl -> playerController.play(streamUrl) }
                            )
                        }
                    } else {
                        LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories) { category ->
                            val isActiveCat = selectedCategory == category
                            Surface(
                                onClick = { selectedCategory = category },
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = if (isActiveCat) Color(0xFF7C4DFF) else Color(0xFF1C212E),
                                    focusedContainerColor = Color(0xFF9E7AFF),
                                    contentColor = Color.White
                                ),
                                shape = ClickableSurfaceDefaults.shape(
                                    shape = MaterialTheme.shapes.small
                                )
                            ) {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Ação rápida de 1 clique para favoritar o canal que está tocando
                    selectedChannel?.let { current ->
                        val isCurrentFav = current.id in favoriteIds
                        Surface(
                            onClick = { toggleFavorite(current) },
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (isCurrentFav) Color(0xFF3D3212) else Color(0xFF1C212E),
                                focusedContainerColor = Color(0xFFD29922),
                                contentColor = Color.White
                            ),
                            shape = ClickableSurfaceDefaults.shape(
                                shape = MaterialTheme.shapes.small
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isCurrentFav) "★ Remover dos Favoritos" else "☆ Favoritar canal atual",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredChannels, key = { it.id }) { channel ->
                            val isSelected = channel.id == selectedChannel?.id
                            val isFav = channel.id in favoriteIds
                            Surface(
                                onClick = {
                                    selectedChannel = channel
                                    playerController.play(channel.streamUrl)
                                },
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = if (isSelected) Color(0xFF7C4DFF) else Color(0xFF1C212E),
                                    focusedContainerColor = Color(0xFF9E7AFF),
                                    contentColor = Color.White
                                ),
                                shape = ClickableSurfaceDefaults.shape(
                                    shape = MaterialTheme.shapes.medium
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AsyncImage(
                                        model = channel.logoUrl,
                                        contentDescription = channel.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF0F1117))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = channel.name, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            text = channel.group,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFB0B8C4)
                                        )
                                    }
                                    if (isFav) {
                                        Text(
                                            text = "★",
                                            color = Color(0xFFFFD700),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { showSettings = true },
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = Color(0xFF1C212E),
                            focusedContainerColor = Color(0xFF7C4DFF),
                            contentColor = Color.White
                        ),
                        shape = ClickableSurfaceDefaults.shape(
                            shape = MaterialTheme.shapes.medium
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Configurações",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            playerController.stop()
                            scope.launch(Dispatchers.IO) {
                                db.playlistDao().clearActive()
                            }
                            selectedChannel = null
                            channels = emptyList()
                            searchQuery = ""
                            selectedCategory = "Todos"
                        },
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = Color(0xFF2D1B1E),
                            focusedContainerColor = Color(0xFFDA3633),
                            contentColor = Color.White
                        ),
                        shape = ClickableSurfaceDefaults.shape(
                            shape = MaterialTheme.shapes.medium
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Trocar Lista / Sair",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                player = playerController.player
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
}
