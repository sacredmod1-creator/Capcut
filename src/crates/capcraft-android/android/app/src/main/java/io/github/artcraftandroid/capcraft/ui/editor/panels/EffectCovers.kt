// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
