// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.net.URI
import javax.net.ssl.HttpsURLConnection
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal object StudioUpdates {
    private val transferLock = Mutex()
    private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it.toInt() and 255) }
    private fun cert(info: android.content.pm.PackageInfo): String? {
        val signatures = info.signingInfo?.apkContentsSigners ?: return null
        if (signatures.size != 1) return null
        return hex(MessageDigest.getInstance("SHA-256").digest(signatures[0].toByteArray()))
    }

    private fun current(context: Context) = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    private fun eligible(context: Context) =
        context.packageName == STUDIO_PACKAGE && "arm64-v8a" in Build.SUPPORTED_ABIS && cert(current(context)) == STUDIO_CERT

    private fun open(initial: String): HttpsURLConnection {
        var uri = URI(initial)
        repeat(6) {
            require(trustedDownloadUri(uri))
            val conn = uri.toURL().openConnection() as HttpsURLConnection
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 12000
            conn.readTimeout = 15000
            conn.setRequestProperty("Accept-Encoding", "identity")
            conn.setRequestProperty("User-Agent", "EmoCut-Studio-Updater")
            var keep = false
            try {
                val status = conn.responseCode
                if (status == 200) { keep = true; return conn }
                if (status in setOf(301, 302, 303, 307, 308)) {
                    val location = requireNotNull(conn.getHeaderField("Location"))
                    uri = uri.resolve(location)
                } else error("Update server unavailable ($status)")
            } finally {
                // A successful connection is returned open; redirect/error connections are closed.
                if (!keep) conn.disconnect()
            }
        }
        error("Too many redirects")
    }

    suspend fun check(context: Context): UpdateManifest? = withContext(Dispatchers.IO) {
        if (!eligible(context)) error("Updates require the verified ARM64 Studio build.")
        val conn = open(UPDATE_FEED)
        try {
            val output = java.io.ByteArrayOutputStream()
            conn.inputStream.use { input ->
                val buffer = ByteArray(4096)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val n = input.read(buffer)
                    if (n < 0) break
                    require(output.size() + n <= MAX_MANIFEST_BYTES)
                    output.write(buffer, 0, n)
                }
            }
            UpdateManifest.parse(output.toString("UTF-8")).takeIf { it.code > current(context).longVersionCode }
        } finally { conn.disconnect() }
    }

    private fun dir(context: Context) = File(context.filesDir, "studio-update").apply { mkdirs() }
    private fun verified(context: Context, file: File, update: UpdateManifest) {
        require(eligible(context) && update.code > current(context).longVersionCode && file.length() == update.size)
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { stream ->
            val buffer = ByteArray(65536)
            while (true) { val n = stream.read(buffer); if (n < 0) break; digest.update(buffer, 0, n) }
        }
        require(hex(digest.digest()) == update.sha256)
        val info = requireNotNull(context.packageManager.getPackageArchiveInfo(file.path, PackageManager.GET_SIGNING_CERTIFICATES))
        require(info.packageName == STUDIO_PACKAGE && info.longVersionCode == update.code && info.versionName == update.version && cert(info) == STUDIO_CERT)
        ZipFile(file).use { zip -> require(zip.getEntry("lib/arm64-v8a/libcapcraft_android.so") != null) }
    }

    suspend fun download(context: Context, update: UpdateManifest, progress: (Float) -> Unit): File = transferLock.withLock { withContext(Dispatchers.IO) {
        val folder = dir(context)
        val partial = File(folder, "download.part")
        val target = File(folder, "EmoCut-Studio-${update.version}-Signed.apk")
        partial.delete()
        if (target.isFile && runCatching { verified(context, target, update) }.isSuccess) return@withContext target
        target.delete()
        folder.listFiles()?.filter { it.name.endsWith(".apk") }?.forEach { it.delete() }
        require(folder.usableSpace > update.size + 16L * 1024 * 1024) { "Not enough storage" }
        val conn = open(update.url)
        try {
            val declared = conn.contentLengthLong
            require(declared < 0 || declared == update.size)
            conn.inputStream.use { input ->
                partial.outputStream().buffered().use { output ->
                    val buffer = ByteArray(65536)
                    var received = 0L
                    var last = -1
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        received += n
                        require(received <= update.size)
                        output.write(buffer, 0, n)
                        val percent = (100L * received / update.size).toInt()
                        if (percent != last) {
                            withContext(Dispatchers.Main) { progress(percent / 100f) }
                            last = percent
                        }
                    }
                    require(received == update.size)
                }
            }
            currentCoroutineContext().ensureActive()
            require(partial.renameTo(target))
            try { verified(context, target, update) } catch (e: Exception) { target.delete(); throw e }
            target
        } finally { conn.disconnect(); partial.delete() }
    } }

    suspend fun install(context: Context, update: UpdateManifest, file: File): Boolean {
        withContext(Dispatchers.IO) { verified(context, file, update) }
        if (!context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        return true
    }
}
