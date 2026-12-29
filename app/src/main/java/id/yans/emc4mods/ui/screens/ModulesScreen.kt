package id.yans.emc4mods.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.BatteryLiveInfo
import id.yans.emc4mods.data.EmcConfig
import id.yans.emc4mods.data.MonetManager
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.SectionTitle
import id.yans.emc4mods.ui.components.SelectableChip
import id.yans.emc4mods.ui.components.StatusBadge
import id.yans.emc4mods.ui.components.ToggleRow
import id.yans.emc4mods.ui.theme.EmcColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private data class RoadmapFeature(
    val title: String,
    val description: String
)

private val stage2Roadmap = listOf(
    RoadmapFeature("HyperIsland Dynamic Glow", "Efek cahaya tepi dinamis pada HyperIsland HyperOS 4"),
    RoadmapFeature("HyperCharging Island", "Animasi pengisian daya 90W interaktif di pulau notifikasi"),
    RoadmapFeature("Media Progress Style", "Gaya waveform & liquid progress bar di pemutar media"),
    RoadmapFeature("iOS Glass Control Center", "Efek kaca transparan modern pada Control Center"),
    RoadmapFeature("Chain Start Guard", "Cegah aplikasi membangunkan layanan rantai di latar belakang"),
    RoadmapFeature("Disable Flag Secure", "Izinkan screenshot & screen record di aplikasi terproteksi"),
    RoadmapFeature("CorePatch", "Lewati verifikasi tanda tangan & downgrade APK sistem"),
    RoadmapFeature("Privacy & Spoofing", "Sembunyikan Opsi Pengembang, Mock Location, & Spoof Game")
)

private val wattPresets = listOf(10, 18, 33, 45, 67, 90)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModulesScreen(
    config: EmcConfig,
    onUpdateConfig: ((EmcConfig) -> EmcConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var batteryLive by remember { mutableStateOf<BatteryLiveInfo?>(null) }
    var sliderWatts by remember(config.chargingWattLimit) {
        mutableFloatStateOf(config.chargingWattLimit.toFloat())
    }

    LaunchedEffect(Unit) {
        while (true) {
            batteryLive = SystemMonitor.readBatteryLive()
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
        // Monet Color Engine
        EmcCard {
            SectionTitle(
                title = "Monet Color Engine",
                subtitle = "Ubah warna aksen Material You secara langsung tanpa reboot"
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Pilihan Warna",
                color = EmcColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonetManager.colorOptions.forEach { opt ->
                    val selected = config.monetColor == opt.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            onUpdateConfig { it.copy(monetColor = opt.id) }
                            scope.launch {
                                val ok = MonetManager.apply(opt.id, config.monetStyle)
                                val msg = if (ok) {
                                    "Monet diterapkan: ${opt.label}"
                                } else {
                                    "Gagal menerapkan Monet (butuh root)"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(opt.previewColor))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else EmcColors.Stroke,
                                    shape = CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = opt.label,
                            color = if (selected) EmcColors.TextPrimary else EmcColors.TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Gaya Palet",
                color = EmcColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MonetManager.styleOptions.forEach { style ->
                    SelectableChip(
                        label = style.label,
                        selected = config.monetStyle == style.id,
                        accentColor = EmcColors.Emerald,
                        onClick = {
                            onUpdateConfig { it.copy(monetStyle = style.id) }
                            scope.launch {
                                val ok = MonetManager.apply(config.monetColor, style.id)
                                if (ok) {
                                    Toast.makeText(
                                        context,
                                        "Gaya Monet: ${style.label}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    )
                }
            }
        }

        // Charging Control (90W HyperCharge Turbo)
        EmcCard {
            ToggleRow(
                title = "Charging Control (90W)",
                description = "Batasi daya pengisian HyperCharge Turbo untuk jaga suhu baterai",
                checked = config.chargingControlEnabled,
                onCheckedChange = { enabled ->
                    onUpdateConfig { it.copy(chargingControlEnabled = enabled) }
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val live = batteryLive
                val liveWattsStr = if (live != null) {
                    String.format(Locale.US, "%.1fW / 90W", live.watts)
                } else {
                    "--.-W / 90W"
                }
                StatusBadge(
                    text = liveWattsStr,
                    accentColor = EmcColors.Emerald,
                    backgroundColor = EmcColors.EmeraldDim
                )
                Text(
                    text = live?.let { "${it.status} · ${it.capacity}% · ${it.currentMa} mA" }
                        ?: "Membaca sensor...",
                    color = EmcColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Batas Target Daya",
                    color = EmcColors.TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "${sliderWatts.roundToInt()}W",
                    color = EmcColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = sliderWatts,
                onValueChange = { sliderWatts = it },
                onValueChangeFinished = {
                    onUpdateConfig { it.copy(chargingWattLimit = sliderWatts.roundToInt().coerceIn(10, 90)) }
                },
                valueRange = 10f..90f,
                colors = SliderDefaults.colors(
                    thumbColor = EmcColors.Emerald,
                    activeTrackColor = EmcColors.Emerald,
                    inactiveTrackColor = EmcColors.PillOff
                )
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                wattPresets.forEach { preset ->
                    SelectableChip(
                        label = "${preset}W",
                        selected = config.chargingWattLimit == preset,
                        accentColor = EmcColors.Emerald,
                        onClick = {
                            sliderWatts = preset.toFloat()
                            onUpdateConfig { it.copy(chargingWattLimit = preset) }
                        }
                    )
                }
            }
        }

        // Tahap 2 Preview Section
        EmcCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(
                    title = "Tahap 2 — Segera Hadir",
                    subtitle = "Modul SystemUI, HyperIsland & Privasi",
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(
                    text = "Roadmap",
                    accentColor = EmcColors.Amber,
                    backgroundColor = EmcColors.AmberDim
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            stage2Roadmap.forEachIndexed { idx, item ->
                if (idx > 0) {
                    HorizontalDivider(
                        color = EmcColors.Stroke,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
                ToggleRow(
                    title = item.title,
                    description = item.description,
                    checked = false,
                    enabled = false,
                    onCheckedChange = {}
                )
            }
        }
    }
}
