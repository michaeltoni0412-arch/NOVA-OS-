package com.novaos.desktop

import com.novaos.desktop.model.NovaAppId
import com.novaos.desktop.model.NovaCalculator
import com.novaos.desktop.model.NovaWindowManager
import com.novaos.desktop.model.SnapMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NovaCoreTest {
    @Test
    fun supportsMoreThanTwoConcurrentWindowsWithoutCap() {
        var windows = emptyList<com.novaos.desktop.model.NovaWindow>()
        windows = NovaWindowManager.openOrFocus(windows, NovaAppId.FILES, workspace = 0)
        windows = NovaWindowManager.openOrFocus(windows, NovaAppId.NOTES, workspace = 0)
        windows = NovaWindowManager.openOrFocus(windows, NovaAppId.CALCULATOR, workspace = 0)
        windows = NovaWindowManager.openOrFocus(windows, NovaAppId.MONITOR, workspace = 0)
        assertEquals(4, NovaWindowManager.visibleInWorkspace(windows, 0).size)
    }

    @Test
    fun minimizePreservesWindowAndFocusRestoresIt() {
        var windows = NovaWindowManager.openOrFocus(emptyList(), NovaAppId.NOTES, workspace = 0)
        val noteId = windows.first().id
        windows = NovaWindowManager.minimize(windows, noteId)
        assertEquals(1, windows.size)
        assertTrue(NovaWindowManager.visibleInWorkspace(windows, 0).isEmpty())
        windows = NovaWindowManager.focus(windows, noteId)
        assertEquals(1, NovaWindowManager.visibleInWorkspace(windows, 0).size)
    }

    @Test
    fun workspacesIsolateVisibleWindows() {
        var windows = NovaWindowManager.openOrFocus(emptyList(), NovaAppId.FILES, workspace = 0)
        windows = NovaWindowManager.openOrFocus(windows, NovaAppId.TERMINAL, workspace = 1)
        assertEquals(1, NovaWindowManager.visibleInWorkspace(windows, 0).size)
        assertEquals(1, NovaWindowManager.visibleInWorkspace(windows, 1).size)
        assertEquals(NovaAppId.FILES, NovaWindowManager.visibleInWorkspace(windows, 0).first().appId)
        assertEquals(NovaAppId.TERMINAL, NovaWindowManager.visibleInWorkspace(windows, 1).first().appId)
    }

    @Test
    fun calculatorComputesAndGuardsDivisionByZero() {
        assertEquals("12", NovaCalculator.compute(7.0, "+", 5.0))
        assertEquals("Cannot divide by 0", NovaCalculator.compute(9.0, "/", 0.0))
    }

    @Test
    fun importedApkFileIsNeverMarkedInstalled() {
        val status = NovaWindowManager.apkFileInstallStatus("sample-game.apk")
        assertTrue(status.contains("not installed", ignoreCase = true))
        assertFalse(status.equals("Installed", ignoreCase = true))
    }

    @Test
    fun resizeClampsToMinimumAndMaximumBounds() {
        var windows = NovaWindowManager.openOrFocus(emptyList(), NovaAppId.FILES, workspace = 0)
        val id = windows.first().id
        windows = NovaWindowManager.resize(windows, id, dwDp = -5000f, dhDp = -5000f)
        assertEquals(300f, windows.first().widthDp, 0.01f)
        assertEquals(260f, windows.first().heightDp, 0.01f)
        windows = NovaWindowManager.resize(windows, id, dwDp = 5000f, dhDp = 5000f, maxWidthDp = 1000f, maxHeightDp = 700f)
        assertEquals(1000f, windows.first().widthDp, 0.01f)
        assertEquals(700f, windows.first().heightDp, 0.01f)
    }

    @Test
    fun snapLeftAndRightSplitCanvasCleanly() {
        var windows = NovaWindowManager.openOrFocus(emptyList(), NovaAppId.NOTES, workspace = 0)
        val id = windows.first().id
        windows = NovaWindowManager.snap(windows, id, SnapMode.LEFT, canvasWidthDp = 1000f, canvasHeightDp = 600f)
        assertEquals(8f, windows.first().xDp, 0.01f)
        assertEquals(488f, windows.first().widthDp, 0.01f)
        windows = NovaWindowManager.snap(windows, id, SnapMode.RIGHT, canvasWidthDp = 1000f, canvasHeightDp = 600f)
        assertEquals(504f, windows.first().xDp, 0.01f)
        assertEquals(488f, windows.first().widthDp, 0.01f)
    }

    @Test
    fun sessionSerializationPreservesAppsWorkspacesAndMinimizedState() {
        var windows = NovaWindowManager.openOrFocus(emptyList(), NovaAppId.FILES, workspace = 0)
        windows = NovaWindowManager.openOrFocus(windows, NovaAppId.BROWSER, workspace = 1)
        windows = NovaWindowManager.minimize(windows, windows.last().id)
        val serialized = NovaWindowManager.serializeSession(windows)
        val restored = NovaWindowManager.restoreSession(serialized)
        assertEquals(2, restored.size)
        assertEquals(NovaAppId.FILES, restored[0].appId)
        assertEquals(0, restored[0].workspace)
        assertFalse(restored[0].minimized)
        assertEquals(NovaAppId.BROWSER, restored[1].appId)
        assertEquals(1, restored[1].workspace)
        assertTrue(restored[1].minimized)
    }

    @Test
    fun allowMultipleOpensIndependentWindowInstances() {
        var windows = NovaWindowManager.openOrFocus(emptyList(), NovaAppId.NOTES, workspace = 0)
        windows = NovaWindowManager.openOrFocus(windows, NovaAppId.NOTES, workspace = 0, allowMultiple = true)
        assertEquals(2, windows.size)
        assertTrue(windows[0].id != windows[1].id)
    }
}