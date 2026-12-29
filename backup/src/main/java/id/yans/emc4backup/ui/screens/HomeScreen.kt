package id.yans.emc4backup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import id.yans.emc4backup.data.BackupArchive
import id.yans.emc4backup.data.JobProgress
import id.yans.emc4backup.data.ProbeStatus
import id.yans.emc4backup.ui.components.AppIcon
import id.yans.emc4backup.ui.components.JobBanner
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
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
    val ready = probe.root && probe.arm64 && probe.tarReady

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = "EMC4 Backup",
            largeTitle = "EMC4 Backup",
            subtitle = if (ready) "Siap mencadangkan data aplikasi" else "Menunggu root ARM64",
            scrollBehavior = scrollBehavior
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item { JobBanner(progress = progress, onDismiss = onDismissResult) }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    insideMargin = PaddingValues(18.dp),
                    colors = CardDefaults.defaultColors(
                        color = if (ready) {
                            MiuixTheme.colorScheme.primaryContainer
                        } else {
                            MiuixTheme.colorScheme.surfaceContainer
                        }
                    )
                ) {
                    Text(
                        text = if (ready) "Perangkat siap" else "Belum siap",
                        style = MiuixTheme.textStyles.title2,
                        color = if (ready) {
                            MiuixTheme.colorScheme.onPrimaryContainer
                        } else {
                            MiuixTheme.colorScheme.onSurface
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = probe.message,
                        style = MiuixTheme.textStyles.body2,
                        color = if (ready) {
                            MiuixTheme.colorScheme.onPrimaryContainer
                        } else {
                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip("Root", probe.root)
                        StatusChip("ARM64", probe.arm64)
                        StatusChip(probe.engine.ifBlank { "Engine" }, probe.engine.isNotBlank())
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(text = "Periksa ulang", onClick = onRefresh)
                }
            }

            item { SmallTitle(text = "Tindakan") }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionTile(
                        modifier = Modifier.weight(1f),
                        title = if (selectedCount > 0) "Backup $selectedCount" else "Backup",
                        summary = if (selectedCount > 0) "Aplikasi terpilih" else "Pilih aplikasi",
                        emphasized = true,
                        onClick = onOpenApps
                    )
                    ActionTile(
                        modifier = Modifier.weight(1f),
                        title = "Restore",
                        summary = "${archives.size} arsip",
                        emphasized = false,
                        onClick = onOpenArchive
                    )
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
                        Text("Belum ada cadangan", style = MiuixTheme.textStyles.title3)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Pilih aplikasi, lalu jalankan backup.",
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
                        if (last.apps.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                last.apps.take(6).forEach { app ->
                                    AppIcon(
                                        packageName = app.packageName,
                                        labelHint = app.label.ifBlank { app.packageName },
                                        size = 36.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, ok: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (ok) MiuixTheme.colorScheme.surface.copy(alpha = 0.72f)
                else MiuixTheme.colorScheme.errorContainer
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(
                    if (ok) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.error
                )
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MiuixTheme.textStyles.body2)
    }
}

@Composable
private fun ActionTile(
    modifier: Modifier,
    title: String,
    summary: String,
    emphasized: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.height(118.dp),
        insideMargin = PaddingValues(16.dp),
        colors = CardDefaults.defaultColors(
            color = if (emphasized) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.surfaceContainer
            }
        ),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.title3,
            color = if (emphasized) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = summary,
            style = MiuixTheme.textStyles.body2,
            color = if (emphasized) {
                MiuixTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
            } else {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            }
        )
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
