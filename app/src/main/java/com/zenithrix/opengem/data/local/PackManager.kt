/*
 * OpenGem — refactored in place from AntiGem.
 * Modified by Zenithrix Studios — December 2026
 *
 * Copyright (C) 2026 Santosh Kurmi (AntiGem)
 * Copyright (C) 2026 Zenithrix Studios (OpenGem modifications)
 * Licensed under the GNU General Public License v3.0 or later; see the LICENSE file.
 */
package com.zenithrix.opengem.data.local

import android.content.Context
import com.zenithrix.opengem.data.local.chroot.ChrootManager
import org.json.JSONArray
import org.json.JSONObject

/** Where a pack is installed: the Termux environment (`pkg`) or the Ubuntu chroot (`apt-get`). */
enum class PackEnvironment { TERMUX, CHROOT }

/** One package the builder offers, with the name each environment knows it by. */
data class PackPackage(val id: String, val label: String, val termux: String, val chroot: String)

/**
 * A ready-made pack: the same choices for both environments, resolved to real package names when it is installed.
 * Nothing is installed on its own: a pack only runs when the user taps its install button.
 */
data class ReadyPack(val id: String, val title: String, val description: String, val packageIds: List<String>)

/** A pack the user built and saved (known package ids plus raw names typed by hand). */
data class SavedPack(val name: String, val packageIds: List<String>, val custom: List<String>)

/**
 * Ready-made and user-built package packs for the two local environments. Installs are opt-in and run through the
 * environment's own package manager: `pkg install` in Termux, `apt-get install` inside the chroot.
 */
object PackManager {
    private const val PREFS = "open_gem_packs"
    private const val KEY_SAVED = "saved"

    /** Package names may only hold characters a package manager accepts: nothing here can reach a shell as syntax. */
    private val PACKAGE_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9+._-]{0,63}$")

    val packages: List<PackPackage> = listOf(
        PackPackage("git", "git", "git", "git"),
        PackPackage("curl", "curl", "curl", "curl"),
        PackPackage("wget", "wget", "wget", "wget"),
        PackPackage("jq", "jq", "jq", "jq"),
        PackPackage("ripgrep", "ripgrep", "ripgrep", "ripgrep"),
        PackPackage("openssh", "OpenSSH", "openssh", "openssh-client"),
        PackPackage("python", "Python", "python", "python3"),
        PackPackage("nodejs", "Node.js", "nodejs", "nodejs"),
        PackPackage("nano", "nano", "nano", "nano"),
        PackPackage("vim", "Vim", "vim", "vim"),
        PackPackage("unzip", "unzip", "unzip", "unzip"),
        PackPackage("tar", "tar", "tar", "tar"),
        PackPackage("nmap", "nmap", "nmap", "nmap"),
        PackPackage("htop", "htop", "htop", "htop")
    )

    val readyPacks: List<ReadyPack> = listOf(
        ReadyPack("minimal", "Minimal", "Only the essentials: git and curl", listOf("git", "curl")),
        ReadyPack("core", "Core CLI", "Everyday command-line tools", listOf("git", "curl", "wget", "jq", "ripgrep", "nano")),
        ReadyPack("scripting", "Scripting & Web", "Python, Node.js and the tools around them", listOf("python", "nodejs", "git", "curl", "jq")),
        ReadyPack("network", "Network & Proxy", "Network diagnosis and remote access", listOf("curl", "wget", "openssh", "nmap", "htop"))
    )

    fun isInstalled(context: Context, environment: PackEnvironment): Boolean = when (environment) {
        PackEnvironment.TERMUX -> LocalEnvironmentManager.isTermuxInstalled(context)
        PackEnvironment.CHROOT -> ChrootManager.activeInstall(context) != null
    }

    /** The chosen package ids and raw names as real names for [environment], without duplicates. */
    fun resolve(ids: Collection<String>, custom: Collection<String>, environment: PackEnvironment): List<String> {
        val known = packages.filter { it.id in ids }
            .map { if (environment == PackEnvironment.TERMUX) it.termux else it.chroot }
        val extra = custom.map { it.trim() }.filter { PACKAGE_NAME.matches(it) }
        return (known + extra).distinct()
    }

    fun readyPackageIds(pack: ReadyPack): List<String> = pack.packageIds

    /** The valid raw names in [text] (comma, space or newline separated), for the "add your own" field. */
    fun customNames(text: String): List<String> =
        text.split(',', ' ', '\n', '\t').map { it.trim() }.filter { it.isNotEmpty() }

    fun invalidNames(text: String): List<String> =
        customNames(text).filterNot { PACKAGE_NAME.matches(it) }

    // ------------------------------------------------------------------ saved packs

    fun savedPacks(context: Context): List<SavedPack> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SAVED, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                SavedPack(
                    name = o.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null,
                    packageIds = o.optJSONArray("ids").toStringList(),
                    custom = o.optJSONArray("custom").toStringList()
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePack(context: Context, pack: SavedPack): Boolean {
        val name = pack.name.trim()
        if (name.isEmpty()) return false
        val all = savedPacks(context).filterNot { it.name.equals(name, ignoreCase = true) } + pack.copy(name = name)
        val array = JSONArray()
        all.forEach { p ->
            array.put(
                JSONObject()
                    .put("name", p.name)
                    .put("ids", JSONArray(p.packageIds))
                    .put("custom", JSONArray(p.custom))
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_SAVED, array.toString()).apply()
        return true
    }

    fun deletePack(context: Context, name: String) {
        val all = savedPacks(context).filterNot { it.name == name }
        val array = JSONArray()
        all.forEach { p ->
            array.put(JSONObject().put("name", p.name).put("ids", JSONArray(p.packageIds)).put("custom", JSONArray(p.custom)))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_SAVED, array.toString()).apply()
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { i -> optString(i).takeIf { it.isNotBlank() } }
    }

    // ------------------------------------------------------------------ install

    data class InstallResult(val ok: Boolean, val exitCode: Int, val message: String)

    /**
     * Installs [names] in [environment], opt-in (this only runs from the user's tap). [onLine] gets the package
     * manager's output as it comes. Returns the package manager's exit code.
     */
    suspend fun install(
        context: Context,
        environment: PackEnvironment,
        names: List<String>,
        onLine: (String) -> Unit
    ): InstallResult {
        val checked = names.map { it.trim() }.filter { PACKAGE_NAME.matches(it) }.distinct()
        if (checked.isEmpty()) return InstallResult(false, -1, "No valid package names.")
        val list = checked.joinToString(" ")
        return when (environment) {
            PackEnvironment.TERMUX -> {
                if (!LocalEnvironmentManager.isTermuxInstalled(context)) {
                    return InstallResult(false, -1, "The Termux environment is not installed yet.")
                }
                val result = LocalEnvironmentManager.executeCommand(
                    command = "pkg update -y >/dev/null 2>&1; pkg install -y $list",
                    context = context,
                    timeoutSeconds = 30 * 60,
                    onOutputLine = onLine
                )
                InstallResult(result.exitCode == 0, result.exitCode, "pkg install exited with ${result.exitCode}")
            }
            PackEnvironment.CHROOT -> {
                val install = ChrootManager.activeInstall(context)
                    ?: return InstallResult(false, -1, "No Ubuntu chroot is set up yet.")
                val result = ChrootManager.execAsRoot(
                    context = context,
                    root = install.path,
                    script = "export DEBIAN_FRONTEND=noninteractive; apt-get update -q && apt-get install -y -q $list",
                    onLine = onLine,
                    timeoutMs = 30 * 60_000L
                )
                InstallResult(result.exitCode == 0, result.exitCode, "apt-get exited with ${result.exitCode}")
            }
        }
    }
}
