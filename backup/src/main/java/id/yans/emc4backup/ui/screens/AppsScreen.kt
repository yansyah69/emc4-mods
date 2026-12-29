package id.yans.emc4backup.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import id.yans.emc4backup.data.InstalledApp
import id.yans.emc4backup.data.JobProgress
import id.yans.emc4backup.ui.components.AppIcon
import id.yans.emc4backup.ui.components.JobBanner
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AppsScreen(
    modifier: Modifier = Modifier,
    apps: List<InstalledApp>,
    selected: Set<String>,
    rootReady: Boolean,
    jobRunning: Boolean,
    progress: JobProgress,
    onToggle: (String) -> Unit,
    onSelectVisible: (Set<String>) -> Unit,
    onClear: () -> Unit,
    onBackup: () -> Unit
) {
    val scrollBehavior = MiuixScrollBehavior()
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = "Aplikasi",
            largeTitle = "Aplikasi",
            subtitle = "${selected.size} dipilih · ${filtered.size} tampil",
            scrollBehavior = scrollBehavior
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            item { JobBanner(progress = progress, onDismiss = {}) }
            item {
                InputField(
                    query = query,
                    onQueryChange = { query = it },
                    onSearch = { },
                    expanded = false,
                    onExpandedChange = { },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    label = "Cari aplikasi"
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        text = "Pilih semua",
                        onClick = { onSelectVisible(filtered.map { it.packageName }.toSet()) }
                    )
                    TextButton(text = "Kosongkan", onClick = onClear)
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        insideMargin = PaddingValues(16.dp)
                    ) {
                        Text("Tidak ada aplikasi yang cocok.", style = MiuixTheme.textStyles.body1)
                    }
                }
            }
            items(filtered, key = { it.packageName }) { app ->
                val checked = app.packageName in selected
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    BasicComponent(
                        title = app.label,
                        summary = app.packageName + if (app.systemApp) " · sistem" else "",
                        startAction = {
                            AppIcon(
                                packageName = app.packageName,
                                labelHint = app.label,
                                modifier = Modifier.padding(end = 12.dp),
                                size = 40.dp
                            )
                        },
                        endActions = {
                            Checkbox(
                                state = if (checked) ToggleableState.On else ToggleableState.Off,
                                onClick = { onToggle(app.packageName) }
                            )
                        },
                        onClick = { onToggle(app.packageName) }
                    )
                }
            }
        }
        Button(
            onClick = onBackup,
            enabled = rootReady && selected.isNotEmpty() && !jobRunning,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            colors = ButtonDefaults.buttonColorsPrimary()
        ) {
            Text(
                when {
                    !rootReady -> "Root ARM64 belum siap"
                    jobRunning -> "Backup sedang berjalan"
                    selected.isEmpty() -> "Pilih aplikasi dulu"
                    else -> "Backup ${selected.size} aplikasi"
                }
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}
