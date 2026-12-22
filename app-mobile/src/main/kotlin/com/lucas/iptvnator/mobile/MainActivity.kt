package com.lucas.iptvnator.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.lucas.iptvnator.core.database.IptvDatabase
import com.lucas.iptvnator.core.database.entity.FavoriteEntity
import com.lucas.iptvnator.core.database.prefs.AppSettings
import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.model.XtreamCredentials
import com.lucas.iptvnator.core.network.XtreamLoader
import com.lucas.iptvnator.core.player.IptvPlayerController
import com.lucas.iptvnator.mobile.ui.MobileSeriesBrowser
import com.lucas.iptvnator.mobile.ui.MobileVodBrowser
import com.lucas.iptvnator.mobile.ui.SettingsScreen
import com.lucas.iptvnator.mobile.ui.XtreamLoginScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BgDark = Color(0xFF0D1117)
private val TopBarDark = Color(0xFF11161F)
private val SurfaceDark = Color(0xFF181E29)
private val SelectedDark = Color(0xFF232D3F)
private val AccentBlue = Color(0xFF60A5FA)
private val MutedText = Color(0xFF94A3B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BgDark,
                    surface = SurfaceDark,
                    primary = AccentBlue,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgDark) {
                    MobileAppRoot()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { IptvDatabase.getInstance(context) }
    val appSettings = remember { AppSettings(context) }
    val playerController = remember { IptvPlayerController(context) }

    var showSettings by remember { mutableStateOf(false) }
    var isCheckingSaved by remember { mutableStateOf(true) }
    var channels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var currentCredentials by remember { mutableStateOf<XtreamCredentials?>(null) }

    var activeTab by remember { mutableStateOf("LIVE") } // LIVE | VOD | SERIES
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    // Player em tela cheia: só abre quando != null
    var playingTitle by remember { mutableStateOf<String?>(null) }
    var playingUrl by remember { mutableStateOf<String?>(null) }

    val favoriteIds by db.favoriteDao().observeAllIds().collectAsState(initial = emptyList())

    DisposableEffect(Unit) {
        onDispose { playerController.release() }
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            if (!appSettings.autoLoadLastPlaylist) return@withContext emptyList<Channel>()
            val active = db.playlistDao().getActive() ?: return@withContext emptyList<Channel>()
            val creds = XtreamCredentials(
                serverUrl = active.serverUrl,
                username = active.username,
                password = active.password,
                userAgent = active.userAgent ?: AppSettings.DEFAULT_USER_AGENT
            )
            currentCredentials = creds
            try {
                XtreamLoader.loadLiveChannelsWithCategories(creds)
            } catch (_: Exception) {
                emptyList()
            }
        }
        channels = loaded
        isCheckingSaved = false
    }

    fun openPlayer(title: String, url: String) {
        playingTitle = title
        playingUrl = url
        playerController.play(url)
    }

    fun closePlayer() {
        playerController.stop()
        playingTitle = null
        playingUrl = null
    }

    when {
        // 1. Tela de Configurações
        showSettings -> {
            SettingsScreen(onBack = { showSettings = false })
        }

        // 2. Player em Tela Cheia (só aparece quando um canal/filme/episódio é selecionado)
        playingUrl != null -> {
            BackHandler { closePlayer() }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TopBarDark)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = { closePlayer() }) {
                        Text("← Voltar", color = AccentBlue)
                    }
                    Text(
                        text = playingTitle.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = playerController.player
                                useController = true
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // 3. Verificação inicial da playlist salva
        isCheckingSaved -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgDark),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AccentBlue)
            }
        }

        // 4. Tela de Login / Playlists Salvas
        currentCredentials == null -> {
            XtreamLoginScreen(
                onLoaded = { creds, loadedChannels ->
                    currentCredentials = creds
                    channels = loadedChannels
                    activeTab = "LIVE"
                    selectedCategory = null
                }
            )
        }

        // 5. Navegação principal em tela cheia (estilo IPTVnator 0.26)
        else -> {
            val creds = currentCredentials!!
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = "IPTVnator",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium
                            )
                        },
                        actions = {
                            TextButton(onClick = { showSettings = true }) {
                                Text("Config.", color = AccentBlue)
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { db.playlistDao().clearActive() }
                                    currentCredentials = null
                                    channels = emptyList()
                                }
                            }) {
                                Text("Fontes", color = MutedText)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = TopBarDark)
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = TopBarDark) {
                        val tabs = listOf(
                            "LIVE" to "Ao Vivo",
                            "VOD" to "Filmes",
                            "SERIES" to "Séries"
                        )
                        tabs.forEach { (key, label) ->
                            val selected = activeTab == key
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    activeTab = key
                                    searchQuery = ""
                                },
                                icon = {},
                                label = {
                                    Text(
                                        text = label,
                                        color = if (selected) AccentBlue else MutedText
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = SelectedDark
                                )
                            )
                        }
                    }
                },
                containerColor = BgDark
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(BgDark)
                ) {
                    // Barra de busca compacta
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            val hint = when (activeTab) {
                                "VOD" -> "Buscar filme..."
                                "SERIES" -> "Buscar série..."
                                else -> "Buscar canal..."
                            }
                            Text(hint, color = MutedText)
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = Color(0xFF222B3B),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = SurfaceDark,
                            unfocusedContainerColor = SurfaceDark
                        )
                    )

                    when (activeTab) {
                        "VOD" -> {
                            MobileVodBrowser(
                                credentials = creds,
                                searchQuery = searchQuery,
                                onPlayStream = { title, url -> openPlayer(title, url) }
                            )
                        }

                        "SERIES" -> {
                            MobileSeriesBrowser(
                                credentials = creds,
                                searchQuery = searchQuery,
                                onPlayStream = { title, url -> openPlayer(title, url) }
                            )
                        }

                        else -> {
                            val categoryCounts = remember(channels) {
                                channels.groupingBy { it.group }.eachCount().toSortedMap()
                            }
                            val categories = remember(categoryCounts, favoriteIds) {
                                buildList {
                                    if (favoriteIds.isNotEmpty()) {
                                        add("★ Favoritos" to favoriteIds.size)
                                    }
                                    addAll(categoryCounts.entries.map { it.key to it.value })
                                }
                            }

                            if (selectedCategory == null && searchQuery.isBlank()) {
                                // Tela inicial de Ao Vivo: exibe apenas as Categorias com contador
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(categories, key = { it.first }) { (catName, count) ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedCategory = catName }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = catName,
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(SelectedDark)
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = count.toString(),
                                                        color = AccentBlue,
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Categoria selecionada (ou busca ativa): exibe os canais + botão voltar
                                val filteredChannels = remember(channels, selectedCategory, searchQuery, favoriteIds) {
                                    channels.filter { ch ->
                                        val matchesCategory = when (selectedCategory) {
                                            null -> true
                                            "★ Favoritos" -> favoriteIds.contains(ch.id)
                                            else -> ch.group == selectedCategory
                                        }
                                        val matchesSearch = searchQuery.isBlank() ||
                                            ch.name.contains(searchQuery, ignoreCase = true)
                                        matchesCategory && matchesSearch
                                    }
                                }

                                if (selectedCategory != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        TextButton(onClick = {
                                            selectedCategory = null
                                            searchQuery = ""
                                        }) {
                                            Text("← Categorias", color = AccentBlue)
                                        }
                                        Text(
                                            text = selectedCategory.orEmpty(),
                                            color = MutedText,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(filteredChannels, key = { it.id }) { channel ->
                                        val isFav = favoriteIds.contains(channel.id)
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { openPlayer(channel.name, channel.streamUrl) }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                AsyncImage(
                                                    model = channel.logoUrl,
                                                    contentDescription = channel.name,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(BgDark)
                                                        .padding(2.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = channel.name,
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = channel.group,
                                                        color = MutedText,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 1
                                                    )
                                                }
                                                TextButton(onClick = {
                                                    scope.launch(Dispatchers.IO) {
                                                        if (isFav) {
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
                                                }) {
                                                    Text(
                                                        text = if (isFav) "★" else "☆",
                                                        color = if (isFav) Color(0xFFFACC15) else MutedText,
                                                        style = MaterialTheme.typography.titleMedium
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
}
