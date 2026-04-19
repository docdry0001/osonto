package com.emergent.stryker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.emergent.stryker.data.repository.ServiceLocator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(nav: NavHostController) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        url = ServiceLocator.settings.backendUrlFlow.first()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.SemiBold) },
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
            Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Backend URL",
                color = Color(0xFF8FA1AD),
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedTextField(
                value = url,
                onValueChange = { url = it; saved = false },
                singleLine = true,
                label = { Text("http://host:port/") },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Emulator loopback → http://10.0.2.2:8001/\n" +
                        "Local device on same Wi-Fi → http://<LAN-IP>:8001/\n" +
                        "Remote deployment → https://your-domain/",
                color = Color(0xFF8FA1AD),
                style = MaterialTheme.typography.bodySmall,
            )
            Button(
                onClick = {
                    scope.launch {
                        ServiceLocator.settings.setBackendUrl(url)
                        saved = true
                    }
                },
            ) { Text("Save") }
            if (saved) {
                Text("Saved. New requests will use the updated URL.",
                    color = Color(0xFF3DDC84),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
