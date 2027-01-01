// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import kotlin.math.abs

/** A real native clip key. Ease is the incoming segment's cubic timing curve. */
internal data class MotionGraphKey(val property: String, val at: Double, val value: Double, val ease: List<Double>)
internal data class MotionGraphSegment(val from: MotionGraphKey, val to: MotionGraphKey)

/** Resolve graph edits on each property independently. No implicit key creation or retiming. */
internal object MotionGraphPlanner {
    // Match concat-project::KEY_EPSILON so the UI chooses an existing key
    // without changing its time or confusing two properties at one moment.
    const val NEAR = 0.002
    val propertyLabels = linkedMapOf(
        "scale" to "Scale", "offsetX" to "Position X", "offsetY" to "Position Y",
        "rotation" to "Rotation", "opacity" to "Opacity", "volume" to "Volume",
        "maskX" to "Mask X", "maskY" to "Mask Y", "maskWidth" to "Mask Width",
        "maskHeight" to "Mask Height", "maskRotation" to "Mask Rotation",
        "maskRoundness" to "Mask Roundness", "maskFeather" to "Mask Feather"
    )

    private fun tracks(keys: List<MotionGraphKey>): Map<String, List<MotionGraphKey>> =
        keys.filter {
            it.property in propertyLabels && it.at.isFinite() && it.at in 0.0..1.0 &&
                it.value.isFinite() && it.ease.size == 4 && it.ease.all(Double::isFinite)
        }.groupBy { it.property }.mapValues { (_, run) -> run.sortedBy { it.at } }

    fun properties(keys: List<MotionGraphKey>): List<String> {
        val runs = tracks(keys)
        return propertyLabels.keys.filter { property ->
            runs[property]?.zipWithNext()?.any { (a, b) -> b.at - a.at > NEAR } == true
        }
    }

    /** At an exact interior key select its incoming segment; at a first key use
     * the outgoing segment. Between keys select the segment containing the
     * playhead. A property without two keys in range is not changed. */
    fun segments(keys: List<MotionGraphKey>, at: Double, property: String?): List<MotionGraphSegment> {
        if (!at.isFinite() || at !in 0.0..1.0) return emptyList()
        val runs = tracks(keys)
        return propertyLabels.keys.filter { property == null || it == property }.mapNotNull { name ->
            val run = runs[name] ?: return@mapNotNull null
            if (run.size < 2 || at < run.first().at - NEAR || at > run.last().at + NEAR) return@mapNotNull null
            val nearest = run.indices.filter { abs(run[it].at - at) <= NEAR }.minByOrNull { abs(run[it].at - at) }
            val end = when {
                nearest == 0 -> 1
                nearest != null -> nearest
                else -> run.indexOfFirst { it.at > at }
            }
            if (end !in 1 until run.size) return@mapNotNull null
            val a = run[end - 1]; val b = run[end]
            if (b.at - a.at <= NEAR) null else MotionGraphSegment(a, b)
        }
    }

    fun commonEase(segments: List<MotionGraphSegment>): DoubleArray? {
        val first = segments.firstOrNull()?.to?.ease ?: return null
        return first.toDoubleArray().takeIf { p ->
            segments.all { item -> p.indices.all { abs(p[it] - item.to.ease[it]) < 0.005 } }
        }
    }
}
