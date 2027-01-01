// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import java.net.URI

/** The only supported temporary public relays; not a user-input proxy. */
enum class RelayProvider(val label:String) {
    CLOUDFLARE("Cloudflare"), PINGGY("Pinggy");

    private companion object {
        const val LABEL="[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"
        val cloud=Regex("^https://$LABEL\\.trycloudflare\\.com/?$")
        // Current free URL form and the two documented legacy free HTTP forms.
        val pinggy=Regex("^https://$LABEL(?:\\.run\\.pinggy-free\\.link|\\.a\\.free\\.pinggy\\.link|\\.a\\.pinggy\\.link)/?$")
        val path=Regex("^/s/[0-9a-f]{64}/mcp$")
        fun matchesOrigin(provider:RelayProvider,origin:String)=when(provider) {
            CLOUDFLARE->cloud.matches(origin)
            PINGGY->pinggy.matches(origin)
        }
        fun localPath(localUrl:String):String? {
            val local=runCatching { URI(localUrl) }.getOrNull()?:return null
            return local.rawPath?.takeIf { path.matches(it) && local.scheme=="http" && local.host=="127.0.0.1" &&
                local.port in 1..65535 && local.userInfo==null && local.rawQuery==null && local.rawFragment==null }
        }
    }
    fun acceptsOrigin(origin:String):Boolean=matchesOrigin(this,origin)
    fun endpoint(origin:String,localUrl:String):String? {
        val base=origin.trim()
        if(!acceptsOrigin(base))return null
        return localPath(localUrl)?.let{base.trimEnd('/')+it}
    }
    fun acceptsEndpoint(url:String):Boolean {
        val uri=runCatching{URI(url)}.getOrNull()?:return false
        return uri.scheme=="https" && uri.port==-1 && uri.userInfo==null && uri.rawQuery==null &&
            uri.rawFragment==null && path.matches(uri.rawPath?:"") && acceptsOrigin("https://"+uri.host)
    }
}

interface RemoteTunnel:AutoCloseable {
    val snapshot:BundledTunnel.Snapshot
    val remainingMs:Long
    fun start()
}
