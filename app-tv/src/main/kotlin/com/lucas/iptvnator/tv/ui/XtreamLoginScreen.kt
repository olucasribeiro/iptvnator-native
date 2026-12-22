package com.lucas.iptvnator.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.tv.material3.*
import com.lucas.iptvnator.core.database.IptvDatabase
import com.lucas.iptvnator.core.database.entity.PlaylistEntity
import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.model.XtreamCredentials
import com.lucas.iptvnator.core.network.XtreamClientFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvXtreamLoginScreen(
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
                                name = name.ifBlank { "Xtream TV" },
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

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFF388BFD),
        unfocusedBorderColor = Color(0xFF3B4352),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color(0xFFE6EDF3),
        focusedLabelColor = Color(0xFF58A6FF),
        unfocusedLabelColor = Color(0xFF8B949E),
        cursorColor = Color(0xFF58A6FF),
        focusedContainerColor = Color(0xFF161B22),
        unfocusedContainerColor = Color(0xFF12161C)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1015))
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Coluna esquerda: Playlists salvas (1 clique no D-Pad)
            if (savedPlaylists.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .width(300.dp)
                        .heightIn(max = 420.dp)
                        .background(Color(0xFF141820), shape = MaterialTheme.shapes.large)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Playlists Salvas",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF58A6FF)
                    )

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(savedPlaylists, key = { it.id }) { playlist ->
                            Surface(
                                onClick = {
                                    if (!isLoading) {
                                        connectAndLoad(
                                            name = playlist.name,
                                            url = playlist.serverUrl,
                                            user = playlist.username.orEmpty(),
                                            pass = playlist.password.orEmpty(),
                                            existingId = playlist.id
                                        )
                                    }
                                },
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = Color(0xFF1B1F27),
                                    focusedContainerColor = Color(0xFF388BFD),
                                    contentColor = Color.White
                                ),
                                shape = ClickableSurfaceDefaults.shape(
                                    shape = MaterialTheme.shapes.medium
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(text = playlist.name, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = playlist.serverUrl,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFB0B8C4)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Coluna direita: Novo login Xtream
            Column(
                modifier = Modifier
                    .width(440.dp)
                    .background(Color(0xFF141820), shape = MaterialTheme.shapes.large)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Iptvnator for android — TV",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )

                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    label = { Text("Nome da lista") },
                    singleLine = true,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Server URL (ex: http://servidor:8080)") },
                    singleLine = true,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    colors = textFieldColors,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = Color(0xFFF85149),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        if (!isLoading && serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank()) {
                            connectAndLoad(playlistName, serverUrl, username, password)
                        }
                    },
                    colors = ButtonDefaults.colors(
                        containerColor = Color(0xFF1F6FEB),
                        focusedContainerColor = Color(0xFF388BFD),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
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
}
