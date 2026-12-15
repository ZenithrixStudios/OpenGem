/*
 * OpenGem — refactored in place from AntiGem.
 * Modified by Zenithrix Studios — December 2026
 *
 * Copyright (C) 2026 Santosh Kurmi (AntiGem)
 * Copyright (C) 2026 Zenithrix Studios (OpenGem modifications)
 * Licensed under the GNU General Public License v3.0 or later; see the LICENSE file.
 */
package com.zenithrix.opengem.ui.onboarding

import androidx.compose.runtime.Composable
import com.zenithrix.opengem.data.updater.AppUpdateInfo
import com.zenithrix.opengem.ui.chat.ChatViewModel

/**
 * The first-launch page: the single "Get Started" screen that replaced the old multi-step setup. It is shown until
 * [FirstSetup.done] is true, and Settings → About → Get Started opens it again through [FirstSetup.replay].
 *
 * [viewModel] is kept in the signature for MainActivity (the page does not need the chat state).
 * [updateInfo]: a newer app version, shown as a card on the page; [onOpenUpdate] opens the update dialog.
 * [onFinished]: the page is done, with where the local environment stands (null: not chosen yet).
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun OnboardingHost(
    viewModel: ChatViewModel,
    updateInfo: AppUpdateInfo?,
    onOpenUpdate: () -> Unit,
    onFinished: (FirstSetup.Linux?) -> Unit
) {
    GetStartedScreen(
        updateInfo = updateInfo,
        onOpenUpdate = onOpenUpdate,
        onFinished = onFinished
    )
}
