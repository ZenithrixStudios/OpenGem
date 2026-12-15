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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * GemRoute: a small OpenAI-compatible router on 127.0.0.1 (default port 11435).
 *
 * Endpoints:
 *   GET  /health              liveness and how many providers are configured
 *   GET  /v1/models           one model entry per configured provider
 *   POST /v1/chat/completions the request is forwarded, in provider order (one whose model matches first), to the
 *                             first provider that answers with a 2xx; a failure falls through to the next one.
 *
 * It only listens on the loopback interface, starts only from Settings → GemRoute, and stops when told to or when the
 * process ends. It never starts by itself (no boot receiver, no auto-start).
 *
 * Modified by Zenithrix Studios — December 2026
 */
object GemRouteServer {
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(300, TimeUnit.SECONDS)
            .writeTimeout(300, TimeUnit.SECONDS)
            .build()
    }

    fun isRunning(): Boolean = running.get()

    /** Starts listening; returns null on success or a human-readable reason. */
    @Synchronized
    fun start(context: Context): String? {
        if (running.get()) return null
        val app = context.applicationContext
        val port = GemRouteStore.port(app)
        return try {
            val socket = ServerSocket()
            socket.reuseAddress = true
            socket.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 50)
            serverSocket = socket
            running.set(true)
            GemRouteStore.setEnabled(app, true)
            acceptThread = Thread {
                while (running.get()) {
                    val connection = try {
                        socket.accept()
                    } catch (_: Exception) {
                        break
                    }
                    Thread { runCatching { handle(app, connection) } }.apply {
                        isDaemon = true
                        name = "gemroute-request"
                    }.start()
                }
            }.apply {
                isDaemon = true
                name = "gemroute-accept"
                start()
            }
            null
        } catch (e: Exception) {
            running.set(false)
            serverSocket = null
            "Could not listen on 127.0.0.1:$port (${e.javaClass.simpleName}: ${e.message})"
        }
    }

    @Synchronized
    fun stop() {
        running.set(false)
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        acceptThread = null
    }

    // ---------------------------------------------------------------- HTTP

    private fun handle(context: Context, socket: Socket) {
        socket.use { s ->
            s.soTimeout = 120_000
            val input = s.getInputStream().buffered()
            val requestLine = readLine(input) ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val path = parts[1].substringBefore('?').substringBefore('#')
            val headers = LinkedHashMap<String, String>()
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) headers[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
            }
            val length = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 32 * 1024 * 1024) ?: 0
            val body = if (length > 0) readBody(input, length) else ByteArray(0)

            val (code, payload) = if (method == "OPTIONS") {
                204 to ""
            } else {
                route(context, method, path, body)
            }
            writeResponse(s, code, payload)
        }
    }

    private fun route(context: Context, method: String, path: String, body: ByteArray): Pair<Int, String> = when {
        path == "/health" || path == "/" -> 200 to JSONObject()
            .put("status", "ok")
            .put("service", "gemroute")
            .put("providers", GemRouteStore.providers(context).size)
            .toString()

        method == "GET" && (path == "/v1/models" || path == "/models") -> models(context)

        method == "POST" && (path == "/v1/chat/completions" || path == "/chat/completions") -> chat(context, body)

        else -> 404 to errorBody("not found: $path")
    }

    private fun models(context: Context): Pair<Int, String> {
        val data = JSONArray()
        GemRouteStore.providers(context).forEach { provider ->
            data.put(
                JSONObject()
                    .put("id", provider.model.ifBlank { provider.name })
                    .put("object", "model")
                    .put("owned_by", provider.name)
            )
        }
        return 200 to JSONObject().put("object", "list").put("data", data).toString()
    }

    private fun chat(context: Context, body: ByteArray): Pair<Int, String> {
        val text = body.toString(Charsets.UTF_8)
        val requestedModel = runCatching { JSONObject(text).optString("model") }.getOrDefault("")
        val providers = GemRouteStore.providers(context)
        if (providers.isEmpty()) return 400 to errorBody("No providers configured. Add one in Settings → GemRoute.")
        // a provider whose model matches the request goes first; the rest keep their order as the fallback chain
        val ordered = providers.sortedByDescending { it.model.isNotBlank() && it.model == requestedModel }
        var lastError = "No provider answered."
        ordered.forEach { provider ->
            val base = provider.baseUrl.trim().trimEnd('/')
            if (base.isBlank()) {
                lastError = "${provider.name}: no base URL"
                return@forEach
            }
            val request = Request.Builder()
                .url("$base/chat/completions")
                .post(text.toRequestBody("application/json".toMediaType()))
                .apply { if (provider.apiKey.isNotBlank()) header("Authorization", "Bearer ${provider.apiKey}") }
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    val payload = response.body?.string().orEmpty()
                    if (response.isSuccessful) return 200 to payload
                    lastError = "${provider.name}: HTTP ${response.code} ${payload.take(300)}"
                }
            } catch (e: Exception) {
                lastError = "${provider.name}: ${e.javaClass.simpleName}: ${e.message}"
            }
        }
        return 502 to errorBody(lastError)
    }

    private fun errorBody(message: String): String =
        JSONObject()
            .put("error", JSONObject().put("message", message).put("type", "gemroute_error"))
            .toString()

    // ---------------------------------------------------------------- HTTP plumbing

    private fun readLine(input: InputStream): String? {
        val builder = StringBuilder()
        while (true) {
            val b = input.read()
            if (b == -1) return if (builder.isEmpty()) null else builder.toString()
            if (b == '\n'.code) return builder.toString().trimEnd('\r')
            builder.append(b.toChar())
        }
    }

    private fun readBody(input: InputStream, length: Int): ByteArray {
        val out = ByteArrayOutputStream(length)
        val buffer = ByteArray(8192)
        var remaining = length
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size, remaining))
            if (read <= 0) break
            out.write(buffer, 0, read)
            remaining -= read
        }
        return out.toByteArray()
    }

    private fun writeResponse(socket: Socket, code: Int, payload: String) {
        val bytes = payload.toByteArray(Charsets.UTF_8)
        val reason = when (code) {
            200 -> "OK"
            204 -> "No Content"
            400 -> "Bad Request"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            502 -> "Bad Gateway"
            else -> "OK"
        }
        val header = buildString {
            append("HTTP/1.1 $code $reason\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Headers: *\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        val out = socket.getOutputStream()
        out.write(header.toByteArray(Charsets.US_ASCII))
        if (bytes.isNotEmpty()) out.write(bytes)
        out.flush()
    }
}
