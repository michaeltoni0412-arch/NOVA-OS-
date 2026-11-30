package com.novaos.desktop.model

enum class NovaAppId(val title: String, val subtitle: String) {
    FILES("Files", "Persistent NOVA workspace storage"),
    NOTES("Notes", "Local saved notes"),
    BROWSER("Browser", "Embedded Android WebView"),
    CALCULATOR("Calculator", "Quick math utility"),
    MONITOR("System & AVF", "Real device telemetry & virtualization probe"),
    APPS("Android Apps", "Launch real apps installed on this tablet"),
    TERMINAL("Console", "Workspace and device diagnostics"),
    SETTINGS("Settings", "Desktop preferences & safety status"),
}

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