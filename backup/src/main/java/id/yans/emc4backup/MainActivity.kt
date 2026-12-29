package id.yans.emc4backup

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import id.yans.emc4backup.data.AppCatalog
import id.yans.emc4backup.data.AppLog
import id.yans.emc4backup.data.BackupArchive
import id.yans.emc4backup.data.BackupEngine
import id.yans.emc4backup.data.BackupPrefs
import id.yans.emc4backup.data.BackupSettings
import id.yans.emc4backup.data.InstalledApp
import id.yans.emc4backup.data.ProbeStatus
import id.yans.emc4backup.service.BackupJobService
import id.yans.emc4backup.ui.BackupIcons
import id.yans.emc4backup.ui.screens.AppsScreen
import id.yans.emc4backup.ui.screens.ArchiveScreen
import id.yans.emc4backup.ui.screens.HomeScreen
import id.yans.emc4backup.ui.screens.LogScreen
import id.yans.emc4backup.ui.screens.SettingsScreen
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

class MainActivity : ComponentActivity() {

    private val notifyPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotifyPermission()
        setContent {
            val controller = remember {
                ThemeController(
                    ColorSchemeMode.MonetSystem,
                    keyColor = Color(0xFF3482FF)
                )
            }
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides (this as NavigationEventDispatcherOwner)
            ) {
                MiuixTheme(controller = controller) {
                    BackupRoot(onNeedNotifyPermission = { requestNotifyPermission() })
                }
            }
        }
    }

    private fun requestNotifyPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private enum class BackupTab(val label: String) {
    HOME("Beranda"),
    APPS("Aplikasi"),
    ARCHIVE("Arsip"),
    LOG("Log"),
    SETTINGS("Setelan")
}

@Composable
private fun BackupRoot(onNeedNotifyPermission: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var settings by remember { mutableStateOf(BackupPrefs.load(context)) }
    var probe by remember { mutableStateOf(ProbeStatus()) }
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var archives by remember { mutableStateOf<List<BackupArchive>>(emptyList()) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    val progress by BackupEngine.progress.collectAsStateWithLifecycle()
    val logs by AppLog.entries.collectAsStateWithLifecycle()

    fun persist(next: BackupSettings) {
        settings = next
        BackupPrefs.save(context, next)
    }

    fun refresh() {
        scope.launch {
            probe = BackupEngine.probe(context)
            apps = AppCatalog.load(context, settings.flags.includeSystemApps)
            archives = BackupEngine.listArchives(settings.backupRoot)
        }
    }

    LaunchedEffect(settings.flags.includeSystemApps, settings.backupRoot) {
        refresh()
    }

    LaunchedEffect(progress.finished, progress.running) {
        if (progress.finished && !progress.running) {
            archives = BackupEngine.listArchives(settings.backupRoot)
            apps = AppCatalog.load(context, settings.flags.includeSystemApps)
        }
    }

    val tabs = BackupTab.entries
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            FloatingNavigationBar(
                horizontalOutSidePadding = 16.dp,
                cornerRadius = 28.dp
            ) {
                tabs.forEachIndexed { index, item ->
                    FloatingNavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = when (item) {
                            BackupTab.HOME -> BackupIcons.Home
                            BackupTab.APPS -> BackupIcons.Apps
                            BackupTab.ARCHIVE -> BackupIcons.Archive
                            BackupTab.LOG -> BackupIcons.Log
                            BackupTab.SETTINGS -> BackupIcons.Settings
                        },
                        label = item.label,
                        badge = when {
                            item == BackupTab.APPS && selected.isNotEmpty() -> {
                                {
                                    Badge {
                                        Text(if (selected.size > 99) "99+" else selected.size.toString())
                                    }
                                }
                            }
                            item == BackupTab.ARCHIVE && archives.isNotEmpty() -> {
                                {
                                    Badge {
                                        Text(if (archives.size > 99) "99+" else archives.size.toString())
                                    }
                                }
                            }
                            else -> null
                        }
                    )
                }
            }
        }
    ) { padding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
        when (tabs[tab]) {
            BackupTab.HOME -> HomeScreen(
                modifier = contentModifier,
                probe = probe,
                archives = archives,
                selectedCount = selected.size,
                progress = progress,
                onRefresh = { refresh() },
                onOpenApps = { tab = 1 },
                onOpenArchive = { tab = 2 },
                onDismissResult = { BackupEngine.resetProgress() }
            )
            BackupTab.APPS -> AppsScreen(
                modifier = contentModifier,
                apps = apps,
                selected = selected,
                rootReady = probe.root && probe.arm64 && probe.tarReady,
                jobRunning = progress.running,
                progress = progress,
                onToggle = { pkg ->
                    selected = if (pkg in selected) selected - pkg else selected + pkg
                },
                onSelectVisible = { visible -> selected = selected + visible },
                onClear = { selected = emptySet() },
                onBackup = {
                    if (selected.isNotEmpty() && !progress.running) {
                        onNeedNotifyPermission()
                        BackupJobService.startBackup(context, selected.toList())
                    }
                }
            )
            BackupTab.ARCHIVE -> ArchiveScreen(
                modifier = contentModifier,
                archives = archives,
                jobRunning = progress.running,
                progress = progress,
                onRestore = { archive, packages ->
                    if (!progress.running) {
                        onNeedNotifyPermission()
                        BackupJobService.startRestore(context, archive.path, packages)
                    }
                },
                onDelete = { archive ->
                    scope.launch {
                        BackupEngine.deleteArchive(context, archive)
                        archives = BackupEngine.listArchives(settings.backupRoot)
                    }
                },
                onRefresh = { refresh() }
            )
            BackupTab.LOG -> LogScreen(
                modifier = contentModifier,
                entries = logs
            )
            BackupTab.SETTINGS -> SettingsScreen(
                modifier = contentModifier,
                settings = settings,
                probe = probe,
                onChange = { persist(it) }
            )
        }
    }
}
