// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import io.github.artcraftandroid.capcraft.core.ClipView
import io.github.artcraftandroid.capcraft.core.MobileSession
import io.github.artcraftandroid.capcraft.core.RowKind
import io.github.artcraftandroid.capcraft.core.TimelineView
import io.github.artcraftandroid.capcraft.core.detectBeatsStream
import io.github.artcraftandroid.capcraft.core.packages
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToLong

/** Native bridge shared by the local Auto Edit dialog and remote MCP tools.
 * Call only through Threads.commands. No media paths are exposed in a plan. */
object NativeAutoEdit {
    private fun raw(c:ClipView)=JSONObject(c.json)
    private fun present(o:JSONObject,key:String)=o.has(key)&&!o.isNull(key)
    private fun rest(c:ClipView,o:JSONObject):Boolean {
        fun near(k:String,base:Double)=abs(o.optDouble(k,base)-base)<.00001
        return c.keysUs.isEmpty() && !c.curved && abs(c.speed-1.0)<.00001 && near("scale",1.0) && near("offsetX",0.0)
            && near("offsetY",0.0) && near("rotation",0.0) && near("opacity",1.0)
            && near("stretchX",1.0) && near("stretchY",1.0) && !o.optBoolean("flipH",false)
            && !o.optBoolean("flipV",false) && !present(o,"crop") && !present(o,"mask")
            && !present(o,"cutout") && !present(o,"stabilize") && !present(o,"enhanced")
    }
    private fun audible(c:ClipView)=c.audible && !c.muted && c.volume>0.0 && !c.curved
        && c.mediaId.isNotBlank() && c.path.isNotBlank() && c.speed.isFinite() && c.speed>0.0
        && c.mediaDurationUs>c.sourceStartUs && c.durationUs>0
    fun audioOptions(v:TimelineView):List<ClipView> =
        v.rows.filter{!it.muted}.flatMap{it.clips}.filter(::audible)
            .sortedWith(compareByDescending<ClipView>{it.kind=="audio"&&!present(raw(it),"detachedFrom")}.thenByDescending{it.durationUs})
    private fun source(v:TimelineView,explicit:String?):ClipView? {
        val all=audioOptions(v)
        if(explicit!=null)return all.firstOrNull{it.id==explicit}
            ?: throw McpProblem("Choose an active audible clip with constant speed for Beat Cut")
        // Prefer standalone soundtrack. Do not confuse the dialogue of a short
        // main clip with music and invent a beat grid across the other cuts.
        return all.filter{it.kind=="audio"&&!present(raw(it),"detachedFrom")}
            .maxByOrNull{it.durationUs}
    }
    fun plan(s:MobileSession,v:TimelineView,projectPath:String,style:String,
             audioClipId:String?,retimeImages:Boolean,strongPunch:Boolean=false):AutoEditPlanner.Plan {
        if (v.durationUs>AutoEditPlanner.MAX_DURATION_US)throw McpProblem("Auto Edit supports projects up to two minutes")
        val main=v.rows.firstOrNull{it.kind==RowKind.MAIN} ?: throw McpProblem("Add photos or videos first")
        if (!main.visible)throw McpProblem("Unhide the main picture track first")
        val clips=main.clips.sortedBy{it.startUs}
        if(clips.isEmpty()||clips.size>AutoEditPlanner.MAX_CLIPS)throw McpProblem("Add 1–32 main photos/videos first")
        val chosen=source(v,audioClipId)
        val notes=mutableListOf<String>()
        val onsets=if(chosen!=null){
            val begin=chosen.sourceStartUs
            val end=(begin+(chosen.durationUs*chosen.speed).roundToLong()).coerceAtMost(chosen.mediaDurationUs)
            if(end<=begin||end-begin>600_000_000L)throw McpProblem("Choose an audio clip up to ten minutes")
            // The Rust detector reads/cache waveform peaks, not private paths passed by a remote caller.
            val stream=raw(chosen).let{if(present(it,"audioStream"))it.getLong("audioStream").also{n->require(n in 0..UInt.MAX_VALUE.toLong())}.toUInt() else null}
            notes+="Measured source: "+chosen.name.ifBlank{"Selected soundtrack"}+" • clip starts at "+String.format(java.util.Locale.US,"%.2fs",chosen.startUs/1e6)
            runCatching{detectBeatsStream(chosen.path,projectPath,begin,end,false,stream).map {
                chosen.startUs+((it-begin)/chosen.speed).roundToLong()
            }}.getOrElse{
                notes+="Native onset detection could not read this audio; it is kept unchanged."
                emptyList()
            }
        } else emptyList()
        val untouchedFollowers=v.rows.filter{it.kind!=RowKind.MAIN}.all { row->
            row.clips.isEmpty() || (row.kind==RowKind.AUDIO && row.clips.all{it.kind=="audio"&&!present(raw(it),"detachedFrom")})
        }
        val catalog=listOf("effect","transition").flatMap{packages(it)}.associate{p->
            p.id to AutoEditPlanner.Allowed(p.kind,p.params.associate{it.key to it.min},p.params.associate{it.key to it.max})
        }
        return AutoEditPlanner.plan(v.revision.toString(),AutoEditPlanner.Style.parse(style),
            clips.map{c->
                val o=raw(c)
                val pristine=rest(c,o)
                val effects=o.optJSONArray("videoEffects")?:JSONArray()
                val timingSafe=pristine && c.transitionId.isEmpty() && effects.length()==0 &&
                    (o.optJSONArray("filters")?.length()?:0)==0 && c.fadeInUs==0L && c.fadeOutUs==0L &&
                    !present(o,"background") && !o.keys().asSequence().any{it.startsWith("capcraft")}
                AutoEditPlanner.Shot(c.id,c.kind,c.startUs,c.durationUs,c.mediaWidth.toInt(),c.mediaHeight.toInt(),
                    pristine,c.transitionId,effects,timingSafe)
            },v.width.toInt(),v.height.toInt(),chosen?.id,onsets,retimeImages,untouchedFollowers,catalog,notes,strongPunch)
    }

    /** One actual native command Batch is atomic and one undo entry in concat-project.
     * No remote-supplied arbitrary commands; plan came from the active revision only. */
    fun apply(s:MobileSession,plan:AutoEditPlanner.Plan,planId:String):TimelineView {
        val current=s.view()
        plan.requireCurrent(planId,current.revision.toString())
        if(plan.commands.length()==0)throw McpProblem("This plan has no new edits")
        return s.applySmartEditBatch(current.revision,plan.commands.toString())
    }
}
