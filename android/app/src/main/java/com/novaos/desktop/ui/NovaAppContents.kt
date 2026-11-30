package com.novaos.desktop.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.novaos.desktop.BuildConfig
import com.novaos.desktop.model.NovaCalculator
import com.novaos.desktop.system.DeviceSnapshot
import com.novaos.desktop.system.InstalledAppInfo
import com.novaos.desktop.system.SystemDiagnostics
import com.novaos.desktop.system.VirtualizationProbe
import com.novaos.desktop.system.WorkspaceStorage
import java.util.Locale

@Composable
fun FilesAppContent(storage: WorkspaceStorage) {
    var entries by remember { mutableStateOf(storage.listWorkspace()) }
    var newName by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("Stored in NOVA app-private Android storage (persists across restarts).") }
    var previewTitle by remember { mutableStateOf<String?>(null) }
    var previewBody by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val imported = storage.importUriToWorkspace(uri)
            if (imported != null) {
                entries = storage.listWorkspace()
                statusMessage = if (imported.lowercase(Locale.US).endsWith(".apk")) {
                    "Imported $imported as a stored file only (not installed)."
                } else {
                    "Imported $imported into NOVA workspace."
                }
            } else {
                statusMessage = "Could not import selected file."
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = { Text("Folder or file.txt", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = {
                if (newName.isNotBlank() && storage.createFolder(newName)) {
                    entries = storage.listWorkspace()
                    statusMessage = "Created folder '$newName'."
                    newName = ""
                }
            }) { Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder", tint = NovaColors.Accent) }
            IconButton(onClick = {
                if (newName.isNotBlank()) {
                    val fileName = if (newName.contains(".")) newName else "$newName.txt"
                    if (storage.writeWorkspaceText(fileName, "Created in NOVA OS\n")) {
                        entries = storage.listWorkspace()
                        statusMessage = "Created '$fileName'."
                        newName = ""
                    }
                }
            }) { Icon(Icons.Rounded.Add, contentDescription = "New text file", tint = NovaColors.Accent) }
            IconButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                Icon(Icons.Rounded.UploadFile, contentDescription = "Import file", tint = NovaColors.Accent)
            }
        }

        Text(statusMessage, color = NovaColors.TextMuted, fontSize = 12.sp)

        if (previewTitle != null) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(NovaColors.BgDeep).border(1.dp, NovaColors.BorderSubtle, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(previewTitle ?: "", fontWeight = FontWeight.SemiBold, color = NovaColors.Accent, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { previewTitle = null; previewBody = null }) { Text("Close", fontSize = 12.sp) }
                }
                Text(previewBody ?: "", color = NovaColors.TextPrimary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(entries, key = { it.name }) { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(NovaColors.SurfaceCard)
                        .clickable {
                            if (!item.isDirectory) {
                                previewTitle = item.name
                                previewBody = storage.readWorkspaceText(item.name) ?: "${item.statusNote} (${item.sizeBytes} bytes)"
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (item.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                        contentDescription = null,
                        tint = if (item.isDirectory) NovaColors.Accent else NovaColors.TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, color = NovaColors.TextPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (item.isDirectory) "Folder" else "${item.sizeBytes} B · ${item.statusNote}",
                            color = NovaColors.TextMuted,
                            fontSize = 11.sp,
                        )
                    }
                    IconButton(onClick = {
                        if (storage.deleteWorkspaceEntry(item.name)) {
                            entries = storage.listWorkspace()
                            statusMessage = "Deleted '${item.name}'."
                        }
                    }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = NovaColors.Danger, modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }
}

@Composable
fun NotesAppContent(storage: WorkspaceStorage) {
    var notes by remember { mutableStateOf(storage.listNotes()) }
    var activeNote by remember { mutableStateOf(notes.firstOrNull() ?: "Quick-Note.md") }
    var content by remember { mutableStateOf(storage.readNote(activeNote)) }
    var newTitle by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                placeholder = { Text("New note title", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    val name = if (newTitle.isBlank()) "Note-${notes.size + 1}.md" else "${newTitle.trim()}.md"
                    if (storage.saveNote(name, "# ${newTitle.ifBlank { "Untitled" }}\n")) {
                        notes = storage.listNotes()
                        activeNote = name
                        content = storage.readNote(name)
                        newTitle = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NovaColors.Accent, contentColor = NovaColors.BgDeep),
            ) { Text("New") }
            IconButton(onClick = { storage.shareText(activeNote, content) }) {
                Icon(Icons.Rounded.Share, contentDescription = "Share note", tint = NovaColors.Accent)
            }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            notes.forEach { name ->
                val selected = name == activeNote
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(if (selected) NovaColors.AccentSoft else NovaColors.SurfaceCard)
                        .border(1.dp, if (selected) NovaColors.Accent else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable {
                            activeNote = name
                            content = storage.readNote(name)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, color = if (selected) NovaColors.Accent else NovaColors.TextPrimary, fontSize = 12.sp)
                }
            }
        }

        OutlinedTextField(
            value = content,
            onValueChange = {
                content = it
                storage.saveNote(activeNote, it)
            },
            modifier = Modifier.fillMaxWidth().weight(1f),
            label = { Text("Editing $activeNote (auto-saved on device)") },
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserAppContent() {
    val context = LocalContext.current
    var urlInput by remember { mutableStateOf("https://duckduckgo.com") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun loadUrl(raw: String) {
        val trimmed = raw.trim()
        val target = when {
            trimmed.startsWith("https://") || trimmed.startsWith("http://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://duckduckgo.com/?q=${Uri.encode(trimmed)}"
        }
        urlInput = target
        webViewRef?.loadUrl(target)
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = { webViewRef?.goBack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = NovaColors.TextPrimary) }
            IconButton(onClick = { webViewRef?.goForward() }) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Forward", tint = NovaColors.TextPrimary) }
            IconButton(onClick = { webViewRef?.reload() }) { Icon(Icons.Rounded.Refresh, "Reload", tint = NovaColors.TextPrimary) }
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { loadUrl(urlInput) },
                colors = ButtonDefaults.buttonColors(containerColor = NovaColors.Accent, contentColor = NovaColors.BgDeep),
            ) { Text("Go") }
            IconButton(onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(urlInput)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }) { Icon(Icons.Rounded.OpenInNew, "Open external", tint = NovaColors.Accent) }
        }

        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) urlInput = url
                        }
                    }
                    loadUrl(urlInput)
                    webViewRef = this
                }
            },
        )
    }
}

@Composable
fun CalculatorAppContent() {
    var display by remember { mutableStateOf("0") }
    var stored by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetNext by remember { mutableStateOf(false) }

    fun press(key: String) {
        when (key) {
            "C" -> { display = "0"; stored = null; pendingOp = null; resetNext = false }
            "⌫" -> display = if (display.length > 1) display.dropLast(1) else "0"
            "+", "-", "*", "/" -> {
                stored = display.toDoubleOrNull()
                pendingOp = key
                resetNext = true
            }
            "=" -> {
                val left = stored
                val op = pendingOp
                val right = display.toDoubleOrNull()
                if (left != null && op != null && right != null) {
                    display = NovaCalculator.compute(left, op, right)
                    stored = null; pendingOp = null; resetNext = true
                }
            }
            else -> {
                if (resetNext || display == "0") {
                    display = if (key == ".") "0." else key
                    resetNext = false
                } else if (!(key == "." && display.contains("."))) {
                    display += key
                }
            }
        }
    }

    val rows = listOf(
        listOf("C", "⌫", "/", "*"),
        listOf("7", "8", "9", "-"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "="),
        listOf("0", "."),
    )

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(NovaColors.BgDeep).padding(16.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(display, color = NovaColors.TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val isOp = key in listOf("+", "-", "*", "/", "=")
                    Button(
                        onClick = { press(key) },
                        modifier = Modifier.weight(if (key == "0") 2f else 1f).fillMaxSize(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOp) NovaColors.Accent else NovaColors.SurfaceCard,
                            contentColor = if (isOp) NovaColors.BgDeep else NovaColors.TextPrimary,
                        ),
                    ) { Text(key, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
fun MonitorAppContent(snapshot: DeviceSnapshot, probe: VirtualizationProbe, onRefresh: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Live Device & AVF Probe", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NovaColors.Accent, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onRefresh) { Text("Refresh") }
        }
        StatBlock("Hardware", "${snapshot.manufacturer} ${snapshot.model} (${snapshot.device} / ${snapshot.hardware})")
        StatBlock("Android OS", "Android ${snapshot.androidVersion} (API ${snapshot.sdkInt}) · ${snapshot.cpuCores} cores · ABIs: ${snapshot.abis.joinToString()}")
        StatBlock("Memory (Live)", "${snapshot.availRamMb} MB available / ${snapshot.totalRamMb} MB total${if (snapshot.lowMemory) " (Low memory)" else ""}")
        StatBlock("Storage (Live)", String.format(Locale.US, "%.2f GB free / %.2f GB total", snapshot.availStorageGb, snapshot.totalStorageGb))
        StatBlock("Power & Network", "Battery ${if (snapshot.batteryPct >= 0) "${snapshot.batteryPct}%" else "Unknown"} (${if (snapshot.isCharging) "Charging" else "On battery"}) · ${snapshot.networkLabel}")

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(NovaColors.BgDeep).border(1.dp, NovaColors.Warning.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Android Virtualization Framework (AVF) Probe", color = NovaColors.Warning, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text("Android 13+ baseline: ${probe.android13OrNewer}", color = NovaColors.TextPrimary, fontSize = 12.sp)
            Text("AVF system feature declared: ${probe.avfSystemFeatureDeclared}", color = NovaColors.TextPrimary, fontSize = 12.sp)
            Text("/dev/kvm present: ${probe.kvmDeviceExists} · app-readable: ${probe.kvmReadableByApp}", color = NovaColors.TextPrimary, fontSize = 12.sp)
            Text("Isolated Guest Android VM active: ${probe.guestVmAvailable}", color = NovaColors.TextPrimary, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Text(probe.summary, color = NovaColors.TextMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(NovaColors.SurfaceCard).padding(10.dp)
    ) {
        Text(label, color = NovaColors.TextMuted, fontSize = 11.sp)
        Text(value, color = NovaColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun InstalledAppsContent(apps: List<InstalledAppInfo>, onRefresh: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter {
            it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search ${apps.size} installed Android apps...", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "Refresh apps", tint = NovaColors.Accent) }
        }
        Text("Launches real apps installed on this Android tablet via standard Android intents (not a separate VM).", color = NovaColors.TextMuted, fontSize = 11.sp)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.packageName }) { app ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(NovaColors.SurfaceCard)
                        .clickable { SystemDiagnostics.launchInstalledApp(context, app.packageName) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, color = NovaColors.TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(app.packageName, color = NovaColors.TextMuted, fontSize = 11.sp)
                    }
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Launch", tint = NovaColors.Accent, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun TerminalAppContent(storage: WorkspaceStorage, snapshot: DeviceSnapshot, probe: VirtualizationProbe) {
    var command by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf(listOf("NOVA Workspace Console (non-root). Type 'help' to list commands.")) }

    fun submit(cmd: String) {
        val trimmed = cmd.trim()
        if (trimmed.isEmpty()) return
        if (trimmed.equals("clear", ignoreCase = true)) {
            lines = listOf("Console cleared.")
        } else {
            val output = storage.runConsoleCommand(trimmed, snapshot, probe)
            lines = (lines + "> $trimmed" + output.split("\n")).takeLast(120)
        }
        command = ""
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("device", "mem", "df", "battery", "avf", "ls").forEach { quick ->
                OutlinedButton(onClick = { submit(quick) }) { Text(quick, fontSize = 12.sp) }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp))
                .background(NovaColors.BgDeep).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(lines) { line ->
                Text(
                    text = line,
                    color = if (line.startsWith("> ")) NovaColors.Accent else NovaColors.TextPrimary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = command,
                onValueChange = { command = it },
                placeholder = { Text("Enter command (e.g. avf, device, ls)", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { submit(command) },
                colors = ButtonDefaults.buttonColors(containerColor = NovaColors.Accent, contentColor = NovaColors.BgDeep),
            ) { Text("Run") }
        }
    }
}

@Composable
fun SettingsAppContent(backdropIndex: Int, onSelectBackdrop: (Int) -> Unit) {
    val themes = listOf("Aurora Emerald", "Arctic Teal", "Obsidian Moss")
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Desktop Backdrop", color = NovaColors.Accent, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            themes.forEachIndexed { idx, name ->
                val active = idx == backdropIndex
                Button(
                    onClick = { onSelectBackdrop(idx) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) NovaColors.Accent else NovaColors.SurfaceCard,
                        contentColor = if (active) NovaColors.BgDeep else NovaColors.TextPrimary,
                    ),
                ) { Text(name, fontSize = 12.sp) }
            }
        }
        StatBlock("NOVA OS Build", "Native Android APK v${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})")
        StatBlock(
            "Safety & Scope",
            "Runs as an ordinary unrooted Android app. Original Android installation is never modified. " +
                "Files and notes persist in app-private Android storage. Genuine hardware VM guest execution requires firmware-exposed AVF or an external remote host."
        )
    }
}