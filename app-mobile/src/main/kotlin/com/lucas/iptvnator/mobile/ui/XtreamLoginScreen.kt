package com.lucas.iptvnator.mobile.ui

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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.lucas.iptvnator.core.database.IptvDatabase
import com.lucas.iptvnator.core.database.entity.PlaylistEntity
import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.model.XtreamCredentials
import com.lucas.iptvnator.core.network.XtreamClientFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun XtreamLoginScreen(
    onConnected: (List<Channel>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { IptvDatabase.getInstance(context) }
    val savedPlaylists by db.playlistDao().observeAll().collectAsState(initial = emptyList())

    var playlistName by remember { mutableStateOf("Minha Lista Xtream") }
    var serverUrl by remember { mutableStateOf("http://") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun connectAndLoad(
        name: String,
        url: String,
        user: String,
        pass: String,
        existingId: Long? = null
    ) {
        errorMessage = null
        isLoading = true
        scope.launch {
            try {
                val credentials = XtreamCredentials(
                    serverUrl = url.trim(),
                    username = user.trim(),
                    password = pass.trim()
                )
                val channels = withContext(Dispatchers.IO) {
                    val api = XtreamClientFactory.create(credentials)
                    val liveStreams = api.getLiveStreams(
                        username = credentials.username,
                        password = credentials.password
                    )

                    val playlistDao = db.playlistDao()
                    playlistDao.clearActive()
                    if (existingId != null) {
                        playlistDao.setActive(existingId)
                    } else {
                        val newId = playlistDao.insert(
                            PlaylistEntity(
                                name = name.ifBlank { "Xtream" },
                                type = "XTREAM",
                                serverUrl = credentials.serverUrl,
                                username = credentials.username,
                                password = credentials.password,
                                isActive = true
                            )
                        )
                        playlistDao.setActive(newId)
                    }

                    liveStreams.map { stream ->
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
                }
                onConnected(channels)
            } catch (e: Exception) {
                errorMessage = "Falha ao conectar: ${e.message ?: "verifique URL, usuário e senha"}"
            } finally {
                isLoading = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (savedPlaylists.isNotEmpty()) {
            item {
                Text(
                    text = "Playlists Salvas (1 clique)",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF58A6FF)
                )
            }

            items(savedPlaylists, key = { it.id }) { playlist ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1B1F27),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isLoading) {
                            connectAndLoad(
                                name = playlist.name,
                                url = playlist.serverUrl,
                                user = playlist.username.orEmpty(),
                                pass = playlist.password.orEmpty(),
                                existingId = playlist.id
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = playlist.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = playlist.serverUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF8B949E)
                            )
                        }
                        TextButton(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    db.playlistDao().delete(playlist)
                                }
                            }
                        ) {
                            Text("Excluir", color = Color(0xFFF85149))
                        }
                    }
                }
            }

            item {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = Color(0xFF30363D)
                )
            }
        }

        item {
            Text(
                text = "Conectar Nova Lista Xtream",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
        }

        item {
            OutlinedTextField(
                value = playlistName,
                onValueChange = { playlistName = it },
                label = { Text("Nome da lista") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text("Server URL (ex: http://servidor:8080)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        errorMessage?.let { msg ->
            item {
                Text(text = msg, color = MaterialTheme.colorScheme.error)
            }
        }

        item {
            Button(
                onClick = {
                    connectAndLoad(playlistName, serverUrl, username, password)
                },
                enabled = !isLoading && serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Text("Salvar e Carregar Canais")
                }
            }
        }
    }
}
