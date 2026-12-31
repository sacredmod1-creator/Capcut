// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

import androidx.compose.foundation.clickable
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
    val scroll=rememberScrollState()
    LaunchedEffect(plan?.id) { scroll.scrollTo(0) }
    val disabled=planning||applying
    val timeline=vm.timeline
    val stale=plan!=null&&plan?.revision!=timeline?.revision?.toString()
    val tracks=timeline?.rows.orEmpty().filter{it.kind==RowKind.AUDIO&&!it.muted}
        .flatMap{it.clips}.filter{it.audible&&!it.muted&&it.volume>0&&!it.curved}.take(8)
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
                if(tracks.isEmpty())Text("No separate music track detected. Embedded audio may be used; without reliable hits the edit will not pretend to sync.",style=Type.Small.copy(color=Palette.Gold))
                Row(Modifier.fillMaxWidth().clickable(enabled=!disabled){audio=null;plan=null},verticalAlignment=Alignment.CenterVertically){
                    RadioButton(selected=audio==null,onClick={audio=null;plan=null},enabled=!disabled)
                    Text("Auto • prefers standalone soundtrack",style=MaterialTheme.typography.bodySmall)
                }
                tracks.forEach { clip->
                    Row(Modifier.fillMaxWidth().clickable(enabled=!disabled){audio=clip.id;plan=null},verticalAlignment=Alignment.CenterVertically){
                        RadioButton(selected=audio==clip.id,onClick={audio=clip.id;plan=null},enabled=!disabled)
                        Text(clip.name.ifBlank{clip.id},style=MaterialTheme.typography.bodySmall,maxLines=1)
                    }
                }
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
                        Text("${p.shots.size} shots • ${p.shots.count{it.aligned&&it.startUs!=it.previousStartUs}} cut boundaries aligned",style=Type.Small)
                        Text(if(p.rhythm==null)"No reliable tempo • no fabricated beat timing" else "Measured from source audio",style=Type.Small)
                        if(p.commands.length()==0)Text("No safe additional changes for this timeline.",style=Type.Small.copy(color=Palette.Gold))
                    }
                    TextButton(enabled=!disabled,onClick={plan=null;error=null}){Text("Change style or soundtrack")}
                    if(stale)Text("Timeline changed. Analyze again before applying.",color=MaterialTheme.colorScheme.error)
                    p.shots.take(10).forEach{shot->
                        val name=timeline?.rows?.flatMap{it.clips}?.firstOrNull{it.id==shot.id}?.name ?: shot.id
                        Column{
                            Text("${time(shot.startUs)} – ${time(shot.endUs)}  ·  ${if(shot.aligned)"Beat" else "Shot"}",
                                style=MaterialTheme.typography.bodyMedium)
                            Text(name,style=MaterialTheme.typography.bodySmall,maxLines=1)
                            Text(shot.framing+" · "+shot.added_effectsLabel()+" · "+(shot.transition?.substringAfter('.')?:"Existing cut"),
                                style=MaterialTheme.typography.bodySmall)
                        }
                    }
                    if(p.shots.size>10)Text("+ ${p.shots.size-10} more planned shots",style=MaterialTheme.typography.bodySmall)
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
