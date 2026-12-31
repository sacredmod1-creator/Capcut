// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.templates

import org.json.JSONArray
import org.json.JSONObject

data class ShotStyle(val effect: String, val strength: Int, val bpm: Int, val transition: String, val transitionMs: Int)
data class TemplateRecipe(val title: String, val author: String, val description: String, val category: String, val shots: List<ShotStyle>)
data class CommunityEntry(val id: String, val recipe: TemplateRecipe)

/** Portable, media-free v1 recipe. All operations are catalog IDs and bounded numeric values. */
object TemplateCodec {
    const val PREFIX = "emocut-template:"
    const val MAX_BYTES = 12288
    val effects = linkedMapOf("none" to "No effect", "capcraft.beat-punch" to "Beat Punch", "capcraft.perspective-swing" to "Perspective Swing", "capcraft.embers" to "Floating Embers", "capcraft.directional-streak" to "Directional Streak", "concat.vignette" to "Vignette", "capcraft.pulse-ring" to "Pulse Ring", "capcraft.speed-rays" to "Speed Rays", "capcraft.anamorphic-flare" to "Anamorphic Flare", "capcraft.crystal-bokeh" to "Crystal Bokeh", "capcraft.aurora-veil" to "Aurora Veil", "capcraft.echo-fan" to "Echo Fan")
    val transitions = linkedMapOf("none" to "Hard cut", "capcraft.flash-zoom" to "Flash Zoom", "concat.blur-dissolve" to "Blur Dissolve", "concat.light-leak-flash" to "Light Leak", "concat.fade-black" to "Fade Black", "concat.zoom-transition" to "Zoom", "concat.dissolve" to "Dissolve")
    val categories = listOf("Beat", "Cinematic", "Motion")

    fun decode(raw: String): TemplateRecipe {
        require(raw.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) { "Template is too large" }
        return fromJson(JSONObject(raw))
    }
    private fun fields(o: JSONObject, vararg keys: String) {
        require(o.keys().asSequence().toSet() == keys.toSet()) { "Unknown template fields" }
    }
    private fun text(o: JSONObject, k: String, max: Int): String {
        val s = o.opt(k) as? String ?: error("Invalid text")
        require(s.trim().isNotEmpty() && s.length <= max && s.none { it.code < 32 || it.code == 127 || it.code in 0x202a..0x202e || it.code in 0x2066..0x2069 }) { "Invalid template text" }
        return s.trim()
    }
    private fun int(o: JSONObject, k: String, min: Int, max: Int): Int {
        val v = o.opt(k) as? Number ?: error("Invalid number")
        require(v is Int || v is Long) { "Invalid integer" }
        require(v.toLong() in min.toLong()..max.toLong()) { "Number out of range" }
        return v.toInt()
    }
    fun fromJson(o: JSONObject): TemplateRecipe {
        fields(o, "schema","title","author","description","category","shots")
        int(o, "schema", 1, 1)
        val category = text(o, "category", 16)
        require(category in categories)
        val list = o.optJSONArray("shots") ?: error("Missing shots")
        require(list.length() in 1..8)
        return TemplateRecipe(text(o,"title",64), text(o,"author",48), text(o,"description",240), category,
            (0 until list.length()).map { i ->
                val s = list.getJSONObject(i)
                fields(s,"effect","strength","bpm","transition","transition_ms")
                val effect = text(s,"effect",64); val transition = text(s,"transition",64)
                require(effect in effects && transition in transitions) { "Unsupported preset" }
                ShotStyle(effect,int(s,"strength",10,100),int(s,"bpm",60,180),transition,int(s,"transition_ms",100,500))
            })
    }
    fun json(recipe: TemplateRecipe): JSONObject = JSONObject().put("schema",1).put("title",recipe.title).put("author",recipe.author)
        .put("description",recipe.description).put("category",recipe.category).put("shots",JSONArray().apply {
            recipe.shots.forEach { s -> put(JSONObject().put("effect",s.effect).put("strength",s.strength).put("bpm",s.bpm).put("transition",s.transition).put("transition_ms",s.transitionMs)) }
        })
    fun encode(recipe: TemplateRecipe): String = json(recipe).also { fromJson(it) }.toString()
    fun argument(recipe: TemplateRecipe) = PREFIX + encode(recipe)
    fun builtIns(): List<TemplateRecipe> = listOf(
        TemplateRecipe("Pulse City","EmoCut","Rhythmic zooms, sharp flashes and soft momentum. Bring your own music.","Beat",listOf(
            ShotStyle("capcraft.beat-punch",65,128,"capcraft.flash-zoom",180), ShotStyle("capcraft.directional-streak",27,128,"concat.zoom-transition",200), ShotStyle("capcraft.beat-punch",46,128,"capcraft.flash-zoom",180))),
        TemplateRecipe("Golden Hour","EmoCut","Warm particles, gentle shadow and soft film-like cuts.","Cinematic",listOf(
            ShotStyle("capcraft.embers",48,90,"concat.light-leak-flash",300), ShotStyle("concat.vignette",30,90,"concat.blur-dissolve",320), ShotStyle("capcraft.embers",35,90,"concat.dissolve",300))),
        TemplateRecipe("Orbit Shift","EmoCut","Card swings and motion accents for portraits or highlights.","Motion",listOf(
            ShotStyle("capcraft.perspective-swing",60,110,"concat.zoom-transition",280), ShotStyle("capcraft.directional-streak",32,110,"concat.blur-dissolve",240), ShotStyle("capcraft.perspective-swing",34,110,"concat.dissolve",250))),
        TemplateRecipe("Shockwave","EmoCut","Energetic pulse rings, beat rays and zoom cuts for action edits.","Beat",listOf(
            ShotStyle("capcraft.pulse-ring",58,128,"capcraft.flash-zoom",180),ShotStyle("capcraft.speed-rays",50,128,"concat.zoom-transition",180),ShotStyle("capcraft.echo-fan",36,128,"capcraft.flash-zoom",180))),
        TemplateRecipe("Flare Avenue","EmoCut","Cinematic streaks of light, warm bokeh and restrained soft transitions.","Cinematic",listOf(
            ShotStyle("capcraft.anamorphic-flare",42,96,"concat.light-leak-flash",320),ShotStyle("capcraft.crystal-bokeh",38,96,"concat.blur-dissolve",350),ShotStyle("capcraft.anamorphic-flare",29,96,"concat.dissolve",280))),
        TemplateRecipe("Northern Glow","EmoCut","A dreamy moving violet veil with sculpted bokeh and slow dissolves.","Cinematic",listOf(
            ShotStyle("capcraft.aurora-veil",44,90,"concat.dissolve",400),ShotStyle("capcraft.crystal-bokeh",28,90,"concat.blur-dissolve",380),ShotStyle("capcraft.aurora-veil",30,90,"concat.fade-black",300))),
        TemplateRecipe("Echo Studio","EmoCut","Repeated directional echoes alternate with sharp rings and quick scene changes.","Motion",listOf(
            ShotStyle("capcraft.echo-fan",45,140,"concat.zoom-transition",200),ShotStyle("capcraft.pulse-ring",36,140,"capcraft.flash-zoom",180),ShotStyle("capcraft.speed-rays",25,140,"concat.blur-dissolve",180)))
    )
}

/** The planning input contains no media paths. Existing effect chains are retained in the batch. */
data class TemplateClip(val id: String, val durationUs: Long, val videoEffects: JSONArray, val hasTransition: Boolean)
object TemplatePlanner {
    fun commands(recipe: TemplateRecipe, clips: List<TemplateClip>): JSONArray {
        val checked = TemplateCodec.decode(TemplateCodec.encode(recipe))
        require(clips.isNotEmpty() && clips.size <= 200) { "Open a project with 1–200 photos or video clips first" }
        return JSONArray().apply {
            clips.forEachIndexed { i, c ->
                val shot = checked.shots[i % checked.shots.size]
                val patch = JSONObject()
                if (shot.effect != "none") {
                    val chain = JSONArray(c.videoEffects.toString())
                    // Existing same-id effect is replaced, unrelated effects untouched.
                    var found = false
                    val params = when (shot.effect) {
                        "capcraft.beat-punch", "capcraft.pulse-ring", "capcraft.speed-rays", "capcraft.echo-fan" -> JSONObject().put("amount",shot.strength).put("bpm",shot.bpm).put("phase",0)
                        "concat.vignette" -> JSONObject().put("strength",shot.strength)
                        else -> JSONObject().put("amount",shot.strength)
                    }
                    val newItem = JSONObject().put("id",shot.effect).put("params",params)
                    for (j in 0 until chain.length()) if (!found && chain.getJSONObject(j).optString("id")==shot.effect) {
                        val item = chain.getJSONObject(j)
                        val existing = item.optJSONObject("params") ?: JSONObject()
                        params.keys().forEach { k -> existing.put(k,params.get(k)) }
                        item.put("params",existing); found = true
                    }
                    if (!found) chain.put(newItem)
                    patch.put("videoEffects",chain)
                }
                // Incoming transitions only where two neighbouring shots can sustain it.
                // An existing authored transition is never replaced.
                if (i > 0 && !c.hasTransition && shot.transition != "none") {
                    val limit = minOf(c.durationUs,clips[i-1].durationUs) / 3_000_000.0
                    val duration = minOf(shot.transitionMs / 1000.0,limit)
                    if (duration >= 0.1) patch.put("transitionIn",JSONObject().put("id",shot.transition).put("duration",duration))
                }
                if (patch.length() > 0) put(JSONObject().put("op","updateClip").put("clipId",c.id).put("patch",patch))
            }
        }
    }
}
