package com.emergent.stryker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.emergent.stryker.data.repository.ServiceLocator
import com.emergent.stryker.tools.LocalTools
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalToolsScreen(nav: NavHostController) {
    val context = LocalContext.current
    var cmd by remember { mutableStateOf("uname -a") }
    val persisted by ServiceLocator.settings.shellHistoryFlow.collectAsState(initial = emptyList())
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Local Tools", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    if (persisted.isNotEmpty()) {
                        IconButton(onClick = {
                            scope.launch { ServiceLocator.settings.clearShellHistory() }
                        }) {
                            Icon(Icons.Default.DeleteSweep, null)
                        }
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
            Text(
                "Sandboxed shell · runs inside app data dir · no root · last 20 runs persist.",
                color = Color(0xFF8FA1AD),
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            OutlinedTextField(
                value = cmd,
                onValueChange = { cmd = it },
                label = { Text("Command (must be whitelisted)") },
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    capitalization = KeyboardCapitalization.None,
                    autoCorrect = false,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                enabled = !busy && cmd.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        val r = LocalTools.run(context, cmd)
                        val next = (listOf(r) + persisted).take(20)
                        ServiceLocator.settings.setShellHistory(next)
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (busy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp), color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Running…")
                } else Text("Run")
            }

            Spacer(Modifier.height(14.dp))
            Text("Whitelist", color = Color(0xFF8FA1AD), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            FlowRowChips(items = LocalTools.WHITELIST) { cmd = it }

            Spacer(Modifier.height(14.dp))
            if (persisted.isEmpty()) {
                Text("Output appears here. Past runs are stored in DataStore.",
                    color = Color(0xFF8FA1AD), fontSize = 12.sp)
            } else {
                persisted.forEach { res -> ResultBlock(res); Spacer(Modifier.height(10.dp)) }
            }

            Spacer(Modifier.height(20.dp))
            Surface(color = Color(0xFF111820), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("Alpine chroot (PRoot) install notes",
                        color = Color(0xFF3DDC84), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        LocalTools.chrootInstructions(context.filesDir),
                        color = Color(0xFFC9D4DC),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun FlowRowChips(items: List<String>, onClick: (String) -> Unit) {
    Column {
        items.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { cmd ->
                    Surface(
                        color = Color(0xFF19222C),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f).clickable { onClick(cmd) },
                    ) {
                        Text(
                            cmd,
                            color = Color(0xFFC9D4DC),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ResultBlock(r: LocalTools.ExecResult) {
    val statusColor = if (r.exitCode == 0) Color(0xFF3DDC84) else Color(0xFFFF8A8A)
    Surface(color = Color(0xFF111820), shape = RoundedCornerShape(10.dp)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$ ${r.command}",
                    color = Color(0xFFE6F0F5),
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                )
                Text("exit=${r.exitCode}", color = statusColor, fontSize = 11.sp)
                Spacer(Modifier.width(6.dp))
                Text("${r.durationMs}ms", color = Color(0xFF8FA1AD), fontSize = 11.sp)
            }
            if (r.stdout.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(r.stdout, color = Color(0xFFC9D4DC), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            if (r.stderr.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(r.stderr, color = Color(0xFFFF8A8A), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}
