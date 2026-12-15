/*
 * OpenGem — refactored in place from AntiGem.
 * Modified by Zenithrix Studios — December 2026
 *
 * Copyright (C) 2026 Santosh Kurmi (AntiGem)
 * Copyright (C) 2026 Zenithrix Studios (OpenGem modifications)
 * Licensed under the GNU General Public License v3.0 or later; see the LICENSE file.
 *
 * GemRoute is an original clean-room implementation. It follows the ideas of the MIT-licensed VansRouter
 * (Copyright (c) 2024-2026 decolua and contributors) and freellmapi (Copyright (c) 2026 Tashfeen Ahmed);
 * their notices and full MIT texts are in THIRD_PARTY_LICENSES.md.
 */
package com.zenithrix.opengem.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenithrix.opengem.data.gemroute.GemProvider
import com.zenithrix.opengem.data.gemroute.GemRouteServer
import com.zenithrix.opengem.data.gemroute.GemRouteStore
import com.zenithrix.opengem.i18n.L
import com.zenithrix.opengem.ui.settings.search.SearchableSetting
import com.zenithrix.opengem.ui.settings.search.searchableSetting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Settings → GemRoute (OpenGem): the local OpenAI-compatible router. Start and stop it here, set its loopback port,
 * add provider keys, and copy the base URLs for the CLIs. Nothing is sent anywhere until a request arrives, and the
 * router never starts on its own.
 *
 * Modified by Zenithrix Studios — December 2026
 */
@Composable
fun GemRouteScreen(cardBg: Color, cardBorder: BorderStroke) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var providers by remember { mutableStateOf(GemRouteStore.providers(context)) }
    var running by remember { mutableStateOf(GemRouteServer.isRunning()) }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var portText by remember { mutableStateOf(GemRouteStore.port(context).toString()) }
    var showAdd by remember { mutableStateOf(false) }

    val baseUrl = "http://127.0.0.1:${GemRouteStore.port(context)}"

    fun refresh() {
        providers = GemRouteStore.providers(context)
        running = GemRouteServer.isRunning()
    }

    fun setRunning(on: Boolean) {
        if (on) {
            error = GemRouteServer.start(context)
            running = GemRouteServer.isRunning()
        } else {
            GemRouteServer.stop()
            GemRouteStore.setEnabled(context, false)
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
        // ---------------------------------------------------------------- the router
        GemRouteCard(cardBg, cardBorder) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .searchableSetting(SettingsSection.GEMROUTE, L.settings.gemroute.title, hint = L.settings.gemroute.titleHint)
                ) {
                    Text(L.settings.gemroute.title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        L.settings.gemroute.titleHint,
                        fontSize = 11.5.sp, lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(checked = running, onCheckedChange = { on -> setRunning(on) })
            }
            Spacer(Modifier.height(10.dp))
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "$baseUrl/v1",
                        fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (running) "Running" else "Stopped",
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        color = if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    )
                }
            }
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text(L.common.port, fontSize = 12.sp) },
                    singleLine = true,
                    enabled = !running,
                    modifier = Modifier
                        .width(120.dp)
                        .searchableSetting(SettingsSection.GEMROUTE, L.common.port, keywords = "listen localhost")
                )
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        val p = portText.toIntOrNull()
                        if (p == null || p !in 1024..65535) {
                            error = "Pick a port between 1024 and 65535."
                        } else {
                            GemRouteStore.setPort(context, p)
                            portText = p.toString()
                            error = null
                        }
                    },
                    enabled = !running
                ) { Text(L.common.save, fontSize = 12.5.sp) }
            }
        }

        // ---------------------------------------------------------------- providers
        GemRouteCard(cardBg, cardBorder) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .searchableSetting(
                            SettingsSection.GEMROUTE,
                            L.settings.gemroute.providers,
                            hint = L.settings.gemroute.providersHint
                        )
                ) {
                    Text(L.settings.gemroute.providers, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        L.settings.gemroute.providersHint,
                        fontSize = 11.5.sp, lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { showAdd = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.searchableSetting(
                        SettingsSection.GEMROUTE,
                        L.common.add,
                        keywords = "provider key base url"
                    )
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(L.common.add, fontSize = 12.5.sp)
                }
            }
            if (providers.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("No providers yet. Add one to route requests.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            providers.forEachIndexed { index, provider ->
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(provider.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (provider.free) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    if (provider.free) "FREE" else "PAID",
                                    fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            provider.model.ifBlank { "model set per request" } + " · " + provider.baseUrl,
                            fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, maxLines = 2,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        )
                    }
                    IconButton(onClick = {
                        providers = providers.filterIndexed { i, _ -> i != index }
                        GemRouteStore.saveProviders(context, providers)
                    }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Remove ${provider.name}", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // ---------------------------------------------------------------- CLIs
        GemRouteCard(cardBg, cardBorder) {
            SearchableSetting(
                SettingsSection.GEMROUTE,
                L.settings.gemroute.clis,
                hint = L.settings.gemroute.clisHint,
                keywords = "opencode claude codex gemini base url"
            ) {
                Column {
                    Text(L.settings.gemroute.clis, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        L.settings.gemroute.clisHint,
                        fontSize = 11.5.sp, lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val commands = "export OPENAI_BASE_URL=$baseUrl/v1\nexport ANTHROPIC_BASE_URL=$baseUrl\nexport X_OPENGEM_AGENT=1"
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text(commands, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchableSetting(SettingsSection.GEMROUTE, L.common.copy, keywords = "env export") {
                    TextButton(
                        onClick = { clipboard.setText(AnnotatedString(commands)); status = "Copied." }
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L.common.copy, fontSize = 12.5.sp)
                    }
                }
                SearchableSetting(SettingsSection.GEMROUTE, L.settings.gemroute.testAll, keywords = "check keys ping") {
                    TextButton(
                        enabled = providers.isNotEmpty(),
                        onClick = {
                            status = "Testing…"
                            scope.launch {
                                status = testProviders(providers)
                            }
                        }
                    ) { Text(L.settings.gemroute.testAll, fontSize = 12.5.sp) }
                }
            }
            status?.let {
                Text(it, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
        }
    }

    if (showAdd) {
        AddProviderDialog(
            onDismiss = { showAdd = false },
            onAdd = { provider ->
                providers = providers + provider
                GemRouteStore.saveProviders(context, providers)
                showAdd = false
                refresh()
            }
        )
    }
}

@Composable
private fun GemRouteCard(cardBg: Color, cardBorder: BorderStroke, content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = cardBorder
    ) {
        Column(Modifier.padding(14.dp)) { content() }
    }
}

@Composable
private fun AddProviderDialog(onDismiss: () -> Unit, onAdd: (GemProvider) -> Unit) {
    var selectedPreset by remember { mutableStateOf<GemProvider?>(null) }
    var name by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var free by remember { mutableStateOf(true) }

    fun pick(preset: GemProvider) {
        selectedPreset = preset
        name = preset.name
        baseUrl = preset.baseUrl
        apiKey = ""
        model = preset.model
        free = preset.free
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a provider", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pick one or fill in your own OpenAI-compatible endpoint.", fontSize = 12.sp)
                GemRouteStore.presets.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { preset ->
                            FilterChip(
                                selected = selectedPreset == preset,
                                onClick = { pick(preset) },
                                label = { Text(preset.name, fontSize = 10.5.sp, maxLines = 1) }
                            )
                        }
                    }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Name", fontSize = 12.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(baseUrl, { baseUrl = it }, label = { Text("Base URL", fontSize = 12.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API key", fontSize = 12.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(model, { model = it }, label = { Text("Default model", fontSize = 12.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = free, onCheckedChange = { free = it })
                    Spacer(Modifier.width(8.dp))
                    Text(if (free) "Free tier" else "Paid", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && baseUrl.isNotBlank(),
                onClick = {
                    onAdd(GemProvider(name.trim(), baseUrl.trim(), apiKey.trim(), model.trim(), free))
                }
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Asks each provider's /models endpoint whether the key and URL work; a short per-provider report. */
private suspend fun testProviders(providers: List<GemProvider>): String = withContext(Dispatchers.IO) {
    val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    providers.joinToString("\n") { provider ->
        val base = provider.baseUrl.trim().trimEnd('/')
        if (base.isBlank()) return@joinToString "${provider.name}: no base URL"
        val request = Request.Builder()
            .url("$base/models")
            .apply { if (provider.apiKey.isNotBlank()) header("Authorization", "Bearer ${provider.apiKey}") }
            .build()
        try {
            client.newCall(request).execute().use { response ->
                "${provider.name}: ${if (response.isSuccessful) "ok" else "HTTP ${response.code}"}"
            }
        } catch (e: Exception) {
            "${provider.name}: ${e.javaClass.simpleName}"
        }
    }
}
