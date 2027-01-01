// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

import java.math.BigInteger
import java.util.Locale

/** Exact rational project time, independent of the monitor refresh rate or
 * rounded "30 FPS" labels. All timestamps are nonnegative microseconds. */
internal object TimelineNavigation {
    private val MILLION=BigInteger.valueOf(1_000_000L)
    private val usec=Regex("[0-9]{1,9}(?:\\.[0-9]{1,3})?")
    private val whole=Regex("[0-9]{1,6}")
    data class Rate(val num:Long,val den:Long) {
        val valid:Boolean get()=num in 1..1_000_000&&den in 1..1_000_000&&num.toDouble()/den<=1000.0
    }
    data class Clip(val id:String,val name:String,val kind:String,val startUs:Long,val durationUs:Long,val keyOffsets:List<Long> = emptyList())
    fun parse(text:String):Long? {
        val s=text.trim()
        if(s.length>26||s.isEmpty())return null
        val parts=s.split(':')
        if(parts.size !in 1..3||!parts.last().matches(usec)||parts.dropLast(1).any{!it.matches(whole)})return null
        val tail=parts.last().split('.')
        val seconds=tail[0].toLongOrNull()?:return null
        if(parts.size>1&&seconds>=60)return null
        val minutes=if(parts.size>=2)parts[parts.size-2].toLongOrNull()?:return null else 0L
        val hours=if(parts.size==3)parts[0].toLongOrNull()?:return null else 0L
        if(parts.size==3&&minutes>=60)return null
        val millis=tail.getOrNull(1)?.padEnd(3,'0')?.toLongOrNull()?:0L
        // Regex bounds keep the total within Long; never parse sign,
        // exponent, NaN, or silently normalize invalid clock fields.
        return (hours*3600+minutes*60+seconds)*1_000_000L+millis*1000L
    }
    fun format(t:Long):String{
        val us=t.coerceAtLeast(0);val sec=us/1_000_000
        return String.format(Locale.US,"%02d:%02d:%02d.%03d",sec/3600,sec/60%60,sec%60,us/1000%1000)
    }
    private fun n(v:Long)=BigInteger.valueOf(v)
    private fun asLong(v:BigInteger):Long?=if(v.signum()>=0&&v.bitLength()<=63)v.toLong()else null
    fun frameAt(us:Long,rate:Rate):Long?{
        if(us<0||!rate.valid)return null
        return asLong(n(us).multiply(n(rate.num)).divide(n(rate.den).multiply(MILLION)))
    }
    /** First representable microsecond of a frame, using ceiling so the
     * timestamp never rounds back into the previous frame at fractional FPS. */
    fun frameStart(index:Long,rate:Rate):Long?{
        if(index<0||!rate.valid)return null
        return runCatching{
            val divisor=n(rate.num)
            asLong(n(index).multiply(n(rate.den)).multiply(MILLION).add(divisor.subtract(BigInteger.ONE))
                .divide(divisor))
        }.getOrNull()
    }
    fun lastFrame(duration:Long,rate:Rate):Long?{
        if(duration<=0)return null
        val frame=frameAt(duration-1,rate)?:return null
        return frameStart(frame,rate)?.takeIf{it<duration}
    }
    fun step(current:Long,duration:Long,rate:Rate,direction:Int):Long?{
        if(duration<=0||current<0||current>duration||direction !in listOf(-1,1)||!rate.valid)return null
        if(current==duration)return if(direction<0)lastFrame(duration,rate)else null
        val index=frameAt(current,rate)?:return null
        if(direction<0&&index==0L)return null
        if(direction>0&&index==Long.MAX_VALUE)return null
        return frameStart(index+direction,rate)?.takeIf{it<duration}
    }
    private fun end(c:Clip):Long? {
        if(c.startUs<0||c.durationUs<=0||c.startUs>Long.MAX_VALUE-c.durationUs)return null
        return c.startUs+c.durationUs
    }
    /** Include exact project edges and deduplicate coincident edit boundaries.
     * Bad or out-of-project clips are ignored, never coerced into a fake cut. */
    fun cuts(clips:List<Clip>,duration:Long):List<Long>{
        if(duration<=0)return emptyList()
        val set=sortedSetOf(0L,duration)
        clips.forEach{c->
            val e=end(c)
            if(e!=null&&e<=duration){set+=c.startUs;set+=e}
        }
        return set.toList()
    }
    fun keys(clip:Clip?,duration:Long):List<Long>{
        val c=clip?:return emptyList()
        val e=end(c)?:return emptyList()
        if(e>duration)return emptyList()
        return c.keyOffsets.filter{it in 0..c.durationUs}.map{c.startUs+it}.distinct().sorted()
    }
    fun adjacent(points:List<Long>,current:Long,direction:Int):Long?=when(direction){
        -1->points.filter{it<current}.maxOrNull()
        1->points.filter{it>current}.minOrNull()
        else->null
    }
    fun search(clips:List<Clip>,query:String,duration:Long):List<Clip>{
        val q=query.trim().take(120).lowercase(Locale.ROOT)
        return clips.filter{c->end(c)?.let{it<=duration}==true&&(q.isEmpty()||c.name.lowercase(Locale.ROOT).contains(q)||c.kind.lowercase(Locale.ROOT).contains(q))}
            .sortedWith(compareBy<Clip>{it.startUs}.thenBy{it.kind}.thenBy{it.id})
    }
}
