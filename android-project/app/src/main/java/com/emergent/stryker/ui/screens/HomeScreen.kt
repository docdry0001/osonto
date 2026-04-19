package com.emergent.stryker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.emergent.stryker.ui.nav.Routes

private data class Module(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val accent: Color = Color(0xFF3DDC84),
    val highlight: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(nav: NavHostController) {
    val modules = listOf(
        Module("osint", "OSINT", "AI agent recon", Icons.Default.Radar, Routes.OSINT, highlight = true),
        Module("network", "Network", "Scanners & probes", Icons.Default.Wifi, Routes.NETWORK),
        Module("local", "Local", "Chroot tools", Icons.Default.Laptop, Routes.LOCAL),
        Module("modules", "Modules", "Manager", Icons.Default.Apps, Routes.MODULES),
        Module("history", "History", "Past scans", Icons.Default.History, Routes.HISTORY),
        Module("settings", "Settings", "Backend URL", Icons.Default.Settings, Routes.SETTINGS),
    )
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Stryker Modern", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
        },
        containerColor = Color(0xFF0B0F14),
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(horizontal = 16.dp),
        ) {
            Text(
                text = "Cybersecurity toolbox · AI OSINT assistant",
                color = Color(0xFF8FA1AD),
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(modules, key = { it.id }) { m ->
                    ModuleCard(m, onClick = { nav.navigate(m.route) })
                }
            }
        }
    }
}

@Composable
private fun ModuleCard(m: Module, onClick: () -> Unit) {
    val border = if (m.highlight) Color(0xFF3DDC84) else Color(0xFF1F2A35)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .background(Color(0xFF111820), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(m.icon, contentDescription = m.title, tint = m.accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            if (m.highlight) {
                Text(
                    "NEW",
                    color = m.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(border.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Column {
            Text(m.title, color = Color(0xFFE6F0F5), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(m.subtitle, color = Color(0xFF8FA1AD), fontSize = 12.sp)
        }
    }
}
