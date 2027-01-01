// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.update

import android.os.SystemClock
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.artcraftandroid.capcraft.R
import io.github.artcraftandroid.capcraft.ui.HomePalette
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val sessionPolicy = UpdateCheckPolicy()

/** Lives only on Home. The editor has no check loop or update dialog. */
@Composable
internal fun rememberUpdatePrompt(): () -> Unit {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var manualRequested by remember { mutableStateOf(false) }
    var foreground by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<UpdateManifest?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var ready by remember { mutableStateOf<File?>(null) }
    var checkJob by remember { mutableStateOf<Job?>(null) }
    var transferJob by remember { mutableStateOf<Job?>(null) }

    fun check(manual: Boolean) {
        if (downloading || update != null || (!manual && status != null)) return
        if (checking) {
            if (manual) { manualRequested = true; status = "Checking for updates…" }
            return
        }
        if (!sessionPolicy.start(SystemClock.elapsedRealtime(), manual)) {
            if (manual) status = "A check is finishing. Try again in a moment."
            return
        }
        checking = true
        manualRequested = manual
        if (manual) status = "Checking for updates…"
        checkJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                val found = StudioUpdates.check(context)
                val showManual = manualRequested
                if (found != null && sessionPolicy.shouldOffer(found.code, SystemClock.elapsedRealtime(), showManual)) {
                    status = null
                    ready = null
                    progress = 0f
                    update = found
                } else if (showManual) status = "You're up to date."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                if (manualRequested) status = "Couldn't connect to the update service. Try again when online."
            } finally {
                checking = false
                manualRequested = false
                sessionPolicy.finish()
            }
        }
    }

    // Cold start, every foreground return, then modest periodic checks only while Home is resumed.
    // The process-local gate coalesces closely spaced resumes and prevents overlapping requests.
    val latestCheck by rememberUpdatedState<(Boolean) -> Unit>({ manual -> check(manual) })
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            foreground = true
            try {
                latestCheck(false)
                while (isActive) {
                    delay(UpdateCheckPolicy.HOME_CHECK_INTERVAL_MS)
                    latestCheck(false)
                }
            } finally { foreground = false }
        }
    }

    val item = update
    if (foreground && item != null) {
        fun close() {
            if (downloading) return
            sessionPolicy.dismiss(item.code, SystemClock.elapsedRealtime())
            ready = null
            update = null
            status = null
        }
        UpdateOfferDialog(
            item = item,
            downloading = downloading,
            progress = progress,
            installReady = ready != null,
            status = status,
            onLater = ::close,
            onCancel = { transferJob?.cancel() },
            onUpdate = {
                if (!downloading) {
                    downloading = true
                    status = null
                    if (ready == null) progress = 0f
                    transferJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        try {
                            val file = ready ?: StudioUpdates.download(context, item) { progress = it }.also { ready = it; progress = 1f }
                            if (StudioUpdates.install(context, item, file)) status = "Confirm Update in Android's installer."
                            else status = context.getString(io.github.artcraftandroid.capcraft.R.string.install_permission_hint)
                        } catch (e: CancellationException) {
                            status = "Download canceled. You can try again."
                            throw e
                        } catch (_: UpdateStorageException) {
                            status = "Not enough free space. Free some storage and retry; Android also needs room to install."
                            ready = null
                        } catch (_: Exception) {
                            status = "Couldn't verify or install the update. Try again."
                            ready = null
                        } finally { downloading = false }
                    }
                }
            },
        )
    } else if (foreground && status != null) {
        fun closeStatus() {
            manualRequested = false
            if (checking) checkJob?.cancel()
            status = null
        }
        Dialog(onDismissRequest = ::closeStatus) {
            Surface(shape = RoundedCornerShape(24.dp), color = HomePalette.Background) {
                Column(Modifier.padding(22.dp)) {
                    Text("App updates", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = HomePalette.Ink)
                    Spacer(Modifier.height(14.dp))
                    if (checking) {
                        LinearProgressIndicator(Modifier.fillMaxWidth(), color = HomePalette.Accent)
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(status.orEmpty(), fontSize = 14.sp, lineHeight = 20.sp, color = HomePalette.Muted)
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = ::closeStatus, modifier = Modifier.align(Alignment.End)) {
                        Text(if (checking) "Cancel" else "OK")
                    }
                }
            }
        }
    }
    return { check(true) }
}

@Composable
private fun UpdateOfferDialog(
    item: UpdateManifest,
    downloading: Boolean,
    progress: Float,
    installReady: Boolean,
    status: String?,
    onLater: () -> Unit,
    onCancel: () -> Unit,
    onUpdate: () -> Unit,
) {
    Dialog(
        onDismissRequest = { if (!downloading) onLater() },
        properties = DialogProperties(dismissOnBackPress = !downloading, dismissOnClickOutside = !downloading),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = HomePalette.Background,
            shadowElevation = 12.dp,
        ) {
            Column {
                Column(
                    Modifier.fillMaxWidth().background(
                        Brush.horizontalGradient(listOf(Color(0xFF2448A7), Color(0xFF087B98)))
                    ).padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(50.dp).clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(painterResource(R.drawable.ic_emocut_mark), contentDescription = null, modifier = Modifier.size(38.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("EMOCUT STUDIO", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp,
                                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text("New update", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    // The version is never part of the heading or allowed to wrap in a badge.
                    // At narrow widths or large font scales, give the full version its own row.
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val size = String.format(Locale.US, "%.1f MB", item.size / 1000000.0)
                        val effectiveWidth = maxWidth.value / LocalDensity.current.fontScale
                        if (effectiveWidth < 212f) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                HeaderBadge("v${item.version}")
                                HeaderBadge(size)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HeaderBadge("v${item.version}", Modifier.weight(1f, fill = false))
                                HeaderBadge(size)
                            }
                        }
                    }
                }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Text("What's new", color = HomePalette.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.fillMaxWidth().heightIn(max = 156.dp).verticalScroll(rememberScrollState())) {
                        Text(item.notes, color = HomePalette.Muted, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                    if (downloading || status != null) {
                        Spacer(Modifier.height(14.dp))
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(HomePalette.Tile).padding(12.dp)) {
                            if (downloading) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (progress >= 1f || installReady) "Verifying update…" else "Downloading update",
                                        fontSize = 13.sp, color = HomePalette.Ink, modifier = Modifier.weight(1f),
                                    )
                                    Text("${(progress.coerceIn(0f, 1f) * 100).toInt()}%", fontSize = 13.sp, color = HomePalette.Accent, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                    color = HomePalette.Accent,
                                    trackColor = HomePalette.Divider,
                                )
                                if (progress < 1f && !installReady) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        String.format(Locale.US, "%.1f of %.1f MB", progress.coerceIn(0f, 1f) * item.size / 1000000.0, item.size / 1000000.0),
                                        fontSize = 11.sp, color = HomePalette.Muted,
                                    )
                                }
                            }
                            status?.let {
                                if (downloading) Spacer(Modifier.height(8.dp))
                                Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = HomePalette.Muted)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (downloading) {
                        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), shape = RoundedCornerShape(13.dp)) { Text(if (progress >= 1f || installReady) "Cancel" else "Cancel download") }
                    } else {
                        Button(onClick = onUpdate, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(13.dp), colors = ButtonDefaults.buttonColors(containerColor = HomePalette.Accent, contentColor = Color.White)) {
                            Text(if (installReady) "Install update" else if (status != null) "Try again" else "Update now", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Spacer(Modifier.height(3.dp))
                        TextButton(onClick = onLater, modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)) { Text("Later", color = HomePalette.Muted) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderBadge(label: String, modifier: Modifier = Modifier) {
    Text(
        label,
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 5.dp),
        color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium,
        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
    )
}
