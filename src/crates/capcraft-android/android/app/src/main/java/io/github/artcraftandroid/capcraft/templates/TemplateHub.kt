// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.templates

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.artcraftandroid.capcraft.core.RowKind
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val bg=Palette.Black
private val card=Palette.Card
private val muted=Palette.TextSecondary
private val accent=Palette.Accent

@Composable
private fun RecipeCard(r:TemplateRecipe,source:String,onUse:()->Unit,onMore:()->Unit){
    val tones=when(r.category){
        "Beat"->listOf(Color(0xFF1A3B36),Color(0xFF2D6A5C))
        "Cinematic"->listOf(Color(0xFF343A3B),Color(0xFF8E5837))
        else->listOf(Color(0xFF294953),Color(0xFF386B78))
    }
    Surface(color=card,shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()){
        Column{
            Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(tones)).padding(16.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(r.category.uppercase(),color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
                    Spacer(Modifier.weight(1f));Text("✦  "+r.shots.first().bpm+" BPM",color=Color.White,fontSize=12.sp)
                }
                Spacer(Modifier.height(8.dp));Text(r.title,color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)
                Text(source+"  •  "+r.author,color=Color.White.copy(alpha=.86f),fontSize=12.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    r.shots.take(6).forEachIndexed{i,s->Box(Modifier.weight(1f).height(25.dp).background(Color.White.copy(alpha=.12f+.1f*(i%3)),RoundedCornerShape(5.dp)),contentAlignment=Alignment.Center){Text(if(s.effect=="none")"—" else "✦",fontSize=12.sp,color=Color.White)}}
                }
            }
            Column(Modifier.padding(16.dp)){
                Text(r.description,color=muted,fontSize=13.sp)
                Spacer(Modifier.height(8.dp))
                Text(r.shots.mapNotNull{TemplateCodec.effects[it.effect]}.distinct().joinToString(" · "),color=accent,fontSize=12.sp)
                Row(verticalAlignment=Alignment.CenterVertically){
                    Button(onClick=onUse,colors=ButtonDefaults.buttonColors(containerColor=accent,contentColor=bg)){Text("Use template")}
                    Spacer(Modifier.weight(1f));TextButton(onClick=onMore){Text("Details",color=accent)}
                }
            }
        }
    }
}

/** Templates works offline. Community network access is explicit and visibly labeled. */
@Composable
fun TemplateHub(modifier:Modifier=Modifier,onUse:(TemplateRecipe)->Unit,embedded:Boolean=false){
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("emocut-community-v1",0)}
    val scope=rememberCoroutineScope()
    val builtins=remember{TemplateCodec.builtIns()}
    var local by remember{mutableStateOf(runCatching{val a=JSONArray(prefs.getString("recipes","[]")?:"[]");(0 until minOf(a.length(),25)).map{TemplateCodec.fromJson(a.getJSONObject(it))}}.getOrDefault(emptyList()))}
    fun store(r:TemplateRecipe){
        local=(listOf(r)+local.filterNot{it==r}).take(25)
        prefs.edit().putString("recipes",JSONArray().apply{local.forEach{put(TemplateCodec.json(it))}}.toString()).apply()
    }
    var tab by remember{mutableStateOf(0)}
    var server by remember{mutableStateOf(prefs.getString("origin","")?:"")}
    var entries by remember{mutableStateOf<List<CommunityEntry>>(emptyList())}
    var next by remember{mutableStateOf<Int?>(null)}
    var loadedOrigin by remember{mutableStateOf("")}
    var status by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var details by remember{mutableStateOf<TemplateRecipe?>(null)}
    var detailId by remember{mutableStateOf<String?>(null)}
    var exporting by remember{mutableStateOf<TemplateRecipe?>(null)}
    var publishing by remember{mutableStateOf<TemplateRecipe?>(null)}
    var editing by remember{mutableStateOf<TemplateRecipe?>(null)}
    var token by remember{mutableStateOf("")}
    var consent by remember{mutableStateOf(false)}
    var signupStatus by remember{mutableStateOf("")}
    var reportId by remember{mutableStateOf<String?>(null)}
    var reason by remember{mutableStateOf("")}
    fun refresh(offset:Int=0){
        if(busy)return
        val selected=runCatching{TemplateCommunity.origin(server)}.getOrElse{status=it.message?:"Invalid HTTPS server";return}
        if(offset==0){entries=emptyList();next=null}
        busy=true;status="Connecting…"
        scope.launch{
            try{
                val(rows,n)=withContext(Dispatchers.IO){TemplateCommunity.browse(selected,offset)}
                entries=if(offset==0)rows else(entries+rows).distinctBy{it.id}
                next=n;loadedOrigin=selected;prefs.edit().putString("origin",selected).apply()
                status=if(entries.isEmpty())"No public templates yet." else entries.size.toString()+" public templates loaded"
            }catch(e:Exception){status=e.message?:"Server unavailable";if(offset==0){entries=emptyList();loadedOrigin=""}}
            finally{busy=false}
        }
    }
    val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{
            val result=withContext(Dispatchers.IO){runCatching{
                val text=context.contentResolver.openInputStream(uri)?.use{input->
                    val b=ByteArray(TemplateCodec.MAX_BYTES+1);var total=0
                    while(total<b.size){val n=input.read(b,total,b.size-total);if(n<0)break;total+=n}
                    require(total<=TemplateCodec.MAX_BYTES){"Template file too large"};String(b,0,total,Charsets.UTF_8)
                }?:error("Unable to open file")
                TemplateCodec.decode(text)
            }}
            result.onSuccess{store(it);tab=1;status="Imported style template"}.onFailure{status=it.message?:"Invalid template"}
        }
    }
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        val r=exporting;exporting=null
        if(uri!=null&&r!=null)scope.launch{
            val result=withContext(Dispatchers.IO){runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(TemplateCodec.encode(r).toByteArray(Charsets.UTF_8))}?:error("Cannot write file")}}
            status=if(result.isSuccess)"Style exported; no project media included." else "Could not save template"
        }
    }
    LazyColumn(modifier.fillMaxSize().background(bg).then(if(embedded)Modifier else Modifier.statusBarsPadding()),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
            Text("Templates",color=Color.White,fontSize=27.sp,fontWeight=FontWeight.Bold)
            Text("Style recipes · your own photos, video and audio",color=muted,fontSize=13.sp)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                listOf("Featured","My styles","Community").forEachIndexed{i,name->
                    Surface(Modifier.weight(1f).clickable{tab=i},shape=RoundedCornerShape(12.dp),color=if(tab==i)accent else card){
                        Box(Modifier.padding(vertical=10.dp),contentAlignment=Alignment.Center){Text(name,color=if(tab==i)bg else Color.White,fontSize=12.sp,fontWeight=FontWeight.Medium)}
                    }
                }
            }
            if(status.isNotBlank())Text(status,modifier=Modifier.padding(top=10.dp),color=muted,fontSize=12.sp)
        }
        when(tab){
            0->{item{Text("Original EmoCut styles  •  works offline",color=accent,fontSize=12.sp)};items(builtins){r->RecipeCard(r,"Built in",{onUse(r)},{details=r;detailId=null})}}
            1->{
                item{
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Button(onClick={editing=builtins.first().copy(title="",author="",description="")}){Text("Create style")}
                        OutlinedButton(onClick={importer.launch(arrayOf("application/json","text/plain","application/octet-stream"))}){Text("Import JSON")}
                    }
                    if(local.isEmpty())Text("Create a preset or import a style-only JSON file.",color=muted,fontSize=13.sp)
                }
                items(local){r->RecipeCard(r,"Local",{onUse(r)},{details=r;detailId=null})}
            }
            2->{
                item{
                    Text("Shared server",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.SemiBold)
                    Text("Host a community registry first. Enter its HTTPS address; public styles can be browsed without a token.",color=muted,fontSize=13.sp)
                    OutlinedTextField(value=server,onValueChange={server=it;loadedOrigin="";entries=emptyList();next=null},label={Text("HTTPS server origin")},singleLine=true,modifier=Modifier.fillMaxWidth().padding(top=8.dp),enabled=!busy)
                    Row(verticalAlignment=Alignment.CenterVertically){Button(onClick={refresh()},enabled=!busy&&server.isNotBlank()){Text("Load public feed")};if(busy)CircularProgressIndicator(Modifier.padding(12.dp).size(20.dp),strokeWidth=2.dp)}
                    Text(if(loadedOrigin.isBlank())"Not connected" else "Connected to "+loadedOrigin,color=muted,fontSize=12.sp)
                    if(entries.isEmpty())Text("Offline featured and local styles remain available.",color=muted,fontSize=13.sp)
                }
                items(entries,key={it.id}){entry->RecipeCard(entry.recipe,"Public",{onUse(entry.recipe)},{details=entry.recipe;detailId=entry.id})}
                if(next!=null)item{OutlinedButton(onClick={refresh(next?:0)},enabled=!busy){Text("Load more")}}
            }
        }
    }
    details?.let{r->
        AlertDialog(onDismissRequest={details=null;detailId=null},title={Text(r.title)},text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                Text(r.category+" • "+r.author+"\n"+r.description)
                Text("Uses your media. No photos, audio, project files or private paths are included. Existing unrelated effects and authored transitions stay.")
                TextButton(onClick={store(r);details=null;tab=1;status="Saved to My styles"}){Text("Save local copy")}
                TextButton(onClick={editing=r;details=null}){Text("Customize")}
                TextButton(onClick={exporting=r;exporter.launch("emocut-style.json");details=null}){Text("Export style JSON")}
                TextButton(onClick={publishing=r;consent=false;token="";signupStatus="";details=null}){Text("Publish to community")}
                if(detailId!=null&&loadedOrigin.isNotBlank())TextButton(onClick={reportId=detailId;reason="";details=null}){Text("Report public template")}
            }
        },confirmButton={TextButton(onClick={details=null;onUse(r)}){Text("Use template")}},dismissButton={TextButton(onClick={details=null}){Text("Close")}})
    }
    editing?.let{initial->RecipeEditor(initial,{editing=null},{r->store(r);editing=null;tab=1;status="Style saved locally"})}
    publishing?.let{r->
        AlertDialog(onDismissRequest={if(!busy){publishing=null;token=""}},title={Text("Publish style?")},text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                Text("Everyone using this server can see and reuse your title, alias, description and style settings. Your media and project are not uploaded.")
                OutlinedTextField(server,{server=it;token="";signupStatus=""},label={Text("HTTPS server")},singleLine=true,enabled=!busy)
                OutlinedTextField(token,{token=it},label={Text("Publisher credential")},singleLine=true,visualTransformation=PasswordVisualTransformation(),enabled=!busy)
                TextButton(enabled=!busy&&server.isNotBlank(),onClick={
                    val selected=server;busy=true;signupStatus="Checking publisher signup…"
                    scope.launch{
                        try{
                            val(id,secret)=withContext(Dispatchers.IO){TemplateCommunity.createPublisher(selected)}
                            token=secret;signupStatus="Access created ("+id.take(8)+"). Copy your credential securely before closing."
                        }catch(e:Exception){signupStatus=e.message?:"Unable to create access"}
                        finally{busy=false}
                    }
                }){Text("Create publisher access")}
                if(signupStatus.isNotBlank())Text(signupStatus,fontSize=12.sp)
                if(token.isNotBlank()&&!busy)TextButton(onClick={
                    val clipboard=context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    val clip=android.content.ClipData.newPlainText("EmoCut publisher credential",token)
                    clip.description.extras=android.os.PersistableBundle().apply{putBoolean("android.content.extra.IS_SENSITIVE",true)}
                    clipboard.setPrimaryClip(clip)
                    signupStatus="Credential copied. Keep it private."
                }){Text("Copy credential privately")}
                Row(verticalAlignment=Alignment.CenterVertically){Checkbox(consent,{consent=it});Text("I agree to publish this style publicly.")}
                Text("If open signup is disabled, ask the server owner for an invite credential. Credentials are never saved by the app.",fontSize=12.sp)
            }
        },confirmButton={TextButton(enabled=consent&&!busy&&server.isNotBlank()&&token.length>=24,onClick={
            val selected=server;val secret=token;token="";publishing=null;busy=true;status="Publishing style…"
            scope.launch{try{val id=withContext(Dispatchers.IO){TemplateCommunity.publish(selected,secret,r)};status="Published successfully: "+id.take(8);tab=2}
            catch(e:Exception){status=e.message?:"Publish failed"} finally{busy=false}}
        }){Text("Publish publicly")}},dismissButton={TextButton(enabled=!busy,onClick={publishing=null;token=""}){Text("Cancel")}})
    }
    reportId?.let{id->
        AlertDialog(onDismissRequest={reportId=null},title={Text("Report template")},text={OutlinedTextField(reason,{reason=it.take(240)},label={Text("Reason")})},
            confirmButton={TextButton(enabled=reason.isNotBlank()&&!busy,onClick={
                val origin=loadedOrigin;val why=reason;reportId=null;busy=true
                scope.launch{try{withContext(Dispatchers.IO){TemplateCommunity.report(origin,id,why)};status="Report submitted"}catch(e:Exception){status=e.message?:"Report failed"} finally{busy=false}}
            }){Text("Submit report")}},dismissButton={TextButton(onClick={reportId=null}){Text("Cancel")}})
    }
}
@Composable
private fun RecipeEditor(initial:TemplateRecipe,onClose:()->Unit,onSave:(TemplateRecipe)->Unit){
    var title by remember(initial){mutableStateOf(initial.title)}
    var author by remember(initial){mutableStateOf(initial.author)}
    var description by remember(initial){mutableStateOf(initial.description)}
    var category by remember(initial){mutableStateOf(initial.category)}
    var shots by remember(initial){mutableStateOf(initial.shots)}
    var error by remember{mutableStateOf("")}
    AlertDialog(onDismissRequest=onClose,title={Text("Create style recipe")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            OutlinedTextField(title,{title=it.take(64)},label={Text("Title")},singleLine=true)
            OutlinedTextField(author,{author=it.take(48)},label={Text("Public creator alias")},singleLine=true)
            OutlinedTextField(description,{description=it.take(240)},label={Text("Description")})
            TextButton(onClick={category=TemplateCodec.categories[(TemplateCodec.categories.indexOf(category)+1)%TemplateCodec.categories.size]}){Text("Category: "+category+"  ▾")}
            shots.forEachIndexed{i,s->
                fun change(v:ShotStyle){shots=shots.toMutableList().apply{set(i,v)}}
                Text("Shot "+(i+1),fontWeight=FontWeight.Bold)
                TextButton(onClick={val keys=TemplateCodec.effects.keys.toList();change(s.copy(effect=keys[(keys.indexOf(s.effect)+1)%keys.size]))}){Text("Effect: "+TemplateCodec.effects[s.effect]+"  ▾")}
                Text("Intensity "+s.strength+"%")
                Slider(value=s.strength.toFloat(),onValueChange={change(s.copy(strength=it.toInt()))},valueRange=10f..100f)
                Text("Tempo "+s.bpm+" BPM")
                Slider(value=s.bpm.toFloat(),onValueChange={change(s.copy(bpm=it.toInt()))},valueRange=60f..180f)
                TextButton(onClick={val keys=TemplateCodec.transitions.keys.toList();change(s.copy(transition=keys[(keys.indexOf(s.transition)+1)%keys.size]))}){Text("Transition: "+TemplateCodec.transitions[s.transition]+"  ▾")}
                Text("Transition "+s.transitionMs+" ms")
                Slider(value=s.transitionMs.toFloat(),onValueChange={change(s.copy(transitionMs=it.toInt()))},valueRange=100f..500f)
                TextButton(enabled=shots.size>1,onClick={shots=shots.filterIndexed{n,_->n!=i}}){Text("Remove shot")}
                HorizontalDivider()
            }
            TextButton(enabled=shots.size<8,onClick={shots=shots+ShotStyle("none",50,120,"concat.dissolve",250)}){Text("+ Add shot")}
            if(error.isNotBlank())Text(error,color=Palette.Danger)
        }
    },confirmButton={TextButton(onClick={
        runCatching{TemplateCodec.decode(TemplateCodec.encode(TemplateRecipe(title,author,description,category,shots)))}
            .onSuccess(onSave).onFailure{error="Enter a title, alias and description; check all values."}
    }){Text("Save style")}},dismissButton={TextButton(onClick=onClose){Text("Cancel")}})
}

private suspend fun applyRecipe(vm:EditorViewModel,recipe:TemplateRecipe):Boolean{
    val session=vm.session?:return false
    val revision=vm.timeline?.revision?:return false
    if(vm.busy!=null){vm.message="Wait for the active operation";return false}
    vm.stop();vm.busy="Applying template"
    return try{
        val result=withContext(Threads.commands){
            val v=session.view()
            require(v.revision==revision){"Project changed. Try the template again."}
            val clips=v.rows.firstOrNull{it.kind==RowKind.MAIN}?.clips.orEmpty().filter{it.kind=="image"||it.kind=="video"}
                .map{TemplateClip(it.id,it.durationUs,JSONObject(it.json).optJSONArray("videoEffects")?:JSONArray(),it.transitionId.isNotEmpty())}
            val batch=TemplatePlanner.commands(recipe,clips)
            if(batch.length()==0)v else session.applyBatch(batch.toString()).also{runCatching{session.save()}}
        }
        vm.applyView(result);vm.message="Applied "+recipe.title+". Undo restores the previous edit.";true
    }catch(e:Exception){vm.message=e.message?:"Could not apply template";false}
    finally{vm.busy=null}
}

@Composable
fun TemplateLaunchEffect(vm:EditorViewModel,then:String?){
    var used by rememberSaveable(vm.path,then){mutableStateOf(false)}
    val hasMain=vm.timeline?.rows?.any{r->r.kind==RowKind.MAIN&&r.clips.any{it.kind=="image"||it.kind=="video"}}==true
    LaunchedEffect(then,vm.timeline?.revision,hasMain){
        if(!used&&hasMain&&then?.startsWith(TemplateCodec.PREFIX)==true&&vm.busy==null){
            used=true
            val recipe=runCatching{TemplateCodec.decode(then.removePrefix(TemplateCodec.PREFIX))}.getOrNull()
            if(recipe!=null)applyRecipe(vm,recipe) else vm.message="Template format is invalid"
        }
    }
}
@Composable
fun TemplateEditorDialog(vm:EditorViewModel,onDismiss:()->Unit){
    val scope=rememberCoroutineScope()
    var applying by remember{mutableStateOf(false)}
    Dialog(onDismissRequest={if(!applying)onDismiss()}){
        Surface(shape=RoundedCornerShape(18.dp),color=bg){
            Column(Modifier.fillMaxWidth().heightIn(max=620.dp)){
                Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
                    Text("Apply to this project",color=Color.White,fontWeight=FontWeight.Bold)
                    Spacer(Modifier.weight(1f));TextButton(enabled=!applying,onClick=onDismiss){Text("Close")}
                }
                if(applying)LinearProgressIndicator(Modifier.fillMaxWidth())
                TemplateHub(Modifier.weight(1f),embedded=true,onUse={recipe->
                    if(!applying){applying=true;scope.launch{val ok=applyRecipe(vm,recipe);applying=false;if(ok)onDismiss()}}
                })
            }
        }
    }
}
