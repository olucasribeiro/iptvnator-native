package com.lucas.iptvnator.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.Coil
import com.lucas.iptvnator.core.database.prefs.AppSettings

private val BgDark = Color(0xFF0F1117)
private val SurfaceDark = Color(0xFF1C212E)
private val AccentPurple = Color(0xFF7C4DFF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }

    var userAgent by remember { mutableStateOf(settings.userAgent) }
    var streamFormat by remember { mutableStateOf(settings.streamFormat) }
    var autoLoad by remember { mutableStateOf(settings.autoLoadLastPlaylist) }
    var epgUrl by remember { mutableStateOf(settings.epgUrl) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurações") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Voltar", color = AccentPurple)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF141820),
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = BgDark
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Player & Stream
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Player & Stream", style = MaterialTheme.typography.titleMedium, color = AccentPurple)

                    Text("Formato padrão de transmissão ao vivo:", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = streamFormat == "ts",
                            onClick = { streamFormat = "ts" },
                            label = { Text("MPEG-TS (.ts)") }
                        )
                        FilterChip(
                            selected = streamFormat == "m3u8",
                            onClick = { streamFormat = "m3u8" },
                            label = { Text("HLS (.m3u8)") }
                        )
                    }

                    OutlinedTextField(
                        value = userAgent,
                        onValueChange = { userAgent = it },
                        label = { Text("User-Agent customizado") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Comportamento & EPG
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Geral & EPG", style = MaterialTheme.typography.titleMedium, color = AccentPurple)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-carregar última lista", color = Color.White)
                            Text(
                                "Abre a playlist ativa automaticamente ao iniciar",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF9AA4B2)
                            )
                        }
                        Switch(
                            checked = autoLoad,
                            onCheckedChange = { autoLoad = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = AccentPurple)
                        )
                    }

                    OutlinedTextField(
                        value = epgUrl,
                        onValueChange = { epgUrl = it },
                        label = { Text("URL EPG (XMLTV) opcional") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Ações
            Button(
                onClick = {
                    settings.userAgent = userAgent
                    settings.streamFormat = streamFormat
                    settings.autoLoadLastPlaylist = autoLoad
                    settings.epgUrl = epgUrl
                    statusMessage = "Configurações salvas! (aplicado ao recarregar canais)"
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Salvar Configurações", color = Color.White)
            }

            OutlinedButton(
                onClick = {
                    val loader = Coil.imageLoader(context)
                    loader.memoryCache?.clear()
                    loader.diskCache?.clear()
                    statusMessage = "Cache de logos (Coil) limpo com sucesso."
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Limpar cache de logos (Coil)", color = Color(0xFFCBD5E1))
            }

            statusMessage?.let { msg ->
                Text(text = msg, color = Color(0xFF4ADE80), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
