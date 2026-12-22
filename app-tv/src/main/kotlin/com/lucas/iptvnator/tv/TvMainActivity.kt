package com.lucas.iptvnator.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import androidx.tv.material3.*
import com.lucas.iptvnator.core.database.IptvDatabase
import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.model.XtreamCredentials
import com.lucas.iptvnator.core.network.XtreamClientFactory
import com.lucas.iptvnator.core.player.IptvPlayerController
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
            TvXtreamLoginScreen(
                onConnected = { loaded ->
                    channels = loaded
                    selectedChannel = loaded.firstOrNull()
                    selectedChannel?.let { playerController.play(it.streamUrl) }
                }
            )
        }

        else -> {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0E1015))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Iptvnator for android",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(channels, key = { it.id }) { channel ->
                            val isSelected = channel.id == selectedChannel?.id
                            Surface(
                                onClick = {
                                    selectedChannel = channel
                                    playerController.play(channel.streamUrl)
                                },
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = if (isSelected) Color(0xFF1F6FEB) else Color(0xFF1B1F27),
                                    focusedContainerColor = Color(0xFF388BFD),
                                    contentColor = Color.White
                                ),
                                shape = ClickableSurfaceDefaults.shape(
                                    shape = MaterialTheme.shapes.medium
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(text = channel.name, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = channel.group,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFB0B8C4)
                                    )
                                }
                            }
                        }
                    }

                    // Botão Trocar Lista / Sair
                    Surface(
                        onClick = {
                            playerController.stop()
                            scope.launch(Dispatchers.IO) {
                                db.playlistDao().clearActive()
                            }
                            selectedChannel = null
                            channels = emptyList()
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
