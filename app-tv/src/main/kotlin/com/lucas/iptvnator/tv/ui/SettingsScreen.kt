package com.lucas.iptvnator.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.*
import coil.Coil
import com.lucas.iptvnator.core.database.prefs.AppSettings

private val BgDark = Color(0xFF0F1117)
private val SurfaceDark = Color(0xFF1C212E)
private val AccentPurple = Color(0xFF7C4DFF)
private val AccentPurpleFocus = Color(0xFF9E7AFF)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }

    var userAgent by remember { mutableStateOf(settings.userAgent) }
    var streamFormat by remember { mutableStateOf(settings.streamFormat) }
    var autoLoad by remember { mutableStateOf(settings.autoLoadLastPlaylist) }
    var epgUrl by remember { mutableStateOf(settings.epgUrl) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AccentPurpleFocus,
        unfocusedBorderColor = Color(0xFF2D3548),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color(0xFFE2E8F0),
        focusedLabelColor = AccentPurpleFocus,
        unfocusedLabelColor = Color(0xFF94A3B8),
        cursorColor = AccentPurpleFocus,
        focusedContainerColor = Color(0xFF141820),
        unfocusedContainerColor = Color(0xFF12161F)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(32.dp)
    ) {
        Column(
            modifier = Modifier
                .width(640.dp)
                .align(Alignment.Center)
                .background(SurfaceDark, shape = MaterialTheme.shapes.large)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Configurações — Iptvnator TV",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.colors(
                        containerColor = Color(0xFF2D3548),
                        focusedContainerColor = AccentPurple,
                        contentColor = Color.White
                    )
                ) {
                    Text("Voltar")
                }
            }

            Text("Formato padrão do Stream:", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = { streamFormat = "ts" },
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (streamFormat == "ts") AccentPurple else Color(0xFF2D3548),
                        focusedContainerColor = AccentPurpleFocus,
                        contentColor = Color.White
                    ),
                    shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small)
                ) {
                    Text("MPEG-TS (.ts)", modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                }
                Surface(
                    onClick = { streamFormat = "m3u8" },
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (streamFormat == "m3u8") AccentPurple else Color(0xFF2D3548),
                        focusedContainerColor = AccentPurpleFocus,
                        contentColor = Color.White
                    ),
                    shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small)
                ) {
                    Text("HLS (.m3u8)", modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                }
            }

            OutlinedTextField(
                value = userAgent,
                onValueChange = { userAgent = it },
                label = { Text("User-Agent customizado") },
                singleLine = true,
                colors = textFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = epgUrl,
                onValueChange = { epgUrl = it },
                label = { Text("URL EPG (XMLTV) opcional") },
                singleLine = true,
                colors = textFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                onClick = { autoLoad = !autoLoad },
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color(0xFF141820),
                    focusedContainerColor = AccentPurple,
                    contentColor = Color.White
                ),
                shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Auto-carregar última playlist ao abrir")
                    Text(if (autoLoad) "ATIVADO" else "DESATIVADO", color = if (autoLoad) Color(0xFF4ADE80) else Color(0xFFF87171))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        settings.userAgent = userAgent
                        settings.streamFormat = streamFormat
                        settings.autoLoadLastPlaylist = autoLoad
                        settings.epgUrl = epgUrl
                        statusMessage = "Configurações salvas!"
                    },
                    colors = ButtonDefaults.colors(
                        containerColor = AccentPurple,
                        focusedContainerColor = AccentPurpleFocus,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Salvar")
                }

                Button(
                    onClick = {
                        val loader = Coil.imageLoader(context)
                        loader.memoryCache?.clear()
                        loader.diskCache?.clear()
                        statusMessage = "Cache de logos (Coil) limpo!"
                    },
                    colors = ButtonDefaults.colors(
                        containerColor = Color(0xFF2D3548),
                        focusedContainerColor = Color(0xFFDA3633),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Limpar Cache")
                }
            }

            statusMessage?.let { msg ->
                Text(text = msg, color = Color(0xFF4ADE80), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
