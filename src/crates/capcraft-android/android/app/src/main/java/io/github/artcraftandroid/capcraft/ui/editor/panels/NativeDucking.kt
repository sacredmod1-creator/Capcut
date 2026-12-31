// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import io.github.artcraftandroid.capcraft.core.ClipView
import io.github.artcraftandroid.capcraft.core.MobileSession
import io.github.artcraftandroid.capcraft.core.RowKind
import io.github.artcraftandroid.capcraft.core.TimelineView
import io.github.artcraftandroid.capcraft.core.waveform
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.roundToLong

internal object NativeDucking {
    data class Preview(val revision:String,val voiceId:String,val bedId:String,val envelope:DuckingPlanner.Plan)
    fun candidates(v:TimelineView?):List<ClipView> = v?.rows.orEmpty()
        .filter{it.kind==RowKind.AUDIO&&!it.muted}.flatMap{it.clips}
        .filter{it.kind=="audio"&&it.audible&&!it.muted&&!it.curved&&it.volume.isFinite()&&it.volume>0.0&&it.volume<=10.0
            &&it.durationUs>0&&it.path.isNotBlank()&&it.speed.isFinite()&&it.speed>0&&it.sourceStartUs>=0}
    fun hasVolumeKeys(c:ClipView):Boolean {
        val keys=JSONObject(c.json).optJSONArray("keys")?:return false
        return (0 until keys.length()).any{keys.optJSONObject(it)?.optString("property")=="volume"}
    }
    fun analyze(v:TimelineView,project:String,voiceId:String,bedId:String,depth:Double,threshold:Double):Preview {
        require(v.durationUs in 1..DuckingPlanner.MAX_US){"Ducking supports projects up to two minutes."}
        val list=candidates(v)
        val voice=list.firstOrNull{it.id==voiceId}?:error("Choose an audible standalone voice clip.")
        val bed=list.firstOrNull{it.id==bedId}?:error("Choose an audible standalone music clip.")
        require(voice.id!=bed.id&&voice.trackId!=bed.trackId&&voice.mediaId!=bed.mediaId&&voice.path!=bed.path){"Select distinct voice and music tracks using separate media."}
        require(!hasVolumeKeys(voice)){"Voice has volume keyframes; this energy gate cannot account for them."}
        require(!hasVolumeKeys(bed)){"Music already has volume keyframes. Undo a previous duck or choose unkeyed music; existing animation is protected."}
        require(voice.mediaDurationUs in 1..600_000_000L){"Voice file must be at most ten minutes for bounded waveform decoding."}
        val begin=voice.sourceStartUs
        val requestedEnd=begin+(voice.durationUs*voice.speed).roundToLong()
        val end=requestedEnd.coerceAtMost(voice.mediaDurationUs)
        require(requestedEnd-end<=80_000L){"Voice duration does not match the source range."}
        require(end>begin&&end-begin<=600_000_000L){"Voice source range unavailable or too long."}
        val buckets=ceil(voice.durationUs.toDouble()/DuckingPlanner.BUCKET_US).toInt().coerceIn(1,4096)
        val peaks=waveform(voice.path,project,begin,end,buckets.toUInt())
        require(peaks.size==buckets){"Voice waveform unavailable; no change made."}
        val p=DuckingPlanner.plan(DuckingPlanner.Span(voice.startUs,voice.startUs+voice.durationUs),
            DuckingPlanner.Span(bed.startUs,bed.startUs+bed.durationUs),peaks,voice.volume,bed.volume,depth,threshold,voice.fadeInUs,voice.fadeOutUs)
        return Preview(v.revision.toString(),voice.id,bed.id,p)
    }
    fun apply(s:MobileSession,p:Preview):TimelineView {
        val current=s.view()
        require(current.revision.toString()==p.revision){"Timeline changed; analyze again."}
        require(p.envelope.keys.isNotEmpty()){"No detected activity overlaps the music."}
        val bed=candidates(current).firstOrNull{it.id==p.bedId}?:error("Music clip no longer available.")
        require(!hasVolumeKeys(bed)){"Existing volume animation is protected."}
        val batch=JSONArray()
        p.envelope.keys.forEach{k->batch.put(JSONObject().put("op","setClipKey").put("clipId",bed.id)
            .put("property","volume").put("at",k.at).put("value",k.gain))}
        return s.applyBatch(batch.toString())
    }
}
