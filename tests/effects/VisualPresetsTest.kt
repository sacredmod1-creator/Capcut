// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import org.json.JSONArray
import org.json.JSONObject

private val punch = PresetPackage("capcraft.beat-punch","effect","Beat Punch","Motion",listOf(
    PresetKnob("amount",0.0,100.0,50.0),
    PresetKnob("bpm",60.0,180.0,120.0),
))
private val teal = PresetPackage("concat.teal-orange","filter","Teal Orange","Cinema",listOf(
    PresetKnob("amount",0.0,100.0,70.0),
))
private fun fail(block: () -> Any?) = check(runCatching(block).isFailure) { "Expected rejection" }
private fun ids(a: JSONArray) = (0 until a.length()).map { a.getJSONObject(it).getString("id") }
private fun params(a: JSONArray,i: Int) = a.getJSONObject(i).getJSONObject("params")

fun main() {
    val source = JSONArray("""[
      {"id":"concat.adjust","params":{"exposure":-0.2}},
      {"id":"capcraft.beat-punch","params":{"amount":61}},
      {"id":"capcraft.embers","params":{"speed":77}}
    ]""")
    val saved = VisualPresets.capture(punch, source, "Beat cut")
    check(saved.values == mapOf("amount" to 61.0,"bpm" to 120.0))
    source.getJSONObject(1).getJSONObject("params").put("amount", 90)
    check(saved.values["amount"] == 61.0) // naming dialog captures detached snapshot
    val persisted = VisualPresets.encode(listOf(saved))
    val restored = VisualPresets.decode(persisted).single()
    check(restored == saved)
    val next = VisualPresets.apply(source, restored, punch, emptySet())
    check(ids(next) == ids(source))
    check(params(next,1).getDouble("amount") == 61.0 && params(next,1).getDouble("bpm") == 120.0)
    check(params(next,0).getDouble("exposure") == -0.2 && params(next,2).getInt("speed") == 77)
    check(params(source,1).getInt("amount") == 90) // source chain unchanged
    val other = JSONArray("""[{"id":"concat.adjust","params":{"saturation":-25}},{"id":"capcraft.embers","params":{"amount":70}}]""")
    val appended = VisualPresets.apply(other, restored, punch, emptySet())
    check(ids(appended) == listOf("concat.adjust","capcraft.embers","capcraft.beat-punch"))
    check(params(appended,0).getInt("saturation") == -25 && params(appended,1).getInt("amount") == 70)
    check(VisualPresets.apply(appended, restored,punch,emptySet()).toString() == appended.toString())
    println("PASS captured defaults, detached snapshot, persistence round trip, existing effect update, append and chain preservation")

    val filterPreset = VisualPresets.capture(teal,JSONArray("""[{"id":"concat.teal-orange","params":{"amount":82}}]"""),"Cinema")
    val previous = JSONArray("""[{"id":"concat.adjust","params":{"exposure":0.4}},{"id":"concat.vintage","params":{"amount":28}},{"id":"capcraft.embers","params":{"amount":45}}]""")
    val replaced = VisualPresets.apply(previous,filterPreset,teal,setOf("concat.teal-orange","concat.vintage"))
    check(ids(replaced)==listOf("concat.adjust","concat.teal-orange","capcraft.embers"))
    check(params(replaced,1).getInt("amount")==82 && params(replaced,2).getInt("amount")==45)
    check(ids(previous)[1]=="concat.vintage")
    println("PASS single-filter replacement preserves other links")

    fail { VisualPresets.capture(punch, JSONArray("""[{"id":"capcraft.beat-punch","params":{"amount":"61"}}]"""),"bad") }
    fail { VisualPresets.capture(punch, JSONArray("""[{"id":"capcraft.beat-punch","params":{"amount":101}}]"""),"bad") }
    fail { VisualPresets.capture(punch, JSONArray("""[{"id":"capcraft.beat-punch","params":{"color":[0,1,0]}}]"""),"bad") }
    fail { VisualPresets.capture(punch, JSONArray("""[{"id":"capcraft.beat-punch","params":{"amount":true}}]"""),"bad") }
    fail { VisualPresets.capture(punch, JSONArray("""[{"id":"capcraft.beat-punch","params":null}]"""),"bad") }
    fail { VisualPresets.capture(punch, JSONArray("[]"),"bad") }
    fail { VisualPresets.capture(punch, JSONArray("""[{"id":"capcraft.beat-punch"},{"id":"capcraft.beat-punch"}]"""),"bad") }
    fail { VisualPresets.validated(saved,punch.copy(id="capcraft.gone")) }
    fail { VisualPresets.validated(saved,punch.copy(knobs=listOf(PresetKnob("amount",0.0,100.0,50.0)))) }
    fail { VisualPresets.validated(saved,punch.copy(knobs=listOf(PresetKnob("amount",0.0,50.0,25.0),punch.knobs[1]))) }
    fail { VisualPresets.validated(saved.copy(values=mapOf("amount" to Double.NaN,"bpm" to 120.0)),punch) }
    val full=JSONArray()
    repeat(EffectStack.MAX_EFFECTS){full.put(JSONObject().put("id","capcraft.other-$it"))}
    fail { VisualPresets.apply(full,saved,punch,emptySet()) }
    fail { VisualPresets.apply(JSONArray("""[{"id":"capcraft.beat-punch"},{"id":"capcraft.beat-punch"}]"""),saved,punch,emptySet()) }
    fail { VisualPresets.apply(JSONArray("[false]"),saved,punch,emptySet()) }
    check(VisualPresets.decode("{broken").isEmpty())
    check(VisualPresets.decode(persisted.replace("\"schema\":1","\"schema\":2")).isEmpty())
    check(VisualPresets.decode(persisted.replace("\"amount\":61","\"amount\":\"61\"")).isEmpty())
    println("PASS stale IDs/ranges/schema, unsupported params, malformed records, duplicates and chain limits rejected")

    var records=VisualPresets.add(emptyList(),saved)
    fail { VisualPresets.add(records,saved.copy(id="e2688d68-3d20-4d04-ba9c-9dd23eb61713",name="beat CUT")) }
    records=VisualPresets.add(records,filterPreset)
    records=VisualPresets.rename(records,saved.id,"Quick punch")
    check(records.last().name=="Quick punch")
    fail { VisualPresets.rename(records,saved.id,"  ") }
    fail { VisualPresets.rename(records,saved.id,"line\nbreak") }
    check(VisualPresets.decode(VisualPresets.encode(records)).last().name=="Quick punch")
    records=VisualPresets.delete(records,saved.id)
    check(records.single()==filterPreset)
    check(params(next,1).getDouble("amount")==61.0) // deleting a preset cannot change clip data
    println("PASS save, unique names, rename/delete and persisted management")

    check(VisualDiscovery.score("punch beat","Beat Punch","Motion","capcraft.beat-punch") != null)
    check(VisualDiscovery.score("Motion punch","Beat Punch","Motion","capcraft.beat-punch") != null)
    check(VisualDiscovery.score("black and white","Black & White Silver","Mono","capcraft.silver-noir") != null)
    check(VisualDiscovery.score("3d zoom","3D Card Zoom","Distort","capcraft.parallax-card-zoom") != null)
    check(VisualDiscovery.score("not installed","Beat Punch","Motion","capcraft.beat-punch") == null)
    check(VisualDiscovery.score("Beat Punch","Beat Punch","Motion","capcraft.beat-punch") == 0)
    var recent=listOf<String>()
    repeat(40){recent=VisualDiscovery.touch(recent,"capcraft.item-$it")}
    check(recent.size==24 && recent.first()=="capcraft.item-39")
    recent=VisualDiscovery.touch(recent,"capcraft.item-20")
    check(recent.first()=="capcraft.item-20" && recent.distinct()==recent)
    check(VisualDiscovery.liveRecent(recent,setOf("capcraft.item-39","capcraft.item-20"))==listOf("capcraft.item-20","capcraft.item-39"))
    println("PASS multi-term ranked search, recent selection ordering, bounds and stale-ID filtering")

    val catalog = List(607) { i ->
        val name = listOf("Beat Punch", "3D Card Zoom", "Black & White Silver", "Dust Motes", "Bagyo", "Lumière")[i % 6]
        val category = listOf("Motion", "Film", "Distort", "Cinema")[i % 4]
        VisualDiscovery.SearchEntry("emocut.effect-$i", "$name $i", category)
    }
    val index = VisualDiscovery.SearchIndex(catalog + catalog.first())
    for (q in listOf("", "and the of", "beat", "3d zoom", "motion punch", "black and white", "effect-405", "dust 427", "bagyo", "lumière", "not installed", "x".repeat(200))) {
        val reference = catalog.mapNotNull { e -> VisualDiscovery.score(q,e.name,e.category,e.id)?.let { it to e.id } }
            .sortedBy { it.first }.map { it.second }
        check(index.find(q) == reference) { "Indexed search changed ranking for $q" }
    }
    check(index.find("zzzz").isEmpty())
    check(index.find("").size == 607)
    check(index.find("3d zoom").all { it.startsWith("emocut.effect-") })
    println("PASS indexed 607-entry catalogue ranking, stable ties, duplicate guard and empty results")
}
