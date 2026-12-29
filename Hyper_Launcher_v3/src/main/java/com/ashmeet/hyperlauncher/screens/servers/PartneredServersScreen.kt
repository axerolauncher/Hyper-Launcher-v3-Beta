package com.ashmeet.hyperlauncher.screens.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import java.net.NetworkInterface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.ashmeet.hyperlauncher.extra.ExtraConstants
import com.ashmeet.hyperlauncher.extra.ExtraCore
import com.ashmeet.hyperlauncher.instances.Instances
import com.ashmeet.hyperlauncher.servers.PartneredServer
import com.ashmeet.hyperlauncher.servers.ServerUtils
import com.ashmeet.hyperlauncher.utils.horizon.HorizonUtils
import com.ashmeet.hyperlauncher.utils.translation.translatedText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
fun PartneredServersScreen(
) {
    val context = LocalContext.current
    var servers by remember { mutableStateOf<List<PartneredServer>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    val selectedInstance = remember {
        try { Instances.loadSelectedInstance() } catch (_: Exception) { null }
    }

    suspend fun loadServers(force: Boolean = false) {
        isLoading = true
        val list = ServerUtils.fetchPartneredServers(forceRefresh = force)
        withContext(Dispatchers.Main) {
            servers = list
            isLoading = false
        }

        withContext(Dispatchers.IO) {
            list.indices.forEach { index ->
                val pinged = ServerUtils.pingServer(list[index])
                withContext(Dispatchers.Main) {
                    servers = servers.toMutableList().also { mutable ->
                        if (index < mutable.size) {
                            mutable[index] = pinged
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadServers(force = false)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            if (isLoading && servers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LoadingIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = translatedText("Loading Partner Servers..."),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 300.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) { HotspotMultiplayerCard() }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        MyServersCard(onJoin = { address ->
                            val isHorizon = HorizonUtils.isHorizonInstance(
                                selectedInstance?.versionId,
                                selectedInstance?.selectedRuntime
                            )
                            if (isHorizon) {
                                val instanceName = selectedInstance?.name ?: selectedInstance?.versionId ?: "Horizon Instance"
                                HorizonUtils.launchHorizonQuickPlayServer(context, instanceName, address)
                            } else {
                                ExtraCore.setValue(ExtraConstants.QUICK_PLAY_SERVER, address)
                                ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true)
                            }
                        })
                    }
                    items(servers, key = { it.id }) { server ->
                        FeatherServerCard(
                            server = server,
                            onClick = {
                                val isHorizon = HorizonUtils.isHorizonInstance(
                                    selectedInstance?.versionId,
                                    selectedInstance?.selectedRuntime
                                )
                                if (isHorizon) {
                                    val instanceName = selectedInstance?.name ?: selectedInstance?.versionId ?: "Horizon Instance"
                                    HorizonUtils.launchHorizonQuickPlayServer(context, instanceName, server.address)
                                } else {
                                    ExtraCore.setValue(ExtraConstants.QUICK_PLAY_SERVER, server.address)
                                    ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeatherServerCard(
    server: PartneredServer,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (server.bannerUrl.isNotBlank()) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(server.bannerUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = server.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingIndicator(modifier = Modifier.size(24.dp))
                        }
                    },
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Dns,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.4f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = translatedText("Play Now"),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = translatedText("Play Now"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        if (server.iconUrl.isNotBlank()) {
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(server.iconUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }

                        // Server Name
                        Text(
                            text = server.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Online Status / Ping Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (server.isOnline == true) Color(0xFF4CAF50) else Color(0xFFE53935))
                        )
                        if (server.pingMs > 0) {
                            Text(
                                text = "${server.pingMs}ms",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}


fun localIpAddresses(): List<String> {
    val out = mutableListOf<String>()
    try {
        val ifaces = NetworkInterface.getNetworkInterfaces()
        while (ifaces.hasMoreElements()) {
            val iface = ifaces.nextElement()
            if (!iface.isUp || iface.isLoopback) continue
            val addrs = iface.inetAddresses
            while (addrs.hasMoreElements()) {
                val a = addrs.nextElement()
                val host = a.hostAddress ?: continue
                if (!a.isLoopbackAddress && host.count { it == '.' } == 3) out.add(host)
            }
        }
    } catch (_: Exception) {}
    return out.distinct()
}

@Composable
fun HotspotMultiplayerCard() {
    val context = LocalContext.current
    var ips by remember { mutableStateOf(localIpAddresses()) }
    val join = ips.firstOrNull()?.let { "$it:25565" }
    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Hotspot Multiplayer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (join != null) {
                Text("Join address: $join", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            } else {
                Text("No local IP found. Turn on your phone hotspot or connect to Wi-Fi, then tap Refresh.", style = MaterialTheme.typography.bodyMedium)
            }
            Text("Host steps: 1) Turn on hotspot. 2) Friends connect to your hotspot. 3) Open your world, pause, Open to LAN (port 25565 if asked). 4) Friends add server with the join address above.", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = join != null, onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("join", join))
                    Toast.makeText(context, "Copied $join", Toast.LENGTH_SHORT).show()
                }) { Text("Copy") }
                OutlinedButton(enabled = join != null, onClick = {
                    val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Join my Minecraft world: $join") }
                    context.startActivity(Intent.createChooser(i, "Share join address"))
                }) { Text("Share") }
                OutlinedButton(onClick = { ips = localIpAddresses() }) { Text("Refresh") }
                TextButton(onClick = {
                    try { context.startActivity(Intent("android.settings.TETHER_SETTINGS")) }
                    catch (_: Exception) { try { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) } catch (_: Exception) {} }
                }) { Text("Hotspot Settings") }
            }
        }
    }
}

/** Validate "host" or "host:port". Returns normalized address or null. */
fun parseServerAddress(input: String): String? {
    val s = input.trim()
    if (s.isEmpty() || s.contains(' ') || s.contains('/')) return null
    val parts = s.split(":")
    if (parts.size > 2) return null
    val host = parts[0]
    if (!host.matches(Regex("[A-Za-z0-9._-]+")) || host.startsWith(".") || host.endsWith(".")) return null
    val port = if (parts.size == 2) parts[1].toIntOrNull() ?: return null else 25565
    if (port !in 1..65535) return null
    return "$host:$port"
}

suspend fun pingAddress(address: String): Long? = withContext(Dispatchers.IO) {
    val parsed = parseServerAddress(address) ?: return@withContext null
    val host = parsed.substringBefore(":")
    val port = parsed.substringAfter(":").toInt()
    val start = System.currentTimeMillis()
    try {
        java.net.Socket().use { it.connect(java.net.InetSocketAddress(host, port), 3000) }
        System.currentTimeMillis() - start
    } catch (_: Exception) { null }
}

@Composable
fun MyServersCard(onJoin: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("my_servers", Context.MODE_PRIVATE) }
    var servers by remember {
        mutableStateOf(
            (prefs.getString("list", "") ?: "").split("\n").filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val p = line.split("|", limit = 2)
                    if (p.size == 2) p[0] to p[1] else null
                }
        )
    }
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(-1) }
    var status by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    fun save(list: List<Pair<String, String>>) {
        servers = list
        prefs.edit().putString("list", list.joinToString("\n") { "${it.first}|${it.second}" }).apply()
    }

    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("My Servers / Direct Connect", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            androidx.compose.material3.OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("Server name") }, modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            androidx.compose.material3.OutlinedTextField(
                value = address, onValueChange = { address = it },
                label = { Text("Address (example: play.example.com or 192.168.1.5:25565)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                isError = address.isNotBlank() && parseServerAddress(address) == null
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val parsed = parseServerAddress(address)
                    if (parsed == null) {
                        Toast.makeText(context, "Invalid address. Use host or host:port", Toast.LENGTH_SHORT).show()
                    } else {
                        val entry = (name.ifBlank { parsed }) to parsed
                        save(if (editing >= 0) servers.toMutableList().also { it[editing] = entry } else servers + entry)
                        name = ""; address = ""; editing = -1
                    }
                }) { Text(if (editing >= 0) "Save" else "Add Server") }
                OutlinedButton(onClick = {
                    val parsed = parseServerAddress(address)
                    if (parsed == null) Toast.makeText(context, "Invalid address", Toast.LENGTH_SHORT).show()
                    else onJoin(parsed)
                }) { Text("Direct Connect") }
                if (editing >= 0) TextButton(onClick = { editing = -1; name = ""; address = "" }) { Text("Cancel") }
            }
            servers.forEachIndexed { index, (serverName, serverAddress) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(serverName, fontWeight = FontWeight.Bold)
                        Text(serverAddress + (status[serverAddress]?.let { "  •  $it" } ?: ""), style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { onJoin(serverAddress) }) { Text("Join") }
                    OutlinedButton(onClick = {
                        status = status + (serverAddress to "pinging...")
                        scope.launch {
                            val ms = pingAddress(serverAddress)
                            status = status + (serverAddress to if (ms != null) "online ${ms}ms" else "offline / no reply")
                        }
                    }) { Text("Ping") }
                    TextButton(onClick = { editing = index; name = serverName; address = serverAddress }) { Text("Edit") }
                    TextButton(onClick = { save(servers.filterIndexed { i, _ -> i != index }) }) { Text("Delete") }
                }
            }
            if (servers.isEmpty()) Text("No saved servers yet. Add one above, or use Direct Connect.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
