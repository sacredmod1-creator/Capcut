// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Offline, deterministic montage director. Analysis uses native audio onsets;
 * it never invents music/tempo or pretends to have located subjects/faces.
 * Commands are internal, bounded, and use only verified built-in packages. */
object AutoEditPlanner {
    const val MAX_CLIPS = 32
    const val MAX_DURATION_US = 120_000_000L
    private const val MIN_SHOT_US = 650_000L

    enum class Style(val wire:String, val title:String, val detail:String) {
        BEAT("beat_cut","Beat Cut","Onset-aligned photo cuts, rhythmic motion and short transitions"),
        CINEMA("cinematic","Cinematic","Gentle fit-safe movement, warm glow and dissolves"),
        GLOW("glow","Glow edit","Warm particles, light accents and clean zoom transitions");
        companion object {
            fun parse(value:String):Style = entries.firstOrNull{it.wire==value}
                ?: throw McpProblem("Unknown Auto Edit style")
        }
    }
    data class Shot(
        val id:String, val kind:String, val startUs:Long, val durationUs:Long,
        val mediaWidth:Int, val mediaHeight:Int,
        val pristine:Boolean, val transitionId:String, val effects:JSONArray,
        val timingSafe:Boolean=pristine && transitionId.isEmpty() && effects.length()==0
    )
    data class Allowed(val kind:String,val minimum:Map<String,Double>,val maximum:Map<String,Double>) {
        fun accepts(values:Map<String,Double>)= values.all { (k,v) ->
            v.isFinite() && k in minimum && k in maximum && v>=minimum.getValue(k) && v<=maximum.getValue(k)
        }
    }
    data class Rhythm(val bpm:Int,val periodUs:Double,val confidence:Double)
    data class ShotPlan(
        val id:String, val startUs:Long, val endUs:Long, val previousStartUs:Long, val previousEndUs:Long,
        val aligned:Boolean,val framing:String,val effects:List<String>,val transition:String?
    ) {
        fun json()=obj("clip_id" to id,"from_start_us" to previousStartUs,"from_end_us" to previousEndUs,
            "start_us" to startUs,"end_us" to endUs,"onset_aligned" to aligned,
            "framing" to framing,"added_effects" to JSONArray(effects),"transition" to transition)
    }
    data class Plan(
        val id:String, val revision:String,val style:Style,val audioClipId:String?,
        val beats:List<Long>,val rhythm:Rhythm?,val shots:List<ShotPlan>,val notes:List<String>,
        val commands:JSONArray
    ) {
        val retimedCount:Int get()=shots.count { it.startUs != it.previousStartUs }
        val maxShiftUs:Long get()=shots.maxOfOrNull { abs(it.startUs-it.previousStartUs) } ?: 0L
        val pictureDurationUs:Long get()=shots.lastOrNull()?.endUs ?: 0L
        fun json()=obj("plan_id" to id,"revision" to revision,"style" to style.wire,
            "audio_clip_id" to audioClipId,"beat_count" to beats.size,
            "estimated_bpm" to rhythm?.bpm, "tempo_confidence" to rhythm?.confidence,
            "detected_onsets_us" to JSONArray(beats),"operation_count" to commands.length(),
            "retimed_boundaries" to retimedCount, "max_cut_shift_us" to maxShiftUs, "picture_duration_us" to pictureDurationUs,
            "shots" to JSONArray(shots.map { it.json() }),"notes" to JSONArray(notes),
            "requires_apply" to true,"offline" to true)
        fun requireCurrent(requestedPlanId:String, currentRevision:String) {
            if (requestedPlanId != id) throw McpProblem("Unknown or superseded Auto Edit plan; analyze again")
            if (revision != currentRevision) throw McpProblem("STALE_REVISION: analyze the current timeline again")
        }
    }

    private fun obj(vararg values:Pair<String,Any?>)=JSONObject().apply {
        values.forEach { (k,v)-> put(k,v ?: JSONObject.NULL) }
    }

    /** Estimate a tempo only for a sufficiently regular sequence of measured onsets.
     * Aperiodic speech, sparse transient clips and ambiguous patterns get no BPM. */
    fun tempo(onsets:List<Long>):Rhythm? {
        val allIntervals=onsets.zipWithNext { a,b -> (b-a).toDouble() }
        val intervals=allIntervals.filter { it in 250_000.0..2_000_000.0 }
        if(intervals.size<5 || intervals.size < allIntervals.size*.8) return null
        val coverage=intervals.size.toDouble()/allIntervals.size
        data class Guess(val bpm:Int,val score:Double,val direct:Double)
        val guesses=(60..180).map { bpm->
            val p=60_000_000.0/bpm
            var good=0.0;var direct=0.0
            intervals.forEach { i->
                val multiple=(i/p).roundToInt()
                if(multiple in 1..4 && abs(i-p*multiple)<=maxOf(45_000.0,p*.11)){
                    good += when(multiple){1->1.0;2->.82;else->.55}
                    if(multiple==1) direct++
                }
            }
            Guess(bpm,good/intervals.size,direct/intervals.size)
        }
        val best=guesses.maxWithOrNull(compareBy<Guess>{it.score}.thenBy{it.direct}
            .thenBy { bpm->-abs(60_000_000.0/bpm.bpm-intervals.sorted()[intervals.size/2]) }) ?: return null
        if(best.score*coverage<.72 || best.direct<.40)return null
        // Derive the precise pulse from matching measured intervals rather than grid search rounding.
        val p=60_000_000.0/best.bpm
        val good=intervals.mapNotNull { i->
            val m=(i/p).roundToInt()
            if(m in 1..4 && abs(i-m*p)<=maxOf(45_000.0,p*.11)) i/m else null
        }.sorted()
        val period=good[good.size/2]
        return Rhythm((60_000_000.0/period).roundToInt().coerceIn(60,180),period,best.score*coverage)
    }

    fun plan(revision:String,style:Style,shots:List<Shot>,canvasWidth:Int,canvasHeight:Int,
             audioClipId:String?,onsetsUs:List<Long>,retimeImages:Boolean,
             simpleMontage:Boolean,catalog:Map<String,Allowed>,notesIn:List<String> = emptyList(),strongPunch:Boolean=false):Plan {
        if (shots.isEmpty()) throw McpProblem("Add photos or videos to the main track first")
        if (shots.size>MAX_CLIPS) throw McpProblem("Auto Edit supports at most $MAX_CLIPS main clips per plan")
        if (canvasWidth<=0||canvasHeight<=0) throw McpProblem("Invalid project canvas")
        if (shots.any{it.kind !in listOf("image","video") || it.startUs<0 || it.durationUs<=0 ||
                    it.startUs>MAX_DURATION_US || it.durationUs>MAX_DURATION_US})
            throw McpProblem("Auto Edit requires a main picture track up to two minutes")
        if(shots.map{it.id}.toSet().size!=shots.size) throw McpProblem("Duplicate clip ID")
        if(shots.first().startUs!=0L || shots.zipWithNext().any{(a,b)->abs(a.startUs+a.durationUs-b.startUs)>1000L})
            throw McpProblem("Auto Edit requires a continuous main picture track")
        val end=shots.last().startUs+shots.last().durationUs
        if(end>MAX_DURATION_US) throw McpProblem("Auto Edit supports projects up to two minutes")
        val notes=notesIn.toMutableList()
        val beats=if(audioClipId!=null)onsetsUs.filter{it in 0..end}.distinct().sorted().take(1600) else emptyList()
        val rhythm=tempo(beats)
        if(audioClipId==null)notes+="No active music track: using style motion and unaltered timing. Import/add your audio first to sync cuts."
        else if(beats.size<2)notes+="No reliable onsets detected. Existing timing is kept; no estimated BPM."
        else if(rhythm==null)notes+="Irregular onsets detected; cuts can align to nearby hits, but no tempo-driven pulse is invented."
        val allowRetime=style!=Style.CINEMA && retimeImages && simpleMontage && shots.all{it.kind=="image" && it.pristine && it.timingSafe && it.transitionId.isEmpty() && it.effects.length()==0}
            && beats.size>=2 && shots.all{it.durationUs>=MIN_SHOT_US}
            && shots.zipWithNext().all{(a,b)->abs(a.startUs+a.durationUs-b.startUs)<=1L}
            && abs(shots.sumOf{it.durationUs}-end)<=1L
        if(retimeImages && !allowRetime && style!=Style.CINEMA && beats.size>=2)
            notes+="Timing preserved for videos, manually edited pictures/effects/transitions, linked tracks, short shots or other existing layers."
        if(!retimeImages) notes+="Cut timing changes were disabled."
        val starts=shots.map{it.startUs}.toMutableList()
        val aligned=MutableList(shots.size){false}
        if(allowRetime){
            for(i in 1 until shots.size){
                val original=shots[i].startUs
                val maxShift=minOf(700_000L, shots[i-1].durationUs/4, shots[i].durationUs/4)
                val floor=starts[i-1]+MIN_SHOT_US
                val ceiling=(shots.getOrNull(i+1)?.startUs ?: end)-MIN_SHOT_US
                val hit=beats.filter{it in floor..ceiling && abs(it-original)<=maxShift}
                    .minByOrNull{abs(it-original)}
                if(hit!=null){starts[i]=hit;aligned[i]=true}
            }
        } else {
            starts.forEachIndexed{i,t->aligned[i]=beats.any{abs(it-t)<=20_000L}}
        }

        val commands=JSONArray()
        // Each ripple trim shifts following main clips but never their durations; all
        // lengths below are computed from the complete target timeline. Total runtime
        // is preserved, and this is permitted only on unlinked standalone photo edits.
        shots.forEachIndexed{i,c->
            val len=(starts.getOrNull(i+1)?:end)-starts[i]
            if(allowRetime && len!=c.durationUs)
                commands.put(obj("op" to "trimClip","clipId" to c.id,"edge" to "end","delta" to (len-c.durationUs)/1e6,"ripple" to true))
        }
        val summaries=mutableListOf<ShotPlan>()
        var missingPackage=false
        val canvasAspect=canvasWidth.toDouble()/canvasHeight
        shots.forEachIndexed { i,c->
            val start=starts[i]
            val finish=starts.getOrNull(i+1)?:end
            val length=finish-start
            val visual=if(c.mediaWidth>0&&c.mediaHeight>0) c.mediaWidth.toDouble()/c.mediaHeight else null
            val aspectText=if(visual==null)"unknown dimensions" else
                if(abs(kotlin.math.ln(visual/canvasAspect))<.06)"matched canvas" else "mixed aspect"
            // Fit-safe photo motion from 0.94–0.98 to 1.0; all pixels remain inside
            // the fitted frame. No automatic face claim, rotation, crop, or pan.
            val framing=if(c.kind=="image" && c.pristine && length>=900_000L) {
                val limit=(48/shots.size).coerceIn(1,12)
                val hits=if(style==Style.BEAT && !strongPunch)beats.filter { it in start until (finish-100_000L) } else emptyList()
                // Drop dense events evenly, preserve actual times of selected hits,
                // and keep a bounded plan even for two minutes of audio.
                val stride=(hits.size.toDouble()/limit).let{kotlin.math.ceil(it).toInt().coerceAtLeast(1)}
                val pulses=hits.filterIndexed{index,_->index%stride==0}.take(limit)
                if(pulses.isNotEmpty()){
                    val points=sortedMapOf(0L to .97, length to .97)
                    pulses.forEach{hit->
                        val at=hit-start
                        points[(at-70_000L).coerceAtLeast(0L)]=.97
                        points[at]=1.0
                        points[(at+140_000L).coerceAtMost(length)]=.97
                    }
                    points.forEach{(at,scale)->commands.put(obj("op" to "setClipKey","clipId" to c.id,
                        "property" to "scale","at" to at.toDouble()/length,"value" to scale))}
                    "Fit-safe beat pulse • $aspectText"
                } else {
                val from=if(style==Style.CINEMA).96 else if(style==Style.GLOW).97 else .98
                val a=if(i%2==0)from else 1.0
                val b=if(i%2==0)1.0 else from
                commands.put(obj("op" to "setClipKey","clipId" to c.id,"property" to "scale","at" to 0.0,"value" to a))
                commands.put(obj("op" to "setClipKey","clipId" to c.id,"property" to "scale","at" to 1.0,"value" to b))
                "Fit-safe motion • $aspectText"
                }
            } else "Existing framing kept • $aspectText"

            val effects=mutableListOf<String>()
            val chain=JSONArray(c.effects.toString()) // keep every existing effect and its params unchanged
            fun effect(id:String,params:Map<String,Double>){
                if(chain.length()>=6 || (0 until chain.length()).any{chain.optJSONObject(it)?.optString("id")==id})return
                val p=catalog[id]
                if(p?.kind!="effect" || !p.accepts(params)){missingPackage=true;return}
                chain.put(obj("id" to id,"params" to JSONObject(params)))
                effects+=id
            }
            val patch=JSONObject()
            if(length>=MIN_SHOT_US){
                when(style){
                    Style.BEAT-> {
                        // Beat Punch adds crop/translation to the picture. Only use it
                        // when the user selected Beat Cut, the clip was fit-untouched,
                        // geometry is known and a real tempo plus a nearby hit exists.
                        val nearest=beats.minByOrNull{abs(it-start)}
                        val pulse=if(nearest!=null && abs(nearest-start)<=maxOf(150_000.0,(rhythm?.periodUs?:0.0)/2)) nearest else null
                        if(strongPunch && rhythm!=null && pulse!=null && c.pristine && visual!=null && length>=900_000L){
                            val cycles=(start-pulse)/rhythm.periodUs
                            val phase=((cycles%1+1)%1*100.0).roundToInt().coerceIn(0,100).toDouble()
                            // Restrained amount for the mixed-aspect and edge-filled images.
                            effect("capcraft.beat-punch",mapOf("amount" to 22.0,"bpm" to rhythm.bpm.toDouble(),"phase" to phase))
                        } else effect("capcraft.light-leak",mapOf("amount" to 12.0,"speed" to 22.0))
                    }
                    Style.CINEMA->effect("concat.vignette",mapOf("strength" to 16.0))
                    Style.GLOW->if(i%2==0)effect("capcraft.embers",mapOf("amount" to 22.0,"speed" to 28.0,"size" to 28.0))
                        else effect("capcraft.light-leak",mapOf("amount" to 19.0,"speed" to 24.0))
                }
                if(i==0 && length>=1_400_000L && c.effects.length()==0)
                    effect("capcraft.fade-in",mapOf("span" to .3))
                if(i==shots.lastIndex && length>=1_400_000L && c.effects.length()==0)
                    effect("capcraft.fade-out",mapOf("span" to .4))
            }
            if(effects.isNotEmpty()) patch.put("videoEffects",chain)
            var transition:String?=null
            // Never replace a hand-selected transition. Keep them short enough
            // for the real spans, and avoid repetitive strobe/flash sequences.
            if(i>0 && c.transitionId.isEmpty()){
                val preceding=start-starts[i-1]
                if(minOf(preceding,length)>=MIN_SHOT_US){
                    val wanted=when(style){
                        Style.CINEMA->"concat.dissolve"
                        Style.GLOW->if(i%2==0)"concat.blur-dissolve" else "concat.light-leak-flash"
                        Style.BEAT->if(i%2==0)"concat.zoom-transition" else "concat.blur-dissolve"
                    }
                    if(catalog[wanted]?.kind=="transition"){
                        val base=if(style==Style.CINEMA)350_000L else if(style==Style.GLOW)240_000L else 180_000L
                        val duration=minOf(base,preceding/4,length/4)
                        if(duration>=100_000L){
                            patch.put("transitionIn",obj("id" to wanted,"duration" to duration/1e6))
                            transition=wanted
                        }
                    } else missingPackage=true
                }
            }
            if(patch.length()>0) commands.put(obj("op" to "updateClip","clipId" to c.id,"patch" to patch))
            summaries+=ShotPlan(c.id,start,finish,c.startUs,c.startUs+c.durationUs,aligned[i],framing,effects,transition)
        }
        if(missingPackage)notes+="One or more suggested packages were unavailable or incompatible; those steps were omitted."
        notes+="Audio, overlay/text layers, original media, and existing effects/transitions are retained. No uploads or music downloads."
        if(style==Style.BEAT && strongPunch && rhythm!=null)notes+="Optional punch effect uses measured cadence and phase with restrained crop. Fit-safe keys do not crop the source."
        else if(style==Style.BEAT && beats.isNotEmpty())notes+="Fit-safe pulse keys peak on measured onsets; no framing enlargement past the original fit."
        else notes+="Fit-safe framing uses media geometry, not face recognition."
        notes+="Preview the plan, apply once, then use Undo or edit the native clips individually."
        if(commands.length()>384)throw McpProblem("Plan too large")
        return Plan(UUID.randomUUID().toString(),revision,style,audioClipId,beats,rhythm,summaries,notes,commands)
    }
}
