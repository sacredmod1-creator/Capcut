// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Button
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewModelScope
import io.github.artcraftandroid.capcraft.core.RowKind
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.mcp.AutoEditPlanner
import io.github.artcraftandroid.capcraft.mcp.McpProblem
import io.github.artcraftandroid.capcraft.mcp.NativeAutoEdit
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** Native Auto Edit UI: review real onset-derived shot timings before committing
 * an undoable batch. Nothing gets uploaded/downloaded or recut behind the user's back. */
@Composable
fun AutoEditDialog(vm:EditorViewModel,onDismiss:()->Unit) {
    val scope=rememberCoroutineScope()
    var style by remember{mutableStateOf(AutoEditPlanner.Style.BEAT)}
    var retime by remember{mutableStateOf(true)}
    var strongPunch by remember{mutableStateOf(false)}
    var audio by remember{mutableStateOf<String?>(null)}
    var plan by remember{mutableStateOf<AutoEditPlanner.Plan?>(null)}
    var planning by remember{mutableStateOf(false)}
    var applying by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf<String?>(null)}
    var showAllShots by remember{mutableStateOf(false)}
    var showAllAudio by remember{mutableStateOf(false)}
    val scroll=rememberScrollState()
    LaunchedEffect(plan?.id) { showAllShots=false; scroll.scrollTo(0) }
    val disabled=planning||applying
    val timeline=vm.timeline
    val stale=plan!=null&&plan?.revision!=timeline?.revision?.toString()
    val tracks=remember(timeline?.revision){timeline?.let{NativeAutoEdit.audioOptions(it)}.orEmpty()}
    fun localError(t:Throwable)= (t as? McpProblem)?.message ?: "Smart Edit could not complete this step. Your media is unchanged."
    fun analyze(){
        val s=vm.session ?: return
        if(disabled || vm.busy!=null)return
        planning=true
        plan=null
        error=null
        val selectedStyle=style.wire;val selectedAudio=audio;val retimeImages=retime;val punch=strongPunch
        scope.launch{
            try{
                val result=withContext(Threads.commands){runCatching{
                    NativeAutoEdit.plan(s,s.view(),vm.path,selectedStyle,selectedAudio,retimeImages,punch)
                }}
                if(vm.session===s)result.onSuccess{plan=it}.onFailure{error=localError(it)}
            } finally {planning=false}
        }
    }
    fun apply(){
        val p=plan?:return
        val s=vm.session?:return
        if(disabled||stale||vm.busy!=null||p.commands.length()==0)return
        applying=true;error=null
        vm.stop()
        vm.busy="Applying Smart Edit"
        // Use the ViewModel scope so a committed native edit is reflected even
        // if Android removes the dialog while the batch is in progress.
        vm.viewModelScope.launch{
            try {
                val result=withContext(Threads.commands){runCatching{
                    val editor=NativeAutoEdit.apply(s,p,p.id)
                    val saved=runCatching{s.save()}.isSuccess
                    editor to saved
                }}
                result.onSuccess{(next,saved)->
                    if(vm.session===s){
                        vm.applyView(next);vm.message=if(saved)"Smart Edit applied • Undo available" else "Smart Edit applied; save again"
                    }
                    onDismiss()
                }.onFailure{error=localError(it)}
            }finally{
                vm.busy=null
                applying=false
            }
        }
    }
    fun time(us:Long)=String.format(Locale.US,"%.2fs",us/1e6)
    AlertDialog(
        onDismissRequest={if(!applying)onDismiss()},
        title={
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(Palette.ActionGradient),contentAlignment=Alignment.Center){
                    Glyph(LucideIcons.WandSparkles,Palette.OnAccent,size=25.dp)
                }
                Column{Text("Smart Edit",style=Type.Title);Text("Your offline editing assistant",style=Type.Small)}
            }
        },
        properties=DialogProperties(dismissOnBackPress=!applying,dismissOnClickOutside=!applying),
        text={
            Column(Modifier.fillMaxWidth().heightIn(max=490.dp).verticalScroll(scroll),
                verticalArrangement=Arrangement.spacedBy(10.dp)){
                if(plan==null){
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Palette.StudioGradient).padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Text("Make every cut count",style=Type.BodyStrong)
                    Text("Choose a look. Analyze your actual soundtrack. Review the plan, then apply it as one undoable timeline edit.",style=Type.Small)
                    Text("No upload • Native editing • Keep your media",style=Type.Tiny.copy(color=Palette.Mint))
                }
                val pictureCount=timeline?.rows.orEmpty().filter{it.kind==RowKind.MAIN}.sumOf{it.clips.size}
                Text("${pictureCount} picture clips • ${tracks.size} soundtrack options",style=Type.Small)
                Text("1. Choose a style",style=Type.BodyStrong)
                AutoEditPlanner.Style.entries.forEach { option->
                    val tint=when(option){AutoEditPlanner.Style.BEAT->Palette.Mint;AutoEditPlanner.Style.CINEMA->Palette.Gold;AutoEditPlanner.Style.GLOW->Palette.Rose}
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                        .background(if(style==option) tint.copy(alpha=.13f) else Palette.Card)
                        .border(1.dp,if(style==option)tint else Palette.Divider,RoundedCornerShape(13.dp))
                        .clickable(enabled=!disabled){style=option;plan=null;error=null}.padding(10.dp),
                        horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
                        val icon=when(option){AutoEditPlanner.Style.BEAT->LucideIcons.WandSparkles;AutoEditPlanner.Style.CINEMA->LucideIcons.Sparkles;AutoEditPlanner.Style.GLOW->LucideIcons.Sparkles}
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha=.18f)),contentAlignment=Alignment.Center){Glyph(icon,tint,size=20.dp)}
                        Column(Modifier.weight(1f)){
                            Text(option.title,style=Type.BodyStrong)
                            Text(option.detail,style=Type.Small)
                        }
                        RadioButton(selected=style==option,onClick=null,enabled=!disabled)
                    }
                }
                Text("2. Control timing and framing",style=Type.BodyStrong)
                Row(verticalAlignment=Alignment.CenterVertically){
                    Checkbox(checked=retime,onCheckedChange={retime=it;plan=null},enabled=!disabled&&style!=AutoEditPlanner.Style.CINEMA)
                    Text("Align simple photo cuts to nearby audio hits (keep total length)",style=MaterialTheme.typography.bodySmall)
                }
                if(style==AutoEditPlanner.Style.BEAT)Row(verticalAlignment=Alignment.CenterVertically){
                    Checkbox(checked=strongPunch,onCheckedChange={strongPunch=it;plan=null},enabled=!disabled)
                    Text("Stronger punch (may crop picture edges)",style=MaterialTheme.typography.bodySmall)
                }
                Text("3. Soundtrack",style=Type.BodyStrong)
                if(tracks.isEmpty())Text("No active supported audio clip. Add music or enable source sound. The style can still apply without invented beats.",style=Type.Small.copy(color=Palette.Gold))
                else Text("Auto chooses standalone music. Choose an embedded source explicitly when you want its sound analyzed.",style=Type.Small)
                Row(Modifier.fillMaxWidth().clickable(enabled=!disabled){audio=null;plan=null},verticalAlignment=Alignment.CenterVertically){
                    RadioButton(selected=audio==null,onClick={audio=null;plan=null},enabled=!disabled)
                    Text("Auto • prefers standalone soundtrack",style=MaterialTheme.typography.bodySmall)
                }
                (if(showAllAudio)tracks else tracks.take(8)).forEach { clip->
                    Row(Modifier.fillMaxWidth().clickable(enabled=!disabled){audio=clip.id;plan=null},verticalAlignment=Alignment.CenterVertically){
                        RadioButton(selected=audio==clip.id,onClick={audio=clip.id;plan=null},enabled=!disabled)
                        Column(Modifier.weight(1f)){
                            Text(clip.name.ifBlank{clip.id},style=MaterialTheme.typography.bodySmall,maxLines=1)
                            Text((if(clip.kind=="audio")"Audio clip" else "Embedded video audio")+" • "+time(clip.startUs)+" – "+time(clip.startUs+clip.durationUs),style=Type.Tiny)
                        }
                    }
                }
                if(tracks.size>8)TextButton(enabled=!disabled,onClick={showAllAudio=!showAllAudio}){Text(if(showAllAudio)"Show fewer audio sources" else "Show all ${tracks.size} audio sources")}
                }
                if(disabled)Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                    CircularProgressIndicator(Modifier.size(20.dp))
                    Text(if(applying)"Applying…" else "Analyzing native audio and timeline…")
                }
                plan?.let { p->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Palette.Card).border(1.dp,Palette.Mint.copy(alpha=.45f),RoundedCornerShape(14.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Text("4. Review the proposed edit",style=Type.BodyStrong.copy(color=Palette.Mint))
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                            Column{Text(p.rhythm?.let{"~${it.bpm}"}?:"—",style=Type.Title);Text("BPM",style=Type.Tiny)}
                            Column{Text("${p.beats.size}",style=Type.Title);Text("Audio hits",style=Type.Tiny)}
                            Column{Text("${p.commands.length()}",style=Type.Title);Text("Operations",style=Type.Tiny)}
                        }
                        Text("${p.shots.size} shots • ${p.retimedCount} cuts moved • ${time(p.pictureDurationUs)} picture duration",style=Type.Small)
                        Text(if(p.retimedCount==0)"Original cut timing unchanged" else "Maximum shift ${p.maxShiftUs/1000} ms • total picture duration preserved",style=Type.Small)
                        Text(if(p.rhythm==null)"No reliable tempo • no fabricated beat timing" else "Measured cadence • ${(p.rhythm.confidence*100).toInt()}% timing consistency",style=Type.Small)
                        SmartEditCutDiagram(p)
                        if(p.commands.length()==0)Text("No safe additional changes for this timeline.",style=Type.Small.copy(color=Palette.Gold))
                    }
                    TextButton(enabled=!disabled,onClick={plan=null;error=null}){Text("Change style or soundtrack")}
                    if(stale)Text("Timeline changed. Analyze again before applying.",color=MaterialTheme.colorScheme.error)
                    (if(showAllShots)p.shots else p.shots.take(8)).forEach{shot->
                        val name=timeline?.rows?.flatMap{it.clips}?.firstOrNull{it.id==shot.id}?.name ?: shot.id
                        Column{
                            Text("${time(shot.startUs)} – ${time(shot.endUs)}  ·  ${if(shot.aligned)"Beat" else "Shot"}",
                                style=MaterialTheme.typography.bodyMedium)
                            Text(name,style=MaterialTheme.typography.bodySmall,maxLines=1)
                            val shift=shot.startUs-shot.previousStartUs
                            if(shift!=0L)Text("Cut: "+time(shot.previousStartUs)+" → "+time(shot.startUs)+" ("+(if(shift>0)"+" else "−")+kotlin.math.abs(shift)/1000+" ms)",style=Type.Tiny.copy(color=Palette.Mint))
                            Text(shot.framing+" · "+shot.added_effectsLabel()+" · "+(shot.transition?.substringAfter('.')?:"Existing cut"),
                                style=MaterialTheme.typography.bodySmall)
                        }
                    }
                    if(p.shots.size>8)TextButton(enabled=!disabled,onClick={showAllShots=!showAllShots}){Text(if(showAllShots)"Show fewer planned shots" else "Review all ${p.shots.size} planned shots")}
                    Text("Director notes",style=Type.BodyStrong)
                    p.notes.forEach{Text("• "+it,style=Type.Small)}
                    Text("Your source files and sound remain intact. Applied edits can be undone.",style=Type.Small.copy(color=Palette.Mint))
                }
                error?.let{Text(it,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodyMedium)}
            }
        },
        confirmButton={
            val ready=plan!=null&&!stale
            Button(enabled=!disabled&&vm.busy==null&&vm.session!=null&&(timeline?.rows.orEmpty().any{it.kind==RowKind.MAIN&&it.clips.isNotEmpty()})&&(!ready||plan!!.commands.length()>0),
                onClick={if(ready)apply() else analyze()}){
                Text(if(ready)"Apply edit" else "Analyze timeline")
            }
        },
        dismissButton={TextButton(enabled=!applying,onClick=onDismiss){Text("Close")}}
    )
}
private fun AutoEditPlanner.ShotPlan.added_effectsLabel()=
    effects.joinToString(", "){it.substringAfter('.').replace('-',' ')}.ifBlank{"Existing look"}


@Composable
private fun SmartEditCutDiagram(plan:AutoEditPlanner.Plan){
    val duration=plan.pictureDurationUs.coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Palette.StudioGradient).padding(8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
        Text("Measured hits / before / proposed",style=Type.Tiny)
        Canvas(Modifier.fillMaxWidth().height(58.dp)){
            fun x(t:Long)=(t.coerceIn(0,duration).toDouble()/duration*size.width).toFloat()
            val h=size.height
            // Real measured hit positions only. Tick density cannot fabricate a beat.
            drawLine(Palette.Divider,Offset(0f,h*.15f),Offset(size.width,h*.15f),strokeWidth=1.dp.toPx())
            plan.beats.forEach{hit->drawLine(Palette.Mint.copy(alpha=.66f),Offset(x(hit),0f),Offset(x(hit),h*.24f),strokeWidth=1.dp.toPx())}
            plan.shots.forEachIndexed{i,shot->
                val beforeX=x(shot.previousStartUs);val beforeW=(x(shot.previousEndUs)-beforeX).coerceAtLeast(0f)
                val afterX=x(shot.startUs);val afterW=(x(shot.endUs)-afterX).coerceAtLeast(0f)
                drawRect(Palette.Divider.copy(alpha=if(i%2==0).86f else .48f),Offset(beforeX,h*.36f),Size((beforeW-1.dp.toPx()).coerceAtLeast(0f),h*.21f))
                drawRect(Palette.Mint.copy(alpha=if(shot.startUs!=shot.previousStartUs).9f else if(i%2==0).48f else .29f),Offset(afterX,h*.72f),Size((afterW-1.dp.toPx()).coerceAtLeast(0f),h*.24f))
            }
        }
        Text(if(plan.beats.isEmpty())"No detected hit marks" else "Mint ticks are actual detected audio hits",style=Type.Tiny)
    }
}
