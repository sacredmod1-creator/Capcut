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


/** Pure, deterministic compact search over the runtime catalogue. It returns
 * summaries only; the existing effect_get still supplies all real parameters.
 * No filesystem paths, network requests, or fabricated package IDs.
 */
object McpEffectSearch {
    private fun normalize(s:String):String=s.lowercase(java.util.Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N}]+")," ").trim()
    fun page(packages:List<JSONObject>,args:JSONObject):JSONObject {
        val kind=args.getString("kind")
        val query=normalize(args.optString("query"))
        val category=normalize(args.optString("category"))
        val limit=args.optInt("limit",25)
        val offset=args.optInt("offset",0)
        require(kind in setOf("effect","filter","transition","audio") && limit in 1..50 && offset in 0..10000)
        val tokens=query.split(' ').filter { it.isNotEmpty() }
        data class Hit(val value:JSONObject,val rank:Int,val name:String,val id:String)
        val hits=packages.mapNotNull { p ->
            val id=p.getString("id"); val name=p.getString("name"); val group=p.getString("category")
            val n=normalize(name);val i=normalize(id);val c=normalize(group)
            if(p.getString("kind")!=kind || (category.isNotEmpty() && c!=category) ||
                !tokens.all { it in "$i $n $c" }) null
            else Hit(JSONObject().put("id",id).put("name",name).put("kind",kind).put("category",group),
                when { query.isEmpty()->3; query==n || query==i->0; n.startsWith(query)->1;else->2 },n,id)
        }.sortedWith(compareBy<Hit>{it.rank}.thenBy{it.name}.thenBy{it.id})
        val slice=hits.drop(offset).take(limit)
        val next=if(offset+slice.size<hits.size) offset+slice.size else null
        return JSONObject().put("packages",JSONArray(slice.map{it.value})).put("total",hits.size)
            .put("offset",offset).put("limit",limit).put("next_offset",next ?: JSONObject.NULL)
    }
}
