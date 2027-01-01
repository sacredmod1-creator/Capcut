// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import io.github.artcraftandroid.capcraft.R

/** Opt-in lifetime for the current in-memory project connection. No token in the
 *  notification, no automatic reconnect after process death, no background start
 *  without the user's foreground Start action. Stop in the notification revokes it.
 */
class McpConnectionService: Service() {
    private var owned:McpEditorBridge?=null
    override fun onBind(intent:Intent?):IBinder?=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(intent?.action==STOP||bridge?.active!=true){
            bridge?.close();bridge=null;stopSelf();return START_NOT_STICKY
        }
        owned=bridge
        val manager=getSystemService(NotificationManager::class.java) ?: run { stopSelf();return START_NOT_STICKY }
        manager.createNotificationChannel(NotificationChannel(CHANNEL,getString(R.string.ai_connection_channel),NotificationManager.IMPORTANCE_LOW))
        val stop=PendingIntent.getService(this,1,Intent(this,McpConnectionService::class.java).setAction(STOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification:Notification=NotificationCompat.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle(getString(R.string.ai_connection_title))
            .setContentText("An authorized assistant can edit the open project.")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop connection",stop)
            .build()
        startForeground(NOTIFICATION,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        return START_NOT_STICKY
    }
    override fun onTimeout(startId: Int, fgsType: Int) { bridge?.close(); bridge = null; stopSelf() }
    override fun onDestroy(){val old=owned;old?.close();if(bridge===old)bridge=null;owned=null;super.onDestroy()}
    companion object {
        private const val CHANNEL="capcraft_ai_connection"
        private const val NOTIFICATION=83
        private const val STOP="io.github.artcraftandroid.capcraft.MCP_STOP"
        @Volatile private var bridge:McpEditorBridge?=null
        fun keepAlive(context:Context,value:McpEditorBridge):Boolean=try{
            bridge=value
            ContextCompat.startForegroundService(context,Intent(context,McpConnectionService::class.java))
            true
        }catch(_:Exception){bridge=null;false}
        fun stop(context:Context){
            bridge?.close();bridge=null
            context.stopService(Intent(context,McpConnectionService::class.java))
        }
    }
}
