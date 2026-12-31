// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewModelScope
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Actual waveform analysis followed by a review and explicit single undoable commit. */
@Composable
internal fun DuckingDialog(vm:EditorViewModel,onDismiss:()->Unit) {
    val scope=rememberCoroutineScope()
    val candidates=remember(vm.timeline){NativeDucking.candidates(vm.timeline).take(50)}
    var bed by remember{mutableStateOf(vm.selectedClip?.id?.takeIf{id->candidates.any{it.id==id}})}
    var voice by remember{mutableStateOf<String?>(null)}
    var depth by remember{mutableFloatStateOf(.65f)}
    var sensitivity by remember{mutableFloatStateOf(.04f)}
    var plan by remember{mutableStateOf<NativeDucking.Preview?>(null)}
    var thinking by remember{mutableStateOf(false)}
    var applying by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf<String?>(null)}
    val busy=thinking||applying
    val stale=plan?.revision!=vm.timeline?.revision?.toString()
    fun analyze(){
        val session=vm.session?:return
        val a=voice?:return
        val b=bed?:return
        if(busy||vm.busy!=null)return
        vm.stop();thinking=true;plan=null;error=null
        val d=depth.toDouble().coerceIn(.1,.9);val t=sensitivity.toDouble().coerceIn(.01,.15)
        scope.launch {
            try{
                val r=withContext(Threads.commands){runCatching{NativeDucking.analyze(session.view(),vm.path,a,b,d,t)}}
                if(vm.session===session)r.onSuccess{plan=it}.onFailure{error=it.message?:"Audio analysis failed; nothing changed."}
            }finally{thinking=false}
        }
    }
    fun apply(){
        val p=plan?:return
        val session=vm.session?:return
        if(busy||stale||vm.busy!=null||p.envelope.keys.isEmpty())return
        vm.stop();applying=true;vm.busy="Applying audio ducking";error=null
        vm.viewModelScope.launch{
            try{
                val r=withContext(Threads.commands){runCatching{
                    val v=NativeDucking.apply(session,p)
                    v to runCatching{session.save()}.isSuccess
                }}
                r.onSuccess{(v,saved)->
                    if(vm.session===session){vm.applyView(v,p.bedId);vm.message=if(saved)"Ducking applied • Undo available" else "Ducking applied; save again"}
                    onDismiss()
                }.onFailure{error=it.message?:"Could not apply ducking."}
            }finally{applying=false;vm.busy=null}
        }
    }
    AlertDialog(onDismissRequest={if(!applying)onDismiss()},
        properties=DialogProperties(dismissOnBackPress=!applying,dismissOnClickOutside=!applying),
        title={Text("Audio ducking",style=Type.Title)},
        text={
            Column(Modifier.fillMaxWidth().heightIn(max=500.dp).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text("Lower background music during your separate voice recording. Measured offline from audio energy, not speech AI.",style=Type.Body)
                if(candidates.size<2)Text("Add separate, audible voice and music clips on different sound rows.",style=Type.Small.copy(color=Palette.Gold))
                val p=plan
                if(p==null){
                    Text("Voice / narration",style=Type.BodyStrong)
                    candidates.forEach{c->
                        val enabled=!busy&&c.id!=bed
                        Row(Modifier.fillMaxWidth().clickable(enabled=enabled){voice=c.id;error=null},verticalAlignment=Alignment.CenterVertically){
                            RadioButton(selected=voice==c.id,onClick=null,enabled=enabled)
                            Spacer(Modifier.width(8.dp));Text(c.name.ifBlank{c.id},style=Type.Small,maxLines=1)
                        }
                    }
                    Text("Music / background",style=Type.BodyStrong)
                    candidates.forEach{c->
                        val enabled=!busy&&c.id!=voice
                        Row(Modifier.fillMaxWidth().clickable(enabled=enabled){bed=c.id;error=null},verticalAlignment=Alignment.CenterVertically){
                            RadioButton(selected=bed==c.id,onClick=null,enabled=enabled)
                            Spacer(Modifier.width(8.dp));Text(c.name.ifBlank{c.id},style=Type.Small,maxLines=1)
                        }
                    }
                    Text("Music reduction • ${(depth*100).roundToInt()}%",style=Type.BodyStrong)
                    Slider(value=depth,onValueChange={depth=it},valueRange=.1f.. .9f,enabled=!busy)
                    Text("Energy threshold • ${(sensitivity*100).roundToInt()}% peak",style=Type.BodyStrong)
                    Slider(value=sensitivity,onValueChange={sensitivity=it},valueRange=.01f.. .15f,enabled=!busy)
                    Text("Lower threshold detects quieter sounds. Loud noise can trigger the same gate.",style=Type.Small)
                } else {
                    val e=p.envelope
                    Text("Review measured envelope",style=Type.BodyStrong)
                    Text("${e.ranges.size} active region(s) • ${e.keys.size} volume keyframes",style=Type.Small)
                    Text("Original ${(e.originalGain*100).roundToInt()}% → ducked ${(e.quietGain*100).roundToInt()}%",style=Type.Small)
                    if(e.keys.isEmpty())Text("No useful overlap or voice activity detected. Nothing to apply.",style=Type.Small.copy(color=Palette.Gold))
                    else Canvas(Modifier.fillMaxWidth().height(68.dp)){
                        val points=e.keys
                        drawLine(Palette.Divider,Offset(0f,0f),Offset(size.width,0f),1.dp.toPx())
                        points.zipWithNext().forEach{(a,b)->
                            fun pt(k:DuckingPlanner.Key)=Offset((k.at*size.width).toFloat(),(size.height*(1-k.gain/e.originalGain)).toFloat().coerceIn(0f,size.height))
                            drawLine(Palette.Accent,pt(a),pt(b),2.dp.toPx())
                        }
                    }
                    Text("Voice + source files unchanged. Only volume animation on the chosen music clip is added. Previous volume keys are protected.",style=Type.Small)
                    if(stale)Text("Timeline changed. Analyze again.",style=Type.Small.copy(color=Palette.Danger))
                    TextButton(enabled=!busy,onClick={plan=null;error=null}){Text("Change settings")}
                    Text("Listen in the editor after Apply. Use Undo to remove this one batch.",style=Type.Small)
                }
                if(busy)Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp)
                    Text(if(applying)"Applying…" else "Reading source waveform…",style=Type.Small)
                }
                error?.let{Text(it,style=Type.Small.copy(color=Palette.Danger))}
            }
        },
        confirmButton={
            val p=plan
            Button(enabled=!busy&&vm.busy==null&&when{p==null->voice!=null&&bed!=null&&voice!=bed;else->!stale&&p.envelope.keys.isNotEmpty()},
                onClick={if(p==null)analyze()else apply()}){
                Text(if(p==null)"Analyze" else "Apply ducking")
            }
        },
        dismissButton={TextButton(enabled=!applying,onClick=onDismiss){Text("Close")}}
    )
}
