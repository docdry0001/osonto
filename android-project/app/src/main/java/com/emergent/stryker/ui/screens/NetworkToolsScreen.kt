package com.emergent.stryker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.emergent.stryker.tools.NetworkTools
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkToolsScreen(nav: NavHostController) {
    var target by remember { mutableStateOf("") }
    var probe by remember { mutableStateOf<NetworkTools.HttpProbe?>(null) }
    var ports by remember { mutableStateOf<List<NetworkTools.PortProbe>>(emptyList()) }
    var ping by remember { mutableStateOf<NetworkTools.Reachability?>(null) }
    var dns by remember { mutableStateOf<NetworkTools.DnsLookup?>(null) }
    var hops by remember { mutableStateOf<NetworkTools.HopCount?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun run(block: suspend () -> Unit) {
        if (target.isBlank()) { error = "Target required"; return }
        error = null; busy = true
        scope.launch {
            runCatching { block() }.onFailure { error = it.message }
            busy = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Network Tools", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        containerColor = Color(0xFF0B0F14),
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            OutlinedTextField(
                value = target,
                onValueChange = { target = it; error = null },
                label = { Text("Target (host or URL)") },
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    capitalization = KeyboardCapitalization.None,
                    autoCorrect = false,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy,
                    onClick = { run { probe = NetworkTools.httpProbe(target) } },
                    modifier = Modifier.weight(1f),
                ) { Text("HTTP probe") }
                Button(
                    enabled = !busy,
                    onClick = { run { ping = NetworkTools.tcpPing(target.substringBefore('/').substringAfterLast("://")) } },
                    modifier = Modifier.weight(1f),
                ) { Text("TCP ping") }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy,
                    onClick = { run { dns = NetworkTools.dnsLookup(target) } },
                    modifier = Modifier.weight(1f),
                ) { Text("DNS lookup") }
                Button(
                    enabled = !busy,
                    onClick = { run { hops = NetworkTools.hopCount(target) } },
                    modifier = Modifier.weight(1f),
                ) { Text("Hop count") }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                enabled = !busy,
                onClick = { run { ports = NetworkTools.portScan(target) } },
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (busy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp), color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Scan common ports (24 ports, parallel)")
            }

            Spacer(Modifier.height(16.dp))
            probe?.let { p ->
                Card("HTTP probe") {
                    kv("URL", p.url)
                    kv("Status", p.status?.toString() ?: "—")
                    kv("Final URL", p.finalUrl ?: "—")
                    kv("Server", p.server ?: "—")
                    kv("Content-Type", p.contentType ?: "—")
                    kv("Content-Length", p.contentLength?.toString() ?: "—")
                    kv("Latency", "${p.latencyMs} ms")
                    p.error?.let { kv("Error", it, color = Color(0xFFFF8A8A)) }
                }
                Spacer(Modifier.height(12.dp))
            }
            ping?.let { r ->
                Card("TCP ping") {
                    kv("Host", r.host)
                    kv("Port", r.port.toString())
                    kv("Reachable", if (r.reachable) "yes" else "no",
                        color = if (r.reachable) Color(0xFF3DDC84) else Color(0xFFFF8A8A))
                    kv("Latency", "${r.latencyMs} ms")
                }
                Spacer(Modifier.height(12.dp))
            }
            dns?.let { d ->
                Card("DNS lookup") {
                    kv("Host", d.host)
                    d.error?.let { kv("Error", it, color = Color(0xFFFF8A8A)) }
                    if (d.addresses.isEmpty() && d.error == null) {
                        Text("No records.", color = Color(0xFF8FA1AD), fontSize = 12.sp)
                    }
                    d.addresses.forEach { a ->
                        kv(a.family, a.address, color = Color(0xFF3DDC84))
                    }
                    d.reverse?.let { kv("PTR", it) }
                    kv("Latency", "${d.latencyMs} ms")
                }
                Spacer(Modifier.height(12.dp))
            }
            hops?.let { h ->
                Card("Hop count (${h.minTtl ?: "unreachable"} / ${h.maxHops})") {
                    Text(
                        "Privilege-less traceroute: intermediate hop IPs require raw " +
                                "sockets (CAP_NET_RAW) which Android does not grant. This " +
                                "reports the minimum TTL that reaches the target.",
                        color = Color(0xFF8FA1AD),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    h.error?.let { kv("Error", it, color = Color(0xFFFF8A8A)) }
                    kv("Host", h.host)
                    kv("Min TTL", h.minTtl?.toString() ?: "— (no hop in ${h.maxHops})")
                    h.probes.forEach { p ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text(
                                "ttl=${p.ttl.toString().padStart(2)}",
                                color = Color(0xFFC9D4DC),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.width(70.dp),
                            )
                            Text(
                                if (p.reachable) "reached" else "expired",
                                color = if (p.reachable) Color(0xFF3DDC84) else Color(0xFF8FA1AD),
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Text("${p.latencyMs} ms", color = Color(0xFF8FA1AD), fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            if (ports.isNotEmpty()) {
                Card("Port scan (${ports.count { it.open }}/${ports.size} open)") {
                    ports.forEach { pr ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                pr.port.toString().padStart(5),
                                color = Color(0xFFC9D4DC),
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.width(64.dp),
                            )
                            Text(
                                if (pr.open) "open" else "closed",
                                color = if (pr.open) Color(0xFF3DDC84) else Color(0xFF8FA1AD),
                                fontSize = 13.sp,
                                fontWeight = if (pr.open) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                            )
                            Text("${pr.latencyMs} ms", color = Color(0xFF8FA1AD), fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun Card(title: String, body: @Composable ColumnScope.() -> Unit) {
    Surface(color = Color(0xFF111820), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, color = Color(0xFF8FA1AD), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            body()
        }
    }
}

@Composable
private fun kv(k: String, v: String, color: Color = Color(0xFFE6F0F5)) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(k, color = Color(0xFF8FA1AD), fontSize = 12.sp, modifier = Modifier.width(120.dp))
        Text(v, color = color, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
}
