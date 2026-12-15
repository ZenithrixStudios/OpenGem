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
package com.zenithrix.opengem.data.gemroute

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * One provider GemRoute can route a request to: an OpenAI-compatible endpoint, the key to use, and the default model.
 * Modified by Zenithrix Studios — December 2026
 */
data class GemProvider(
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val free: Boolean = true
)

/**
 * GemRoute's settings: whether the router is wanted, the loopback port, and the providers.
 * Everything lives in one SharedPreferences file (`gemroute`), never in logs.
 * Modified by Zenithrix Studios — December 2026
 */
object GemRouteStore {
    private const val FILE = "gemroute"
    const val DEFAULT_PORT = 11435

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean("enabled", false)
    fun setEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean("enabled", value).apply()
    }

    fun port(context: Context): Int = prefs(context).getInt("port", DEFAULT_PORT).let { if (it in 1024..65535) it else DEFAULT_PORT }
    fun setPort(context: Context, port: Int) {
        if (port in 1024..65535) prefs(context).edit().putInt("port", port).apply()
    }

    fun providers(context: Context): List<GemProvider> = runCatching {
        val raw = prefs(context).getString("providers", null) ?: return emptyList()
        val array = JSONArray(raw)
        (0 until array.length()).map { index ->
            val o = array.getJSONObject(index)
            GemProvider(
                name = o.optString("name"),
                baseUrl = o.optString("baseUrl"),
                apiKey = o.optString("apiKey"),
                model = o.optString("model"),
                free = o.optBoolean("free", true)
            )
        }
    }.getOrDefault(emptyList())

    fun saveProviders(context: Context, providers: List<GemProvider>) {
        val array = JSONArray()
        providers.forEach { p ->
            array.put(
                JSONObject().apply {
                    put("name", p.name)
                    put("baseUrl", p.baseUrl)
                    put("apiKey", p.apiKey)
                    put("model", p.model)
                    put("free", p.free)
                }
            )
        }
        prefs(context).edit().putString("providers", array.toString()).apply()
    }

    /** Known OpenAI-compatible providers, for the "Add provider" sheet. Keys are never preset. */
    val presets: List<GemProvider> = listOf(
        GemProvider("SambaNova", "https://api.sambanova.ai/v1", "", "Meta-Llama-3.3-70B-Instruct", free = true),
        GemProvider("Google AI Studio", "https://generativelanguage.googleapis.com/v1beta/openai", "", "gemini-2.0-flash", free = true),
        GemProvider("Groq", "https://api.groq.com/openai/v1", "", "llama-3.3-70b-versatile", free = true),
        GemProvider("Cerebras", "https://api.cerebras.ai/v1", "", "llama-3.3-70b", free = true),
        GemProvider("NVIDIA NIM", "https://integrate.api.nvidia.com/v1", "", "meta/llama-3.3-70b-instruct", free = true),
        GemProvider("GitHub Models", "https://models.inference.ai.azure.com", "", "gpt-4o-mini", free = true),
        GemProvider("Hugging Face", "https://router.huggingface.co/v1", "", "Qwen/Qwen2.5-Coder-32B-Instruct", free = true),
        GemProvider("OpenRouter (free)", "https://openrouter.ai/api/v1", "", "meta-llama/llama-3.3-70b-instruct:free", free = true),
        GemProvider("OpenRouter (paid)", "https://openrouter.ai/api/v1", "", "openai/gpt-4o-mini", free = false),
        GemProvider("Mistral", "https://api.mistral.ai/v1", "", "mistral-large-latest", free = false),
        GemProvider("OpenAI", "https://api.openai.com/v1", "", "gpt-4o-mini", free = false),
        GemProvider("Custom OpenAI-compatible", "", "", "", free = true)
    )
}
