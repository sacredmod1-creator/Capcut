// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import android.content.Context
import java.io.File

internal fun spawnCloudflare(context: Context, port: Int, workingDir: File): Process {
    require(port in 1..65535)
    val executable = File(context.applicationInfo.nativeLibraryDir, "libemocut_tunnel.so")
    check(executable.isFile && executable.canExecute()) { "Bundled Cloudflare daemon unavailable" }
    check(workingDir.mkdirs() || workingDir.isDirectory)
    val command = listOf(executable.absolutePath, "tunnel", "--no-autoupdate", "--url",
        "http://127.0.0.1:$port", "--protocol", "http2", "--metrics", "127.0.0.1:0", "--loglevel", "info")
    return ProcessBuilder(command).directory(workingDir).redirectErrorStream(true).apply {
        environment().apply {
            // An isolated config directory, no inherited tunnel token or credentials.
            keys.filter { it.startsWith("TUNNEL_") || it.startsWith("CF_") || it.startsWith("SENTRY_") || it in setOf("HTTP_PROXY","HTTPS_PROXY","ALL_PROXY","http_proxy","https_proxy","all_proxy") }.toList().forEach { remove(it) }
            put("HOME", workingDir.absolutePath)
            put("TMPDIR", workingDir.absolutePath)
            put("XDG_CONFIG_HOME", workingDir.absolutePath)
            put("EMOCUT_PARENT_PID", android.os.Process.myPid().toString())
            put("SSL_CERT_DIR", "/apex/com.android.conscrypt/cacerts:/system/etc/security/cacerts")
        }
    }.start()
}
