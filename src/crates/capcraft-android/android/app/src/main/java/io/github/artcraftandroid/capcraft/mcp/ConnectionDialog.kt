// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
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

private fun copyPrivate(context: Context, title: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(title, value)
    clip.description.extras = android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    clipboard.setPrimaryClip(clip)
}

@Composable
fun ConnectionDialog(bridge:McpEditorBridge?, ready:Boolean, keepAlive:Boolean, onKeepAlive:(Boolean)->Unit, onStart:(Boolean)->Unit,onStop:()->Unit,onDismiss:()->Unit) {
    val context = LocalContext.current
    var state by remember(bridge) { mutableStateOf(bridge?.tunnelState ?: BundledTunnel.Snapshot("Not started")) }
    var active by remember(bridge) { mutableStateOf(bridge?.active == true) }
    var agreed by remember(bridge) { mutableStateOf(false) }
    var copied by remember(state.url, bridge) { mutableStateOf("") }
    LaunchedEffect(bridge) {
        while (isActive && bridge != null) {
            active = bridge.active
            state = if (active) bridge.tunnelState else BundledTunnel.Snapshot("Stopped")
            if (!active) break
            delay(350)
        }
    }
    val remote = state.url?.takeIf { active }
    val starting = active && remote == null && (state.status.startsWith("Starting") || state.status.startsWith("Verifying") || state.status.startsWith("Waiting"))
    val notStarted = state.status=="Not started"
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
                // Keep only progress/errors when they require attention. A verified URL and the
                // Stop action already indicate access, without a separate connected status badge.
                if(starting){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        CircularProgressIndicator(Modifier.size(17.dp),color=Palette.Gold,strokeWidth=2.dp)
                        Text(state.status,style=Type.Small.copy(color=Palette.Gold))
                    }
                } else if(active&&!notStarted&&remote==null){
                    Text(state.status,style=Type.Small.copy(color=Palette.Rose))
                } else if(bridge!=null&&!active){
                    Text("Session ended. Tap Stop, then start again if needed.",style=Type.Small.copy(color=Palette.Gold))
                }
                Text("This project only • 30-minute remote session",style=Type.Tiny)
                if(remote!=null) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Palette.Card).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Text("Private MCP URL",style=Type.BodyStrong)
                        Text(remote.substringBefore("/s/")+"/s/••••••••/mcp",style=Type.Small,maxLines=2,overflow=TextOverflow.Ellipsis)
                        Button(onClick={runCatching{copyPrivate(context,"Private EmoCut remote MCP URL",remote)}.onSuccess{copied="Copied private URL"}.onFailure{copied="Clipboard unavailable"}},modifier=Modifier.fillMaxWidth()){Text("Copy verified URL")}
                        if(copied.isNotEmpty())Text(copied,style=Type.Small.copy(color=Palette.Mint))
                        Text("Paste the full URL into a trusted assistant’s remote MCP configuration. Do not post the link publicly.",style=Type.Small)
                    }
                }
                if(bridge==null || (active&&notStarted)){
                    Text("Temporary Cloudflare HTTPS. Built into EmoCut; no Termux or separate account required.",style=Type.Body)
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Palette.Card).padding(10.dp)){
                        Text("Permission to edit",style=Type.BodyStrong.copy(color=Palette.Gold))
                        Text("Anyone holding this secret URL can read, change and export the open project. Cloudflare relays its traffic. Share only with an assistant you trust.",style=Type.Small)
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Checkbox(checked=agreed,onCheckedChange={agreed=it})
                            Text("I understand and authorize this session",style=Type.Small)
                        }
                    }
                    if(bridge==null){
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Switch(checked=keepAlive,onCheckedChange=onKeepAlive)
                            Spacer(Modifier.width(8.dp))
                            Text("Keep the session open while switching apps. An ongoing notification offers Stop.",style=Type.Small)
                        }
                        if(!ready)Text("Open a project and wait for the editor to be ready.",style=Type.Small.copy(color=Palette.Gold))
                        OutlinedButton(onClick={onStart(false)},enabled=ready&&agreed,modifier=Modifier.fillMaxWidth()){Text("Start local only")}
                    }
                }
                if(active){
                    OutlinedButton(onClick={runCatching{copyPrivate(context,"Private EmoCut local MCP URL",bridge!!.url)}.onSuccess{copied="Copied local URL"}.onFailure{copied="Clipboard unavailable"}}, modifier=Modifier.fillMaxWidth()){
                        Text("Copy local-only URL")
                    }
                    if(remote==null&&copied.isNotEmpty())Text(copied,style=Type.Small)
                    if(starting)Text("Stay online. The app verifies the endpoint before it can be copied; this may take up to 90 seconds.",style=Type.Small)
                    Text("Stop revokes access immediately. Closing the project or exporting ends the session. If a tunnel expires or fails, stop and start again.",style=Type.Small)
                    if(!notStarted&&!starting&&remote==null)Text("Check internet access and retry.",style=Type.Small.copy(color=Palette.Gold))
                }
            }
        },
        confirmButton={
            when {
                bridge==null -> Button(onClick={onStart(true)},enabled=ready&&agreed){Text("Start tunnel")}
                active&&notStarted -> Button(onClick={bridge.startTunnel()},enabled=agreed){Text("Start tunnel")}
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
