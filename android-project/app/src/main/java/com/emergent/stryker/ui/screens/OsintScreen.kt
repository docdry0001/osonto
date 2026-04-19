package com.emergent.stryker.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.emergent.stryker.domain.CorrelatedFact
import com.emergent.stryker.domain.Mention
import com.emergent.stryker.domain.OsintReport
import com.emergent.stryker.domain.Profile
import com.emergent.stryker.ui.components.AgentStepper
import com.emergent.stryker.ui.components.ConfidenceChip
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OsintScreen(
    nav: NavHostController,
    preloadScanId: String? = null,
    vm: OsintViewModel = viewModel(),
) {
    val ui by vm.state.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(preloadScanId) {
        if (!preloadScanId.isNullOrBlank()) vm.loadScan(preloadScanId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("OSINT Agent", fontWeight = FontWeight.SemiBold) },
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
                value = ui.target,
                onValueChange = vm::onTargetChange,
                label = { Text("Target (username / email / domain / name)") },
                singleLine = true,
                enabled = !ui.isScanning,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search,
                    capitalization = KeyboardCapitalization.None,
                    autoCorrect = false,
                ),
                leadingIcon = { Icon(Icons.Default.Search, null) },
                modifier = Modifier.fillMaxWidth(),
            )
            ui.error?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = { vm.scan() },
                    enabled = !ui.isScanning && ui.target.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) {
                    if (ui.isScanning) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Running…")
                    } else {
                        Text("Run OSINT scan")
                    }
                }
                OutlinedButton(
                    onClick = { vm.clear() },
                    enabled = !ui.isScanning && (ui.scan != null || ui.target.isNotBlank()),
                ) { Text("Clear") }
            }

            Spacer(Modifier.height(16.dp))
            if (ui.isScanning || ui.step != AgentStep.IDLE) {
                Surface(
                    color = Color(0xFF111820),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "Agent pipeline",
                            color = Color(0xFF8FA1AD),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        AgentStepper(current = ui.step)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            ui.scan?.let { scan ->
                ReportHeaderCard(
                    target = scan.target,
                    kind = scan.kind,
                    plan = scan.plan,
                    onExport = {
                        val md = renderMarkdown(scan.target, scan.kind, scan.report)
                        clipboard.setText(AnnotatedString(md))
                        scope.launch { /* no-op, could show snackbar */ }
                    },
                )
                Spacer(Modifier.height(12.dp))
                SectionCard("Executive Summary") {
                    Text(
                        text = scan.report.executive_summary.ifBlank { "No summary produced." },
                        color = Color(0xFFE6F0F5),
                        fontSize = 13.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
                ProfilesCard(scan.report.possible_profiles) { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
                Spacer(Modifier.height(12.dp))
                MentionsCard(scan.report.public_mentions)
                Spacer(Modifier.height(12.dp))
                CorrelatedCard(scan.report.correlated_data)
                Spacer(Modifier.height(12.dp))
                SectionCard("Confidence Level") {
                    Text(
                        text = scan.report.confidence_level.ifBlank { "unspecified" },
                        color = Color(0xFFE6F0F5),
                        fontSize = 13.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
                SourcesCard(scan.report.sources) { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun ReportHeaderCard(target: String, kind: String, plan: List<String>, onExport: () -> Unit) {
    Surface(color = Color(0xFF111820), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(target, color = Color(0xFFE6F0F5), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("kind: $kind", color = Color(0xFF8FA1AD), fontSize = 11.sp)
                }
                TextButton(onClick = onExport) {
                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy MD")
                }
            }
            if (plan.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Search plan", color = Color(0xFF8FA1AD), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                plan.forEach { q ->
                    Text("• $q", color = Color(0xFFC9D4DC), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Color(0xFF111820), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, color = Color(0xFF8FA1AD), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun ProfilesCard(list: List<Profile>, onOpen: (String) -> Unit) {
    SectionCard("Possible Profiles") {
        if (list.isEmpty()) {
            Text("None identified.", color = Color(0xFF8FA1AD), fontSize = 12.sp)
            return@SectionCard
        }
        list.forEach { p ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { if (p.url.isNotBlank()) onOpen(p.url) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${p.platform} — ${p.username}", color = Color(0xFFE6F0F5), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(p.url, color = Color(0xFF8FA1AD), fontSize = 11.sp)
                }
                ConfidenceChip(p.confidence)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.OpenInNew, null, tint = Color(0xFF8FA1AD), modifier = Modifier.size(16.dp))
            }
            Divider(color = Color(0xFF1B242E))
        }
    }
}

@Composable
private fun MentionsCard(list: List<Mention>) {
    SectionCard("Public Mentions") {
        if (list.isEmpty()) {
            Text("None identified.", color = Color(0xFF8FA1AD), fontSize = 12.sp)
            return@SectionCard
        }
        list.forEach { m ->
            Column(Modifier.padding(vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        m.source.ifBlank { "source" },
                        color = Color(0xFF8FA1AD),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    m.confidence?.let { ConfidenceChip(it) }
                }
                Text(m.text, color = Color(0xFFE6F0F5), fontSize = 12.sp)
                if (m.url.isNotBlank()) {
                    Text(m.url, color = Color(0xFF8FA1AD), fontSize = 10.sp)
                }
            }
            Divider(color = Color(0xFF1B242E))
        }
    }
}

@Composable
private fun CorrelatedCard(list: List<CorrelatedFact>) {
    SectionCard("Correlated Data") {
        if (list.isEmpty()) {
            Text("None.", color = Color(0xFF8FA1AD), fontSize = 12.sp)
            return@SectionCard
        }
        list.forEach { c ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(c.fact, color = Color(0xFFE6F0F5), fontSize = 13.sp)
                    if (c.evidence.isNotBlank()) {
                        Text("evidence: ${c.evidence}", color = Color(0xFF8FA1AD), fontSize = 11.sp)
                    }
                }
                ConfidenceChip(c.confidence)
            }
            Divider(color = Color(0xFF1B242E))
        }
    }
}

@Composable
private fun SourcesCard(list: List<String>, onOpen: (String) -> Unit) {
    SectionCard("Sources") {
        if (list.isEmpty()) {
            Text("No sources recorded.", color = Color(0xFF8FA1AD), fontSize = 12.sp)
            return@SectionCard
        }
        list.forEach { url ->
            Text(
                text = "• $url",
                color = Color(0xFF8FC7FF),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(url) }
                    .padding(vertical = 3.dp),
            )
        }
    }
}

private fun renderMarkdown(target: String, kind: String, r: OsintReport): String {
    fun tag(c: String?) = when (c?.lowercase()) {
        "verified" -> "[VERIFIED]"; "likely" -> "[LIKELY]"; else -> "[UNVERIFIED]"
    }
    val sb = StringBuilder()
    sb.append("# OSINT Report — $target\n")
    sb.append("_Target kind: $kind_\n\n")
    sb.append("## Executive Summary\n${r.executive_summary}\n\n")
    sb.append("## Possible Profiles\n")
    if (r.possible_profiles.isEmpty()) sb.append("_None._\n")
    r.possible_profiles.forEach { p ->
        sb.append("- ${tag(p.confidence)} **${p.platform}** — `${p.username}` → ${p.url}\n")
    }
    sb.append("\n## Public Mentions\n")
    if (r.public_mentions.isEmpty()) sb.append("_None._\n")
    r.public_mentions.forEach { m ->
        sb.append("- *${m.source}* — ${m.text} (${m.url})\n")
    }
    sb.append("\n## Correlated Data\n")
    if (r.correlated_data.isEmpty()) sb.append("_None._\n")
    r.correlated_data.forEach { c ->
        sb.append("- ${tag(c.confidence)} ${c.fact} — evidence: ${c.evidence}\n")
    }
    sb.append("\n## Confidence Level\n${r.confidence_level}\n\n## Sources\n")
    r.sources.forEach { sb.append("- $it\n") }
    return sb.toString()
}
