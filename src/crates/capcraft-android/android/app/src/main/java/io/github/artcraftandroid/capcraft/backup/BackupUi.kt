// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.artcraftandroid.capcraft.core.ProjectSummary
import io.github.artcraftandroid.capcraft.core.validateBackupProject
import io.github.artcraftandroid.capcraft.engine.Threads
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

data class BackupActions(val export: (ProjectSummary) -> Unit, val restore: () -> Unit, val busy: Boolean)

/** SAF handles local provider permissions, no broad storage access or network.
 * Packing/restoring is serialized with engine commands. The progress callback
 * crosses no Compose state boundary; the UI polls its latest value at 10 Hz.
 */
@Composable
fun rememberProjectBackup(onRestored: (String) -> Unit, onMessage: (String) -> Unit): BackupActions {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val latest = remember { AtomicReference(ProjectBackup.Update("Preparing backup",0,0)) }
    var visible by remember { mutableStateOf<ProjectBackup.Update?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var pendingProject by rememberSaveable { mutableStateOf<String?>(null) }
    val restoredCallback by rememberUpdatedState(onRestored)
    val messageCallback by rememberUpdatedState(onMessage)
    val root = remember(context) { File(context.filesDir,"projects") }
    fun execute(uri:Uri, path:String?) {
        if(job?.isActive == true) return
        latest.set(ProjectBackup.Update(if(path==null) "Reading backup" else "Preparing backup",0,0))
        visible=latest.get()
        val folder=File(context.cacheDir,"editable-backups")
        val temp=File(folder,UUID.randomUUID().toString()+".zip")
        val restored=AtomicReference<File?>(null)
        val written=AtomicReference(false)
        val startedWriting=AtomicReference(false)
        job=scope.launch {
            val control=coroutineContext
            val cancelCheck={control.ensureActive()}
            val progress:(ProjectBackup.Update)->Unit={latest.set(it)}
            try {
                withContext(Dispatchers.IO) { require(folder.mkdirs()||folder.isDirectory){"Cannot prepare backup storage"} }
                if(path!=null) {
                    withContext(Threads.commands) {
                        ProjectBackup.export(root,File(path),temp,::validateBackupProject,cancelCheck,progress)
                    }
                    withContext(Dispatchers.IO) {
                        // SAF cannot promise an atomic provider-side rename. Only
                        // open the destination after our complete local ZIP exists.
                        val out=context.contentResolver.openOutputStream(uri,"wt") ?: error("Cannot write the selected document")
                        startedWriting.set(true)
                        out.use{destination->temp.inputStream().use{source->
                            ProjectBackup.copyArchive(source,destination,cancelCheck,progress)
                        }}
                        written.set(true)
                    }
                    messageCallback("Editable backup saved")
                } else {
                    withContext(Dispatchers.IO) {
                        val input=context.contentResolver.openInputStream(uri) ?: error("Cannot read the selected document")
                        input.use{source->temp.outputStream().use{destination->
                            ProjectBackup.copyArchive(source,destination,cancelCheck,progress)
                        }}
                    }
                    withContext(Threads.commands) {
                        restored.set(ProjectBackup.restore(root,temp,::validateBackupProject,cancelCheck,progress))
                    }
                    restored.get()?.let{restoredCallback(it.path)}
                    messageCallback("Backup restored as a new editable project")
                }
            } catch(e:CancellationException) {
                when {
                    restored.get()!=null -> {restoredCallback(restored.get()!!.path);messageCallback("Backup restored as a new editable project")}
                    written.get() -> messageCallback("Editable backup saved")
                    startedWriting.get() -> messageCallback("Backup cancelled. The selected document may be incomplete; remove it before retrying.")
                    else -> messageCallback("Backup cancelled. Your projects are unchanged.")
                }
            } catch(e:Exception) {
                val detail=(e.message?: "Unable to complete backup").take(240)
                messageCallback(if(startedWriting.get()&&!written.get()) "$detail. The selected document may be incomplete." else detail)
            } finally {
                withContext(NonCancellable+Dispatchers.IO){temp.delete()}
                visible=null;job=null
            }
        }
    }
    val saveDocument=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")){uri->
        val project=pendingProject;pendingProject=null
        if(uri!=null&&project!=null)execute(uri,project)
    }
    val openDocument=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)execute(uri,null)
    }
    LaunchedEffect(job) {
        while(job?.isActive==true){visible=latest.get();delay(100)}
    }
    visible?.let{status->
        val fraction=if(status.total>0)(status.completed.toDouble()/status.total).coerceIn(0.0,1.0).toFloat() else null
        AlertDialog(
            onDismissRequest={},
            title={Text(status.stage)},
            text={Column {
                Text("Your editable timeline and its files are being processed offline. Existing projects are not overwritten.")
                Spacer(Modifier.height(16.dp))
                if(fraction==null) LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
                else LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(if(fraction!=null) "${(fraction*100).toInt()}%" else "${status.completed/(1024*1024)} MB processed")
            }},
            confirmButton={TextButton(enabled=job?.isActive==true,onClick={job?.cancel()}){Text("Cancel")}},
        )
    }
    return BackupActions(
        export={project->
            if(job?.isActive!=true&&pendingProject==null){pendingProject=project.path
                try{saveDocument.launch(ProjectBackup.safeTitle(project.name))}
                catch(e:Exception){pendingProject=null;messageCallback("No document provider is available")}
            }
        },
        restore={if(job?.isActive!=true&&pendingProject==null){
            try{openDocument.launch(arrayOf("application/zip","application/x-zip-compressed","application/octet-stream","*/*"))}
            catch(e:Exception){messageCallback("No document provider is available")}
        }},
        busy=visible!=null,
    )
}
