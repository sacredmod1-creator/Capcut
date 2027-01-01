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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.CapCraftTheme
import io.github.artcraftandroid.capcraft.ui.CapCraftHomeTheme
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
@Composable private fun SlotPreview(o:JSONObject, compact:Boolean=false){
    val slots=o.getJSONArray("slots")
    val total=(0 until slots.length()).sumOf{slots.getJSONObject(it).getLong("duration_us")}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)){
        if(!o.isNull("cover")) PublicCover(o)
        else Box(
            Modifier.fillMaxWidth().height(if(compact) 88.dp else 72.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant,RoundedCornerShape(12.dp)),
            contentAlignment=Alignment.Center
        ){
            Text("EMO  /  "+slots.length(),style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface),color=MaterialTheme.colorScheme.primary)
        }
        Text("${slots.length()} slots  •  ${"%.1f".format(total/1e6)}s",style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant))
        Text("${o.getInt("width")}×${o.getInt("height")}",style=Type.Tiny.copy(color=MaterialTheme.colorScheme.onSurfaceVariant))
        Row(
            Modifier.fillMaxWidth().semantics{contentDescription="Timeline schematic: ${slots.length()} slots"},
            horizontalArrangement=Arrangement.spacedBy(2.dp)
        ){
            for(i in 0 until slots.length()){
                Box(
                    Modifier.weight((slots.getJSONObject(i).getLong("duration_us").toFloat()/total).coerceAtLeast(.035f))
                        .height(if(compact) 8.dp else 12.dp)
                        .background(if(i%2==0)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,RoundedCornerShape(3.dp))
                )
            }
        }
        if(!compact)Text("Timeline preview. Original creator media is not shared.",style=Type.Tiny.copy(color=MaterialTheme.colorScheme.onSurfaceVariant))
    }
}
@Composable private fun TemplateButton(label:String,onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true){
    Button(onClick=onClick,modifier=modifier.heightIn(min=48.dp),enabled=enabled,
        colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.primary,contentColor=MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor=MaterialTheme.colorScheme.surfaceVariant,disabledContentColor=MaterialTheme.colorScheme.onSurfaceVariant),
        contentPadding=PaddingValues(horizontal=12.dp,vertical=8.dp)){
        Text(label,fontSize=14.sp,fontWeight=FontWeight.SemiBold,color=if(enabled)MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable private fun TemplateOutline(label:String,onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true){
    OutlinedButton(onClick=onClick,modifier=modifier.heightIn(min=48.dp),enabled=enabled,
        colors=ButtonDefaults.outlinedButtonColors(contentColor=MaterialTheme.colorScheme.onSurface,disabledContentColor=MaterialTheme.colorScheme.onSurfaceVariant),
        contentPadding=PaddingValues(horizontal=10.dp,vertical=8.dp)){
        Text(label,fontSize=13.sp,color=if(enabled)MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable private fun TemplateState(title:String,body:String,action:String?,onAction:()->Unit){
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant,RoundedCornerShape(18.dp)).padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text(title,style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface))
        Text(body,style=Type.Body.copy(color=MaterialTheme.colorScheme.onSurface),color=MaterialTheme.colorScheme.onSurfaceVariant)
        if(action!=null)TemplateButton(action,onAction,Modifier.fillMaxWidth())
    }
}
@Composable private fun TemplateCard(o:JSONObject,isLocal:Boolean,onUse:()->Unit,onFirst:()->Unit,onSecond:()->Unit){
    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),
        colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant,contentColor=MaterialTheme.colorScheme.onSurface)){
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            SlotPreview(o,compact=true)
            Text(o.getString("title"),style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface),maxLines=2,overflow=TextOverflow.Ellipsis)
            Text("By "+o.getString("author"),style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(o.getString("description"),style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),maxLines=3,overflow=TextOverflow.Ellipsis)
            TemplateButton("Use template",onUse,Modifier.fillMaxWidth())
            TemplateOutline(if(isLocal)"Publish" else "Save",onFirst,Modifier.fillMaxWidth())
            TextButton(onClick=onSecond,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.textButtonColors(contentColor=MaterialTheme.colorScheme.onSurfaceVariant),contentPadding=PaddingValues(6.dp)){
                Text(if(isLocal)"Export file" else "Report",fontSize=12.sp)
            }
        }
    }
}

/** Original timeline schematic for offline starters; no creator photo or
 * soundtrack is bundled and no simulated views/popularity are shown. */
@Composable private fun StarterCard(starter:StarterTemplates.Starter,onUse:()->Unit){
    val durations=remember(starter){starter.slotDurationsUs}
    val title=remember(starter){starter.title}
    val total=durations.sum()
    val accent=Color(starter.accent)
    val ink=Color(starter.ink)
    val background=Color(starter.background)
    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),
        colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant,contentColor=MaterialTheme.colorScheme.onSurface)){
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            Column(Modifier.fillMaxWidth().background(background,RoundedCornerShape(12.dp))
                .padding(10.dp).semantics{contentDescription="Timeline schematic for $title, ${durations.size} media slots"},
                verticalArrangement=Arrangement.spacedBy(8.dp)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Text("9:16",fontSize=11.sp,fontWeight=FontWeight.Bold,color=ink,
                        modifier=Modifier.background(accent,RoundedCornerShape(6.dp)).padding(horizontal=6.dp,vertical=3.dp))
                    Text("${durations.size} SLOTS",fontSize=10.sp,fontWeight=FontWeight.Bold,color=Color.White)
                }
                Row(Modifier.fillMaxWidth().height(46.dp),horizontalArrangement=Arrangement.spacedBy(3.dp),verticalAlignment=Alignment.Bottom){
                    durations.forEachIndexed{i,duration->
                        Box(Modifier.weight((duration.toFloat()/total).coerceAtLeast(.035f))
                            .fillMaxHeight(if(i%3==0).70f else if(i%3==1)1f else .85f)
                            .background(if(i%2==0)accent else accent.copy(alpha=.58f),RoundedCornerShape(5.dp)))
                    }
                }
                Text("TIMELINE SCHEMATIC",fontSize=9.sp,fontWeight=FontWeight.SemiBold,color=Color.White)
            }
            Text(title,style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface),maxLines=2,overflow=TextOverflow.Ellipsis)
            Text("${starter.style} · ${"%.1f".format(java.util.Locale.ROOT,total/1e6)}s",style=Type.Small.copy(color=MaterialTheme.colorScheme.primary),fontWeight=FontWeight.SemiBold)
            Text(starter.description,style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),maxLines=5,overflow=TextOverflow.Ellipsis)
            TemplateButton("Use template",onUse,Modifier.fillMaxWidth().semantics { contentDescription = "Use $title template" })
        }
    }
}

@Composable fun CreatorTemplateHub(onUse:(JSONObject)->Unit,onOpenCreator:()->Unit)=CapCraftHomeTheme{
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    val prefs=remember{context.getSharedPreferences("emocut-slot-templates-v2",0)}
    var local by remember{mutableStateOf(readTemplates(prefs.getString("recipes","[]")?:"[]"))}
    var community by remember{mutableStateOf<List<Pair<String,JSONObject>>>(emptyList())}
    var tab by remember{mutableStateOf(2)}
    var server by remember{mutableStateOf(prefs.getString("origin","")?:"")}
    var loadedOrigin by remember{mutableStateOf("")}
    var connection by remember{mutableStateOf(false)}
    var draftServer by remember{mutableStateOf("")}
    var connectionError by remember{mutableStateOf("")}
    var search by remember{mutableStateOf("")}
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
    fun showConnection(){
        draftServer=server;connectionError="";connection=true
    }
    fun load(offset:Int=0,requestedOrigin:String=server){
        if(busy)return
        val selected=runCatching{TemplateCommunity.origin(requestedOrigin)}.getOrElse{status=it.message?:"Enter an HTTPS origin";return}
        if(offset==0){community=emptyList();cursor=null;loadedOrigin=""}
        busy=true;status=""
        scope.launch{
            try{
                val (rows,next)=withContext(Dispatchers.IO){TemplateCommunity.browseSlots(selected,offset)}
                community=if(offset==0)rows else (community+rows).distinctBy{it.first}
                cursor=next;loadedOrigin=selected;server=selected
                prefs.edit().putString("origin",selected).apply()
            }catch(e:Exception){status=e.message?:"Community unavailable"}
            finally{busy=false}
        }
    }
    LaunchedEffect(tab,server){if(tab==0&&server.isNotBlank()&&loadedOrigin.isBlank()&&!busy)load()}
    fun matches(o:JSONObject):Boolean{
        val q=search.trim()
        return q.isBlank() || listOf("title","author","description","category").any{o.optString(it).contains(q,ignoreCase=true)}
    }
    LazyVerticalGrid(
        columns=GridCells.Adaptive(154.dp),
        modifier=Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding=PaddingValues(start=14.dp,end=14.dp,top=14.dp,bottom=24.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp),
        horizontalArrangement=Arrangement.spacedBy(10.dp)
    ){
        item(span={GridItemSpan(maxLineSpan)}){
            // A LazyGrid item is one layout cell. Stack every child in a Column.
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text("TEMPLATES",style=Type.Tiny.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
                Text("Create. Share. Remix.",style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface),fontSize=27.sp,fontWeight=FontWeight.Bold)
                Text("Make a creator's edit your own with photos and videos.",style=Type.Body.copy(color=MaterialTheme.colorScheme.onSurface),color=MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    if(tab==2)TemplateButton("Quick creates",{tab=2;search=""},Modifier.weight(1f))
                    else TemplateOutline("Quick creates",{tab=2;search=""},Modifier.weight(1f))
                    if(tab==0)TemplateButton("Community",{tab=0;search=""},Modifier.weight(1f))
                    else TemplateOutline("Community",{tab=0;search=""},Modifier.weight(1f))
                    if(tab==1)TemplateButton("My templates",{tab=1;search=""},Modifier.weight(1f))
                    else TemplateOutline("My templates",{tab=1;search="";local=readTemplates(prefs.getString("recipes","[]")?:"[]")},Modifier.weight(1f))
                }
                if(status.isNotBlank())Text(status,style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),color=MaterialTheme.colorScheme.tertiary)
            }
        }
        if(tab==2){
            item(span={GridItemSpan(maxLineSpan)}){
                Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(7.dp)){
                    Text("Quick creates",style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface),fontSize=22.sp,fontWeight=FontWeight.Bold)
                    Text("Start with a ready-to-edit timing pattern. Replace each slot with your photos or videos. Original offline starters, 9:16 portrait, no included music.",style=Type.Body.copy(color=MaterialTheme.colorScheme.onSurface),color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(StarterTemplates.all,key={starter->"starter-"+starter.id}){starter->
                StarterCard(starter){onUse(starter.recipe())}
            }
        }else if(tab==0){
            item(span={GridItemSpan(maxLineSpan)}){
                Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                            Text("Discover",style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface))
                            Text(if(loadedOrigin.isNotBlank())"Connected • ${community.size} loaded" else if(busy)"Connecting…" else "Not connected",
                                style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),color=if(loadedOrigin.isNotBlank())MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TemplateOutline("Connection",::showConnection,enabled=!busy)
                    }
                    if(loadedOrigin.isNotBlank()||community.isNotEmpty()){
                        OutlinedTextField(search,{search=it.take(120)},label={Text("Search loaded templates")},
                            singleLine=true,modifier=Modifier.fillMaxWidth())
                        TemplateOutline("Refresh",{load()},Modifier.fillMaxWidth(),enabled=!busy)
                    }
                    if(busy){
                        Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                            LinearProgressIndicator(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.primary)
                            Text("Loading creator templates…",style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant))
                        }
                    } else if(loadedOrigin.isBlank()){
                        TemplateState(
                            "Community isn't connected yet",
                            "Connect to your community registry to discover real public templates. Your local templates still work offline.",
                            "Connect",::showConnection
                        )
                    } else if(community.isEmpty()){
                        TemplateState("No public templates yet","This registry is connected, but no creators have published templates. Create and share your own.","My templates"){tab=1;search=""}
                    } else if(community.none{matches(it.second)}){
                        TemplateState("No matches in loaded templates","Try another title or creator, or load more templates below.","Clear search"){search=""}
                    }
                }
            }
            items(community.filter{matches(it.second)},key={it.first}){(id,o)->
                TemplateCard(o,false,{onUse(o)},{persist(context,o);status="Saved to My templates"},{report=id;reason=""})
            }
            cursor?.let{next->item(span={GridItemSpan(maxLineSpan)}){
                Column(Modifier.fillMaxWidth()){
                    TemplateOutline("Load more templates",{load(next)},Modifier.fillMaxWidth(),enabled=!busy&&loadedOrigin.isNotBlank())
                }
            }}
        }else{
            item(span={GridItemSpan(maxLineSpan)}){
                Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Text("Your collection",style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface))
                    Text("Save reusable edits from your own projects or import a creator template.",style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant))
                    TemplateButton("Create from project",onOpenCreator,Modifier.fillMaxWidth())
                    TemplateOutline("Import template file",{importer.launch(arrayOf("application/json","text/plain","application/octet-stream"))},Modifier.fillMaxWidth())
                    if(local.isNotEmpty())OutlinedTextField(search,{search=it.take(120)},label={Text("Search my templates")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    if(local.isEmpty())TemplateState("No saved templates","Open a video project and choose Studio → Templates to save its timeline. You can then use or share it here.",null,{})
                    else if(local.none{matches(it)})TemplateState("No matches","Try another title or creator.","Clear search"){search=""}
                }
            }
            items(local.filter(::matches)){o->
                TemplateCard(o,true,{onUse(o)},{if(server.isBlank()){status="Connect a community registry before publishing.";showConnection()}else{publish=o;token="";consent=false;status=""}},
                    {exporting=o;exporter.launch("emocut-creator-template.json")})
            }
        }
    }
    if(connection)AlertDialog(
        onDismissRequest={connection=false},containerColor=MaterialTheme.colorScheme.surface,
        title={Text("Community connection",style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface))},
        text={Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text("Enter the HTTPS origin of your deployed registry. No account or public service is preconfigured.",style=Type.Body.copy(color=MaterialTheme.colorScheme.onSurface))
            OutlinedTextField(draftServer,{draftServer=it.take(256);connectionError=""},label={Text("Registry HTTPS address")},
                singleLine=true,modifier=Modifier.fillMaxWidth(),isError=connectionError.isNotEmpty())
            if(connectionError.isNotEmpty())Text(connectionError,style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),color=MaterialTheme.colorScheme.error)
            if(server.isNotBlank())Text("Saved address: "+server,style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),maxLines=3,overflow=TextOverflow.Ellipsis)
        }},
        confirmButton={TextButton(onClick={
            runCatching{TemplateCommunity.origin(draftServer)}.onSuccess{selected->connection=false;tab=0;search="";load(0,selected)}
                .onFailure{connectionError=it.message?:"Invalid HTTPS address"}
        },enabled=!busy){Text("Connect")}},
        dismissButton={TextButton(onClick={connection=false}){Text("Cancel")}}
    )
    publish?.let{o->AlertDialog(onDismissRequest={if(!busy){publish=null;token=""}},title={Text("Publish creator template",style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface))},containerColor=MaterialTheme.colorScheme.surface,text={Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
        SlotPreview(o);Text("Your alias, title, description, slot timing, transforms and supported effects will be public. The optional selected cover is public; original photos, video and audio are NOT uploaded.",style=Type.Body.copy(color=MaterialTheme.colorScheme.onSurface))
        Text("Registry: "+server,style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),maxLines=3,overflow=TextOverflow.Ellipsis)
        OutlinedTextField(token,{token=it},label={Text("Publisher credential")},visualTransformation=PasswordVisualTransformation(),singleLine=true,modifier=Modifier.fillMaxWidth())
        TextButton(enabled=!busy&&server.isNotBlank(),onClick={busy=true;scope.launch{try{token=withContext(Dispatchers.IO){TemplateCommunity.createPublisher(server).second};status="New publisher credential. Copy privately."}catch(e:Exception){status=e.message?:"Signup failed"}finally{busy=false}}}){Text("Create publisher access")}
        if(token.isNotBlank())TextButton(onClick={
            val clipboard=context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip=android.content.ClipData.newPlainText("EmoCut publisher credential",token)
            clip.description.extras=android.os.PersistableBundle().apply{putBoolean("android.content.extra.IS_SENSITIVE",true)}
            clipboard.setPrimaryClip(clip)
        }){Text("Copy credential privately")}
        Row(verticalAlignment=Alignment.CenterVertically){Checkbox(consent,{consent=it});Text("I consent to publishing this template publicly.",style=Type.Body.copy(color=MaterialTheme.colorScheme.onSurface),modifier=Modifier.weight(1f))}
        if(status.isNotBlank())Text(status,style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),color=MaterialTheme.colorScheme.tertiary)
    }},confirmButton={TextButton(enabled=consent&&!busy&&token.length>=24,onClick={val secret=token;busy=true;scope.launch{try{withContext(Dispatchers.IO){TemplateCommunity.publishSlots(server,secret,o)};publish=null;token="";status="Published";tab=0;search=""}catch(e:Exception){status=e.message?:"Publish failed"}finally{busy=false}}}){Text("Publish publicly")}},dismissButton={TextButton(enabled=!busy,onClick={publish=null;token=""}){Text("Cancel")}})}
    report?.let{id->AlertDialog(onDismissRequest={report=null},title={Text("Report template",style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface))},containerColor=MaterialTheme.colorScheme.surface,text={OutlinedTextField(reason,{reason=it.take(240)},label={Text("Reason")},modifier=Modifier.fillMaxWidth())},confirmButton={TextButton(enabled=reason.isNotBlank(),onClick={val why=reason;val origin=loadedOrigin;report=null;scope.launch{status=runCatching{withContext(Dispatchers.IO){TemplateCommunity.report(origin,id,why)}}.fold({"Reported"},{it.message?:"Report failed"})}}){Text("Report")}},dismissButton={TextButton(onClick={report=null}){Text("Cancel")}})}
}

@Composable fun FillTemplateDialog(recipe:JSONObject,onDismiss:()->Unit,onFill:(List<Uri>,String)->Unit)=CapCraftHomeTheme{
    val count=recipe.getJSONArray("slots").length()
    val picks=remember(recipe){mutableStateListOf<Uri?>().apply{repeat(count){add(null)}}}
    var picking by remember{mutableStateOf(-1)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){uri->if(uri!=null&&picking in 0 until count)picks[picking]=uri;picking=-1}
    AlertDialog(onDismissRequest=onDismiss,containerColor=MaterialTheme.colorScheme.surface,title={Text("Use "+recipe.getString("title"),style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface),maxLines=2,overflow=TextOverflow.Ellipsis)},text={Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
        SlotPreview(recipe)
        Text("Choose one photo or video for each slot. The timing and effects stay; shorter videos hold the last frame. Original clip audio is muted; add your own soundtrack in the editor.",style=Type.Body.copy(color=MaterialTheme.colorScheme.onSurface))
        Text("${picks.count{it!=null}} of $count slots selected",style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),color=MaterialTheme.colorScheme.primary)
        for(i in 0 until count){
            OutlinedButton(onClick={picking=i;picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))},modifier=Modifier.fillMaxWidth()){
                val seconds=recipe.getJSONArray("slots").getJSONObject(i).getLong("duration_us")/1e6
                Text("Slot ${i+1} • ${"%.2f".format(seconds)}s • "+if(picks[i]==null)"Choose" else "Selected ✓",color=MaterialTheme.colorScheme.onSurface)
            }
        }
    }},confirmButton={TextButton(enabled=picks.all{it!=null},onClick={onFill(picks.filterNotNull(),SlotTemplate.PREFIX+recipe.toString())}){Text("Create video")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}

@Composable fun CreatorTemplateDialog(vm:EditorViewModel,onDismiss:()->Unit)=CapCraftTheme{
    val context=LocalContext.current;var title by remember{mutableStateOf("")};var author by remember{mutableStateOf("")};var description by remember{mutableStateOf("")};var status by remember{mutableStateOf("")}
    val scope=rememberCoroutineScope()
    var consentAudio by remember{mutableStateOf(false)}
    var cover by remember{mutableStateOf<String?>(null)}
    var coverBusy by remember{mutableStateOf(false)}
    val coverPick=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){uri->if(uri!=null){coverBusy=true;scope.launch{val result=withContext(Dispatchers.IO){runCatching{coverOf(context,uri)}};result.onSuccess{cover=it;status="Public cover selected. Low-resolution copy only."}.onFailure{status=it.message?:"Cover failed"};coverBusy=false}}}
    AlertDialog(onDismissRequest=onDismiss,containerColor=MaterialTheme.colorScheme.surface,title={Text("Create reusable template",style=Type.Title.copy(color=MaterialTheme.colorScheme.onSurface))},text={Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text("The current edit becomes numbered photo/video slots. Your original media is excluded. Supported: contiguous main-track clips, transforms, keyframes, basic speeds and supported effects/transitions.",style=Type.Body.copy(color=MaterialTheme.colorScheme.onSurface))
        OutlinedTextField(title,{title=it.take(64)},label={Text("Template title")},modifier=Modifier.fillMaxWidth(),singleLine=true)
        OutlinedTextField(author,{author=it.take(48)},label={Text("Public creator alias")},modifier=Modifier.fillMaxWidth(),singleLine=true)
        OutlinedTextField(description,{description=it.take(240)},label={Text("Description")},modifier=Modifier.fillMaxWidth(),minLines=2,maxLines=4)
        Row(verticalAlignment=Alignment.CenterVertically){Checkbox(consentAudio,{consentAudio=it});Text("Exclude the original soundtrack and clip audio; users can add their own sound.",style=Type.Body.copy(color=MaterialTheme.colorScheme.onSurface),modifier=Modifier.weight(1f))}
        Text("Optional: choose a public cover you own. Only a 96×96 pixel preview is shared.",style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant))
        OutlinedButton(enabled=!coverBusy,onClick={coverPick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))}){Text(if(cover==null)"Choose cover image" else "Replace cover image")}
        cover?.let{PublicCover(JSONObject().put("cover",it));TextButton(onClick={cover=null}){Text("Remove cover")}}
        if(status.isNotBlank())Text(status,style=Type.Small.copy(color=MaterialTheme.colorScheme.onSurfaceVariant),color=MaterialTheme.colorScheme.tertiary)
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
