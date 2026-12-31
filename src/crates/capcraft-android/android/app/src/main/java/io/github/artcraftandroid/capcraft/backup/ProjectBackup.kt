// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.backup

import org.json.JSONArray
import org.json.JSONObject
import java.io.*
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.LinkOption
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Offline editable project archive v1. Android supplies the selected SAF streams
 * around this host-testable core. Never extracts arbitrary ZIP files directly.
 */
object ProjectBackup {
    const val EXTENSION = ".emocut.zip"
    private const val FORMAT = "emocut-editable-project"
    private const val MANIFEST = "backup.json"
    private const val DOCUMENT = "project/concat.json"
    private const val TOKEN = "emocut-project:/"
    const val MAX_ARCHIVE = 2L * 1024 * 1024 * 1024 - 1
    private const val MAX_TOTAL = 2L * 1024 * 1024 * 1024 - 1
    private const val MAX_FILE = 1024L * 1024 * 1024
    private const val MAX_DOCUMENT = 16 * 1024 * 1024
    private const val MAX_MANIFEST = 4 * 1024 * 1024
    private const val MAX_ENTRIES = 4096
    private const val MAX_DEPTH = 32
    private const val BUFFER = 64 * 1024
    private val shaPattern = Regex("[a-f0-9]{64}")
    private val analysisDir = Regex("cache/(masks|stabilize)/([a-f0-9]{16})-(auto|person|object|v1)/(.+)")
    private val pathKeys = setOf("path","uri","url","filename","filepath","file")

    data class Update(val stage: String, val completed: Long, val total: Long)
    private data class Asset(val name: String, val file: File, val size: Long, val modified: Long)
    private data class Record(val name: String, val size: Long, val digest: String)
    private data class MediaPath(val original: String, val relative: String)
    private data class Dependency(val relative: String, val portable: String, val marker: String) {
        fun hasMarker(path:String):Boolean {
            val leaf=path.removePrefix(portable+"/")
            return if(marker==".png") leaf.matches(Regex("[0-9]{9,}\\.png")) else leaf==marker
        }
    }
    private data class ArchiveEntry(val name: String, val size: Long, val compressed: Long, val crc: Long)

    fun safeTitle(name: String): String = name.replace(Regex("[^A-Za-z0-9._ -]"), "_")
        .trim(' ', '.').take(64).ifBlank { "EmoCut-project" } + EXTENSION

    private fun requireSafe(name: String) {
        require(name.isNotEmpty() && name.length <= 512 && !name.startsWith("/") && !name.contains('\\') &&
            name.none { it.code < 32 || it.code == 127 || it == ':' } && name.split('/').size <= 16 &&
            name.split('/').all { it.isNotEmpty() && it != "." && it != ".." && it.length <= 160 }) {
            "Unsafe or unsupported archive path"
        }
    }
    private fun requireProjectEntry(name: String) {
        requireSafe(name)
        require(name.startsWith("project/") && name.length > 8) { "Unknown archive entry" }
    }
    private fun regular(file: File): Boolean = Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS)
    private fun checkLocal(root: File, file: File): String {
        val canonical = file.canonicalFile
        val parent = root.canonicalFile
        require(canonical.path.startsWith(parent.path + File.separator)) { "A project file points outside its folder" }
        val rel = canonical.relativeTo(parent).invariantSeparatorsPath
        requireSafe(rel)
        // Canonicalizing alone would let an internal symlink alias a different file.
        // Check the original path's components as well.
        val original = file.absoluteFile
        val prefix = if (original.path.startsWith(root.absolutePath + File.separator)) root.absoluteFile else parent
        require(original.path.startsWith(prefix.path + File.separator)) { "File reference is not in this project" }
        var at = prefix
        for (part in original.relativeTo(prefix).invariantSeparatorsPath.split('/')) {
            require(part != "." && part != ".." && part.isNotEmpty()) { "Unsafe project path" }
            at = File(at, part)
            require(!Files.isSymbolicLink(at.toPath())) { "Project contains a symbolic link" }
        }
        return rel
    }
    private fun rootProject(root: File, project: File): File {
        require(!Files.isSymbolicLink(project.toPath()) && project.canonicalFile.parentFile == root.canonicalFile) {
            "Backup can only read a project in the local library"
        }
        require(project.isDirectory) { "Project is missing" }
        return project.absoluteFile
    }
    private fun readBounded(file: File, max: Int): ByteArray {
        require(regular(file) && file.length() in 1..max.toLong()) { "Missing or oversized project document" }
        return file.inputStream().use { input ->
            val output = ByteArrayOutputStream()
            copy(input, output, max.toLong(), {}, {})
            output.toByteArray()
        }
    }
    private fun strictObject(raw: ByteArray): JSONObject {
        val text = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
            .decode(java.nio.ByteBuffer.wrap(raw)).toString()
        // JSONObject's Android implementation accepts duplicate keys and
        // non-standard quoting. Scan exact JSON syntax before using it.
        val reader = StrictJson(text)
        reader.value(0)
        reader.space()
        require(reader.at == text.length) { "Trailing data in backup JSON" }
        return JSONObject(text)
    }
    private class StrictJson(val text:String) {
        var at=0
        var nodes=0
        fun space(){while(at<text.length && text[at] in " \t\r\n")at++}
        fun take(c:Char):Boolean { space();return if(at<text.length && text[at]==c){at++;true}else false }
        fun expect(c:Char){require(take(c)){"Malformed backup JSON"}}
        fun string():String {
            expect('"');val out=StringBuilder()
            while(at<text.length) {
                val c=text[at++]
                if(c=='"') {
                    val value=out.toString();var i=0
                    while(i<value.length) {
                        val ch=value[i++]
                        if(Character.isHighSurrogate(ch)) require(i<value.length && Character.isLowSurrogate(value[i++])){"Invalid Unicode in backup"}
                        else require(!Character.isLowSurrogate(ch)){"Invalid Unicode in backup"}
                    }
                    return value
                }
                require(c.code>=32){"Invalid JSON string"}
                if(c!='\\'){out.append(c);continue}
                require(at<text.length)
                when(val e=text[at++]){
                    '"','\\','/'->out.append(e)
                    'b'->out.append('\b');'f'->out.append('\u000c');'n'->out.append('\n');'r'->out.append('\r');'t'->out.append('\t')
                    'u'->{require(at+4<=text.length);out.append(text.substring(at,at+4).toInt(16).toChar());at+=4}
                    else->error("Invalid JSON escape")
                }
            }
            error("Unclosed JSON string")
        }
        fun value(depth:Int){
            require(depth<=MAX_DEPTH && ++nodes<=500000){"Backup JSON exceeds complexity limit"}
            space();require(at<text.length)
            when(text[at]){
                '{'->{
                    at++;val keys=HashSet<String>()
                    if(take('}'))return
                    do{val k=string();require(keys.add(k)){"Duplicate backup JSON key"};expect(':');value(depth+1)}while(take(','))
                    expect('}')
                }
                '['->{at++;if(take(']'))return;do{value(depth+1)}while(take(','));expect(']')}
                '"'->string()
                't','f','n'->{val word=when(text[at]){'t'->"true";'f'->"false";else->"null"};require(text.startsWith(word,at));at+=word.length}
                else->{
                    if(text[at]=='-')at++
                    require(at<text.length)
                    if(text[at]=='0')at++ else{require(text[at] in '1'..'9');while(at<text.length && text[at] in '0'..'9')at++}
                    if(at<text.length && text[at]=='.'){at++;val start=at;while(at<text.length && text[at] in '0'..'9')at++;require(at>start)}
                    if(at<text.length && text[at] in "eE"){at++;if(at<text.length && text[at] in "+-")at++;val start=at;while(at<text.length && text[at] in '0'..'9')at++;require(at>start)}
                }
            }
        }
    }
    private fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).hex()
    private fun ByteArray.hex() = joinToString("") { "%02x".format(it.toInt() and 255) }
    /** Same FNV-1a 64 used by concat-vision for path-keyed analysis directories. */
    internal fun pathHash(path: String): String {
        var h = 0xcbf29ce484222325uL
        for (b in path.toByteArray(StandardCharsets.UTF_8)) h = (h xor (b.toInt() and 255).toULong()) * 0x100000001b3uL
        return h.toString(16).padStart(16, '0')
    }
    private fun copy(input: InputStream, output: OutputStream, limit: Long, cancelled: () -> Unit, tick: (Long) -> Unit): Long {
        val buf = ByteArray(BUFFER)
        var count = 0L
        while (true) {
            cancelled()
            val n = input.read(buf)
            if (n < 0) break
            if (n == 0) continue
            require(n.toLong() <= limit - count) { "Backup exceeds its storage or entry limit" }
            output.write(buf, 0, n)
            count += n
            tick(n.toLong())
        }
        return count
    }

    /** Refuse legacy/future/incomplete docs instead of allowing native migration
     * to drop invalid clips or missing media unnoticed. */
    private fun structure(doc: JSONObject) {
        require(doc.opt("version") is Number && doc.optLong("version", -1) == 1L &&
            doc.get("version").toString() == "1") { "Open and save this project in a compatible EmoCut version first" }
        require(doc.optString("concat").isNotBlank() && doc.optString("name").isNotBlank()) { "Invalid project document" }
        val media = doc.getJSONArray("media")
        val fonts = doc.getJSONArray("fonts")
        val timelines = doc.getJSONArray("timelines")
        require(media.length() <= 2048 && fonts.length() <= 256 && timelines.length() in 1..32) { "Project is too large" }
        val mediaIds = HashSet<String>()
        for(i in 0 until media.length()) {
            val item = media.getJSONObject(i)
            require(item.optString("id").isNotBlank() && mediaIds.add(item.getString("id")) && item.optString("path").isNotBlank() &&
                !item.optBoolean("placeholder", false)) { "Missing media or unfilled media slot" }
        }
        for(i in 0 until fonts.length()) require(fonts.getJSONObject(i).optString("family").isNotBlank() &&
            fonts.getJSONObject(i).optString("path").isNotBlank()) { "Missing font" }
        val ids = HashSet<String>()
        for(i in 0 until timelines.length()) {
            val timeline = timelines.getJSONObject(i)
            require(timeline.optString("id").isNotBlank() && ids.add(timeline.getString("id"))) { "Invalid timeline identity" }
            val tracks = timeline.getJSONArray("tracks")
            val clips = timeline.getJSONArray("clips")
            require(tracks.length() in 1..128 && clips.length() <= 10000) { "Project timeline is too large" }
            val video = timeline.getJSONObject("video")
            require(video.getInt("width") in 1..8192 && video.getInt("height") in 1..8192 &&
                video.getLong("rateNum") > 0 && video.getLong("rateDen") > 0 &&
                video.getDouble("rateNum") / video.getDouble("rateDen") in 1.0..240.0) { "Unsupported project video format" }
            val trackIds = HashSet<String>(); val clipIds = HashSet<String>()
            for(j in 0 until tracks.length()) require(tracks.getJSONObject(j).optString("id").let { it.isNotBlank() && trackIds.add(it) }) { "Invalid track identity" }
            for(j in 0 until clips.length()) {
                val clip = clips.getJSONObject(j)
                val mediaId = clip.getString("mediaId")
                require(clip.optString("id").let { it.isNotBlank() && clipIds.add(it) } &&
                    clip.getString("trackId") in trackIds && (mediaId.isBlank() || mediaId in mediaIds)) { "Invalid clip relationship" }
                val start = clip.getDouble("start"); val length = clip.getDouble("duration")
                require(start.isFinite() && length.isFinite() && start >= 0 && length > 0 && start+length <= 7*86400.0) { "Invalid clip timing" }
                if (clip.optString("kind") in setOf("image","video","audio","sticker")) require(mediaId in mediaIds) { "Media clip has no source" }
            }
        }
        require(doc.getString("activeTimelineId") in ids) { "Active timeline is missing" }
        doc.getJSONObject("video"); doc.getJSONArray("tracks"); doc.getJSONArray("clips")
    }

    /** Walk JSON without dropping unknown fields. Only local file references can
     * become path tokens. User text remains text; custom global LUT dependencies
     * are intentionally refused by this portable format. */
    private fun visit(value: Any, key: String?, depth: Int = 0, rewrite: (String, String?) -> String): Any {
        require(depth <= MAX_DEPTH) { "Document nesting exceeds limit" }
        when(value) {
            is JSONObject -> {
                val keys = value.keys().asSequence().toList()
                require(keys.size <= 30000)
                for(k in keys) {
                    val item = value.get(k)
                    value.put(k, visit(item,k,depth+1,rewrite))
                }
            }
            is JSONArray -> {
                require(value.length() <= 30000)
                for(i in 0 until value.length()) value.put(i,visit(value.get(i),key,depth+1,rewrite))
            }
            is String -> {
                if(key == "id" && value.startsWith("user.")) error("This project uses a custom LUT. Remove the custom LUT from a copy before creating a portable backup.")
                return rewrite(value,key)
            }
        }
        return value
    }
    private fun isPathKey(key: String?) = key != null && (key.lowercase() in pathKeys || key.endsWith("Path") || key.endsWith("Uri") || key.endsWith("Url"))
    private fun suspicious(value: String, key: String?) =
        key !in setOf("text","name","content","description","label","title","family") &&
            (value.startsWith("/") || value.startsWith("file:",true) || value.startsWith("content:",true) ||
                value.startsWith("http:",true) || value.startsWith("https:",true) || Regex("^[A-Za-z]:[\\\\/]").containsMatchIn(value))
    private fun portable(root: File, doc: JSONObject): Map<String,MediaPath> {
        val paths = LinkedHashMap<String,MediaPath>()
        visit(doc,null) { text,key ->
            require(!text.startsWith(TOKEN)) { "Ambiguous portable path in source document" }
            val local = text.startsWith(root.absolutePath + File.separator) || text.startsWith(root.canonicalPath + File.separator)
            if(local || (isPathKey(key) && text.isNotBlank())) {
                require(File(text).isAbsolute) { "Project references a non-local or relative file" }
                val file = File(text)
                val rel = checkLocal(root,file)
                require(regular(file) && file.length() > 0) { "A referenced media, font or generated file is missing" }
                require(!rel.startsWith("cache/masks/") && !rel.startsWith("cache/stabilize/")) { "Unsupported direct analysis-file reference" }
                val token = TOKEN + rel
                require(paths[token]?.original.let { it==null || it==text }) { "Ambiguous duplicate native media paths" }
                paths[token] = MediaPath(text,rel)
                token
            } else {
                require(!suspicious(text,key)) { "Project references an unsupported external resource" }
                text
            }
        }
        return paths
    }
    private fun dependencies(doc: JSONObject, paths: Map<String,MediaPath>): Set<Dependency> {
        val media = doc.getJSONArray("media")
        val byId = (0 until media.length()).associate {
            val m = media.getJSONObject(it); m.getString("id") to m.getString("path")
        }
        val needed = LinkedHashSet<Dependency>()
        val timelines = doc.getJSONArray("timelines")
        for(i in 0 until timelines.length()) {
            val clips = timelines.getJSONObject(i).getJSONArray("clips")
            for(j in 0 until clips.length()) {
                val clip = clips.getJSONObject(j)
                val cutout = clip.optJSONObject("cutout")
                val stabilize = clip.optJSONObject("stabilize")
                if(cutout == null && stabilize == null) continue
                val token = byId[clip.optString("mediaId")] ?: error("Analysis has no source media")
                val mediaPath = paths[token] ?: error("Analysis has no portable source")
                val oldHash = pathHash(mediaPath.original)
                val portableHash = pathHash(token)
                if(cutout != null) {
                    val subject = cutout.optString("subject","auto")
                    require(subject in setOf("auto","person","object")) { "Unsupported cutout subject" }
                    needed.add(Dependency("cache/masks/$oldHash-$subject","cache/masks/$portableHash-$subject",".png"))
                }
                if(stabilize != null) needed.add(Dependency("cache/stabilize/$oldHash-v1","cache/stabilize/$portableHash-v1","motion"))
            }
        }
        return needed
    }

    fun export(
        projectsRoot: File, project: File, destination: File,
        validateNative: (String) -> Unit,
        cancelled: () -> Unit = {}, progress: (Update) -> Unit = {},
    ) {
        val root = rootProject(projectsRoot,project)
        val source = File(root,"concat.json").takeIf(::regular) ?: File(root,"wolfcut.json")
        val raw = readBounded(source,MAX_DOCUMENT)
        val doc = strictObject(raw)
        structure(doc); validateNative(doc.toString())
        val paths = portable(root,doc)
        val dependencies = dependencies(doc,paths)
        val assets = LinkedHashMap<String,Asset>()
        var total = 0L
        fun add(file: File, relative: String) {
            cancelled()
            checkLocal(root,file); require(regular(file)) { "Unsupported project file" }
            val archiveName = "project/$relative"; requireProjectEntry(archiveName)
            require(archiveName != DOCUMENT && archiveName != "project/wolfcut.json")
            val size = file.length()
            require(size in 0..MAX_FILE) { "A project file exceeds the 1 GiB per-file limit" }
            val old = assets[archiveName]
            if(old != null) {
                require(old.file.canonicalFile == file.canonicalFile) { "Duplicate archive path" }
                return
            }
            require(assets.size < MAX_ENTRIES-2 && size <= MAX_TOTAL-total) { "Backup exceeds size or entry limit" }
            assets[archiveName] = Asset(archiveName,file,size,file.lastModified()); total += size
        }
        fun tree(dir: File, relative: String, depth: Int = 0, each: (File,String) -> Unit = ::add) {
            cancelled()
            require(depth <= 14 && !Files.isSymbolicLink(dir.toPath()) && dir.isDirectory) { "Unsupported project directory" }
            checkLocal(root,dir)
            for(file in dir.listFiles()?.sortedBy { it.name } ?: error("Cannot read project folder")) {
                require(!Files.isSymbolicLink(file.toPath())) { "Project contains a symbolic link" }
                val rel = "$relative/${file.name}"; requireSafe(rel)
                // Partial writes cannot be portable. Do not silently omit referenced files.
                if(file.name.contains(".part.") || file.name.endsWith(".tmp")) continue
                if(file.isDirectory) tree(file,rel,depth+1,each) else each(file,rel)
            }
        }
        for(file in root.listFiles()?.sortedBy { it.name } ?: error("Cannot read project")) {
            require(!Files.isSymbolicLink(file.toPath())) { "Project contains a symbolic link" }
            if(file.name in setOf("concat.json","wolfcut.json","imported.txt","cache","trashed-at") ||
                file.name.contains(".part.") || file.name.endsWith(".tmp") || file.name.startsWith(".concat.")) continue
            if(file.isDirectory) tree(file,file.name) else add(file,file.name)
        }
        // All native file references, including processed/reversed/audio/generated media in cache.
        for(p in paths.values) add(File(root,p.relative),p.relative)
        // Path-keyed, non-regeneratable user analysis is carried under a token hash.
        for(dep in dependencies) {
            var marker = false
            tree(File(root,dep.relative),dep.portable) { file,rel ->
                if(dep.hasMarker(rel)) marker = true
                add(file,rel)
            }
            require(marker) { "Finish the project's cutout/stabilization analysis before creating a backup" }
        }
        val document = doc.toString().toByteArray(StandardCharsets.UTF_8)
        require(document.size <= MAX_DOCUMENT && document.size.toLong() <= MAX_TOTAL-total)
        total += document.size
        require(destination.parentFile?.usableSpace?.let{it>=total+1024*1024}==true){"Not enough storage to pack the backup"}
        val records = ArrayList<Record>(); var done = 0L
        require(!destination.exists()) { "Temporary backup already exists" }
        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(destination))).use { zip ->
                zip.setLevel(1)
                fun record(name:String, bytes:ByteArray) {
                    cancelled(); zip.putNextEntry(ZipEntry(name));zip.write(bytes);zip.closeEntry()
                    records.add(Record(name,bytes.size.toLong(),sha(bytes))); done+=bytes.size
                    progress(Update("Packing project",done,total))
                }
                record(DOCUMENT,document)
                for(asset in assets.values) {
                    cancelled()
                    require(asset.file.length()==asset.size && asset.file.lastModified()==asset.modified) { "Project changed while backup was being created" }
                    zip.putNextEntry(ZipEntry(asset.name))
                    val digest=MessageDigest.getInstance("SHA-256")
                    val copied=asset.file.inputStream().use { input ->
                        val checked=object:OutputStream(){
                            override fun write(b:Int){zip.write(b);digest.update(b.toByte())}
                            override fun write(b:ByteArray,off:Int,len:Int){zip.write(b,off,len);digest.update(b,off,len)}
                        }
                        copy(input,checked,asset.size,cancelled){n->done+=n;progress(Update("Packing project",done,total))}
                    }
                    zip.closeEntry()
                    require(copied==asset.size && asset.file.length()==asset.size && asset.file.lastModified()==asset.modified) { "Project changed while packing media" }
                    records.add(Record(asset.name,asset.size,digest.digest().hex()))
                    require(destination.length() <= MAX_ARCHIVE) { "Backup exceeds 2 GiB" }
                }
                require(readBounded(source,MAX_DOCUMENT).contentEquals(raw) &&
                    assets.values.all{it.file.length()==it.size && it.file.lastModified()==it.modified}) { "Project changed during backup; try again" }
                val manifest=JSONObject().put("format",FORMAT).put("schema",1).put("entries",JSONArray().apply{
                    records.forEach{put(JSONObject().put("path",it.name).put("size",it.size).put("sha256",it.digest))}
                }).toString().toByteArray(StandardCharsets.UTF_8)
                require(manifest.size <= MAX_MANIFEST && manifest.size.toLong() <= MAX_TOTAL-total) { "Backup exceeds expanded size limit" }
                cancelled();zip.putNextEntry(ZipEntry(MANIFEST));zip.write(manifest);zip.closeEntry()
            }
            require(destination.length() in 1..MAX_ARCHIVE) { "Backup exceeds 2 GiB" }
            cancelled()
        } catch(t:Throwable) { destination.delete();throw t }
    }

    /** ZIP central directory preflight: reject symlink entries (including ones
     * Java's ZipEntry API hides), encryption, multi-disk and ZIP64, oversized
     * names/entries, duplicate or ambiguous paths before writing any file. */
    private fun central(file: File): Map<String,ArchiveEntry> = RandomAccessFile(file,"r").use { r ->
        require(regular(file) && r.length() in 22..MAX_ARCHIVE) { "Invalid or oversized backup" }
        fun word():Int = r.readUnsignedByte() or (r.readUnsignedByte() shl 8)
        fun dword():Long = word().toLong() or (word().toLong() shl 16)
        val tail = minOf(r.length(),65557L).toInt()
        val data=ByteArray(tail);r.seek(r.length()-tail);r.readFully(data)
        fun at16(i:Int)= (data[i].toInt() and 255) or ((data[i+1].toInt() and 255) shl 8)
        var end = -1
        for(i in tail-22 downTo 0) if(data[i]==0x50.toByte() && data[i+1]==0x4b.toByte() && data[i+2]==5.toByte() && data[i+3]==6.toByte() && i+22+at16(i+20)==tail){end=i;break}
        require(end>=0){"Backup ZIP has no complete directory"}
        val endOffset=r.length()-tail+end;r.seek(endOffset+4)
        val disk=word();val startDisk=word();val countDisk=word();val count=word();val bytes=dword();val offset=dword();word()
        require(disk==0 && startDisk==0 && count==countDisk && count in 2..MAX_ENTRIES &&
            offset+bytes==endOffset){"Multi-disk, ZIP64 or malformed backup is not supported"}
        r.seek(offset);val result=LinkedHashMap<String,ArchiveEntry>();var sum=0L
        repeat(count){
            require(r.filePointer+46<=endOffset && dword()==0x02014b50L){"Invalid archive directory"}
            word();val needed=word();val flags=word();val method=word()
            word();word();val crc=dword();val compressed=dword();val size=dword()
            val n=word();val extra=word();val comment=word();val diskNumber=word();word();val attrs=dword();val localOffset=dword()
            val mode=((attrs ushr 16).toInt() and 0xf000)
            require(diskNumber==0 && needed<=20 && flags and (1 or 64 or 8192)==0 && method in setOf(0,8) &&
                mode !in setOf(0xa000,0x4000,0x1000,0x2000,0x6000,0xc000) && attrs and 0x10L == 0L && localOffset<offset &&
                n in 1..1024 && r.filePointer+n+extra+comment<=endOffset && size<=MAX_FILE &&
                compressed<=r.length()){"Unsupported, encrypted, linked or oversized archive entry"}
            val nameBytes=ByteArray(n);r.readFully(nameBytes)
            val name=String(nameBytes,StandardCharsets.UTF_8)
            require(name.toByteArray(StandardCharsets.UTF_8).contentEquals(nameBytes)){"Invalid archive filename encoding"}
            requireSafe(name);if(name!=MANIFEST)requireProjectEntry(name)
            require(!result.containsKey(name) && size<=MAX_TOTAL-sum){"Duplicate or oversized archive"}
            sum+=size;result[name]=ArchiveEntry(name,size,compressed,crc)
            r.seek(r.filePointer+extra+comment)
        }
        require(r.filePointer==endOffset && result.containsKey(MANIFEST) && result.containsKey(DOCUMENT)){"Backup is incomplete"}
        result
    }

    fun restore(
        projectsRoot: File, archive: File,
        validateNative: (String) -> Unit,
        cancelled: () -> Unit = {}, progress: (Update) -> Unit = {},
    ): File {
        cancelled()
        val directory=central(archive)
        require(projectsRoot.isDirectory && !Files.isSymbolicLink(projectsRoot.toPath())){"Projects folder unavailable"}
        val parent=projectsRoot.canonicalFile.parentFile ?: error("Project storage unavailable")
        val target=File(projectsRoot.canonicalFile,"p${System.currentTimeMillis()}-${UUID.randomUUID()}")
        require(!target.exists())
        val stage=Files.createTempDirectory(parent.toPath(),".emocut-restore-").toFile()
        var committed=false
        try {
            ZipFile(archive).use { zip ->
                val listed=zip.entries().asSequence().toList()
                require(listed.size==directory.size && listed.all { e ->
                    val p=directory[e.name];p!=null && !e.isDirectory && e.size==p.size && e.compressedSize==p.compressed && e.crc==p.crc
                }){"ZIP directory does not match inspected entries"}
                fun read(name:String,limit:Int):ByteArray {
                    val entry=zip.getEntry(name) ?: error("Missing backup entry")
                    require(entry.size in 1..limit.toLong())
                    return ByteArrayOutputStream().also{out->zip.getInputStream(entry).use{input->
                        require(copy(input,out,limit.toLong(),cancelled,{})==entry.size)
                    }}.toByteArray()
                }
                val manifest=strictObject(read(MANIFEST,MAX_MANIFEST))
                require(manifest.keys().asSequence().toSet()==setOf("format","schema","entries") &&
                    manifest.getString("format")==FORMAT && manifest.get("schema").toString()=="1"){"Unsupported backup format"}
                val entries=manifest.getJSONArray("entries")
                require(entries.length()==directory.size-1)
                val records=LinkedHashMap<String,Record>(); var total=0L
                for(i in 0 until entries.length()){
                    val e=entries.getJSONObject(i)
                    require(e.keys().asSequence().toSet()==setOf("path","size","sha256"))
                    val name=e.getString("path"); requireProjectEntry(name)
                    val number=e.get("size");require(number is Int || number is Long){"Invalid backup file size"}
                    val size=(number as Number).toLong(); val digest=e.getString("sha256")
                    require(directory[name]?.size==size && size>=0 && digest.matches(shaPattern) && size<=MAX_TOTAL-total && !records.containsKey(name)){"Invalid backup inventory"}
                    total+=size;records[name]=Record(name,size,digest)
                }
                require(records.keys==directory.keys.filter{it!=MANIFEST}.toSet())
                require(stage.usableSpace>=total+1024*1024){"Not enough storage to restore the backup"}
                val raw=read(DOCUMENT,MAX_DOCUMENT)
                require(sha(raw)==records[DOCUMENT]?.digest){"Backup document checksum failed"}
                val doc=strictObject(raw);structure(doc)
                val paths=LinkedHashMap<String,MediaPath>()
                val hashes=LinkedHashMap<String,String>()
                visit(doc,null){text,key->
                    if(text.startsWith(TOKEN)){
                        val rel=text.removePrefix(TOKEN);requireSafe(rel)
                        require(!rel.startsWith("cache/masks/")&&!rel.startsWith("cache/stabilize/") &&
                            records["project/$rel"]?.size?.let{it>0}==true){"Backup references a missing file"}
                        val new=File(target,rel).absolutePath
                        paths[text]=MediaPath(text,rel)
                        hashes[pathHash(text)]=pathHash(new)
                        text // rewrite only after inventory/dependency validation
                    }else{
                        require(!(isPathKey(key)&&text.isNotBlank()) && !suspicious(text,key)){"Backup contains an external file reference"}
                        text
                    }
                }
                val dependencies=dependencies(doc,paths)
                for(dep in dependencies) require(records.keys.any{it.startsWith("project/"+dep.portable+"/")&&dep.hasMarker(it.removePrefix("project/"))}){"Backup is missing required cutout/stabilization analysis"}
                val allowedAnalysis=dependencies.map{it.portable}.toSet()
                fun destination(name:String):String {
                    val rel=name.removePrefix("project/")
                    require(rel !in setOf("concat.json","wolfcut.json","imported.txt","trashed-at")){"Unsupported backup file"}
                    if(rel.startsWith("cache/masks/")||rel.startsWith("cache/stabilize/")){
                        val m=analysisDir.matchEntire(rel)?:error("Malformed analysis path")
                        val folder="cache/${m.groupValues[1]}/${m.groupValues[2]}-${m.groupValues[3]}"
                        require(folder in allowedAnalysis){"Unexpected analysis directory"}
                        val hash=hashes[m.groupValues[2]]?:error("Unmapped analysis source")
                        return "cache/${m.groupValues[1]}/$hash-${m.groupValues[3]}/${m.groupValues[4]}"
                    }
                    return rel
                }
                val seen=HashSet<String>(); var done=raw.size.toLong()
                for(record in records.values){
                    cancelled()
                    if(record.name==DOCUMENT)continue
                    val rel=destination(record.name);requireSafe(rel);require(seen.add(rel)){"Duplicate restored file"}
                    val out=File(stage,rel)
                    require(out.canonicalPath.startsWith(stage.canonicalPath+File.separator)){"Unsafe restore path"}
                    require(out.parentFile?.let{it.mkdirs()||it.isDirectory}==true && !out.exists()){"Restore path collision"}
                    val digest=MessageDigest.getInstance("SHA-256")
                    val count=zip.getInputStream(zip.getEntry(record.name)).use{input->
                        FileOutputStream(out).use{fileOut->
                            val checked=object:OutputStream(){
                                override fun write(b:Int){fileOut.write(b);digest.update(b.toByte())}
                                override fun write(b:ByteArray,off:Int,len:Int){fileOut.write(b,off,len);digest.update(b,off,len)}
                            }
                            copy(input,checked,record.size,cancelled){n->done+=n;progress(Update("Restoring project",done,total))}
                        }
                    }
                    require(count==record.size && digest.digest().hex()==record.digest){"Backup file checksum failed"}
                }
                visit(doc,null){text,_->if(text.startsWith(TOKEN))File(target,text.removePrefix(TOKEN)).absolutePath else text}
                doc.put("name",doc.getString("name")+" (restored)")
                structure(doc);validateNative(doc.toString())
                File(stage,"concat.json").writeText(doc.toString(),StandardCharsets.UTF_8)
                cancelled()
                // Same private filesystem, unique new identity, no existing project touched.
                require(!target.exists())
                Files.move(stage.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE)
                committed=true
            }
            return target
        } finally {
            if(!committed) stage.deleteRecursively()
        }
    }

    fun copyArchive(input:InputStream, output:OutputStream, cancelled:()->Unit={}, progress:(Update)->Unit={}):Long {
        var done=0L
        return copy(input,output,MAX_ARCHIVE,cancelled){n->done+=n;progress(Update("Copying backup",done,0))}
    }
}
