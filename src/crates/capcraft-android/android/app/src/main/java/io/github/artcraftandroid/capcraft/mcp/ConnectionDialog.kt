// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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
    LaunchedEffect(bridge) {
        while (isActive && bridge != null && bridge.active) {
            state = bridge.tunnelState
            delay(350)
        }
        if (bridge != null && !bridge.active) state = BundledTunnel.Snapshot("Stopped")
    }
    AlertDialog(
        onDismissRequest=onDismiss,
        title={Text("EmoCut AI • Connect")},
        text={
            Column(Modifier.heightIn(max=520.dp).verticalScroll(rememberScrollState())) {
                if (bridge == null) {
                    Text("Start a temporary HTTPS tunnel directly in EmoCut. No Termux or Cloudflare account required.")
                    Spacer(Modifier.height(8.dp))
                    Text("Cloudflare relays traffic for the open project only. Anyone holding the full private MCP URL can edit that project. Quick Tunnels are best-effort and expire after 30 minutes in EmoCut. Stop revokes access. Use only for temporary sessions.")
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Checkbox(checked=keepAlive,onCheckedChange=onKeepAlive)
                        Text("Keep connection while switching apps (ongoing notification with Stop)")
                    }
                    TextButton(enabled=ready,onClick={onStart(false)}){Text("Start local only")}
                } else {
                    Text(if(bridge.active)"Current project only" else "Connection stopped")
                    Spacer(Modifier.height(8.dp))
                    Text("Cloudflare: "+state.status)
                    if (state.status=="Not started" && bridge.active) {
                        Text("Starting Cloudflare lets the chosen assistant access your project through HTTPS. Share the resulting secret link privately.")
                        TextButton(onClick={bridge.startTunnel()}){Text("Start temporary tunnel")}
                    }
                    state.url?.takeIf { bridge.active }?.let { url ->
                        Spacer(Modifier.height(8.dp))
                        Text("Private verified MCP URL")
                        SelectionContainer { Text(url) }
                        TextButton(onClick={copyPrivate(context,"Private EmoCut remote MCP URL",url)}){Text("Copy MCP URL")}
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(enabled=bridge.active,onClick={copyPrivate(context,"Private EmoCut local MCP URL",bridge.url)}){Text("Copy local URL")}
                    Text("Stop here or in the notification when finished. Closing this project revokes the URL and stops the daemon.")
                }
            }
        },
        confirmButton={
            if(bridge==null)TextButton(onClick={onStart(true)},enabled=ready){Text("Start temporary tunnel")}
            else TextButton(onClick=onDismiss){Text("Done")}
        },
        dismissButton={
            if(bridge!=null)TextButton(onClick={onStop();onDismiss()}){Text("Stop")}
            else TextButton(onClick=onDismiss){Text("Close")}
        }
    )
}
