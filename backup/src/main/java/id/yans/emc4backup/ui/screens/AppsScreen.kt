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
import id.yans.emc4backup.ui.components.AppIcon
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
import id.yans.emc4backup.ui.components.JobBanner
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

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
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    label = "Cari aplikasi",
                    useLabelAsPlaceholder = true,
                    singleLine = true
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        text = "Pilih semua",
                        onClick = { onSelectVisible(filtered.map { it.packageName }.toSet()) }
                    )
                    TextButton(text = "Kosongkan", onClick = onClear)
                }
            }
            items(filtered, key = { it.packageName }) { app ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    pressFeedbackType = PressFeedbackType.Sink,
                    showIndication = true,
                    onClick = { onToggle(app.packageName) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            state = if (app.packageName in selected) ToggleableState.On else ToggleableState.Off,
                            onClick = { onToggle(app.packageName) }
                        )
                        Spacer(Modifier.width(12.dp))
                        AppIcon(
                            packageName = app.packageName,
                            labelHint = app.label
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MiuixTheme.textStyles.body1, maxLines = 1)
                            Text(
                                text = app.packageName + if (app.systemApp) " · sistem" else "",
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                style = MiuixTheme.textStyles.body2,
                                maxLines = 1
                            )
                        }
                    }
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
