package id.yans.emc4backup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import id.yans.emc4backup.data.AppLog
import id.yans.emc4backup.data.LogEntry
import id.yans.emc4backup.ui.components.AppIcon
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LogScreen(
    modifier: Modifier = Modifier,
    entries: List<LogEntry>
) {
    val scrollBehavior = MiuixScrollBehavior()
    val clipboard = LocalClipboardManager.current
    val newestFirst = entries.asReversed()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = "Log",
            largeTitle = "Log",
            subtitle = "${entries.size} catatan",
            scrollBehavior = scrollBehavior
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                text = "Salin",
                onClick = { clipboard.setText(AnnotatedString(AppLog.exportText())) }
            )
            TextButton(
                text = "Kosongkan",
                onClick = { AppLog.clear() }
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            if (newestFirst.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        insideMargin = PaddingValues(18.dp)
                    ) {
                        Text("Belum ada log", style = MiuixTheme.textStyles.title3)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Setiap backup, restore, dan error akan tercatat di sini.",
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            style = MiuixTheme.textStyles.body2
                        )
                    }
                }
            }
            items(newestFirst, key = { "${it.timestamp}-${it.action}-${it.packageName}-${it.message.hashCode()}" }) { entry ->
                LogRow(entry)
            }
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    val accent = when (entry.level) {
        "ERROR", "CRASH" -> MiuixTheme.colorScheme.error
        "WARN" -> MiuixTheme.colorScheme.primary
        else -> MiuixTheme.colorScheme.secondaryContainer
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        insideMargin = PaddingValues(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                    .background(accent)
            )
            Row(modifier = Modifier.padding(14.dp)) {
                if (entry.packageName.isNotBlank()) {
                    AppIcon(
                        packageName = entry.packageName,
                        labelHint = entry.label.ifBlank { entry.packageName },
                        size = 36.dp
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.label.ifBlank { entry.action },
                        style = MiuixTheme.textStyles.body1,
                        maxLines = 1
                    )
                    Text(
                        text = "${entry.formattedTime()} · ${entry.level} · ${entry.action}",
                        color = when (entry.level) {
                            "ERROR", "CRASH" -> MiuixTheme.colorScheme.error
                            "WARN" -> MiuixTheme.colorScheme.primary
                            else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                        },
                        style = MiuixTheme.textStyles.body2
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = entry.message,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.body2
                    )
                }
            }
        }
    }
}
