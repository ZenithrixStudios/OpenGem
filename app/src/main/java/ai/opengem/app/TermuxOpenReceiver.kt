/*
 * OpenGem — refactored in place from AntiGem.
 * Modified by Zenithrix Studios — December 2026
 *
 * Copyright (C) 2026 Santosh Kurmi (AntiGem)
 * Copyright (C) 2026 Zenithrix Studios (OpenGem modifications)
 * Licensed under the GNU General Public License v3.0 or later; see the LICENSE file.
 */
package ai.opengem.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zenithrix.opengem.data.receiver.TermuxOpenReceiver as CoreOpenReceiver

/**
 * Direct ai.opengem.app.TermuxOpenReceiver implementation for shell scripts (e.g., xdg-open, termux-open) targeting
 * explicit component ai.opengem.app.TermuxOpenReceiver.
 */
class TermuxOpenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        CoreOpenReceiver.handleOpen(context, intent)
    }
}
