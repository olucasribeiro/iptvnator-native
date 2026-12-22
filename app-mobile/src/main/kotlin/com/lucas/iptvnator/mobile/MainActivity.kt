package com.lucas.iptvnator.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import com.lucas.iptvnator.core.database.IptvDatabase
import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.model.XtreamCredentials
import com.lucas.iptvnator.core.network.XtreamClientFactory
import com.lucas.iptvnator.core.player.IptvPlayerController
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

    var isCheckingSaved by remember { mutableStateOf(true) }
    var channels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var selectedChannel by remember { mutableStateOf<Channel?>(null) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            val active = db.playlistDao().getActive() ?: return@withContext emptyList()
            if (active.type != "XTREAM" || active.username.isNullOrBlank() || active.password.isNullOrBlank()) {
                return@withContext emptyList()
            }
            try {
                val credentials = XtreamCredentials(
                    serverUrl = active.serverUrl,
                    username = active.username!!,
                    password = active.password!!,
                    userAgent = active.userAgent
                )
                val api = XtreamClientFactory.create(credentials)
                api.getLiveStreams(
                    username = credentials.username,
                    password = credentials.password
                ).map { stream ->
                    Channel(
                        id = stream.stream_id.toString(),
                        name = stream.name,
                        streamUrl = XtreamClientFactory.buildLiveStreamUrl(
                            credentials = credentials,
                            streamId = stream.stream_id,
                            extension = "ts"
                        ),
                        logoUrl = stream.stream_icon,
                        group = stream.category_id ?: "Ao Vivo"
                    )
                }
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
        isCheckingSaved -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0E1015)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF388BFD))
            }
        }

        channels.isEmpty() -> {
            Scaffold(containerColor = Color(0xFF0E1015)) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    XtreamLoginScreen(
                        onConnected = { loaded ->
                            channels = loaded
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
                            TextButton(
                                onClick = {
                                    playerController.stop()
                                    scope.launch(Dispatchers.IO) {
                                        db.playlistDao().clearActive()
                                    }
                                    selectedChannel = null
                                    channels = emptyList()
                                }
                            ) {
                                Text("Trocar lista", color = Color(0xFF58A6FF))
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color(0xFF141820),
                            titleContentColor = Color.White
                        )
                    )
                },
                containerColor = Color(0xFF0E1015)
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

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(channels, key = { it.id }) { channel ->
                            val isSelected = channel.id == selectedChannel?.id
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) Color(0xFF1F6FEB) else Color(0xFF1B1F27),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedChannel = channel
                                        playerController.play(channel.streamUrl)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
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
                            }
                        }
                    }
                }
            }
        }
    }
}
