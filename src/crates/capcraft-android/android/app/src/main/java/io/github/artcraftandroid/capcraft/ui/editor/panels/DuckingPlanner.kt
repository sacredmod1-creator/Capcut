// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Measured peak-energy gate, not speech recognition. All times are timeline microseconds. */
internal object DuckingPlanner {
    const val MAX_US=120_000_000L
    // Native FFmpeg volume expressions nest one if per key. Bound to a
    // parser-tested size; never replace the user's audio with a failed graph.
    const val MAX_KEYS=56
    const val BUCKET_US=80_000L
    data class Span(val start:Long,val end:Long)
    data class Key(val at:Double,val gain:Double)
    data class Plan(val ranges:List<Span>,val keys:List<Key>,val originalGain:Double,val quietGain:Double)
    fun plan(voice:Span,bed:Span,peaks:List<Float>,voiceGain:Double,bedGain:Double,depth:Double,
             threshold:Double,fadeIn:Long=0L,fadeOut:Long=0L):Plan {
        require(voice.start>=0&&bed.start>=0&&voice.end>voice.start&&bed.end>bed.start)
        require(voice.end<=MAX_US&&bed.end<=MAX_US)
        require(peaks.isNotEmpty()&&peaks.size<=4096&&peaks.all{it.isFinite()&&it in 0f..1f})
        require(voiceGain.isFinite()&&voiceGain>0&&bedGain.isFinite()&&bedGain>0)
        require(depth.isFinite()&&depth in .1.. .9&&threshold.isFinite()&&threshold in .01.. .35)
        require(fadeIn>=0&&fadeOut>=0)
        val quiet=bedGain*(1-depth)
        val vd=voice.end-voice.start
        val bd=bed.end-bed.start
        if(voice.start>=bed.end||voice.end<=bed.start)return Plan(emptyList(),emptyList(),bedGain,quiet)
        // Detect consecutive active bins (at least ~160ms by default),
        // reducing isolated clicks. Apply the source fader and fades.
        val activity=peaks.mapIndexed { i,peak ->
            val t=(i+.5)*vd/peaks.size
            val fade=min(if(fadeIn>0) t/fadeIn else 1.0,if(fadeOut>0)(vd-t)/fadeOut else 1.0).coerceIn(0.0,1.0)
            peak*voiceGain*fade>=threshold
        }
        val spans=mutableListOf<Span>()
        var i=0
        while(i<activity.size){
            if(!activity[i]){i++;continue}
            val first=i
            while(i<activity.size&&activity[i])i++
            val start=voice.start+vd*first/activity.size
            val end=voice.start+vd*i/activity.size
            if(end-start>=120_000L&&end>bed.start&&start<bed.end){
                // Merge short word gaps to reduce pumping.
                val previous=spans.lastOrNull()
                if(previous!=null&&start-previous.end<=450_000L){spans[spans.lastIndex]=Span(previous.start,end)}
                else spans+=Span(start,end)
            }
        }
        if(spans.isEmpty())return Plan(emptyList(),emptyList(),bedGain,quiet)
        val count=ceil(bd.toDouble()/max(BUCKET_US.toDouble(),bd/400.0)).toInt().coerceIn(1,400)
        // Rust's KEY_EPSILON is .002. A uniform grid of <=400 divisions
        // ensures every generated key is distinct; include exact bed edges.
        val step=bd.toDouble()/count
        val attack=max(180_000.0,step*1.5)
        val release=max(450_000.0,step*2)
        fun at(t:Double):Double {
            var reduction=0.0
            for(s in spans){
                val k=when {
                    t<s.start -> (1.0-(s.start-t)/attack).coerceIn(0.0,1.0)
                    t<=s.end -> 1.0
                    else -> (1.0-(t-s.end)/release).coerceIn(0.0,1.0)
                }
                reduction=max(reduction,k)
            }
            return bedGain*(1-depth*reduction)
        }
        val all=(0..count).map { idx -> Key(idx.toDouble()/count,at(bed.start+bd.toDouble()*idx/count)) }
        // Remove collinear interior points, retaining precise shoulders.
        // Require an explicit shorter/reanalyzed selection if the native
        // volume-expression depth would otherwise become unsafe.
        val keys=mutableListOf<Key>()
        for(key in all){
            while(keys.size>=2){
                val a=keys[keys.size-2];val b=keys.last()
                val expected=a.gain+(key.gain-a.gain)*(b.at-a.at)/(key.at-a.at)
                if(kotlin.math.abs(expected-b.gain)<=1e-9*max(1.0,bedGain))keys.removeAt(keys.lastIndex) else break
            }
            keys+=key
        }
        require(keys.size<=MAX_KEYS){"Too many activity regions for one music clip. Use a shorter voice/music section or raise the energy threshold."}
        val effective=spans.map{Span(max(it.start,bed.start),min(it.end,bed.end))}
        return Plan(effective,if(keys.all{it.gain==bedGain})emptyList() else keys,bedGain,quiet)
    }
}
