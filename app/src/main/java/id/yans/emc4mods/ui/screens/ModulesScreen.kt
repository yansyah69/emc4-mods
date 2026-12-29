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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.BatteryLiveInfo
import id.yans.emc4mods.data.EmcConfig
import id.yans.emc4mods.data.MonetManager
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.ui.components.CompactActionButton
import id.yans.emc4mods.ui.components.CompactToggleRow
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.SectionHeader
import id.yans.emc4mods.ui.components.SegmentedOptionRow
import id.yans.emc4mods.ui.components.StatusPill
import id.yans.emc4mods.ui.theme.EmcColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private val WATT_PRESETS = listOf(10, 18, 33, 45, 67, 90)

@Composable
fun ModulesScreen(
    config: EmcConfig,
    onUpdateConfig: ((EmcConfig) -> EmcConfig) -> Unit
) {
    var battery by remember { mutableStateOf<BatteryLiveInfo?>(null) }
    var monetStatus by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        while (true) {
            battery = SystemMonitor.readBatteryLive()
            delay(2500L)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "90W HyperCharge Turbo Control",
                badgeText = if (config.chargingControlEnabled) "${config.chargingWattLimit}W LIMIT" else "STOCK 90W",
                badgeColor = if (config.chargingControlEnabled) EmcColors.Amber else EmcColors.Cyan,
                badgeBg = if (config.chargingControlEnabled) EmcColors.AmberDim else EmcColors.CyanDim
            )
        }

        item {
            EmcCard {
                CompactToggleRow(
                    title = "Batas Daya Pengisian",
                    subtitle = "Kontrol arus charger POCO F7 secara native lewat emc4modsd (10W–90W).",
                    checked = config.chargingControlEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(chargingControlEnabled = enabled) }
                    },
                    accentColor = EmcColors.Amber
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WATT_PRESETS.forEach { watt ->
                        val selected = config.chargingWattLimit == watt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) EmcColors.AmberDim else EmcColors.SurfaceElevated)
                                .border(
                                    1.dp,
                                    if (selected) EmcColors.Amber else EmcColors.CardBorder,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable {
                                    onUpdateConfig {
                                        it.copy(
                                            chargingControlEnabled = watt < 90,
                                            chargingWattLimit = watt
                                        )
                                    }
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${watt}W",
                                color = if (selected) EmcColors.Amber else EmcColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Slider(
                    value = config.chargingWattLimit.toFloat(),
                    onValueChange = { v ->
                        val w = v.roundToInt().coerceIn(10, 90)
                        onUpdateConfig { it.copy(chargingWattLimit = w) }
                    },
                    valueRange = 10f..90f,
                    colors = SliderDefaults.colors(
                        thumbColor = EmcColors.Amber,
                        activeTrackColor = EmcColors.Amber,
                        inactiveTrackColor = EmcColors.SurfaceElevated
                    )
                )

                val batt = battery
                if (batt != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmcColors.SurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "Live: %.1fW · %dmV · %+dmA · %.1f°C",
                                batt.watts,
                                batt.voltageMv,
                                batt.currentMa,
                                batt.tempC
                            ),
                            color = EmcColors.TextPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        StatusPill(
                            text = "${batt.capacity}%",
                            textColor = EmcColors.Teal,
                            bgColor = EmcColors.TealDim
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Monet Color Engine")
        }

        item {
            EmcCard {
                Text(
                    text = "Warna Aksen Sistem (Rootless IPC)",
                    color = EmcColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MonetManager.colorOptions.forEach { opt ->
                        val selected = config.monetColor == opt.id
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(opt.previewColor))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) EmcColors.TextPrimary else EmcColors.CardBorder,
                                    shape = CircleShape
                                )
                                .clickable {
                                    onUpdateConfig { it.copy(monetColor = opt.id) }
                                }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                SegmentedOptionRow(
                    options = MonetManager.styleOptions.map { it.id to it.label },
                    selectedId = config.monetStyle,
                    onSelect = { style ->
                        onUpdateConfig { it.copy(monetStyle = style) }
                    }
                )

                Spacer(Modifier.height(10.dp))

                CompactActionButton(
                    text = "Terapkan Tema Monet",
                    onClick = {
                        scope.launch {
                            val ok = MonetManager.apply(config.monetColor, config.monetStyle)
                            monetStatus = if (ok) "Perintah Monet dikirim ke daemon."
                            else "Gagal mengirim perintah Monet."
                        }
                    }
                )

                if (!monetStatus.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = monetStatus ?: "",
                        color = EmcColors.Teal,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Phase B · Native System",
                badgeText = "HOOKS",
                badgeColor = EmcColors.Cyan,
                badgeBg = EmcColors.CyanDim
            )
        }

        item {
            EmcCard {
                CompactToggleRow(
                    title = "CorePatch",
                    subtitle = "Izinkan APK sistem yang diubah/resign. Wajib untuk Settings & SystemUI.",
                    checked = config.corepatchEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(corepatchEnabled = enabled) }
                    }
                )
                Spacer(Modifier.height(10.dp))
                CompactToggleRow(
                    title = "Disable Flag Secure",
                    subtitle = "Izinkan screenshot/rekam layar. Kosongkan daftar app = semua aplikasi.",
                    checked = config.disableFlagSecure,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(disableFlagSecure = enabled) }
                    },
                    accentColor = EmcColors.Amber
                )
                Spacer(Modifier.height(10.dp))
                CompactToggleRow(
                    title = "Device Spoofer",
                    subtitle = "Spoof Build + properti native untuk app target. Isi field di tab Integrity.",
                    checked = config.deviceSpoofEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(deviceSpoofEnabled = enabled) }
                    }
                )
            }
        }

        item {
            SectionHeader(
                title = "Phase C · SystemUI & Island",
                badgeText = "SYSTEMUI",
                badgeColor = EmcColors.Amber,
                badgeBg = EmcColors.AmberDim
            )
        }

        item {
            EmcCard {
                CompactToggleRow(
                    title = "Hide Privacy Dot",
                    subtitle = "Sembunyikan titik hijau kamera/mikrofon di status bar.",
                    checked = config.hidePrivacyDot,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(hidePrivacyDot = enabled) }
                    }
                )
                Spacer(Modifier.height(10.dp))
                CompactToggleRow(
                    title = "HyperIsland Glow",
                    subtitle = "Aktifkan efek glow Dynamic Island sesuai config.",
                    checked = config.hyperislandGlow,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(hyperislandGlow = enabled) }
                    },
                    accentColor = EmcColors.Amber
                )
                Spacer(Modifier.height(10.dp))
                CompactToggleRow(
                    title = "Media Island",
                    subtitle = "Kontrol tampilan media island HyperOS.",
                    checked = config.hyperislandMedia,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(hyperislandMedia = enabled) }
                    }
                )
                Spacer(Modifier.height(10.dp))
                CompactToggleRow(
                    title = "Charging Island",
                    subtitle = "Tampilkan island saat pengisian 90W.",
                    checked = config.hyperislandCharging,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(hyperislandCharging = enabled) }
                    },
                    accentColor = EmcColors.Amber
                )
                Spacer(Modifier.height(10.dp))
                CompactToggleRow(
                    title = "Media Progress Style",
                    subtitle = "Gaya progress bar media di notification shade.",
                    checked = config.mediaProgressStyle,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(mediaProgressStyle = enabled) }
                    }
                )
            }
        }
    }
}
