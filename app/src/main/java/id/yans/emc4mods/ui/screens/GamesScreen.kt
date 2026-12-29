package id.yans.emc4mods.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.EmcConfig
import id.yans.emc4mods.data.InstalledAppInfo
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.service.FpsOverlayService
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.SectionTitle
import id.yans.emc4mods.ui.components.SelectableChip
import id.yans.emc4mods.ui.components.StatusBadge
import id.yans.emc4mods.ui.components.ToggleRow
import id.yans.emc4mods.ui.theme.EmcColors
import kotlinx.coroutines.delay
import java.util.Locale

private val thermalProfiles = listOf(
    "stock" to "Stock",
    "balanced" to "Balanced",
    "gaming" to "Gaming",
    "extreme" to "Extreme"
)

private val overlayModes = listOf(
    FpsOverlayService.MODE_OFF to "OFF",
    FpsOverlayService.MODE_COMPACT to "Compact (FPS)",
    FpsOverlayService.MODE_DETAILED to "Detailed (+°C & mA)"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamesScreen(
    config: EmcConfig,
    onUpdateConfig: ((EmcConfig) -> EmcConfig) -> Unit
) {
    val context = LocalContext.current
    var tempC by remember { mutableDoubleStateOf(0.0) }
    var showGamePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            tempC = SystemMonitor.readTemperatureC()
            delay(3000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Thermal Profile
        EmcCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(
                    title = "Thermal Profile",
                    subtitle = "Atur profil thermal_message/sconfig POCO F7",
                    modifier = Modifier.weight(1f)
                )
                val tempColor = when {
                    tempC >= 43.0 -> EmcColors.Danger
                    tempC >= 38.0 -> EmcColors.Amber
                    else -> EmcColors.Emerald
                }
                val tempBg = when {
                    tempC >= 43.0 -> EmcColors.DangerDim
                    tempC >= 38.0 -> EmcColors.AmberDim
                    else -> EmcColors.EmeraldDim
                }
                StatusBadge(
                    text = if (tempC > 0.0) String.format(Locale.US, "%.1f°C", tempC) else "--.-°C",
                    accentColor = tempColor,
                    backgroundColor = tempBg
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                thermalProfiles.forEach { (id, label) ->
                    SelectableChip(
                        label = label,
                        selected = config.thermalProfile == id,
                        accentColor = EmcColors.ActionBlue,
                        onClick = {
                            onUpdateConfig { it.copy(thermalProfile = id) }
                        }
                    )
                }
            }
        }

        // Performance & Display Toggles
        EmcCard {
            ToggleRow(
                title = "Unlock 120 FPS",
                description = "Kunci refresh rate minimum & maksimum ke 120 Hz di game & aplikasi",
                checked = config.unlock120Fps,
                onCheckedChange = { enabled ->
                    onUpdateConfig { it.copy(unlock120Fps = enabled) }
                }
            )
            HorizontalDivider(
                color = EmcColors.Stroke,
                modifier = Modifier.padding(vertical = 14.dp)
            )
            ToggleRow(
                title = "Disable Thermal Dimming",
                description = "Cegah layar meredup otomatis lewat thermal_max_brightness",
                checked = config.disableThermalDimming,
                onCheckedChange = { enabled ->
                    onUpdateConfig { it.copy(disableThermalDimming = enabled) }
                }
            )
        }

        // Bypass Charging
        EmcCard {
            ToggleRow(
                title = "Bypass Charging",
                description = "Hentikan pengisian baterai otomatis hanya saat game target terbuka & charger tercolok",
                checked = config.bypassChargingEnabled,
                onCheckedChange = { enabled ->
                    onUpdateConfig { it.copy(bypassChargingEnabled = enabled) }
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Game terpilih: ${config.bypassTargetGames.size}",
                    color = EmcColors.TextSecondary,
                    fontSize = 12.sp
                )
                Button(
                    onClick = { showGamePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmcColors.ActionBlue,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Pilih Target Games",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // FPS Monitor Overlay
        EmcCard {
            SectionTitle(
                title = "FPS Monitor Overlay",
                subtitle = "Pil mengambang real-time di atas game & aplikasi (bisa digeser)"
            )
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                overlayModes.forEach { (modeId, label) ->
                    SelectableChip(
                        label = label,
                        selected = config.fpsOverlayMode == modeId,
                        accentColor = EmcColors.Emerald,
                        onClick = {
                            if (modeId != FpsOverlayService.MODE_OFF && !Settings.canDrawOverlays(context)) {
                                Toast.makeText(
                                    context,
                                    "Izinkan 'Tampilkan di atas aplikasi lain' untuk Emc-4 Mods",
                                    Toast.LENGTH_LONG
                                ).show()
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                                return@SelectableChip
                            }
                            onUpdateConfig { it.copy(fpsOverlayMode = modeId) }
                            FpsOverlayService.applyMode(context, modeId)
                        }
                    )
                }
            }
        }
    }

    if (showGamePicker) {
        GamePickerDialog(
            selectedPackages = config.bypassTargetGames.toSet(),
            onDismiss = { showGamePicker = false },
            onSave = { selected ->
                onUpdateConfig { it.copy(bypassTargetGames = selected.toList().sorted()) }
                showGamePicker = false
            }
        )
    }
}

@Composable
private fun GamePickerDialog(
    selectedPackages: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    val context = LocalContext.current
    var allApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf(selectedPackages) }

    LaunchedEffect(Unit) {
        allApps = SystemMonitor.listUserApps(context)
        loading = false
    }

    val filtered = remember(allApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allApps else allApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EmcColors.Card,
        title = {
            Text(
                text = "Pilih Target Games (${chosen.size})",
                color = EmcColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari nama aplikasi / package...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmcColors.ActionBlue,
                        unfocusedBorderColor = EmcColors.Stroke,
                        focusedTextColor = EmcColors.TextPrimary,
                        unfocusedTextColor = EmcColors.TextPrimary
                    )
                )
                if (loading) {
                    Text(
                        text = "Memuat daftar aplikasi...",
                        color = EmcColors.TextSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            val isChecked = chosen.contains(app.packageName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        chosen = if (isChecked) {
                                            chosen - app.packageName
                                        } else {
                                            chosen + app.packageName
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        chosen = if (checked) {
                                            chosen + app.packageName
                                        } else {
                                            chosen - app.packageName
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = EmcColors.Emerald,
                                        uncheckedColor = EmcColors.TextSecondary,
                                        checkmarkColor = Color.Black
                                    )
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        color = EmcColors.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        color = EmcColors.TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(chosen) }) {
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
