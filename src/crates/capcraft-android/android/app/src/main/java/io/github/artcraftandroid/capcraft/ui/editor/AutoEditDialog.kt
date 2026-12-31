// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

import androidx.compose.foundation.clickable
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
    val disabled=planning||applying
    val timeline=vm.timeline
    val stale=plan!=null&&plan?.revision!=timeline?.revision?.toString()
    val tracks=timeline?.rows.orEmpty().filter{it.kind==RowKind.AUDIO&&!it.muted}
        .flatMap{it.clips}.filter{it.audible&&!it.muted&&it.volume>0&&!it.curved}.take(8)
    fun localError(t:Throwable)= (t as? McpProblem)?.message ?: "Auto Edit could not complete this step. Your media is unchanged."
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
        vm.busy="Applying Auto Edit"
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
                        vm.applyView(next);vm.message=if(saved)"Auto Edit applied • Undo available" else "Auto Edit applied; save again"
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
        title={Text("Auto Edit Studio")},
        properties=DialogProperties(dismissOnBackPress=!applying,dismissOnClickOutside=!applying),
        text={
            Column(Modifier.fillMaxWidth().heightIn(max=490.dp).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text("Offline director • native editable cuts, motion and effects",style=MaterialTheme.typography.bodyMedium)
                AutoEditPlanner.Style.entries.forEach { option->
                    Row(Modifier.fillMaxWidth().clickable(enabled=!disabled){style=option;plan=null;error=null},
                        verticalAlignment=Alignment.CenterVertically){
                        RadioButton(selected=style==option,onClick={style=option;plan=null;error=null},enabled=!disabled)
                        Column(Modifier.weight(1f)){
                            Text(option.title,style=MaterialTheme.typography.titleSmall)
                            Text(option.detail,style=MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Row(verticalAlignment=Alignment.CenterVertically){
                    Checkbox(checked=retime,onCheckedChange={retime=it;plan=null},enabled=!disabled&&style!=AutoEditPlanner.Style.CINEMA)
                    Text("Align simple photo cuts to nearby audio hits (keep total length)",style=MaterialTheme.typography.bodySmall)
                }
                if(style==AutoEditPlanner.Style.BEAT)Row(verticalAlignment=Alignment.CenterVertically){
                    Checkbox(checked=strongPunch,onCheckedChange={strongPunch=it;plan=null},enabled=!disabled)
                    Text("Stronger punch (may crop picture edges)",style=MaterialTheme.typography.bodySmall)
                }
                Text("Soundtrack",style=MaterialTheme.typography.titleSmall)
                Row(Modifier.fillMaxWidth().clickable(enabled=!disabled){audio=null;plan=null},verticalAlignment=Alignment.CenterVertically){
                    RadioButton(selected=audio==null,onClick={audio=null;plan=null},enabled=!disabled)
                    Text("Auto • longest active audio track",style=MaterialTheme.typography.bodySmall)
                }
                tracks.forEach { clip->
                    Row(Modifier.fillMaxWidth().clickable(enabled=!disabled){audio=clip.id;plan=null},verticalAlignment=Alignment.CenterVertically){
                        RadioButton(selected=audio==clip.id,onClick={audio=clip.id;plan=null},enabled=!disabled)
                        Text(clip.name.ifBlank{clip.id},style=MaterialTheme.typography.bodySmall,maxLines=1)
                    }
                }
                if(disabled)Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                    CircularProgressIndicator(Modifier.size(20.dp))
                    Text(if(applying)"Applying…" else "Analyzing native audio and timeline…")
                }
                plan?.let { p->
                    Text("Preview plan • ${p.commands.length()} native edits",style=MaterialTheme.typography.titleSmall)
                    Text("${p.beats.size} detected hits · "+(p.rhythm?.let{"~${it.bpm} BPM"}?:"No reliable tempo"),
                        style=MaterialTheme.typography.bodyMedium)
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
                    p.notes.forEach{Text(it,style=MaterialTheme.typography.bodySmall)}
                }
                error?.let{Text(it,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodyMedium)}
            }
        },
        confirmButton={
            val ready=plan!=null&&!stale
            TextButton(enabled=!disabled&&vm.busy==null&&vm.session!=null&&(!ready||plan!!.commands.length()>0),
                onClick={if(ready)apply() else analyze()}){
                Text(if(ready)"Apply edit" else "Analyze")
            }
        },
        dismissButton={TextButton(enabled=!applying,onClick=onDismiss){Text("Close")}}
    )
}
private fun AutoEditPlanner.ShotPlan.added_effectsLabel()=
    effects.joinToString(", "){it.substringAfter('.').replace('-',' ')}.ifBlank{"Existing look"}
