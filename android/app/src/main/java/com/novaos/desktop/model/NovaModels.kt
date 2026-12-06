package com.novaos.desktop.model

enum class NovaAppId(val title: String, val subtitle: String) {
    FILES("Files", "Persistent NOVA workspace storage"),
    NOTES("Notes", "Local saved notes"),
    BROWSER("Browser", "Embedded Android WebView"),
    GALLERY("Gallery", "View and import device images"),
    CALCULATOR("Calculator", "Quick math utility"),
    CLOCK("Clock & Calendar", "Live clock, timer, stopwatch & calendar"),
    MONITOR("System & AVF", "Real device telemetry & virtualization probe"),
    APPS("Android Apps", "Launch real apps installed on this tablet"),
    TERMINAL("Console", "Workspace and device diagnostics"),
    LINUX("Linux Setup", "Rootless Linux via external Termux companion"),
    SETTINGS("Settings", "Desktop preferences & safety status"),
}

enum class SnapMode { LEFT, RIGHT, FULL, FLOAT }

data class NovaNotification(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String,
)

data class WorkspaceProfile(
    val id: String,
    val name: String,
    val suspended: Boolean = false,
    val storageFolder: String,
)

data class NovaWindow(
    val id: String,
    val appId: NovaAppId,
    val title: String,
    val workspace: Int,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val zIndex: Int,
    val minimized: Boolean = false,
    val maximized: Boolean = false,
)

object NovaWindowManager {
    const val WORKSPACE_COUNT = 3

    fun openOrFocus(
        windows: List<NovaWindow>,
        appId: NovaAppId,
        workspace: Int,
        allowMultiple: Boolean = false,
    ): List<NovaWindow> {
        val nextZ = (windows.maxOfOrNull { it.zIndex } ?: 0) + 1
        if (!allowMultiple) {
            val existing = windows.firstOrNull { it.appId == appId && it.workspace == workspace }
            if (existing != null) {
                return windows.map { w ->
                    if (w.id == existing.id) w.copy(minimized = false, zIndex = nextZ) else w
                }
            }
        }
        val count = windows.count { it.workspace == workspace }
        val offset = (count % 6) * 28f
        val newWindow = NovaWindow(
            id = "${appId.name.lowercase()}-${System.nanoTime()}-${count}",
            appId = appId,
            title = appId.title,
            workspace = workspace.coerceIn(0, WORKSPACE_COUNT - 1),
            xDp = 44f + offset,
            yDp = 32f + offset,
            widthDp = if (appId == NovaAppId.CALCULATOR) 340f else 620f,
            heightDp = if (appId == NovaAppId.CALCULATOR) 460f else 440f,
            zIndex = nextZ,
        )
        return windows + newWindow
    }

    fun focus(windows: List<NovaWindow>, id: String): List<NovaWindow> {
        val nextZ = (windows.maxOfOrNull { it.zIndex } ?: 0) + 1
        return windows.map { w ->
            if (w.id == id) w.copy(minimized = false, zIndex = nextZ) else w
        }
    }

    fun minimize(windows: List<NovaWindow>, id: String): List<NovaWindow> =
        windows.map { w -> if (w.id == id) w.copy(minimized = true) else w }

    fun toggleMaximize(windows: List<NovaWindow>, id: String): List<NovaWindow> {
        val nextZ = (windows.maxOfOrNull { it.zIndex } ?: 0) + 1
        return windows.map { w ->
            if (w.id == id) w.copy(maximized = !w.maximized, minimized = false, zIndex = nextZ) else w
        }
    }

    fun move(windows: List<NovaWindow>, id: String, dxDp: Float, dyDp: Float): List<NovaWindow> =
        windows.map { w ->
            if (w.id == id && !w.maximized) {
                w.copy(
                    xDp = (w.xDp + dxDp).coerceAtLeast(0f),
                    yDp = (w.yDp + dyDp).coerceAtLeast(0f),
                )
            } else {
                w
            }
        }

    fun resize(
        windows: List<NovaWindow>,
        id: String,
        dwDp: Float,
        dhDp: Float,
        minWidthDp: Float = 300f,
        minHeightDp: Float = 260f,
        maxWidthDp: Float = 1600f,
        maxHeightDp: Float = 1200f,
    ): List<NovaWindow> =
        windows.map { w ->
            if (w.id == id && !w.maximized) {
                w.copy(
                    widthDp = (w.widthDp + dwDp).coerceIn(minWidthDp, maxWidthDp),
                    heightDp = (w.heightDp + dhDp).coerceIn(minHeightDp, maxHeightDp),
                )
            } else {
                w
            }
        }

    fun snap(
        windows: List<NovaWindow>,
        id: String,
        mode: SnapMode,
        canvasWidthDp: Float,
        canvasHeightDp: Float,
    ): List<NovaWindow> {
        val nextZ = (windows.maxOfOrNull { it.zIndex } ?: 0) + 1
        val pad = 8f
        val usableW = (canvasWidthDp - pad * 2f).coerceAtLeast(300f)
        val usableH = (canvasHeightDp - pad * 2f).coerceAtLeast(260f)
        val halfW = ((usableW - pad) / 2f).coerceAtLeast(280f)
        return windows.map { w ->
            if (w.id != id) w else when (mode) {
                SnapMode.LEFT -> w.copy(maximized = false, minimized = false, xDp = pad, yDp = pad, widthDp = halfW, heightDp = usableH, zIndex = nextZ)
                SnapMode.RIGHT -> w.copy(maximized = false, minimized = false, xDp = pad + halfW + pad, yDp = pad, widthDp = halfW, heightDp = usableH, zIndex = nextZ)
                SnapMode.FULL -> w.copy(maximized = true, minimized = false, zIndex = nextZ)
                SnapMode.FLOAT -> w.copy(maximized = false, minimized = false, xDp = 48f, yDp = 36f, widthDp = 620f.coerceAtMost(usableW), heightDp = 440f.coerceAtMost(usableH), zIndex = nextZ)
            }
        }
    }

    fun close(windows: List<NovaWindow>, id: String): List<NovaWindow> =
        windows.filterNot { it.id == id }

    fun visibleInWorkspace(windows: List<NovaWindow>, workspace: Int): List<NovaWindow> =
        windows.filter { it.workspace == workspace && !it.minimized }.sortedBy { it.zIndex }

    fun apkFileInstallStatus(fileName: String): String =
        if (fileName.lowercase().endsWith(".apk")) {
            "Stored file only — not installed (NOVA does not fake APK installation)"
        } else {
            "Workspace file"
        }

    fun serializeSession(windows: List<NovaWindow>): String =
        windows.joinToString(";") { "${it.appId.name}:${it.workspace}:${if (it.minimized) 1 else 0}" }

    fun restoreSession(raw: String): List<NovaWindow> {
        if (raw.isBlank()) return emptyList()
        var list = emptyList<NovaWindow>()
        raw.split(";").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size >= 2) {
                val app = runCatching { NovaAppId.valueOf(parts[0]) }.getOrNull() ?: return@forEach
                val ws = parts[1].toIntOrNull()?.coerceIn(0, WORKSPACE_COUNT - 1) ?: 0
                val wasMin = parts.getOrNull(2) == "1"
                list = openOrFocus(list, app, ws, allowMultiple = true)
                if (wasMin && list.isNotEmpty()) {
                    list = minimize(list, list.last().id)
                }
            }
        }
        return list
    }
}

object NovaCalculator {
    fun compute(left: Double, op: String, right: Double): String {
        val result = when (op) {
            "+" -> left + right
            "-" -> left - right
            "*" -> left * right
            "/" -> if (right == 0.0) return "Cannot divide by 0" else left / right
            else -> return "Invalid op"
        }
        return if (result.isNaN() || result.isInfinite()) {
            "Error"
        } else if (result % 1.0 == 0.0 && result in -1e12..1e12) {
            result.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.6f", result).trimEnd('0').trimEnd('.')
        }
    }
}