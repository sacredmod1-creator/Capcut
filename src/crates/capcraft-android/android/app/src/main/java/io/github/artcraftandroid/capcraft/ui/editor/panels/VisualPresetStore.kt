// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import io.github.artcraftandroid.capcraft.core.PackageInfo
import org.json.JSONArray

/** Local private preferences, separate from Favorites and the existing Adjust presets. */
object VisualPresetStore {
    private const val FILE = "emocut-visual-presets-v1"
    private const val PRESETS = "presets"
    val version = mutableIntStateOf(0)
    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    fun all(context: Context): List<VisualPreset> = VisualPresets.decode(runCatching { prefs(context).getString(PRESETS, null) }.getOrNull())
    private fun write(context: Context, items: List<VisualPreset>) {
        // Small bounded data committed synchronously, so success is durable even
        // if process is closed immediately after leaving the naming dialog.
        check(prefs(context).edit().putString(PRESETS, VisualPresets.encode(items)).commit()) {
            "Couldn't save the preset on this device."
        }
        version.intValue++
    }
    @Synchronized fun save(context: Context, preset: VisualPreset) = write(context, VisualPresets.add(all(context), preset))
    @Synchronized fun rename(context: Context, id: String, name: String) = write(context, VisualPresets.rename(all(context), id, name))
    @Synchronized fun delete(context: Context, id: String) = write(context, VisualPresets.delete(all(context), id))

    fun recent(context: Context, kind: String): List<String> {
        if (kind !in setOf("effect","filter")) return emptyList()
        val raw = runCatching { prefs(context).getString("recent-$kind", null) }.getOrNull() ?: return emptyList()
        if (raw.length > 4096) return emptyList()
        return runCatching {
            val a = JSONArray(raw)
            (0 until minOf(a.length(), VisualDiscovery.MAX_RECENT)).mapNotNull { a.opt(it) as? String }
        }.getOrDefault(emptyList())
    }
    @Synchronized fun touch(context: Context, kind: String, id: String) {
        if (kind !in setOf("effect","filter")) return
        val next = VisualDiscovery.touch(recent(context, kind), id)
        prefs(context).edit().putString("recent-$kind", JSONArray(next).toString()).apply()
        version.intValue++
    }
}

/** Restrict presets to the same numeric controls the native visual picker can represent.
 *  Explicit colors, vectors, LUTs, curves or unknown settings are rejected during capture,
 *  rather than silently producing a different look on another clip.
 */
internal fun PackageInfo.presetSchema(): PresetPackage =
    PresetPackage(id, kind, name, category, params.filter {
        it.max > it.min && it.max < 1e6
    }.map { PresetKnob(it.key, it.min, it.max, it.default) })
