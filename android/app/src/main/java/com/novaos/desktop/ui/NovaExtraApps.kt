package com.novaos.desktop.ui

import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novaos.desktop.BuildConfig
import com.novaos.desktop.model.WorkspaceProfile
import com.novaos.desktop.system.NovaPreferences
import com.novaos.desktop.system.NovaSettingsState
import com.novaos.desktop.system.SystemDiagnostics
import com.novaos.desktop.system.WorkspaceStorage
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun GalleryAppContent(storage: WorkspaceStorage, onNotify: (String, String) -> Unit) {
    val palette = LocalNovaPalette.current
    var images by remember { mutableStateOf(storage.listImagesRecursive()) }
    var selectedFile by remember { mutableStateOf<File?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val saved = storage.importUriToWorkspace(uri, "Gallery")
            if (saved != null) {
                images = storage.listImagesRecursive()
                onNotify("Gallery", "Imported image $saved")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("NOVA Gallery (${images.size})", color = palette.accent, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(
                onClick = { picker.launch(arrayOf("image/*")) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Import")
            }
            IconButton(onClick = { images = storage.listImagesRecursive() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh gallery", tint = palette.accent)
            }
        }

        val preview = selectedFile
        if (preview != null && preview.exists()) {
            val bmp = remember(preview.absolutePath) {
                runCatching { BitmapFactory.decodeFile(preview.absolutePath)?.asImageBitmap() }.getOrNull()
            }
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(palette.bgDeep).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(preview.name, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    OutlinedButton(onClick = { selectedFile = null }) { Text("Back") }
                    IconButton(onClick = {
                        preview.delete()
                        selectedFile = null
                        images = storage.listImagesRecursive()
                        onNotify("Gallery", "Deleted ${preview.name}")
                    }) { Icon(Icons.Rounded.Delete, "Delete image", tint = palette.danger) }
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = preview.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)),
                    )
                } else {
                    Text("Unable to decode this image format.", color = palette.warning)
                }
            }
        } else if (images.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(palette.surfaceCard),
                contentAlignment = Alignment.Center,
            ) {
                Text("No images in NOVA storage yet. Tap Import to pick photos from your tablet.", color = palette.textMuted, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 120.dp),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(images, key = { it.absolutePath }) { file ->
                    val thumb = remember(file.absolutePath) {
                        runCatching {
                            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                        }.getOrNull()
                    }
                    Column(
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(palette.surfaceCard)
                            .clickable { selectedFile = file }.padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb,
                                contentDescription = file.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1.2f).clip(RoundedCornerShape(6.dp)),
                            )
                        }
                        Text(file.name, color = palette.textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun ClockCalendarAppContent(use24HourClock: Boolean) {
    val palette = LocalNovaPalette.current
    var tab by remember { mutableIntStateOf(0) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var swRunning by remember { mutableStateOf(false) }
    var swSeconds by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableIntStateOf(300) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            if (swRunning) swSeconds += 1
            if (timerRunning) {
                if (timerSeconds > 0) timerSeconds -= 1 else timerRunning = false
            }
            delay(1_000L)
        }
    }

    val timeFmt = remember(use24HourClock) {
        SimpleDateFormat(if (use24HourClock) "HH:mm:ss" else "hh:mm:ss a", Locale.getDefault())
    }
    val dateFmt = remember { SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Clock", "Stopwatch", "Timer", "Calendar").forEachIndexed { idx, label ->
                val active = tab == idx
                Button(
                    onClick = { tab = idx },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) palette.accent else palette.surfaceCard,
                        contentColor = if (active) palette.onAccent else palette.textPrimary,
                    ),
                ) { Text(label, fontSize = 12.sp) }
            }
        }

        when (tab) {
            0 -> Column(
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(palette.surfaceCard).padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(timeFmt.format(Date(nowMs)), color = palette.textPrimary, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(dateFmt.format(Date(nowMs)), color = palette.textMuted, fontSize = 14.sp)
            }
            1 -> Column(
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(palette.surfaceCard).padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(formatDuration(swSeconds), color = palette.accent, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { swRunning = !swRunning },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    ) { Text(if (swRunning) "Pause" else "Start") }
                    OutlinedButton(onClick = { swRunning = false; swSeconds = 0 }) { Text("Reset") }
                }
            }
            2 -> Column(
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(palette.surfaceCard).padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(formatDuration(timerSeconds), color = if (timerSeconds == 0) palette.warning else palette.accent, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(60 to "1m", 300 to "5m", 600 to "10m", 1500 to "25m").forEach { (sec, label) ->
                        OutlinedButton(onClick = { timerRunning = false; timerSeconds = sec }) { Text(label) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { if (timerSeconds > 0) timerRunning = !timerRunning },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text(if (timerRunning) "Pause" else "Start Timer") }
            }
            else -> CalendarMonthView()
        }
    }
}

@Composable
private fun CalendarMonthView() {
    val palette = LocalNovaPalette.current
    var monthOffset by remember { mutableIntStateOf(0) }
    val cal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val today = remember { Calendar.getInstance() }
    val title = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    val firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val isCurrentMonth = cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
        cal.get(Calendar.MONTH) == today.get(Calendar.MONTH)
    val todayDay = today.get(Calendar.DAY_OF_MONTH)

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.surfaceCard).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { monthOffset -= 1 }) { Text("<") }
            Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { monthOffset += 1 }) { Text(">") }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                Text(d, color = palette.textMuted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        val cells = List(firstDow) { 0 } + (1..daysInMonth).toList()
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    val day = week.getOrElse(i) { 0 }
                    val highlight = isCurrentMonth && day == todayDay
                    Box(
                        modifier = Modifier.weight(1f).padding(2.dp).clip(RoundedCornerShape(6.dp))
                            .background(if (highlight) palette.accent else Color.Transparent)
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (day > 0) {
                            Text("$day", color = if (highlight) palette.onAccent else palette.textPrimary, fontSize = 12.sp, fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

private fun formatDuration(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

@Composable
fun SettingsAppContent(
    settings: NovaSettingsState,
    preferences: NovaPreferences,
    storage: WorkspaceStorage,
    onUpdateSettings: (NovaSettingsState) -> Unit,
    onNotify: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalNovaPalette.current
    var newProfileName by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("Settings save automatically to Android SharedPreferences.") }

    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            val json = preferences.exportBackupJson(settings, storage.exportAllNotesMap())
            val ok = storage.writeUriText(uri, json)
            backupStatus = if (ok) "Backup exported successfully." else "Failed to write backup file."
            if (ok) onNotify("Backup", "Exported NOVA settings & notes backup.")
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val raw = storage.readUriText(uri)
            val restored = if (raw != null) preferences.importBackupJson(raw, settings) else null
            if (restored != null) {
                onUpdateSettings(restored.first)
                storage.importNotesMap(restored.second)
                backupStatus = "Restored settings and ${restored.second.size} notes."
                onNotify("Backup", backupStatus)
            } else {
                backupStatus = "Invalid NOVA backup JSON file."
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("NOVA OS Settings (Saved on Device)", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(backupStatus, color = palette.textMuted, fontSize = 12.sp)

        SettingSwitchRow("Dark Mode", "Switch between dark glass and light surface themes", settings.darkMode) {
            onUpdateSettings(settings.copy(darkMode = it))
        }
        SettingSwitchRow("Large Touch Targets", "Larger titlebar & dock buttons for tablet fingers", settings.largeTouchTargets) {
            onUpdateSettings(settings.copy(largeTouchTargets = it))
        }
        SettingSwitchRow("24-Hour Clock", "Display system bar & clock in 24-hour format", settings.use24HourClock) {
            onUpdateSettings(settings.copy(use24HourClock = it))
        }
        SettingSwitchRow("Restore Windows on Launch", "Reopen your last workspace windows when NOVA starts", settings.restoreSessionOnLaunch) {
            onUpdateSettings(settings.copy(restoreSessionOnLaunch = it))
        }
        SettingSwitchRow("System Notifications", "Record workspace imports, backups & alerts", settings.notificationsEnabled) {
            onUpdateSettings(settings.copy(notificationsEnabled = it))
        }

        Text("Wallpaper", color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Aurora Emerald", "Arctic Teal", "Obsidian Moss", "Alpine Mist").forEachIndexed { idx, name ->
                val active = idx == settings.backdropIndex
                Button(
                    onClick = { onUpdateSettings(settings.copy(backdropIndex = idx)) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) palette.accent else palette.surfaceCard,
                        contentColor = if (active) palette.onAccent else palette.textPrimary,
                    ),
                ) { Text(name, fontSize = 12.sp) }
            }
        }

        Text("Accent Color", color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NovaAccentChoices.forEachIndexed { idx, (label, color) ->
                val active = idx == settings.accentIndex
                Button(
                    onClick = { onUpdateSettings(settings.copy(accentIndex = idx)) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) color else palette.surfaceCard,
                        contentColor = if (active) palette.onAccent else palette.textPrimary,
                    ),
                ) { Text(label, fontSize = 12.sp) }
            }
        }

        Text("Backup & Restore", color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { exportBackupLauncher.launch("nova-os-backup.json") },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Export Backup") }
            OutlinedButton(onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) }) {
                Text("Restore Backup")
            }
        }

        Text("Local Workspace Profiles (Pre-VM Storage Containers)", color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Text(
            "Each profile gets its own app-private storage folder, ready for a future real virtualization engine. These are local profiles — NOT separate Android OS VMs.",
            color = palette.textMuted,
            fontSize = 11.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newProfileName,
                onValueChange = { newProfileName = it },
                placeholder = { Text("New profile name", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    val name = newProfileName.trim().ifBlank { "Profile ${settings.profiles.size + 1}" }
                    val id = "profile_${System.currentTimeMillis()}"
                    storage.ensureProfileFolder(id)
                    val updated = settings.copy(profiles = settings.profiles + WorkspaceProfile(id, name, false, id))
                    onUpdateSettings(updated)
                    newProfileName = ""
                    onNotify("Profiles", "Created local profile '$name'.")
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Add") }
        }
        settings.profiles.forEach { profile ->
            val isActive = profile.id == settings.activeProfileId
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(if (isActive) palette.accentSoft else palette.surfaceCard)
                    .border(1.dp, if (isActive) palette.accent else Color.Transparent, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(profile.name, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        if (profile.suspended) "Suspended · folder: ${profile.storageFolder}" else if (isActive) "Active · folder: ${profile.storageFolder}" else "Ready · folder: ${profile.storageFolder}",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                    )
                }
                if (!isActive && !profile.suspended) {
                    OutlinedButton(onClick = { onUpdateSettings(settings.copy(activeProfileId = profile.id)) }) { Text("Use", fontSize = 11.sp) }
                }
                if (profile.id != "default") {
                    OutlinedButton(onClick = {
                        val toggled = settings.profiles.map {
                            if (it.id == profile.id) it.copy(suspended = !it.suspended) else it
                        }
                        val nextActive = if (isActive && !profile.suspended) "default" else settings.activeProfileId
                        onUpdateSettings(settings.copy(profiles = toggled, activeProfileId = nextActive))
                    }) { Text(if (profile.suspended) "Resume" else "Suspend", fontSize = 11.sp) }
                    IconButton(onClick = {
                        storage.deleteProfileFolder(profile.storageFolder)
                        val remaining = settings.profiles.filterNot { it.id == profile.id }
                        val nextActive = if (isActive) "default" else settings.activeProfileId
                        onUpdateSettings(settings.copy(profiles = remaining, activeProfileId = nextActive))
                    }) { Icon(Icons.Rounded.Delete, "Delete profile", tint = palette.danger, modifier = Modifier.size(18.dp)) }
                }
            }
        }

        Text("Host Android System Settings (Managed by Samsung/Android)", color = palette.warning, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Text("Hardware radios, system sound, display brightness, and OS permissions are protected by host Android. Open them directly:", color = palette.textMuted, fontSize = 11.sp)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS,
                "Display" to Settings.ACTION_DISPLAY_SETTINGS,
                "Sound" to Settings.ACTION_SOUND_SETTINGS,
                "NOVA Permissions" to Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "All Android Settings" to Settings.ACTION_SETTINGS,
            ).forEach { (label, action) ->
                OutlinedButton(onClick = { SystemDiagnostics.openAndroidSystemSettings(context, action) }) {
                    Text(label, fontSize = 12.sp)
                    Spacer(Modifier.size(4.dp))
                    Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(14.dp))
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surfaceCard).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Build & Safety", color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text("NOVA OS Native APK v${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})", color = palette.textPrimary, fontSize = 12.sp)
            Text("Declared permissions: INTERNET, ACCESS_NETWORK_STATE. Non-root, original Android untouched.", color = palette.textMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalNovaPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surfaceCard).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Text(subtitle, color = palette.textMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}