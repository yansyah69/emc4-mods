package id.yans.emc4mods.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.DaemonStatus
import id.yans.emc4mods.data.EmcBridge
import id.yans.emc4mods.data.EmcConfig
import id.yans.emc4mods.data.InstalledAppInfo
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.service.FpsOverlayService
import id.yans.emc4mods.ui.components.CompactActionButton
import id.yans.emc4mods.ui.components.CompactToggleRow
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.SectionHeader
import id.yans.emc4mods.ui.components.SegmentedOptionRow
import id.yans.emc4mods.ui.components.StatusPill
import id.yans.emc4mods.ui.theme.EmcColors
import kotlinx.coroutines.delay
import java.util.Locale

private val THERMAL_OPTIONS = listOf(
    "stock" to "Stock",
    "balanced" to "Balanced",
    "gaming" to "Gaming",
    "extreme" to "Extreme"
)

private val THERMAL_CYCLE = listOf("balanced", "gaming", "extreme", "stock")

private val OVERLAY_OPTIONS = listOf(
    FpsOverlayService.MODE_OFF to "OFF",
    FpsOverlayService.MODE_COMPACT to "Compact",
    FpsOverlayService.MODE_DETAILED to "Detailed"
)

private fun thermalLabel(id: String): String = when (id.lowercase()) {
    "balanced" -> "Balanced"
    "gaming" -> "Gaming"
    "extreme" -> "Extreme"
    else -> "Stock"
}

private fun nextThermalProfile(current: String): String {
    val idx = THERMAL_CYCLE.indexOf(current.lowercase())
    return if (idx < 0) "gaming" else THERMAL_CYCLE[(idx + 1) % THERMAL_CYCLE.size]
}

@Composable
fun GamesScreen(
    config: EmcConfig,
    onUpdateConfig: ((EmcConfig) -> EmcConfig) -> Unit
) {
    val context = LocalContext.current
    var liveStatus by remember { mutableStateOf(DaemonStatus()) }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var showPerAppThermalDialog by remember { mutableStateOf(false) }
    var showBypassGamesDialog by remember { mutableStateOf(false) }
    var overlayNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        installedApps = SystemMonitor.loadUserApps(context)
        while (true) {
            liveStatus = EmcBridge.readStatus()
            delay(2500L)
        }
    }

    val appLabelMap = remember(installedApps) {
        installedApps.associate { it.packageName to it.label }
    }

    val liveTemp = if (liveStatus.boardTempC > 0.0) liveStatus.boardTempC else liveStatus.battTempC

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Global Thermal Profile
        item {
            SectionHeader(
                title = "Global Thermal Profile",
                badgeText = if (liveTemp > 0.0) {
                    String.format(Locale.US, "%.1f°C · %s", liveTemp, liveStatus.activeThermal.uppercase())
                } else {
                    config.thermalProfile.uppercase()
                },
                badgeColor = if (liveTemp >= 43.0) EmcColors.Amber else EmcColors.Cyan,
                badgeBg = if (liveTemp >= 43.0) EmcColors.AmberDim else EmcColors.CyanDim
            )
        }

        item {
            EmcCard {
                Text(
                    text = "Profil thermal bawaan saat di luar daftar aplikasi game (sconfig / balance_mode).",
                    color = EmcColors.TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                SegmentedOptionRow(
                    options = THERMAL_OPTIONS,
                    selectedId = config.thermalProfile,
                    onSelect = { prof ->
                        onUpdateConfig { it.copy(thermalProfile = prof) }
                    },
                    accentColor = EmcColors.Amber,
                    accentDim = EmcColors.AmberDim
                )
            }
        }

        // 2. Per-App Thermal Game List (NEW in Phase A!)
        item {
            SectionHeader(
                title = "Thermal Per-App (Game List)",
                badgeText = "${config.perAppThermal.size} APP",
                badgeColor = EmcColors.Amber,
                badgeBg = EmcColors.AmberDim
            )
        }

        item {
            EmcCard(
                borderColor = if (liveStatus.activeThermalSource == "per_app") EmcColors.Amber.copy(alpha = 0.55f)
                else EmcColors.CardBorder
            ) {
                Text(
                    text = "Daemon otomatis mengganti profil thermal saat aplikasi di daftar ini dibuka, dan mengembalikan ke global saat keluar.",
                    color = EmcColors.TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))

                if (config.perAppThermal.isEmpty()) {
                    Text(
                        text = "Belum ada profil per-app. Tekan tombol di bawah untuk menambahkan game.",
                        color = EmcColors.TextMuted,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    val entries = config.perAppThermal.entries.sortedBy {
                        (appLabelMap[it.key] ?: it.key).lowercase()
                    }
                    entries.forEachIndexed { idx, (pkg, prof) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = appLabelMap[pkg] ?: pkg,
                                    color = EmcColors.TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pkg,
                                    color = EmcColors.TextMuted,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EmcColors.AmberDim)
                                    .border(1.dp, EmcColors.Amber, RoundedCornerShape(8.dp))
                                    .clickable {
                                        val next = nextThermalProfile(prof)
                                        onUpdateConfig { cfg ->
                                            cfg.copy(perAppThermal = cfg.perAppThermal + (pkg to next))
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = thermalLabel(prof),
                                    color = EmcColors.Amber,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EmcColors.DangerDim)
                                    .clickable {
                                        onUpdateConfig { cfg ->
                                            cfg.copy(perAppThermal = cfg.perAppThermal - pkg)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "×",
                                    color = EmcColors.Danger,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        if (idx < entries.lastIndex) {
                            HorizontalDivider(color = EmcColors.CardBorder.copy(alpha = 0.65f))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                CompactActionButton(
                    text = "Tambah / Atur Aplikasi",
                    onClick = { showPerAppThermalDialog = true },
                    containerColor = EmcColors.Amber,
                    contentColor = androidx.compose.ui.graphics.Color(0xFF1C1304)
                )
            }
        }

        // 3. Display, Refresh Rate & FPS Overlay
        item {
            SectionHeader(title = "Display & FPS Monitor")
        }

        item {
            EmcCard {
                CompactToggleRow(
                    title = "Unlock 120 FPS",
                    subtitle = "Kunci refresh rate 120Hz untuk game dan sistem (min/peak/miui_refresh_rate).",
                    checked = config.unlock120Fps,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(unlock120Fps = enabled) }
                    }
                )
                HorizontalDivider(
                    color = EmcColors.CardBorder.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                CompactToggleRow(
                    title = "Disable Thermal Dimming",
                    subtitle = "Mencegah layar meredup otomatis saat suhu meningkat (thermal_max_brightness).",
                    checked = config.disableThermalDimming,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(disableThermalDimming = enabled) }
                    }
                )
                HorizontalDivider(
                    color = EmcColors.CardBorder.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                Text(
                    text = "FPS Monitor Overlay",
                    color = EmcColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                SegmentedOptionRow(
                    options = OVERLAY_OPTIONS,
                    selectedId = config.fpsOverlayMode,
                    onSelect = { mode ->
                        if (mode != FpsOverlayService.MODE_OFF && !Settings.canDrawOverlays(context)) {
                            overlayNotice = "Aktifkan izin Overlay (Tampil di atas aplikasi lain) dulu."
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } else {
                            overlayNotice = null
                            onUpdateConfig { it.copy(fpsOverlayMode = mode) }
                            FpsOverlayService.applyMode(context, mode)
                        }
                    }
                )
                if (!overlayNotice.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = overlayNotice ?: "",
                        color = EmcColors.Amber,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 4. Bypass Charging
        item {
            SectionHeader(
                title = "Bypass Charging (Auto Game)",
                badgeText = if (liveStatus.bypassActive) "ACTIVE" else "${config.bypassTargetGames.size} GAME",
                badgeColor = if (liveStatus.bypassActive) EmcColors.Teal else EmcColors.Cyan,
                badgeBg = if (liveStatus.bypassActive) EmcColors.TealDim else EmcColors.CyanDim
            )
        }

        item {
            EmcCard {
                CompactToggleRow(
                    title = "Aktifkan Bypass Charging",
                    subtitle = "Hentikan pengisian baterai otomatis saat game target di foreground & charger terpasang (fail-open).",
                    checked = config.bypassChargingEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(bypassChargingEnabled = enabled) }
                    },
                    accentColor = EmcColors.Teal
                )

                if (config.bypassTargetGames.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    config.bypassTargetGames.forEachIndexed { idx, pkg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = appLabelMap[pkg] ?: pkg,
                                    color = EmcColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pkg,
                                    color = EmcColors.TextMuted,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                text = "Bypass",
                                textColor = EmcColors.Teal,
                                bgColor = EmcColors.TealDim
                            )
                        }
                        if (idx < config.bypassTargetGames.lastIndex) {
                            HorizontalDivider(color = EmcColors.CardBorder.copy(alpha = 0.65f))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                CompactActionButton(
                    text = "Pilih Game Target Bypass (${config.bypassTargetGames.size})",
                    onClick = { showBypassGamesDialog = true },
                    containerColor = EmcColors.SurfaceElevated,
                    contentColor = EmcColors.Cyan
                )
            }
        }
    }

    if (showPerAppThermalDialog) {
        PerAppThermalPickerDialog(
            apps = installedApps,
            initialMap = config.perAppThermal,
            onDismiss = { showPerAppThermalDialog = false },
            onSave = { updatedMap ->
                onUpdateConfig { it.copy(perAppThermal = updatedMap) }
                showPerAppThermalDialog = false
            }
        )
    }

    if (showBypassGamesDialog) {
        MultiAppPickerDialog(
            title = "Game Target Bypass Charging",
            apps = installedApps,
            selectedPackages = config.bypassTargetGames.toSet(),
            onDismiss = { showBypassGamesDialog = false },
            onSave = { selected ->
                onUpdateConfig { it.copy(bypassTargetGames = selected.sorted()) }
                showBypassGamesDialog = false
            }
        )
    }
}

@Composable
private fun PerAppThermalPickerDialog(
    apps: List<InstalledAppInfo>,
    initialMap: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (Map<String, String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var workingMap by remember(initialMap) { mutableStateOf(initialMap) }

    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps
        else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EmcColors.Surface,
        title = {
            Text(
                text = "Atur Thermal Per-App",
                color = EmcColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = "Cari game / aplikasi...",
                            fontSize = 12.sp,
                            color = EmcColors.TextMuted,
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmcColors.Amber,
                        unfocusedBorderColor = EmcColors.CardBorder,
                        focusedTextColor = EmcColors.TextPrimary,
                        unfocusedTextColor = EmcColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Ketuk aplikasi untuk mengaktifkan / mengganti profil (Gaming → Extreme → Balanced → Stock → Off).",
                    color = EmcColors.TextMuted,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val assigned = workingMap[app.packageName]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    workingMap = when (assigned) {
                                        null -> workingMap + (app.packageName to "gaming")
                                        "gaming" -> workingMap + (app.packageName to "extreme")
                                        "extreme" -> workingMap + (app.packageName to "balanced")
                                        "balanced" -> workingMap + (app.packageName to "stock")
                                        else -> workingMap - app.packageName
                                    }
                                }
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = app.label,
                                    color = EmcColors.TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    color = EmcColors.TextMuted,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                text = if (assigned == null) "Off" else thermalLabel(assigned),
                                textColor = if (assigned == null) EmcColors.TextMuted else EmcColors.Amber,
                                bgColor = if (assigned == null) EmcColors.SurfaceElevated else EmcColors.AmberDim
                            )
                        }
                        HorizontalDivider(color = EmcColors.CardBorder.copy(alpha = 0.5f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(workingMap) }) {
                Text("Simpan (${workingMap.size})", color = EmcColors.Amber, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = EmcColors.TextSecondary)
            }
        }
    )
}
