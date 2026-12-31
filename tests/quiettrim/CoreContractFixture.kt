// Host-only source-shaped Kotlin binding fixture. Never included in Android builds.
package io.github.artcraftandroid.capcraft.core

enum class RowKind { AUDIO, MAIN }
data class ClipView(
    val id:String,val trackId:String,val mediaId:String,val path:String,
    val kind:String="audio",val audible:Boolean=true,val muted:Boolean=false,
    val curved:Boolean=false,val volume:Double=1.0,val durationUs:Long=5_000_000,
    val speed:Double=1.0,val sourceStartUs:Long=0,val mediaDurationUs:Long=10_000_000,
    val startUs:Long=0,val fadeInUs:Long=0,val fadeOutUs:Long=0,val json:String="{}",
    val keysUs:List<Long> = emptyList()
)
data class RowView(val kind:RowKind,val muted:Boolean,val clips:List<ClipView>)
data class TimelineView(val revision:ULong,val durationUs:Long,val rows:List<RowView>)
class MobileSession(var current:TimelineView) {
    var batch:String?=null
    fun view()=current
    fun applyBatch(commands:String):TimelineView { check(batch==null);batch=commands;current=current.copy(revision=current.revision+1uL);return current }
}
object WaveformFixture {var request:List<Any>?=null}
fun waveform(path:String,project:String,fromUs:Long,toUs:Long,buckets:UInt):List<Float>{
    WaveformFixture.request=listOf(path,project,fromUs,toUs,buckets)
    return List(buckets.toInt()){if(it in 20..39||it in 50..79).4f else .001f}
}
