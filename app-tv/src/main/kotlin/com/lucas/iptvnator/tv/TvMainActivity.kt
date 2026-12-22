package com.lucas.iptvnator.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import androidx.tv.material3.*
import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.player.IptvPlayerController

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
    val playerController = remember { IptvPlayerController(context) }

    // Lista inicial de exemplo para validar foco D-Pad + reprodução Media3
    val sampleChannels = remember {
        listOf(
            Channel(
                id = "1",
                name = "Teste HLS (Mux)",
                streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                group = "Ao Vivo"
            ),
            Channel(
                id = "2",
                name = "Big Buck Bunny (Demo)",
                streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                group = "VOD"
            )
        )
    }

    var selectedChannel by remember { mutableStateOf(sampleChannels.first()) }

    DisposableEffect(Unit) {
        playerController.play(selectedChannel.streamUrl)
        onDispose { playerController.release() }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1015))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Barra lateral com foco D-Pad nativo (Compose for TV)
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
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(sampleChannels, key = { it.id }) { channel ->
                    val isSelected = channel.id == selectedChannel.id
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
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.bodyLarge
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

        // Player nativo Media3 / ExoPlayer ocupando o resto da tela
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
