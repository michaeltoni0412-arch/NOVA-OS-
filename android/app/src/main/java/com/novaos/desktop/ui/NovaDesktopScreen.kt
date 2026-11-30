package com.novaos.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.novaos.desktop.model.NovaAppId
import com.novaos.desktop.model.NovaWindow
import com.novaos.desktop.model.NovaWindowManager
import com.novaos.desktop.system.SystemDiagnostics
import com.novaos.desktop.system.WorkspaceStorage
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun iconForApp(appId: NovaAppId): ImageVector = when (appId) {
    NovaAppId.FILES -> Icons.Rounded.Folder
    NovaAppId.NOTES -> Icons.Rounded.Description
    NovaAppId.BROWSER -> Icons.Rounded.Public
    NovaAppId.CALCULATOR -> Icons.Rounded.Calculate
    NovaAppId.MONITOR -> Icons.Rounded.Memory
    NovaAppId.APPS -> Icons.Rounded.Apps
    NovaAppId.TERMINAL -> Icons.Rounded.Terminal
    NovaAppId.SETTINGS -> Icons.Rounded.Settings
}

@Composable
fun NovaDesktopScreen() {
    val context = LocalContext.current
    val storage = remember(context) { WorkspaceStorage(context) }
    var snapshot by remember { mutableStateOf(SystemDiagnostics.readDeviceSnapshot(context)) }
    var probe by remember { mutableStateOf(SystemDiagnostics.probeVirtualization(context)) }
    var installedApps by remember { mutableStateOf(SystemDiagnostics.loadInstalledApps(context)) }

    var workspace by remember { mutableIntStateOf(0) }
    var windows by remember {
        mutableStateOf(NovaWindowManager.openOrFocus(emptyList(), NovaAppId.MONITOR, workspace = 0))
    }
    var launcherOpen by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var backdropIndex by remember { mutableIntStateOf(0) }
    var clockText by remember { mutableStateOf(formatTime()) }
    var dateText by remember { mutableStateOf(formatDate()) }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatTime()
            dateText = formatDate()
            snapshot = SystemDiagnostics.readDeviceSnapshot(context)
            delay(15_000L)
        }
    }

    val backdropBrush = when (backdropIndex) {
        1 -> Brush.verticalGradient(listOf(Color(0xFF06161D), Color(0xFF0C303D), Color(0xFF071412)))
        2 -> Brush.verticalGradient(listOf(Color(0xFF0B1110), Color(0xFF172822), Color(0xFF060B0A)))
        else -> Brush.verticalGradient(listOf(Color(0xFF061512), Color(0xFF0F362C), Color(0xFF071412)))
    }

    Box(modifier = Modifier.fillMaxSize().background(backdropBrush).statusBarsPadding().navigationBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top System Bar
            Row(
                modifier = Modifier.fillMaxWidth().background(NovaColors.SurfaceGlass)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(NovaColors.AccentSoft)
                        .clickable { launcherOpen = !launcherOpen }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = "Launcher", tint = NovaColors.Accent, modifier = Modifier.size(16.dp))
                    Text("NOVA", color = NovaColors.Accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (ws in 0 until NovaWindowManager.WORKSPACE_COUNT) {
                        val active = ws == workspace
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                .background(if (active) NovaColors.Accent else NovaColors.SurfaceCard)
                                .clickable { workspace = ws }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${ws + 1}",
                                color = if (active) NovaColors.BgDeep else NovaColors.TextMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                Icon(
                    imageVector = if (snapshot.networkLabel == "Offline") Icons.Rounded.WifiOff else Icons.Rounded.Wifi,
                    contentDescription = snapshot.networkLabel,
                    tint = NovaColors.TextMuted,
                    modifier = Modifier.size(15.dp),
                )
                Text(snapshot.networkLabel, color = NovaColors.TextMuted, fontSize = 12.sp)
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (snapshot.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                    contentDescription = "Battery",
                    tint = NovaColors.Accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(if (snapshot.batteryPct >= 0) "${snapshot.batteryPct}%" else "--", color = NovaColors.TextPrimary, fontSize = 12.sp)
                Spacer(Modifier.width(6.dp))
                Text(clockText, color = NovaColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                IconButton(onClick = { locked = true }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Lock screen", tint = NovaColors.TextMuted, modifier = Modifier.size(16.dp))
                }
            }

            // Desktop Canvas
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val compactMode = maxWidth < 680.dp
                val canvasWidthDp = maxWidth.value
                val canvasHeightDp = maxHeight.value
                val density = LocalDensity.current

                // Ambient greeting behind windows
                Column(modifier = Modifier.align(Alignment.TopStart).padding(20.dp)) {
                    Text("NOVA OS", color = NovaColors.TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${snapshot.manufacturer} ${snapshot.model} · Android ${snapshot.androidVersion} · Workspace ${workspace + 1}",
                        color = NovaColors.TextMuted,
                        fontSize = 13.sp,
                    )
                }

                val visibleWindows = NovaWindowManager.visibleInWorkspace(windows, workspace)
                visibleWindows.forEach { win ->
                    key(win.id) {
                        val fullSize = compactMode || win.maximized
                        val widthDp = if (fullSize) (canvasWidthDp - 16f).coerceAtLeast(280f) else win.widthDp.coerceAtMost(canvasWidthDp - 24f)
                        val heightDp = if (fullSize) (canvasHeightDp - 16f).coerceAtLeast(240f) else win.heightDp.coerceAtMost(canvasHeightDp - 24f)
                        val posX = if (fullSize) 8f else win.xDp.coerceIn(0f, (canvasWidthDp - widthDp).coerceAtLeast(0f))
                        val posY = if (fullSize) 8f else win.yDp.coerceIn(0f, (canvasHeightDp - heightDp).coerceAtLeast(0f))

                        Surface(
                            modifier = Modifier
                                .offset(x = posX.dp, y = posY.dp)
                                .width(widthDp.dp)
                                .height(heightDp.dp)
                                .zIndex(win.zIndex.toFloat())
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, NovaColors.BorderSubtle, RoundedCornerShape(14.dp))
                                .clickable { windows = NovaWindowManager.focus(windows, win.id) },
                            color = NovaColors.SurfaceGlass,
                            shadowElevation = 10.dp,
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Window Titlebar (draggable when floating)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(NovaColors.SurfaceCard)
                                        .pointerInput(win.id, fullSize) {
                                            if (!fullSize) {
                                                detectDragGestures(
                                                    onDragStart = { windows = NovaWindowManager.focus(windows, win.id) },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val dx = dragAmount.x / density.density
                                                        val dy = dragAmount.y / density.density
                                                        windows = NovaWindowManager.move(windows, win.id, dx, dy)
                                                    },
                                                )
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(iconForApp(win.appId), contentDescription = null, tint = NovaColors.Accent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(win.title, color = NovaColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { windows = NovaWindowManager.minimize(windows, win.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Remove, "Minimize", tint = NovaColors.TextMuted, modifier = Modifier.size(16.dp))
                                    }
                                    if (!compactMode) {
                                        IconButton(onClick = { windows = NovaWindowManager.toggleMaximize(windows, win.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(
                                                if (win.maximized) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                                "Toggle maximize",
                                                tint = NovaColors.TextMuted,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                    IconButton(onClick = { windows = NovaWindowManager.close(windows, win.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Close, "Close", tint = NovaColors.Danger, modifier = Modifier.size(16.dp))
                                    }
                                }

                                // Window Content
                                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                    when (win.appId) {
                                        NovaAppId.FILES -> FilesAppContent(storage)
                                        NovaAppId.NOTES -> NotesAppContent(storage)
                                        NovaAppId.BROWSER -> BrowserAppContent()
                                        NovaAppId.CALCULATOR -> CalculatorAppContent()
                                        NovaAppId.MONITOR -> MonitorAppContent(
                                            snapshot = snapshot,
                                            probe = probe,
                                            onRefresh = {
                                                snapshot = SystemDiagnostics.readDeviceSnapshot(context)
                                                probe = SystemDiagnostics.probeVirtualization(context)
                                            },
                                        )
                                        NovaAppId.APPS -> InstalledAppsContent(
                                            apps = installedApps,
                                            onRefresh = { installedApps = SystemDiagnostics.loadInstalledApps(context) },
                                        )
                                        NovaAppId.TERMINAL -> TerminalAppContent(storage, snapshot, probe)
                                        NovaAppId.SETTINGS -> SettingsAppContent(backdropIndex) { backdropIndex = it }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Dock
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp, top = 4.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(18.dp))
                        .background(NovaColors.SurfaceGlass)
                        .border(1.dp, NovaColors.BorderSubtle, RoundedCornerShape(18.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NovaAppId.entries.forEach { app ->
                        val runningInWs = windows.any { it.appId == app && it.workspace == workspace }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (runningInWs) NovaColors.AccentSoft else Color.Transparent)
                                .clickable {
                                    windows = NovaWindowManager.openOrFocus(windows, app, workspace)
                                    launcherOpen = false
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(iconForApp(app), contentDescription = app.title, tint = if (runningInWs) NovaColors.Accent else NovaColors.TextPrimary, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(2.dp))
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(if (runningInWs) NovaColors.Accent else Color.Transparent))
                        }
                    }
                }
            }
        }

        // App Launcher Overlay
        if (launcherOpen) {
            var search by remember { mutableStateOf("") }
            val matching = NovaAppId.entries.filter {
                search.isBlank() || it.title.contains(search, ignoreCase = true) || it.subtitle.contains(search, ignoreCase = true)
            }
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xB3040C0A))
                    .clickable { launcherOpen = false },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.width(520.dp).padding(16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(NovaColors.SurfaceGlass)
                        .border(1.dp, NovaColors.BorderSubtle, RoundedCornerShape(18.dp))
                        .clickable(enabled = false) {}
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("NOVA Launcher", color = NovaColors.Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search NOVA workspace apps...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 130.dp),
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(matching) { app ->
                            Column(
                                modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                    .background(NovaColors.SurfaceCard)
                                    .clickable {
                                        windows = NovaWindowManager.openOrFocus(windows, app, workspace)
                                        launcherOpen = false
                                    }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(iconForApp(app), contentDescription = null, tint = NovaColors.Accent, modifier = Modifier.size(22.dp))
                                Text(app.title, color = NovaColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(app.subtitle, color = NovaColors.TextMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Lock Screen Overlay
        if (locked) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xF005110E)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(clockText, color = NovaColors.TextPrimary, fontSize = 56.sp, fontWeight = FontWeight.Bold)
                    Text(dateText, color = NovaColors.TextMuted, fontSize = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { locked = false },
                        colors = ButtonDefaults.buttonColors(containerColor = NovaColors.Accent, contentColor = NovaColors.BgDeep),
                    ) { Text("Unlock NOVA OS") }
                }
            }
        }
    }
}

private fun formatTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
private fun formatDate(): String = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())