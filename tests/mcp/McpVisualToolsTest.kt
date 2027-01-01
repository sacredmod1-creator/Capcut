// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import org.json.JSONArray
import org.json.JSONObject

fun main() {
    check(JSONObject(McpVisualTools.background(JSONObject("""{"kind":"blur","level":3}"""))).getInt("level") == 3)
    check(JSONObject(McpVisualTools.background(JSONObject("""{"kind":"color","color":"#162032"}"""))).getString("color") == "#162032")
    check(McpVisualTools.background(JSONObject("""{"kind":"inherit"}""")).isEmpty())
    check(runCatching { McpVisualTools.background(JSONObject("""{"kind":"color","color":"/file"}""")) }.isFailure)
    check(runCatching { McpVisualTools.background(JSONObject("""{"kind":"blur","color":"#ffffff"}""")) }.isFailure)
    check(runCatching { McpVisualTools.background(JSONObject("""{"kind":"blur","level":6}""")) }.isFailure)
    val bg = McpVisualTools.safeBackground("""{"kind":"image","path":"/private/photo.jpg"}""")
    check(bg.length()==1 && bg.getString("kind")=="image")
    val chain = JSONArray("""[{"id":"fx.a","params":{"amount":10,"path":"/private"}},{"id":"fx.b","params":{"bpm":128}},{"id":"fx.a","params":{"amount":50}}]""")
    val safe=McpVisualTools.safeEffects(chain)
    check(!safe.toString().contains("/private") && safe.getJSONObject(1).getJSONObject("params").getInt("bpm")==128)
    val removed=McpVisualTools.removeOne(chain,"fx.a")
    check(removed.length()==2 && removed.getJSONObject(0).getJSONObject("params").getInt("amount")==10 && removed.getJSONObject(1).getString("id")=="fx.b")
    check(runCatching { McpVisualTools.removeOne(chain,"fx.missing") }.isFailure)
    val fx=listOf(
        JSONObject("""{"id":"fx.motion.blur","name":"Motion Blur","kind":"effect","category":"Blur","params":{"x":1}}"""),
        JSONObject("""{"id":"fx.blur","name":"Blur","kind":"effect","category":"Blur","params":{"x":2}}"""),
        JSONObject("""{"id":"fx.glow","name":"Glow","kind":"effect","category":"Light"}"""),
        JSONObject("""{"id":"f.blur","name":"Blur","kind":"filter","category":"Blur"}""")
    )
    val page=McpEffectSearch.page(fx,JSONObject("""{"kind":"effect","query":"BLUR","limit":1}"""))
    check(page.getInt("total")==2 && page.getInt("next_offset")==1)
    check(page.getJSONArray("packages").getJSONObject(0).getString("id")=="fx.blur")
    check(!page.toString().contains("params"))
    val next=McpEffectSearch.page(fx,JSONObject("""{"kind":"effect","query":"blur","limit":1,"offset":1}"""))
    check(next.getJSONArray("packages").getJSONObject(0).getString("id")=="fx.motion.blur" && next.isNull("next_offset"))
    check(McpEffectSearch.page(fx,JSONObject("""{"kind":"effect","query":"motion-blur","category":"BLUR"}""")).getInt("total")==1)
    check(McpEffectSearch.page(fx,JSONObject("""{"kind":"filter","query":"glow"}""")).getInt("total")==0)
    check(runCatching{McpEffectSearch.page(fx,JSONObject("""{"kind":"effect","limit":51}"""))}.isFailure)
    println("PASS compact runtime effect search (7 checks)")
    println("PASS restricted background / effect inspection and removal (10 checks)")
}
