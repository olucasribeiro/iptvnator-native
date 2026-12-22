package com.lucas.iptvnator.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.tv.material3.*
import coil.compose.AsyncImage
import com.lucas.iptvnator.core.database.IptvDatabase
import com.lucas.iptvnator.core.database.entity.FavoriteEntity
import com.lucas.iptvnator.core.database.prefs.AppSettings
import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.model.XtreamCredentials
import com.lucas.iptvnator.core.network.XtreamLoader
import com.lucas.iptvnator.core.player.IptvPlayerController
import com.lucas.iptvnator.tv.ui.TvSeriesBrowser
import com.lucas.iptvnator.tv.ui.TvSettingsScreen
import com.lucas.iptvnator.tv.ui.TvVodBrowser
import com.lucas.iptvnator.tv.ui.TvXtreamLoginScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BgDark = Color(0xFF0D1117)
private val RailDark = Color(0xFF11161F)
private val SurfaceDark = Color(0xFF181E29)
private val SelectedDark = Color(0xFF232D3F)
private val AccentBlue = Color(0xFF60A5FA)
private val MutedText = Color(0xFF94A3B8)

class TvMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BgDark,
                    surface = SurfaceDark,
                    primary = AccentBlue
                )
            ) {
                TvAppRoot()
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvAppRoot() {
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
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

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

    when {
        showSettings -> {
            TvSettingsScreen(onBack = { showSettings = false })
        }

        isCheckingSaved -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgDark),
                contentAlignment = Alignment.Center
            ) {
                Text("Carregando...", color = MutedText)
            }
        }

        currentCredentials == null -> {
            TvXtreamLoginScreen(
                onLoaded = { creds, loadedChannels ->
                    currentCredentials = creds
                    channels = loadedChannels
                    activeTab = "LIVE"
                    selectedCategory = null
                }
            )
        }

        else -> {
            val creds = currentCredentials!!
            val searchColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentBlue,
                unfocusedBorderColor = Color(0xFF222B3B),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedLabelColor = AccentBlue,
                unfocusedLabelColor = MutedText,
                cursorColor = AccentBlue,
                focusedContainerColor = SurfaceDark,
                unfocusedContainerColor = SurfaceDark
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgDark)
            ) {
                // 1. Rail lateral padrão IPTVnator (D-Pad)
                Column(
                    modifier = Modifier
                        .width(128.dp)
                        .fillMaxHeight()
                        .background(RailDark)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "IPTVnator",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )

                    listOf(
                        "LIVE" to "TV ao Vivo",
                        "VOD" to "Filmes",
                        "SERIES" to "Séries"
                    ).forEach { (key, label) ->
                        val isSelected = activeTab == key
                        Surface(
                            onClick = {
                                activeTab = key
                                selectedCategory = null
                                searchQuery = ""
                            },
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (isSelected) SelectedDark else SurfaceDark,
                                focusedContainerColor = AccentBlue,
                                contentColor = if (isSelected) AccentBlue else Color.White
                            ),
                            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        onClick = { showSettings = true },
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = SurfaceDark,
                            focusedContainerColor = AccentBlue,
                            contentColor = Color.White
                        ),
                        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Configurações",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            playerController.stop()
                            scope.launch {
                                withContext(Dispatchers.IO) { db.playlistDao().clearActive() }
                                currentCredentials = null
                                channels = emptyList()
                                selectedCategory = null
                            }
                        },
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = SurfaceDark,
                            focusedContainerColor = Color(0xFFDC2626),
                            contentColor = Color.White
                        ),
                        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Fontes",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        )
                    }
                }

                // 2. Painel central (Categorias primeiro no Ao Vivo / Grade 2:3 em Filmes e Séries)
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Buscar") },
                        singleLine = true,
                        colors = searchColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    when (activeTab) {
                        "VOD" -> {
                            TvVodBrowser(
                                credentials = creds,
                                searchQuery = searchQuery,
                                onPlayStream = { url -> playerController.play(url) }
                            )
                        }

                        "SERIES" -> {
                            TvSeriesBrowser(
                                credentials = creds,
                                searchQuery = searchQuery,
                                onPlayStream = { url -> playerController.play(url) }
                            )
                        }

                        else -> {
                            val categoryCounts = remember(channels) {
                                channels.groupingBy { it.group }.eachCount().toSortedMap()
                            }
                            val categories = remember(categoryCounts, favoriteIds) {
                                buildList {
                                    if (favoriteIds.isNotEmpty()) add("★ Favoritos" to favoriteIds.size)
                                    addAll(categoryCounts.entries.map { it.key to it.value })
                                }
                            }

                            if (selectedCategory == null && searchQuery.isBlank()) {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(categories, key = { it.first }) { (catName, count) ->
                                        Surface(
                                            onClick = { selectedCategory = catName },
                                            colors = ClickableSurfaceDefaults.colors(
                                                containerColor = SurfaceDark,
                                                focusedContainerColor = SelectedDark,
                                                contentColor = Color.White
                                            ),
                                            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = catName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = count.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AccentBlue
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                val filtered = remember(channels, selectedCategory, searchQuery, favoriteIds) {
                                    channels.filter { ch ->
                                        val okCat = when (selectedCategory) {
                                            null -> true
                                            "★ Favoritos" -> favoriteIds.contains(ch.id)
                                            else -> ch.group == selectedCategory
                                        }
                                        val okQuery = searchQuery.isBlank() ||
                                            ch.name.contains(searchQuery, ignoreCase = true)
                                        okCat && okQuery
                                    }
                                }

                                if (selectedCategory != null) {
                                    Surface(
                                        onClick = {
                                            selectedCategory = null
                                            searchQuery = ""
                                        },
                                        colors = ClickableSurfaceDefaults.colors(
                                            containerColor = SelectedDark,
                                            focusedContainerColor = AccentBlue,
                                            contentColor = Color.White
                                        ),
                                        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(6.dp)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "← Categorias (${selectedCategory})",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(filtered, key = { it.id }) { ch ->
                                        val isFav = favoriteIds.contains(ch.id)
                                        Surface(
                                            onClick = { playerController.play(ch.streamUrl) },
                                            colors = ClickableSurfaceDefaults.colors(
                                                containerColor = SurfaceDark,
                                                focusedContainerColor = SelectedDark,
                                                contentColor = Color.White
                                            ),
                                            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                AsyncImage(
                                                    model = ch.logoUrl,
                                                    contentDescription = ch.name,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(BgDark)
                                                )
                                                Text(
                                                    text = ch.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = if (isFav) "★" else "☆",
                                                    color = if (isFav) Color(0xFFFACC15) else MutedText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Player Media3 à direita
                Box(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .background(Color.Black)
                ) {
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
    }
}
