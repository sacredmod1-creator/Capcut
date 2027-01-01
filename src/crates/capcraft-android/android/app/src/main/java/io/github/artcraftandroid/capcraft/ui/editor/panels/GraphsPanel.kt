package io.github.artcraftandroid.capcraft.ui.editor.panels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

/** A key's approach curve: a CSS timing function's control points, x1, y1, x2, y2. */
private class Graph(val name: String, val points: DoubleArray)

private val GRAPHS = listOf(
    Graph("Linear", doubleArrayOf(0.0, 0.0, 1.0, 1.0)),
    Graph("Ease in", doubleArrayOf(0.42, 0.0, 1.0, 1.0)),
    Graph("Ease out", doubleArrayOf(0.0, 0.0, 0.58, 1.0)),
    Graph("Ease in-out", doubleArrayOf(0.42, 0.0, 0.58, 1.0)),
    Graph("Rush", doubleArrayOf(0.8, 0.0, 0.2, 1.0)),
    Graph("Glide", doubleArrayOf(0.1, 0.6, 0.3, 1.0)),
    Graph("Overshoot", doubleArrayOf(0.34, 1.56, 0.64, 1.0)),
    Graph("Wind-up", doubleArrayOf(0.36, -0.4, 0.64, 1.0)),
    Graph("Elastic", doubleArrayOf(0.5, -0.6, 0.5, 1.6)),
)

/** Shape each animated property independently, or the active segments of all properties. */
@Composable
fun GraphsPanel(vm: EditorViewModel) {
    val clip = vm.selectedClip ?: run { vm.panel = null; return }
    val keys: List<MotionGraphKey> = remember(clip.json) {
        val array = vm.clipJson(clip.id)?.optJSONArray("keys") ?: JSONArray()
        (0 until array.length()).mapNotNull { i ->
            array.optJSONObject(i)?.let { key ->
                MotionGraphKey(key.optString("property"), key.optDouble("at"), key.optDouble("value"), easeOf(key).toList())
            }
        }
    }
    val at = (vm.playhead - clip.startUs).toDouble() / clip.durationUs.coerceAtLeast(1)
    val properties = remember(keys) { MotionGraphPlanner.properties(keys) }
    var selectedProperty by remember(clip.id) { mutableStateOf<String?>(null) }
    // A concurrently removed key track must not silently broaden a selected property to all.
    val property = selectedProperty
    val targets = remember(keys, at, property) { MotionGraphPlanner.segments(keys, at, property) }
    val current = MotionGraphPlanner.commonEase(targets)
    val targetIdentity = targets.map { it.to.property to it.to.at }

    fun apply(g: Graph) {
        // Preserve exact property, value and key time; set only the easing, in
        // one native undoable batch. Do not modify unanimated properties.
        val batch = JSONArray()
        targets.forEach { seg ->
            val k = seg.to
            batch.put(JSONObject().put("op", "setClipKey").put("clipId", clip.id).put("property", k.property)
                .put("at", k.at).put("value", k.value)
                .put("ease", JSONArray().apply { g.points.forEach { put(it) } }))
        }
        if (batch.length() > 0) vm.edit { applyBatch(batch.toString()) }
    }

    var custom by remember(clip.id, property, targetIdentity) {
        mutableStateOf(current != null && GRAPHS.none { g -> g.points.indices.all { abs(g.points[it] - current[it]) < 0.005 } })
    }
    PanelFrame("Graphs", vm, height = if (custom) 390.dp else 284.dp) {
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            val choices = listOf<String?>(null) + properties
            choices.forEach { id ->
                val on = id == property
                Text(
                    id?.let { MotionGraphPlanner.propertyLabels[it] } ?: "All properties",
                    modifier = Modifier.padding(end = 6.dp)
                        .background(if (on) Palette.CardPressed else Palette.Card)
                        .clickable { selectedProperty = id }.padding(horizontal = 12.dp, vertical = 10.dp),
                    style = Type.Small.copy(color = if (on) Palette.Accent else Palette.Text)
                )
            }
        }
        if (targets.isEmpty()) {
            Text(
                "Add two keyframes for a property, then move the playhead between them to shape its motion.",
                style = Type.Small,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            return@PanelFrame
        }
        Text(
            if (property == null) "${targets.size} active property segments" else "Editing ${MotionGraphPlanner.propertyLabels[property]} only",
            style = Type.Small, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp)) {
            ChoiceTile("Custom", custom, onClick = { custom = true }, size = 56.dp) { GraphGlyph(current ?: GRAPHS[0].points) }
            GRAPHS.forEach { g ->
                val on = !custom && current != null && g.points.indices.all { abs(g.points[it] - current[it]) < 0.005 }
                ChoiceTile(g.name, on, onClick = {
                    custom = false
                    apply(g)
                }, size = 56.dp) { GraphGlyph(g.points) }
            }
        }
        if (custom) {
            // Cancel an in-flight drag when the playhead moves to a different
            // segment or the selected property changes.
            androidx.compose.runtime.key(property, targetIdentity) {
                CurveEditor(current ?: GRAPHS[3].points) { points -> apply(Graph("Custom", points)) }
            }
        } else {
            Text(
                if (current == null) "Mixed curves. Choose a preset to update only the active selected segments."
                else "Only easing changes; keyframe times, values and other properties stay intact.",
                style = Type.Small,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * A curve of one's own: time across, progress up, its two handles (the timing function's control
 * points) dragged anywhere across and a little past either end up and down; the curve is set as the
 * finger lifts.
 */
@Composable
private fun CurveEditor(start: DoubleArray, onSet: (DoubleArray) -> Unit) {
    var points by remember(start.toList()) { mutableStateOf(start.copyOf()) }
    val set by rememberUpdatedState(onSet)
    // progress runs from -0.6 to 1.6 up the square, so a curve may overshoot either end
    fun y(v: Double, h: Float) = h * (1.6f - v.toFloat()) / 2.2f
    fun v(y: Float, h: Float) = (1.6 - y / h * 2.2).coerceIn(-0.6, 1.6)
    Canvas(
        Modifier.fillMaxWidth().height(110.dp).padding(horizontal = 40.dp, vertical = 4.dp).background(Color(0xFF2A2A2A)).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                // the handle nearer the finger
                val first = Offset(points[0].toFloat() * w, y(points[1], h))
                val second = Offset(points[2].toFloat() * w, y(points[3], h))
                val which = if ((down.position - first).getDistance() <= (down.position - second).getDistance()) 0 else 2
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    val next = points.copyOf()
                    next[which] = (change.position.x / w).toDouble().coerceIn(0.0, 1.0)
                    next[which + 1] = v(change.position.y, h)
                    points = next
                    change.consume()
                }
                set(points)
            }
        },
    ) {
        val w = size.width
        val h = size.height
        drawLine(Color(0x33FFFFFF), Offset(0f, y(0.0, h)), Offset(w, y(0.0, h)), 1.dp.toPx())
        drawLine(Color(0x33FFFFFF), Offset(0f, y(1.0, h)), Offset(w, y(1.0, h)), 1.dp.toPx())
        val a = Offset(0f, y(0.0, h))
        val b = Offset(w, y(1.0, h))
        val c1 = Offset(points[0].toFloat() * w, y(points[1], h))
        val c2 = Offset(points[2].toFloat() * w, y(points[3], h))
        drawLine(Color(0x88FFFFFF), a, c1, 1.dp.toPx())
        drawLine(Color(0x88FFFFFF), b, c2, 1.dp.toPx())
        drawPath(Path().apply { moveTo(a.x, a.y); cubicTo(c1.x, c1.y, c2.x, c2.y, b.x, b.y) }, Palette.Text, style = Stroke(2.dp.toPx()))
        drawCircle(Palette.Accent, 7.dp.toPx(), c1)
        drawCircle(Palette.Accent, 7.dp.toPx(), c2)
    }
}

/** A key's curve as stored: four numbers, or one of the older names. */
private fun easeOf(key: JSONObject): DoubleArray {
    key.optJSONArray("ease")?.let { a -> if (a.length() == 4) return DoubleArray(4) { a.optDouble(it) } }
    return when (key.optString("ease")) {
        "in" -> GRAPHS[1].points
        "out" -> GRAPHS[2].points
        "inOut" -> GRAPHS[3].points
        else -> GRAPHS[0].points
    }
}

/** The curve drawn in a tile: time across, progress up. */
@Composable
private fun GraphGlyph(p: DoubleArray) {
    Canvas(Modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        // leave room for curves that overshoot either end
        fun y(v: Double) = (h * 0.8f - v.toFloat() * h * 0.6f)
        val path = Path().apply {
            moveTo(0f, y(0.0))
            cubicTo(p[0].toFloat() * w, y(p[1]), p[2].toFloat() * w, y(p[3]), w, y(1.0))
        }
        drawLine(Color(0x44FFFFFF), Offset(0f, y(0.0)), Offset(w, y(0.0)), 1.dp.toPx())
        drawLine(Color(0x44FFFFFF), Offset(0f, y(1.0)), Offset(w, y(1.0)), 1.dp.toPx())
        drawPath(path, Palette.Text, style = Stroke(1.8.dp.toPx()))
    }
}
