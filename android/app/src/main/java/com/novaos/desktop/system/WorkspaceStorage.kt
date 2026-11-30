package com.novaos.desktop.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.novaos.desktop.model.NovaWindowManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WorkspaceEntry(
    val name: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val statusNote: String,
)

class WorkspaceStorage(private val context: Context) {
    val workspaceRoot: File = File(context.filesDir, "nova_workspace").apply { mkdirs() }
    val notesRoot: File = File(context.filesDir, "nova_notes").apply { mkdirs() }
    val profilesRoot: File = File(context.filesDir, "nova_profiles").apply { mkdirs() }

    init {
        ensureStarterFiles()
    }

    private fun ensureStarterFiles() {
        val readme = File(workspaceRoot, "Welcome-to-NOVA.txt")
        if (!readme.exists() && (workspaceRoot.listFiles()?.isEmpty() != false)) {
            readme.writeText(
                "NOVA OS Native Android Workspace\n" +
                    "Files stored here persist in app-private Android storage.\n" +
                    "Original Android remains completely untouched.\n"
            )
        }
        val defaultNote = File(notesRoot, "Quick-Note.md")
        if (!defaultNote.exists() && (notesRoot.listFiles()?.isEmpty() != false)) {
            defaultNote.writeText("# NOVA OS Notes\nSaved locally on this device.\n")
        }
    }

    private fun resolveSafe(root: File, name: String): File? {
        val cleaned = name.trim().replace("\\", "/")
        if (cleaned.isEmpty() || cleaned.contains("..") || cleaned.startsWith("/")) return null
        val candidate = File(root, cleaned)
        val rootCanonical = root.canonicalPath
        val candCanonical = candidate.canonicalPath
        return if (candCanonical == rootCanonical || candCanonical.startsWith(rootCanonical + File.separator)) candidate else null
    }

    fun resolveWorkspaceFile(relativePath: String): File? {
        if (relativePath.isBlank()) return null
        val f = resolveSafe(workspaceRoot, relativePath) ?: return null
        return if (f.canonicalPath == workspaceRoot.canonicalPath) null else f
    }

    fun ensureProfileFolder(folderName: String): File {
        val safe = folderName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "default" }
        return File(profilesRoot, safe).apply { mkdirs() }
    }

    fun deleteProfileFolder(folderName: String): Boolean {
        val safe = folderName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dir = resolveSafe(profilesRoot, safe) ?: return false
        if (dir.canonicalPath == profilesRoot.canonicalPath) return false
        return dir.deleteRecursively()
    }

    fun listWorkspace(subPath: String = ""): List<WorkspaceEntry> {
        val dir = if (subPath.isBlank()) workspaceRoot else resolveSafe(workspaceRoot, subPath) ?: return emptyList()
        val children = dir.listFiles() ?: return emptyList()
        return children
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase(Locale.US) })
            .map { f ->
                val rel = if (subPath.isBlank()) f.name else "$subPath/${f.name}"
                WorkspaceEntry(
                    name = f.name,
                    relativePath = rel,
                    isDirectory = f.isDirectory,
                    sizeBytes = if (f.isFile) f.length() else 0L,
                    lastModifiedMs = f.lastModified(),
                    statusNote = if (f.isDirectory) "Folder" else NovaWindowManager.apkFileInstallStatus(f.name),
                )
            }
    }

    fun listImagesRecursive(): List<File> {
        val exts = setOf("png", "jpg", "jpeg", "webp")
        return workspaceRoot.walkTopDown()
            .filter { it.isFile && it.extension.lowercase(Locale.US) in exts }
            .sortedByDescending { it.lastModified() }
            .toList()
    }

    fun createFolder(name: String): Boolean {
        val target = resolveWorkspaceFile(name) ?: return false
        return target.mkdirs()
    }

    fun writeWorkspaceText(name: String, text: String): Boolean {
        val target = resolveWorkspaceFile(name) ?: return false
        target.parentFile?.mkdirs()
        target.writeText(text)
        return true
    }

    fun readWorkspaceText(name: String): String? {
        val target = resolveWorkspaceFile(name) ?: return null
        if (!target.isFile || target.length() > 512 * 1024) return null
        return runCatching { target.readText() }.getOrNull()
    }

    fun renameWorkspaceEntry(oldRelativePath: String, newNameOnly: String): Boolean {
        val src = resolveWorkspaceFile(oldRelativePath) ?: return false
        val cleanNew = newNameOnly.trim().replace("/", "_").replace("\\", "_")
        if (cleanNew.isEmpty() || cleanNew.contains("..")) return false
        val parent = src.parentFile ?: return false
        val dest = File(parent, cleanNew)
        if (!dest.canonicalPath.startsWith(workspaceRoot.canonicalPath + File.separator)) return false
        if (dest.exists()) return false
        return src.renameTo(dest)
    }

    fun copyWorkspaceEntry(srcRelativePath: String, targetFolderRelative: String): Boolean {
        val src = resolveWorkspaceFile(srcRelativePath) ?: return false
        val destDir = if (targetFolderRelative.isBlank()) workspaceRoot else resolveSafe(workspaceRoot, targetFolderRelative) ?: return false
        if (!destDir.isDirectory) return false
        val baseName = src.nameWithoutExtension
        val ext = if (src.extension.isNotEmpty()) ".${src.extension}" else ""
        var dest = File(destDir, src.name)
        var suffix = 1
        while (dest.exists()) {
            dest = File(destDir, "${baseName}_copy${suffix}${ext}")
            suffix++
        }
        return runCatching {
            if (src.isDirectory) src.copyRecursively(dest, overwrite = false)
            else src.copyTo(dest, overwrite = false)
            true
        }.getOrDefault(false)
    }

    fun moveWorkspaceEntry(srcRelativePath: String, targetFolderRelative: String): Boolean {
        val src = resolveWorkspaceFile(srcRelativePath) ?: return false
        val destDir = if (targetFolderRelative.isBlank()) workspaceRoot else resolveSafe(workspaceRoot, targetFolderRelative) ?: return false
        if (!destDir.isDirectory) return false
        val dest = File(destDir, src.name)
        if (dest.canonicalPath == src.canonicalPath || dest.exists()) return false
        return src.renameTo(dest)
    }

    fun deleteWorkspaceEntry(name: String): Boolean {
        val target = resolveWorkspaceFile(name) ?: return false
        return target.deleteRecursively()
    }

    fun importUriToWorkspace(uri: Uri, targetSubPath: String = ""): String? {
        val displayName = queryDisplayName(uri) ?: "imported-${System.currentTimeMillis()}.bin"
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(80)
        val rel = if (targetSubPath.isBlank()) safeName else "$targetSubPath/$safeName"
        val target = resolveWorkspaceFile(rel) ?: return null
        target.parentFile?.mkdirs()
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            safeName
        }.getOrNull()
    }

    fun readUriText(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
    }.getOrNull()

    fun writeUriText(uri: Uri, content: String): Boolean = runCatching {
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) } ?: return false
        true
    }.getOrDefault(false)

    fun exportAllNotesMap(): Map<String, String> =
        listNotes().associateWith { readNote(it) }

    fun importNotesMap(notes: Map<String, String>) {
        notes.forEach { (name, body) -> saveNote(name, body) }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    fun listNotes(): List<String> =
        (notesRoot.listFiles() ?: emptyArray())
            .filter { it.isFile }
            .sortedByDescending { it.lastModified() }
            .map { it.name }

    fun readNote(name: String): String {
        val target = resolveSafe(notesRoot, name) ?: return ""
        return if (target.isFile) runCatching { target.readText() }.getOrDefault("") else ""
    }

    fun saveNote(name: String, content: String): Boolean {
        val safe = if (name.endsWith(".md") || name.endsWith(".txt")) name else "$name.md"
        val target = resolveSafe(notesRoot, safe) ?: return false
        target.writeText(content)
        return true
    }

    fun deleteNote(name: String): Boolean {
        val target = resolveSafe(notesRoot, name) ?: return false
        return target.delete()
    }

    fun shareText(title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Share from NOVA OS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun runConsoleCommand(raw: String, snapshot: DeviceSnapshot, probe: VirtualizationProbe): String {
        val parts = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return ""
        return when (parts[0].lowercase(Locale.US)) {
            "help" ->
                "Commands: help, device, mem, df, battery, avf, ls, cat <file>, mkdir <name>, date, clear"
            "device", "uname" ->
                "${snapshot.manufacturer} ${snapshot.model} (Android ${snapshot.androidVersion}, API ${snapshot.sdkInt}, ABIs: ${snapshot.abis.joinToString()})"
            "mem" ->
                "RAM: ${snapshot.availRamMb} MB available / ${snapshot.totalRamMb} MB total (lowMemory=${snapshot.lowMemory})"
            "df" ->
                String.format(Locale.US, "Storage: %.2f GB free / %.2f GB total", snapshot.availStorageGb, snapshot.totalStorageGb)
            "battery" ->
                "Battery: ${if (snapshot.batteryPct >= 0) "${snapshot.batteryPct}%" else "Unknown"} (${if (snapshot.isCharging) "Charging" else "On battery"})"
            "avf" ->
                "AVF feature=${probe.avfSystemFeatureDeclared}, /dev/kvm exists=${probe.kvmDeviceExists}, readable=${probe.kvmReadableByApp}, guestVM=${probe.guestVmAvailable}\n${probe.summary}"
            "ls" -> {
                val items = listWorkspace()
                if (items.isEmpty()) "(workspace empty)" else items.joinToString("\n") {
                    if (it.isDirectory) "[DIR]  ${it.name}" else "[FILE] ${it.name} (${it.sizeBytes} B)"
                }
            }
            "cat" -> {
                val fileName = parts.drop(1).joinToString(" ")
                if (fileName.isBlank()) "Usage: cat <filename>"
                else readWorkspaceText(fileName) ?: "Cannot read '$fileName'"
            }
            "mkdir" -> {
                val dirName = parts.drop(1).joinToString(" ")
                if (dirName.isBlank()) "Usage: mkdir <folder>"
                else if (createFolder(dirName)) "Created folder '$dirName'" else "Invalid folder name"
            }
            "date" -> SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())
            else -> "Unknown command '${parts[0]}'. Type 'help' for supported workspace commands."
        }
    }
}