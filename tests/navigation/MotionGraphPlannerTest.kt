// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

fun main() {
    val linear = listOf(0.0, 0.0, 1.0, 1.0)
    val easeIn = listOf(0.42, 0.0, 1.0, 1.0)
    val easeOut = listOf(0.0, 0.0, 0.58, 1.0)
    fun key(p: String, at: Double, value: Double, ease: List<Double> = linear) = MotionGraphKey(p, at, value, ease)
    val keys = listOf(
        key("scale", 0.0, 1.0), key("scale", 0.4, 1.3, easeIn), key("scale", 1.0, 2.0, easeOut),
        key("rotation", 0.2, 0.0), key("rotation", 0.65, 60.0, easeOut),
        key("opacity", 0.1, 1.0),
        key("maskX", 0.7, 0.0), key("maskX", 0.9, 25.0, linear)
    )
    check(MotionGraphPlanner.properties(keys.reversed()) == listOf("scale","rotation","maskX"))
    val at = 0.31
    val all = MotionGraphPlanner.segments(keys, at, null)
    check(all.map { it.to.property } == listOf("scale","rotation"))
    check(all.map { it.to.at } == listOf(0.4,0.65))
    check(all.map { it.to.value } == listOf(1.3,60.0))
    check(MotionGraphPlanner.commonEase(all) == null)
    val scale = MotionGraphPlanner.segments(keys, at, "scale").single()
    check(scale.from.at == 0.0 && scale.to.at == 0.4 && scale.to.value == 1.3)
    check(MotionGraphPlanner.commonEase(listOf(scale))!!.toList() == easeIn)
    val rot = MotionGraphPlanner.segments(keys, at, "rotation").single()
    check(rot.from.at == 0.2 && rot.to.at == 0.65)
    check(MotionGraphPlanner.commonEase(listOf(rot))!!.toList() == easeOut)
    check(MotionGraphPlanner.segments(keys, at, "opacity").isEmpty())
    check(MotionGraphPlanner.segments(keys, at, "maskX").isEmpty())
    check(MotionGraphPlanner.segments(keys, -0.1, null).isEmpty())
    check(MotionGraphPlanner.segments(keys, 1.1, null).isEmpty())
    check(MotionGraphPlanner.segments(keys, Double.NaN, null).isEmpty())
    check(MotionGraphPlanner.segments(keys, 0.4, "scale").single().to.at == 0.4)
    check(MotionGraphPlanner.segments(keys, 0.3999, "scale").single().to.at == 0.4)
    check(MotionGraphPlanner.segments(keys, 0.401, "scale").single().to.at == 0.4)
    check(MotionGraphPlanner.segments(keys, 0.45, "scale").single().to.at == 1.0)
    check(MotionGraphPlanner.segments(keys, 0.0, "scale").single().to.at == 0.4)
    check(MotionGraphPlanner.segments(keys, 0.65, "rotation").single().to.at == 0.65)
    check(MotionGraphPlanner.segments(keys, 0.9, "rotation").isEmpty())
    check(MotionGraphPlanner.segments(keys, 1.0, "scale").single().to.at == 1.0)
    check(MotionGraphPlanner.segments(keys, 0.8, "maskX").single().to.property == "maskX")
    check(MotionGraphPlanner.segments(keys, 0.8, null).map { it.to.at } == listOf(1.0,0.9))
    val invalid = listOf(key("scale",0.3,1.0),key("scale",0.301,2.0),
        key("rotation",0.1,Double.NaN),key("rotation",0.4,0.0),key("unknown",0.0,0.0),key("unknown",0.9,1.0))
    check(MotionGraphPlanner.properties(invalid).isEmpty())
    check(MotionGraphPlanner.segments(invalid,0.3,null).isEmpty())
    check(MotionGraphPlanner.segments(keys,0.31,"unknown").isEmpty())
    check(MotionGraphPlanner.commonEase(emptyList()) == null)
    // Preserve input keys and original values after any amount of planning.
    check(keys[1] == key("scale",0.4,1.3,easeIn))
    println("PASS 29 per-property motion graph checks: mixed curves, active segment selection, endpoints, mask tracks, non-target isolation")
}
