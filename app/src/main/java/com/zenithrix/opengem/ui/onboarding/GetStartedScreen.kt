/*
 * OpenGem — refactored in place from AntiGem.
 * Modified by Zenithrix Studios — December 2026
 *
 * Copyright (C) 2026 Santosh Kurmi (AntiGem)
 * Copyright (C) 2026 Zenithrix Studios (OpenGem modifications)
 * Licensed under the GNU General Public License v3.0 or later; see the LICENSE file.
 */
package com.zenithrix.opengem.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenithrix.opengem.data.local.LocalEnvironmentManager
import com.zenithrix.opengem.data.local.PackEnvironment
import com.zenithrix.opengem.data.local.PackManager
import com.zenithrix.opengem.data.local.SavedPack
import com.zenithrix.opengem.data.local.chroot.ChrootManager
import com.zenithrix.opengem.data.updater.AppUpdateInfo
import com.zenithrix.opengem.theme.AppColors
import com.zenithrix.opengem.ui.components.AppIconImage
import com.zenithrix.opengem.ui.components.AppPermissionsCard
import com.zenithrix.opengem.ui.components.rememberAppPermissionsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The first-launch page (and Settings → Get Started): one scrollable screen that introduces OpenGem, offers the
 * ready-made / user-built package packs for the Termux and chroot environments, keeps the language and permission
 * choices reachable, and enters the workspace with "Enter OpenGem" or "Skip". Nothing here installs or starts on its
 * own: every install is a tap, and both buttons only finish the page.
 */
@Composable
fun GetStartedScreen(
    updateInfo: AppUpdateInfo?,
    onOpenUpdate: () -> Unit,
    onFinished: (FirstSetup.Linux?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var languageOpen by rememberSaveable { mutableStateOf(false) }
    val permissions = rememberAppPermissionsState()

    val termuxReady = remember { LocalEnvironmentManager.isTermuxInstalled(context) }
    val chrootName = remember { ChrootManager.activeInstall(context)?.name }

    var environment by rememberSaveable { mutableStateOf(PackEnvironment.TERMUX) }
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
        log = (log + line).takeLast(300)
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

    fun finish(skip: Boolean) {
        if (running) return
        // Skip stays skipped (the installer is not asked again); Enter leaves the choice open so a missing local
        // environment is offered by the app's normal install screen right after.
        if (skip && FirstSetup.linux == null) FirstSetup.setLinux(FirstSetup.Linux.SKIPPED)
        FirstSetup.finish()
        onFinished(FirstSetup.linux)
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // language, in the top corner: reachable before anything else
            Row(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    onClick = { languageOpen = true },
                    shape = RoundedCornerShape(50),
                    color = AppColors.card,
                    border = BorderStroke(1.dp, AppColors.border.copy(alpha = 0.6f))
                ) {
                    Row(
                        Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            com.zenithrix.opengem.i18n.LanguageManager.languages
                                .firstOrNull { it.id == com.zenithrix.opengem.i18n.LanguageManager.currentId }?.label ?: "English",
                            fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AppColors.onBackground, maxLines = 1
                        )
                        Icon(Icons.Default.ExpandMore, contentDescription = null, tint = AppColors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Column(
                Modifier.weight(1f).widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(8.dp))
                AppIconImage("OpenGem", Modifier.size(76.dp).clip(RoundedCornerShape(20.dp)))
                Spacer(Modifier.height(14.dp))
                Text(
                    "OpenGem",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "by Zenithrix Studios",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "A clean-by-default workspace for chats, sessions and agents. The sidebar stays pure: everything " +
                        "you switch between lives in the right-edge radial bubble.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(20.dp))

                // ---------------------------------------------------------------- what is inside
                SetupCard {
                    FeatureRow(Icons.Outlined.ChatBubbleOutline, "Pure chat sidebar", "Chats, sessions and projects only; tools never move into the drawer.")
                    Spacer(Modifier.height(14.dp))
                    FeatureRow(Icons.Outlined.AutoAwesome, "Right-edge radial bubble", "Chat, Terminal, Browser, Agents, GemRoute, Notes and Mini App, one tap from any screen.")
                    Spacer(Modifier.height(14.dp))
                    FeatureRow(Icons.Outlined.RocketLaunch, "Clean by default", "No active wallpaper and no pet. Turn either on in Settings when you want it, and import your own.")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "The radial bubble is on by default. Extra modules stay off it until you add them in Settings → Appearance.",
                    fontSize = 11.5.sp, textAlign = TextAlign.Center, color = AppColors.textSecondary
                )

                // ---------------------------------------------------------------- environments & packs
                Spacer(Modifier.height(22.dp))
                SetupSectionTitle("Environments & packs")
                Text(
                    "Pick a pack and tap install. Nothing is installed until you do, and both environments keep their own package manager.",
                    fontSize = 12.5.sp, lineHeight = 18.sp, textAlign = TextAlign.Center, color = AppColors.textSecondary
                )
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EnvironmentChip("Termux (pkg)", termuxReady, environment == PackEnvironment.TERMUX) { environment = PackEnvironment.TERMUX }
                    EnvironmentChip("Ubuntu chroot (apt-get)", chrootName != null, environment == PackEnvironment.CHROOT) { environment = PackEnvironment.CHROOT }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    when (environment) {
                        PackEnvironment.TERMUX -> if (termuxReady) "Termux environment: installed" else "Termux environment: not installed yet"
                        PackEnvironment.CHROOT -> chrootName?.let { "Ubuntu chroot: $it" } ?: "Ubuntu chroot: not set up yet"
                    },
                    fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, color = AppColors.textSecondary
                )

                // ready-made packs
                PackManager.readyPacks.forEach { pack ->
                    Spacer(Modifier.height(10.dp))
                    SetupCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(pack.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppColors.onBackground)
                                Text(pack.description, fontSize = 11.5.sp, color = AppColors.textSecondary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    PackManager.resolve(pack.packageIds, emptyList(), environment).joinToString(" "),
                                    fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = AppColors.textSecondary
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

                // custom builder
                Spacer(Modifier.height(16.dp))
                SetupCard(Modifier.fillMaxWidth()) {
                    Text("Build your own pack", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppColors.onBackground)
                    Text(
                        "Tap the packages you want, add any other names (comma or space separated), then install or save the pack.",
                        fontSize = 11.5.sp, color = AppColors.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    PackageChips(environment, selected) { id ->
                        selected = if (id in selected) selected - id else selected + id
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it },
                        label = { Text("Other package names", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                            label = { Text("Pack name", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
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
                        ) { Text("Save", fontSize = 12.5.sp) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { install(PackManager.resolve(selected, PackManager.customNames(customText).filter { it !in invalid }, environment)) },
                        enabled = environmentReady && !running && (selected.isNotEmpty() || customText.isNotBlank()),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Install this pack", fontSize = 13.sp)
                    }
                }

                // saved packs
                if (savedPacks.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    SetupCard(Modifier.fillMaxWidth()) {
                        Text("Your saved packs", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppColors.onBackground)
                        savedPacks.forEach { pack ->
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(pack.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AppColors.onBackground)
                                    Text(
                                        PackManager.resolve(pack.packageIds, pack.custom, environment).joinToString(" "),
                                        fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = AppColors.textSecondary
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

                // install output
                if (running || log.isNotEmpty() || result != null) {
                    Spacer(Modifier.height(12.dp))
                    SetupCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (running) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                if (running) "Installing…" else result ?: "Done",
                                fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = AppColors.onBackground
                            )
                        }
                        if (log.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AppColors.fill,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    log.takeLast(10).forEach { line ->
                                        Text(
                                            line,
                                            fontSize = 10.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = AppColors.textSecondary,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }

                // ---------------------------------------------------------------- permissions
                Spacer(Modifier.height(22.dp))
                SetupSectionTitle("Permissions")
                Text(
                    "Notifications keep agents and downloads visible. Files and the microphone can wait; you can change all of this later.",
                    fontSize = 12.5.sp, lineHeight = 18.sp, textAlign = TextAlign.Center, color = AppColors.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                AppPermissionsCard(permissions, Modifier.fillMaxWidth())
                if (!permissions.notification) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { permissions.requestNotification() }) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Allow notifications", fontSize = 12.5.sp)
                    }
                }

                if (updateInfo != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        onClick = onOpenUpdate,
                        shape = RoundedCornerShape(14.dp),
                        color = AppColors.card,
                        border = BorderStroke(1.dp, AppColors.border.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "A newer OpenGem is available (v${updateInfo.versionName}). Tap to see it.",
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }

            // ---------------------------------------------------------------- enter / skip
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = { finish(skip = false) },
                    enabled = !running,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Enter OpenGem", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                TextButton(onClick = { finish(skip = true) }, enabled = !running) {
                    Text("Skip for now", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
        }

        LanguagePickerSheet(visible = languageOpen, onDismiss = { languageOpen = false })
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = AppColors.onBackground)
            Text(text, fontSize = 12.sp, lineHeight = 17.sp, color = AppColors.textSecondary)
        }
    }
}

@Composable
private fun EnvironmentChip(label: String, installed: Boolean, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text("$label${if (installed) "" else " · not installed"}", fontSize = 11.5.sp) }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackageChips(environment: PackEnvironment, selectedIds: Set<String>, onToggle: (String) -> Unit) {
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
