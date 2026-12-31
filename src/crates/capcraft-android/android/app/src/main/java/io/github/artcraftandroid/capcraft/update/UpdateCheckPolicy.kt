// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.update

/** Monotonic, process-local policy. A new cold launch never inherits an old throttle/dismissal. */
internal class UpdateCheckPolicy {
    companion object {
        const val MIN_CHECK_GAP_MS = 20_000L
        const val HOME_CHECK_INTERVAL_MS = 90_000L
        const val LATER_REMINDER_MS = 30 * 60_000L
    }

    private var lastStart: Long? = null
    private var checking = false
    private var dismissedCode = 0L
    private var dismissedAt = 0L

    fun start(now: Long, manual: Boolean): Boolean {
        if (checking) return false
        val last = lastStart
        if (!manual && last != null && now >= last && now - last < MIN_CHECK_GAP_MS) return false
        checking = true
        lastStart = now
        return true
    }

    fun finish() { checking = false }

    fun dismiss(code: Long, now: Long) {
        dismissedCode = code
        dismissedAt = now
    }

    fun shouldOffer(code: Long, now: Long, manual: Boolean): Boolean =
        manual || code > dismissedCode || now < dismissedAt || now - dismissedAt >= LATER_REMINDER_MS
}
