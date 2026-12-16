package app.cineportrait.player.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.cineportrait.player.data.Classification
import app.cineportrait.player.data.ImportedEntry
import app.cineportrait.player.data.LibraryStore
import app.cineportrait.player.data.MediaLibrary
import app.cineportrait.player.data.MovieMemoryStore
import app.cineportrait.player.data.ResumeStore
import app.cineportrait.player.data.VideoItem
import app.cineportrait.player.data.VideoSource
import app.cineportrait.player.library.MediaProbe
import app.cineportrait.player.library.ProbeCache
import app.cineportrait.player.player.DeviceCodecCapabilities
import app.cineportrait.player.player.PreflightChecker
import app.cineportrait.player.player.RecoveryLogStore
import app.cineportrait.player.reframe.CropMapStore
import app.cineportrait.player.settings.SettingsStore
import app.cineportrait.player.ui.components.formatDuration
import app.cineportrait.player.ui.components.formatSize
import app.cineportrait.player.ui.elements.CineBottomSheet
import app.cineportrait.player.ui.elements.CineFloatingMenu
import app.cineportrait.player.ui.elements.CinePrimaryButton
import app.cineportrait.player.ui.elements.CineToast
import app.cineportrait.player.ui.elements.CineTab
import app.cineportrait.player.ui.elements.FloatingMenuAction
import app.cineportrait.player.ui.elements.GlassBottomNav
import app.cineportrait.player.ui.elements.LocalGlassBackdrop
import app.cineportrait.player.ui.elements.SheetOptionRow
import app.cineportrait.player.ui.elements.SheetTitle
import app.cineportrait.player.ui.screens.FoldersScreen
import app.cineportrait.player.ui.screens.HomeScreen
import app.cineportrait.player.ui.screens.MoviesScreen
import app.cineportrait.player.ui.screens.PlayerScreen
import app.cineportrait.player.ui.screens.ReelsScreen
import app.cineportrait.player.ui.screens.SettingsScreen
import app.cineportrait.player.ui.theme.CineTheme
import app.cineportrait.player.update.UpdateInfo
import app.cineportrait.player.update.UpdateManager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun videoPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_VIDEO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasVideoPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, videoPermission()) == PackageManager.PERMISSION_GRANTED

@Composable
fun CinePortraitApp(settings: SettingsStore) {
    val context = LocalContext.current
    val glass = settings.glassEnabled.value
    val scope = rememberCoroutineScope()

    var permissionGranted by remember { mutableStateOf(hasVideoPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionGranted = hasVideoPermission(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!permissionGranted) permissionGranted = hasVideoPermission(context)
    }

    val libraryStore = remember { LibraryStore(context) }
    val resumeStore = remember { ResumeStore(context) }
    val probeCache = remember { ProbeCache(context) }
    val recoveryStore = remember { RecoveryLogStore(context) }
    val cropMapStore = remember { CropMapStore(context) }
    val movieMemoryStore = remember { MovieMemoryStore(context) }
    var videos by remember { mutableStateOf<List<VideoItem>?>(null) }
    var scanId by remember { mutableIntStateOf(0) }
    LaunchedEffect(permissionGranted, scanId) {
        if (permissionGranted) {
            videos = null
            val caps = withContext(Dispatchers.IO) { DeviceCodecCapabilities.snapshot() }
            val initial = withContext(Dispatchers.IO) {
                val scanned = MediaLibrary.scan(context)
                val imported = libraryStore.imported()
                (scanned + imported).map { item ->
                    val override = libraryStore.overrideFor(item.key)
                    val cachedProbe = if (item.available) probeCache.get(item.key, item.sizeBytes) else null
                    val preflight = cachedProbe?.let {
                        PreflightChecker.evaluate(
                            probe = it,
                            caps = caps,
                            forceSoftwareVideo = recoveryStore.shouldForceSoftwareVideo(item.key),
                        )
                    }
                    item.copy(
                        width = if (item.width > 0) item.width else cachedProbe?.width ?: 0,
                        height = if (item.height > 0) item.height else cachedProbe?.height ?: 0,
                        classificationOverride = override,
                        probe = cachedProbe,
                        preflight = preflight,
                    )
                }
            }
            videos = initial

            val unprobedIndices = initial.indices.filter { initial[it].available && initial[it].probe == null }
            if (unprobedIndices.isNotEmpty()) {
                val updated = initial.toMutableList()
                for (index in unprobedIndices) {
                    val item = updated[index]
                    val probed = withContext(Dispatchers.IO) {
                        MediaProbe.probe(
                            context = context,
                            uri = item.uri,
                            fileNameHint = item.title,
                            fallbackWidth = item.width,
                            fallbackHeight = item.height,
                        ).also { info ->
                            probeCache.put(item.key, item.sizeBytes, info)
                        }
                    }
                    val preflight = PreflightChecker.evaluate(
                        probe = probed,
                        caps = caps,
                        forceSoftwareVideo = recoveryStore.shouldForceSoftwareVideo(item.key),
                    )
                    updated[index] = item.copy(
                        width = if (item.width > 0) item.width else probed.width,
                        height = if (item.height > 0) item.height else probed.height,
                        probe = probed,
                        preflight = preflight,
                    )
                    videos = updated.toList()
                }
            }
        }
    }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var playerVideo by remember { mutableStateOf<VideoItem?>(null) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateDownloading by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableStateOf(0f) }
    var updateError by remember { mutableStateOf<String?>(null) }

    var toast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val info = UpdateManager.checkForUpdate(context)
        if (info != null) updateInfo = info
    }
    var pendingImport by remember { mutableStateOf<ImportedEntry?>(null) }
    var menuTarget by remember { mutableStateOf<Pair<VideoItem, Offset>?>(null) }
    var infoVideo by remember { mutableStateOf<VideoItem?>(null) }
    var relinkKey by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        handlePickedFile(
            context = context,
            uri = uri,
            libraryStore = libraryStore,
            scope = scope,
            onPending = { pendingImport = it },
            onError = { toast = it },
        )
    }
    val relinkLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val key = relinkKey
        relinkKey = null
        if (uri == null || key == null) return@rememberLauncherForActivityResult
        if (!libraryStore.takeDurablePermission(context, uri)) {
            toast = "This file cannot be kept; choose a local file location"
            return@rememberLauncherForActivityResult
        }
        libraryStore.rebind(context, key, uri)
        toast = "File relinked"
        scanId++
    }

    fun play(item: VideoItem) {
        if (!item.available) {
            toast = "This file is missing. Long-press it and choose Relink."
            return
        }
        playerVideo = item
    }

    fun checkForUpdate() {
        scope.launch {
            val info = UpdateManager.checkForUpdate(context)
            if (info != null) updateInfo = info else toast = "You are up to date"
        }
    }

    fun downloadUpdate(info: UpdateInfo) {
        if (!UpdateManager.canInstall(context)) {
            val act = context as? android.app.Activity
            if (act != null) UpdateManager.requestInstallPermission(act)
            toast = "Allow installs from this app, then tap Download again."
            return
        }
        updateDownloading = true
        updateProgress = 0f
        updateError = null
        scope.launch {
            try {
                val file = UpdateManager.download(context, info) { updateProgress = it }
                updateDownloading = false
                UpdateManager.install(context, file)
            } catch (e: Exception) {
                updateDownloading = false
                updateError = e.message ?: "Download failed"
            }
        }
    }

    fun move(item: VideoItem, target: Classification) {
        libraryStore.setOverride(item.key, target)
        scanId++
        toast = "Moved to ${if (target == Classification.MOVIE) "Movies" else "Reels"}"
    }

    val appBackdrop = rememberLayerBackdrop()
    CompositionLocalProvider(LocalGlassBackdrop provides appBackdrop) {
        Box(Modifier.fillMaxSize().background(CineTheme.colors.background)) {
            val playing = playerVideo
            when {
                !permissionGranted -> PermissionScreen(onRequest = {
                    permissionLauncher.launch(videoPermission())
                })

                showSettings -> SettingsScreen(
                    glass = glass,
                    themeMode = settings.themeMode.value,
                    recoveryStore = recoveryStore,
                    cropMapStore = cropMapStore,
                    onGlassChange = { settings.setGlassEnabled(it) },
                    onThemeChange = { settings.setThemeMode(it) },
                    onCheckForUpdate = { checkForUpdate() },
                    onBack = { showSettings = false },
                )

                playing != null -> PlayerScreen(
                    video = playing,
                    glass = glass,
                    settings = settings,
                    resumeStore = resumeStore,
                    recoveryStore = recoveryStore,
                    cropMapStore = cropMapStore,
                    movieMemoryStore = movieMemoryStore,
                    onBack = {
                        playerVideo = null
                        scanId++
                    },
                    onToast = { toast = it },
                )

                else -> {
                    Box(Modifier.fillMaxSize()) {
                        // Screen content is recorded as the backdrop for the floating glass nav.
                        // Reels is excluded: its TextureView pager crashes libhwui on the
                        // Android 9 emulator when nested inside a backdrop-capturing node.
                        val tab = CineTab.entries[selectedTabIndex]
                        val contentModifier = if (tab == CineTab.REELS) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier.fillMaxSize().layerBackdrop(appBackdrop)
                        }
                        Box(contentModifier) {
                            when (tab) {
                                CineTab.HOME -> HomeScreen(
                                    glass = glass,
                                    videos = videos,
                                    resumeStore = resumeStore,
                                    onPlay = ::play,
                                    onOpenSettings = { showSettings = true },
                                    onRescan = { scanId++ },
                                    onLongPress = { item, offset -> menuTarget = item to offset },
                                )
                                CineTab.MOVIES -> MoviesScreen(
                                    glass = glass,
                                    videos = videos,
                                    onPlay = ::play,
                                    onRescan = { scanId++ },
                                    onImport = { importLauncher.launch(arrayOf("video/*")) },
                                    onLongPress = { item, offset -> menuTarget = item to offset },
                                )
                                CineTab.REELS -> ReelsScreen(
                                    glass = glass,
                                    videos = videos,
                                    onLongPress = { item, offset -> menuTarget = item to offset },
                                )
                                CineTab.FOLDERS -> FoldersScreen(
                                    glass = glass,
                                    videos = videos,
                                    onPlay = ::play,
                                    onRescan = { scanId++ },
                                    onLongPress = { item, offset -> menuTarget = item to offset },
                                )
                            }
                        }
                        GlassBottomNav(
                            glass = glass,
                            selected = CineTab.entries[selectedTabIndex],
                            onSelect = { selectedTabIndex = it.ordinal },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
            }

            val target = menuTarget
            if (target != null) {
                val (item, position) = target
                CineFloatingMenu(
                    glass = glass,
                    position = position,
                    actions = buildList {
                        add(FloatingMenuAction(label = "Play", onClick = { play(item) }))
                        if (item.classification != Classification.MOVIE) {
                            add(FloatingMenuAction(label = "Move to Movies", onClick = { move(item, Classification.MOVIE) }))
                        }
                        if (item.classification != Classification.REEL) {
                            add(FloatingMenuAction(label = "Move to Reels", onClick = { move(item, Classification.REEL) }))
                        }
                        if (!item.available && item.isReferenced) {
                            add(FloatingMenuAction(label = "Relink file", onClick = {
                                relinkKey = item.key
                                relinkLauncher.launch(arrayOf("*/*"))
                            }))
                        }
                        add(FloatingMenuAction(label = "File info", onClick = { infoVideo = item }))
                        if (item.isReferenced) {
                            add(FloatingMenuAction(
                                label = "Remove from library",
                                onClick = {
                                    libraryStore.remove(item.key)
                                    scanId++
                                    toast = "Removed from library"
                                },
                                destructive = true,
                            ))
                        }
                    },
                    onDismiss = { menuTarget = null },
                )
            }

            val info = infoVideo
            if (info != null) {
                CineBottomSheet(glass = glass, onDismiss = { infoVideo = null }) {
                    SheetTitle("File info")
                    Text(info.title, color = CineTheme.colors.onBackground, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    InfoRow("Folder", info.folderName)
                    InfoRow("Duration", formatDuration(info.durationMs))
                    InfoRow("Size", formatSize(info.sizeBytes))
                    InfoRow("Resolution", info.resolutionLabel)
                    info.probe?.let { p ->
                        InfoRow("Container", p.container)
                        val fpsPart = if (p.frameRate > 0f) " · %.0f fps".format(p.frameRate) else ""
                        val dimPart = if (p.width > 0 && p.height > 0) " (${p.width}×${p.height})" else ""
                        InfoRow("Video", "${p.videoCodecLabel}$dimPart$fpsPart")
                        val audioText = if (p.audioTracks.isEmpty()) {
                            "None"
                        } else {
                            p.audioTracks.joinToString(", ") { a ->
                                val lang = a.language?.let { " ($it)" }.orEmpty()
                                val ch = if (a.channels > 0) " ${a.channels}ch" else ""
                                "${a.codecLabel}$ch$lang"
                            }
                        }
                        InfoRow("Audio", audioText)
                        if (p.subtitleTracks.isNotEmpty()) {
                            InfoRow(
                                "Subtitles",
                                p.subtitleTracks.joinToString(", ") { it.language ?: "Embedded" },
                            )
                        }
                    }
                    info.preflight?.let { pf ->
                        InfoRow("Compatibility", "${pf.badge.label} — ${pf.reason}")
                    }
                    InfoRow(
                        "Source",
                        when (info.source) {
                            VideoSource.SCANNED -> "Found on this phone"
                            VideoSource.IMPORTED -> "Imported by reference"
                            VideoSource.COPIED -> "Copied into the app"
                        },
                    )
                    InfoRow("Status", if (info.available) "Available" else "Missing — relink needed")
                    if (info.classificationOverride != null) {
                        InfoRow("Sorting", "Your choice: ${info.classification.name.lowercase()}")
                    }
                }
            }

            val pending = pendingImport
            if (pending != null) {
                CineBottomSheet(glass = glass, onDismiss = { pendingImport = null }) {
                    SheetTitle("Import video")
                    Text(pending.title, color = CineTheme.colors.onBackground, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${formatDuration(pending.durationMs)} · ${formatSize(pending.sizeBytes)} · ${pending.folderName}",
                        color = CineTheme.colors.secondaryText,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Default is a reference: the file stays where it is and no bytes are copied.",
                        color = CineTheme.colors.secondaryText,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(14.dp))
                    CinePrimaryButton(
                        text = "Add reference (no copy)",
                        onClick = {
                            libraryStore.add(pending)
                            pendingImport = null
                            scanId++
                            toast = "Added by reference — no copy"
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    SheetOptionRow(
                        selected = false,
                        title = "Copy into Cine Portrait",
                        subtitle = "Explicit option: makes a separate app-owned file and uses more storage.",
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val copiedUri = libraryStore.copyIntoApp(context, pending)
                                    val copied = libraryStore.probe(context, copiedUri)
                                        .copy(folderName = "Cine Portrait")
                                    libraryStore.add(copied)
                                    withContext(Dispatchers.Main) {
                                        pendingImport = null
                                        scanId++
                                        toast = "Copied into Cine Portrait"
                                    }
                                } catch (_: Exception) {
                                    withContext(Dispatchers.Main) {
                                        pendingImport = null
                                        toast = "Copy failed; the original file was not changed"
                                    }
                                }
                            }
                        },
                    )
                }
            }

            updateInfo?.let { info ->
                AlertDialog(
                    onDismissRequest = { if (!updateDownloading) updateInfo = null },
                    title = { Text("Update available: " + info.version) },
                    text = {
                        Column {
                            Text(info.title, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(info.notes.ifBlank { "No release notes." })
                            Spacer(Modifier.height(12.dp))
                            if (updateDownloading) {
                                LinearProgressIndicator(
                                    progress = { updateProgress },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text("${(updateProgress * 100).toInt()}%")
                            }
                            updateError?.let { err ->
                                Spacer(Modifier.height(8.dp))
                                Text(err, color = CineTheme.colors.accent)
                            }
                        }
                    },
                    confirmButton = {
                        if (!updateDownloading) {
                            TextButton(onClick = { downloadUpdate(info) }) { Text("Download") }
                        }
                    },
                    dismissButton = {
                        if (!updateDownloading) {
                            TextButton(onClick = { updateInfo = null }) { Text("Later") }
                        }
                    },
                )
            }

            val currentToast = toast
            if (currentToast != null) {
                CineToast(
                    glass = glass,
                    message = currentToast,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 104.dp),
                    onFinished = { toast = null },
                )
            }
        }
    }
}

private fun handlePickedFile(
    context: Context,
    uri: Uri,
    libraryStore: LibraryStore,
    scope: kotlinx.coroutines.CoroutineScope,
    onPending: (ImportedEntry) -> Unit,
    onError: (String) -> Unit,
) {
    if (!libraryStore.takeDurablePermission(context, uri)) {
        onError("This file cannot be kept; choose a local file location")
        return
    }
    scope.launch(Dispatchers.IO) {
        val entry = libraryStore.probe(context, uri)
        withContext(Dispatchers.Main) { onPending(entry) }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = CineTheme.colors.secondaryText, fontSize = 13.sp, modifier = Modifier.weight(0.4f))
        Text(value, color = CineTheme.colors.onBackground, fontSize = 13.sp, modifier = Modifier.weight(0.6f))
    }
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit) {
    val colors = CineTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Text(
            "Your videos,\nin portrait",
            color = colors.onBackground,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Cine Portrait needs access to videos on this phone to show folders that contain videos and to play them. Videos stay on your phone. No account, no upload.",
            color = colors.secondaryText,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        CinePrimaryButton(
            text = "Allow access to your videos",
            onClick = onRequest,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )
    }
}
