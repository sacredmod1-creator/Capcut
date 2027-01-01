// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

/** Screen-independent video export settings. These never resize the project or
 * upload any media; the existing exporter calculates dimensions and bitrate. */
internal enum class CreatorExportProfile(val label: String, val shortEdge: Int, val fps: Int, val note: String) {
    QUICK("Quick share",720,30,"Small transfer size"),
    SHORTS("Short-form HD",1080,30,"Balanced quality"),
    SMOOTH("Smooth motion",1080,60,"Larger file; source motion unchanged");

    fun isSelected(resolution: Int, frameRate: Int, manualMbps: Int?): Boolean =
        resolution == shortEdge && frameRate == fps && manualMbps == null

    companion object {
        /** True only for a vertical canvas within 1% of 9:16. */
        fun isVerticalShort(width: Int, height: Int): Boolean {
            if (width <= 0 || height <= 0 || height <= width) return false
            val scaled = width.toLong() * 16
            val target = height.toLong() * 9
            return kotlin.math.abs(scaled-target) * 100 <= target
        }
        fun guidance(width: Int, height: Int): String = when {
            isVerticalShort(width,height) -> "9:16 portrait canvas • ready for vertical framing"
            width <= 0 || height <= 0 -> "Canvas size unavailable"
            else -> "Keeps your ${width}×${height} canvas. For vertical shorts, set Canvas to 9:16 first."
        }
    }
}
