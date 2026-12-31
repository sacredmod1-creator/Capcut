// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun copy(context: Context, title: String, value: String, sensitive: Boolean = false) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(title, value)
    if (sensitive && android.os.Build.VERSION.SDK_INT >= 24) clip.description.extras =
        android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    clipboard.setPrimaryClip(clip)
}

@Composable
fun ConnectionDialog(bridge:McpEditorBridge?, ready:Boolean, keepAlive:Boolean, onKeepAlive:(Boolean)->Unit, onStart:()->Unit,onStop:()->Unit,onDismiss:()->Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var host by remember(bridge) { mutableStateOf("") }
    var checking by remember(bridge) { mutableStateOf(false) }
    var verified by remember(bridge) { mutableStateOf<String?>(null) }
    var status by remember(bridge) { mutableStateOf("") }
    val remote = bridge?.let { QuickTunnel.endpoint(host, it.url) }
    AlertDialog(
        onDismissRequest=onDismiss,
        title={Text("EmoCut AI • Connect")},
        text={
            Column(Modifier.heightIn(max=520.dp).verticalScroll(rememberScrollState())) {
                Text(if(bridge==null)"Disconnected • local only" else "Listening • current project only")
                Spacer(Modifier.height(8.dp))
                Text("Start only for a project you want an assistant to edit. Your full MCP URL is a private access key. Stop revokes it; closing the project also stops the server.")
                if(bridge==null) Row {
                    Checkbox(checked=keepAlive,onCheckedChange=onKeepAlive)
                    Text("Keep connection while switching apps (required for a phone-side tunnel)")
                }
                if(bridge!=null){
                    Spacer(Modifier.height(12.dp))
                    Text("Local connection")
                    SelectionContainer{Text(bridge.url)}
                    TextButton(onClick={copy(context,"Private EmoCut MCP URL",bridge.url,true)}){Text("Copy local URL")}
                    Spacer(Modifier.height(12.dp))
                    Text("Temporary Cloudflare tunnel")
                    if (!keepAlive) Text("Stop and restart with background connection enabled before opening Termux.")
                    Text("1. Install an up-to-date cloudflared in Termux on this phone. Run the copied command and keep Termux running.")
                    SelectionContainer { Text(QuickTunnel.command(bridge.port)) }
                    TextButton(onClick={copy(context,"Cloudflare command",QuickTunnel.command(bridge.port))}){Text("Copy tunnel command")}
                    Text("2. Copy just the https://…trycloudflare.com address from Termux. Paste it below.")
                    OutlinedTextField(value=host,onValueChange={host=it;verified=null;status=""},singleLine=true,
                        enabled=!checking,modifier=Modifier.fillMaxWidth(),label={Text("Cloudflare HTTPS origin")},
                        supportingText={if(host.isNotBlank()&&remote==null)Text("Enter only a valid trycloudflare.com HTTPS origin.")})
                    TextButton(enabled=remote!=null&&!checking,onClick={
                        val candidate=remote ?: return@TextButton
                        val origin=host
                        checking=true;verified=null;status="Checking…"
                        scope.launch {
                            val ok=withContext(Dispatchers.IO){QuickTunnel.check(origin,bridge.url)}
                            checking=false
                            if(ok&&bridge.active){verified=candidate;status="Verified: the public tunnel reached this MCP server."}
                            else status="Not verified. Check Termux, network and background connection."
                        }
                    }){Text(if(checking)"Checking…" else "Verify connection")}
                    if(status.isNotEmpty())Text(status)
                    if(verified!=null && verified==remote){
                        TextButton(onClick={copy(context,"Private EmoCut remote MCP URL",verified!!,true)}){Text("Copy verified MCP URL")}
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("3. Share the full verified MCP URL only with your trusted assistant. Stop here AND press Ctrl+C in Termux when finished. Temporary tunnel URLs change each session.")
                }
            }
        },
        confirmButton={
            if(bridge==null)TextButton(onClick=onStart,enabled=ready){Text("Start")}
            else TextButton(onClick=onDismiss){Text("Done")}
        },
        dismissButton={
            if(bridge!=null)TextButton(onClick={onStop();onDismiss()}){Text("Stop")}
            else TextButton(onClick=onDismiss){Text("Close")}
        }
    )
}
