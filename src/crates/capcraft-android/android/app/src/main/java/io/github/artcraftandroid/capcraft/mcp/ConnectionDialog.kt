// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun copyPrivate(context: Context, title: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(title, value)
    clip.description.extras = android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    clipboard.setPrimaryClip(clip)
}

@Composable
fun ConnectionDialog(bridge:McpEditorBridge?, ready:Boolean, keepAlive:Boolean, onKeepAlive:(Boolean)->Unit, onStart:(RelayProvider?)->Unit,onStop:()->Unit,onDismiss:()->Unit) {
    val context = LocalContext.current
    var state by remember(bridge) { mutableStateOf(bridge?.tunnelState ?: BundledTunnel.Snapshot("Not started")) }
    var active by remember(bridge) { mutableStateOf(bridge?.active == true) }
    var agreed by remember(bridge) { mutableStateOf(false) }
    var selectedProvider by remember(bridge) { mutableStateOf(RelayProvider.CLOUDFLARE) }
    var copied by remember(state.url, bridge) { mutableStateOf("") }
    var diagnostics by remember(bridge) { mutableStateOf(bridge?.server?.diagnostics ?: LocalMcpServer.Diagnostics()) }
    var timeLeft by remember(bridge) { mutableStateOf(bridge?.remoteTimeLeftMs ?: 0L) }
    var testResult by remember(state.url,bridge) { mutableStateOf("") }
    var testing by remember(state.url,bridge) { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    LaunchedEffect(bridge) {
        while (isActive && bridge != null) {
            active = bridge.active
            diagnostics=bridge.server.diagnostics
            timeLeft=bridge.remoteTimeLeftMs
            state = if (active) bridge.tunnelState else BundledTunnel.Snapshot("Stopped")
            if (!active) break
            delay(350)
        }
    }
    val remote = state.url?.takeIf { active }
    val starting = active && remote == null && (state.status.startsWith("Starting") || state.status.startsWith("Verifying") || state.status.startsWith("Waiting"))
    val notStarted = state.status=="Not started"
    val tint=when { remote!=null -> Palette.Mint; starting -> Palette.Gold; active && notStarted -> Palette.Accent; active -> Palette.Rose; else -> Palette.TextSecondary }
    AlertDialog(
        onDismissRequest=onDismiss,
        title={
            Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(Palette.StudioGradient),contentAlignment=Alignment.Center){
                    Glyph(LucideIcons.Link2,Palette.Mint,size=25.dp)
                }
                Column{Text("MCP Tunnel",style=Type.Title);Text("Connect an AI editor",style=Type.Small)}
            }
        },
        text={
            Column(Modifier.fillMaxWidth().heightIn(max=535.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Palette.Card).border(1.dp,tint.copy(alpha=.38f),RoundedCornerShape(14.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        if(starting) CircularProgressIndicator(Modifier.size(17.dp),color=tint,strokeWidth=2.dp)
                        else Box(Modifier.size(9.dp).clip(RoundedCornerShape(10.dp)).background(tint))
                        Text(when{remote!=null -> "HTTPS • Verified";starting -> "Connecting";active&&notStarted -> "Local only";active -> "Tunnel unavailable";else -> "Disconnected"},style=Type.BodyStrong.copy(color=tint))
                    }
                    Text(if(bridge!=null)state.status else "No outside access",style=Type.Small)
                    bridge?.relayProvider?.let{Text("Relay: ${it.label} HTTPS",style=Type.Small)}
                    Text(if(remote!=null) "This project only • expires in ${(timeLeft+59_999)/60_000} min" else "This project only • 30-minute remote session",style=Type.Tiny)
                    if(remote!=null && !keepAlive)Text("Keep EmoCut open or start again with background connection enabled before opening Claude.",style=Type.Small.copy(color=Palette.Gold))
                }
                if(remote!=null) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Palette.Card).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Text("Private MCP URL",style=Type.BodyStrong)
                        Text(remote.substringBefore("/s/")+"/s/••••••••/mcp",style=Type.Small,maxLines=2,overflow=TextOverflow.Ellipsis)
                        Button(onClick={runCatching{copyPrivate(context,"Private EmoCut remote MCP URL",remote)}.onSuccess{copied="Copied private URL"}.onFailure{copied="Clipboard unavailable"}},modifier=Modifier.fillMaxWidth()){Text("Copy verified URL")}
                        OutlinedButton(onClick={runCatching{copyPrivate(context,"Private EmoCut MCP client config",McpClientConfig.httpJson(remote))}.onSuccess{copied="Copied MCP client config"}.onFailure{copied="Copy unavailable"}},modifier=Modifier.fillMaxWidth()){Text("Copy MCP client config")}
                        OutlinedButton(onClick={runCatching{copyPrivate(context,"Private OpenAI API tool",McpClientConfig.openAiToolJson(remote))}.onSuccess{copied="Copied OpenAI API tool"}.onFailure{copied="Copy unavailable"}},modifier=Modifier.fillMaxWidth()){Text("Copy OpenAI API tool")}
                        if(copied.isNotEmpty())Text(copied,style=Type.Small.copy(color=Palette.Mint))
                        OutlinedButton(enabled=!testing,onClick={
                            testing=true;testResult=""
                            scope.launch {
                                val answer=withContext(Dispatchers.IO){QuickTunnel.checkLegacy(remote)}
                                if(bridge?.active==true && bridge.tunnelState.url==remote)testResult=answer
                                testing=false
                            }
                        },modifier=Modifier.fillMaxWidth()){Text(if(testing)"Testing HTTPS MCP…" else "Test Claude / HTTP compatibility")}
                        if(testResult.isNotEmpty())Text(testResult,style=Type.Small)
                        Text("Client requests in this session",style=Type.BodyStrong)
                        Text("Reached app: ${diagnostics.accepted} • Handshakes: ${diagnostics.discovered} • Tool lists: ${diagnostics.listed} • Blocked origins: ${diagnostics.rejected}",style=Type.Small)
                        Text("This counts requests from any client, not verified Claude login. Built-in probes are excluded. If no request arrives after retry, check the URL, session expiry, Claude authentication and network.",style=Type.Tiny)
                        Text("Claude custom connector: paste the full private URL, choose No sign in if offered, then connect. The URL itself is the access key; OAuth is not provided. If a connector saved an expired URL, remove it and add the new one. Do not share the link publicly.",style=Type.Small)
                    }
                }
                if(bridge==null || (active&&notStarted)){
                    Text("Temporary HTTPS relay • no Termux or relay account",style=Type.Body)
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Palette.Card).padding(8.dp)) {
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            RelayProvider.entries.forEach { provider ->
                                FilterChip(selected=selectedProvider==provider,onClick={selectedProvider=provider;agreed=false},label={Text(provider.label)})
                            }
                        }
                        Text(if(selectedProvider==RelayProvider.CLOUDFLARE)"Default • Cloudflare Quick Tunnel" else "Alternative • pinned SSH over port 443",style=Type.Tiny)
                        Text("Stop before changing a relay. A new private URL is created.",style=Type.Tiny)
                    }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Palette.Card).padding(10.dp)){
                        Text("Permission to edit",style=Type.BodyStrong.copy(color=Palette.Gold))
                        Text("Anyone holding this secret URL can read, change and export the open project. ${selectedProvider.label} terminates HTTPS and may inspect relayed traffic. EmoCut limits remote sessions to 30 minutes. Share only with a trusted assistant.",style=Type.Small)
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Checkbox(checked=agreed,onCheckedChange={agreed=it})
                            Text("I understand and authorize this session",style=Type.Small)
                        }
                    }
                    if(bridge==null){
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Switch(checked=keepAlive,onCheckedChange=onKeepAlive)
                            Spacer(Modifier.width(8.dp))
                            Text("Keep connected while switching apps. An ongoing notification offers Stop.",style=Type.Small)
                        }
                        if(!ready)Text("Open a project and wait for the editor to be ready.",style=Type.Small.copy(color=Palette.Gold))
                        OutlinedButton(onClick={onStart(null)},enabled=ready&&agreed,modifier=Modifier.fillMaxWidth()){Text("Start local only")}
                    }
                }
                if(active){
                    OutlinedButton(onClick={runCatching{copyPrivate(context,"Private EmoCut local MCP URL",bridge!!.url)}.onSuccess{copied="Copied local URL"}.onFailure{copied="Clipboard unavailable"}}, modifier=Modifier.fillMaxWidth()){
                        Text("Copy local-only URL")
                    }
                    if(remote==null&&copied.isNotEmpty())Text(copied,style=Type.Small)
                    if(starting)Text("Stay online. The app verifies the endpoint before it can be copied; this may take up to 90 seconds.",style=Type.Small)
                    Text("Stop revokes access immediately. Closing the project or exporting ends the session. If a tunnel expires or fails, stop and start again.",style=Type.Small)
                    if(!notStarted&&!starting&&remote==null)Text("Check internet access. Tap Stop, then choose a relay and authorize a fresh private URL.",style=Type.Small.copy(color=Palette.Gold))
                }
            }
        },
        confirmButton={
            when {
                bridge==null -> Button(onClick={onStart(selectedProvider)},enabled=ready&&agreed){Text("Start ${selectedProvider.label}")}
                active&&notStarted -> Button(onClick={bridge.startTunnel(selectedProvider)},enabled=agreed){Text("Start ${selectedProvider.label}")}
                else -> TextButton(onClick=onDismiss){Text("Done")}
            }
        },
        dismissButton={
            when {
                bridge!=null -> TextButton(onClick={onStop()}){Text("Stop",color=Palette.Rose)}
                else -> TextButton(onClick=onDismiss){Text("Close")}
            }
        }
    )
}
