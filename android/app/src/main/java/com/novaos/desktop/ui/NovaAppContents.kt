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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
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
import com.novaos.desktop.model.NovaCalculator
import com.novaos.desktop.model.NovaLinuxSetup
import com.novaos.desktop.system.ApkArchiveInspection
import com.novaos.desktop.system.DeviceSnapshot
import com.novaos.desktop.system.InstalledAppInfo
import com.novaos.desktop.system.SystemDiagnostics
import com.novaos.desktop.system.VirtualizationProbe
import com.novaos.desktop.system.WorkspaceStorage
import java.util.Locale

@Composable
fun FilesAppContent(storage: WorkspaceStorage, onNotify: (String, String) -> Unit) {
    val context = LocalContext.current
    val palette = LocalNovaPalette.current
    var currentPath by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf(storage.listWorkspace(currentPath)) }
    var newName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("Stored in NOVA app-private Android storage (persists across restarts).") }
    var editingPath by remember { mutableStateOf<String?>(null) }
    var editingBody by remember { mutableStateOf("") }
    var apkInspection by remember { mutableStateOf<ApkArchiveInspection?>(null) }

    fun refresh(path: String = currentPath) {
        currentPath = path
        entries = storage.listWorkspace(path)
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val imported = storage.importUriToWorkspace(uri, currentPath)
            if (imported != null) {
                refresh()
                val rel = if (currentPath.isBlank()) imported else "$currentPath/$imported"
                if (imported.lowercase(Locale.US).endsWith(".apk")) {
                    val f = storage.resolveWorkspaceFile(rel)
                    apkInspection = if (f != null) SystemDiagnostics.inspectApkArchive(context, f) else null
                    statusMessage = "Imported & inspected $imported (stored only — not installed in a VM)."
                    onNotify("APK Inspector", "Inspected $imported (not installed).")
                } else {
                    statusMessage = "Imported $imported into NOVA workspace."
                    onNotify("Files", statusMessage)
                }
            } else {
                statusMessage = "Could not import selected file."
            }
        }
    }

    val filteredEntries = remember(entries, searchQuery) {
        if (searchQuery.isBlank()) entries else entries.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (currentPath.isNotEmpty()) {
                OutlinedButton(onClick = {
                    val parent = currentPath.substringBeforeLast("/", "")
                    refresh(parent)
                }) { Text("Up") }
            }
            Text(
                text = if (currentPath.isEmpty()) "/NOVA" else "/NOVA/$currentPath",
                color = palette.accent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter...", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.width(150.dp),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = { Text("New folder or file.txt", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = {
                val target = if (currentPath.isBlank()) newName else "$currentPath/$newName"
                if (newName.isNotBlank() && storage.createFolder(target)) {
                    refresh()
                    statusMessage = "Created folder '$newName'."
                    newName = ""
                }
            }) { Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder", tint = palette.accent) }
            IconButton(onClick = {
                if (newName.isNotBlank()) {
                    val fileName = if (newName.contains(".")) newName else "$newName.txt"
                    val target = if (currentPath.isBlank()) fileName else "$currentPath/$fileName"
                    if (storage.writeWorkspaceText(target, "Created in NOVA OS\n")) {
                        refresh()
                        statusMessage = "Created '$fileName'."
                        newName = ""
                    }
                }
            }) { Icon(Icons.Rounded.Add, contentDescription = "New text file", tint = palette.accent) }
            IconButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                Icon(Icons.Rounded.UploadFile, contentDescription = "Import file or APK", tint = palette.accent)
            }
        }

        Text(statusMessage, color = palette.textMuted, fontSize = 12.sp)

        val rTarget = renameTarget
        if (rTarget != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("Rename") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        if (storage.renameWorkspaceEntry(rTarget, renameInput)) {
                            refresh()
                            statusMessage = "Renamed to '$renameInput'."
                        } else {
                            statusMessage = "Rename failed (invalid or duplicate name)."
                        }
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text("Save") }
                OutlinedButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        }

        val insp = apkInspection
        if (insp != null) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(palette.bgDeep).border(1.dp, palette.warning.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("APK Archive Inspection: ${insp.fileName}", fontWeight = FontWeight.Bold, color = palette.warning, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { apkInspection = null }) { Text("Close", fontSize = 11.sp) }
                }
                Text("Package: ${insp.packageName ?: "Unreadable"} · Version: ${insp.versionName ?: "-"} · ${insp.fileSizeBytes} B", color = palette.textPrimary, fontSize = 12.sp)
                Text("Requested permissions (${insp.requestedPermissions.size}): ${insp.requestedPermissions.take(5).joinToString().ifBlank { "None" }}", color = palette.textMuted, fontSize = 11.sp)
                Text(insp.honestStatus, color = palette.textMuted, fontSize = 11.sp)
            }
        }

        val ePath = editingPath
        if (ePath != null) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(palette.bgDeep).border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(ePath, fontWeight = FontWeight.SemiBold, color = palette.accent, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Button(
                        onClick = {
                            storage.writeWorkspaceText(ePath, editingBody)
                            refresh()
                            statusMessage = "Saved '$ePath'."
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    ) { Text("Save", fontSize = 12.sp) }
                    IconButton(onClick = { storage.shareText(ePath, editingBody) }) {
                        Icon(Icons.Rounded.Share, "Share file", tint = palette.accent)
                    }
                    OutlinedButton(onClick = { editingPath = null }) { Text("Close", fontSize = 12.sp) }
                }
                OutlinedTextField(
                    value = editingBody,
                    onValueChange = { editingBody = it },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                )
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filteredEntries, key = { it.relativePath }) { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceCard)
                        .clickable {
                            if (item.isDirectory) {
                                refresh(item.relativePath)
                            } else if (item.name.lowercase(Locale.US).endsWith(".apk")) {
                                val f = storage.resolveWorkspaceFile(item.relativePath)
                                if (f != null) apkInspection = SystemDiagnostics.inspectApkArchive(context, f)
                            } else {
                                val txt = storage.readWorkspaceText(item.relativePath)
                                if (txt != null) {
                                    editingPath = item.relativePath
                                    editingBody = txt
                                } else {
                                    statusMessage = "Binary file (${item.sizeBytes} bytes) — use Gallery for images."
                                }
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (item.isDirectory) Icons.Rounded.FolderOpen else Icons.Rounded.Description,
                        contentDescription = null,
                        tint = if (item.isDirectory) palette.accent else palette.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, color = palette.textPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (item.isDirectory) "Folder" else "${item.sizeBytes} B · ${item.statusNote}",
                            color = palette.textMuted,
                            fontSize = 11.sp,
                        )
                    }
                    IconButton(onClick = {
                        renameTarget = item.relativePath
                        renameInput = item.name
                    }) { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", tint = palette.textMuted, modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = {
                        if (storage.copyWorkspaceEntry(item.relativePath, currentPath)) {
                            refresh()
                            statusMessage = "Copied '${item.name}'."
                        }
                    }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = palette.textMuted, modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = {
                        if (storage.deleteWorkspaceEntry(item.relativePath)) {
                            refresh()
                            statusMessage = "Deleted '${item.name}'."
                        }
                    }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.danger, modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }
}

@Composable
fun NotesAppContent(storage: WorkspaceStorage, onNotify: (String, String) -> Unit) {
    val palette = LocalNovaPalette.current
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
                        onNotify("Notes", "Created $name")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("New") }
            IconButton(onClick = { storage.shareText(activeNote, content) }) {
                Icon(Icons.Rounded.Share, contentDescription = "Share note", tint = palette.accent)
            }
            if (notes.size > 1) {
                IconButton(onClick = {
                    if (storage.deleteNote(activeNote)) {
                        notes = storage.listNotes()
                        activeNote = notes.firstOrNull() ?: "Quick-Note.md"
                        content = storage.readNote(activeNote)
                    }
                }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = palette.danger) }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            notes.forEach { name ->
                val selected = name == activeNote
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(if (selected) palette.accentSoft else palette.surfaceCard)
                        .border(1.dp, if (selected) palette.accent else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable {
                            activeNote = name
                            content = storage.readNote(name)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, color = if (selected) palette.accent else palette.textPrimary, fontSize = 12.sp)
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
fun BrowserAppContent(
    savedUrl: String,
    onUrlChanged: (String) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalNovaPalette.current
    var urlInput by remember(savedUrl) { mutableStateOf(savedUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var downloadStatus by remember { mutableStateOf("") }

    fun loadUrl(raw: String) {
        val trimmed = raw.trim()
        val target = when {
            trimmed.startsWith("https://") || trimmed.startsWith("http://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://duckduckgo.com/?q=${Uri.encode(trimmed)}"
        }
        urlInput = target
        onUrlChanged(target)
        webViewRef?.loadUrl(target)
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = { webViewRef?.goBack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = palette.textPrimary) }
            IconButton(onClick = { webViewRef?.goForward() }) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Forward", tint = palette.textPrimary) }
            IconButton(onClick = { webViewRef?.reload() }) { Icon(Icons.Rounded.Refresh, "Reload", tint = palette.textPrimary) }
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { loadUrl(urlInput) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Go") }
            IconButton(onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(urlInput)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }) { Icon(Icons.Rounded.OpenInNew, "Open external", tint = palette.accent) }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "Search" to "https://duckduckgo.com",
                "Wikipedia" to "https://en.wikipedia.org",
                "GitHub" to "https://github.com/michaeltoni0412-arch/NOVA-OS-",
                "Roblox Studio (Windows/Mac)" to NovaLinuxSetup.STUDIO_DOWNLOAD,
            ).forEach { (label, url) ->
                OutlinedButton(onClick = { loadUrl(url) }) { Text(label, fontSize = 11.sp) }
            }
        }

        Text("Roblox Studio has no official Linux or Android version.", color = palette.textMuted, fontSize = 11.sp)
        if (downloadStatus.isNotEmpty()) Text(downloadStatus, color = palette.textMuted, fontSize = 11.sp)

        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    setDownloadListener { downloadUrl, _, _, _, _ ->
                        if (downloadUrl?.startsWith("https://") == true) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)))
                            }.onSuccess {
                                downloadStatus = "Download handed to your device browser. No file was installed by NOVA."
                            }.onFailure {
                                downloadStatus = "No device browser could open this download."
                            }
                        } else {
                            downloadStatus = "Only HTTPS downloads can be opened in the device browser."
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) {
                                urlInput = url
                                onUrlChanged(url)
                            }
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
fun CalculatorAppContent(
    savedDisplay: String,
    onDisplayChanged: (String) -> Unit,
) {
    val palette = LocalNovaPalette.current
    var display by remember(savedDisplay) { mutableStateOf(savedDisplay) }
    var stored by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetNext by remember { mutableStateOf(false) }

    fun updateDisplay(next: String) {
        display = next
        onDisplayChanged(next)
    }

    fun press(key: String) {
        when (key) {
            "C" -> { updateDisplay("0"); stored = null; pendingOp = null; resetNext = false }
            "⌫" -> updateDisplay(if (display.length > 1) display.dropLast(1) else "0")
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
                    updateDisplay(NovaCalculator.compute(left, op, right))
                    stored = null; pendingOp = null; resetNext = true
                }
            }
            else -> {
                if (resetNext || display == "0") {
                    updateDisplay(if (key == ".") "0." else key)
                    resetNext = false
                } else if (!(key == "." && display.contains("."))) {
                    updateDisplay(display + key)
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
                .background(palette.bgDeep).padding(16.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(display, color = palette.textPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1)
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
                            containerColor = if (isOp) palette.accent else palette.surfaceCard,
                            contentColor = if (isOp) palette.onAccent else palette.textPrimary,
                        ),
                    ) { Text(key, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
fun MonitorAppContent(snapshot: DeviceSnapshot, probe: VirtualizationProbe, onRefresh: () -> Unit) {
    val palette = LocalNovaPalette.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Live Device, Security & AVF Probe", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = palette.accent, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onRefresh) { Text("Refresh") }
        }
        StatBlock("Hardware", "${snapshot.manufacturer} ${snapshot.model} (${snapshot.device} / ${snapshot.hardware})")
        StatBlock("Android OS & Security", "Android ${snapshot.androidVersion} (API ${snapshot.sdkInt}) · Patch: ${snapshot.securityPatch} · ${snapshot.cpuCores} cores · ABIs: ${snapshot.abis.joinToString()}")
        StatBlock("Memory (Live)", "${snapshot.availRamMb} MB available / ${snapshot.totalRamMb} MB total${if (snapshot.lowMemory) " (Low memory)" else ""}")
        StatBlock("Storage (Live)", String.format(Locale.US, "%.2f GB free / %.2f GB total", snapshot.availStorageGb, snapshot.totalStorageGb))
        StatBlock("Power & Network", "Battery ${if (snapshot.batteryPct >= 0) "${snapshot.batteryPct}%" else "Unknown"} (${if (snapshot.isCharging) "Charging" else "On battery"}) · ${snapshot.networkLabel}")

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(palette.bgDeep).border(1.dp, palette.warning.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Android Virtualization Framework (AVF) Probe", color = palette.warning, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text("Android 13+ baseline: ${probe.android13OrNewer}", color = palette.textPrimary, fontSize = 12.sp)
            Text("AVF system feature declared: ${probe.avfSystemFeatureDeclared}", color = palette.textPrimary, fontSize = 12.sp)
            Text("/dev/kvm present: ${probe.kvmDeviceExists} · app-readable: ${probe.kvmReadableByApp}", color = palette.textPrimary, fontSize = 12.sp)
            Text("Isolated Guest Android VM active: ${probe.guestVmAvailable}", color = palette.textPrimary, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Text(probe.summary, color = palette.textMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    val palette = LocalNovaPalette.current
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surfaceCard).padding(10.dp)
    ) {
        Text(label, color = palette.textMuted, fontSize = 11.sp)
        Text(value, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun InstalledAppsContent(apps: List<InstalledAppInfo>, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalNovaPalette.current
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
            IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "Refresh apps", tint = palette.accent) }
        }
        Text("Launches real apps installed on this Android tablet via standard Android intents (not a separate VM).", color = palette.textMuted, fontSize = 11.sp)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.packageName }) { app ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceCard)
                        .clickable { SystemDiagnostics.launchInstalledApp(context, app.packageName) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, color = palette.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(app.packageName, color = palette.textMuted, fontSize = 11.sp)
                    }
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Launch", tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun TerminalAppContent(
    storage: WorkspaceStorage,
    snapshot: DeviceSnapshot,
    probe: VirtualizationProbe,
    lines: List<String>,
    onLinesChanged: (List<String>) -> Unit,
) {
    val palette = LocalNovaPalette.current
    var command by remember { mutableStateOf("") }

    fun submit(cmd: String) {
        val trimmed = cmd.trim()
        if (trimmed.isEmpty()) return
        if (trimmed.equals("clear", ignoreCase = true)) {
            onLinesChanged(listOf("Console cleared."))
        } else {
            val output = storage.runConsoleCommand(trimmed, snapshot, probe)
            onLinesChanged((lines + "> $trimmed" + output.split("\n")).takeLast(120))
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
                .background(palette.bgDeep).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(lines) { line ->
                Text(
                    text = line,
                    color = if (line.startsWith("> ")) palette.accent else palette.textPrimary,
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
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Run") }
        }
    }
}