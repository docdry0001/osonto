package com.emergent.stryker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.emergent.stryker.ui.components.BiometricGate
import com.emergent.stryker.ui.components.ConfidenceChip
import com.emergent.stryker.ui.nav.Routes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(nav: NavHostController, vm: OsintViewModel = viewModel()) {
    BiometricGate(title = "Unlock history") {
        HistoryScreenContent(nav, vm)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryScreenContent(nav: NavHostController, vm: OsintViewModel) {
    val ui by vm.state.collectAsState()
    LaunchedEffect(Unit) { vm.refreshHistory() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("History", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    IconButton(onClick = { vm.refreshHistory() }) {
                        Icon(Icons.Default.Refresh, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        containerColor = Color(0xFF0B0F14),
    ) { padding ->
        if (ui.history.isEmpty()) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No past scans yet.", color = Color(0xFF8FA1AD))
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            items(ui.history, key = { it.id }) { s ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF111820), RoundedCornerShape(10.dp))
                        .clickable { nav.navigate(Routes.osintDetail(s.id)) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.target, color = Color(0xFFE6F0F5), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("${s.kind} · ${s.created_at.take(19).replace('T', ' ')}",
                            color = Color(0xFF8FA1AD), fontSize = 11.sp)
                    }
                    s.confidence_level?.let { ConfidenceChip(it.split(' ').firstOrNull()) }
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = { vm.deleteHistory(s.id) }) {
                        Icon(Icons.Default.Delete, null, tint = Color(0xFF8FA1AD))
                    }
                }
            }
        }
    }
}
