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

internal object NativeQuietTrim {
    data class Preview(val revision:String,val clipId:String,val startUs:Long,val plan:QuietTrimPlanner.Plan)
    private fun eligible(v:TimelineView,id:String):ClipView {
        val row=v.rows.firstOrNull{r->r.kind==RowKind.AUDIO&&!r.muted&&r.clips.any{it.id==id}}
            ?:error("Choose a separate, unmuted audio clip, not the main video.")
        val c=row.clips.first{it.id==id}
        require(c.kind=="audio"&&c.audible&&!c.muted&&!c.curved&&c.speed.isFinite()&&c.speed>0&&c.path.isNotBlank())
            {"Choose audible constant-speed standalone audio."}
        require(c.startUs in 0..86_400_000_000L&&c.durationUs in QuietTrimPlanner.MIN_RETAIN_US..QuietTrimPlanner.MAX_US&&c.sourceStartUs>=0)
            {"Select an audio clip up to two minutes."}
        require(row.clips.none{it.id!=c.id&&it.startUs<c.startUs+c.durationUs&&it.startUs+it.durationUs>c.startUs})
            {"Overlapping audio on this row must be trimmed manually."}
        require(c.volume.isFinite()&&c.volume in .0001..10.0){"The source must have audible gain."}
        require(c.mediaDurationUs in 1..600_000_000L){"Use an audio file at most ten minutes for bounded waveform decoding."}
        val raw=JSONObject(c.json)
        require(!raw.has("detachedFrom")||raw.isNull("detachedFrom")){"Linked/extracted video audio is protected. Choose a standalone recording."}
        require(c.keysUs.isEmpty()&&(raw.optJSONArray("keys")?.length()?:0)==0&&c.fadeInUs==0L&&c.fadeOutUs==0L)
            {"Existing keyframes or fades are protected; trim those clips manually."}
        require((raw.optJSONArray("filters")?.length()?:0)==0){"Audio has processing effects; raw peak analysis may be misleading."}
        return c
    }
    fun analyze(v:TimelineView,project:String,id:String,threshold:Double,minQuiet:Long,pad:Long,head:Boolean,tail:Boolean):Preview {
        val c=eligible(v,id)
        val from=c.sourceStartUs
        val requestedEnd=from+(c.durationUs*c.speed).roundToLong()
        val end=requestedEnd.coerceAtMost(c.mediaDurationUs)
        require(end>from&&requestedEnd-end<=50_000L){"Trimmed timeline and source duration do not agree."}
        val buckets=ceil(c.durationUs.toDouble()/QuietTrimPlanner.BUCKET_US).toInt().coerceIn(1,4096)
        val peaks=waveform(c.path,project,from,end,buckets.toUInt())
        require(peaks.size==buckets){"Audio waveform could not be read."}
        return Preview(v.revision.toString(),id,c.startUs,QuietTrimPlanner.analyze(c.durationUs,peaks,c.volume,threshold,minQuiet,pad,head,tail))
    }
    fun apply(s:MobileSession,preview:Preview):TimelineView {
        val v=s.view()
        require(v.revision.toString()==preview.revision){"Timeline changed; analyze again."}
        val c=eligible(v,preview.clipId)
        val p=preview.plan
        require(c.startUs==preview.startUs&&c.durationUs==p.durationUs&&p.headUs>=0&&p.tailUs>=0&&p.retainedUs>=QuietTrimPlanner.MIN_RETAIN_US)
            {"Invalid or stale trim plan."}
        require(!p.entirelyQuiet&&(p.headUs>0||p.tailUs>0)){"No safe quiet-edge trim."}
        val batch=JSONArray()
        // Nonmagnetic trim: start advances with the source in-point; tail
        // shrinks. No other clips move. Do not remove internal pauses.
        if(p.headUs>0)batch.put(JSONObject().put("op","trimClip").put("clipId",c.id).put("edge","start")
            .put("delta",p.headUs/1_000_000.0).put("ripple",false))
        if(p.tailUs>0)batch.put(JSONObject().put("op","trimClip").put("clipId",c.id).put("edge","end")
            .put("delta",-p.tailUs/1_000_000.0).put("ripple",false))
        return s.applyBatch(batch.toString())
    }
}
