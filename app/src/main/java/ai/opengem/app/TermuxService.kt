/*
 * OpenGem — refactored in place from AntiGem.
 * Modified by Zenithrix Studios — December 2026
 *
 * Copyright (C) 2026 Santosh Kurmi (AntiGem)
 * Copyright (C) 2026 Zenithrix Studios (OpenGem modifications)
 * Licensed under the GNU General Public License v3.0 or later; see the LICENSE file.
 */
package ai.opengem.app

import com.zenithrix.opengem.data.service.OpenGemService

/**
 * Direct ai.opengem.app.TermuxService implementation for shell commands (e.g., termux-wake-lock,
 * termux-wake-unlock) targeting explicit component ai.opengem.app.TermuxService.
 */
class TermuxService : OpenGemService()
