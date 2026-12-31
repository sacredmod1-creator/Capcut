// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewModelScope
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToLong

/** Non-ripple trimmed audio edges plus inspectable quiet intervals. */
@Composable
internal fun QuietTrimDialog(vm:EditorViewModel,clipId:String,onDismiss:()->Unit) {
    val scope=rememberCoroutineScope()
    var threshold by remember{mutableFloatStateOf(.025f)}
    var minimum by remember{mutableFloatStateOf(.5f)}
    var padding by remember{mutableFloatStateOf(.15f)}
    var head by remember{mutableStateOf(true)}
    var tail by remember{mutableStateOf(true)}
    var result by remember{mutableStateOf<NativeQuietTrim.Preview?>(null)}
    var running by remember{mutableStateOf(false)}
    var applying by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf<String?>(null)}
    val busy=running||applying
    val stale=result?.revision!=vm.timeline?.revision?.toString()
    fun secs(us:Long)=String.format(Locale.US,"%.2fs",us/1e6)
    fun analyze(){
        val s=vm.session?:return
        if(busy||vm.busy!=null)return
        vm.stop();running=true;error=null;result=null
        val th=threshold.toDouble().coerceIn(.005,.15)
        val q=(minimum*1e6).roundToLong().coerceIn(250_000L,2_000_000L)
        val p=(padding*1e6).roundToLong().coerceIn(50_000L,500_000L)
        val h=head;val t=tail
        scope.launch{
            try{
                val r=withContext(Threads.commands){runCatching{NativeQuietTrim.analyze(s.view(),vm.path,clipId,th,q,p,h,t)}}
                if(vm.session===s)r.onSuccess{result=it}.onFailure{error=it.message?:"Audio could not be analyzed."}
            }finally{running=false}
        }
    }
    fun apply(){
        val p=result?:return
        val s=vm.session?:return
        if(busy||stale||vm.busy!=null||p.plan.headUs+p.plan.tailUs==0L)return
        vm.stop();applying=true;vm.busy="Trimming quiet edges";error=null
        vm.viewModelScope.launch{
            try{
                val r=withContext(Threads.commands){runCatching{
                    val next=NativeQuietTrim.apply(s,p)
                    next to runCatching{s.save()}.isSuccess
                }}
                r.onSuccess{(v,saved)->
                    if(vm.session===s){vm.applyView(v,p.clipId);vm.message=if(saved)"Quiet edges trimmed • Undo available" else "Trim applied; save again"}
                    onDismiss()
                }.onFailure{error=it.message?:"Could not apply trim."}
            }finally{applying=false;vm.busy=null}
        }
    }
    AlertDialog(onDismissRequest={if(!applying)onDismiss()},
        properties=DialogProperties(dismissOnBackPress=!applying,dismissOnClickOutside=!applying),
        title={Text("Smart quiet trim",style=Type.Title)},
        text={
            Column(Modifier.fillMaxWidth().heightIn(max=520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(9.dp)){
                Text("Analyze a separate audio recording. Trim quiet edges without moving your other clips. Internal pauses are marked for review, never removed automatically.",style=Type.Body)
                val p=result
                if(p==null){
                    Row(verticalAlignment=Alignment.CenterVertically){Checkbox(head,{head=it},enabled=!busy);Text("Trim quiet start",style=Type.Small)}
                    Row(verticalAlignment=Alignment.CenterVertically){Checkbox(tail,{tail=it},enabled=!busy);Text("Trim quiet end",style=Type.Small)}
                    Text("Peak threshold • ${String.format(Locale.US,"%.1f",threshold*100)}%",style=Type.BodyStrong)
                    Slider(threshold,{threshold=it},valueRange=.005f.. .15f,enabled=!busy)
                    Text("Minimum quiet span • ${String.format(Locale.US,"%.2f",minimum)}s",style=Type.BodyStrong)
                    Slider(minimum,{minimum=it},valueRange=.25f..2f,enabled=!busy)
                    Text("Keep padding • ${(padding*1000).roundToLong()} ms",style=Type.BodyStrong)
                    Slider(padding,{padding=it},valueRange=.05f.. .5f,enabled=!busy)
                    Text("Waveform energy only. Quiet speech can be marked; listen before trimming. Entirely quiet clips are not deleted.",style=Type.Small)
                }else{
                    val plan=p.plan
                    Text("Measured source waveform",style=Type.BodyStrong)
                    Canvas(Modifier.fillMaxWidth().height(78.dp)){
                        val h=size.height;val w=size.width
                        val f1=(plan.headUs.toDouble()/plan.durationUs*w).toFloat()
                        val f2=(plan.tailUs.toDouble()/plan.durationUs*w).toFloat()
                        drawRect(Palette.Danger.copy(alpha=.18f),size=Size(f1,h))
                        drawRect(Palette.Danger.copy(alpha=.18f),topLeft=Offset(w-f2,0f),size=Size(f2,h))
                        plan.pauses.forEach{range->
                            val x=(range.startUs.toDouble()/plan.durationUs*w).toFloat()
                            val width=((range.endUs-range.startUs).toDouble()/plan.durationUs*w).toFloat()
                            drawRect(Palette.Gold.copy(alpha=.15f),topLeft=Offset(x,0f),size=Size(width,h))
                        }
                        plan.waveform.forEachIndexed{i,peak->
                            val x=(i+.5f)*w/plan.waveform.size
                            val amp=(peak*h*.46f).coerceAtLeast(1.dp.toPx())
                            drawLine(Palette.Accent,Offset(x,h/2-amp),Offset(x,h/2+amp),1.dp.toPx())
                        }
                    }
                    Text("Red = proposed edge trim • Amber = internal quiet span",style=Type.Small)
                    Text("Start −${secs(plan.headUs)}   End −${secs(plan.tailUs)}",style=Type.BodyStrong)
                    Text("Retained: ${secs(plan.retainedUs)} of ${secs(plan.durationUs)}",style=Type.Small)
                    if(plan.entirelyQuiet)Text("All measured bins are quiet at this threshold. No automatic trim will be made.",style=Type.Small.copy(color=Palette.Gold))
                    else if(plan.headUs+plan.tailUs==0L)Text("No safe quiet edges found at these settings.",style=Type.Small)
                    Text("${plan.totalPauses} internal quiet span(s)",style=Type.BodyStrong)
                    plan.pauses.take(12).forEach{pause->
                        Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()){
                            Text("${secs(p.startUs+pause.startUs)} – ${secs(p.startUs+pause.endUs)}",style=Type.Small,modifier=Modifier.weight(1f))
                            TextButton(enabled=!busy&&!stale,onClick={vm.scrub(p.startUs+pause.startUs);onDismiss()}){Text("Inspect")}
                        }
                    }
                    if(plan.totalPauses>12)Text("Showing first 12; internal audio remains unchanged.",style=Type.Small)
                    if(stale)Text("Timeline changed; analyze again.",style=Type.Small.copy(color=Palette.Danger))
                    Text("Apply keeps original source and audio alignment, and creates one undo entry. The project can shorten if this is its last clip.",style=Type.Small)
                    TextButton(enabled=!busy,onClick={result=null;error=null}){Text("Change settings")}
                }
                if(busy)Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp)
                    Text(if(applying)"Applying…" else "Reading waveform…",style=Type.Small)
                }
                error?.let{Text(it,style=Type.Small.copy(color=Palette.Danger))}
            }
        },
        confirmButton={
            val p=result
            Button(enabled=!busy&&vm.busy==null&&(p==null||(!stale&&p.plan.headUs+p.plan.tailUs>0L)),
                onClick={if(p==null)analyze()else apply()}){
                Text(if(p==null)"Analyze audio" else "Trim edges")
            }
        },
        dismissButton={TextButton(enabled=!applying,onClick=onDismiss){Text("Close")}}
    )
}
