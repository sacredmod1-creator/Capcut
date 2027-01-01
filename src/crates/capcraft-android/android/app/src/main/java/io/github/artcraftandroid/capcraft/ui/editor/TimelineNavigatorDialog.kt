// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import java.util.Locale

/** Accessible alternatives to dragging the timeline canvas. Navigation and
 * selection only: this dialog never submits an editing or export command. */
@Composable
internal fun TimelineNavigatorDialog(vm:EditorViewModel,onDismiss:()->Unit) {
    val t=vm.timeline
    val duration=(t?.durationUs?:0L).coerceAtLeast(0L)
    val now=vm.playhead.coerceIn(0L,duration)
    val rate=TimelineNavigation.Rate(t?.fpsNum?:0L,t?.fpsDen?:0L)
    val clips=remember(t?.revision) {
        t?.rows.orEmpty().flatMap{row->row.clips.map{c->
            TimelineNavigation.Clip(c.id,c.name.ifBlank{c.text.ifBlank{c.kind}}.take(140),
                row.kind.name.lowercase(Locale.ROOT),c.startUs,c.durationUs,c.keysUs)
        }}
    }
    val selected=clips.firstOrNull{it.id==vm.selected}
    val cuts=remember(clips,duration){TimelineNavigation.cuts(clips,duration)}
    val keys=remember(selected,duration){TimelineNavigation.keys(selected,duration)}
    var tab by remember{mutableIntStateOf(0)}
    var input by remember{mutableStateOf(TimelineNavigation.format(now))}
    var error by remember{mutableStateOf<String?>(null)}
    var query by remember{mutableStateOf("")}
    val matches=remember(clips,query,duration){TimelineNavigation.search(clips,query,duration)}
    val enabled=duration>0&&vm.busy==null

    fun jump(at:Long){
        if(!enabled||at !in 0..duration)return
        vm.scrub(at)
        input=TimelineNavigation.format(at)
        error=null
    }
    fun typed(){
        val parsed=TimelineNavigation.parse(input)
        if(parsed==null)error="Use seconds or HH:MM:SS.mmm."
        else if(parsed>duration)error="Time is beyond this project's end."
        else jump(parsed)
    }
    val frame=TimelineNavigation.frameAt(if(now==duration&&duration>0)duration-1 else now,rate)
    val total=if(duration>0)TimelineNavigation.frameAt(duration-1,rate)?.let{it+1}else null
    AlertDialog(onDismissRequest=onDismiss,title={Text("Timeline navigator",style=Type.Title)},
        text={
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    FilterChip(selected=tab==0,onClick={tab=0},label={Text("Precise time")})
                    FilterChip(selected=tab==1,onClick={tab=1},label={Text("Find clips")})
                }
                Text("${TimelineNavigation.format(now)} / ${TimelineNavigation.format(duration)}",style=Type.BodyStrong)
                if(frame!=null&&total!=null)Text("Frame ${frame+1} of $total • ${String.format(Locale.US,"%.2f",rate.num.toDouble()/rate.den)} fps",style=Type.Small)
                if(tab==0){
                    Column(Modifier.fillMaxWidth().heightIn(max=400.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement=Arrangement.spacedBy(8.dp)){
                        OutlinedTextField(value=input,onValueChange={input=it.take(26);error=null},
                            label={Text("Go to time")},placeholder={Text("00:01:23.450")},
                            singleLine=true,isError=error!=null,enabled=enabled,modifier=Modifier.fillMaxWidth())
                        error?.let{Text(it,style=Type.Small.copy(color=Palette.Danger))}
                        Text("Seconds or HH:MM:SS.mmm; frame steps use the exact project FPS.",style=Type.Small)
                        Button(onClick={typed()},enabled=enabled,modifier=Modifier.fillMaxWidth()){Text("Jump to time")}
                        val previous=TimelineNavigation.step(now,duration,rate,-1)
                        val next=TimelineNavigation.step(now,duration,rate,1)
                        Text("Frame by frame",style=Type.BodyStrong)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            OutlinedButton(enabled=enabled&&previous!=null,onClick={previous?.let(::jump)},modifier=Modifier.weight(1f)){Text("−1 frame")}
                            OutlinedButton(enabled=enabled&&next!=null,onClick={next?.let(::jump)},modifier=Modifier.weight(1f)){Text("+1 frame")}
                        }
                        Text("Edit boundaries",style=Type.BodyStrong)
                        val prevCut=TimelineNavigation.adjacent(cuts,now,-1)
                        val nextCut=TimelineNavigation.adjacent(cuts,now,1)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            OutlinedButton(enabled=enabled&&prevCut!=null,onClick={prevCut?.let(::jump)},modifier=Modifier.weight(1f)){Text("Previous cut")}
                            OutlinedButton(enabled=enabled&&nextCut!=null,onClick={nextCut?.let(::jump)},modifier=Modifier.weight(1f)){Text("Next cut")}
                        }
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            OutlinedButton(enabled=enabled&&now>0,onClick={jump(0)},modifier=Modifier.weight(1f)){Text("Start")}
                            OutlinedButton(enabled=enabled&&now<duration,onClick={jump(duration)},modifier=Modifier.weight(1f)){Text("End")}
                        }
                        if(selected!=null){
                            Text("Selected: ${selected.name}",style=Type.BodyStrong,maxLines=1)
                            val end=selected.startUs+selected.durationUs
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                OutlinedButton(enabled=enabled&&selected.startUs in 0..duration,onClick={jump(selected.startUs)},modifier=Modifier.weight(1f)){Text("Clip start")}
                                OutlinedButton(enabled=enabled&&end in 0..duration,onClick={jump(end)},modifier=Modifier.weight(1f)){Text("Clip end")}
                            }
                            val prevKey=TimelineNavigation.adjacent(keys,now,-1)
                            val nextKey=TimelineNavigation.adjacent(keys,now,1)
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                OutlinedButton(enabled=enabled&&prevKey!=null,onClick={prevKey?.let(::jump)},modifier=Modifier.weight(1f)){Text("Previous key")}
                                OutlinedButton(enabled=enabled&&nextKey!=null,onClick={nextKey?.let(::jump)},modifier=Modifier.weight(1f)){Text("Next key")}
                            }
                        }
                    }
                }else{
                    OutlinedTextField(query,{query=it.take(120)},singleLine=true,label={Text("Find by name or track")},
                        modifier=Modifier.fillMaxWidth())
                    Text("${matches.size} matching clips • scroll to browse",style=Type.Small)
                    if(vm.chosen!=null)Text("Exit multi-select to select a clip by this list. Jump remains available.",style=Type.Small.copy(color=Palette.Gold))
                    if(matches.isEmpty())Text("No clips match.",style=Type.Small)
                    else LazyColumn(Modifier.fillMaxWidth().heightIn(max=360.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        items(matches,key={it.id}){clip->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Palette.Card).padding(10.dp)){
                                Text(clip.name,style=Type.BodyStrong,maxLines=2)
                                Text(clip.kind.replaceFirstChar{it.uppercase()}+" • "+TimelineNavigation.format(clip.startUs)+" → "+
                                    TimelineNavigation.format(clip.startUs+clip.durationUs),style=Type.Small)
                                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){
                                    TextButton(enabled=enabled,modifier=Modifier.semantics{contentDescription="Jump to ${clip.name}"},onClick={
                                        vm.clip(clip.id)?.let{current->jump(current.startUs);onDismiss()}
                                    }){Text("Jump")}
                                    TextButton(enabled=enabled&&vm.chosen==null,modifier=Modifier.semantics{contentDescription="Select and jump to ${clip.name}"},onClick={
                                        vm.clip(clip.id)?.let{current->vm.select(current.id);jump(current.startUs);onDismiss()}
                                    }){Text("Select + jump")}
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton={TextButton(onClick=onDismiss){Text("Done")}})
}
