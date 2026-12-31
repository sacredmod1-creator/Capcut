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
    println("PASS restricted background / effect inspection and removal (10 checks)")
}
