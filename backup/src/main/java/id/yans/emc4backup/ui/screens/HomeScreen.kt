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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import id.yans.emc4backup.data.BackupArchive
import id.yans.emc4backup.data.JobProgress
import id.yans.emc4backup.data.ProbeStatus
import id.yans.emc4backup.ui.components.JobBanner
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    probe: ProbeStatus,
    archives: List<BackupArchive>,
    selectedCount: Int,
    progress: JobProgress,
    onRefresh: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenArchive: () -> Unit,
    onDismissResult: () -> Unit
) {
    val scrollBehavior = MiuixScrollBehavior()
    val last = archives.firstOrNull()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = "EMC4 Backup",
            largeTitle = "EMC4 Backup",
            subtitle = "Cadangan data penuh ARM64",
            scrollBehavior = scrollBehavior
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item { JobBanner(progress = progress, onDismiss = onDismissResult) }

            item { SmallTitle(text = "Status perangkat") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    insideMargin = PaddingValues(16.dp)
                ) {
                    StatusLine("Root", if (probe.root) "Aktif · uid ${probe.uid.ifBlank { "0" }}" else "Tidak aktif")
                    StatusLine("Arsitektur", if (probe.arm64) "ARM64 · ${probe.abi.ifBlank { "arm64-v8a" }}" else probe.abi.ifBlank { "Tidak diketahui" })
                    StatusLine("Engine", probe.engine.ifBlank { "-" })
                    StatusLine("Kompresi", probe.compressor.ifBlank { "-" })
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = probe.message,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.body2
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(text = "Periksa ulang", onClick = onRefresh)
                }
            }

            item { SmallTitle(text = "Cadangan penuh") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    insideMargin = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "Data aplikasi, sesi login, database, dan file internal ikut tersimpan. Setelah restore, aplikasi bisa dibuka tanpa masuk akun lagi selama kunci perangkat tidak berubah.",
                        style = MiuixTheme.textStyles.body1
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenApps,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColorsPrimary()
                        ) {
                            Text(if (selectedCount > 0) "Backup $selectedCount" else "Pilih aplikasi")
                        }
                        Button(
                            onClick = onOpenArchive,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Pulihkan")
                        }
                    }
                }
            }

            item { SmallTitle(text = "Arsip terakhir") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    insideMargin = PaddingValues(16.dp),
                    pressFeedbackType = PressFeedbackType.Sink,
                    showIndication = true,
                    onClick = onOpenArchive
                ) {
                    if (last == null) {
                        Text("Belum ada cadangan.", style = MiuixTheme.textStyles.body1)
                        Text(
                            text = "Pilih aplikasi lalu jalankan backup kilat.",
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            style = MiuixTheme.textStyles.body2
                        )
                    } else {
                        Text(last.id, style = MiuixTheme.textStyles.title3)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${last.appCount} aplikasi · ${formatBytes(last.bytes)} · ${formatTime(last.createdAt)}",
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            style = MiuixTheme.textStyles.body2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        Text(value, style = MiuixTheme.textStyles.body1)
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

internal fun formatTime(epochSec: Long): String {
    if (epochSec <= 0L) return "-"
    return SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")).format(Date(epochSec * 1000L))
}
