package id.yans.emc4mods.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.EmcConfig
import id.yans.emc4mods.data.InstalledModule
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.SectionTitle
import id.yans.emc4mods.ui.components.SelectableChip
import id.yans.emc4mods.ui.components.StatusBadge
import id.yans.emc4mods.ui.theme.EmcColors
import kotlinx.coroutines.launch

private val storagePresets = listOf("TWRP", "Fox", "KernelSU", "Magisk", "LSPosed", "SwiftBackup")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HmaScreen(
    config: EmcConfig,
    onUpdateConfig: ((EmcConfig) -> EmcConfig) -> Unit
) {
    val scope = rememberCoroutineScope()
    var modules by remember { mutableStateOf<List<InstalledModule>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var showStorageModal by remember { mutableStateOf(false) }

    fun refreshModules() {
        scope.launch {
            loading = true
            modules = SystemMonitor.listInstalledModules()
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshModules()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hidden Storage Paths card
        EmcCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(
                    title = "Hidden Storage Paths",
                    subtitle = "Konfigurasi daftar folder /sdcard yang disembunyikan (Tahap 2)",
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(
                    text = "${config.hiddenStoragePaths.size} Path",
                    accentColor = EmcColors.ActionBlue,
                    backgroundColor = EmcColors.ActionBlueDim
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (config.hiddenStoragePaths.isEmpty()) {
                Text(
                    text = "Belum ada folder yang ditambahkan. Gunakan tombol di bawah untuk mengatur preset.",
                    color = EmcColors.TextSecondary,
                    fontSize = 12.sp
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    config.hiddenStoragePaths.forEach { path ->
                        SelectableChip(
                            label = "/sdcard/$path",
                            selected = true,
                            accentColor = EmcColors.Emerald,
                            onClick = { showStorageModal = true }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { showStorageModal = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmcColors.ActionBlue,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Kelola Hidden Storage Paths",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }

        // Installed modules list
        EmcCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(
                    title = "Modul Root Terpasang",
                    subtitle = "Pemindaian /data/adb/modules (LSPosed, HMA, TrickyStore, dll.)",
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { refreshModules() }) {
                    Text(
                        text = "Muat Ulang",
                        color = EmcColors.ActionBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (loading) {
                Text(
                    text = "Memindai /data/adb/modules...",
                    color = EmcColors.TextSecondary,
                    fontSize = 13.sp
                )
            } else if (modules.isEmpty()) {
                Text(
                    text = "Tidak ada modul terdeteksi atau akses root belum diberikan.",
                    color = EmcColors.TextSecondary,
                    fontSize = 13.sp
                )
            } else {
                modules.forEachIndexed { idx, mod ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = EmcColors.Stroke,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mod.name,
                                color = EmcColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${mod.id} · ${mod.version}",
                                color = EmcColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        StatusBadge(
                            text = if (mod.enabled) "Aktif" else "Nonaktif",
                            accentColor = if (mod.enabled) EmcColors.Emerald else EmcColors.Amber,
                            backgroundColor = if (mod.enabled) EmcColors.EmeraldDim else EmcColors.AmberDim
                        )
                    }
                }
            }
        }
    }

    if (showStorageModal) {
        HiddenStorageDialog(
            currentPaths = config.hiddenStoragePaths,
            onDismiss = { showStorageModal = false },
            onSave = { updated ->
                onUpdateConfig { it.copy(hiddenStoragePaths = updated) }
                showStorageModal = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HiddenStorageDialog(
    currentPaths: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    var paths by remember { mutableStateOf(currentPaths) }
    var input by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EmcColors.Card,
        title = {
            Text(
                text = "Hidden Storage Paths",
                color = EmcColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilih preset atau masukkan path relatif di dalam /sdcard/:",
                    color = EmcColors.TextSecondary,
                    fontSize = 12.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    storagePresets.forEach { preset ->
                        val active = paths.contains(preset)
                        SelectableChip(
                            label = preset,
                            selected = active,
                            accentColor = EmcColors.Emerald,
                            onClick = {
                                paths = if (active) paths - preset else paths + preset
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Contoh: Download/Root", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmcColors.ActionBlue,
                            unfocusedBorderColor = EmcColors.Stroke,
                            focusedTextColor = EmcColors.TextPrimary,
                            unfocusedTextColor = EmcColors.TextPrimary
                        )
                    )
                    Button(
                        onClick = {
                            val clean = input.trim().removePrefix("/sdcard/").removePrefix("/")
                            if (clean.isNotEmpty() && !paths.contains(clean)) {
                                paths = paths + clean
                                input = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmcColors.ActionBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Tambah", fontSize = 12.sp)
                    }
                }
                if (paths.isNotEmpty()) {
                    HorizontalDivider(color = EmcColors.Stroke)
                    Text(
                        text = "Ketuk item untuk menghapus:",
                        color = EmcColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        paths.forEach { item ->
                            SelectableChip(
                                label = "$item ×",
                                selected = true,
                                accentColor = EmcColors.Danger,
                                onClick = { paths = paths - item }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(paths) }) {
                Text("Simpan", color = EmcColors.Emerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = EmcColors.TextSecondary)
            }
        }
    )
}
