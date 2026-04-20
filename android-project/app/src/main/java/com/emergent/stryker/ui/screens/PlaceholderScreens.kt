package com.emergent.stryker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModulesManagerScreen(nav: NavHostController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Modules Manager", fontWeight = FontWeight.SemiBold) },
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
            Text(
                "Enable / disable feature modules",
                color = Color(0xFF3DDC84),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Each module is a discrete Compose destination backed by its own " +
                        "repository. Feature flags live in SettingsStore and can be " +
                        "toggled at runtime without a rebuild.",
                color = Color(0xFFC9D4DC),
            )
            Text(
                "Ship a new module by adding a `composable(route)` entry in " +
                        "StrykerNavHost.kt and a Module record in HomeScreen.kt.",
                color = Color(0xFF8FA1AD),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
