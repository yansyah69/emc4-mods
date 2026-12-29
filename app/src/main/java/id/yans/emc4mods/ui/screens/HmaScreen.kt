package id.yans.emc4mods.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import id.yans.emc4mods.data.EmcConfig
import id.yans.emc4mods.data.InstalledAppInfo
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.ui.components.CompactActionButton
import id.yans.emc4mods.ui.components.CompactToggleRow
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.SectionHeader
import id.yans.emc4mods.ui.components.StatusPill
import id.yans.emc4mods.ui.theme.EmcColors

private val PRESET_STORAGE_PATHS = listOf(
    "/sdcard/TWRP",
    "/sdcard/Fox",
    "/sdcard/KernelSU",
    "/sdcard/Magisk",
    "/sdcard/LSPosed",
    "/sdcard/Download/DNA"
)

@Composable
fun HmaScreen(
    config: EmcConfig,
    onUpdateConfig: ((EmcConfig) -> EmcConfig) -> Unit
) {
    val context = LocalContext.current
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var customPathInput by remember { mutableStateOf("") }
    var showStorageAppsDialog by remember { mutableStateOf(false) }
    var showHmaAppsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        installedApps = SystemMonitor.loadUserApps(context)
    }

    val appLabelMap = remember(installedApps) {
        installedApps.associate { it.packageName to it.label }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            EmcCard(borderColor = EmcColors.Cyan.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Text(
                            text = "FuseHide & Native HMA",
                            color = EmcColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Hook native membaca config.json. FuseHide Fase B bersifat best-effort; MediaProvider menyusul.",
                            color = EmcColors.TextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = if (config.hmaEnabled || config.fuseHideEnabled) "ACTIVE" else "IDLE",
                        textColor = if (config.hmaEnabled || config.fuseHideEnabled) EmcColors.Teal else EmcColors.Cyan,
                        bgColor = if (config.hmaEnabled || config.fuseHideEnabled) EmcColors.TealDim else EmcColors.CyanDim
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "FuseHide · Storage Paths",
                badgeText = "${config.hiddenStoragePaths.size} PATH"
            )
        }

        item {
            EmcCard {
                CompactToggleRow(
                    title = "Aktifkan FuseHide",
                    subtitle = "Sembunyikan path untuk app target. Filter FUSE sistem butuh MediaProvider.",
                    checked = config.fuseHideEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(fuseHideEnabled = enabled) }
                    }
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PRESET_STORAGE_PATHS.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { path ->
                                val active = path in config.hiddenStoragePaths
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) EmcColors.CyanDim else EmcColors.SurfaceElevated)
                                        .border(
                                            1.dp,
                                            if (active) EmcColors.Cyan else EmcColors.CardBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            onUpdateConfig { cfg ->
                                                val next = cfg.hiddenStoragePaths.toMutableList()
                                                if (active) next.remove(path) else next.add(path)
                                                cfg.copy(hiddenStoragePaths = next.distinct())
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = path.removePrefix("/sdcard/"),
                                        color = if (active) EmcColors.Cyan else EmcColors.TextSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    val customOnly = config.hiddenStoragePaths.filterNot { it in PRESET_STORAGE_PATHS }
                    if (customOnly.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        customOnly.forEach { path ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(EmcColors.SurfaceElevated)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = path,
                                    color = EmcColors.TextPrimary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = "Hapus",
                                    color = EmcColors.Danger,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.clickable {
                                        onUpdateConfig { cfg ->
                                            cfg.copy(hiddenStoragePaths = cfg.hiddenStoragePaths - path)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customPathInput,
                            onValueChange = { customPathInput = it },
                            placeholder = {
                                Text(
                                    text = "/sdcard/FolderCustom",
                                    fontSize = 12.sp,
                                    color = EmcColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmcColors.Cyan,
                                unfocusedBorderColor = EmcColors.CardBorder,
                                focusedTextColor = EmcColors.TextPrimary,
                                unfocusedTextColor = EmcColors.TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmcColors.CyanDim)
                                .border(1.dp, EmcColors.Cyan, RoundedCornerShape(10.dp))
                                .clickable {
                                    val clean = customPathInput.trim()
                                    if (clean.startsWith("/")) {
                                        onUpdateConfig { cfg ->
                                            cfg.copy(hiddenStoragePaths = (cfg.hiddenStoragePaths + clean).distinct())
                                        }
                                        customPathInput = ""
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = "Tambah",
                                color = EmcColors.Cyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    CompactActionButton(
                        text = "Pilih Aplikasi Target FuseHide (${config.hiddenStorageTargetApps.size})",
                        onClick = { showStorageAppsDialog = true },
                        containerColor = EmcColors.SurfaceElevated,
                        contentColor = EmcColors.Cyan
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "HMA · Hide My Applist Targets",
                badgeText = "${config.hmaTargetApps.size} APP",
                badgeColor = EmcColors.Teal,
                badgeBg = EmcColors.TealDim
            )
        }

        item {
            EmcCard {
                CompactToggleRow(
                    title = "Aktifkan HMA",
                    subtitle = "Sembunyikan Magisk/KSU/LSPosed/Emc-4 dari aplikasi target.",
                    checked = config.hmaEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(hmaEnabled = enabled) }
                    },
                    accentColor = EmcColors.Teal
                )
                Spacer(Modifier.height(10.dp))
                if (config.hmaTargetApps.isEmpty()) {
                    Text(
                        text = "Belum ada aplikasi target (mis. m-banking / e-wallet). Pilih aplikasi di bawah.",
                        color = EmcColors.TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    config.hmaTargetApps.forEachIndexed { idx, pkg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp)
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
                            Text(
                                text = "Hapus",
                                color = EmcColors.Danger,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.clickable {
                                    onUpdateConfig { cfg ->
                                        cfg.copy(hmaTargetApps = cfg.hmaTargetApps - pkg)
                                    }
                                }
                            )
                        }
                        if (idx < config.hmaTargetApps.lastIndex) {
                            HorizontalDivider(color = EmcColors.CardBorder.copy(alpha = 0.65f))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                CompactActionButton(
                    text = "Pilih Aplikasi Target HMA",
                    onClick = { showHmaAppsDialog = true }
                )
            }
        }
    }

    if (showStorageAppsDialog) {
        MultiAppPickerDialog(
            title = "Target FuseHide (Storage Hide)",
            apps = installedApps,
            selectedPackages = config.hiddenStorageTargetApps.toSet(),
            onDismiss = { showStorageAppsDialog = false },
            onSave = { selected ->
                onUpdateConfig { it.copy(hiddenStorageTargetApps = selected.sorted()) }
                showStorageAppsDialog = false
            }
        )
    }

    if (showHmaAppsDialog) {
        MultiAppPickerDialog(
            title = "Target HMA (Banking / E-Wallet)",
            apps = installedApps,
            selectedPackages = config.hmaTargetApps.toSet(),
            onDismiss = { showHmaAppsDialog = false },
            onSave = { selected ->
                onUpdateConfig { it.copy(hmaTargetApps = selected.sorted()) }
                showHmaAppsDialog = false
            }
        )
    }
}

@Composable
internal fun MultiAppPickerDialog(
    title: String,
    apps: List<InstalledAppInfo>,
    selectedPackages: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selected by remember(selectedPackages) { mutableStateOf(selectedPackages) }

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
                text = title,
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
                            text = "Cari nama atau package...",
                            fontSize = 12.sp,
                            color = EmcColors.TextMuted,
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmcColors.Cyan,
                        unfocusedBorderColor = EmcColors.CardBorder,
                        focusedTextColor = EmcColors.TextPrimary,
                        unfocusedTextColor = EmcColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val isChecked = app.packageName in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (isChecked) selected - app.packageName
                                    else selected + app.packageName
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + app.packageName
                                    else selected - app.packageName
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = EmcColors.Cyan,
                                    uncheckedColor = EmcColors.TextMuted
                                )
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 4.dp)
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
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selected) }) {
                Text("Simpan (${selected.size})", color = EmcColors.Cyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = EmcColors.TextSecondary)
            }
        }
    )
}
