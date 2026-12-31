// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import org.json.JSONArray
import org.json.JSONObject

/** Restricted high-level visual operations, no paths or arbitrary engine patches. */
object McpVisualTools {
    fun background(args: JSONObject): String {
        val mode = args.getString("kind")
        val color = args.optString("color", "")
        val hasColor = args.has("color")
        val hasLevel = args.has("level")
        return when (mode) {
            "inherit" -> {
                if (hasColor || hasLevel) throw McpProblem("Inherit has no parameters")
                ""
            }
            "none" -> {
                if (hasColor || hasLevel) throw McpProblem("None has no parameters")
                JSONObject().put("kind", "none").toString()
            }
            "blur" -> {
                if (hasColor) throw McpProblem("Blur does not take a color")
                val level = args.optInt("level", 2)
                if (level !in 1..4) throw McpProblem("Blur level must be 1–4")
                JSONObject().put("kind", "blur").put("level", level).toString()
            }
            "color" -> {
                if (hasLevel || !color.matches(Regex("^#[0-9A-Fa-f]{6}$"))) throw McpProblem("Color must be #RRGGBB")
                JSONObject().put("kind", "color").put("color", color).toString()
            }
            else -> throw McpProblem("Unknown background type")
        }
    }

    fun safeBackground(text: String): JSONObject {
        val data = runCatching { JSONObject(text) }.getOrNull() ?: return JSONObject().put("kind","inherit")
        val kind = data.optString("kind")
        val out = JSONObject().put("kind", if (kind in setOf("color","blur","image","none")) kind else "inherit")
        if (kind == "color" && data.optString("color").matches(Regex("^#[0-9A-Fa-f]{6}$"))) out.put("color",data.getString("color"))
        if (kind == "blur" && data.optInt("level") in 1..4) out.put("level",data.getInt("level"))
        return out
    }

    fun safeEffects(chain: JSONArray): JSONArray = JSONArray().apply {
        for (i in 0 until chain.length()) {
            val e = chain.optJSONObject(i) ?: continue
            val id = e.optString("id")
            if (id.isBlank()) continue
            val source = e.optJSONObject("params") ?: JSONObject()
            val params = JSONObject()
            source.keys().forEach { key ->
                when (val value = source.opt(key)) {
                    is Number -> if (value.toDouble().isFinite()) params.put(key,value)
                    is Boolean -> params.put(key,value)
                }
            }
            put(JSONObject().put("id",id).put("params",params))
        }
    }

    fun removeOne(chain: JSONArray, id: String): JSONArray {
        var remove = -1
        for (i in 0 until chain.length()) if (chain.optJSONObject(i)?.optString("id") == id) remove = i
        if (remove == -1) throw McpProblem("That effect is not applied")
        return JSONArray().apply {
            for (i in 0 until chain.length()) if (i != remove) put(chain.get(i))
        }
    }
}
