// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import org.json.JSONArray
import org.json.JSONObject

/** Non-destructive clip effect chain edits. Selecting a second look must not erase the first. */
object EffectStack {
    const val MAX_EFFECTS = 16
    fun retainOrAdd(chain: JSONArray, id: String): JSONArray {
        require(id.isNotBlank())
        val next = JSONArray(chain.toString())
        if ((0 until next.length()).any { next.optJSONObject(it)?.optString("id") == id }) return next
        require(next.length() < MAX_EFFECTS) { "This clip already has $MAX_EFFECTS effects. Remove one first." }
        next.put(JSONObject().put("id", id).put("params", JSONObject()))
        return next
    }
    fun remove(chain: JSONArray, id: String): JSONArray {
        val next = JSONArray()
        for (i in 0 until chain.length()) {
            val link = chain.optJSONObject(i) ?: continue
            if (link.optString("id") != id) next.put(JSONObject(link.toString()))
        }
        return next
    }
    fun applied(chain: JSONArray, catalogIds: Set<String>): List<String> =
        (0 until chain.length()).mapNotNull { chain.optJSONObject(it)?.optString("id")?.takeIf(catalogIds::contains) }.distinct()
}
