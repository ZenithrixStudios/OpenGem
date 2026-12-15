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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenithrix.opengem.data.preferences.AuthPreferences
import com.zenithrix.opengem.i18n.L
import com.zenithrix.opengem.ui.bubble.RadialTool
import com.zenithrix.opengem.ui.settings.search.SearchableSetting
import kotlinx.coroutines.launch

/**
 * Settings → Workspace (OpenGem): the docked right-edge radial bubble. On by default, with the seven requested tools;
 * unrequested modules stay off it. Nothing here starts an install or a service.
 *
 * Modified by Zenithrix Studios — December 2026
 */
@Composable
fun WorkspaceScreen(cardBg: Color, cardBorder: BorderStroke) {
    val context = LocalContext.current
    val prefs = remember { AuthPreferences(context) }
    val scope = rememberCoroutineScope()

    val enabled by prefs.isRadialBubbleEnabled.collectAsState(initial = prefs.getRadialBubbleEnabledSync())
    val toolsCsv by prefs.radialBubbleTools.collectAsState(initial = prefs.getRadialBubbleToolsSync())
    val tools = remember(toolsCsv) { RadialTool.fromIds(toolsCsv) }

    fun setTool(tool: RadialTool, on: Boolean) {
        if (tool == RadialTool.CHAT) return // always on: there is no bubble without a way back to the chat
        val next = RadialTool.entries.filter { if (it == tool) on else it in tools }
        scope.launch { prefs.saveRadialBubbleTools(next.joinToString(",") { it.id }) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SearchableSetting(
            SettingsSection.WORKSPACE,
            L.settings.workspace.radialBubble,
            hint = L.settings.workspace.radialBubbleHint
        ) {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = cardBorder
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                L.settings.workspace.radialBubble,
                                fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                L.settings.workspace.radialBubbleHint,
                                fontSize = 11.5.sp, lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = enabled,
                            onCheckedChange = { on -> scope.launch { prefs.saveRadialBubbleEnabled(on) } }
                        )
                    }
                }
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = cardBorder
        ) {
            Column(Modifier.padding(14.dp)) {
                SearchableSetting(
                    SettingsSection.WORKSPACE,
                    L.settings.workspace.tools,
                    hint = L.settings.workspace.toolsHint
                ) {
                    Column {
                        Text(
                            L.settings.workspace.tools,
                            fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            L.settings.workspace.toolsHint,
                            fontSize = 11.5.sp, lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                RadialTool.entries.forEach { tool ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            tool.label,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = tool == RadialTool.CHAT || tool in tools,
                            enabled = tool != RadialTool.CHAT,
                            onCheckedChange = { on -> setTool(tool, on) }
                        )
                    }
                }
            }
        }

        Text(
            "IDE, Files, Run, Network, Teams and Private Space stay off the bubble; open them from the page switcher. " +
                "Everything here is opt-in and nothing starts on its own.",
            fontSize = 11.5.sp, lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
        )
    }
}
