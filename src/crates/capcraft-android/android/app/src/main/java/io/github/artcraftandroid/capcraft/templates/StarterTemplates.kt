// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.templates

import org.json.JSONArray
import org.json.JSONObject

/** Bundled original, silent, media-free creator recipes. Every starter is a
 * real schema-2 slot recipe using the same validator/application as a creator
 * template. Cover previews are drawn from the slot durations, not stock media. */
object StarterTemplates {
    class Starter internal constructor(
        val id: String,
        val style: String,
        val description: String,
        val accent: Long,
        val ink: Long,
        val background: Long,
        private val wire: String,
    ) {
        fun recipe(): JSONObject = SlotTemplate.decode(wire)
        val title: String get() = recipe().getString("title")
        val slotDurationsUs: List<Long> get() = recipe().getJSONArray("slots").let { list ->
            (0 until list.length()).map { list.getJSONObject(it).getLong("duration_us") }
        }
        val durationUs: Long get() = slotDurationsUs.sum()
    }

    private data class Look(val id: String, val params: Map<String, Number> = emptyMap())
    private data class Cut(val id: String, val ms: Int, val params: Map<String, Number> = emptyMap())
    private data class Shot(
        val ms: Int,
        val scaleFrom: Double = 1.0,
        val scaleTo: Double = scaleFrom,
        val look: Look? = null,
        val cut: Cut? = null,
    )

    private fun params(values: Map<String, Number>) = JSONObject().apply {
        values.forEach { (key,value) -> put(key,value) }
    }
    private fun shot(s: Shot): Pair<Long,JSONObject> {
        val clip=JSONObject().put("scale",s.scaleFrom)
        val effects=JSONArray()
        s.look?.let{e -> effects.put(JSONObject().put("id",e.id).put("enabled",true).put("params",params(e.params)))}
        clip.put("videoEffects",effects)
        s.cut?.let{t -> clip.put("transitionIn",JSONObject().put("id",t.id)
            .put("duration",t.ms/1000.0).put("params",params(t.params)))}
        val keys=JSONArray()
        if(s.scaleTo!=s.scaleFrom){
            // Gentle ease in/out, normalized clip-relative endpoints.
            for((at,value) in listOf(0.0 to s.scaleFrom,1.0 to s.scaleTo)){
                keys.put(JSONObject().put("property","scale").put("at",at)
                    .put("value",value).put("ease",JSONArray(listOf(0.25,0.1,0.25,1.0))))
            }
        }
        clip.put("keys",keys)
        return s.ms.toLong()*1000L to clip
    }
    private fun make(
        id:String,title:String,style:String,description:String,category:String,
        accent:Long,ink:Long,background:Long,shots:List<Shot>
    ):Starter {
        val recipe=SlotTemplate.capture(
            title=title,author="EmoCut Studio",description=description,
            width=1080,height=1920,fps=30,clips=shots.map(::shot)
        ).put("category",category)
        return Starter(id,style,description,accent,ink,background,SlotTemplate.decode(recipe.toString()).toString())
    }
    private fun punch(amount:Int)=Look("capcraft.beat-punch",mapOf("amount" to amount,"bpm" to 120,"phase" to 0))
    private fun rings(amount:Int)=Look("capcraft.pulse-ring",mapOf("amount" to amount,"bpm" to 120,"phase" to 0,"width" to 43))
    private fun jolt(amount:Int)=Look("capcraft.impact-jolt",mapOf("amount" to amount,"bpm" to 120,"phase" to 0,"angle" to 35))
    private fun rays(amount:Int)=Look("capcraft.speed-rays",mapOf("amount" to amount,"bpm" to 120,"phase" to 0,"density" to 35))
    private fun warm(amount:Int)=Look("capcraft.cafe-amber",mapOf("amount" to amount))
    private fun cinema(amount:Int)=Look("concat.teal-orange",mapOf("amount" to amount,"contrast" to 20,"skin" to 85))
    private fun soft(ms:Int)=Cut("concat.dissolve",ms)
    private fun blur(ms:Int)=Cut("concat.blur-dissolve",ms,mapOf("strength" to 30))

    val all: List<Starter> by lazy {
        listOf(
            make("photo-rhythm","Photo rhythm","Rhythmic cuts",
                "Six quick memories on a fixed 120 BPM timing grid. Add your own track; audio is not included or auto-synced.",
                "Beat",0xFF80F3D2,0xFF081F1C,0xFF12392F,
                listOf(
                    Shot(1000,1.02,1.12,punch(35)),
                    Shot(500,1.08,1.0),
                    Shot(500,1.0,1.10,rings(25)),
                    Shot(1000,1.04,1.15,punch(30)),
                    Shot(500,1.10,1.03),
                    Shot(1500,1.02,1.14,Look("concat.vignette",mapOf("strength" to 25)))
                )
            ),
            make("gaming-highlight","Gaming highlight","Action cuts",
                "Set up the action, cut twice for impact, then hold the payoff. Pick your gameplay clips and add your own sound.",
                "Motion",0xFFFFD06B,0xFF28200B,0xFF3B2920,
                listOf(
                    Shot(1600,1.0,1.06),
                    Shot(700,1.04,1.12,rays(32)),
                    Shot(700,1.08,1.0,jolt(32),Cut("capcraft.flash-zoom",120,mapOf("flash" to 20))),
                    Shot(1400,1.02,1.14,jolt(23)),
                    Shot(2100,1.06,1.0,Look("concat.vignette",mapOf("strength" to 24)))
                )
            ),
            make("before-after","Before / after","Reveal",
                "Two shots: establish the before, reveal the after with a soft zoom and a brighter finish. No supplied images.",
                "Motion",0xFFC3AEFF,0xFF211638,0xFF32274B,
                listOf(
                    Shot(2400,1.0,1.08,Look("concat.vignette",mapOf("strength" to 20))),
                    Shot(3600,1.12,1.0,warm(22),Cut("concat.zoom-transition",380,mapOf("direction" to 0)))
                )
            ),
            make("mini-vlog","Mini vlog","Day-in-the-life",
                "Five moments: opening, detail, activity, reaction and ending. Soft warm color and gentle dissolves.",
                "Cinematic",0xFFFFBEA2,0xFF3F211A,0xFF48332A,
                listOf(
                    Shot(1800,1.0,1.08,warm(30)),
                    Shot(2100,1.08,1.0,warm(28),soft(200)),
                    Shot(2600,1.0,1.06,warm(30)),
                    Shot(2100,1.06,1.0,warm(26),soft(240)),
                    Shot(2400,1.0,1.04,warm(25),blur(200))
                )
            ),
            make("cinematic-story","Cinematic story","Mini story",
                "Five beats: hook, setup, turn, payoff and ending. Controlled push-ins, filmic color and soft transitions.",
                "Cinematic",0xFF91D5FF,0xFF10283B,0xFF1F3447,
                listOf(
                    Shot(2400,1.0,1.12,cinema(30)),
                    Shot(2100,1.06,1.02,cinema(28),soft(220)),
                    Shot(3000,1.0,1.16,cinema(35)),
                    Shot(2500,1.12,1.0,cinema(32),blur(300)),
                    Shot(2000,1.02,1.06,Look("concat.vignette",mapOf("strength" to 30)),soft(320))
                )
            )
        )
    }
}
