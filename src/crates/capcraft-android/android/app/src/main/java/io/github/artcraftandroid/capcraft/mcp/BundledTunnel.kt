// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * A scoped daemon lifetime; only an explicit foreground user action creates it.
 * Never returns a capability until an HTTPS discovery reaches the real local server.
 * Does not retain, expose, or write daemon logs.
 */
class BundledTunnel(
    private val localUrl: String,
    private val spawn: () -> Process,
    private val probe: (String, String) -> Boolean = QuickTunnel::check,
    private val timeoutMs: Long = 90_000,
    private val lifetimeMs: Long = 30 * 60_000,
) : RemoteTunnel {
    data class Snapshot(val status: String, val url: String? = null)
    @Volatile override var snapshot = Snapshot("Not started")
        private set
    private val started = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)
    @Volatile private var process: Process? = null
    @Volatile private var origin: String? = null
    @Volatile private var ready = false
    @Volatile private var lastProbe = 0L
    @Volatile private var everVerified = false
    @Volatile private var startedAtNanos = 0L
    override val remainingMs:Long get() {
        val began=startedAtNanos
        return if(began==0L || closed.get())0L
        else (lifetimeMs-(System.nanoTime()-began)/1_000_000).coerceAtLeast(0L)
    }

    override fun start() {
        if (closed.get() || !started.compareAndSet(false, true)) return
        snapshot = Snapshot("Starting Cloudflare…")
        thread(name = "emocut-tunnel-launch", isDaemon = true) {
            val child = try { spawn() } catch (_: Exception) {
                if (!closed.get()) snapshot = Snapshot("Bundled daemon could not start. Check this build and network.")
                return@thread
            }
            process = child
            if (closed.get()) { terminate(child); return@thread }
            thread(name = "emocut-tunnel-output", isDaemon = true) {
                try {
                    child.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            if (origin == null) {
                                val candidate = findOrigin(line)
                                if (candidate != null && QuickTunnel.endpoint(candidate, localUrl) != null) origin = candidate
                            }
                        }
                    }
                } catch (_: Exception) { }
            }
            val began = System.nanoTime()
            startedAtNanos = began
            try {
                while (!closed.get() && child.isAlive) {
                    val elapsed = (System.nanoTime() - began) / 1_000_000
                    if (elapsed >= lifetimeMs) {
                        snapshot = Snapshot("Temporary tunnel expired. Stop and start a new connection.")
                        break
                    }
                    if (!everVerified && elapsed >= timeoutMs) {
                        snapshot = Snapshot("Cloudflare did not connect in time. Stop, check internet and retry.")
                        break
                    }
                    val host = origin
                    if (host != null && (!ready || elapsed - lastProbe >= 15_000)) {
                        if (!ready) publish(Snapshot("Verifying secure MCP link…"))
                        val ok = probe(host, localUrl) && child.isAlive
                        lastProbe = elapsed
                        ready = ok
                        if (ok) { everVerified = true; publish(Snapshot("Connected • verified", QuickTunnel.endpoint(host, localUrl))) }
                        else publish(Snapshot("Waiting for Cloudflare…"))
                    }
                    Thread.sleep(if (ready) 1000 else 500)
                }
                if (!closed.get() && !child.isAlive) snapshot = Snapshot("Tunnel disconnected. Stop and start again.")
            } catch (_: Exception) {
                if (!closed.get()) snapshot = Snapshot("Tunnel stopped unexpectedly. Start again.")
            } finally { terminate(child); process = null; origin = null; startedAtNanos=0L }
        }
    }
    @Synchronized private fun publish(value: Snapshot) {
        if (!closed.get()) snapshot = value
    }
    @Synchronized override fun close() {
        closed.set(true)
        snapshot = Snapshot("Stopped")
        origin = null
        process?.let(::terminate)
    }
    private fun terminate(child: Process) {
        runCatching { child.destroy() }
        if (child.isAlive) runCatching { child.destroyForcibly() }
    }
    companion object {
        private val host = Regex("https://[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.trycloudflare\\.com(?=\\s|\\||\"|$)")
        fun findOrigin(line: String): String? = host.find(line)?.value
    }
}
