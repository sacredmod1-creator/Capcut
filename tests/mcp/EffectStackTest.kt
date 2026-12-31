// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import org.json.JSONArray

fun main() {
    val original = JSONArray("""[{"id":"concat.warm","params":{"temperature":4400}},{"id":"capcraft.beat-punch","params":{"amount":55,"bpm":128}}]""")
    val appended = EffectStack.retainOrAdd(original, "capcraft.embers")
    check(appended.length() == 3 && original.length() == 2) { "Effect addition mutated or dropped existing effects" }
    check(appended.getJSONObject(0).getJSONObject("params").getInt("temperature") == 4400)
    check(appended.getJSONObject(1).getJSONObject("params").getInt("bpm") == 128)
    check(EffectStack.retainOrAdd(appended, "capcraft.beat-punch").toString() == appended.toString()) { "Re-select reset or duplicated effect" }
    val removed = EffectStack.remove(appended, "capcraft.beat-punch")
    check(removed.length() == 2 && removed.getJSONObject(0).getString("id") == "concat.warm" && removed.getJSONObject(1).getString("id") == "capcraft.embers")
    check(EffectStack.applied(appended, setOf("capcraft.beat-punch", "capcraft.embers")) == listOf("capcraft.beat-punch", "capcraft.embers"))
    val max = JSONArray()
    repeat(EffectStack.MAX_EFFECTS) { max.put(org.json.JSONObject().put("id", "test.$it")) }
    check(runCatching { EffectStack.retainOrAdd(max, "test.extra") }.isFailure)
    check(EffectStack.remove(max, "test.0").length() == EffectStack.MAX_EFFECTS - 1)
    println("PASS effect shelf stack: preserve parameters, reselect, remove one, limits")
}
