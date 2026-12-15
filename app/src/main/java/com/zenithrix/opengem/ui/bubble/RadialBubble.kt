/*
 * OpenGem — refactored in place from AntiGem.
 * Modified by Zenithrix Studios — December 2026
 *
 * Copyright (C) 2026 Santosh Kurmi (AntiGem)
 * Copyright (C) 2026 Zenithrix Studios (OpenGem modifications)
 * Licensed under the GNU General Public License v3.0 or later; see the LICENSE file.
 */
package com.zenithrix.opengem.ui.bubble

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenithrix.opengem.theme.ClaudeTerracotta
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * OpenGem: the tools the docked right-edge radial bubble can show. The order here is the order of the arc.
 * Modified by Zenithrix Studios — December 2026
 */
enum class RadialTool(val id: String, val label: String, val icon: ImageVector) {
    CHAT("CHAT", "Chat", Icons.Outlined.ChatBubbleOutline),
    TERMINAL("TERMINAL", "Terminal", Icons.Outlined.Terminal),
    BROWSER("BROWSER", "Browser", Icons.Outlined.Language),
    AGENTS("AGENTS", "Agents", Icons.Outlined.SmartToy),
    GEMROUTE("GEMROUTE", "GemRoute", Icons.Outlined.Hub),
    NOTES("NOTES", "Notes", Icons.Outlined.EditNote),
    MINIAPP("MINIAPP", "Mini App", Icons.Outlined.Apps);

    companion object {
        /** The enabled tools, in [values] order, for a saved "CHAT,TERMINAL,…" list. */
        fun fromIds(csv: String): List<RadialTool> {
            val ids = csv.split(',').map { it.trim().uppercase() }.toSet()
            val picked = values().filter { it.id in ids }
            return picked.ifEmpty { listOf(CHAT) }
        }
    }
}

/**
 * The in-app radial bubble: a small round handle docked on the right edge that expands into an arc of tool buttons
 * (Chat, Terminal, Browser, Agents, GemRoute, Notes, Mini App). Tap to open or close, drag it up and down; it stays
 * on the edge. It only reports the chosen tool — [onToolSelected] does the navigation.
 *
 * Modified by Zenithrix Studios — December 2026
 */
@Composable
fun RadialBubbleOverlay(
    visible: Boolean,
    currentTool: RadialTool?,
    tools: List<RadialTool>,
    onToolSelected: (RadialTool) -> Unit
) {
    if (!visible) return
    val haptic = LocalHapticFeedback.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    // where the handle sits vertically, 0 (top) .. 1 (bottom): kept across screen changes
    var dockFraction by rememberSaveable { mutableStateOf(0.55f) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val bubbleSize = 52.dp
        val radius = if (maxWidth < 400.dp) 128.dp else 150.dp
        val centerX = maxWidth - bubbleSize / 2 - 6.dp
        val centerY = maxHeight * dockFraction.coerceIn(0.08f, 0.92f)
        val itemSize = 46.dp

        // a tap outside the arc just folds it back
        if (expanded) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable { expanded = false }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + scaleIn(initialScale = 0.6f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
            exit = fadeOut() + scaleOut(targetScale = 0.6f),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                // 120°..240° in screen angles (0° = right, 90° = down): an arc on the left of the handle
                val startAngle = 120.0
                val endAngle = 240.0
                val step = if (tools.size > 1) (endAngle - startAngle) / (tools.size - 1) else 0.0
                tools.forEachIndexed { index, tool ->
                    val angleRad = Math.toRadians(startAngle + step * index)
                    val x = centerX + radius * cos(angleRad).toFloat()
                    val y = centerY + radius * sin(angleRad).toFloat()
                    val isCurrent = tool == currentTool
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (x - itemSize / 2).toPx().roundToInt(),
                                    (y - itemSize / 2).toPx().roundToInt()
                                )
                            }
                            .width(66.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                expanded = false
                                onToolSelected(tool)
                            }
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(itemSize)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = tool.icon,
                                    contentDescription = tool.label,
                                    tint = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Text(
                            text = tool.label,
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        // the handle itself: an OpenGem gem dot with a terracotta ring
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (centerX - bubbleSize / 2).toPx().roundToInt(),
                        (centerY - bubbleSize / 2).toPx().roundToInt()
                    )
                }
                .size(bubbleSize)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)
                    )
                )
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    expanded = !expanded
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { expanded = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val span = (maxHeight - bubbleSize).toPx().coerceAtLeast(1f)
                            dockFraction = (dockFraction + dragAmount.y / span).coerceIn(0.08f, 0.92f)
                        }
                    )
                }
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(ClaudeTerracotta, MaterialTheme.colorScheme.primary))
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Surface(shape = CircleShape, color = ClaudeTerracotta.copy(alpha = 0.18f), modifier = Modifier.size(26.dp)) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(ClaudeTerracotta, MaterialTheme.colorScheme.primary))
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
