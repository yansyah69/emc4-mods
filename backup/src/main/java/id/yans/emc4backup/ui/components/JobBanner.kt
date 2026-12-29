package id.yans.emc4backup.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.yans.emc4backup.data.JobProgress
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun JobBanner(
    progress: JobProgress,
    onDismiss: () -> Unit
) {
    if (!progress.running && !progress.finished) return
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        insideMargin = PaddingValues(16.dp),
        colors = CardDefaults.defaultColors(
            color = if (progress.running) {
                MiuixTheme.colorScheme.primaryContainer
            } else if (progress.failCount > 0) {
                MiuixTheme.colorScheme.errorContainer
            } else {
                MiuixTheme.colorScheme.surfaceContainer
            }
        )
    ) {
        Text(
            text = progress.title.ifBlank { if (progress.running) "Sedang berjalan" else "Selesai" },
            style = MiuixTheme.textStyles.title3
        )
        Spacer(Modifier.height(6.dp))
        if (progress.running) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (progress.packageName.isNotBlank()) {
                    AppIcon(
                        packageName = progress.packageName,
                        labelHint = progress.displayName(),
                        size = 36.dp
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = buildString {
                        append(progress.displayName().ifBlank { "Menyiapkan" })
                        if (progress.stage.isNotBlank()) append(" · ${progress.stage}")
                        if (progress.total > 0) append(" · ${progress.current}/${progress.total}")
                    },
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress = progress.safePercent())
        } else {
            Text(
                text = "Berhasil ${progress.successCount} · Gagal ${progress.failCount}",
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.body2
            )
            if (!progress.error.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(progress.error ?: "", color = MiuixTheme.colorScheme.error)
            }
            Spacer(Modifier.height(8.dp))
            TextButton(text = "Tutup", onClick = onDismiss)
        }
        if (progress.log.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column {
                progress.log.takeLast(4).forEach { line ->
                    Text(
                        text = line,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.body2,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
