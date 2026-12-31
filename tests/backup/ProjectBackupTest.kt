// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.backup

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

private fun digest(b:ByteArray)=MessageDigest.getInstance("SHA-256").digest(b).joinToString(""){"%02x".format(it.toInt() and 255)}
private fun file(root:File,name:String,body:String):File=File(root,name).also{it.parentFile.mkdirs();it.writeText(body)}
private fun inventory(root:File)=root.walkTopDown().filter{it.isFile}.associate{it.relativeTo(root).invariantSeparatorsPath to digest(it.readBytes())}
private fun zipEntries(archive:File)=ZipFile(archive).use{zip->zip.entries().asSequence().associate{it.name to zip.getInputStream(it).use{input->input.readBytes()}}.toMutableMap()}
private fun writeZip(archive:File,entries:Map<String,ByteArray>)=ZipOutputStream(archive.outputStream()).use{out->entries.forEach{(n,b)->out.putNextEntry(ZipEntry(n));out.write(b);out.closeEntry()}}
private fun rehash(entries:MutableMap<String,ByteArray>,name:String){
    val manifest=JSONObject(entries.getValue("backup.json").decodeToString());val rows=manifest.getJSONArray("entries")
    for(i in 0 until rows.length())if(rows.getJSONObject(i).getString("path")==name){
        rows.getJSONObject(i).put("size",entries.getValue(name).size).put("sha256",digest(entries.getValue(name)))
    }
    entries["backup.json"]=manifest.toString().encodeToByteArray()
}
private fun fixture(project:File):JSONObject{
    val picture=file(project,"media/portrait.png","exact source picture bytes");val audio=file(project,"media/music.wav","exact audio")
    val enhanced=file(project,"cache/enhance-1.mp4","processed bytes")
    val font=file(project,"media/custom.ttf","font bytes");val bg=file(project,"media/background.jpg","background bytes")
    file(project,"cover.jpg","cover");file(project,"cover-time.txt","-1");file(project,"photo.txt","photo")
    file(project,"imported.txt","content://private-uri")
    file(project,"cache/scrub/not-needed.jpg","preview")
    file(project,"cache/masks/${ProjectBackup.pathHash(picture.path)}-person/000000000.png","mask")
    file(project,"cache/masks/${ProjectBackup.pathHash(picture.path)}-person/strokes/brush.png","stroke")
    file(project,"cache/stabilize/${ProjectBackup.pathHash(picture.path)}-v1/motion","movement")
    fun obj(vararg values:Pair<String,Any>)=JSONObject().apply{values.forEach{put(it.first,it.second)}}
    val video=obj("width" to 1080,"height" to 1920,"rateNum" to 30,"rateDen" to 1)
    val media=JSONArray().put(obj("id" to "m1","path" to picture.path,"kind" to "image"))
        .put(obj("id" to "m2","path" to audio.path,"kind" to "audio"))
        .put(obj("id" to "m3","path" to enhanced.path,"kind" to "video"))
    val tracks=JSONArray().put(obj("id" to "t1")).put(obj("id" to "t2"))
    val clips=JSONArray().put(obj("id" to "c1","trackId" to "t1","mediaId" to "m1","kind" to "image","start" to 0.0,"duration" to 2.5,
        "cutout" to obj("mode" to "custom","subject" to "person"),"stabilize" to obj("smoothness" to 0.5),
        "videoEffects" to JSONArray().put(obj("id" to "capcraft.pulse-ring","params" to obj("amount" to 40))),
        "transitionIn" to obj("id" to "concat.dissolve","duration" to .2)))
        .put(obj("id" to "c2","trackId" to "t2","mediaId" to "m2","kind" to "audio","start" to .2,"duration" to 2.3))
        .put(obj("id" to "c3","trackId" to "t1","mediaId" to "m3","kind" to "video","start" to 2.5,"duration" to 1.2))
    val timeline=obj("id" to "TL1","name" to "Main","tracks" to tracks,"clips" to clips,"video" to video,
        "capcraftBackground" to obj("kind" to "image","path" to bg.path),"extraTest" to obj("keep" to true))
    val second=obj("id" to "TL2","tracks" to tracks,"clips" to JSONArray(),"video" to video)
    return obj("concat" to "0.1.0","version" to 1,"name" to "Example edit","video" to video,"media" to media,
        "fonts" to JSONArray().put(obj("family" to "Example family","path" to font.path)),"tracks" to tracks,"clips" to clips,
        "timelines" to JSONArray().put(timeline).put(second),"activeTimelineId" to "TL1",
        "customTitle" to "https://an-example-as-text") // accepted only if explicitly textual, avoid external path-like extras
        .also{it.remove("customTitle");it.put("description","https://example.invalid/ caption text")}
}
fun main(){
    val tmp=Files.createTempDirectory("backup-roundtrip-").toFile()
    var passed=0
    fun checkPass(name:String,body:()->Unit){body();passed++;println("PASS $name")}
    fun reject(name:String,body:()->Unit){checkPass(name){check(runCatching(body).isFailure){name}}}
    try{
        val library=File(tmp,"projects").apply{mkdirs()};val source=File(library,"pOriginal").apply{mkdirs()}
        val doc=fixture(source);val originalDoc=file(source,"concat.json",doc.toString())
        file(File(library,"pOther").apply{mkdirs()},"unrelated.txt","leave existing draft alone")
        val before=inventory(source);val otherBefore=inventory(File(library,"pOther"))
        val archive=File(tmp,"good.zip")
        var validations=0
        val nativeCheck:(String)->Unit={ text->val o=JSONObject(text);check(o.getJSONArray("timelines").length()==2);validations++ }
        ProjectBackup.export(library,source,archive,nativeCheck)
        val entries=zipEntries(archive);val portable=JSONObject(entries.getValue("project/concat.json").decodeToString())
        checkPass("source bytes and unrelated draft unchanged"){check(inventory(source)==before);check(inventory(File(library,"pOther"))==otherBefore)}
        checkPass("portable JSON and all essential media/fonts/generated files"){
            check(!portable.toString().contains(source.path));check(portable.getJSONArray("media").getJSONObject(0).getString("path")=="emocut-project:/media/portrait.png")
            for(n in listOf("project/media/portrait.png","project/media/music.wav","project/media/custom.ttf","project/cache/enhance-1.mp4","project/cover.jpg","project/cover-time.txt","project/photo.txt"))check(entries.containsKey(n))
            check(entries.keys.none{it.contains("imported.txt")||it.contains("cache/scrub")})
        }
        val restored=ProjectBackup.restore(library,archive,nativeCheck)
        checkPass("actual restore gives unique fresh identity and editable native relationships"){
            check(restored.parentFile==library && restored!=source)
            val restoredDoc=JSONObject(File(restored,"concat.json").readText())
            check(restoredDoc.getString("name").endsWith("(restored)"));check(restoredDoc.getJSONArray("timelines").length()==2)
            check(restoredDoc.getString("activeTimelineId")=="TL1")
            val m=restoredDoc.getJSONArray("media").getJSONObject(0)
            check(m.getString("id")=="m1");check(m.getString("path")==File(restored,"media/portrait.png").path)
            check(restoredDoc.getJSONArray("clips").getJSONObject(0).getJSONArray("videoEffects").getJSONObject(0).getString("id")=="capcraft.pulse-ring")
            check(restoredDoc.getJSONArray("timelines").getJSONObject(0).getJSONObject("capcraftBackground").getString("path")==File(restored,"media/background.jpg").path)
            check(restoredDoc.getJSONArray("fonts").getJSONObject(0).getString("path")==File(restored,"media/custom.ttf").path)
            check(File(restored,"cache/enhance-1.mp4").readText()=="processed bytes")
            check(File(restored,"cover.jpg").readText()=="cover")
        }
        checkPass("native FNV path-dependent masks, strokes and stabilization remapped"){
            val hash=ProjectBackup.pathHash(File(restored,"media/portrait.png").path)
            check(File(restored,"cache/masks/$hash-person/000000000.png").readText()=="mask")
            check(File(restored,"cache/masks/$hash-person/strokes/brush.png").readText()=="stroke")
            check(File(restored,"cache/stabilize/$hash-v1/motion").readText()=="movement")
        }
        checkPass("restoring twice does not overwrite either draft"){
            val again=ProjectBackup.restore(library,archive,nativeCheck)
            check(again!=restored && again!=source);check(inventory(source)==before);check(validations==3)
        }
        fun restoreCount()=library.listFiles()!!.size
        fun noLeaks(){check(tmp.listFiles()!!.none{it.name.startsWith(".emocut-restore-")})}
        fun corrupt(name:String,mutate:(MutableMap<String,ByteArray>)->Unit){
            val f=File(tmp,"$name.zip");val m=zipEntries(archive);mutate(m);writeZip(f,m)
            val count=restoreCount();reject(name){ProjectBackup.restore(library,f,nativeCheck)};check(restoreCount()==count);noLeaks()
        }
        corrupt("reject path traversal"){it["project/../../escape"]=byteArrayOf(1)}
        corrupt("reject Windows absolute entry"){it["C:/escape"]=byteArrayOf(1)}
        corrupt("reject checksum mismatch"){it.getValue("project/media/music.wav")[0] = 99}
        corrupt("reject missing entry"){it.remove("project/media/music.wav")}
        corrupt("reject external local reference with valid manifest checksum"){
            val key="project/concat.json";val o=JSONObject(it.getValue(key).decodeToString());o.getJSONArray("media").getJSONObject(0).put("path","/etc/passwd")
            it[key]=o.toString().encodeToByteArray();rehash(it,key)
        }
        corrupt("reject unsupported future document version"){
            val key="project/concat.json";val o=JSONObject(it.getValue(key).decodeToString());o.put("version",999)
            it[key]=o.toString().encodeToByteArray();rehash(it,key)
        }
        corrupt("reject duplicate JSON key even with correct checksum"){
            val key="project/concat.json";it[key]=it.getValue(key).decodeToString().replaceFirst("{","{\"version\":1,").encodeToByteArray();rehash(it,key)
        }
        corrupt("reject missing path-keyed analysis"){
            val name=it.keys.first{n->n.contains("/cache/masks/")&&n.endsWith("000000000.png")}
            it.remove(name);val m=JSONObject(it.getValue("backup.json").decodeToString());val old=m.getJSONArray("entries")
            m.put("entries",JSONArray().apply{for(i in 0 until old.length())if(old.getJSONObject(i).getString("path")!=name)put(old.getJSONObject(i))})
            it["backup.json"]=m.toString().encodeToByteArray()
        }
        fun cenPatch(name:String,patch:(ByteArray,Int)->Unit){
            val b=archive.readBytes();val i=(0..b.size-4).first{b[it]==0x50.toByte()&&b[it+1]==0x4b.toByte()&&b[it+2]==1.toByte()&&b[it+3]==2.toByte()}
            patch(b,i);val f=File(tmp,"$name.zip");f.writeBytes(b)
            val count=restoreCount();reject(name){ProjectBackup.restore(library,f,nativeCheck)};check(restoreCount()==count);noLeaks()
        }
        cenPatch("reject Unix symlink external attributes"){b,i->b[i+38]=0;b[i+39]=0;b[i+40]=0;b[i+41]=0xa0.toByte();b[i+5]=3}
        cenPatch("reject encrypted entry"){b,i->b[i+8]=(b[i+8].toInt() or 1).toByte()}
        cenPatch("reject oversized entry before extraction"){b,i->b[i+24]=0;b[i+25]=0;b[i+26]=0;b[i+27]=0x70}
        cenPatch("reject multi-disk archive"){b,i->b[i+34]=1}
        checkPass("cancellation cleans export temp"){
            val f=File(tmp,"cancel.zip");var calls=0
            check(runCatching{ProjectBackup.export(library,source,f,nativeCheck,{if(++calls>20)error("Cancel")})}.isFailure)
            check(!f.exists())
        }
        checkPass("cancellation cleans restore staging without new project"){
            val count=restoreCount();var calls=0
            check(runCatching{ProjectBackup.restore(library,archive,nativeCheck,{if(++calls>8)error("Cancel")})}.isFailure)
            check(restoreCount()==count);noLeaks()
        }
        val image=File(source,"media/portrait.png");val pictureBytes=image.readBytes()
        image.delete()
        reject("missing media fails backup without partial ZIP"){ProjectBackup.export(library,source,File(tmp,"missing.zip"),nativeCheck)}
        check(!File(tmp,"missing.zip").exists());image.writeBytes(pictureBytes)
        val badDoc=JSONObject(originalDoc.readText())
        badDoc.getJSONArray("timelines").getJSONObject(0).getJSONArray("clips").getJSONObject(0).getJSONArray("videoEffects").getJSONObject(0).put("id","user.custom-lut")
        originalDoc.writeText(badDoc.toString());reject("custom global LUT refusal"){ProjectBackup.export(library,source,File(tmp,"lut.zip"),nativeCheck)}
        originalDoc.writeText(doc.toString())
        val link=File(source,"media/symlink")
        Files.createSymbolicLink(link.toPath(),image.toPath())
        reject("source symlink refuses backup"){ProjectBackup.export(library,source,File(tmp,"link.zip"),nativeCheck)}
        link.delete()
        checkPass("source write during backup aborts and removes ZIP"){
            val out=File(tmp,"stale.zip");var changed=false
            check(runCatching{ProjectBackup.export(library,source,out,nativeCheck,{},{
                if(!changed){changed=true;originalDoc.appendText(" ")}
            })}.isFailure);check(!out.exists());originalDoc.writeText(doc.toString())
        }
        val sparse=File(tmp,"oversized.zip")
        RandomAccessFile(sparse,"rw").use{it.setLength(ProjectBackup.MAX_ARCHIVE+1)}
        reject("2 GiB archive cap"){ProjectBackup.restore(library,sparse,nativeCheck)}
        sparse.delete()
        checkPass("all failed restores leave no staging directories"){noLeaks();check(inventory(File(library,"pOther"))==otherBefore)}
        println("$passed backup regression groups passed")
    } finally { tmp.deleteRecursively() }
}
