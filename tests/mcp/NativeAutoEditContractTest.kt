// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp
import io.github.artcraftandroid.capcraft.core.*
import org.json.JSONObject

fun main(){
    var checks=0
    fun ok(yes:Boolean,name:String){check(yes){name};checks++;println("PASS $name")}
    val pics=listOf(ClipView("p1","image",0,5_000_000),ClipView("p2","image",5_000_000,5_000_000))
    val soundtrack=ClipView("music","audio",1_000_000,8_000_000,sourceStartUs=2_000_000,speed=2.0,
        json=JSONObject().put("audioStream",3).toString())
    val video=ClipView("voice","video",0,6_000_000)
    val muted=ClipView("muted","audio",0,10_000_000,muted=true)
    val view=TimelineView(7uL,10_000_000,listOf(RowView(RowKind.MAIN,pics),RowView(RowKind.AUDIO,listOf(soundtrack,muted)),RowView(RowKind.OVERLAY,listOf(video))))
    val s=MobileSession(view)
    fixtureHits=listOf(3_000_000L,4_000_000L,5_000_000L)
    val p=NativeAutoEdit.plan(s,view,"project","beat_cut",null,true)
    ok(p.audioClipId=="music","Auto prefers actual standalone soundtrack")
    ok(lastBeatCall==BeatCall(2_000_000,18_000_000,3u,false),"Detector receives exact selected stream and source trim")
    ok(p.beats==listOf(1_500_000L,2_000_000L,2_500_000L),"Measured source onsets map through timeline offset and speed")
    ok(NativeAutoEdit.audioOptions(view).map{it.id}==listOf("music","voice"),"Explicit source chooser excludes muted media but includes embedded audio")
    val explicit=NativeAutoEdit.plan(s,view,"project","beat_cut","voice",false)
    ok(explicit.audioClipId=="voice"&&lastBeatCall?.stream==null,"Embedded source can be selected explicitly")
    ok(runCatching{NativeAutoEdit.plan(s,view,"project","beat_cut","muted",false)}.exceptionOrNull() is McpProblem,"Muted source cannot be analyzed as audible")
    val next=NativeAutoEdit.apply(s,p,p.id)
    ok(s.appliedRevision==7uL&&s.appliedCommands==p.commands.toString()&&next.revision==8uL,"Apply uses exact native revision-checked batch contract")
    s.current=view.copy(revision=9uL)
    ok(runCatching{NativeAutoEdit.apply(s,p,p.id)}.exceptionOrNull() is McpProblem,"Stale reviewed plan refuses before native mutation")
    println("$checks native Smart Edit adapter contract checks passed (host fixture, not Android codec).")
}
