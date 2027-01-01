// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.EOFException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/** Supported wire revisions. The modern protocol is stateless; the three
 *  earlier revisions use the optional-session handshake (we do not mint
 *  session IDs). Authentication remains the existing private URL capability.
 */
internal object McpWire {
    const val MODERN = "2026-07-28"
    val LEGACY = listOf("2025-11-25", "2025-06-18", "2025-03-26")
    val SUPPORTED = listOf(MODERN) + LEGACY
    const val VERSION = "io.modelcontextprotocol/protocolVersion"
    const val CLIENT_CAPABILITIES = "io.modelcontextprotocol/clientCapabilities"
    const val CLIENT_INFO = "io.modelcontextprotocol/clientInfo"
    const val SERVER_INFO = "io.modelcontextprotocol/serverInfo"
    fun serverInfo() = JSONObject().put("name","EmoCut Native MCP").put("version","0.2.0")
    fun capabilities() = JSONObject().put("tools",JSONObject().put("listChanged",false))
    fun clientMeta(name:String) = JSONObject().put(VERSION,MODERN)
        .put(CLIENT_CAPABILITIES,JSONObject()).put(CLIENT_INFO,JSONObject().put("name",name).put("version","0.2.0"))
}

/** Small dependency-free Streamable HTTP MCP server. Only loopback is bound.
 *  The secret URL capability is required for every method, including discovery.
 *  Bounded concurrent HTTP transport, serialized native project invocation; no file or shell capability.
 *  The caller supplies a project-scoped handler, not an arbitrary JSON command runner.
 */
class LocalMcpServer(private val tools: List<McpTool>, listenPort: Int = 0, private val invoke: (String, JSONObject) -> JSONObject) : AutoCloseable {
    private val random = SecureRandom()
    private val secret = ByteArray(32).also(random::nextBytes).joinToString("") { "%02x".format(it) }
    private val path = "/s/$secret/mcp"
    private val running = AtomicBoolean(true)
    private val server = ServerSocket(listenPort, 8, InetAddress.getByName("127.0.0.1"))
    private val sockets = ConcurrentHashMap.newKeySet<Socket>()
    private val invocationLock = Any()
    private val transport = ThreadPoolExecutor(4,4,0L,TimeUnit.MILLISECONDS,ArrayBlockingQueue(8),
        { task -> Thread(task,"emocut-mcp-http").apply { isDaemon=true } })
    // Only fixed diagnostic categories and counters, never URLs, names, headers or bodies.
    data class Diagnostics(val accepted:Int=0,val discovered:Int=0,val listed:Int=0,val rejected:Int=0)
    @Volatile var diagnostics = Diagnostics()
        private set
    @Synchronized private fun count(kind:String) {
        val d=diagnostics
        diagnostics=when(kind) {
            "accepted" -> d.copy(accepted=d.accepted+1)
            "discovered" -> d.copy(discovered=d.discovered+1)
            "listed" -> d.copy(listed=d.listed+1)
            else -> d.copy(rejected=d.rejected+1)
        }
    }
    val port: Int get() = server.localPort
    val url: String get() = "http://127.0.0.1:$port$path"
    val active: Boolean get() = running.get()
    private val worker = thread(start = true, isDaemon = true, name = "capcraft-mcp") {
        while (running.get()) {
            val socket = try { server.accept() } catch (_: Exception) { break }
            sockets.add(socket)
            if(!running.get()) { sockets.remove(socket); runCatching { socket.close() }; break }
            try {
                transport.execute {
                    try { socket.use { if(running.get())handle(it) } } catch (_: Exception) { /* no sensitive logging */ }
                    finally { sockets.remove(socket) }
                }
            } catch (_: java.util.concurrent.RejectedExecutionException) {
                sockets.remove(socket)
                runCatching { socket.close() }
            }
        }
    }
    override fun close() {
        if (!running.getAndSet(false)) return
        runCatching { server.close() }
        sockets.forEach { socket -> runCatching { socket.close() } }
        transport.shutdown() // A native edit already running may finish; queued handlers recheck running.
    }
    private fun line(input: BufferedInputStream, max: Int): String {
        val b = java.io.ByteArrayOutputStream()
        while (b.size() <= max) {
            val c = input.read()
            if (c < 0) throw EOFException()
            if (c == 10) return b.toString("US-ASCII").removeSuffix("\r")
            b.write(c)
        }
        throw IllegalArgumentException("Header too large")
    }
    private fun exact(input: BufferedInputStream, count: Int): ByteArray {
        val b = ByteArray(count); var off = 0
        while (off < count) {
            val n = input.read(b, off, count-off)
            if (n < 0) throw EOFException()
            off += n
        }
        return b
    }
    private fun respond(out: BufferedOutputStream, status: Int, data: JSONObject? = null, allow: String? = null) {
        val bytes = data?.toString()?.toByteArray(StandardCharsets.UTF_8) ?: ByteArray(0)
        val label = when(status) { 200 -> "OK"; 202 -> "Accepted"; 400 -> "Bad Request"; 403 -> "Forbidden"; 404 -> "Not Found"; 405 -> "Method Not Allowed"; 413 -> "Payload Too Large"; else -> "Error" }
        val headers = buildString {
            append("HTTP/1.1 $status $label\r\nConnection: close\r\nCache-Control: no-store\r\n")
            if (data != null) append("Content-Type: application/json; charset=utf-8\r\n")
            if (allow != null) append("Allow: $allow\r\n")
            append("Content-Length: ${bytes.size}\r\n\r\n")
        }
        out.write(headers.toByteArray(StandardCharsets.US_ASCII)); out.write(bytes); out.flush()
    }
    private fun error(id: Any?, code: Int, message: String, data:JSONObject?=null) = JSONObject()
        .put("jsonrpc","2.0").put("id",id ?: JSONObject.NULL)
        .put("error",JSONObject().put("code",code).put("message",message).apply { if(data!=null) put("data",data) })
    private fun result(id: Any?, value: JSONObject, modern:Boolean=false, cacheable:Boolean=false):JSONObject {
        if(modern) {
            value.put("resultType","complete")
            value.put("_meta",JSONObject().put(McpWire.SERVER_INFO,McpWire.serverInfo()))
            // Project-specific capability: never encourage a shared or persistent cache.
            if(cacheable) value.put("ttlMs",0).put("cacheScope","private")
        }
        return JSONObject().put("jsonrpc","2.0").put("id",id ?: JSONObject.NULL).put("result",value)
    }
    private fun unsupported(id:Any?,requested:String) = error(id,-32022,"Unsupported protocol version",
        JSONObject().put("supported",JSONArray(McpWire.SUPPORTED)).put("requested",requested))
    private fun headerMismatch(id:Any?) = error(id,-32020,"Missing, malformed or mismatched MCP routing header")
    private fun strictUtf8(bytes:ByteArray):String=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    private fun nameHeader(value:String?):String? {
        if(value==null || value.any { it !in ' '..'~' })return null
        if(value.startsWith("=?base64?") && value.endsWith("?=")) {
            return runCatching { strictUtf8(Base64.getDecoder().decode(value.removePrefix("=?base64?").removeSuffix("?="))) }.getOrNull()
        }
        return value
    }
    private val instructions = "EmoCut Studio is AGPL-3.0-or-later, based on CapCraft and Concat, with no warranty. " +
        "Corresponding source: https://github.com/sacredmod1-creator/Capcut. " +
        "Only the current project is accessible; discover its project_id using project_list. " +
        "Read project_get before mutations and use the current revision. Do not retry a lost write blindly. " +
        "Use effect_search for a compact page of installed native effects; inspect effect_get for parameters. " +
        "Keep the private URL secret and stop the connection when finished."
    private fun toolResult(value: JSONObject, failed: Boolean = false): JSONObject {
        val image = value.optString("image_base64")
        val content = JSONArray()
        if (image.isNotEmpty() && !failed) {
            value.remove("image_base64")
            content.put(JSONObject().put("type","image").put("mimeType","image/jpeg").put("data",image))
        }
        content.put(JSONObject().put("type","text").put("text",value.toString()))
        return JSONObject().put("content",content).put("structuredContent",value).put("isError",failed)
    }
    private fun handle(socket: Socket) {
        socket.soTimeout = 8000
        val input = BufferedInputStream(socket.getInputStream()); val out = BufferedOutputStream(socket.getOutputStream())
        try {
            val req = line(input, 2048).split(" ")
            if (req.size != 3 || !req[2].startsWith("HTTP/1.")) { respond(out,400); return }
            val headers = mutableMapOf<String,String>(); var total = 0
            while (true) {
                val h = line(input, 4096); total += h.length
                if (total > 16384 || headers.size > 64) { respond(out,400); return }
                if (h.isEmpty()) break
                val sep = h.indexOf(':'); if (sep <= 0) { respond(out,400); return }
                val key = h.substring(0,sep).lowercase(Locale.ROOT)
                if (headers.containsKey(key)) { respond(out,400); return }
                headers[key] = h.substring(sep+1).trim()
            }
            // The path is the private capability. Never accept arbitrary paths, or an origin from a web page.
            if (!running.get() || !MessageDigest.isEqual(req[1].toByteArray(),path.toByteArray())) { respond(out,404); return }
            val selfProbe=headers["x-emocut-health-probe"]=="1"
            if(!selfProbe)count("accepted")
            if (headers["origin"] != null) { if(!selfProbe)count("rejected"); respond(out,403); return }
            if (req[0] != "POST") { respond(out,405,allow="POST"); return }
            if (headers["content-type"]?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT) != "application/json") { respond(out,400); return }
            val transfer = headers["transfer-encoding"]?.lowercase(Locale.ROOT)
            val length = headers["content-length"]
            val bytes = when {
                transfer == "chunked" && length == null -> {
                    val buffer = java.io.ByteArrayOutputStream()
                    var count = 0
                    while (true) {
                        val size = line(input, 16)
                        if (!size.matches(Regex("[0-9a-fA-F]{1,8}")) || ++count > 4096) { respond(out,400); return }
                        val n = size.toLongOrNull(16) ?: run { respond(out,400); return }
                        if (n > 786432L - buffer.size()) { respond(out,413); return }
                        if (n == 0L) {
                            if (line(input, 2).isNotEmpty()) { respond(out,400); return }
                            break
                        }
                        buffer.write(exact(input,n.toInt()))
                        if (line(input, 2).isNotEmpty()) { respond(out,400); return }
                    }
                    buffer.toByteArray()
                }
                transfer == null -> {
                    val n = length?.toIntOrNull()
                    if (n == null || n < 1) { respond(out,400); return }
                    if (n > 786432) { respond(out,413); return }
                    exact(input,n)
                }
                else -> { respond(out,400); return }
            }
            val request = try { JSONObject(strictUtf8(bytes)) } catch (_: Exception) { respond(out,400,error(null,-32700,"Parse error")); return }
            val id = request.opt("id")
            val idValid = id is String || (id is Number && id.toDouble().isFinite() &&
                id.toDouble()%1.0==0.0 && kotlin.math.abs(id.toDouble())<=9_007_199_254_740_991.0)
            if (request.optString("jsonrpc") != "2.0" || request.opt("method") !is String ||
                (request.has("id") && !idValid)) { respond(out,400,error(null,-32600,"Invalid request")); return }
            val method = request.getString("method")
            if (request.has("params") && request.opt("params") !is JSONObject) { respond(out,400,error(id,-32602,"Invalid params")); return }
            val params = request.optJSONObject("params") ?: JSONObject()
            val meta = params.optJSONObject("_meta")
            val versionHeader = headers["mcp-protocol-version"]
            // The modern era must never silently downgrade on missing or mismatched metadata.
            val modern = method=="server/discover" || headers.containsKey("mcp-method") ||
                (meta?.has(McpWire.VERSION)==true) || (meta?.has(McpWire.CLIENT_CAPABILITIES)==true) ||
                versionHeader==McpWire.MODERN
            if(modern) {
                val version = meta?.opt(McpWire.VERSION) as? String
                if(version==null || versionHeader==null || headers["mcp-method"]!=method || version!=versionHeader) {
                    respond(out,400,headerMismatch(id)); return
                }
                if(version!=McpWire.MODERN) { respond(out,400,unsupported(id,version)); return }
                if(meta?.opt(McpWire.CLIENT_CAPABILITIES) !is JSONObject || (meta?.has(McpWire.CLIENT_INFO)==true && meta.opt(McpWire.CLIENT_INFO) !is JSONObject)) {
                    respond(out,400,error(id,-32602,"Invalid or missing request metadata")); return
                }
                val routingField = when(method) { "tools/call","prompts/get" -> "name"; "resources/read" -> "uri"; else -> null }
                if(routingField!=null || headers.containsKey("mcp-name")) {
                    if(routingField==null || params.opt(routingField) !is String ||
                        nameHeader(headers["mcp-name"])!=params.opt(routingField)) { respond(out,400,headerMismatch(id)); return }
                }
                // This core supports independent, synchronous JSON results only. Never
                // treat an unsupported MRTR retry as a new project mutation.
                if(params.has("inputResponses") || params.has("requestState") || params.has("task")) {
                    respond(out,400,error(id,-32602,"Unsupported request continuation")); return
                }
                // Modern transport defines no client-to-server notifications.
                if(id==null) { respond(out,400); return }
            } else {
                if(versionHeader!=null && versionHeader !in McpWire.LEGACY) {
                    respond(out,400,unsupported(id,versionHeader)); return
                }
                if(id==null) {
                    // Retain the old handshake notifications, but never let a notification edit.
                    if(method=="notifications/initialized" || method=="notifications/cancelled") respond(out,202) else respond(out,400)
                    return
                }
                if(params.has("task") || params.has("inputResponses") || params.has("requestState")) {
                    respond(out,400,error(id,-32602,"Unsupported request continuation")); return
                }
            }
            val response = when(method) {
                "initialize" -> if(modern) { respond(out,404,error(id,-32601,"Method not found")); return }
                    else {
                        // Old clients and the old tunnel probe may omit the version.
                        // Known requested revisions are echoed; unknown versions offer the newest
                        // supported handshake version instead of incorrectly always choosing 2025-03-26.
                        val requested = params.opt("protocolVersion")
                        if(requested!=null && requested !is String) { respond(out,400,error(id,-32602,"Invalid protocol version")); return }
                        val negotiated = if(requested==null) McpWire.LEGACY.last()
                            else if(requested is String && requested in McpWire.LEGACY) requested else McpWire.LEGACY.first()
                        result(id,JSONObject().put("protocolVersion",negotiated).put("serverInfo",McpWire.serverInfo())
                            .put("capabilities",McpWire.capabilities()).put("instructions",instructions))
                    }
                "server/discover" -> result(id,JSONObject().put("supportedVersions",JSONArray(McpWire.SUPPORTED))
                    .put("capabilities",McpWire.capabilities()).put("instructions",instructions),modern=true,cacheable=true)
                "ping" -> if(modern) { respond(out,404,error(id,-32601,"Method not found"));return } else result(id,JSONObject())
                "tools/list" -> {
                    if(params.has("cursor")) { respond(out,400,error(id,-32602,"No further tool pages")); return }
                    result(id,JSONObject().put("tools",JSONArray(tools.map { it.json() })),modern,cacheable=modern)
                }
                "tools/call" -> {
                    val name = params.opt("name") as? String
                    val tool = tools.firstOrNull { it.name == name }
                    val args = params.optJSONObject("arguments") ?: JSONObject()
                    if (tool == null) error(id,-32602,"Unknown tool")
                    else try {
                        if (params.has("arguments") && params.opt("arguments") !is JSONObject) throw IllegalArgumentException("Arguments must be an object")
                        tool.validate(args)
                        check(running.get()) { "Connection stopped" }
                        // Slow native work must not starve transport discovery, and all project calls
                        // remain serialized with a fresh revocation check inside the lock.
                        val value=synchronized(invocationLock) {
                            check(running.get()) { "Connection stopped" }
                            invoke(tool.name,args)
                        }
                        result(id,toolResult(value),modern)
                    } catch (e: Exception) {
                        // Avoid leaking absolute paths, stack traces or tokens.
                        val publicMessage = if(e is McpProblem) e.message ?: "Edit rejected" else if(e is IllegalArgumentException) "Invalid tool arguments" else "Operation failed; inspect the app"
                        result(id,toolResult(JSONObject().put("message",publicMessage),true),modern)
                    }
                }
                else -> if(modern) { respond(out,404,error(id,-32601,"Method not found"));return } else error(id,-32601,"Method not found")
            }
            if(!selfProbe && response.has("result")) {
                if(method=="initialize" || method=="server/discover") count("discovered")
                if(method=="tools/list") count("listed")
            }
            respond(out,200,response)
        } catch (_: Exception) { runCatching { respond(out,400) } }
    }
}

class McpProblem(message: String) : RuntimeException(message)
data class McpTool(val name: String, val description: String, val properties: JSONObject, val required: List<String>,
                   val readOnly:Boolean=false) {
    fun json() = JSONObject().put("name",name).put("description",description)
        .put("annotations",JSONObject().put("readOnlyHint",readOnly).put("openWorldHint",false).apply {
            // Never classify a state-changing operation as idempotent or read-only.
            if(!readOnly) put("destructiveHint",true).put("idempotentHint",false)
        })
        .put("inputSchema",JSONObject().put("type","object").put("additionalProperties",false).put("properties",properties).put("required",JSONArray(required)))
    fun validate(args: JSONObject) {
        required.forEach { if(!args.has(it) || args.isNull(it)) throw McpProblem("Missing $it") }
        for (key in args.keys()) {
            val spec = properties.optJSONObject(key) ?: throw McpProblem("Unknown field $key")
            val v = args.get(key)
            val type = spec.getString("type")
            val valid = when(type) {
                "string" -> v is String && v.length <= spec.optInt("maxLength",65536)
                "boolean" -> v is Boolean
                "integer" -> v is Number && v.toDouble().isFinite() && v.toDouble() % 1.0 == 0.0
                "number" -> v is Number && v.toDouble().isFinite()
                "object" -> v is JSONObject
                "array" -> v is JSONArray && v.length() <= spec.optInt("maxItems",64)
                else -> false
            }
            if(!valid) throw McpProblem("Invalid $key")
            if(v is Number && (v.toDouble() < spec.optDouble("minimum",-Double.MAX_VALUE) || v.toDouble() > spec.optDouble("maximum",Double.MAX_VALUE))) throw McpProblem("Out of range: $key")
            spec.optJSONArray("enum")?.let { values -> if ((0 until values.length()).none { values.get(it) == v }) throw McpProblem("Invalid $key") }
        }
    }
}
