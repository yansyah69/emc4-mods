package id.yans.emc4backup.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import id.yans.emc4backup.data.BackupSettings
import id.yans.emc4backup.data.ProbeStatus
import id.yans.emc4backup.data.SpeedMode
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    settings: BackupSettings,
    probe: ProbeStatus,
    onChange: (BackupSettings) -> Unit
) {
    val scrollBehavior = MiuixScrollBehavior()
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = "Setelan",
            largeTitle = "Setelan",
            subtitle = "Kecepatan, cakupan data, dan stabilitas",
            scrollBehavior = scrollBehavior
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item { SmallTitle(text = "Mode kecepatan") }
            item {
                SpeedCard(
                    selected = settings.speedMode == SpeedMode.KILAT,
                    title = SpeedMode.KILAT.label,
                    summary = SpeedMode.KILAT.summary,
                    onClick = { onChange(settings.copy(speedMode = SpeedMode.KILAT)) }
                )
            }
            item {
                SpeedCard(
                    selected = settings.speedMode == SpeedMode.TURBO,
                    title = SpeedMode.TURBO.label,
                    summary = SpeedMode.TURBO.summary,
                    onClick = { onChange(settings.copy(speedMode = SpeedMode.TURBO)) }
                )
            }

            item { SmallTitle(text = "Cakupan data") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    SwitchPreference(
                        title = "Sertakan APK",
                        summary = "Pasang ulang aplikasi jika belum ada saat restore",
                        checked = settings.flags.includeApk,
                        onCheckedChange = {
                            onChange(settings.copy(flags = settings.flags.copy(includeApk = it)))
                        }
                    )
                    SwitchPreference(
                        title = "Sertakan cache",
                        summary = "Cache tidak dibutuhkan untuk menjaga sesi login",
                        checked = settings.flags.includeCache,
                        onCheckedChange = {
                            onChange(settings.copy(flags = settings.flags.copy(includeCache = it)))
                        }
                    )
                    SwitchPreference(
                        title = "Data eksternal",
                        summary = "Android/data milik aplikasi",
                        checked = settings.flags.includeExternal,
                        onCheckedChange = {
                            onChange(settings.copy(flags = settings.flags.copy(includeExternal = it)))
                        }
                    )
                    SwitchPreference(
                        title = "File OBB",
                        summary = "Paket ekspansi game",
                        checked = settings.flags.includeObb,
                        onCheckedChange = {
                            onChange(settings.copy(flags = settings.flags.copy(includeObb = it)))
                        }
                    )
                    SwitchPreference(
                        title = "Media aplikasi",
                        summary = "Android/media",
                        checked = settings.flags.includeMedia,
                        onCheckedChange = {
                            onChange(settings.copy(flags = settings.flags.copy(includeMedia = it)))
                        }
                    )
                    SwitchPreference(
                        title = "Tampilkan aplikasi sistem",
                        summary = "Hati-hati: restore aplikasi sistem bisa mengganggu ROM",
                        checked = settings.flags.includeSystemApps,
                        onCheckedChange = {
                            onChange(settings.copy(flags = settings.flags.copy(includeSystemApps = it)))
                        }
                    )
                }
            }

            item { SmallTitle(text = "Catatan stabilitas") }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    insideMargin = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "Aplikasi dihentikan sebelum backup dan restore. Kepemilikan UID, izin runtime, dan konteks SELinux dikembalikan supaya data login tetap terbaca.",
                        style = MiuixTheme.textStyles.body1
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Lokasi arsip: ${settings.backupRoot}",
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.body2
                    )
                    Text(
                        text = "Engine ${probe.engine.ifBlank { "1.0.4" }} · ARM64",
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.body2
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Setelah factory reset, sebagian aplikasi yang memakai Android Keystore tetap meminta masuk ulang karena kunci perangkat ikut terhapus.",
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.body2
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedCard(
    selected: Boolean,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        insideMargin = PaddingValues(16.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick
    ) {
        Text(
            text = if (selected) "$title  ·  aktif" else title,
            style = MiuixTheme.textStyles.title3,
            color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = summary,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.body2
        )
    }
}
