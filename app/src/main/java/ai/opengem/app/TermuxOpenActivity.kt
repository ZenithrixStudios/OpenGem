/*
 * OpenGem — refactored in place from AntiGem.
 * Modified by Zenithrix Studios — December 2026
 *
 * Copyright (C) 2026 Santosh Kurmi (AntiGem)
 * Copyright (C) 2026 Zenithrix Studios (OpenGem modifications)
 * Licensed under the GNU General Public License v3.0 or later; see the LICENSE file.
 */
package ai.opengem.app

import com.zenithrix.opengem.data.receiver.TermuxOpenActivity as CoreOpenActivity

/**
 * Direct ai.opengem.app.TermuxOpenActivity and TermuxUrlOpenActivity implementations: the release build's package
 * name (applicationId = "ai.opengem") is what TermuxRelocation rewrites the Linux scripts' component targets to.
 */
class TermuxOpenActivity : CoreOpenActivity()
class TermuxUrlOpenActivity : CoreOpenActivity()
