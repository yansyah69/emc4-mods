package id.yans.emc4mods.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.BridgeMode
import id.yans.emc4mods.data.HomeSnapshot
import id.yans.emc4mods.data.MemoryUsage
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.ui.components.CompactSpecRow
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.SectionHeader
import id.yans.emc4mods.ui.components.StatusPill
import id.yans.emc4mods.ui.theme.EmcColors
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf<HomeSnapshot?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            snapshot = SystemMonitor.readHomeSnapshot(context)
            delay(2500L)
        }
    }

    val snap = snapshot

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            EmcCard(
                borderColor = if (snap?.daemonActive == true) EmcColors.Teal.copy(alpha = 0.45f)
                else EmcColors.CardBorder
            ) {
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
                            text = if (snap?.daemonActive == true) "Emc4Core Active" else "Emc4Core Standby",
                            color = EmcColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        val detail = when {
                            snap == null -> "Memuat status daemon..."
                            snap.daemonActive -> "PID ${snap.daemonPid} · ${snap.bridgeMode.label}"
                            else -> "Daemon belum aktif (${snap.bridgeMode.label})"
                        }
                        Text(
                            text = detail,
                            color = EmcColors.TextSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = when (snap?.bridgeMode) {
                            BridgeMode.ROOTLESS -> "Rootless Native"
                            BridgeMode.KSU -> "Module Mode"
                            else -> "Offline"
                        },
                        textColor = when (snap?.bridgeMode) {
                            BridgeMode.ROOTLESS -> EmcColors.Teal
                            BridgeMode.KSU -> EmcColors.Cyan
                            else -> EmcColors.Danger
                        },
                        bgColor = when (snap?.bridgeMode) {
                            BridgeMode.ROOTLESS -> EmcColors.TealDim
                            BridgeMode.KSU -> EmcColors.CyanDim
                            else -> EmcColors.DangerDim
                        }
                    )
                }
            }
        }

        if (snap != null) {
            item {
                SectionHeader(title = "Resource & Telemetry")
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactMetricTile(
                        title = "RAM",
                        usage = snap.ram,
                        accent = EmcColors.Cyan,
                        modifier = Modifier.weight(1f)
                    )
                    CompactMetricTile(
                        title = "Storage",
                        usage = snap.storage,
                        accent = EmcColors.Amber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                val live = snap.liveStatus
                val temp = if (live.boardTempC > 0.0) live.boardTempC else live.battTempC
                EmcCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryCell(
                            label = "POWER",
                            value = String.format(Locale.US, "%.1f W", live.battWatts),
                            accent = EmcColors.Cyan,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryCell(
                            label = "TEMP",
                            value = if (temp > 0.0) String.format(Locale.US, "%.1f°C", temp) else "--",
                            accent = if (temp >= 43.0) EmcColors.Amber else EmcColors.Teal,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryCell(
                            label = "CURRENT",
                            value = String.format(Locale.US, "%+d mA", live.battCurrentMa),
                            accent = EmcColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryCell(
                            label = "THERMAL",
                            value = live.activeThermal.uppercase(),
                            accent = if (live.activeThermalSource == "per_app") EmcColors.Amber else EmcColors.Cyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Device Identity",
                    badgeText = snap.specs.codename.uppercase()
                )
            }

            item {
                EmcCard {
                    CompactSpecRow("Model", snap.specs.model)
                    CompactSpecRow("SoC", snap.specs.soc)
                    CompactSpecRow("HyperOS", snap.specs.hyperOs)
                    CompactSpecRow("Android", "${snap.specs.androidVersion} (API ${snap.specs.apiLevel})")
                    CompactSpecRow("Security Patch", snap.specs.securityPatch)
                    CompactSpecRow("Kernel", snap.specs.kernel)
                    CompactSpecRow("Build ID", snap.specs.buildId, showDivider = false)
                }
            }
        }
    }
}

@Composable
private fun CompactMetricTile(
    title: String,
    usage: MemoryUsage,
    accent: Color,
    modifier: Modifier = Modifier
) {
    EmcCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                color = EmcColors.TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${(usage.percent * 100f).roundToInt()}%",
                color = accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                softWrap = false
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { usage.percent },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = accent,
            trackColor = EmcColors.SurfaceElevated
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = String.format(Locale.US, "%.1f / %.1f GB", usage.usedGb, usage.totalGb),
            color = EmcColors.TextMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(EmcColors.SurfaceElevated)
            .border(1.dp, EmcColors.CardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = EmcColors.TextMuted,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            color = accent,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
