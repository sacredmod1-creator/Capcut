// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

/** Bounds queued decoder calls during fast timeline drags and avoids repeated failed decodes. */
internal class ThumbRequestGate(
    private val maxPending: Int = 24,
    private val retryMs: Long = 3000,
    private val maxFailed: Int = 128,
) {
    init { require(maxPending > 0 && retryMs >= 0 && maxFailed > 0) }
    private val pending = HashSet<String>()
    private val failed = LinkedHashMap<String, Long>()
    @Synchronized fun tryStart(key: String, nowMs: Long): Boolean {
        if (key in pending || pending.size >= maxPending) return false
        val retryAt = failed[key]
        if (retryAt != null && retryAt > nowMs) return false
        failed.remove(key)
        pending.add(key)
        return true
    }
    @Synchronized fun finish(key: String, success: Boolean, nowMs: Long) {
        if (!pending.remove(key)) return
        if (success) failed.remove(key)
        else {
            failed.remove(key)
            failed[key] = nowMs + retryMs
            while (failed.size > maxFailed) failed.remove(failed.entries.first().key)
        }
    }
}
