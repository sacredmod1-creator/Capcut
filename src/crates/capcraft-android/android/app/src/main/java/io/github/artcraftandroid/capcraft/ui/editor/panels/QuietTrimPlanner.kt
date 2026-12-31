// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import kotlin.math.max

/** Conservative raw-audio peak analysis; does not identify language or words. */
internal object QuietTrimPlanner {
    const val MAX_US=120_000_000L
    const val BUCKET_US=50_000L
    const val MIN_RETAIN_US=350_000L
    const val MAX_PAUSES=80
    data class Pause(val startUs:Long,val endUs:Long)
    data class Plan(val durationUs:Long,val headUs:Long,val tailUs:Long,val pauses:List<Pause>,
                    val totalPauses:Int,val entirelyQuiet:Boolean,val waveform:List<Float>) {
        val retainedUs:Long get()=durationUs-headUs-tailUs
    }
    fun analyze(duration:Long,peaks:List<Float>,gain:Double,threshold:Double,minQuiet:Long,pad:Long,
                trimHead:Boolean=true,trimTail:Boolean=true):Plan {
        require(duration in MIN_RETAIN_US..MAX_US){"Choose an audio clip from 0.35 to 120 seconds."}
        require(peaks.isNotEmpty()&&peaks.size<=4096&&peaks.all{it.isFinite()&&it in 0f..1f}){"Invalid waveform data."}
        require(gain.isFinite()&&gain in .0001..10.0)
        require(threshold.isFinite()&&threshold in .005.. .15)
        require(minQuiet in 250_000L..2_000_000L&&pad in 50_000L..500_000L)
        // A bin is active if even one sample exceeds the peak threshold.
        // This deliberately preserves clicks/breaths rather than classifying them.
        val active=peaks.map { it.toDouble()*gain>threshold }
        val first=active.indexOfFirst{it}
        val last=active.indexOfLast{it}
        val wave=peaks.chunked(max(1,(peaks.size+199)/200)).map{chunk->(chunk.maxOrNull()!!*gain).coerceIn(0.0,1.0).toFloat()}
        if(first<0)return Plan(duration,0,0,emptyList(),0,true,wave)
        fun boundary(i:Int)=duration*i/peaks.size
        val leading=boundary(first)
        val trailing=duration-boundary(last+1)
        var head=if(trimHead&&leading>=minQuiet)max(0L,leading-pad) else 0L
        var tail=if(trimTail&&trailing>=minQuiet)max(0L,trailing-pad) else 0L
        // Never erase a clip, even when only a short impulse remains.
        // Keep additional original material by reducing the shorter edge cut first.
        val excess=(MIN_RETAIN_US-(duration-head-tail)).coerceAtLeast(0L)
        if(excess>0){
            val fromTail=minOf(tail,excess);tail-=fromTail;head=(head-(excess-fromTail)).coerceAtLeast(0L)
        }
        val pauses=mutableListOf<Pause>()
        var total=0;var i=first+1
        while(i<last){
            if(active[i]){i++;continue}
            val a=i
            while(i<last&&!active[i])i++
            val start=boundary(a);val end=boundary(i)
            if(end-start>=minQuiet){
                total++
                if(pauses.size<MAX_PAUSES)pauses+=Pause(start,end)
            }
        }
        return Plan(duration,head,tail,pauses,total,false,wave)
    }
}
