package com.novaos.desktop

import com.novaos.desktop.model.NovaAppId
import com.novaos.desktop.model.NovaCalculator
import com.novaos.desktop.model.NovaWindowManager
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
}