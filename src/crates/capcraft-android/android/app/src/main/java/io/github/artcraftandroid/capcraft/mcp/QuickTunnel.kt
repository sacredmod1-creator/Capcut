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
                c.setRequestProperty("Accept", "application/json, text/event-stream")
                c.setRequestProperty("MCP-Protocol-Version", McpWire.MODERN)
                c.setRequestProperty("Mcp-Method", "server/discover")
                val request = JSONObject().put("jsonrpc","2.0").put("id",1)
                    .put("method","server/discover").put("params", JSONObject().put("_meta",McpWire.clientMeta("EmoCut Tunnel Probe")))
                    .toString().toByteArray(StandardCharsets.UTF_8)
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
                    validDiscovery(response)
                }
            } finally { c.disconnect() }
        }.getOrDefault(false)
    }
    internal fun validDiscovery(response:JSONObject):Boolean {
        val result=response.optJSONObject("result") ?: return false
        val versions=result.optJSONArray("supportedVersions") ?: return false
        return response.opt("id")==1 && response.optString("jsonrpc")=="2.0" &&
            result.optString("resultType")=="complete" &&
            (0 until versions.length()).any { versions.optString(it)==McpWire.MODERN } &&
            result.optJSONObject("_meta")?.optJSONObject(McpWire.SERVER_INFO)?.optString("name")=="EmoCut Native MCP" &&
            result.optJSONObject("capabilities")?.optJSONObject("tools")!=null
    }
}

/** Explicit clipboard exports; the URL is a capability, not public metadata. */
object McpClientConfig {
    private val remote=Regex("^https://[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.trycloudflare\\.com/s/[0-9a-f]{64}/mcp$")
    private fun validate(url:String):String { require(remote.matches(url)){"Invalid private MCP endpoint"}; return url }
    fun httpJson(url:String):String=JSONObject().put("mcpServers",JSONObject().put("emocut",
        JSONObject().put("type","http").put("url",validate(url)))).toString(2)
    fun openAiToolJson(url:String):String=JSONObject().put("type","mcp").put("server_label","emocut")
        .put("server_url",validate(url)).put("require_approval","always").toString(2)
}
