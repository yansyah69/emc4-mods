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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.HomeSnapshot
import id.yans.emc4mods.data.MemoryUsage
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.SectionTitle
import id.yans.emc4mods.ui.components.SpecRow
import id.yans.emc4mods.ui.components.StatusBadge
import id.yans.emc4mods.ui.theme.EmcColors
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf<HomeSnapshot?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            snapshot = SystemMonitor.readHomeSnapshot(context)
            delay(5000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header card
        EmcCard {
            Text(
                text = "Selamat datang di Emc-4 Mods",
                color = EmcColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Native HyperOS tweak & customization — tanpa patch framework/services",
                color = EmcColors.TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val active = snapshot?.daemonActive == true
                StatusBadge(
                    text = if (active) {
                        "Emc4Core Active (PID ${snapshot?.daemonPid})"
                    } else {
                        "Emc4Core Inactive"
                    },
                    accentColor = if (active) EmcColors.Emerald else EmcColors.Amber,
                    backgroundColor = if (active) EmcColors.EmeraldDim else EmcColors.AmberDim
                )
                val deviceLabel = snapshot?.specs?.let { "${it.model} · ${it.codename}" } ?: "Memuat..."
                StatusBadge(
                    text = deviceLabel,
                    accentColor = EmcColors.ActionBlue,
                    backgroundColor = EmcColors.ActionBlueDim
                )
            }
        }

        val current = snapshot
        if (current != null) {
            UsageCard(
                title = "Memori RAM",
                usage = current.ram,
                accentColor = EmcColors.Emerald
            )
            UsageCard(
                title = "Penyimpanan Internal",
                usage = current.storage,
                accentColor = EmcColors.ActionBlue
            )

            EmcCard {
                SectionTitle(
                    title = "Spesifikasi Perangkat",
                    subtitle = "Pembacaan sistem secara langsung"
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = EmcColors.Stroke)
                Spacer(modifier = Modifier.height(6.dp))
                SpecRow("Perangkat", current.specs.model)
                SpecRow("Codename", current.specs.codename)
                SpecRow("SoC / Platform", current.specs.soc)
                SpecRow("HyperOS", current.specs.hyperOs)
                SpecRow("Android", "${current.specs.androidVersion} (API ${current.specs.apiLevel})")
                SpecRow("Patch Keamanan", current.specs.securityPatch)
                SpecRow("Kernel", current.specs.kernel)
                SpecRow("Build ID", current.specs.buildId)
                SpecRow(
                    "Akses Root",
                    if (current.rootAvailable) "Tersedia (UID 0)" else "Tidak terdeteksi"
                )
            }
        } else {
            EmcCard {
                Text(
                    text = "Memuat informasi sistem...",
                    color = EmcColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun UsageCard(
    title: String,
    usage: MemoryUsage,
    accentColor: Color
) {
    val pctInt = (usage.percent * 100f).toInt().coerceIn(0, 100)
    EmcCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = EmcColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "$pctInt%",
                color = accentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { usage.percent },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = accentColor,
            trackColor = EmcColors.PillOff
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = String.format(Locale.US, "Terpakai %.2f / %.2f GB", usage.usedGb, usage.totalGb),
                color = EmcColors.TextSecondary,
                fontSize = 12.sp
            )
            Text(
                text = String.format(Locale.US, "Tersedia %.2f GB", usage.freeGb),
                color = EmcColors.TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}
