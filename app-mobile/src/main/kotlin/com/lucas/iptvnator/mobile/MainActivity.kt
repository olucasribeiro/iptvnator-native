package com.lucas.iptvnator.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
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
import com.lucas.iptvnator.core.database.IptvDatabase
import com.lucas.iptvnator.core.database.entity.FavoriteEntity
import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.model.XtreamCredentials
import com.lucas.iptvnator.core.network.XtreamLoader
import com.lucas.iptvnator.core.player.IptvPlayerController
import com.lucas.iptvnator.core.database.prefs.AppSettings
import com.lucas.iptvnator.mobile.ui.MobileSeriesBrowser
import com.lucas.iptvnator.mobile.ui.MobileVodBrowser
import com.lucas.iptvnator.mobile.ui.SettingsScreen
import com.lucas.iptvnator.mobile.ui.XtreamLoginScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                MobileHomeScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileHomeScreen() {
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
            SettingsScreen(onBack = { showSettings = false })
        }

        isCheckingSaved -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F1117)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF7C4DFF))
            }
        }

        channels.isEmpty() -> {
            Scaffold(containerColor = Color(0xFF0F1117)) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    XtreamLoginScreen(
                        onConnected = { loaded ->
                            channels = loaded
                            selectedCategory = "Todos"
                            searchQuery = ""
                            selectedChannel = loaded.firstOrNull()
                            selectedChannel?.let { playerController.play(it.streamUrl) }
                        }
                    )
                }
            }
        }

        else -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Iptvnator for android") },
                        actions = {
                            TextButton(onClick = { showSettings = true }) {
                                Text("Config.", color = Color(0xFF9E7AFF))
                            }
                            TextButton(
                                onClick = {
                                    playerController.stop()
                                    scope.launch(Dispatchers.IO) {
                                        db.playlistDao().clearActive()
                                    }
                                    selectedChannel = null
                                    channels = emptyList()
                                    searchQuery = ""
                                    selectedCategory = "Todos"
                                }
                            ) {
                                Text("Trocar lista", color = Color(0xFF9E7AFF))
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color(0xFF141820),
                            titleContentColor = Color.White
                        )
                    )
                },
                containerColor = Color(0xFF0F1117)
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color.Black)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = true
                                    player = playerController.player
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar canal...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )

                    
                        val tabs = listOf("LIVE" to "Ao Vivo", "VOD" to "Filmes", "SERIES" to "Séries")
                        TabRow(
                            selectedTabIndex = tabs.indexOfFirst { it.first == activeTab }.coerceAtLeast(0),
                            containerColor = Color(0xFF141820),
                            contentColor = Color(0xFF9E7AFF)
                        ) {
                            tabs.forEach { (key, label) ->
                                Tab(
                                    selected = activeTab == key,
                                    onClick = { activeTab = key },
                                    text = {
                                        Text(
                                            text = label,
                                            color = if (activeTab == key) Color(0xFF9E7AFF) else Color(0xFF9AA4B2)
                                        )
                                    }
                                )
                            }
                        }

                        if (activeTab == "VOD" && currentCredentials != null) {
                            MobileVodBrowser(
                                credentials = currentCredentials!!,
                                searchQuery = searchQuery,
                                onPlayStream = { _, streamUrl -> playerController.play(streamUrl) }
                            )
                        } else if (activeTab == "SERIES" && currentCredentials != null) {
                            MobileSeriesBrowser(
                                credentials = currentCredentials!!,
                                searchQuery = searchQuery,
                                onPlayStream = { _, streamUrl -> playerController.play(streamUrl) }
                            )
                        } else {
                            LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        items(categories) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category) }
                            )
                        }
                    }

                    if (filteredChannels.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (selectedCategory == "★ Favoritos")
                                    "Nenhum canal favoritado ainda. Toque na estrela ★ para adicionar."
                                else
                                    "Nenhum canal encontrado.",
                                color = Color(0xFF8B949E)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredChannels, key = { it.id }) { channel ->
                                val isSelected = channel.id == selectedChannel?.id
                                val isFav = channel.id in favoriteIds
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) Color(0xFF7C4DFF) else Color(0xFF1C212E),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedChannel = channel
                                            playerController.play(channel.streamUrl)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AsyncImage(
                                            model = channel.logoUrl,
                                            contentDescription = channel.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF0F1117))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = channel.name,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = channel.group,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFB0B8C4)
                                            )
                                        }
                                        TextButton(onClick = { toggleFavorite(channel) }) {
                                            Text(
                                                text = if (isFav) "★" else "☆",
                                                color = if (isFav) Color(0xFFFFD700) else Color(0xFF8B949E),
                                                style = MaterialTheme.typography.titleLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}
