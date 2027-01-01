// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

/** UI-thread generation guard for asynchronous native playback starts.
 * A completion from before Pause/Scrub must not bring playback back. */
internal class PlaybackGate {
    private var generation=0L
    var pending=false
        private set
    fun begin():Long {pending=true;generation++;return generation}
    fun cancel(){generation++;pending=false}
    fun complete(token:Long):Boolean {
        if(token!=generation||!pending)return false
        pending=false
        return true
    }
}
