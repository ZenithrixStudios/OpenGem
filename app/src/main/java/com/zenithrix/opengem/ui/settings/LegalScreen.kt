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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenithrix.opengem.BuildConfig

/**
 * Settings → About → Legal & licenses: the GPL-3.0 notice, the copyrights OpenGem keeps from AntiGem and upstream,
 * the warranty disclaimer, and the third-party attributions. The full license text is the repository's LICENSE file.
 */
@Composable
fun LegalScreen(cardBg: Color, cardBorder: BorderStroke) {
    val sections = listOf(
        LegalSection(
            title = "OpenGem",
            body = "OpenGem is developed by Zenithrix Studios as an in-place refactor of AntiGem. " +
                "Every file changed for OpenGem carries the notice \"Modified by Zenithrix Studios — December 2026\"."
        ),
        LegalSection(
            title = "License — GNU GPL v3.0 or later",
            body = "OpenGem is free software: you can redistribute it and/or modify it under the terms of the " +
                "GNU General Public License as published by the Free Software Foundation, either version 3 of the " +
                "License, or (at your option) any later version.\n\n" +
                "OpenGem is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even " +
                "the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General " +
                "Public License for more details.\n\n" +
                "The complete license text is in the LICENSE file at the root of the source repository. " +
                "The source code is offered under GPL-3.0 §6."
        ),
        LegalSection(
            title = "Copyright notices",
            body = "Copyright (C) 2026 Santosh Kurmi — AntiGem, the codebase OpenGem is refactored from.\n" +
                "Copyright (C) 2026 Zenithrix Studios — OpenGem modifications.\n\n" +
                "Termux, Termux:API, Termux:X11, PRoot and the bundled rootfs components keep their own upstream " +
                "copyrights and licenses. Their notices are preserved in the source files and in the license files " +
                "shipped with those components."
        ),
        LegalSection(
            title = "Third-party attributions",
            body = "AndroidX, Jetpack Compose, Material Components and Material Icons — Apache License 2.0.\n" +
                "Kotlin and Kotlin Coroutines — Apache License 2.0.\n" +
                "Termux and Termux:API — GNU GPL v3.0.\n" +
                "PRoot — GNU GPL v2.0.\n" +
                "Termux:X11 — GNU GPL v3.0.\n" +
                "Eruda — MIT License.\n" +
                "VansRouter and freellmapi — MIT License (their notices and license texts are kept in " +
                "THIRD_PARTY_LICENSES.md when GemRoute adapts code from them).\n\n" +
                "The full texts and any further notices are collected in THIRD_PARTY_LICENSES.md at the repository root."
        ),
        LegalSection(
            title = "No warranty",
            body = "This program is distributed without any warranty, to the extent permitted by applicable law. " +
                "You are responsible for what you run on your device, including agents, packages and scripts you " +
                "install through OpenGem."
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Legal & licenses",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            Text(
                text = "OpenGem ${BuildConfig.VERSION_NAME} · GPL-3.0-or-later",
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(sections) { section ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = cardBorder
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = section.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = section.body,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private data class LegalSection(val title: String, val body: String)
