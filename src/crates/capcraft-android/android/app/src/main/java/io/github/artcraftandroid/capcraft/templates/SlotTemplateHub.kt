// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.templates

import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.capcraft.core.RowKind
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray

private fun readTemplates(raw:String):List<JSONObject> = runCatching{
    val a=JSONArray(raw); (0 until minOf(a.length(),25)).mapNotNull{runCatching{SlotTemplate.decode(a.getJSONObject(it).toString())}.getOrNull()}
}.getOrDefault(emptyList())
private fun persist(context:android.content.Context,o:JSONObject){
    val p=context.getSharedPreferences("emocut-slot-templates-v2",0)
    val all=(listOf(o)+readTemplates(p.getString("recipes","[]")?:"[]").filterNot{it.toString()==o.toString()}).take(25)
    p.edit().putString("recipes",JSONArray().apply{all.forEach{put(it)}}.toString()).apply()
}

/** Fixed 96x96 RGB565 tile: no EXIF, filename, source bytes or arbitrary decoder content. */
private fun coverOf(context:android.content.Context,uri:Uri):String{
    val resolver=context.contentResolver;val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    (resolver.openInputStream(uri)?:error("Cannot read cover")).use{BitmapFactory.decodeStream(it,null,bounds)}
    require(bounds.outWidth in 1..16000&&bounds.outHeight in 1..16000){"Unsupported image dimensions"}
    var sample=1
    while(maxOf(bounds.outWidth,bounds.outHeight)/sample>256)sample*=2
    val raw=resolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})}?:error("Cannot decode cover")
    val crop=Bitmap.createScaledBitmap(raw,96,96,true)
    val bytes=ByteArray(18432)
    for(y in 0..95)for(x in 0..95){
        val c=crop.getPixel(x,y);val p=((c shr 19 and 31) shl 11) or ((c shr 10 and 63) shl 5) or (c shr 3 and 31);val at=(y*96+x)*2
        bytes[at]=(p shr 8).toByte();bytes[at+1]=p.toByte()
    }
    if(crop!==raw)crop.recycle();raw.recycle()
    return android.util.Base64.encodeToString(bytes,android.util.Base64.NO_WRAP)
}
@Composable private fun PublicCover(o:JSONObject){
    val bitmap=remember(o.optString("cover")){
        if(o.isNull("cover")) null else runCatching{
            val bytes=android.util.Base64.decode(o.getString("cover"),android.util.Base64.NO_WRAP);require(bytes.size==18432)
            Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888).apply{
                for(y in 0..95)for(x in 0..95){val at=(y*96+x)*2;val p=((bytes[at].toInt() and 255) shl 8) or (bytes[at+1].toInt() and 255)
                    setPixel(x,y,android.graphics.Color.rgb((p shr 11 and 31)*255/31,(p shr 5 and 63)*255/63,(p and 31)*255/31))}
            }
        }.getOrNull()
    }
    if(bitmap!=null)Image(bitmap.asImageBitmap(),"Creator-approved cover",modifier=Modifier.fillMaxWidth().height(112.dp),contentScale=ContentScale.Crop)
}
@Composable private fun SlotPreview(o:JSONObject){
    PublicCover(o)
    val slots=o.getJSONArray("slots")
    val duration=(0 until slots.length()).sumOf{slots.getJSONObject(it).getLong("duration_us")}
    Text("${slots.length()} photo/video slots  •  ${"%.1f".format(duration/1e6)}s  •  ${o.getInt("width")}×${o.getInt("height")}",fontSize=12.sp)
    Row(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)){
        for(i in 0 until slots.length()){
            Box(Modifier.weight((slots.getJSONObject(i).getLong("duration_us").toFloat()/duration).coerceAtLeast(.03f)).height(48.dp).background(if(i%2==0)Color(0xFF7851BA)else Color(0xFFBA427D),RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){
                Text("${i+1}",color=Color.White,fontWeight=FontWeight.Bold)
            }
        }
    }
    Text("Timeline preview · original creator media is not shared.",fontSize=11.sp)
}

@Composable fun CreatorTemplateHub(onUse:(JSONObject)->Unit,onOpenCreator:()->Unit){
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    val prefs=remember{context.getSharedPreferences("emocut-slot-templates-v2",0)}
    var local by remember{mutableStateOf(readTemplates(prefs.getString("recipes","[]")?:"[]"))}
    var community by remember{mutableStateOf<List<Pair<String,JSONObject>>>(emptyList())}
    var tab by remember{mutableStateOf(0)}
    var server by remember{mutableStateOf(prefs.getString("origin","")?:"")}
    var cursor by remember{mutableStateOf<Int?>(null)}
    var status by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var publish by remember{mutableStateOf<JSONObject?>(null)}
    var token by remember{mutableStateOf("")}
    var consent by remember{mutableStateOf(false)}
    var report by remember{mutableStateOf<String?>(null)}
    var reason by remember{mutableStateOf("")}
    var exporting by remember{mutableStateOf<JSONObject?>(null)}
    val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null) scope.launch{
            val result=withContext(Dispatchers.IO){runCatching{
                context.contentResolver.openInputStream(uri)?.use{input->
                    val buffer=ByteArray(SlotTemplate.MAX_BYTES+1);var size=0
                    while(size<buffer.size){val n=input.read(buffer,size,buffer.size-size);if(n<0)break;size+=n}
                    require(size<=SlotTemplate.MAX_BYTES)
                    SlotTemplate.decode(String(buffer,0,size,Charsets.UTF_8))
                }?:error("Cannot open template")
            }}
            result.onSuccess{persist(context,it);local=readTemplates(prefs.getString("recipes","[]")?:"[]");tab=1;status="Template imported"}.onFailure{status=it.message?:"Invalid template"}
        }
    }
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        val o=exporting;exporting=null
        if(uri!=null&&o!=null)scope.launch{
            status=withContext(Dispatchers.IO){runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(o.toString().toByteArray(Charsets.UTF_8))}?:error("Cannot write file")}.fold({"Template saved"},{it.message?:"Export failed"})}
        }
    }
    fun load(offset:Int=0){busy=true;scope.launch{
        try{val (rows,next)=withContext(Dispatchers.IO){TemplateCommunity.browseSlots(server,offset)}
            community=if(offset==0)rows else (community+rows).distinctBy{it.first};cursor=next
            prefs.edit().putString("origin",TemplateCommunity.origin(server)).apply();status="${community.size} creator templates loaded"
        }catch(e:Exception){status=e.message?:"Community unavailable"}finally{busy=false}
    }}
    LazyVerticalGrid(columns=GridCells.Adaptive(152.dp), modifier=Modifier.fillMaxSize().statusBarsPadding(),contentPadding=PaddingValues(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
        item(span={GridItemSpan(maxLineSpan)}){
            Text("Creator templates",fontSize=28.sp,fontWeight=FontWeight.Bold)
            Text("Find a creator edit. Replace the numbered slots with your own photos and videos.")
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(tab==0,{tab=0},{Text("Community")})
                FilterChip(tab==1,{tab=1;local=readTemplates(prefs.getString("recipes","[]")?:"[]")},{Text("My templates")})
            }
            if(status.isNotBlank())Text(status,fontSize=12.sp)
        }
        if(tab==0){
            item(span={GridItemSpan(maxLineSpan)}){
                OutlinedTextField(server,{server=it;community=emptyList();cursor=null},label={Text("Community HTTPS server")},singleLine=true,enabled=!busy,modifier=Modifier.fillMaxWidth())
                Text("No public registry is configured until you connect a deployed server.",fontSize=12.sp)
                Button(onClick={load()},enabled=!busy&&server.isNotBlank()){Text("Load creator templates")}
                if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            items(community,key={it.first}){(id,o)->Card{Column(Modifier.padding(12.dp)){Text(o.getString("title"),fontSize=20.sp,fontWeight=FontWeight.Bold);Text("By "+o.getString("author"));Text(o.getString("description"));SlotPreview(o);Column{Button(onClick={onUse(o)}){Text("Use template")};TextButton(onClick={persist(context,o);status="Saved to My templates"}){Text("Save")};TextButton(onClick={report=id;reason=""}){Text("Report")}}}}}
            cursor?.let{next->item(span={GridItemSpan(maxLineSpan)}){OutlinedButton(onClick={load(next)},enabled=!busy){Text("More")}}}
        }else{
            item(span={GridItemSpan(maxLineSpan)}){Button(onClick=onOpenCreator){Text("Create from an edited project")};OutlinedButton(onClick={importer.launch(arrayOf("application/json","text/plain","application/octet-stream"))}){Text("Import creator template")};if(local.isEmpty())Text("Make an edit first, then save it as a template from the editor's Studio panel.")}
            items(local){o->Card{Column(Modifier.padding(12.dp)){Text(o.getString("title"),fontSize=20.sp,fontWeight=FontWeight.Bold);Text("By "+o.getString("author"));Text(o.getString("description"));SlotPreview(o);Button(onClick={onUse(o)}){Text("Use template")};Column{TextButton(onClick={publish=o;token="";consent=false}){Text("Publish")};TextButton(onClick={exporting=o;exporter.launch("emocut-creator-template.json")}){Text("Export file")}}}}}
        }
    }
    publish?.let{o->AlertDialog(onDismissRequest={publish=null;token=""},title={Text("Publish creator template")},text={Column(Modifier.verticalScroll(rememberScrollState())){
        SlotPreview(o);Text("Your alias, title, description, slot timing, transforms and supported effects will be public. The optional selected cover is public; original photos, video and audio are NOT uploaded.")
        OutlinedTextField(server,{server=it;token=""},label={Text("HTTPS server")},singleLine=true)
        OutlinedTextField(token,{token=it},label={Text("Publisher credential")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
        TextButton(enabled=!busy&&server.isNotBlank(),onClick={busy=true;scope.launch{try{token=withContext(Dispatchers.IO){TemplateCommunity.createPublisher(server).second};status="New publisher credential. Copy privately."}catch(e:Exception){status=e.message?:"Signup failed"}finally{busy=false}}}){Text("Create publisher access")}
        if(token.isNotBlank())TextButton(onClick={
            val clipboard=context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip=android.content.ClipData.newPlainText("EmoCut publisher credential",token)
            clip.description.extras=android.os.PersistableBundle().apply{putBoolean("android.content.extra.IS_SENSITIVE",true)}
            clipboard.setPrimaryClip(clip)
        }){Text("Copy credential privately")}
        Row(verticalAlignment=Alignment.CenterVertically){Checkbox(consent,{consent=it});Text("I consent to publishing this template publicly.")}
        Text(status,fontSize=12.sp)
    }},confirmButton={TextButton(enabled=consent&&!busy&&token.length>=24,onClick={val secret=token;busy=true;scope.launch{try{withContext(Dispatchers.IO){TemplateCommunity.publishSlots(server,secret,o)};publish=null;token="";status="Published";tab=0}catch(e:Exception){status=e.message?:"Publish failed"}finally{busy=false}}}){Text("Publish publicly")}},dismissButton={TextButton(onClick={publish=null;token=""}){Text("Cancel")}})}
    report?.let{id->AlertDialog(onDismissRequest={report=null},title={Text("Report template")},text={OutlinedTextField(reason,{reason=it.take(240)},label={Text("Reason")})},confirmButton={TextButton(enabled=reason.isNotBlank(),onClick={val why=reason;report=null;scope.launch{status=runCatching{withContext(Dispatchers.IO){TemplateCommunity.report(server,id,why)}}.fold({"Reported"},{it.message?:"Report failed"})}}){Text("Report")}},dismissButton={TextButton(onClick={report=null}){Text("Cancel")}})}
}

@Composable fun FillTemplateDialog(recipe:JSONObject,onDismiss:()->Unit,onFill:(List<Uri>,String)->Unit){
    val count=recipe.getJSONArray("slots").length()
    val picks=remember(recipe){mutableStateListOf<Uri?>().apply{repeat(count){add(null)}}}
    var picking by remember{mutableStateOf(-1)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){uri->if(uri!=null&&picking in 0 until count)picks[picking]=uri;picking=-1}
    AlertDialog(onDismissRequest=onDismiss,title={Text("Use "+recipe.getString("title"))},text={Column(Modifier.verticalScroll(rememberScrollState())){
        SlotPreview(recipe)
        Text("Choose one photo or video for each slot. The timing and effects stay; shorter videos hold the last frame.")
        for(i in 0 until count){
            OutlinedButton(onClick={picking=i;picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))},modifier=Modifier.fillMaxWidth()){
                val seconds=recipe.getJSONArray("slots").getJSONObject(i).getLong("duration_us")/1e6
                Text("Slot ${i+1} • ${"%.2f".format(seconds)}s • "+if(picks[i]==null)"Choose media" else "Selected ✓")
            }
        }
    }},confirmButton={TextButton(enabled=picks.all{it!=null},onClick={onFill(picks.filterNotNull(),SlotTemplate.PREFIX+recipe.toString())}){Text("Create video")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}

@Composable fun CreatorTemplateDialog(vm:EditorViewModel,onDismiss:()->Unit){
    val context=LocalContext.current;var title by remember{mutableStateOf("")};var author by remember{mutableStateOf("")};var description by remember{mutableStateOf("")};var status by remember{mutableStateOf("")}
    val scope=rememberCoroutineScope()
    var consentAudio by remember{mutableStateOf(false)}
    var cover by remember{mutableStateOf<String?>(null)}
    var coverBusy by remember{mutableStateOf(false)}
    val coverPick=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){uri->if(uri!=null){coverBusy=true;scope.launch{val result=withContext(Dispatchers.IO){runCatching{coverOf(context,uri)}};result.onSuccess{cover=it;status="Public cover selected. Low-resolution copy only."}.onFailure{status=it.message?:"Cover failed"};coverBusy=false}}}
    AlertDialog(onDismissRequest=onDismiss,title={Text("Create reusable template")},text={Column(Modifier.verticalScroll(rememberScrollState())){
        Text("The current edit becomes numbered photo/video slots. Your original media is excluded. Supported: contiguous main-track clips, transforms, keyframes, basic speeds and supported effects/transitions.")
        OutlinedTextField(title,{title=it.take(64)},label={Text("Template title")})
        OutlinedTextField(author,{author=it.take(48)},label={Text("Public creator alias")})
        OutlinedTextField(description,{description=it.take(240)},label={Text("Description")})
        Row(verticalAlignment=Alignment.CenterVertically){Checkbox(consentAudio,{consentAudio=it});Text("Exclude the original soundtrack and clip audio; users can add their own sound.")}
        Text("Optional: choose a public cover you own. Only a 96×96 pixel preview is shared.")
        OutlinedButton(enabled=!coverBusy,onClick={coverPick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))}){Text(if(cover==null)"Choose cover image" else "Replace cover image")}
        cover?.let{PublicCover(JSONObject().put("cover",it));TextButton(onClick={cover=null}){Text("Remove cover")}}
        Text(status,fontSize=12.sp)
    }},confirmButton={TextButton(enabled=!coverBusy,onClick={
        runCatching{
            require(vm.busy==null){"Wait for the current edit"}
            val v=vm.timeline?:error("Open an edited project")
            require(v.rows.filter{it.kind!=RowKind.MAIN && it.kind!=RowKind.AUDIO}.all{it.clips.isEmpty()}){"This version requires main-track video/photos. Overlay, text and effect layers are not supported; remove them from a COPY."}
            require(consentAudio){"Confirm that the original audio is excluded."}
            val clips=v.rows.first{it.kind==RowKind.MAIN}.clips.sortedBy{it.startUs}
            var start=0L
            clips.forEach{require(it.kind=="image"||it.kind=="video");require(kotlin.math.abs(it.startUs-start)<=2){"Template requires contiguous clips"};start+=it.durationUs}
            require(v.fpsDen==1L){"Use an integer frame rate"}
            SlotTemplate.decode(SlotTemplate.capture(title,author,description,v.width.toInt(),v.height.toInt(),v.fpsNum.toInt(),clips.map{it.durationUs to JSONObject(it.json)}).put("cover",cover?:JSONObject.NULL).toString())
        }.onSuccess{persist(context,it);vm.message="Creator template saved to My templates. Publish only when ready.";onDismiss()}.onFailure{status=it.message?:"Unable to create template"}
    }){Text("Save template")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}
