// SPDX-License-Identifier: AGPL-3.0-or-later
// Host-only fixture for the Kotlin adapter's generated native API contract.
package io.github.artcraftandroid.capcraft.core
import org.json.JSONObject

enum class RowKind { MAIN,AUDIO,TEXT,OVERLAY,EFFECT }
data class ClipView(
    val id:String,val kind:String,val startUs:Long,val durationUs:Long,
    val mediaId:String="media",val path:String="/private-fixture",
    val mediaDurationUs:Long=20_000_000L,val sourceStartUs:Long=0L,
    val mediaWidth:UInt=1080u,val mediaHeight:UInt=1920u,val name:String=id,
    val audible:Boolean=kind=="audio"||kind=="video",val muted:Boolean=false,
    val volume:Double=1.0,val speed:Double=1.0,val curved:Boolean=false,
    val keysUs:List<Long> = emptyList(),val transitionId:String="",
    val fadeInUs:Long=0,val fadeOutUs:Long=0,val json:String=JSONObject().toString()
)
data class RowView(val kind:RowKind,val clips:List<ClipView>,val visible:Boolean=true,val muted:Boolean=false)
data class TimelineView(val revision:ULong,val durationUs:Long,val rows:List<RowView>,val width:UInt=1080u,val height:UInt=1920u)
data class Parameter(val key:String,val min:Double,val max:Double)
data class Package(val id:String,val kind:String,val params:List<Parameter>)
fun packages(kind:String):List<Package> = emptyList()
data class BeatCall(val begin:Long,val end:Long,val stream:UInt?,val dense:Boolean)
var lastBeatCall:BeatCall?=null
var fixtureHits:List<Long> = emptyList()
fun detectBeatsStream(path:String,project:String,begin:Long,end:Long,dense:Boolean,stream:UInt?):List<Long>{
    lastBeatCall=BeatCall(begin,end,stream,dense);return fixtureHits
}
class MobileSession(var current:TimelineView){
    var appliedRevision:ULong?=null
    var appliedCommands:String?=null
    fun view()=current
    fun applySmartEditBatch(revision:ULong,commands:String):TimelineView{
        check(revision==current.revision)
        appliedRevision=revision;appliedCommands=commands
        return current.copy(revision=revision+1uL)
    }
}
