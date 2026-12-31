// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Type
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import io.github.artcraftandroid.capcraft.ui.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Original, pre-rendered catalogue covers. Atlas pages (not the whole library) are
 * decoded off-main and evicted from a bounded process cache. Each tile is cropped
 * once, no per-scroll GPU preview or network access for built-ins.
 */
private object CoverAtlas {
    private const val DIR = "effect_covers/"
    private var index: JSONObject? = null
    private val pages = object : LruCache<String, Bitmap>(12 shl 20) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    private val tiles = object : LruCache<String, Bitmap>(6 shl 20) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    @Synchronized fun bitmap(context: Context, id: String): Bitmap? {
        tiles.get(id)?.let { return it }
        val catalogue = index ?: runCatching {
            context.assets.open(DIR + "index.json").bufferedReader().use {
                JSONObject(it.readText()).getJSONObject("cards")
            }
        }.getOrDefault(JSONObject()).also { index = it }
        val item = catalogue.optJSONObject(id) ?: return null
        return runCatching {
            val pageName = item.getString("page")
            require(pageName.matches(Regex("atlas_[0-9]{2,3}\\.webp")))
            val page = pages.get(pageName) ?: context.assets.open(DIR + pageName).use {
                BitmapFactory.decodeStream(it) ?: error("Unreadable cover atlas")
            }.also { pages.put(pageName, it) }
            val x = item.getInt("x")
            val y = item.getInt("y")
            val n = item.getInt("size")
            require(n in 64..256 && x >= 0 && y >= 0 && x <= page.width - n && y <= page.height - n)
            Bitmap.createBitmap(page, x, y, n, n).also { tiles.put(id, it) }
        }.getOrNull()
    }
}

private data class CoverResult(val loaded: Boolean, val bitmap: Bitmap?)

/** The fallback remains available for imported user LUTs or missing assets. */
@Composable
internal fun EffectCover(id: String, modifier: Modifier = Modifier.fillMaxSize(), fallback: @Composable () -> Unit = {}) {
    val context = LocalContext.current.applicationContext
    val result by produceState(CoverResult(false, null), id) {
        value = CoverResult(false, null)
        value = CoverResult(true, withContext(Dispatchers.IO) { CoverAtlas.bitmap(context, id) })
    }
    Box(modifier.background(Palette.Card)) {
        val bitmap = result.bitmap
        if (bitmap != null) {
            val image = remember(bitmap) { bitmap.asImageBitmap() }
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else if (result.loaded) fallback()
    }
}

/** Separate, opt-in offline playback of one real shader sequence. The grid
 * never decodes motion pages, and no timeline/native frame gets rendered. */
private object MotionAtlas {
    private const val DIR = "effect_motion/"
    data class Entry(val page: String, val y: Int, val size: Int, val frames: Int, val delayMs: Int)
    private var index: JSONObject? = null
    private val pages = object : LruCache<String, Bitmap>(3 shl 20) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    @Synchronized fun entry(context: Context, id: String): Entry? {
        val catalogue = index ?: runCatching {
            context.assets.open(DIR+"index.json").bufferedReader().use {
                JSONObject(it.readText()).getJSONObject("cards")
            }
        }.getOrDefault(JSONObject()).also { index = it }
        val item = catalogue.optJSONObject(id) ?: return null
        return runCatching {
            val page=item.getString("page")
            val size=item.getInt("size")
            val frames=item.getInt("frames")
            val y=item.getInt("y")
            val delay=item.getInt("delay_ms")
            require(page.matches(Regex("motion_[0-9]{3}\\.webp")))
            require(size in 48..96 && frames in 4..12 && delay in 80..250 && y in 0..1152)
            Entry(page,y,size,frames,delay)
        }.getOrNull()
    }
    @Synchronized fun load(context: Context, item: Entry): List<Bitmap> {
        return runCatching {
            val page=pages.get(item.page) ?: context.assets.open(DIR+item.page).use {
                BitmapFactory.decodeStream(it) ?: error("Unreadable motion atlas")
            }.also { pages.put(item.page,it) }
            require(page.width==item.size*item.frames && item.y<=page.height-item.size)
            List(item.frames){i->Bitmap.createBitmap(page,i*item.size,item.y,item.size,item.size)}
        }.getOrDefault(emptyList())
    }
}

/** Small separate action, not the normal tap-to-apply. Static/imported
 * packages have no play action. Only the modal owns a clock and bitmaps. */
@Composable
internal fun MotionPreviewBadge(id: String, name: String, modifier: Modifier = Modifier, onOpen: () -> Unit = {}) {
    val context=LocalContext.current.applicationContext
    val item by produceState<MotionAtlas.Entry?>(null,id) {
        value=null
        value=withContext(Dispatchers.IO){MotionAtlas.entry(context,id)}
    }
    var open by remember(id){mutableStateOf(false)}
    val data=item?:return
    Box(modifier.size(30.dp).clip(CircleShape).background(Color(0xBB14111E))
        .clickable(role=Role.Button){onOpen();open=true},contentAlignment=Alignment.Center) {
        Glyph(LucideIcons.Play,Color.White,size=16.dp,description="Preview motion: $name")
    }
    if(open) MotionPreviewDialog(name,data){open=false}
}

@Composable
private fun MotionPreviewDialog(name: String, item: MotionAtlas.Entry, onClose: () -> Unit) {
    val context=LocalContext.current.applicationContext
    val owner=LocalLifecycleOwner.current
    val frames by produceState<List<Bitmap>?>(null,item) {
        value=withContext(Dispatchers.IO){MotionAtlas.load(context,item)}
    }
    var frame by remember(item){mutableIntStateOf(0)}
    var playing by remember(item){mutableStateOf(true)}
    val images=remember(frames){frames.orEmpty().map{it.asImageBitmap()}}
    LaunchedEffect(owner,images,playing) {
        if(playing&&images.isNotEmpty())owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while(isActive) {
                // Slow, bounded ten-frame loop. Rest briefly on first and last.
                delay((if(frame==0||frame==images.lastIndex) item.delayMs*2 else item.delayMs).toLong())
                frame=(frame+1)%images.size
            }
        }
    }
    AlertDialog(
        onDismissRequest=onClose,
        title={Text(name,style=Type.Title)},
        text={
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Palette.Card),
                    contentAlignment=Alignment.Center) {
                    if(images.isNotEmpty()) Image(images[frame.coerceIn(images.indices)],contentDescription="Rendered motion preview",
                        contentScale=ContentScale.Fit,modifier=Modifier.fillMaxSize())
                    else if(frames==null)CircularProgressIndicator(Modifier.size(24.dp),strokeWidth=2.dp)
                    else Text("Motion preview unavailable",style=Type.Small)
                }
                Text("Real shader demo • Sample image, not your project",style=Type.Small)
                if(images.isNotEmpty())Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick={playing=!playing}){Text(if(playing)"Pause" else "Play")}
                    Text("${frame+1}/${images.size}",style=Type.Small)
                }
            }
        },
        confirmButton={TextButton(onClick=onClose){Text("Done")}}
    )
}
