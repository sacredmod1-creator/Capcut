// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import java.net.URI
import java.net.HttpURLConnection
import java.nio.charset.StandardCharsets
import org.json.JSONObject

/** No tokens are persisted. Only a manually supplied Cloudflare Quick Tunnel origin is accepted. */
object QuickTunnel {
    private val origin = Regex("^https://[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.trycloudflare\\.com/?$")
    private val capability = Regex("^/s/[0-9a-f]{64}/mcp$")
    fun endpoint(publicOrigin: String, localUrl: String): String? {
        val base = publicOrigin.trim()
        if (!origin.matches(base)) return null
        val local = runCatching { URI(localUrl) }.getOrNull() ?: return null
        if (local.scheme != "http" || local.host != "127.0.0.1" || local.port !in 1..65535 ||
            local.rawQuery != null || local.rawFragment != null || local.userInfo != null ||
            !capability.matches(local.rawPath ?: "")) return null
        return base.trimEnd('/') + local.rawPath
    }

    fun command(port: Int): String {
        require(port in 1..65535)
        return "cloudflared tunnel --url http://127.0.0.1:$port --protocol http2"
    }

    /** Explicit read-only handshake. Refuse redirects so the capability cannot be forwarded. */
    fun check(publicOrigin: String, localUrl: String): Boolean {
        val url = endpoint(publicOrigin, localUrl) ?: return false
        return runCatching {
            val c = URI(url).toURL().openConnection() as HttpURLConnection
            try {
                c.instanceFollowRedirects = false
                c.connectTimeout = 7000
                c.readTimeout = 7000
                c.requestMethod = "POST"
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("Accept", "application/json")
                val request = """{"jsonrpc":"2.0","id":1,"method":"initialize","params":{}}""".toByteArray(StandardCharsets.UTF_8)
                c.setFixedLengthStreamingMode(request.size)
                c.outputStream.use { it.write(request) }
                if (c.responseCode != 200) false else {
                    val bytes = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(1024)
                    c.inputStream.use { input ->
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            if (bytes.size() + n > 16384) return@runCatching false
                            bytes.write(buffer, 0, n)
                        }
                    }
                    val response = JSONObject(bytes.toString("UTF-8"))
                    response.optInt("id") == 1 &&
                        response.optJSONObject("result")?.optJSONObject("serverInfo")?.optString("name") == "EmoCut Native MCP"
                }
            } finally { c.disconnect() }
        }.getOrDefault(false)
    }
}
