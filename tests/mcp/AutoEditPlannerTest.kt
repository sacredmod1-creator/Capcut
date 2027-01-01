// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToLong

fun main(){
    var checks=0
    fun ok(value:Boolean,name:String){check(value){name};checks++;println("PASS $name")}
    fun reject(name:String,action:()->Unit)=ok(runCatching(action).exceptionOrNull() is McpProblem,name)
    fun effect(vararg ranges:Pair<String,Pair<Double,Double>>)=AutoEditPlanner.Allowed("effect",
        ranges.associate{it.first to it.second.first},ranges.associate{it.first to it.second.second})
    val transition=AutoEditPlanner.Allowed("transition",emptyMap(),emptyMap())
    val catalog=mapOf(
        "capcraft.beat-punch" to effect("amount" to (0.0 to 100.0),"bpm" to (60.0 to 180.0),"phase" to (0.0 to 100.0)),
        "capcraft.light-leak" to effect("amount" to (0.0 to 100.0),"speed" to (0.0 to 100.0)),
        "capcraft.embers" to effect("amount" to (0.0 to 100.0),"speed" to (0.0 to 100.0),"size" to (0.0 to 100.0)),
        "concat.vignette" to effect("strength" to (10.0 to 100.0)),
        "capcraft.fade-in" to effect("span" to (.2 to 3.0)),
        "capcraft.fade-out" to effect("span" to (.2 to 3.0)),
        "concat.dissolve" to transition, "concat.blur-dissolve" to transition,
        "concat.light-leak-flash" to transition, "concat.zoom-transition" to transition
    )
    val shots=(0..3).map{i->
        AutoEditPlanner.Shot("c$i","image",i*5_000_000L,5_000_000L,
            if(i%2==0)1920 else 600,if(i%2==0)1080 else 1200,true,"",JSONArray())
    }
    // Real detector-style cadence fixture: 128 BPM onset series with 30ms phase.
    val beats=(0..42).map{ i->30_000L+(i*468_750.0).roundToLong() }
    fun plan(style:AutoEditPlanner.Style=AutoEditPlanner.Style.BEAT,
             media:List<AutoEditPlanner.Shot> = shots, track:String?="audio1", hits:List<Long> = beats,
             retime:Boolean=true,simple:Boolean=true,available:Map<String,AutoEditPlanner.Allowed> = catalog,strong:Boolean=false)=
        AutoEditPlanner.plan("11",style,media,1920,1080,track,hits,retime,simple,available,strongPunch=strong)
    fun ops(p:AutoEditPlanner.Plan)= (0 until p.commands.length()).map{p.commands.getJSONObject(it)}
    val p=plan()
    ok(p.rhythm?.bpm==128&&p.rhythm.confidence>.95,"Regular measured 128 BPM recognized")
    ok(p.shots.map{it.startUs}==listOf(0L,5_186_250L,9_873_750L,15_030_000L),"Nearest real hits align complete four-shot timeline")
    ok(p.shots.last().endUs==20_000_000L&&p.shots.zipWithNext().all{(a,b)->a.endUs==b.startUs},"Exact total length and contiguous shots preserved")
    val trims=ops(p).filter{it.getString("op")=="trimClip"}
    ok(trims.size==4&&trims.all{it.getBoolean("ripple")}&&kotlin.math.abs(trims.sumOf{it.getDouble("delta")})<1e-8,"Atomic ripple trim durations preserve total")
    ok(trims.all{it.getString("edge")=="end"},"Only still tails are retimed")
    val motion=ops(p).filter{it.getString("op")=="setClipKey"}
    ok(motion.size>8&&p.shots.all{"beat pulse" in it.framing},"Editable motion peaks on detected user-audio hits")
    ok(motion.filter{it.getDouble("value")==1.0}.all{ k->
        val shot=p.shots.first{it.id==k.getString("clipId")}
        val at=shot.startUs+(k.getDouble("at")*(shot.endUs-shot.startUs)).roundToLong()
        beats.any{kotlin.math.abs(it-at)<=1L}
    },"Every fit-safe peak is at an actual detected onset")
    ok(ops(p).filter{it.getString("op")=="setClipKey"}.all{it.getDouble("value")<=1.0},"Fit-safe keys never enlarge past original source")
    ok(p.shots.none{it.effects.contains("capcraft.beat-punch")},"Default pulse avoids crop effect")
    val strong=plan(strong=true)
    ok(strong.shots.all{it.effects.contains("capcraft.beat-punch")},"Opt-in stronger punch uses verified real tempo-driven package")
    ok(p.shots.drop(1).all{it.transition!=null},"Real transitions on each existing cut")
    ok(ops(p).all{it.getString("clipId") in shots.map{s->s.id}},"Plan edits only current main clip IDs")
    ok(ops(p).all{it.getString("op") in setOf("trimClip","setClipKey","updateClip")},"No media deletion, arbitrary shell or replacement operations")
    ok(p.json().optString("audio_clip_id")=="audio1"&&!p.json().has("commands"),"Preview exposes timings and no arbitrary native command input")
    val mixed=plan(media=shots.mapIndexed{i,s->if(i==1)s.copy(kind="video")else s})
    ok(ops(mixed).none{it.getString("op")=="trimClip"}&&mixed.shots.map{it.startUs}==shots.map{it.startUs},"Mixed video/photo project stays time-preserved")
    val manual=shots.mapIndexed{i,s->if(i==2)s.copy(pristine=false,transitionId="capcraft.flash-zoom",
        effects=JSONArray().put(JSONObject().put("id","user.other").put("params",JSONObject().put("amount",37))))else s}
    val existing=plan(media=manual)
    ok(ops(existing).none{it.getString("op")=="trimClip"},"Manual key/crop project never retimed")
    ok(ops(existing).none{it.getString("op")=="setClipKey"&&it.getString("clipId")=="c2"},"Manual framing isn't overwritten")
    ok(existing.shots[2].transition==null,"Manual transition isn't overwritten")
    val existingEffect=ops(existing).first{it.getString("op")=="updateClip"&&it.getString("clipId")=="c2"}.getJSONObject("patch").getJSONArray("videoEffects")
    ok(existingEffect.getJSONObject(0).getJSONObject("params").getInt("amount")==37,"Existing effect params unchanged")
    val priorEffect=plan(media=shots.mapIndexed{i,s->if(i==1)s.copy(effects=JSONArray().put(JSONObject().put("id","user.custom")))else s})
    ok(ops(priorEffect).none{it.getString("op")=="trimClip"},"Existing effect on otherwise untouched photo preserves timing")
    val priorTransition=plan(media=shots.mapIndexed{i,s->if(i==2)s.copy(transitionId="concat.dissolve")else s})
    ok(ops(priorTransition).none{it.getString("op")=="trimClip"},"Existing manual transition preserves timing")
    val timingUnsafe=plan(media=shots.mapIndexed{i,s->if(i==2)s.copy(timingSafe=false)else s})
    ok(ops(timingUnsafe).none{it.getString("op")=="trimClip"},"Unrecognized or manual clip timing metadata disables retime")
    ok(p.retimedCount==3&&p.maxShiftUs==186_250L&&p.pictureDurationUs==20_000_000L,"Review reports exact count, max shift, picture duration")
    ok(p.json().getLong("max_cut_shift_us")==186_250L&&p.json().getLong("picture_duration_us")==20_000_000L,"MCP review summary exact timings")
    val linked=plan(simple=false)
    ok(ops(linked).none{it.getString("op")=="trimClip"},"Linked followers or other layers disallow retime")
    val noAudio=plan(track=null,hits=beats)
    ok(noAudio.beats.isEmpty()&&noAudio.rhythm==null&&ops(noAudio).none{it.optString("op")=="trimClip"},"No audio cannot fabricate beats or tempo")
    ok(noAudio.shots.none{it.effects.contains("capcraft.beat-punch")},"No audio cannot apply BPM pulse")
    val irregular=plan(hits=listOf(200_000,540_000,1_430_000,1_970_000,3_870_000,4_170_000,5_443_000,7_218_000).map{it.toLong()})
    ok(irregular.rhythm==null,"Irregular audio gets no invented BPM")
    val sporadic=(0..6).map{it*500_000L}+listOf(6_000_000L,9_000_000L,12_000_000L,15_000_000L,18_000_000L)
    ok(plan(hits=sporadic).rhythm==null,"Long irregular gaps cannot be removed to invent confident cadence")
    val cinema=plan(style=AutoEditPlanner.Style.CINEMA)
    ok(ops(cinema).none{it.getString("op")=="trimClip"}&&cinema.shots.all{it.effects.contains("concat.vignette")},"Cinematic style intentionally keeps pace and uses vignette")
    val glow=plan(style=AutoEditPlanner.Style.GLOW)
    ok(glow.shots.first().effects.contains("capcraft.embers"),"Glow style uses genuine particles")
    val missing=plan(available=emptyMap())
    ok(missing.shots.all{it.effects.isEmpty()&&it.transition==null}&&missing.notes.any{"unavailable" in it},"Unavailable packages skipped and disclosed")
    val repeated=plan(media=shots.map{it.copy(pristine=false,effects=JSONArray().put(JSONObject().put("id","capcraft.light-leak").put("params",JSONObject().put("amount",55))),transitionId="concat.dissolve")})
    ok(repeated.commands.length()==0,"Repeated plan does not duplicate pre-existing effects or overwrite transitions")
    reject("Wrong plan ID rejected"){p.requireCurrent("other","11")}
    reject("Stale native revision rejected"){p.requireCurrent(p.id,"12")}
    p.requireCurrent(p.id,"11");ok(true,"Exact plan token and revision accepted")
    reject("Empty main rejected"){plan(media=emptyList())}
    reject("Gapped timeline rejected"){plan(media=shots.mapIndexed{i,s->if(i==1)s.copy(startUs=7_000_000L)else s})}
    reject("Unknown style rejected"){AutoEditPlanner.Style.parse("fake-trend")}
    reject("Two-minute processing limit enforced"){plan(media=listOf(shots[0].copy(durationUs=130_000_000L)))}
    println("$checks Auto Edit planner checks passed. Native Android rendering is not exercised.")
}
