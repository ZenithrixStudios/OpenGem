/*
 * OpenGem — refactored in place from AntiGem.
 * Modified by Zenithrix Studios — December 2026
 *
 * Copyright (C) 2026 Santosh Kurmi (AntiGem)
 * Copyright (C) 2026 Zenithrix Studios (OpenGem modifications)
 * Licensed under the GNU General Public License v3.0 or later; see the LICENSE file.
 */
package com.zenithrix.opengem.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenithrix.opengem.data.local.LocalEnvironmentManager
import com.zenithrix.opengem.data.local.PackEnvironment
import com.zenithrix.opengem.data.local.PackManager
import com.zenithrix.opengem.data.local.SavedPack
import com.zenithrix.opengem.data.local.chroot.ChrootManager
import com.zenithrix.opengem.i18n.L
import com.zenithrix.opengem.ui.settings.search.SearchableSetting
import com.zenithrix.opengem.ui.settings.search.searchableSetting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Settings → Packs (OpenGem): the same ready-made presets and click-to-add builder as the Get Started page, for the
 * Termux (`pkg`) and the chroot (`apt-get`) environments. Nothing installs until the user taps Install.
 *
 * Modified by Zenithrix Studios — December 2026
 */
@Composable
fun PacksScreen(cardBg: Color, cardBorder: BorderStroke) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val termuxReady = remember { LocalEnvironmentManager.isTermuxInstalled(context) }
    val chrootName = remember { ChrootManager.activeInstall(context)?.name }
    var environment by remember { mutableStateOf(PackEnvironment.TERMUX) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var customText by remember { mutableStateOf("") }
    var packName by remember { mutableStateOf("") }
    var savedPacks by remember { mutableStateOf(PackManager.savedPacks(context)) }
    var running by remember { mutableStateOf(false) }
    var log by remember { mutableStateOf(listOf<String>()) }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val environmentReady = when (environment) {
        PackEnvironment.TERMUX -> termuxReady
        PackEnvironment.CHROOT -> chrootName != null
    }

    fun append(line: String) {
        if (line.isBlank()) return
        log = (log + line).takeLast(200)
    }

    fun install(names: List<String>) {
        if (running) return
        if (!environmentReady) {
            error = when (environment) {
                PackEnvironment.TERMUX -> "The Termux environment is not installed yet. Install it from Settings first."
                PackEnvironment.CHROOT -> "No Ubuntu chroot is set up yet. Set one up in Settings → Environments first."
            }
            return
        }
        if (names.isEmpty()) {
            error = "Pick at least one package."
            return
        }
        error = null
        result = null
        log = emptyList()
        running = true
        scope.launch {
            val r = PackManager.install(context, environment, names) { line ->
                scope.launch(Dispatchers.Main.immediate) { append(line) }
            }
            result = if (r.ok) "Installed: ${names.joinToString(" ")}" else "Install failed (${r.exitCode}): ${r.message}"
            running = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Pick a pack and tap Install. Nothing is installed until you do, and each environment keeps its own package manager.",
            fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SearchableSetting(SettingsSection.PACKS, L.settings.packs.termux, keywords = "termux pkg apt") {
                FilterChip(
                    selected = environment == PackEnvironment.TERMUX,
                    onClick = { environment = PackEnvironment.TERMUX },
                    label = { Text(L.settings.packs.termux, fontSize = 11.5.sp) }
                )
            }
            SearchableSetting(SettingsSection.PACKS, L.settings.packs.chroot, keywords = "chroot ubuntu apt-get") {
                FilterChip(
                    selected = environment == PackEnvironment.CHROOT,
                    onClick = { environment = PackEnvironment.CHROOT },
                    label = { Text(L.settings.packs.chroot, fontSize = 11.5.sp) }
                )
            }
        }
        Text(
            when (environment) {
                PackEnvironment.TERMUX -> if (termuxReady) "Termux environment: installed" else "Termux environment: not installed yet"
                PackEnvironment.CHROOT -> chrootName?.let { "Chroot: $it" } ?: "Chroot: not set up yet"
            },
            fontSize = 11.5.sp, fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )

        PackManager.readyPacks.forEach { pack ->
            PackCard(cardBg, cardBorder) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(pack.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(pack.description, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            PackManager.resolve(pack.packageIds, emptyList(), environment).joinToString(" "),
                            fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { install(PackManager.resolve(pack.packageIds, emptyList(), environment)) },
                        enabled = environmentReady && !running,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Install", fontSize = 12.5.sp)
                    }
                }
            }
        }

        PackCard(cardBg, cardBorder) {
            SearchableSetting(
                SettingsSection.PACKS,
                L.settings.packs.buildOwn,
                hint = L.settings.packs.buildOwnHint,
                keywords = "custom packages mix"
            ) {
                Column {
                    Text(L.settings.packs.buildOwn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        L.settings.packs.buildOwnHint,
                        fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            PackageChipRow(environment, selected) { id ->
                selected = if (id in selected) selected - id else selected + id
            }
            Spacer(Modifier.height(10.dp))
            SearchableSetting(SettingsSection.PACKS, L.settings.packs.otherNames, keywords = "custom package") {
                OutlinedTextField(
                    value = customText,
                    onValueChange = { customText = it },
                    label = { Text(L.settings.packs.otherNames, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val invalid = PackManager.invalidNames(customText)
            if (invalid.isNotEmpty()) {
                Text(
                    "Not a package name: ${invalid.joinToString(" ")}",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = packName,
                    onValueChange = { packName = it },
                    label = { Text(L.settings.packs.packName, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .searchableSetting(SettingsSection.PACKS, L.settings.packs.packName)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val ok = PackManager.savePack(
                            context,
                            SavedPack(
                                name = packName,
                                packageIds = selected.toList(),
                                custom = PackManager.customNames(customText).filter { it !in invalid }
                            )
                        )
                        if (ok) {
                            packName = ""
                            savedPacks = PackManager.savedPacks(context)
                        }
                    },
                    enabled = packName.isNotBlank() && (selected.isNotEmpty() || customText.isNotBlank()),
                    shape = RoundedCornerShape(12.dp)
                ) { Text(L.common.save, fontSize = 12.5.sp) }
            }
            Spacer(Modifier.height(10.dp))
            SearchableSetting(SettingsSection.PACKS, L.settings.packs.installThis, keywords = "install now") {
                Button(
                    onClick = { install(PackManager.resolve(selected, PackManager.customNames(customText).filter { it !in invalid }, environment)) },
                    enabled = environmentReady && !running && (selected.isNotEmpty() || customText.isNotBlank()),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L.settings.packs.installThis, fontSize = 13.sp)
                }
            }
        }

        if (savedPacks.isNotEmpty()) {
            PackCard(cardBg, cardBorder) {
                Text("Your saved packs", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                savedPacks.forEach { pack ->
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(pack.name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(
                                PackManager.resolve(pack.packageIds, pack.custom, environment).joinToString(" "),
                                fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        TextButton(onClick = {
                            selected = pack.packageIds.toSet()
                            customText = pack.custom.joinToString(" ")
                        }) { Text("Edit", fontSize = 12.sp) }
                        TextButton(
                            onClick = { install(PackManager.resolve(pack.packageIds, pack.custom, environment)) },
                            enabled = environmentReady && !running
                        ) { Text("Install", fontSize = 12.sp) }
                        IconButton(onClick = {
                            PackManager.deletePack(context, pack.name)
                            savedPacks = PackManager.savedPacks(context)
                        }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete ${pack.name}", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        if (running || log.isNotEmpty() || result != null) {
            PackCard(cardBg, cardBorder) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (running) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (running) "Installing…" else result ?: "Done",
                        fontSize = 12.5.sp, fontWeight = FontWeight.Medium
                    )
                }
                if (log.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            log.takeLast(10).forEach { line ->
                                Text(line, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }

        error?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun PackCard(cardBg: Color, cardBorder: BorderStroke, content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = cardBorder
    ) {
        Column(Modifier.padding(14.dp)) { content() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackageChipRow(environment: PackEnvironment, selectedIds: Set<String>, onToggle: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PackManager.packages.forEach { pkg ->
            val name = if (environment == PackEnvironment.TERMUX) pkg.termux else pkg.chroot
            FilterChip(
                selected = pkg.id in selectedIds,
                onClick = { onToggle(pkg.id) },
                label = { Text(name, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace) }
            )
        }
    }
}
