package com.novaos.desktop.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import com.novaos.desktop.model.NovaNotification
import com.novaos.desktop.model.NovaWindow
import com.novaos.desktop.model.NovaWindowManager
import com.novaos.desktop.model.SnapMode
import com.novaos.desktop.system.NovaPreferences
import com.novaos.desktop.system.NovaSettingsState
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
    NovaAppId.GALLERY -> Icons.Rounded.PhotoLibrary
    NovaAppId.CALCULATOR -> Icons.Rounded.Calculate
    NovaAppId.CLOCK -> Icons.Rounded.Schedule
    NovaAppId.MONITOR -> Icons.Rounded.Memory
    NovaAppId.APPS -> Icons.Rounded.Apps
    NovaAppId.TERMINAL -> Icons.Rounded.Terminal
    NovaAppId.LINUX -> Icons.Rounded.Terminal
    NovaAppId.SETTINGS -> Icons.Rounded.Settings
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NovaDesktopScreen(
    settings: NovaSettingsState,
    preferences: NovaPreferences,
    onUpdateSettings: (NovaSettingsState) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalNovaPalette.current
    val storage = remember(context) { WorkspaceStorage(context) }
    var snapshot by remember { mutableStateOf(SystemDiagnostics.readDeviceSnapshot(context)) }
    var probe by remember { mutableStateOf(SystemDiagnostics.probeVirtualization(context)) }
    var installedApps by remember { mutableStateOf(SystemDiagnostics.loadInstalledApps(context)) }

    var workspace by remember { mutableStateOf(settings.activeWorkspace) }
    var windows by remember {
        val restored = if (settings.restoreSessionOnLaunch) preferences.loadWindowSession() else emptyList()
        mutableStateOf(
            if (restored.isNotEmpty()) restored
            else NovaWindowManager.openOrFocus(emptyList(), NovaAppId.MONITOR, workspace = settings.activeWorkspace)
        )
    }

    var browserUrls by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var calcDisplays by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var terminalLogs by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }

    var launcherOpen by remember { mutableStateOf(false) }
    var overviewOpen by remember { mutableStateOf(false) }
    var quickPanelOpen by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var clockText by remember(settings.use24HourClock) { mutableStateOf(formatTime(settings.use24HourClock)) }
    var dateText by remember { mutableStateOf(formatDate()) }
    var notifications by remember {
        mutableStateOf(
            listOf(
                NovaNotification(
                    id = "welcome",
                    title = "NOVA OS Ready",
                    body = "Running natively on ${snapshot.manufacturer} ${snapshot.model}. Long-press any dock icon to open an extra window.",
                    timeLabel = formatTime(settings.use24HourClock),
                )
            )
        )
    }

    fun pushNotification(title: String, body: String) {
        if (!settings.notificationsEnabled) return
        val item = NovaNotification(
            id = "n-${System.nanoTime()}",
            title = title,
            body = body,
            timeLabel = formatTime(settings.use24HourClock),
        )
        notifications = (listOf(item) + notifications).take(25)
    }

    fun updateWindows(next: List<NovaWindow>) {
        windows = next
        preferences.saveWindowSession(next)
    }

    fun closeWindow(id: String) {
        updateWindows(NovaWindowManager.close(windows, id))
        browserUrls = browserUrls - id
        calcDisplays = calcDisplays - id
        terminalLogs = terminalLogs - id
    }

    LaunchedEffect(settings.use24HourClock) {
        while (true) {
            clockText = formatTime(settings.use24HourClock)
            dateText = formatDate()
            snapshot = SystemDiagnostics.readDeviceSnapshot(context)
            delay(15_000L)
        }
    }

    val backdropBrush = if (settings.darkMode) {
        when (settings.backdropIndex) {
            1 -> Brush.verticalGradient(listOf(Color(0xFF06161D), Color(0xFF0C303D), Color(0xFF071412)))
            2 -> Brush.verticalGradient(listOf(Color(0xFF0B1110), Color(0xFF172822), Color(0xFF060B0A)))
            3 -> Brush.verticalGradient(listOf(Color(0xFF101924), Color(0xFF1D3342), Color(0xFF091319)))
            else -> Brush.verticalGradient(listOf(Color(0xFF061512), Color(0xFF0F362C), Color(0xFF071412)))
        }
    } else {
        when (settings.backdropIndex) {
            1 -> Brush.verticalGradient(listOf(Color(0xFFD8ECF2), Color(0xFFC5E3EC), Color(0xFFE7F2F5)))
            2 -> Brush.verticalGradient(listOf(Color(0xFFE2EAE7), Color(0xFFD2DFDA), Color(0xFFEEF4F1)))
            3 -> Brush.verticalGradient(listOf(Color(0xFFDFE7F0), Color(0xFFCBD8E6), Color(0xFFEDF2F7)))
            else -> Brush.verticalGradient(listOf(Color(0xFFD8EFE6), Color(0xFFC2E5D8), Color(0xFFE8F6F1)))
        }
    }

    val btnSize = if (settings.largeTouchTargets) 42.dp else 36.dp
    val dockIconSize = if (settings.largeTouchTargets) 26.dp else 22.dp

    Box(modifier = Modifier.fillMaxSize().background(backdropBrush).statusBarsPadding().navigationBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top System Bar
            Row(
                modifier = Modifier.fillMaxWidth().background(palette.surfaceGlass)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(palette.accentSoft)
                        .clickable {
                            launcherOpen = !launcherOpen
                            overviewOpen = false
                            quickPanelOpen = false
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = "Launcher", tint = palette.accent, modifier = Modifier.size(18.dp))
                    Text("NOVA", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (ws in 0 until NovaWindowManager.WORKSPACE_COUNT) {
                        val active = ws == workspace
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                .background(if (active) palette.accent else palette.surfaceCard)
                                .clickable {
                                    workspace = ws
                                    onUpdateSettings(settings.copy(activeWorkspace = ws))
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "${ws + 1}",
                                color = if (active) palette.onAccent else palette.textMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        overviewOpen = !overviewOpen
                        launcherOpen = false
                        quickPanelOpen = false
                    },
                    modifier = Modifier.size(btnSize),
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = "Multitasking overview", tint = if (overviewOpen) palette.accent else palette.textMuted, modifier = Modifier.size(18.dp))
                }

                Spacer(Modifier.weight(1f))

                Icon(
                    imageVector = if (snapshot.networkLabel == "Offline") Icons.Rounded.WifiOff else Icons.Rounded.Wifi,
                    contentDescription = snapshot.networkLabel,
                    tint = palette.textMuted,
                    modifier = Modifier.size(15.dp),
                )
                Text(snapshot.networkLabel, color = palette.textMuted, fontSize = 12.sp)
                Icon(
                    imageVector = if (snapshot.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                    contentDescription = "Battery",
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(if (snapshot.batteryPct >= 0) "${snapshot.batteryPct}%" else "--", color = palette.textPrimary, fontSize = 12.sp)
                Text(clockText, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

                IconButton(
                    onClick = {
                        quickPanelOpen = !quickPanelOpen
                        launcherOpen = false
                        overviewOpen = false
                    },
                    modifier = Modifier.size(btnSize),
                ) {
                    Icon(
                        if (notifications.isNotEmpty()) Icons.Rounded.Notifications else Icons.Rounded.Tune,
                        contentDescription = "Quick settings and notifications",
                        tint = if (quickPanelOpen) palette.accent else palette.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = { locked = true }, modifier = Modifier.size(btnSize)) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Lock screen", tint = palette.textMuted, modifier = Modifier.size(17.dp))
                }
            }

            // Desktop Canvas
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val compactMode = maxWidth < 680.dp
                val canvasWidthDp = maxWidth.value
                val canvasHeightDp = maxHeight.value
                val density = LocalDensity.current
                val activeProfileName = settings.profiles.firstOrNull { it.id == settings.activeProfileId }?.name ?: "Primary Workspace"

                // Ambient greeting behind windows
                Column(modifier = Modifier.align(Alignment.TopStart).padding(20.dp)) {
                    Text("NOVA OS", color = palette.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${snapshot.manufacturer} ${snapshot.model} · $activeProfileName · Workspace ${workspace + 1}",
                        color = palette.textMuted,
                        fontSize = 13.sp,
                    )
                }

                val visibleWindows = NovaWindowManager.visibleInWorkspace(windows, workspace)
                visibleWindows.forEach { win ->
                    key(win.id) {
                        val fullSize = compactMode || win.maximized
                        val widthDp = if (fullSize) (canvasWidthDp - 16f).coerceAtLeast(280f) else win.widthDp.coerceAtMost(canvasWidthDp - 16f)
                        val heightDp = if (fullSize) (canvasHeightDp - 16f).coerceAtLeast(240f) else win.heightDp.coerceAtMost(canvasHeightDp - 16f)
                        val posX = if (fullSize) 8f else win.xDp.coerceIn(0f, (canvasWidthDp - widthDp).coerceAtLeast(0f))
                        val posY = if (fullSize) 8f else win.yDp.coerceIn(0f, (canvasHeightDp - heightDp).coerceAtLeast(0f))

                        Surface(
                            modifier = Modifier
                                .offset(x = posX.dp, y = posY.dp)
                                .width(widthDp.dp)
                                .height(heightDp.dp)
                                .zIndex(win.zIndex.toFloat())
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                                .clickable { updateWindows(NovaWindowManager.focus(windows, win.id)) },
                            color = palette.surfaceGlass,
                            shadowElevation = 10.dp,
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Window Titlebar (touch-draggable when floating)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(palette.surfaceCard)
                                            .pointerInput(win.id, fullSize) {
                                                if (!fullSize) {
                                                    detectDragGestures(
                                                        onDragStart = { updateWindows(NovaWindowManager.focus(windows, win.id)) },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            val dx = dragAmount.x / density.density
                                                            val dy = dragAmount.y / density.density
                                                            windows = NovaWindowManager.move(windows, win.id, dx, dy)
                                                        },
                                                    )
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(iconForApp(win.appId), contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(win.title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        if (!compactMode) {
                                            Box(
                                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                                    updateWindows(NovaWindowManager.snap(windows, win.id, SnapMode.LEFT, canvasWidthDp, canvasHeightDp))
                                                }.padding(horizontal = 8.dp, vertical = 6.dp),
                                            ) { Text("L", color = palette.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                            Box(
                                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                                    updateWindows(NovaWindowManager.snap(windows, win.id, SnapMode.RIGHT, canvasWidthDp, canvasHeightDp))
                                                }.padding(horizontal = 8.dp, vertical = 6.dp),
                                            ) { Text("R", color = palette.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                        }
                                        IconButton(onClick = { updateWindows(NovaWindowManager.minimize(windows, win.id)) }, modifier = Modifier.size(btnSize)) {
                                            Icon(Icons.Rounded.Remove, "Minimize", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                                        }
                                        if (!compactMode) {
                                            IconButton(onClick = { updateWindows(NovaWindowManager.toggleMaximize(windows, win.id)) }, modifier = Modifier.size(btnSize)) {
                                                Icon(
                                                    if (win.maximized) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                                    "Toggle maximize",
                                                    tint = palette.textMuted,
                                                    modifier = Modifier.size(17.dp),
                                                )
                                            }
                                        }
                                        IconButton(onClick = { closeWindow(win.id) }, modifier = Modifier.size(btnSize)) {
                                            Icon(Icons.Rounded.Close, "Close", tint = palette.danger, modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    // Window Content
                                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                        when (win.appId) {
                                            NovaAppId.FILES -> FilesAppContent(storage, ::pushNotification)
                                            NovaAppId.NOTES -> NotesAppContent(storage, ::pushNotification)
                                            NovaAppId.BROWSER -> BrowserAppContent(
                                                savedUrl = browserUrls[win.id] ?: "https://duckduckgo.com",
                                                onUrlChanged = { url -> browserUrls = browserUrls + (win.id to url) },
                                            )
                                            NovaAppId.GALLERY -> GalleryAppContent(storage, ::pushNotification)
                                            NovaAppId.CALCULATOR -> CalculatorAppContent(
                                                savedDisplay = calcDisplays[win.id] ?: "0",
                                                onDisplayChanged = { d -> calcDisplays = calcDisplays + (win.id to d) },
                                            )
                                            NovaAppId.CLOCK -> ClockCalendarAppContent(settings.use24HourClock)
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
                                            NovaAppId.TERMINAL -> TerminalAppContent(
                                                storage = storage,
                                                snapshot = snapshot,
                                                probe = probe,
                                                lines = terminalLogs[win.id] ?: listOf("NOVA Workspace Console (non-root). Type 'help' to list commands."),
                                                onLinesChanged = { next -> terminalLogs = terminalLogs + (win.id to next) },
                                            )
                                            NovaAppId.LINUX -> LinuxAppContent()
                                            NovaAppId.SETTINGS -> SettingsAppContent(
                                                settings = settings,
                                                preferences = preferences,
                                                storage = storage,
                                                onUpdateSettings = onUpdateSettings,
                                                onNotify = ::pushNotification,
                                            )
                                        }
                                    }
                                }

                                // Touch-friendly corner resize grip when floating
                                if (!fullSize) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(34.dp)
                                            .pointerInput(win.id, canvasWidthDp, canvasHeightDp) {
                                                detectDragGestures(
                                                    onDragStart = { updateWindows(NovaWindowManager.focus(windows, win.id)) },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val dw = dragAmount.x / density.density
                                                        val dh = dragAmount.y / density.density
                                                        windows = NovaWindowManager.resize(
                                                            windows = windows,
                                                            id = win.id,
                                                            dwDp = dw,
                                                            dhDp = dh,
                                                            maxWidthDp = (canvasWidthDp - 16f).coerceAtLeast(320f),
                                                            maxHeightDp = (canvasHeightDp - 16f).coerceAtLeast(280f),
                                                        )
                                                    },
                                                )
                                            },
                                        contentAlignment = Alignment.BottomEnd,
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(5.dp).size(12.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(palette.accent.copy(alpha = 0.55f))
                                        )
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
                        .background(palette.surfaceGlass)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NovaAppId.entries.forEach { app ->
                        val runningInWs = windows.any { it.appId == app && it.workspace == workspace }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (runningInWs) palette.accentSoft else Color.Transparent)
                                .combinedClickable(
                                    onClick = {
                                        updateWindows(NovaWindowManager.openOrFocus(windows, app, workspace))
                                        launcherOpen = false
                                        overviewOpen = false
                                    },
                                    onLongClick = {
                                        updateWindows(NovaWindowManager.openOrFocus(windows, app, workspace, allowMultiple = true))
                                        pushNotification("New Window", "Opened an additional ${app.title} window in Workspace ${workspace + 1}.")
                                    },
                                )
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                        ) {
                            Icon(iconForApp(app), contentDescription = app.title, tint = if (runningInWs) palette.accent else palette.textPrimary, modifier = Modifier.size(dockIconSize))
                            Spacer(Modifier.height(2.dp))
                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(if (runningInWs) palette.accent else Color.Transparent))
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
            val matchingAndroid = remember(installedApps, search) {
                if (search.isBlank()) emptyList()
                else installedApps.filter { it.label.contains(search, ignoreCase = true) }.take(6)
            }
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xB3040C0A))
                    .clickable { launcherOpen = false },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.width(560.dp).padding(16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surfaceGlass)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
                        .clickable(enabled = false) {}
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("NOVA Universal Launcher", color = palette.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search NOVA apps & installed tablet apps...") },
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
                                    .background(palette.surfaceCard)
                                    .clickable {
                                        updateWindows(NovaWindowManager.openOrFocus(windows, app, workspace))
                                        launcherOpen = false
                                    }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(iconForApp(app), contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                                Text(app.title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(app.subtitle, color = palette.textMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (matchingAndroid.isNotEmpty()) {
                        Text("Installed Android Apps", color = palette.textMuted, fontSize = 12.sp)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            matchingAndroid.forEach { app ->
                                OutlinedButton(onClick = {
                                    launcherOpen = false
                                    SystemDiagnostics.launchInstalledApp(context, app.packageName)
                                }) { Text(app.label, fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }
        }

        // Multitasking Overview Overlay
        if (overviewOpen) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xBF040C0A))
                    .clickable { overviewOpen = false },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.width(560.dp).padding(16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surfaceGlass)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
                        .clickable(enabled = false) {}
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Multitasking Overview (${windows.size} windows)", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { overviewOpen = false }) { Text("Close") }
                    }
                    if (windows.isEmpty()) {
                        Text("No open windows. Launch an app from the dock or launcher.", color = palette.textMuted, fontSize = 13.sp)
                    } else {
                        windows.forEach { w ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .background(palette.surfaceCard)
                                    .clickable {
                                        workspace = w.workspace
                                        onUpdateSettings(settings.copy(activeWorkspace = w.workspace))
                                        updateWindows(NovaWindowManager.focus(windows, w.id))
                                        overviewOpen = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(iconForApp(w.appId), null, tint = palette.accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(w.title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("Workspace ${w.workspace + 1} · ${if (w.minimized) "Minimized" else "Open"}", color = palette.textMuted, fontSize = 11.sp)
                                }
                                IconButton(onClick = { closeWindow(w.id) }) {
                                    Icon(Icons.Rounded.Close, "Close window", tint = palette.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Settings & Notifications Panel
        if (quickPanelOpen) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0x99040C0A))
                    .clickable { quickPanelOpen = false },
                contentAlignment = Alignment.TopEnd,
            ) {
                Column(
                    modifier = Modifier.padding(top = 50.dp, end = 12.dp).width(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surfaceGlass)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                        .clickable(enabled = false) {}
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Quick Settings", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onUpdateSettings(settings.copy(darkMode = !settings.darkMode)) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        ) { Text(if (settings.darkMode) "Light Mode" else "Dark Mode", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { onUpdateSettings(settings.copy(largeTouchTargets = !settings.largeTouchTargets)) },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (settings.largeTouchTargets) "Normal Touch" else "Large Touch", fontSize = 12.sp) }
                    }
                    Text(
                        "RAM: ${snapshot.availRamMb}/${snapshot.totalRamMb} MB · ${snapshot.networkLabel} · Battery ${snapshot.batteryPct}%",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Notifications (${notifications.size})", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        if (notifications.isNotEmpty()) {
                            OutlinedButton(onClick = { notifications = emptyList() }) { Text("Clear", fontSize = 11.sp) }
                        }
                    }
                    if (notifications.isEmpty()) {
                        Text("No notifications.", color = palette.textMuted, fontSize = 12.sp)
                    } else {
                        notifications.take(5).forEach { note ->
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .background(palette.surfaceCard).padding(8.dp),
                            ) {
                                Row {
                                    Text(note.title, color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Text(note.timeLabel, color = palette.textMuted, fontSize = 10.sp)
                                }
                                Text(note.body, color = palette.textPrimary, fontSize = 11.sp)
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
                    Text(clockText, color = Color(0xFFF0FAF6), fontSize = 56.sp, fontWeight = FontWeight.Bold)
                    Text(dateText, color = Color(0xFF9AC2B5), fontSize = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { locked = false },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    ) { Text("Unlock NOVA OS") }
                }
            }
        }
    }
}

private fun formatTime(use24Hour: Boolean): String =
    SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date())
private fun formatDate(): String = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())