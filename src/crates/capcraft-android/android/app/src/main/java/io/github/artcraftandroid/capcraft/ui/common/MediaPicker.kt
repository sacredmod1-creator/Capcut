package io.github.artcraftandroid.capcraft.ui.common

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.ContextWrapper
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Type
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlinx.coroutines.withContext

/** A dark media workspace, independent of the light home theme. */
private object PickerColor {
    val Surface = Color(0xFF151515)
    val Hairline = Color(0xFF292929)
    val Placeholder = Color(0xFF222326)
    val Accent = Color(0xFF18D4DF)
    val Ink = Color(0xFF071B21)
    val Secondary = Color(0xFFB9B9C0)
    val Disabled = Color(0xFF24484C)
}

/** What a pick may hold. */
enum class MediaKinds { VIDEO, IMAGE, BOTH }

/**
 * An open request for media: what it may hold, one or many, and where the choice goes. With
 * [onCollage], a Collage tab sits beside the first, picking two to nine photos or videos for it.
 */
class MediaRequest(
    val kinds: MediaKinds,
    val multiple: Boolean,
    val onCancel: () -> Unit,
    val onPicked: (List<Uri>) -> Unit,
    val onCollage: ((List<Uri>) -> Unit)? = null,
)

/**
 * The app's own media picker, drawn over everything while a request is open: the phone's videos
 * and photos in a grid, newest first, by album. Without leave to read them it hands over to the
 * system's picker instead.
 */
object MediaPick {
    var request by mutableStateOf<MediaRequest?>(null)

    /** The project open in the editor, whose media the picker marks as already brought in. */
    var project: String? = null

    fun open(
        kinds: MediaKinds,
        multiple: Boolean,
        onCancel: () -> Unit = {},
        onCollage: ((List<Uri>) -> Unit)? = null,
        onPicked: (List<Uri>) -> Unit,
    ) {
        request = MediaRequest(kinds, multiple, onCancel, onPicked, onCollage)
    }
}

/** A video or picture on the phone. */
private class Item(val uri: Uri, val video: Boolean, val durationMs: Long, val bucketId: Long, val bucket: String)

/** An album: its id (null for all of them), name, how many it holds, and its newest item. */
private class Album(val id: Long?, val name: String, val count: Int, val cover: Item)
private class MediaCatalog(val all:List<Item>) {
    val videos=all.filter{it.video}
    val photos=all.filter{!it.video}
    val allBuckets=all.groupBy{it.bucketId}
    val videoBuckets=videos.groupBy{it.bucketId}
    val photoBuckets=photos.groupBy{it.bucketId}
    val byUri=all.associateBy{it.uri}
}

private val thumbs = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
}

/** Ask only for the requested media type(s). The OS photo picker remains an
 * equally valid route without storage access. */
private fun permissions(req: MediaRequest): Array<String> = when {
    Build.VERSION.SDK_INT >= 33 -> buildList {
        if (req.kinds != MediaKinds.IMAGE || req.onCollage != null) add(Manifest.permission.READ_MEDIA_VIDEO)
        if (req.kinds != MediaKinds.VIDEO || req.onCollage != null) add(Manifest.permission.READ_MEDIA_IMAGES)
        if (Build.VERSION.SDK_INT >= 34) add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    }.toTypedArray()
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun permissionState(context: Context, req: MediaRequest): List<Boolean> =
    permissions(req).map { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

private fun canRead(context: Context, req: MediaRequest): Boolean = permissionState(context,req).any { it }

/** One or more requested types are not fully granted. */
private fun limited(context: Context, req: MediaRequest): Boolean =
    Build.VERSION.SDK_INT >= 33 && canRead(context,req) &&
        permissions(req).filter { it != Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED }.any {
            ContextCompat.checkSelfPermission(context,it) != PackageManager.PERMISSION_GRANTED
        }

/** The phone's videos and pictures, newest first. */
private fun loadMedia(context: Context, req: MediaRequest): List<Item> {
    val out = ArrayList<Item>()
    val projection = arrayOf(
        MediaStore.Files.FileColumns._ID,
        MediaStore.Files.FileColumns.MEDIA_TYPE,
        MediaStore.MediaColumns.DURATION,
        MediaStore.MediaColumns.BUCKET_ID,
        MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
    )
    val args = buildList {
        if (req.kinds != MediaKinds.VIDEO || req.onCollage != null) add(MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString())
        if (req.kinds != MediaKinds.IMAGE || req.onCollage != null) add(MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString())
    }.toTypedArray()
    val selection = args.joinToString(" OR ") { "${MediaStore.Files.FileColumns.MEDIA_TYPE}=?" }
    context.contentResolver.query(
        MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL),
        projection,
        selection,
        args,
        "${MediaStore.MediaColumns.DATE_ADDED} DESC, ${MediaStore.Files.FileColumns._ID} DESC",
    )?.use { c ->
        val id = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
        val type = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
        val duration = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION)
        val bucketId = c.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_ID)
        val bucket = c.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
        while (c.moveToNext()) {
            val video = c.getInt(type) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
            val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            out.add(
                Item(
                    ContentUris.withAppendedId(base, c.getLong(id)),
                    video,
                    if (c.isNull(duration)) 0L else c.getLong(duration),
                    c.getLong(bucketId),
                    c.getString(bucket) ?: "",
                ),
            )
        }
    }
    return out
}

/** A length as the reference shows it on a tile: minutes and seconds, a part second counted whole. */
private fun clock(ms: Long): String {
    val s = (ms + 999) / 1000
    return "%02d:%02d".format(s / 60, s % 60)
}

/** Hosts the picker over the app; put once at the root. */
@Composable
fun MediaPickerHost() {
    val req = MediaPick.request ?: return
    val context = LocalContext.current
    var grant by remember(req) { mutableStateOf(permissionState(context,req)) }
    var revision by remember(req) { mutableIntStateOf(0) }
    val allowed=grant.any { it }
    fun refreshPermissions(force: Boolean = false) {
        val next=permissionState(context,req)
        if (grant!=next || force) {
            grant=next
            thumbs.evictAll()
            revision++
        }
    }
    val owner=LocalLifecycleOwner.current
    // The underlying Home is light; restore its previous system-bar appearance
    // when this dark overlay leaves. No global palette or window mode change.
    DisposableEffect(context,req) {
        var ctx:Context?=context
        while(ctx is ContextWrapper && ctx !is Activity)ctx=ctx.baseContext
        val window=(ctx as? Activity)?.window
        val controller=window?.let{WindowCompat.getInsetsController(it,it.decorView)}
        val previousStatus=controller?.isAppearanceLightStatusBars
        val previousNav=controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars=false
        controller?.isAppearanceLightNavigationBars=false
        onDispose {
            if(previousStatus!=null)controller?.isAppearanceLightStatusBars=previousStatus
            if(previousNav!=null)controller?.isAppearanceLightNavigationBars=previousNav
        }
    }
    DisposableEffect(owner,req) {
        val observer=LifecycleEventObserver { _,e ->
            if(e==Lifecycle.Event.ON_RESUME)refreshPermissions(force=limited(context,req))
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    fun finish(uris: List<Uri>) {
        MediaPick.request = null
        if (uris.isEmpty()) req.onCancel() else req.onPicked(uris)
    }
    val many = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { if(it.isNotEmpty()&&MediaPick.request===req)finish(it.distinct().take(50)) }
    val one = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if(it!=null&&MediaPick.request===req)finish(listOf(it)) }
    val systemPicker: () -> Unit = {
        val type = when (req.kinds) {
            MediaKinds.VIDEO -> ActivityResultContracts.PickVisualMedia.VideoOnly
            MediaKinds.IMAGE -> ActivityResultContracts.PickVisualMedia.ImageOnly
            MediaKinds.BOTH -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
        }
        if (req.multiple) many.launch(PickVisualMediaRequest(type)) else one.launch(PickVisualMediaRequest(type))
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refreshPermissions(force=true)
    }
    if (allowed) {
        MediaPickerPage(req,revision,onClose={finish(emptyList())},onDone=::finish,
            onLibrary=systemPicker,onAccess={ask.launch(permissions(req))}){uris->
            MediaPick.request=null
            req.onCollage?.invoke(uris)
        }
    } else {
        BackHandler { finish(emptyList()) }
        Column(Modifier.fillMaxSize().background(PickerColor.Surface).statusBarsPadding().navigationBarsPadding(),
            horizontalAlignment=Alignment.CenterHorizontally) {
            PickerHeader("Device media",false,{finish(emptyList())},systemPicker,systemPicker)
            Spacer(Modifier.weight(1f))
            Glyph(LucideIcons.Image,PickerColor.Secondary,size=42.dp)
            Spacer(Modifier.height(14.dp))
            Text("Choose your media",style=Type.Title.copy(color=Color.White))
            Text("Browse using Android's picker without granting gallery access.",
                style=Type.Small.copy(color=PickerColor.Secondary),modifier=Modifier.padding(horizontal=30.dp,vertical=12.dp))
            PickerAction("Choose from device",true,systemPicker)
            Text("Allow gallery access",style=Type.BodyStrong.copy(color=PickerColor.Accent),
                modifier=Modifier.clickable{ask.launch(permissions(req))}.padding(16.dp))
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun PickerHeader(name:String,expanded:Boolean,close:()->Unit,albums:()->Unit,library:()->Unit) {
    Box(Modifier.fillMaxWidth().height(52.dp)) {
        Box(Modifier.align(Alignment.CenterStart).size(48.dp).clickable(role=Role.Button,onClick=close),contentAlignment=Alignment.Center){
            Glyph(LucideIcons.X,Color.White,size=22.dp,description="Close")
        }
        Row(Modifier.align(Alignment.Center).fillMaxWidth(.48f).clickable(role=Role.Button,onClick=albums).padding(8.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
            Text(name,style=Type.BodyStrong.copy(color=Color.White,fontSize=14.sp),maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f,fill=false))
            Spacer(Modifier.width(4.dp))
            Glyph(if(expanded)LucideIcons.ChevronUp else LucideIcons.ChevronDown,Color.White,size=16.dp,description="Albums")
        }
        Text("Library",style=Type.Small.copy(color=PickerColor.Secondary,fontSize=13.sp),
            modifier=Modifier.align(Alignment.CenterEnd).clickable(role=Role.Button,onClick=library).padding(horizontal=15.dp,vertical=14.dp))
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(PickerColor.Hairline))
}

@Composable
private fun PickerAction(label:String,ready:Boolean,onClick:()->Unit) {
    Box(Modifier.height(38.dp).clip(RoundedCornerShape(6.dp)).background(if(ready)PickerColor.Accent else PickerColor.Disabled)
        .clickable(enabled=ready,role=Role.Button,onClick=onClick).padding(horizontal=18.dp),contentAlignment=Alignment.Center) {
        Text(label,style=Type.BodyStrong.copy(color=if(ready)PickerColor.Ink else PickerColor.Secondary,fontSize=14.sp))
    }
}

/**
 * The picker's page: an album menu and Videos and Photos tabs over a grid of the phone's media,
 * newest first. A tap on a tile's ring chooses it (numbered in the order chosen), and anywhere
 * else on it opens it large; the chosen line up in a tray over Add. A pick of one closes on the
 * first choice.
 */
@Composable
private fun MediaPickerPage(req: MediaRequest, revision:Int, onClose: () -> Unit, onDone: (List<Uri>) -> Unit, onLibrary:()->Unit, onAccess:()->Unit, onCollage: (List<Uri>) -> Unit) {
    val context = LocalContext.current
    val tabs = when (req.kinds) {
        MediaKinds.VIDEO -> listOf("Videos")
        MediaKinds.IMAGE -> listOf("Photos")
        MediaKinds.BOTH -> listOf("Videos", "Photos")
    } + listOfNotNull("Collage".takeIf { req.onCollage != null })
    var tab by remember { mutableIntStateOf(0) }
    var album by remember { mutableStateOf<Long?>(null) }
    var albums by remember { mutableStateOf(false) }
    val partial=limited(context,req)
    val result by produceState<Result<MediaCatalog>?>(null,req,revision) {
        value=null
        value=withContext(Dispatchers.IO){runCatching{MediaCatalog(loadMedia(context,req))}}
    }
    val catalog=result?.getOrNull()
    val all=catalog?.all
    val chosen = remember(req) { mutableStateListOf<Item>() }
    // Membership is based on URI, not ephemeral object identity. Permission
    // reselect invalidates removed items, but keeps surviving selection order.
    LaunchedEffect(catalog) {
        catalog?.let { media ->
            val retained=chosen.mapNotNull{media.byUri[it.uri]}
            chosen.clear();chosen.addAll(retained)
        }
    }
    val imported by produceState(emptySet<String>(),MediaPick.project) {
        value=withContext(Dispatchers.IO){runCatching{MediaPick.project?.let{io.github.artcraftandroid.capcraft.engine.Media.imported(it)}.orEmpty().toSet()}.getOrDefault(emptySet())}
    }
    // a tile opened large, before it is chosen
    var previewing by remember(revision) { mutableStateOf<Item?>(null) }
    BackHandler { if(previewing!=null) previewing=null else if (albums) albums = false else onClose() }
    val videos = tabs[tab] == "Videos"
    // the Collage tab shows photos and videos together, and picks several
    val collage = tabs[tab] == "Collage"
    val multiple = req.multiple || collage
    val albumItems=(if(collage)catalog?.all else if(videos)catalog?.videos else catalog?.photos).orEmpty()
    val buckets=(if(collage)catalog?.allBuckets else if(videos)catalog?.videoBuckets else catalog?.photoBuckets).orEmpty()
    val shown=album?.let{buckets[it].orEmpty()}?:albumItems
    val chosenPositions=remember(chosen.toList()){chosen.mapIndexed{index,item->item.uri to index}.toMap()}
    val validSelection=remember(catalog,chosen.toList()){chosen.mapNotNull{catalog?.byUri?.get(it.uri)}}

    Column(
        Modifier
            .fillMaxSize()
            .background(PickerColor.Surface)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val albumName=album?.let{id->buckets[id]?.firstOrNull()?.bucket}?.ifBlank{"Other"}?:"Recents"
        PickerHeader(albumName,albums,onClose,{albums=!albums},onLibrary)
        Row(Modifier.fillMaxWidth().height(43.dp)) {
            tabs.forEachIndexed { i, t ->
                Box(Modifier.weight(1f).fillMaxSize().clickable {
                    if(tab!=i) {
                        if((tabs[tab]=="Collage")!=(t=="Collage"))chosen.clear()
                        album=null;albums=false;tab=i
                    }
                }, contentAlignment = Alignment.Center) {
                    Text(
                        t,
                        style = Type.Body.copy(
                            color = if (i == tab) PickerColor.Accent else PickerColor.Secondary,
                            fontWeight = if (i == tab) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 15.sp,
                        ),
                    )
                    if (i == tab) Box(Modifier.align(Alignment.BottomCenter).width(26.dp).height(2.dp).background(PickerColor.Accent))
                }
            }
        }
        if (partial) {
            Row(
                Modifier.fillMaxWidth().background(Color(0xFF1C1C1C)).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Some media is not accessible",
                    style = Type.Small.copy(color = PickerColor.Secondary),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "Manage",
                    style = Type.Small.copy(color = PickerColor.Accent, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.clickable { onAccess() }.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when {
                result?.isFailure==true -> Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally) {
                    Text("Could not load media",style=Type.BodyStrong.copy(color=Color.White))
                    Text("Open Library to pick files safely.",style=Type.Small.copy(color=PickerColor.Secondary))
                    Spacer(Modifier.height(12.dp));PickerAction("Open Library",true,onLibrary)
                }
                all == null -> CircularProgressIndicator(color = PickerColor.Accent, modifier = Modifier.align(Alignment.Center).size(28.dp), strokeWidth = 2.dp)
                shown.isEmpty() -> Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally) {
                    Glyph(LucideIcons.Image,PickerColor.Secondary,size=34.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(if(collage)"No media" else if(videos)"No videos" else "No photos",style=Type.BodyStrong.copy(color=Color.White))
                    Text("Choose from Library or another album.",style=Type.Small.copy(color=PickerColor.Secondary),modifier=Modifier.padding(top=5.dp))
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(shown, key = { it.uri.toString() }) { item ->
                        val place = chosenPositions[item.uri] ?: -1
                        Tile(item, place, imported = item.uri.toString() in imported, onOpen = { previewing = item }, onPick = {
                            when {
                                !multiple -> onDone(listOf(item.uri))
                                place >= 0 -> chosen.removeAt(place)
                                chosen.size < (if (collage) 9 else 50) -> chosen.add(item)
                            }
                        })
                    }
                }
            }
            if (albums) {
                AlbumList(albumItems,buckets, album) { id ->
                    album = id
                    albums = false
                }
            }
        }
        if (multiple) {
            Box(Modifier.fillMaxWidth().background(PickerColor.Surface)) {
                Column(Modifier.fillMaxWidth()) {
                    if (validSelection.isNotEmpty()) {
                        LazyRow(
                            Modifier.fillMaxWidth().height(78.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(validSelection, key = { it.uri.toString() }) { item ->
                                Box(Modifier.size(56.dp)) {
                                    Thumb(item, Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)))
                                    if (item.video) {
                                        Text(clock(item.durationMs), style = shadowed(11), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp))
                                    }
                                    Box(
                                        Modifier.align(Alignment.TopEnd).padding(top = 0.dp).size(18.dp).clip(CircleShape).background(Color.White)
                                            .clickable { chosen.removeAll{it.uri==item.uri} },
                                        contentAlignment = Alignment.Center,
                                    ) { Glyph(LucideIcons.Minus, Color.Black, size = 12.dp, description = "Remove") }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if(collage)"${validSelection.size}/9 selected" else "${validSelection.size} selected",style=Type.Small.copy(color=PickerColor.Secondary,fontSize=12.sp))
                        Spacer(Modifier.weight(1f))
                        val ready=if(collage)validSelection.size>=2 else validSelection.isNotEmpty()
                        PickerAction("Add (${validSelection.size})",ready){if(collage)onCollage(validSelection.map{it.uri}) else onDone(validSelection.map{it.uri})}
                    }
                }
            }
        }
    }
    previewing?.let { item ->
        val place = chosenPositions[item.uri] ?: -1
        MediaPreview(
            item, place, multiple,
            onClose = { previewing = null },
            onPick = { if (place >= 0) chosen.removeAt(place) else if (chosen.size < (if(collage)9 else 50)) chosen.add(item) },
            onAdd = {
                previewing = null
                if (!multiple) {
                    onDone(listOf(item.uri))
                } else {
                    if (place < 0 && chosen.size < (if (collage) 9 else 50)) chosen.add(item)
                    val valid=chosen.mapNotNull{catalog?.byUri?.get(it.uri)?.uri}
                    if(!collage && valid.isNotEmpty())onDone(valid) else if(collage&&valid.size>=2)onCollage(valid)
                }
            },
        )
    }
}

private fun shadowed(size: Int) = Type.Small.copy(
    color = Color.White,
    fontSize = size.sp,
    shadow = Shadow(Color(0x99000000), blurRadius = 3f),
)

/**
 * One tile: the picture, its length for a video, and a ring that fills with its number when chosen.
 * The ring chooses it; anywhere else opens it large first, as the reference's picker does.
 */
@Composable
private fun Tile(item: Item, place: Int, imported: Boolean, onOpen: () -> Unit, onPick: () -> Unit) {
    Box(Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = onOpen)) {
        Thumb(item, Modifier.fillMaxSize())
        if (place >= 0) Box(Modifier.fillMaxSize().background(Color(0x2218D4DF)))
        // already in the project, as the reference marks it
        if (imported) {
            Text(
                "Imported",
                style = Type.Small.copy(color = Color.White, fontSize = 10.sp),
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp).clip(RoundedCornerShape(3.dp))
                    .background(Color(0x99000000)).padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
        if (item.video) {
            Text(clock(item.durationMs), style = shadowed(12), modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 4.dp))
        }
        // the ring, with room round it for a thumb
        Box(Modifier.align(Alignment.TopEnd).size(44.dp).semantics { selected=place>=0; contentDescription=if(place>=0)"Deselect media ${place+1}" else "Select media" }.clickable(role=Role.Button,onClick=onPick), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(19.dp).clip(CircleShape)
                    .then(if (place >= 0) Modifier.background(PickerColor.Accent) else Modifier.border(1.5.dp, Color.White, CircleShape)),
                contentAlignment = Alignment.Center,
            ) {
                if (place >= 0) Text("${place + 1}", style = Type.Small.copy(color = PickerColor.Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

/**
 * A picture or video of the phone's, large over the picker: a photo shown whole, a video playing
 * (the media volume is the phone's). The ring at the top chooses it, Add takes what is chosen.
 */
@Composable
private fun MediaPreview(item: Item, place: Int, multiple: Boolean, onClose: () -> Unit, onPick: () -> Unit, onAdd: () -> Unit) {
    val context = LocalContext.current
    androidx.activity.compose.BackHandler(onBack = onClose)
    val picture by produceState<android.graphics.Bitmap?>(null, item.uri) {
        if (!item.video) value=withContext(Dispatchers.IO){runCatching{context.contentResolver.loadThumbnail(item.uri,Size(720,1280),null)}.getOrNull()}
    }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
        if (item.video) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    android.widget.VideoView(ctx).apply {
                        setVideoURI(item.uri)
                        setOnPreparedListener { player -> player.isLooping = true; start() }
                    }
                },
                onRelease = { it.stopPlayback() },
                modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
            )
        } else {
            picture?.let { val image=remember(it){it.asImageBitmap()};Image(image,contentDescription="Media preview",contentScale=ContentScale.Fit,modifier=Modifier.fillMaxSize()) }
        }
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                Glyph(LucideIcons.ChevronLeft, Color.White, size = 26.dp, description = "Back")
            }
            Spacer(Modifier.weight(1f))
            if (multiple) {
                Box(Modifier.size(44.dp).clickable(onClick = onPick), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(24.dp).clip(CircleShape)
                            .then(if (place >= 0) Modifier.background(PickerColor.Accent) else Modifier.border(1.5.dp, Color.White, CircleShape)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (place >= 0) Text("${place + 1}", style = Type.Small.copy(color = PickerColor.Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        }
        Box(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp).clip(RoundedCornerShape(8.dp))
                .background(PickerColor.Accent).clickable(onClick = onAdd).padding(horizontal = 22.dp, vertical = 10.dp),
        ) { Text("Add", style = Type.BodyStrong.copy(color = PickerColor.Ink, fontSize = 14.sp)) }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private val thumbnailIo=Dispatchers.IO.limitedParallelism(3)

/** A thumbnail from the phone's media store, kept in memory once made. */
@Composable
private fun Thumb(item: Item, modifier: Modifier) {
    val context = LocalContext.current
    val key = item.uri.toString()
    val picture by produceState<Bitmap?>(thumbs.get(key), key) {
        if (value == null) {
            value=withContext(thumbnailIo){
                thumbs.get(key)?:suspendCancellableCoroutine<Bitmap?> { continuation ->
                    val signal=CancellationSignal()
                    continuation.invokeOnCancellation{signal.cancel()}
                    val bitmap=runCatching{context.contentResolver.loadThumbnail(item.uri,Size(216,216),signal)}.getOrNull()
                    if(continuation.isActive) {
                        bitmap?.let{thumbs.put(key,it)}
                        continuation.resume(bitmap)
                    }
                }
            }
        }
    }
    Box(modifier.background(PickerColor.Placeholder)) {
        picture?.let { val image=remember(it){it.asImageBitmap()};Image(image,contentDescription=null,contentScale=ContentScale.Crop,modifier=Modifier.fillMaxSize()) }
    }
}

/** The albums of [items], all of them first, as a list over the grid. */
@Composable
private fun AlbumList(items: List<Item>, groups:Map<Long,List<Item>>, current: Long?, onChoose: (Long?) -> Unit) {
    val list = remember(items,groups) {
        buildList {
            items.firstOrNull()?.let { add(Album(null, "Recents", items.size, it)) }
            groups.forEach { (id, group) -> add(Album(id, group.first().bucket.ifEmpty { "Other" }, group.size, group.first())) }
        }
    }
    LazyColumn(Modifier.fillMaxSize().background(PickerColor.Surface)) {
        items(list, key = { it.id ?: -1L }) { a ->
            Row(
                Modifier.fillMaxWidth().clickable { onChoose(a.id) }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Thumb(a.cover, Modifier.size(56.dp).clip(RoundedCornerShape(6.dp)))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.name, style = Type.Body.copy(color = if (a.id == current) PickerColor.Accent else Color.White), maxLines = 1)
                    Text("${a.count}", style = Type.Small.copy(color = PickerColor.Secondary, fontSize = 12.sp))
                }
            }
        }
    }
}
