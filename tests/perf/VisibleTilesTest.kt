// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

import kotlin.math.ceil
import kotlin.random.Random

fun main() {
    var checked = 0
    fun verify(left: Float, step: Float, count: Int, width: Float) {
        val expected = (0 until count).filter { i ->
            val x = left + i * step
            x + step >= 0f && x <= width
        }
        val actual = visibleTileIndices(left, step, count, width).toList()
        check(expected == actual) { "Viewport mismatch at left=$left tile=$step count=$count width=$width: expected=$expected, actual=$actual" }
        // Source frames and waveform peaks must remain keyed to the original global tile index,
        // not to a new index starting at the viewport. Use the editor's strip quantisation.
        val sampleCount = when {
            count <= 4 -> count
            count <= 8 -> 8
            count <= 16 -> 16
            count <= 32 -> 32
            else -> 60
        }
        if (count > 0) {
            val legacyFrames = expected.map { (it.toLong() * sampleCount / count).toInt() }
            val frames = actual.map { (it.toLong() * sampleCount / count).toInt() }
            check(frames == legacyFrames)
            // The old image loop omits edge-touching tiles (a different boundary rule from video).
            val actualImage = actual.filter { i ->
                val x = left + i * step
                x + step > 0f && x < width
            }
            val expectedImage = expected.filter { i ->
                val x = left + i * step
                x + step > 0f && x < width
            }
            check(actualImage == expectedImage)
        }
        checked++
    }
    verify(-100f, 50f, 8, 100f)
    check(visibleTileIndices(-100f, 50f, 8, 100f) == 1..4)
    verify(-99.9f, 50f, 8, 99.9f)
    verify(0f, 50f, 8, 0f)
    verify(1000f, 50f, 8, 500f)
    verify(-1000f, 50f, 8, 500f)
    verify(-1_000_000f, 137.5f, 10000, 1080f)
    verify(-10f, 3f, 0, 100f)
    check(visibleTileIndices(0f, 0f, 2, 100f).isEmpty())
    check(visibleTileIndices(Float.NaN, 10f, 2, 100f).isEmpty())
    check(visibleTileIndices(0f, Float.POSITIVE_INFINITY, 2, 100f).isEmpty())
    check(visibleTileIndices(0f, 10f, 2, Float.NaN).isEmpty())
    check(visibleTileIndices(0f, 10f, 2, -1f).isEmpty())
    check(visibleTileIndices(0f, 10f, -1, 100f).isEmpty())
    val random = Random(426)
    repeat(4000) {
        val count = random.nextInt(1, 3000)
        val step = random.nextFloat() * 250f + 0.25f
        val width = random.nextFloat() * 2200f
        val left = -random.nextFloat() * count * step + random.nextFloat() * width
        verify(left, step, count, width)
    }
    // Realistic display math: 1 hour at 20x zoom, 3x density, 50dp tall filmstrip.
    // The baseline visits every tile each frame; the optimized loop visits only visible
    // tiles, plus two logarithmic searches. Count work instead of claiming device FPS.
    val step = 150f
    val tiles = ceil((3600 * 50f * 20f * 3f) / step).toInt()
    val left = -(tiles / 2) * step + 540f
    val visible = visibleTileIndices(left, step, tiles, 1080f)
    verify(left, step, tiles, 1080f)
    check(tiles == 72000 && visible.count() <= 10)
    val waveCount = 2048
    val waveStep = 1080000f / waveCount
    val waveLeft = -540000f
    verify(waveLeft, waveStep, waveCount, 1080f)
    val waveVisible = visibleTileIndices(waveLeft, waveStep, waveCount, 1080f)
    check(waveVisible.count() <= 5)
    // Extreme counts may not be iterated linearly but remain valid (including overflow-safe midpoints).
    check(visibleTileIndices(-1073741824f, 1f, Int.MAX_VALUE, 1080f).first >= 1073741700)
    println("PASS $checked exact viewport/strip/boundary comparisons; one-hour filmstrip loop $tiles -> ${visible.count()} tiles; long waveform loop $waveCount -> ${waveVisible.count()} buckets (plus logarithmic searches, not device FPS)")
}
