// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Only lives on the home screen; leaving it cancels network work. */
@Composable
internal fun rememberUpdatePrompt(): () -> Unit {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("studio_updates", 0) }
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<UpdateManifest?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var ready by remember { mutableStateOf<File?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    fun check(manual: Boolean) {
        if (checking || downloading || update != null) return
        val now = System.currentTimeMillis()
        val last = prefs.getLong("checked", 0L)
        if (!manual && now >= last && now - last < 6 * 60 * 60 * 1000L) return
        prefs.edit().putLong("checked", now).apply()
        checking = true
        if (manual) status = "Checking for updates…"
        job = scope.launch {
            try {
                val found = StudioUpdates.check(context)
                if (found != null && (manual || found.code > prefs.getLong("dismissed", 0L))) {
                    status = null
                    ready = null
                    update = found
                } else if (manual) status = "You're up to date."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { if (manual) status = "Couldn't check for updates. Try again when online, using a signed Studio build." }
            finally { checking = false }
        }
    }
    LaunchedEffect(Unit) { check(false) }

    val item = update
    if (item != null) {
        fun close() {
            job?.cancel()
            downloading = false
            prefs.edit().putLong("dismissed", item.code).apply()
            ready = null
            update = null
            status = null
        }
        AlertDialog(
            onDismissRequest = { if (!downloading) close() },
            title = { Text("EmoCut Studio ${item.version} is available") },
            text = {
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    Text("What's new")
                    Spacer(Modifier.height(8.dp))
                    Text(item.notes)
                    Spacer(Modifier.height(12.dp))
                    Text(String.format(Locale.US, "%.1f MB · Your projects stay on your phone.", item.size / 1000000.0))
                    if (downloading) {
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(progress = { progress })
                        Text("Downloading… ${(progress * 100).toInt()}%")
                    }
                    status?.let { Spacer(Modifier.height(10.dp)); Text(it) }
                }
            },
            confirmButton = {
                TextButton(enabled = !downloading, onClick = {
                    downloading = true
                    status = null
                    job = scope.launch {
                        try {
                            val file = ready ?: StudioUpdates.download(context, item) { progress = it }.also { ready = it }
                            if (StudioUpdates.install(context, item, file)) status = "Confirm the update in Android's installer."
                            else status = "Allow installs from EmoCut in Android settings, then return and tap Install update."
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { status = "Update could not be verified or installed. No changes were made. Try again."; ready = null }
                        finally { downloading = false }
                    }
                }) { Text(if (ready == null) "Download update" else "Install update") }
            },
            dismissButton = { TextButton(onClick = { close() }) { Text(if (downloading) "Cancel" else "Later") } },
        )
    } else if (status != null) {
        AlertDialog(
            onDismissRequest = { job?.cancel(); checking = false; status = null },
            title = { Text("App updates") },
            text = { Text(status.orEmpty()) },
            confirmButton = { TextButton(onClick = { job?.cancel(); checking = false; status = null }) { Text(if (checking) "Cancel" else "OK") } },
        )
    }
    return { check(true) }
}
