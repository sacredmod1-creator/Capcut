// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun ConnectionDialog(bridge:McpEditorBridge?, ready:Boolean, keepAlive:Boolean, onKeepAlive:(Boolean)->Unit, onStart:()->Unit,onStop:()->Unit,onDismiss:()->Unit) {
    val context=LocalContext.current
    AlertDialog(
        onDismissRequest=onDismiss,
        title={Text("AI Connection")},
        text={
            Column {
                Text(if(bridge==null)"Disconnected • local only" else "Listening • current project only")
                Spacer(Modifier.height(8.dp))
                Text("Only start when you want an assistant to edit this open project. The link is a private capability. Stop to revoke it. Leaving the project stops the server. By default it also stops when the app goes into the background.")
                if(bridge==null) Row {
                    Checkbox(checked=keepAlive,onCheckedChange=onKeepAlive)
                    Text("Keep connection when switching apps (persistent notification with Stop)")
                }
                if(bridge!=null){
                    Spacer(Modifier.height(12.dp))
                    SelectionContainer{Text(bridge.url)}
                    Spacer(Modifier.height(8.dp))
                    Text("For remote access, start an authorized HTTPS tunnel to port ${bridge.port} before connecting. This app binds only to localhost and does not publish a tunnel itself.")
                }
            }
        },
        confirmButton={
            if(bridge==null)TextButton(onClick=onStart,enabled=ready){Text("Start")}
            else TextButton(onClick={
                val clipboard=context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip=ClipData.newPlainText("Private CapCraft MCP URL",bridge.url)
                if(android.os.Build.VERSION.SDK_INT>=24)clip.description.extras=android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE",true) }
                clipboard.setPrimaryClip(clip)
            }){Text("Copy URL")}
        },
        dismissButton={
            if(bridge!=null)TextButton(onClick={onStop();onDismiss()}){Text("Stop")}
            else TextButton(onClick=onDismiss){Text("Close")}
        }
    )
}
