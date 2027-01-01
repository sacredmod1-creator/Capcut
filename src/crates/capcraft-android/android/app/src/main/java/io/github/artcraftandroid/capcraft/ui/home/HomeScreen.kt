package io.github.artcraftandroid.capcraft.ui.home

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.artcraftandroid.capcraft.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.capcraft.core.ProjectSummary
import io.github.artcraftandroid.capcraft.core.createProject
import io.github.artcraftandroid.capcraft.core.deleteProject
import io.github.artcraftandroid.capcraft.core.listTrash
import io.github.artcraftandroid.capcraft.core.restoreProject
import io.github.artcraftandroid.capcraft.core.trashProject
import io.github.artcraftandroid.capcraft.core.duplicateProject
import io.github.artcraftandroid.capcraft.core.listProjects
import io.github.artcraftandroid.capcraft.core.renameProject
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.engine.clock
import io.github.artcraftandroid.capcraft.engine.userMessage
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.HomePalette
import io.github.artcraftandroid.capcraft.ui.CapCraftHomeTheme
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.common.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Light home surfaces and navy ink. Editing and media picker remain dark. */
private class HomeColors(
    val Background: Color,
    val Ink: Color,
    /** A glyph on an [Ink] square. */
    val OnInk: Color,
    val Muted: Color,
    val Hairline: Color,
    val Tile: Color,
    /** The create cards over the picture. */
    val Card: Color,
    /** Sheets and dialogs over the tabs. */
    val Sheet: Color,
    /** Text fields and Cancel buttons. */
    val Field: Color,
    /** The handle at the top of a sheet. */
    val Grabber: Color,
    /** Tick rings, the clear button and small rules. */
    val Ring: Color,
    /** The card at the end of the recent strip. */
    val More: Color,
    /** Round tool buttons. */
    val Round: Color,
)

/** The daylight home stays bright independently from the device's editor appearance. */
private val Home = HomeColors(
    Background = HomePalette.Background,
    Ink = HomePalette.Ink,
    OnInk = Color.White,
    Muted = HomePalette.Muted,
    Hairline = HomePalette.Divider,
    Tile = HomePalette.Tile,
    Card = HomePalette.Card,
    Sheet = HomePalette.Background,
    Field = HomePalette.Field,
    Grabber = HomePalette.Grabber,
    Ring = HomePalette.Ring,
    More = HomePalette.More,
    Round = HomePalette.Round,
)

@Composable
@ReadOnlyComposable
private fun ink(size: Float, weight: FontWeight = FontWeight.Normal, color: Color = Home.Ink) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight)

/** A new project's title: the date and a count for the day, as phone editors name new drafts ("1016-02"). */
private fun newProjectName(existing: List<ProjectSummary>): String {
    val day = SimpleDateFormat("MMdd", Locale.US).format(Date())
    val used = existing.mapNotNull { Regex("^$day-(\\d+)$").find(it.name)?.groupValues?.get(1)?.toIntOrNull() }
    return "%s-%02d".format(Locale.US, day, (used.maxOrNull() ?: 0) + 1)
}

/** A home shortcut: the tool that opens on the media picked for it. */
private class Shortcut(val id: String, val label: String, val icon: ImageVector, val videoOnly: Boolean = true)

/**
 * The home tools, in the order the reference lists the ones that work on the phone alone. Shoot and
 * record hands over to the phone's camera; Audio tools opens a list of its own.
 */
private val SHORTCUTS = listOf(
    Shortcut("autocut", "AutoCut", LucideIcons.Clapperboard, videoOnly = false),
    Shortcut("retouch", "Retouch", LucideIcons.Smile, videoOnly = false),
    Shortcut("phototools", "Photo tools", LucideIcons.Image, videoOnly = false),
    Shortcut("camera", "Camera", LucideIcons.Camera),
    Shortcut("enhance", "Enhance quality", LucideIcons.WandSparkles, videoOnly = false),
    Shortcut("cover", "Cover maker", LucideIcons.ImagePlay),
    Shortcut("captions", "Auto captions", LucideIcons.Captions),
    Shortcut("removebg", "Remove background", LucideIcons.UserRoundX, videoOnly = false),
    Shortcut("speed", "Adjust speed", LucideIcons.Gauge),
    Shortcut("audiotools", "Audio tools", LucideIcons.AudioLines),
)

private val HOME_TOOLS = listOf(
    SHORTCUTS.first { it.id == "autocut" },
    SHORTCUTS.first { it.id == "retouch" },
    SHORTCUTS.first { it.id == "enhance" },
    SHORTCUTS.first { it.id == "captions" },
    Shortcut("photo", "Photo editor", LucideIcons.Image, videoOnly = false),
    SHORTCUTS.first { it.id == "removebg" },
    SHORTCUTS.first { it.id == "camera" },
    Shortcut("alltools", "All tools", LucideIcons.LayoutTemplate, videoOnly = false),
)
private val STUDIO_TOOLS = SHORTCUTS.filter { it.id in setOf("autocut", "retouch", "enhance", "captions", "removebg", "audiotools") }

/** Photo tools' list: each a tool, with what it does in a line. */
private val PHOTO_TOOLS = listOf(
    Triple("collage", "Collage", "Lay two to nine photos or videos out together."),
    Triple("lighting", "Smart lighting", "Brighten a dark photo in one tap."),
    Triple("framecapture", "Frame capture", "Keep a still from a video as a photo."),
)

/** Audio tools' list: each a tool the picked video opens on, with what it does in a line. */
private val AUDIO_TOOLS = listOf(
    Triple("record", "Record", "Speak over a video as it plays."),
    Triple("noise", "Reduce noise", "Quiet the hiss and hum behind a voice."),
    Triple("enhancevoice", "Enhance voice", "Make a voice clearer and closer."),
    Triple("extract", "Extract audio", "Take a video's sound out as a clip of its own."),
)

@Composable
fun HomeScreen(
    shared: List<Uri>,
    consumeShared: () -> Unit,
    open: (path: String, incoming: List<Uri>, then: String?) -> Unit,
) = CapCraftHomeTheme {
    val checkUpdates = io.github.artcraftandroid.capcraft.update.rememberUpdatePrompt()
    val scope = rememberCoroutineScope()
    var projects by remember { mutableStateOf<List<ProjectSummary>?>(null) }
    var refresh by remember { mutableStateOf(0) }
    var menuFor by remember { mutableStateOf<ProjectSummary?>(null) }
    var renaming by remember { mutableStateOf<ProjectSummary?>(null) }
    var deleting by remember { mutableStateOf<ProjectSummary?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var legalInfo by remember { mutableStateOf(false) }
    var about by remember { mutableStateOf(false) }
    /** 0 Edit, 1 Projects, 2 Me, 3 Templates, 4 AI Studio. */
    var tab by remember { mutableIntStateOf(0) }
    var searching by remember { mutableStateOf(false) }
    /** Projects ticked in Select; null when not selecting. */
    var managing by remember { mutableStateOf<Set<String>?>(null) }
    var deletingMany by remember { mutableStateOf(false) }
    /** The trash: projects deleted in the last thirty days. */
    var trash by remember { mutableStateOf<List<ProjectSummary>?>(null) }
    var showingTrash by remember { mutableStateOf(false) }
    var trashMenu by remember { mutableStateOf<ProjectSummary?>(null) }
    var purging by remember { mutableStateOf<ProjectSummary?>(null) }

    val backup = io.github.artcraftandroid.capcraft.backup.rememberProjectBackup(
        onRestored = { refresh++; tab = 1; showingTrash = false; searching = false; managing = null },
        onMessage = { message = it },
    )

    fun edit(path: String, incoming: List<Uri>, then: String?) {
        open(path, incoming, then)
    }

    LaunchedEffect(refresh) {
        projects = withContext(Threads.commands) { runCatching { listProjects() }.getOrDefault(emptyList()) }
        trash = withContext(Threads.commands) { runCatching { listTrash() }.getOrDefault(emptyList()) }
    }

    // Light Home system bars, restored to dark when the editor takes over.
    // The dark MediaPicker overlay manages its own system bars.
    val activity = LocalContext.current as? ComponentActivity
    DisposableEffect(activity, tab) {
        activity?.enableEdgeToEdge(
            statusBarStyle = if (tab == 0) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
        )
        onDispose {
            activity?.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
                navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            )
        }
    }

    /** The tool the next picked media is for (a shortcut), or null for a plain new project. */
    var tool by remember { mutableStateOf<String?>(null) }

    fun startProject(uris: List<Uri>, then: String?) {
        if (uris.isEmpty()) return
        scope.launch {
            runCatching {
                withContext(Threads.commands) {
                    val existing = projects ?: runCatching { listProjects() }.getOrDefault(emptyList())
                    createProject(newProjectName(existing), 1080u, 1920u, 30u)
                }
            }.onSuccess { edit(it.path, uris, then) }
                .onFailure { message = it.userMessage }
        }
    }

    // Files shared to the app become a project of their own.
    LaunchedEffect(shared) {
        if (shared.isNotEmpty()) {
            val uris = shared
            consumeShared()
            // shared files open plainly, whatever shortcut was last begun
            startProject(uris, null)
        }
    }

    /** The media picker for a new project; the shortcut belongs to this pick only, a cancelled pick forgets it. */
    fun pick(kinds: io.github.artcraftandroid.capcraft.ui.common.MediaKinds) =
        io.github.artcraftandroid.capcraft.ui.common.MediaPick.open(kinds, multiple = true, onCancel = { tool = null }) { uris ->
            val then = tool
            tool = null
            startProject(uris, then)
        }
    fun newVideo() = pick(io.github.artcraftandroid.capcraft.ui.common.MediaKinds.BOTH)
    fun shortcut(id: String, videoOnly: Boolean) {
        tool = id
        pick(if (videoOnly) io.github.artcraftandroid.capcraft.ui.common.MediaKinds.VIDEO else io.github.artcraftandroid.capcraft.ui.common.MediaKinds.BOTH)
    }

    var templatePick by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var audioTools by remember { mutableStateOf(false) }
    var photoTools by remember { mutableStateOf(false) }
    var allTools by remember { mutableStateOf(false) }
    // Shoot and record: the phone's camera records into our cache, and what it records starts a project
    val homeContext = LocalContext.current
    var capture by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { recorded ->
        val uri = capture
        capture = null
        if (recorded && uri != null) startProject(listOf(uri), null)
    }
    fun shoot() {
        val folder = java.io.File(homeContext.cacheDir, "captures").apply { mkdirs() }
        val file = java.io.File(folder, "capture-${System.currentTimeMillis()}.mp4")
        val uri = androidx.core.content.FileProvider.getUriForFile(homeContext, homeContext.packageName + ".files", file)
        capture = uri
        runCatching { camera.launch(uri) }.onFailure {
            capture = null
            message = "There is no camera app to record with"
        }
    }

    fun photoEditor() {
        tool = "photo"
        io.github.artcraftandroid.capcraft.ui.common.MediaPick.open(
            io.github.artcraftandroid.capcraft.ui.common.MediaKinds.IMAGE,
            multiple = false,
            onCancel = { tool = null },
            onCollage = { uris -> tool = null; startProject(uris, "collage") },
        ) { uris -> tool = null; startProject(uris, "photo") }
    }
    fun runShortcut(s: Shortcut) {
        when (s.id) {
            "camera" -> shoot()
            "audiotools" -> audioTools = true
            "phototools" -> photoTools = true
            "photo" -> photoEditor()
            "alltools" -> allTools = true
            else -> shortcut(s.id, s.videoOnly)
        }
    }

    androidx.activity.compose.BackHandler(enabled = tab != 0 || managing != null || searching) {
        when {
            managing != null -> managing = null
            searching -> searching = false
            else -> tab = 0
        }
    }

    Box(Modifier.fillMaxSize().background(Home.Background)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> EditTab(
                        projects = projects.orEmpty(),
                        onNewVideo = ::newVideo,
                        onShortcut = ::runShortcut,
                        onMenu = { menuFor = it },
                        onOpen = { edit(it.path, emptyList(), null) },
                        onAllProjects = { tab = 1 },
                        onSearch = { tab = 1; searching = true },
                    )
                    1 -> ProjectsTab(
                        projects = projects,
                        searching = searching,
                        onSearching = { searching = it },
                        managing = managing,
                        onManaging = { managing = it },
                        onOpen = { edit(it.path, emptyList(), null) },
                        onMenu = { menuFor = it },
                        onCreate = ::newVideo,
                        onRestoreBackup = backup.restore,
                        trash = trash,
                        showingTrash = showingTrash,
                        onShowTrash = { showingTrash = it; managing = null },
                        onTrashMenu = { trashMenu = it },
                    )
                    3 -> io.github.artcraftandroid.capcraft.templates.CreatorTemplateHub(onUse = { templatePick = it }, onOpenCreator = { tab = 1 })
                    4 -> StudioTab(onShortcut = ::runShortcut, onProjects = { tab = 1 })
                    else -> MeTab(onAbout = { about = true }, onCleared = { message = it }, onUpdates = checkUpdates)
                }
            }
            val picked = managing
            if (picked != null && tab == 1) {
                SelectBar(
                    all = picked.size == projects.orEmpty().size,
                    count = picked.size,
                    onAll = { managing = if (picked.size == projects.orEmpty().size) emptySet() else projects.orEmpty().map { it.path }.toSet() },
                    onDelete = { deletingMany = true },
                )
            } else {
                BottomBar(tab) {
                    tab = it
                    searching = false
                }
            }
        }

        templatePick?.let { recipe ->
            io.github.artcraftandroid.capcraft.templates.FillTemplateDialog(recipe, onDismiss = { templatePick = null }) { uris, argument ->
                templatePick = null
                startProject(uris, argument)
            }
        }
        if (allTools) AllToolsSheet(onClose = { allTools = false }, onTool = { choice ->
            allTools = false
            runShortcut(choice)
        })
        if (audioTools) {
            ToolsSheet("Audio tools", AUDIO_TOOLS, onClose = { audioTools = false }) { id ->
                audioTools = false
                shortcut(id, videoOnly = true)
            }
        }
        if (photoTools) {
            ToolsSheet("Photo tools", PHOTO_TOOLS, onClose = { photoTools = false }) { id ->
                photoTools = false
                val kinds = when (id) {
                    "collage" -> io.github.artcraftandroid.capcraft.ui.common.MediaKinds.BOTH
                    "lighting" -> io.github.artcraftandroid.capcraft.ui.common.MediaKinds.IMAGE
                    else -> io.github.artcraftandroid.capcraft.ui.common.MediaKinds.VIDEO
                }
                io.github.artcraftandroid.capcraft.ui.common.MediaPick.open(kinds, multiple = id == "collage", onCancel = {}) { uris ->
                    startProject(uris.take(9), id)
                }
            }
        }

        if (deletingMany) {
            val picked = managing.orEmpty()
            HomeConfirm(
                text = "Move ${picked.size} project${if (picked.size == 1) "" else "s"} to the Trash? They're kept there for 30 days.",
                confirm = "Move",
                onDismiss = { deletingMany = false },
            ) {
                deletingMany = false
                managing = null
                scope.launch {
                    withContext(Threads.commands) { picked.forEach { runCatching { trashProject(it) } } }
                    message = "Moved to the Trash"
                    refresh++
                }
            }
        }
        menuFor?.let { p ->
            ProjectSheet(
                p,
                onDismiss = { menuFor = null },
                onRename = { menuFor = null; renaming = p },
                onDuplicate = {
                    menuFor = null
                    scope.launch {
                        runCatching { withContext(Threads.commands) { duplicateProject(p.path, p.name) } }
                            .onFailure { message = it.userMessage }
                        refresh++
                    }
                },
                onBackup = { menuFor = null; backup.export(p) },
                onDelete = { menuFor = null; deleting = p },
            )
        }
        renaming?.let { p ->
            RenameSheet(p.name, onDismiss = { renaming = null }) { name ->
                renaming = null
                scope.launch {
                    runCatching { withContext(Threads.commands) { renameProject(p.path, name) } }
                        .onFailure { message = it.userMessage }
                    refresh++
                }
            }
        }
        deleting?.let { p ->
            HomeConfirm(
                text = "Move this project to the Trash? It's kept there for 30 days.",
                confirm = "Move",
                onDismiss = { deleting = null },
            ) {
                deleting = null
                scope.launch {
                    runCatching { withContext(Threads.commands) { trashProject(p.path) } }
                        .onSuccess { message = "Moved to the Trash" }
                        .onFailure { message = it.userMessage }
                    refresh++
                }
            }
        }
        trashMenu?.let { p ->
            TrashSheet(
                p,
                onDismiss = { trashMenu = null },
                onRestore = {
                    trashMenu = null
                    scope.launch {
                        runCatching { withContext(Threads.commands) { restoreProject(p.path) } }
                            .onSuccess { message = "Restored" }
                            .onFailure { message = it.userMessage }
                        refresh++
                    }
                },
                onDelete = { trashMenu = null; purging = p },
            )
        }
        purging?.let { p ->
            HomeConfirm(
                text = "Delete this project for good? This can't be undone.",
                confirm = "Delete",
                onDismiss = { purging = null },
            ) {
                purging = null
                scope.launch {
                    runCatching { withContext(Threads.commands) { deleteProject(p.path) } }
                        .onFailure { message = it.userMessage }
                    refresh++
                }
            }
        }
        if (legalInfo) LegalInformation(onBack = { legalInfo = false })
        else if (about) AboutScreen(onBack = { about = false }, onLegalInfo = { legalInfo = true })
        Toast(message) { message = null }
    }
}

// ── Edit ──

@Composable
private fun EditTab(
    projects: List<ProjectSummary>,
    onNewVideo: () -> Unit,
    onShortcut: (Shortcut) -> Unit,
    onMenu: (ProjectSummary) -> Unit,
    onOpen: (ProjectSummary) -> Unit,
    onAllProjects: () -> Unit,
    onSearch: () -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(HomePalette.HeroTop, HomePalette.HeroRight))).statusBarsPadding().background(Home.Background), contentPadding = PaddingValues(bottom = 16.dp)) {
        item(key = "hero-tools") {
            // One continuous, static blue/periwinkle field behind the approved B portrait and tools.
            // White fades in below the photo; there is no rectangular photo background.
            Column(Modifier.fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(HomePalette.HeroTop, HomePalette.HeroRight)))
                .background(Brush.verticalGradient(
                    0f to Color.Transparent, .31f to Color.Transparent,
                    .64f to HomePalette.HeroFade.copy(alpha = .55f),
                    1f to Home.Background))) {
                HomeHero(onNewVideo, onSearch)
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp)) {
                    HOME_TOOLS.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { tool ->
                                HomeToolTile(tool, Modifier.weight(1f)) { onShortcut(tool) }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
        item(key = "projects-header") {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Projects", style = ink(18f, FontWeight.Bold), modifier = Modifier.weight(1f))
                Text("View all", style = ink(13f, FontWeight.Medium, HomePalette.Accent), modifier = Modifier.clickable(onClick = onAllProjects).padding(10.dp))
            }
        }
        if (projects.isEmpty()) item(key = "projects-empty") {
            Column(Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(12.dp)).background(Home.Tile).padding(18.dp)) {
                Text("No drafts yet", style = ink(15f, FontWeight.SemiBold))
                Spacer(Modifier.height(5.dp))
                Text("Select New project to import photos or videos from your phone.", style = ink(13f, color = Home.Muted))
            }
        }
        items(projects.take(12), key = { it.path }) { p ->
            ProjectRow(p, ticked = null, onOpen = { onOpen(p) }, onMenu = { onMenu(p) })
        }
    }
}

/** One pre-packaged licensed photo, decoded at most once off the composition thread.
 * No runtime image generation, networking, blur, or device-library access.
 */
private object HeroPortrait {
    private const val MAX_SIDE = 768
    @Volatile private var bitmap: android.graphics.Bitmap? = null
    fun peek(): android.graphics.Bitmap? = bitmap
    @Synchronized fun load(context: android.content.Context): android.graphics.Bitmap? {
        bitmap?.let { return it }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true; inScaled = false }
            BitmapFactory.decodeResource(context.resources, io.github.artcraftandroid.capcraft.R.drawable.home_hero_portrait, bounds)
            if(bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while(maxOf(bounds.outWidth, bounds.outHeight).toLong() > MAX_SIDE.toLong() * sample && sample < (1 shl 24)) sample *= 2
            BitmapFactory.decodeResource(context.resources, io.github.artcraftandroid.capcraft.R.drawable.home_hero_portrait,
                BitmapFactory.Options().apply { inScaled = false; inSampleSize = sample })?.also { bitmap = it }
        }.getOrNull()
    }
}

@Composable
private fun HomeHero(onNewVideo: () -> Unit, onSearch: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val portrait by produceState<android.graphics.Bitmap?>(HeroPortrait.peek(), context) {
        value = withContext(Threads.thumbnails) { HeroPortrait.load(context) }
    }
    // The user selected B: preserve its authentic transparent photographic subject.
    // Crop only the lower original torso at the CTA edge, not the face or hair.
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(204.dp)) {
            Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(.415f).fillMaxHeight()) {
                portrait?.let {
                    Image(remember(it) { it.asImageBitmap() }, contentDescription = null,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopEnd)
                }
            }
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(.55f).padding(start=14.dp, end=4.dp, bottom=16.dp),
                verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text("Motion studio", style = ink(12f, FontWeight.Medium, HomePalette.HeroCaption))
                Text("Make it move.", style = ink(18f, FontWeight.Bold, HomePalette.HeroCaption), maxLines = 2)
            }
            Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(18.dp)).background(HomePalette.HeroNav).padding(horizontal = 13.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.app_name), style = ink(12f, FontWeight.Bold, HomePalette.HeroCaption))
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(44.dp).clickable(onClick = onSearch), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(HomePalette.HeroNav), contentAlignment = Alignment.Center) {
                        Glyph(LucideIcons.Search, HomePalette.HeroCaption, size = 17.dp, description = "Search projects")
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 6.dp)
                .heightIn(min = 100.dp).clip(RoundedCornerShape(15.dp))
                .background(Brush.horizontalGradient(listOf(HomePalette.ActionFill, HomePalette.HeroActionEnd)))
                .clickable(onClick = onNewVideo).padding(18.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(HomePalette.ActionInk), contentAlignment = Alignment.Center) {
                Glyph(LucideIcons.Plus, Color.White, size = 20.dp)
            }
            Spacer(Modifier.width(10.dp))
            Text("New project", style = ink(20f, FontWeight.Bold, HomePalette.ActionInk))
        }
    }
}

@Composable
private fun HomeToolTile(tool: Shortcut, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.heightIn(min = 76.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(12.dp)).background(Home.Card.copy(alpha=.93f)), contentAlignment = Alignment.Center) {
            Glyph(tool.icon, Home.Ink, size = 22.dp)
        }
        Spacer(Modifier.height(4.dp))
        Text(tool.label, style = ink(11.5f, FontWeight.Medium), maxLines = 3, overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 2.dp))
    }
}

/** A real fifth home tab, routing to existing media inputs and editor tools. */
@Composable
private fun StudioTab(onShortcut: (Shortcut) -> Unit, onProjects: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("AI Studio", style = ink(24f, FontWeight.Bold))
                Text("Start with a photo or video. Tools work in the editor.", style = ink(14f, color = Home.Muted))
            }
        }
        items(STUDIO_TOOLS, key = { it.id }) { s ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Home.Tile).clickable { onShortcut(s) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Glyph(s.icon, HomePalette.Accent, size = 24.dp)
                Spacer(Modifier.width(12.dp))
                Text(s.label, style = ink(16f, FontWeight.SemiBold), modifier = Modifier.weight(1f))
                Glyph(LucideIcons.ChevronRight, Home.Muted, size = 18.dp)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(HomePalette.More).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("AI connection", style = ink(16f, FontWeight.SemiBold))
                Text("Open a project first, then choose the editor's AI Studio to connect or use Smart Edit.", style = ink(13f, color = Home.Muted))
                Text("Open projects", style = ink(14f, FontWeight.SemiBold, HomePalette.Accent), modifier = Modifier.clickable(onClick = onProjects).padding(vertical=8.dp))
            }
        }
    }
}

@Composable
private fun AllToolsSheet(onClose: () -> Unit, onTool: (Shortcut) -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onClose)
    val tools = remember { listOf(HOME_TOOLS.first { it.id == "photo" }) + SHORTCUTS }
    Column(Modifier.fillMaxSize().background(Home.Background)
        .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}
        .statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min=56.dp).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clickable(onClick=onClose),contentAlignment=Alignment.Center) {
                Glyph(LucideIcons.ChevronLeft, Home.Ink, description="Back", size=24.dp)
            }
            Text("All tools",style=ink(22f,FontWeight.Bold))
        }
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            items(tools,key={it.id}){ s ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Home.Tile).clickable{onTool(s)}.padding(14.dp),
                    verticalAlignment=Alignment.CenterVertically){
                    Glyph(s.icon,HomePalette.Accent,size=22.dp)
                    Spacer(Modifier.width(12.dp));Text(s.label,style=ink(15f,FontWeight.Medium),modifier=Modifier.weight(1f))
                    Glyph(LucideIcons.ChevronRight,Home.Muted,size=18.dp)
                }
            }
        }
    }
}

/**
 * Audio tools: a frosted page over Home, its tools listed at the foot with a line each, and a round
 * button to close it, as the reference shows its own.
 */
@Composable
private fun ToolsSheet(title: String, tools: List<Triple<String, String, String>>, onClose: () -> Unit, onTool: (String) -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onClose)
    Box(
        Modifier.fillMaxSize()
            .background(Home.Background)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
    ) {
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
            Text(title, style = ink(22f, FontWeight.Bold))
            Spacer(Modifier.height(18.dp))
            tools.forEach { (id, name, line) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onTool(id) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(52.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Home.Round), contentAlignment = Alignment.Center) {
                        Glyph(
                            when (id) {
                                "record" -> LucideIcons.Mic
                                "noise" -> LucideIcons.AudioWaveform
                                "enhancevoice" -> LucideIcons.MicVocal
                                "collage" -> LucideIcons.LayoutTemplate
                                "lighting" -> LucideIcons.Lightbulb
                                "framecapture" -> LucideIcons.ImagePlay
                                else -> LucideIcons.AudioLines
                            },
                            Home.Ink,
                            size = 22.dp,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(name, style = ink(16f, FontWeight.Medium))
                        Text(line, style = ink(13f, color = Home.Muted))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier.size(52.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Home.Round).clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { Glyph(LucideIcons.X, Home.Ink, size = 20.dp, description = "Close") }
        }
    }
}

/** Recent/project/menu covers share a bounded cache, not duplicate full decodes.
 * All file and decode work runs on the thumbnail worker. Never recycle an evicted bitmap
 * still displayed by Compose; the GC releases it when the last view is gone.
 */
private object ProjectCoverCache {
    private const val MAX_SIDE = 256
    private val cache = object : android.util.LruCache<String, android.graphics.Bitmap>(8 shl 20) {
        override fun sizeOf(key: String, value: android.graphics.Bitmap): Int = value.allocationByteCount
    }

    @Synchronized fun load(path: String, modified: Long): android.graphics.Bitmap? {
        val key = "$path|$modified"
        cache.get(key)?.let { return it }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest.toLong() > MAX_SIDE.toLong() * sample && sample < (1 shl 24)) sample *= 2
            val bitmap = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
            val side = maxOf(bitmap.width, bitmap.height)
            val tile = if (side > MAX_SIDE) {
                val w = (bitmap.width.toLong() * MAX_SIDE / side).toInt().coerceAtLeast(1)
                val h = (bitmap.height.toLong() * MAX_SIDE / side).toInt().coerceAtLeast(1)
                android.graphics.Bitmap.createScaledBitmap(bitmap, w, h, true).also { if(it !== bitmap) bitmap.recycle() }
            } else bitmap
            cache.put(key, tile)
            tile
        }.getOrNull()
    }
    @Synchronized fun clear() = cache.evictAll()
}

@Composable
private fun rememberCover(p: ProjectSummary): android.graphics.Bitmap? {
    val picture = remember(p.cover, p.modifiedMs) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(p.cover, p.modifiedMs) {
        picture.value = p.cover?.let { path ->
            withContext(Threads.thumbnails) { ProjectCoverCache.load(path, p.modifiedMs) }
        }
    }
    return picture.value
}

// ── Projects ──

@Composable
private fun ProjectsTab(
    projects: List<ProjectSummary>?,
    searching: Boolean,
    onSearching: (Boolean) -> Unit,
    managing: Set<String>?,
    onManaging: (Set<String>?) -> Unit,
    onOpen: (ProjectSummary) -> Unit,
    onMenu: (ProjectSummary) -> Unit,
    onCreate: () -> Unit,
    onRestoreBackup: () -> Unit,
    trash: List<ProjectSummary>?,
    showingTrash: Boolean,
    onShowTrash: (Boolean) -> Unit,
    onTrashMenu: (ProjectSummary) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    // All, Video and Photo, as the reference's chips sort its projects
    var kind by remember { mutableIntStateOf(0) }
    val photoPaths by produceState<Set<String>?>(null, projects) {
        value = null
        value = withContext(Threads.thumbnails) { projects.orEmpty().filter(::isPhoto).map { it.path }.toSet() }
    }
    val shown = remember(projects, kind, searching, query, photoPaths) { projects?.let { list ->
        val sorted = when (kind) {
            1 -> if(photoPaths == null) return@let null else list.filter { it.path !in photoPaths.orEmpty() }
            2 -> if(photoPaths == null) return@let null else list.filter { it.path in photoPaths.orEmpty() }
            else -> list
        }
        if (searching && query.isNotBlank()) sorted.filter { it.name.contains(query.trim(), ignoreCase = true) } else sorted
    } }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (searching) {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                    Row(
                        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(8.dp)).background(Home.Tile).padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(LucideIcons.Search, Home.Muted, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) Text("Search projects", style = ink(15f, color = Home.Muted))
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = ink(15f),
                                cursorBrush = SolidColor(HomePalette.Accent),
                                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                            )
                        }
                    }
                    Text(
                        "Cancel",
                        style = ink(15f),
                        modifier = Modifier.clickable { query = ""; onSearching(false) }.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                } else {
                    Text("Projects", style = ink(22f, FontWeight.Bold), modifier = Modifier.weight(1f))
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable { onSearching(true) }, contentAlignment = Alignment.Center) {
                        Glyph(LucideIcons.Search, Home.Ink, size = 24.dp, description = "Search projects")
                    }
                }
            }
            if(!searching && !showingTrash && managing == null) {
                Row(Modifier.fillMaxWidth().padding(horizontal=16.dp, vertical=6.dp)
                    .clip(RoundedCornerShape(10.dp)).background(Home.Tile).clickable(onClick=onRestoreBackup).padding(12.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Glyph(LucideIcons.Upload, HomePalette.Accent, size=20.dp)
                    Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)) {
                        Text("Restore editable backup", style=ink(14f,FontWeight.SemiBold))
                        Text("Open an EmoCut project archive from your device", style=ink(12f,color=Home.Muted))
                    }
                    Glyph(LucideIcons.ChevronRight, Home.Muted, size=18.dp)
                }
            }
            // the shelves along the top, as the reference has its Local and Trash
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                listOf("Local" to false, "Trash" to true).forEach { (label, isTrash) ->
                    val on = showingTrash == isTrash
                    Column(
                        Modifier.clickable { onShowTrash(isTrash) }.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(label, style = ink(15f, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) Home.Ink else Home.Muted))
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.size(28.dp, 2.dp).background(if (on) Home.Ink else Color.Transparent))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Home.Hairline))
            if (showingTrash) {
                Text(
                    "Projects here are deleted for good after 30 days.",
                    style = ink(13f, color = Home.Muted),
                    modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp),
                )
                val bin = trash
                when {
                    bin == null -> Unit
                    bin.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 96.dp), contentAlignment = Alignment.Center) {
                        Text("The Trash is empty", style = ink(14f, color = Home.Muted))
                    }
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        items(bin, key = { it.path }) { p -> ProjectRow(p, ticked = null, onOpen = { onTrashMenu(p) }, onMenu = { onTrashMenu(p) }) }
                    }
                }
                return@Column
            }
            if (!projects.isNullOrEmpty()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Video", "Photo").forEachIndexed { i, name ->
                        Box(
                            Modifier.height(34.dp).clip(RoundedCornerShape(8.dp))
                                .border(if (i == kind) 1.5.dp else 1.dp, if (i == kind) Home.Ink else Home.Hairline, RoundedCornerShape(8.dp))
                                .clickable { kind = i }.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(name, style = ink(14f, if (i == kind) FontWeight.Medium else FontWeight.Normal)) }
                    }
                }
                val count = shown?.size ?: projects.size
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$count project${if (count == 1) "" else "s"}", style = ink(16f, FontWeight.Medium), modifier = Modifier.weight(1f))
                    Text(
                        if (managing == null) "Select" else "Done",
                        style = ink(15f, color = Home.Muted),
                        modifier = Modifier.clickable { onManaging(if (managing == null) emptySet() else null) }.padding(8.dp),
                    )
                }
            }
            when {
                shown == null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = HomePalette.Accent, modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                }
                shown.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 96.dp), contentAlignment = Alignment.Center) {
                    Text(if (searching && query.isNotBlank()) "No projects found" else "No projects yet", style = ink(14f, color = Home.Muted))
                }
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(shown, key = { it.path }) { p ->
                        ProjectRow(
                            p,
                            ticked = managing?.contains(p.path),
                            onOpen = {
                                val m = managing
                                if (m != null) onManaging(if (p.path in m) m - p.path else m + p.path) else onOpen(p)
                            },
                            onMenu = { onMenu(p) },
                        )
                    }
                }
            }
        }
        if (managing == null && !showingTrash) {
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(HomePalette.ActionFill)
                    .clickable(onClick = onCreate)
                    .padding(start = 14.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                    Glyph(LucideIcons.Plus, HomePalette.ActionInk, size = 16.dp)
                }
                Spacer(Modifier.width(8.dp))
                Text("Create", style = ink(17f, FontWeight.Medium, HomePalette.ActionInk))
            }
        }
    }
}

/** Whether [p] was made as a photo (Edit photo, Smart lighting, a collage of photos). */
private fun isPhoto(p: ProjectSummary) = java.io.File(p.path, io.github.artcraftandroid.capcraft.ui.editor.PHOTO_MARK).exists()

@Composable
private fun rememberIsPhoto(p: ProjectSummary): Boolean {
    val result by produceState(false, p.path, p.modifiedMs) {
        value = withContext(Threads.thumbnails) { isPhoto(p) }
    }
    return result
}

@Composable
private fun ProjectRow(p: ProjectSummary, ticked: Boolean?, onOpen: () -> Unit, onMenu: () -> Unit) {
    val cover = rememberCover(p)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(74.dp).clip(RoundedCornerShape(6.dp)).background(Home.Tile), contentAlignment = Alignment.Center) {
            if (cover != null) {
                Image(remember(cover) { cover.asImageBitmap() }, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Glyph(LucideIcons.Film, Home.Muted, size = 24.dp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.name.ifBlank { "Untitled" }, style = ink(15f, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(stamp(p.modifiedMs), style = ink(13f, color = Home.Muted))
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // a photo project shows a picture and its size alone, as the reference lists them
                val photo = rememberIsPhoto(p)
                Glyph(if (photo) LucideIcons.Image else LucideIcons.Scissors, Home.Muted, size = 12.dp)
                Spacer(Modifier.width(4.dp))
                Text(size(p.sizeBytes), style = ink(13f, color = Home.Muted))
                if (!photo) {
                    Box(Modifier.padding(horizontal = 6.dp).size(1.dp, 10.dp).background(Home.Ring))
                    Text(clock(p.durationUs), style = ink(13f, color = Home.Muted))
                }
            }
        }
        if (ticked == null) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onMenu), contentAlignment = Alignment.Center) {
                Glyph(LucideIcons.Ellipsis, Home.Muted, size = 20.dp, description = "More")
            }
        } else {
            Box(
                Modifier.size(24.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (ticked) HomePalette.ActionFill else Color.Transparent)
                    .then(if (ticked) Modifier else Modifier.border(1.5.dp, Home.Ring, RoundedCornerShape(12.dp))),
                contentAlignment = Alignment.Center,
            ) {
                if (ticked) Glyph(LucideIcons.Check, HomePalette.ActionInk, size = 16.dp)
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}

/** When a project was last changed, in the phone's own order of day, month and year. */
private fun stamp(ms: Long): String {
    val pattern = android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "MMddyyyyHHmm").replace(", ", " ")
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ms))
}

private fun size(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.0fGB".format(bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> "%.0fMB".format(bytes / (1L shl 20).toDouble())
    else -> "%.0fKB".format(bytes / 1024.0)
}

/** In Select, in place of the tab bar: all or none, and delete the ticked. */
@Composable
private fun SelectBar(all: Boolean, count: Int, onAll: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Home.Background).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Home.Hairline))
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (all) "Deselect all" else "Select all", style = ink(15f), modifier = Modifier.clickable(onClick = onAll).padding(8.dp))
            Spacer(Modifier.weight(1f))
            Text(
                "Delete ($count)",
                style = ink(15f, FontWeight.SemiBold, if (count == 0) Home.Muted else HomePalette.Danger),
                modifier = Modifier.clickable(enabled = count > 0, onClick = onDelete).padding(8.dp),
            )
        }
    }
}

/** Stable navigation: no image decode or changing icon shapes. */
@Composable
private fun BottomBar(tab: Int, onTab: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Home.Background).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Home.Hairline))
        Row(Modifier.fillMaxWidth().heightIn(min = 58.dp)) {
            listOf(
                Triple("Edit", LucideIcons.Scissors, 0),
                Triple("Templates", LucideIcons.LayoutTemplate, 3),
                Triple("AI Studio", LucideIcons.WandSparkles, 4),
                Triple("Projects", LucideIcons.Folder, 1),
                Triple("Me", LucideIcons.UserRound, 2),
            ).forEach { (label, icon, i) ->
                val on = tab == i
                Column(
                    Modifier.weight(1f).heightIn(min = 58.dp).clickable { onTab(i) }.padding(horizontal=2.dp,vertical=3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.size(44.dp, 28.dp).clip(RoundedCornerShape(10.dp)).background(Color.Transparent), contentAlignment = Alignment.Center) {
                        Glyph(icon, if (on) HomePalette.Accent else Home.Muted, size = 21.dp)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(label, style = ink(10.5f, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) HomePalette.Accent else Home.Muted),
                        maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
    }
}

// ── Me ──

/** The app's settings: one tall row a setting, its value or a chevron at the right. */
@Composable
private fun MeTab(onAbout: () -> Unit, onCleared: (String) -> Unit, onUpdates: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val version = remember { appVersion(context) }
    var cache by remember { mutableStateOf<Long?>(null) }
    var clearing by remember { mutableStateOf(false) }
    var aiHelp by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { cache = withContext(kotlinx.coroutines.Dispatchers.IO) { cacheSize(context) } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", style = ink(22f, FontWeight.Bold))
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            SettingRow("AI Connection", null) { aiHelp = true }
            SettingRow("Clear cache", cache?.let(::size) ?: "") { clearing = true }
            SettingRow(stringResource(R.string.about_title), null, onAbout)
            SettingRow("Version", version, null)
            SettingRow("Check for updates", null, onUpdates)
        }
    }
    if (aiHelp) androidx.compose.material3.AlertDialog(
        onDismissRequest = { aiHelp = false },
        title = { Text("AI Connection") },
        text = { Text("Open a project, tap AI, enable background connection, then Start. Tap Start temporary tunnel; EmoCut Studio runs Cloudflare directly. Stop revokes your private URL.") },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { aiHelp = false }) { Text("OK") } },
    )
    if (clearing) {
        HomeConfirm(
            text = "Clear the cache? Previews and waveforms are made again when needed; projects are kept.",
            confirm = "Clear",
            onDismiss = { clearing = false },
        ) {
            clearing = false
            scope.launch {
                val freed = withContext(Threads.commands) { clearCaches(context) }
                cache = withContext(kotlinx.coroutines.Dispatchers.IO) { cacheSize(context) }
                onCleared("Cleared ${size(freed)}")
            }
        }
    }
}

private fun appVersion(context: android.content.Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""

/** One settings row: the label, then a value or (when it opens something) a chevron. */
@Composable
private fun SettingRow(label: String, value: String?, onClick: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = ink(16f), modifier = Modifier.weight(1f))
            if (!value.isNullOrEmpty()) {
                Spacer(Modifier.width(12.dp))
                Text(value, style = ink(14f, color = Home.Muted),
                    modifier = Modifier.weight(1.2f, fill = false), maxLines = 1,
                    softWrap = false, overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
            if (onClick != null && value == null) Glyph(LucideIcons.ChevronRight, Home.Muted, size = 20.dp)
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(Home.Hairline))
    }
}

/** A page over the tabs, with a back chevron and a title. */
@Composable
private fun Page(title: String, onBack: () -> Unit, actions: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Home.Background).statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) {
            Text(title, style = ink(17f, FontWeight.SemiBold), modifier = Modifier.padding(horizontal = 52.dp),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (actions != null) Box(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) { actions() }
            Box(Modifier.align(Alignment.CenterStart).padding(start = 4.dp).size(44.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Glyph(LucideIcons.ChevronLeft, Home.Ink, size = 24.dp, description = "Back")
            }
        }
        content()
    }
}

/** Corresponding source remains accessible in the EmoCut License, as required by AGPL. */
private const val SOURCE_URL = "https://github.com/sacredmod1-creator/Capcut"

@Composable
private fun AboutScreen(onBack: () -> Unit, onLegalInfo: () -> Unit) {
    val context = LocalContext.current
    val version = remember { appVersion(context) }
    var showInfo by remember { mutableStateOf(false) }
    Page(stringResource(R.string.about_title), onBack, actions = {
        Box {
            Box(Modifier.size(44.dp).clickable { showInfo = true }, contentAlignment = Alignment.Center) {
                Glyph(LucideIcons.Ellipsis, Home.Muted, size = 20.dp, description = "About options")
            }
            androidx.compose.material3.DropdownMenu(expanded = showInfo, onDismissRequest = { showInfo = false }) {
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("EmoCut License") },
                    onClick = { showInfo = false; onLegalInfo() },
                )
            }
        }
    }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            Image(androidx.compose.ui.res.painterResource(io.github.artcraftandroid.capcraft.R.drawable.ic_emocut_mark), stringResource(R.string.brand_mark_description), Modifier.size(104.dp).clip(RoundedCornerShape(26.dp)).background(Palette.Panel))
            Text(stringResource(R.string.app_name), style = ink(26f, FontWeight.Bold))
            Spacer(Modifier.height(6.dp))
            Text("Version $version", style = ink(13f, color = Home.Muted),
                modifier = Modifier.fillMaxWidth(), maxLines = 1, softWrap = false,
                overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            Text("Your projects stay on your device unless you choose to share them.", style = ink(14f, color = Home.Muted).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center))
        }
    }
}

/** How much the engine could make again if it were deleted (see [clearCaches]). */
private fun cacheSize(context: android.content.Context): Long {
    fun sizeOf(f: java.io.File): Long = if (f.isDirectory) f.listFiles().orEmpty().sumOf { sizeOf(it) } else f.length()
    val app = context.cacheDir.listFiles().orEmpty().filter { it.name != "exports" }.sumOf { sizeOf(it) }
    val projects = java.io.File(context.filesDir, "projects").listFiles().orEmpty().sumOf { p ->
        java.io.File(p, "cache").listFiles().orEmpty().filterNot(::kept).sumOf(::sizeOf)
    }
    return app + projects
}

/** A file in a project's cache that a clip shows instead of its media (a reversed, enhanced or steadied copy): never cleared. */
private fun kept(f: java.io.File): Boolean = listOf("reverse-", "enhance-", "stabilize-").any { f.name.startsWith(it) } && !f.name.contains(".part.")

/** Deletes what the engine can make again: the app's cache and each project's cache folder. */
private fun clearCaches(context: android.content.Context): Long {
    fun sizeOf(f: java.io.File): Long = if (f.isDirectory) f.listFiles().orEmpty().sumOf { sizeOf(it) } else f.length()
    var freed = 0L
    ProjectCoverCache.clear()
    context.cacheDir.listFiles().orEmpty().filter { it.name != "exports" }.forEach { freed += sizeOf(it); it.deleteRecursively() }
    java.io.File(context.filesDir, "projects").listFiles().orEmpty().forEach { p ->
        java.io.File(p, "cache").listFiles().orEmpty().filterNot(::kept).forEach { freed += sizeOf(it); it.deleteRecursively() }
    }
    return freed
}

/** One EmoCut license entry, with a separately accessible, complete notices page. */
@Composable
private fun LegalInformation(onBack: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    var showingNotices by remember { mutableStateOf(false) }
    val projectFiles = remember { listOf(
        "EMOCUT_LICENSE.md" to "EmoCut Studio license statement",
        "LICENSE.txt" to "Full GNU Affero General Public License",
    ) }
    val upstreamFiles = remember { listOf(
        "PROJECT_NOTICE.txt" to "Upstream copyright notices",
        "NOTICE.md" to "Android software notices",
        "THIRD_PARTY_NOTICES.md" to "Engine third-party notices",
        "LICENSE-lucide.txt" to "Lucide icons",
        "LICENSE-material-symbols.txt" to "Material Symbols",
        "cloudflared-LICENSE.txt" to "Cloudflare daemon (Apache-2.0)",
        "cloudflared-dependency-notices.txt" to "Cloudflare dependency notices",
        "HOME_HERO_PHOTO_CREDITS.md" to "Home photo credit",
        "PORTRAIT_EFFECT_COVER_CREDITS.md" to "Effect cover photo credit",
    ) }
    val docs by produceState<Pair<Boolean,List<Pair<String,String>>>?>(null, context, showingNotices) {
        val selected = showingNotices
        value = withContext(kotlinx.coroutines.Dispatchers.IO) {
            selected to (if (selected) upstreamFiles else projectFiles).flatMap { (file, title) ->
                val body = runCatching { context.assets.open("licences/$file").bufferedReader().use { it.readText() } }
                    .getOrDefault("Document unavailable. Please consult the corresponding source.")
                // Keep the packaged license and its source URL intact. Only replace this
                // redundant display line with directions to the real clickable source control.
                val displayed = if (file == "EMOCUT_LICENSE.md") body.replace(
                    "Corresponding source: $SOURCE_URL",
                    "Corresponding source: open Included software notices, then Get corresponding source."
                ) else body
                displayed.lineSequence().chunked(24).mapIndexed { i, lines ->
                    (if (i == 0) title else "") to lines.joinToString("\n")
                }.toList()
            }
        }
    }
    Page(if (showingNotices) "Software notices" else "EmoCut License", onBack = {
        if (showingNotices) showingNotices = false else onBack()
    }) {
        androidx.compose.runtime.key(showingNotices) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Column {
                        Text(
                            if (showingNotices) "Required copyright, component licenses and photo credits for the software included in EmoCut Studio."
                            else "EmoCut Studio is distributed under AGPL-3.0-or-later. You may copy, modify and redistribute it under those terms. No warranty.",
                            style = ink(13f, color = Home.Muted))
                        Spacer(Modifier.height(8.dp))
                        if (showingNotices) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(12.dp)).background(Home.Tile)
                                    .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                        runCatching { uriHandler.openUri(SOURCE_URL) }.onFailure {
                                            android.widget.Toast.makeText(context, "Unable to open the source download.", android.widget.Toast.LENGTH_LONG).show()
                                        }
                                    }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Get corresponding source", style = ink(14f, FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                Glyph(LucideIcons.ChevronRight, Home.Muted, size = 20.dp)
                            }
                            Text("Free access to the corresponding source (AGPL).", style = ink(12f, color = Home.Muted), modifier = Modifier.padding(top = 6.dp))
                        } else {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(12.dp)).background(Home.Tile)
                                    .clickable { showingNotices = true }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Included software notices", style = ink(14f, FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                Glyph(LucideIcons.ChevronRight, Home.Muted, size = 20.dp)
                            }
                            Text("Licenses, credits and source access", style = ink(12f, color = Home.Muted), modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
                val blocks = docs?.takeIf { it.first == showingNotices }?.second
                if (blocks == null) item { Text("Loading information…", style = ink(12f, color = Home.Muted)) }
                else items(blocks) { (title, body) ->
                    Column {
                        if (title.isNotEmpty()) Text(title, style = ink(16f, FontWeight.SemiBold), modifier = Modifier.padding(top = 12.dp, bottom = 5.dp))
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            Text(body, style = ink(12f, color = Home.Muted).copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace))
                        }
                    }
                }
            }
        }
    }
}

// ── Sheets and dialogs ──

/** A dimmed backdrop that closes what sits on it when tapped. */
@Composable
private fun Scrim(onDismiss: () -> Unit, alignment: Alignment, content: @Composable () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color(0x66000000)).clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = onDismiss,
        ),
        contentAlignment = alignment,
    ) {
        Box(Modifier.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}) {
            content()
        }
    }
}

/** How long ago a project was changed, briefly. */
private fun ago(ms: Long): String {
    val minutes = (System.currentTimeMillis() - ms) / 60_000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        minutes < 60 * 24 -> "${minutes / 60}h ago"
        minutes < 60 * 24 * 30 -> "${minutes / (60 * 24)}d ago"
        else -> stamp(ms).substringBefore(' ')
    }
}

/** A trashed project's menu: put it back, or delete it for good. */
@Composable
private fun TrashSheet(p: ProjectSummary, onDismiss: () -> Unit, onRestore: () -> Unit, onDelete: () -> Unit) {
    val cover = rememberCover(p)
    Scrim(onDismiss, Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(Home.Sheet)
                .navigationBarsPadding().padding(bottom = 12.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Home.Grabber))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(6.dp)).background(Home.Tile)) {
                    cover?.let { Image(remember(it) { it.asImageBitmap() }, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(p.name.ifBlank { "Untitled" }, style = ink(15f, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(size(p.sizeBytes), style = ink(12f, color = Home.Muted))
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp).height(1.dp).background(Home.Hairline))
            SheetRow(LucideIcons.RotateCcw, "Restore", onRestore)
            SheetRow(LucideIcons.Trash2, "Delete for good", onDelete)
        }
    }
}

/** A project's menu: its cover and name at the top, then one row an action. */
@Composable
private fun ProjectSheet(p: ProjectSummary, onDismiss: () -> Unit, onRename: () -> Unit, onDuplicate: () -> Unit, onBackup: () -> Unit, onDelete: () -> Unit) {
    val cover = rememberCover(p)
    Scrim(onDismiss, Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(Home.Sheet)
                .navigationBarsPadding().padding(bottom = 12.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Home.Grabber))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(6.dp)).background(Home.Tile)) {
                    cover?.let { Image(remember(it) { it.asImageBitmap() }, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(p.name.ifBlank { "Untitled" }, style = ink(15f, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text("${size(p.sizeBytes)} · Updated ${ago(p.modifiedMs)}", style = ink(12f, color = Home.Muted))
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp).height(1.dp).background(Home.Hairline))
            SheetRow(LucideIcons.Pencil, "Rename", onRename)
            SheetRow(LucideIcons.Copy, "Duplicate", onDuplicate)
            SheetRow(LucideIcons.Download, "Save editable backup", onBackup)
            SheetRow(LucideIcons.Trash2, "Delete", onDelete)
        }
    }
}

@Composable
private fun SheetRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(54.dp).clickable(onClick = onClick).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, Home.Ink, size = 22.dp)
        Spacer(Modifier.width(14.dp))
        Text(label, style = ink(16f))
    }
}

/** Renaming, in a sheet over the keyboard: the name to change and a Confirm button. */
@Composable
private fun RenameSheet(current: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(current, androidx.compose.ui.text.TextRange(current.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Scrim(onDismiss, Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(Home.Sheet)
                .navigationBarsPadding().imePadding().padding(horizontal = 16.dp).padding(bottom = 12.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) {
                Text("Rename", style = ink(16f, FontWeight.Bold))
                Box(Modifier.align(Alignment.CenterEnd).size(40.dp).clickable(onClick = onDismiss), contentAlignment = Alignment.CenterEnd) {
                    Glyph(LucideIcons.X, Home.Ink, size = 22.dp, description = "Close")
                }
            }
            Row(
                Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(6.dp)).background(Home.Field).padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.copy(text = it.text.take(50)) },
                    singleLine = true,
                    textStyle = ink(15f),
                    cursorBrush = SolidColor(HomePalette.Accent),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                )
                if (text.text.isNotEmpty()) {
                    Box(Modifier.size(34.dp).clickable { text = androidx.compose.ui.text.input.TextFieldValue("") }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).background(Home.Ring), contentAlignment = Alignment.Center) {
                            Glyph(LucideIcons.X, Color.White, size = 12.dp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            val ok = text.text.isNotBlank()
            Box(
                Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(6.dp))
                    .background(if (ok) HomePalette.ActionFill else HomePalette.Field)
                    .clickable(enabled = ok) { onDone(text.text.trim()) },
                contentAlignment = Alignment.Center,
            ) { Text("Confirm", style = ink(15f, FontWeight.Medium, if (ok) HomePalette.ActionInk else Home.Muted)) }
        }
    }
}

/** A question in a card: Cancel, or the action. */
@Composable
private fun HomeConfirm(text: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Scrim(onDismiss, Alignment.Center) {
        Column(
            Modifier.padding(horizontal = 40.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Home.Sheet).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text, style = ink(16f).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center))
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(6.dp)).background(Home.Field).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Text("Cancel", style = ink(15f, FontWeight.Medium)) }
                Box(
                    Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(6.dp)).background(HomePalette.ActionFill).clickable(onClick = onConfirm),
                    contentAlignment = Alignment.Center,
                ) { Text(confirm, style = ink(15f, FontWeight.Medium, HomePalette.ActionInk)) }
            }
        }
    }
}
