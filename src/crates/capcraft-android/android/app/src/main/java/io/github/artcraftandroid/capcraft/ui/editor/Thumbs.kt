package io.github.artcraftandroid.capcraft.ui.editor

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.LruCache
import androidx.compose.runtime.mutableIntStateOf
import io.github.artcraftandroid.capcraft.core.filmstrip
import io.github.artcraftandroid.capcraft.core.waveform
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.engine.toBitmap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Timeline pictures and waveforms stay off-main. A bounded queue prevents rapid scrubbing
 * from filling the decode dispatcher; completion coalesces redraws on the main looper.
 * The bitmap budget scales with available heap; neither effects nor exports lose resolution.
 */
object Thumbs {
    val version = mutableIntStateOf(0)
    private val scope = CoroutineScope(SupervisorJob() + Threads.thumbnails)
    private val cacheBytes = (Runtime.getRuntime().maxMemory() / 12)
        .coerceIn(8L * 1024 * 1024, 32L * 1024 * 1024).toInt()
    private val strips = object : LruCache<String, Bitmap>(cacheBytes) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    private val waves = object : LruCache<String, FloatArray>(2 * 1024 * 1024) {
        override fun sizeOf(key: String, value: FloatArray) = value.size * Float.SIZE_BYTES
    }
    private val gate = ThumbRequestGate()
    private val refreshScheduled = AtomicBoolean(false)
    private val main = Handler(Looper.getMainLooper())

    private fun refresh() {
        if (refreshScheduled.compareAndSet(false, true)) {
            main.postDelayed({
                refreshScheduled.set(false)
                version.intValue++
            }, 32L)
        }
    }

    private fun <T : Any> request(key: String, cache: LruCache<String, T>, work: () -> T?): T? {
        cache.get(key)?.let { return it }
        if (gate.tryStart(key, SystemClock.elapsedRealtime())) {
            scope.launch {
                var success = false
                try {
                    runCatching(work).getOrNull()?.let { value ->
                        cache.put(key, value)
                        success = cache.get(key) != null
                    }
                } finally {
                    gate.finish(key, success, SystemClock.elapsedRealtime())
                    refresh()
                }
            }
        }
        return null
    }

    /** A strip of [count] frames of [path] between two source times, [height] pixels tall. */
    fun strip(path: String, fromUs: Long, toUs: Long, count: Int, height: Int): Bitmap? {
        val key = "s|$path|$fromUs|$toUs|$count|$height"
        return request(key, strips) { filmstrip(path, fromUs, toUs, count.toUInt(), height.toUInt()).toBitmap() }
    }

    /** A still (a photo, or a frame of a video at [atUs]) [width] pixels across. */
    fun still(path: String, atUs: Long, width: Int): Bitmap? {
        val key = "p|$path|$atUs|$width"
        return request(key, strips) { io.github.artcraftandroid.capcraft.core.still(path, atUs, width.toUInt()).toBitmap() }
    }

    /** [buckets] peaks of [path] between two source times, 0..1. */
    fun wave(path: String, project: String, fromUs: Long, toUs: Long, buckets: Int): FloatArray? {
        // The waveform engine uses project-specific context for audio; include it in the key.
        val key = "w|$project|$path|$fromUs|$toUs|$buckets"
        return request(key, waves) { waveform(path, project, fromUs, toUs, buckets.toUInt()).toFloatArray() }
    }
}
