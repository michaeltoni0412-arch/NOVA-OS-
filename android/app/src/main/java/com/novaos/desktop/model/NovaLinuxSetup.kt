package com.novaos.desktop.model

/** User-reviewed companion setup only; NOVA does not execute these commands. */
object NovaLinuxSetup {
    const val TERMUX_PACKAGE = "com.termux"
    const val TERMUX_DOWNLOAD = "https://f-droid.org/en/packages/com.termux/"
    const val DOCUMENTATION = "https://github.com/termux/proot-distro/"
    const val STUDIO_DOWNLOAD = "https://create.roblox.com/"
    const val INSTALL_COMMAND = "pkg update && pkg install proot-distro && proot-distro install debian"
    const val START_COMMAND = "proot-distro login debian"
    const val EMBEDDED_RUNTIME_AVAILABLE = false

    fun studioSupports(platform: String): Boolean = platform == "windows" || platform == "macos"
}