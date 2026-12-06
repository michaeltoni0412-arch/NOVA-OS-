package com.novaos.desktop.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.novaos.desktop.model.NovaLinuxSetup

@Composable
fun LinuxAppContent() {
    val context = LocalContext.current
    val palette = LocalNovaPalette.current
    var status by remember { mutableStateOf("Linux runs in the separate Termux app, not inside a NOVA window.") }

    fun openWebsite(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { status = "No browser could open this page." }
    }

    fun copyCommand(command: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard == null) {
            status = "Clipboard unavailable."
            return
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("NOVA Linux command", command))
        status = "Copied. Review and run it yourself in Termux. No command was executed by NOVA."
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Linux on Android · Termux companion", color = palette.textPrimary)
        Text(status, color = palette.textMuted)
        Text("Rootless Debian userspace uses Android's kernel. It is not a separate virtual machine or a security isolation boundary. Downloads use device storage and internet data.", color = palette.textMuted)
        Button(onClick = {
            val launch = context.packageManager.getLaunchIntentForPackage(NovaLinuxSetup.TERMUX_PACKAGE)
            if (launch == null) {
                status = "Termux is not installed or is unavailable. Install it from the official download page."
            } else {
                runCatching { context.startActivity(launch) }
                    .onFailure { status = "Android could not open Termux." }
            }
        }) { Text("Open Termux") }
        OutlinedButton(onClick = { openWebsite(NovaLinuxSetup.TERMUX_DOWNLOAD) }) { Text("Get Termux from F-Droid") }
        Text(NovaLinuxSetup.INSTALL_COMMAND, fontFamily = FontFamily.Monospace, color = palette.textPrimary)
        OutlinedButton(onClick = { copyCommand(NovaLinuxSetup.INSTALL_COMMAND) }) { Text("Copy Debian setup command") }
        Text(NovaLinuxSetup.START_COMMAND, fontFamily = FontFamily.Monospace, color = palette.textPrimary)
        OutlinedButton(onClick = { copyCommand(NovaLinuxSetup.START_COMMAND) }) { Text("Copy Debian start command") }
        OutlinedButton(onClick = { openWebsite(NovaLinuxSetup.DOCUMENTATION) }) { Text("Official Linux setup documentation") }
        Text("Roblox Studio officially supports Windows and Mac only. Installing Linux does not make Studio run on Android.", color = palette.warning)
        OutlinedButton(onClick = { openWebsite(NovaLinuxSetup.STUDIO_DOWNLOAD) }) { Text("Roblox Studio official downloads") }
    }
}