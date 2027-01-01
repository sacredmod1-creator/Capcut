// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import android.app.Application
import android.graphics.Bitmap
import io.github.artcraftandroid.capcraft.core.*
import io.github.artcraftandroid.capcraft.engine.Media
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.engine.toBitmap
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/** Only the current EditorViewModel is exported. Never opens another project.
 *  Every mutation uses the same MobileSession and Threads.commands as manual edits,
 *  and checks the revision again on the serialized command dispatcher.
 */
class McpEditorBridge(private val vm: EditorViewModel) : AutoCloseable {
    private val alive=AtomicBoolean(true)
    private val projectId=UUID.randomUUID().toString()
    private val staging=File(vm.getApplication<Application>().cacheDir,"mcp-$projectId").apply{mkdirs()}
    private data class Upload(val id:String,val file:File,val name:String,val total:Long,val sha:String,var size:Long=0)
    private val uploads=mutableMapOf<String,Upload>()
    private var autoEditPlan: AutoEditPlanner.Plan?=null
    private class ExportJob(val id:String,val file:File) {
        @Volatile var progress=0f
        @Volatile var status="running"
    }
    @Volatile private var exporting:ExportJob?=null
    val server=LocalMcpServer(McpTools.all,8765,::request)
    val url:String get()=server.url
    val port:Int get()=server.port
    val active:Boolean get()=server.active
    @Volatile private var tunnel:RemoteTunnel?=null
    @Volatile var relayProvider:RelayProvider?=null
        private set
    // Never send a single capability to multiple relays. Stop and create a fresh
    // project bridge (new secret) before changing the provider.
    @Synchronized fun startTunnel(provider:RelayProvider) {
        if(!alive.get()||!active||tunnel!=null)return
        val next:RemoteTunnel=when(provider){
            RelayProvider.CLOUDFLARE -> BundledTunnel(url,{spawnCloudflare(vm.getApplication<Application>(),port,File(staging,"tunnel"))})
            RelayProvider.PINGGY -> PinggyTunnel(url,port)
        }
        relayProvider=provider;tunnel=next;next.start()
    }
    val tunnelState: BundledTunnel.Snapshot get() = tunnel?.snapshot ?: BundledTunnel.Snapshot("Not started")
    val remoteTimeLeftMs:Long get()=tunnel?.remainingMs?:0L
    override fun close() {
        if(!alive.getAndSet(false))return
        server.close()
        synchronized(this){tunnel?.close()}
        val job=exporting
        if(job?.status=="running")runCatching{cancelExport()}
        // Never block the UI or delete a file while its native encoder is writing.
        // This directory holds only staged uploads and disposable remote exports.
        kotlin.concurrent.thread(isDaemon=true,name="capcraft-mcp-cleanup") {
            repeat(120) { if(job?.status=="running")Thread.sleep(250) }
            if(job?.status!="running")staging.deleteRecursively()
        }
    }

    private fun problem(s:String):Nothing=throw McpProblem(s)
    private fun j(vararg fields:Pair<String,Any?>)=JSONObject().apply{fields.forEach{(k,v)->put(k,v?:JSONObject.NULL)}}
    private fun view(v:TimelineView,includeRows:Boolean=true):JSONObject {
        val result=j("project_id" to projectId,"name" to v.name,"revision" to v.revision.toString(),"width" to v.width.toLong(),"height" to v.height.toLong(),"fps_num" to v.fpsNum,"fps_den" to v.fpsDen,"duration_us" to v.durationUs,"can_undo" to v.canUndo,"can_redo" to v.canRedo,"created_id" to v.createdId)
        if(includeRows)result.put("rows",JSONArray(v.rows.map { r->j("track_id" to r.trackId,"kind" to r.kind.name.lowercase(),"muted" to r.muted,"visible" to r.visible,"clips" to JSONArray(r.clips.map(::clip))) }))
        return result
    }
    private fun clip(c:ClipView)=j("id" to c.id,"track_id" to c.trackId,"kind" to c.kind,"media_id" to c.mediaId,"name" to c.name,"start_us" to c.startUs,"duration_us" to c.durationUs,"source_start_us" to c.sourceStartUs,"media_duration_us" to c.mediaDurationUs,"speed" to c.speed,"volume" to c.volume,"audible" to c.audible,"muted" to c.muted,"text" to c.text,"effect_id" to c.effectId,"transition_id" to c.transitionId,"transition_us" to c.transitionUs,"keyframes_us" to JSONArray(c.keysUs))
    private fun find(v:TimelineView,id:String)=v.rows.flatMap{it.clips}.firstOrNull{it.id==id}?:problem("Unknown clip_id")
    private fun media(s:MobileSession):List<JSONObject> {
        val a=JSONObject(s.document()).optJSONArray("media")?:JSONArray()
        return (0 until a.length()).mapNotNull{a.optJSONObject(it)}
    }
    private fun mediaId(s:MobileSession,id:String):JSONObject=media(s).firstOrNull{it.optString("id")==id}?:problem("Unknown media_id")
    private fun publicMedia(m:JSONObject)=j("id" to m.optString("id"),"name" to m.optString("name"),"kind" to m.optString("kind"),"duration_sec" to m.opt("duration"),"width" to m.opt("width"),"height" to m.opt("height"),"has_audio" to m.optBoolean("hasAudio"))
    private fun asPackage(p:PackageInfo)=j("id" to p.id,"name" to p.name,"kind" to p.kind,"category" to p.category,"intensity" to p.intensity,"params" to JSONArray(p.params.map{j("key" to it.key,"label" to it.label,"minimum" to it.min,"maximum" to it.max,"default" to it.default,"step" to it.step,"unit" to it.unit)}))
    private fun lookup(kind:String,id:String):PackageInfo=packages(kind).firstOrNull{it.id==id}?:problem("Unknown package in native catalog")
    private fun checkAlive(){if(!alive.get())problem("Connection was stopped")}
    private fun expectRevision(v:TimelineView,a:JSONObject){
        if(v.revision.toString()!=a.getString("revision"))problem("STALE_REVISION: read project_get and retry intentionally")
    }
    // A path capability is valid only for the project with which it was created.
    private fun request(name:String,a:JSONObject):JSONObject = runBlocking {
        withContext(Dispatchers.Main.immediate) {
            checkAlive()
            if(name!="project_list"&&a.getString("project_id")!=projectId)problem("Wrong project_id")
            val s=vm.session?:problem("Open a project first")
            if(vm.busy!=null)problem("Editor is busy")
            if(name=="media_upload")return@withContext withContext(Threads.commands){checkAlive();upload(a)}
            if(name=="export_status"||name=="export_download"||name=="export_cancel")return@withContext withContext(Threads.commands){checkAlive();exportControl(name,a)}
            if(a.has("revision")&&exporting?.status=="running")problem("Wait for the export to finish")
            if(a.has("revision"))vm.stop()
            val (answer,changed)=withContext(Threads.commands) {
                checkAlive()
                val v=s.view()
                if(a.has("revision"))expectRevision(v,a)
                fun c()=find(v,a.getString("clip_id"))
                fun time()=a.getLong("time_us")
                fun response(x:JSONObject)=x to null
                fun edited(next:TimelineView,meta:JSONObject?=null):Pair<JSONObject,TimelineView?> {
                    // Save the same document the UI uses. A returned revision is actual, not a queued promise.
                    val saved=runCatching{s.save()}.isSuccess
                    return (meta?:view(next,false)).put("project_id",projectId).put("revision",next.revision.toString()).put("created_id",next.createdId).put("saved",saved) to next
                }
                fun apply(op:String,clipId:String,extras:JSONObject):TimelineView {
                    val cmd=j("op" to op,"clipId" to clipId)
                    extras.keys().forEach{cmd.put(it,extras.get(it))}
                    return s.apply(cmd.toString(),null)
                }
                fun patch(id:String,p:JSONObject)=apply("updateClip",id,j("patch" to p))
                when(name){
                    "project_list"->response(j("projects" to JSONArray().put(view(v,false)),"scope" to "active_only"))
                    "project_get","timeline_get","layer_list"->response(view(v))
                    "timeline_review"->response(view(v).put("clip_count",v.rows.sumOf{it.clips.size}).put("empty",v.durationUs<=0))
                    "layer_get"->{
                        val clip=c();val raw=JSONObject(clip.json)
                        val safe=j("scale" to raw.opt("scale"),"offsetX" to raw.opt("offsetX"),"offsetY" to raw.opt("offsetY"),"rotation" to raw.opt("rotation"),"opacity" to raw.opt("opacity"),"volume" to raw.opt("volume"),"text" to raw.optJSONObject("text")?.optString("content"))
                        val chain=raw.optJSONArray("videoEffects")?:JSONArray()
                        safe.put("videoEffects",McpVisualTools.safeEffects(chain))
                        if(v.rows.any{row->row.kind==RowKind.MAIN&&row.clips.any{it.id==clip.id}}) safe.put("background",McpVisualTools.safeBackground(s.clipBackground(clip.id)))
                        response(clip(clip).put("properties",safe).put("revision",v.revision.toString()))
                    }
                    "media_list"->response(j("media" to JSONArray(media(s).map(::publicMedia)),"revision" to v.revision.toString()))
                    "project_save"->{s.save();response(view(s.view(),false))}
                    "project_settings"->{
                        val w=a.getInt("width");val h=a.getInt("height");val fps=a.getInt("fps")
                        if(w%2!=0||h%2!=0||w.toLong()*h>8_388_608||maxOf(w,h).toDouble()/minOf(w,h)>4.0)problem("Unsupported canvas")
                        if(fps !in listOf(24,25,30,50,60))problem("Unsupported fps")
                        // These are two native operations, therefore two undo steps.
                        s.setCanvas(w.toUInt(),h.toUInt());edited(s.setFps(fps.toUInt()))
                    }
                    "project_preview"->{
                        if(v.durationUs<=0)problem("Project has no media")
                        val side=a.optInt("max_side",720);val scale=side.toDouble()/maxOf(v.width.toInt(),v.height.toInt())
                        fun even(n:Double)=((n.roundToInt()/2)*2).coerceAtLeast(2)
                        val w=even(v.width.toDouble()*scale);val h=even(v.height.toDouble()*scale)
                        val b=s.frame(time().coerceIn(0,v.durationUs-1),w.toUInt(),h.toUInt(),Motion.STILL).toBitmap()?:problem("Preview failed")
                        val bytes=ByteArrayOutputStream()
                        try{b.compress(Bitmap.CompressFormat.JPEG,82,bytes)}finally{b.recycle()}
                        response(j("revision" to v.revision.toString(),"width" to w,"height" to h,"mime_type" to "image/jpeg","image_base64" to Base64.getEncoder().encodeToString(bytes.toByteArray())))
                    }
                    "media_import"->{
                        val u=uploads[a.getString("upload_id")]?:problem("Unknown upload")
                        if(u.size!=u.total)problem("Upload incomplete")
                        val digest=MessageDigest.getInstance("SHA-256")
                        u.file.inputStream().use{input->val buf=ByteArray(65536);while(true){val n=input.read(buf);if(n<0)break;digest.update(buf,0,n)}}
                        val hex=digest.digest().joinToString(""){"%02x".format(it)}
                        if(hex!=u.sha){uploads.remove(u.id);u.file.delete();problem("Upload hash mismatch; restart upload")}
                        val dest=Media.uniqueFile(File(mediaFolder(vm.path)),u.name)
                        val info=try{u.file.copyTo(dest);if(a.optBoolean("audio_only"))s.importSound(dest.absolutePath)else s.import(dest.absolutePath)}catch(e:Exception){dest.delete();throw e}
                        uploads.remove(u.id);u.file.delete()
                        edited(s.view(),j("media_id" to info.id,"kind" to info.kind,"duration_us" to info.durationUs,"has_audio" to info.hasAudio))
                    }
                    "media_layer_add"->{
                        val id=a.getString("media_id");val m=mediaId(s,id)
                        if(m.optString("kind")=="audio")problem("Use audio_track_add")
                        val next=if(a.getString("track")=="main")s.addToMain(listOf(id),time())else s.addOverlay(id,time())
                        edited(next)
                    }
                    "audio_track_add"->{
                        val id=a.getString("media_id");val m=mediaId(s,id)
                        if(m.optString("kind")!="audio")problem("Import with audio_only first")
                        edited(s.addAudio(id,time()))
                    }
                    "layer_add"->{
                        val color=a.optString("color","#ffffff")
                        if(!Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$").matches(color))problem("Invalid color")
                        val duration=a.getLong("duration_us")
                        val next=if(a.getString("kind")=="text"){
                            val words=a.optString("text");if(words.isBlank())problem("Text is empty")
                            s.addText(time(),duration,j("content" to words,"fontFamily" to "Inter","fontSize" to a.optDouble("font_size",.06),"fontWeight" to 700,"color" to color).toString())
                        }else{
                            val kind=a.optString("shape","rectangle").let { if(it=="rectangle") "square" else it }
                            val style=j("kind" to kind,"size" to .25,"fill" to color)
                            if(kind=="line"||kind=="arrow")style.put("fill","").put("stroke",color).put("strokeWidth",.01)
                            s.addShape(time(),duration,style.toString(),kind)
                        }
                        edited(next)
                    }
                    "layer_update"->{
                        val id=c().id
                        val trans=j("op" to "setClipTransform","clipId" to id);val p=JSONObject()
                        mapOf("offset_x" to "offsetX","offset_y" to "offsetY","scale" to "scale","rotation" to "rotation").forEach{(inKey,outKey)->if(a.has(inKey))trans.put(outKey,a.getDouble(inKey))}
                        listOf("opacity","volume").forEach{if(a.has(it))p.put(it,a.getDouble(it))}
                        val batch=JSONArray()
                        if(trans.length()>2)batch.put(trans)
                        if(p.length()>0)batch.put(j("op" to "updateClip","clipId" to id,"patch" to p))
                        if(batch.length()==0)problem("No properties to update")
                        edited(s.applyBatch(batch.toString()))
                    }
                    "background_set"->{
                        val clip=c()
                        if(!v.rows.any{it.kind==RowKind.MAIN&&it.clips.any{item->item.id==clip.id}})problem("Background applies to main picture clips only")
                        edited(s.setClipBackground(clip.id,McpVisualTools.background(a)))
                    }
                    "clip_split"->{val clip=c();if(time()<=clip.startUs||time()>=clip.startUs+clip.durationUs)problem("Split must be inside clip");edited(s.split(listOf(clip.id),time()))}
                    "clip_trim"->edited(s.trim(c().id,a.getString("edge")=="head",a.getLong("delta_us")))
                    "clip_speed"->edited(apply("setClipSpeed",c().id,j("speed" to a.getDouble("speed"))))
                    "layer_move"->{val clip=c();val row=v.rows.first{it.trackId==clip.trackId};if(row.kind==RowKind.MAIN){
                        if(!a.has("main_index")||a.getInt("main_index")>=row.clips.size)problem("Invalid main_index")
                        edited(s.reorderMain(clip.id,a.getInt("main_index").toUInt()))
                    }else{
                        if(!a.has("time_us"))problem("Missing time_us")
                        val target=a.optString("track_id",clip.trackId);if(v.rows.none{it.trackId==target&&it.kind==row.kind})problem("Invalid track")
                        edited(s.moveClip(clip.id,target,time()))
                    }}
                    "layer_duplicate"->edited(s.duplicate(c().id))
                    "layer_remove"->edited(s.delete(listOf(c().id)))
                    "keyframe_add"->{
                        val clip=c();val prop=a.getString("property");val value=a.getDouble("value")
                        if(time()<clip.startUs||time()>clip.startUs+clip.durationUs)problem("Keyframe is outside clip")
                        val range=when(prop){"scale"->.01..8.0;"opacity"->0.0..1.0;"volume"->0.0..5.0;"rotation"->-360.0..360.0;else->-2.0..2.0}
                        if(value !in range)problem("Key value out of range")
                        val at=(time()-clip.startUs).toDouble()/clip.durationUs.coerceAtLeast(1)
                        edited(apply("setClipKey",clip.id,j("property" to prop,"at" to at.coerceIn(0.0,1.0),"value" to value)))
                    }
                    "effect_list","filter_list"->response(j("packages" to JSONArray(packages(if(name=="filter_list")"filter" else a.getString("kind")).map(::asPackage))))
                    "effect_search"->response(McpEffectSearch.page(packages(a.getString("kind")).map(::asPackage),a))
                    "effect_get"->response(asPackage(lookup(a.getString("kind"),a.getString("effect_id"))))
                    "layer_effect_add","layer_effect_update","filter_apply"->{
                        val clip=c();val id=a.getString("effect_id");val kind=if(name=="filter_apply")"filter" else "effect";val def=lookup(kind,id)
                        val params=a.optJSONObject("params")?:JSONObject()
                        val actual=JSONObject()
                        for(key in params.keys()){
                            val info=def.params.firstOrNull{it.key==key}?:problem("Unknown effect parameter")
                            val value=params.opt(key)
                            if(value !is Number||!value.toDouble().isFinite()||value.toDouble() !in info.min..info.max)problem("Invalid effect parameter")
                            actual.put(key,value.toDouble())
                        }
                        val old=JSONObject(clip.json).optJSONArray("videoEffects")?:JSONArray();val next=JSONArray();var found=false
                        for(k in 0 until old.length()){
                            val item=old.getJSONObject(k)
                            if(item.optString("id")==id&&!found){
                                found=true
                                val previous=item.optJSONObject("params")?:JSONObject()
                                actual.keys().forEach{previous.put(it,actual.get(it))}
                                item.put("params",previous)
                            }
                            next.put(item)
                        }
                        if(!found&&name=="layer_effect_update")problem("Effect not applied")
                        if(!found)next.put(j("id" to id,"params" to actual))
                        edited(patch(clip.id,j("videoEffects" to next)))
                    }
                    "layer_effect_remove"->{
                        val clip=c()
                        val chain=JSONObject(clip.json).optJSONArray("videoEffects")?:JSONArray()
                        edited(patch(clip.id,j("videoEffects" to McpVisualTools.removeOne(chain,a.getString("effect_id")))))
                    }
                    "transition_add"->{
                        val clip=c();val id=a.getString("effect_id");lookup("transition",id)
                        edited(patch(clip.id,j("transitionIn" to j("id" to id,"duration" to a.getLong("duration_us")/1e6))))
                    }
                    "audio_analyze_beats"->{
                        val clip=c();if(!clip.audible||clip.curved||clip.mediaId.isBlank())problem("Select an audible clip with constant speed")
                        val start=clip.sourceStartUs;val end=(start+(clip.durationUs*clip.speed).toLong()).coerceAtMost(clip.mediaDurationUs)
                        if(end<=start||end-start>600_000_000L)problem("Choose audio up to ten minutes")
                        val hits=detectBeats(clip.path,vm.path,start,end,a.optBoolean("dense",false))
                        response(j("source_us" to JSONArray(hits),"timeline_us" to JSONArray(hits.map{clip.startUs+((it-start)/clip.speed).toLong()})))
                    }
                    "auto_edit_plan"->{
                        if(exporting?.status=="running")problem("Wait for the export to finish")
                        val p=NativeAutoEdit.plan(s,v,vm.path,a.getString("style"),a.optString("audio_clip_id").ifBlank{null},a.optBoolean("retime_images",true),a.optBoolean("strong_punch",false))
                        autoEditPlan=p
                        response(p.json().put("project_id",projectId))
                    }
                    "auto_edit_apply"->{
                        val p=autoEditPlan?:problem("Create and review an Auto Edit plan first")
                        checkAlive()
                        val next=NativeAutoEdit.apply(s,p,a.getString("plan_id"))
                        autoEditPlan=null
                        edited(next,j("plan_id" to p.id,"operation_count" to p.commands.length(),"style" to p.style.wire).put("timeline",view(next)))
                    }
                    "undo"->{if(!v.canUndo)problem("Nothing to undo");edited(s.undo())}
                    "redo"->{if(!v.canRedo)problem("Nothing to redo");edited(s.redo())}
                    "project_export"->{
                        if(v.durationUs<=0)problem("Project is empty")
                        if(exporting?.status=="running")problem("Export already running")
                        val res=a.getInt("resolution");val fps=a.getInt("fps")
                        if(res !in listOf(480,720,1080,1440,2160)||fps !in listOf(24,25,30,50,60))problem("Unsupported export setting")
                        val id=UUID.randomUUID().toString();val file=File(staging,"export-$id.mp4");val job=ExportJob(id,file)
                        exporting?.file?.delete();exporting=job
                        val listener=object:ExportListener{
                            override fun onProgress(fraction:Float){job.progress=fraction.coerceIn(0f,1f)}
                            override fun onDone(path:String){job.progress=1f;job.status="complete"}
                            override fun onFailed(message:String,cancelled:Boolean){job.status=if(cancelled)"cancelled" else "failed"}
                        }
                        try{startExport(s,ExportSettings(res.toUInt(),fps.toUInt(),a.optInt("bitrate_kbps",0).toUInt(),false,file.absolutePath),listener)}
                        catch(e:Exception){job.status="failed";throw e}
                        response(j("export_id" to id,"status" to job.status,"revision" to v.revision.toString()))
                    }
                    else->problem("Unsupported tool")
                }
            }
            // A native operation already in flight may finish when Stop is pressed.
            // Still reflect its committed view in the same editor; do not accept another request.
            if(changed!=null && vm.session===s)vm.applyView(changed)
            checkAlive()
            answer
        }
    }

    // Sequential bounded uploads. A client cannot create a path or read files.
    private fun upload(a:JSONObject):JSONObject {
        val offset=a.getLong("offset")
        val data=try{Base64.getDecoder().decode(a.getString("data_base64"))}catch(_:Exception){problem("Invalid base64")}
        if(data.isEmpty()||data.size>262144)problem("Chunk must be 1–262144 bytes")
        val u=if(a.has("upload_id"))uploads[a.getString("upload_id")]?:problem("Unknown upload")else{
            if(offset!=0L||uploads.size>=2)problem("Start at offset 0; maximum two staged uploads")
            val original=a.optString("name");val total=a.optLong("total_bytes",0);val sha=a.optString("sha256").lowercase()
            if(total !in 1L..67_108_864L||!Regex("^[a-f0-9]{64}$").matches(sha)||original.isBlank())problem("Upload metadata required")
            val safe=Media.safeName(original)
            if(!Regex("(?i).+\\.(mp4|mov|webm|mkv|mp3|wav|m4a|aac|ogg|flac|jpg|jpeg|png|webp|gif)$").matches(safe))problem("Unsupported media type")
            val id=UUID.randomUUID().toString();Upload(id,File(staging,id+".part"),safe,total,sha).also{uploads[id]=it}
        }
        if(offset!=u.size||u.size+data.size>u.total)problem("Wrong offset or chunk exceeds total")
        u.file.appendBytes(data);u.size+=data.size
        return j("upload_id" to u.id,"next_offset" to u.size,"complete" to (u.size==u.total))
    }
    private fun exportControl(name:String,a:JSONObject):JSONObject {
        val job=exporting?.takeIf{it.id==a.getString("export_id")}?:problem("Unknown export")
        return when(name){
            "export_status"->j("export_id" to job.id,"status" to job.status,"progress" to job.progress,"bytes" to if(job.status=="complete")job.file.length()else 0)
            "export_cancel"->{if(job.status=="running")cancelExport();j("status" to job.status)}
            else->{
                if(job.status!="complete")problem("Export not complete")
                val off=a.getLong("offset");val total=job.file.length()
                if(off>total)problem("Invalid offset")
                val len=minOf(a.optInt("length",196608).toLong(),total-off).toInt();val b=ByteArray(len)
                RandomAccessFile(job.file,"r").use{it.seek(off);it.readFully(b)}
                j("data_base64" to Base64.getEncoder().encodeToString(b),"next_offset" to off+len,"eof" to (off+len==total),"bytes" to total)
            }
        }
    }
}
