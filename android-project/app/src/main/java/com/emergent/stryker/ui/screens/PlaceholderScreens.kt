package com.emergent.stryker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkToolsScreen(nav: NavHostController) = PlaceholderScreen(
    nav = nav,
    title = "Network Tools",
    subtitle = "Ping · Traceroute · Port scan · HTTP probe",
    body = "Planned modules. The repository layer is ready to plug in " +
            "Nmap / Nping-style scanners or HTTP probes. Wire them through a " +
            "NetworkRepository on top of OkHttp or Jvm sockets.",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalToolsScreen(nav: NavHostController) = PlaceholderScreen(
    nav = nav,
    title = "Local Tools",
    subtitle = "Alpine / chroot-like environment",
    body = "Install an Alpine rootfs via PRoot or an Android-hosted Linux " +
            "(e.g. Termux-style). The ToolsRepository can spawn sub-processes " +
            "through android.system.Os.exec and stream output to Compose.",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModulesManagerScreen(nav: NavHostController) = PlaceholderScreen(
    nav = nav,
    title = "Modules Manager",
    subtitle = "Enable / disable feature modules",
    body = "Each module is a discrete Compose destination backed by its own " +
            "repository. Flip feature flags in SettingsStore to toggle them " +
            "without rebuilding.",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceholderScreen(
    nav: NavHostController,
    title: String,
    subtitle: String,
    body: String,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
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
            Modifier.padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(subtitle, color = Color(0xFF3DDC84), fontWeight = FontWeight.SemiBold)
            Text(body, color = Color(0xFFC9D4DC))
            Text(
                "Placeholder — implement in a follow-up milestone.",
                color = Color(0xFF8FA1AD),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
