package com.novaos.desktop

import com.novaos.desktop.model.NovaLinuxSetup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NovaLinuxTest {
    @Test fun companionIsNeverReportedAsEmbeddedRuntime() {
        assertFalse(NovaLinuxSetup.EMBEDDED_RUNTIME_AVAILABLE)
        assertEquals("com.termux", NovaLinuxSetup.TERMUX_PACKAGE)
    }

    @Test fun debianSetupRequiresUserExecutionWithoutRoot() {
        assertEquals("pkg update && pkg install proot-distro && proot-distro install debian", NovaLinuxSetup.INSTALL_COMMAND)
        assertEquals("proot-distro login debian", NovaLinuxSetup.START_COMMAND)
    }

    @Test fun studioDoesNotSupportLinuxOrAndroid() {
        assertFalse(NovaLinuxSetup.studioSupports("linux"))
        assertFalse(NovaLinuxSetup.studioSupports("android"))
        assertTrue(NovaLinuxSetup.studioSupports("windows"))
        assertTrue(NovaLinuxSetup.studioSupports("macos"))
    }
}