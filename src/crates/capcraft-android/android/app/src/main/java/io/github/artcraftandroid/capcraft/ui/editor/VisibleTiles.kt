// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

/** Indices of uniform tiles with edges that intersect the horizontal viewport.
 * Binary searches use the same Float coordinates as the drawing loop, so even a
 * tile exactly on a viewport boundary keeps its original index. The caller can
 * exclude touching (rather than overlapping) tiles if desired. The work is
 * logarithmic in total tile count plus the number actually visible.
 */
internal fun visibleTileIndices(left: Float, tile: Float, count: Int, width: Float): IntRange {
    if (!left.isFinite() || !tile.isFinite() || tile <= 0f || count <= 0 || !width.isFinite() || width < 0f) return IntRange.EMPTY
    fun lowerBound(test: (Float) -> Boolean): Int {
        var lo = 0
        var hi = count
        while (lo < hi) {
            val mid = lo + (hi - lo) / 2
            if (test(left + mid * tile)) hi = mid else lo = mid + 1
        }
        return lo
    }
    val first = lowerBound { it + tile >= 0f }
    val end = lowerBound { it > width }
    return first until end
}
