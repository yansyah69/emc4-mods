package id.yans.emc4mods.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.IntegritySnapshot
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.ui.components.CompactActionButton
import id.yans.emc4mods.ui.components.CompactSpecRow
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.RoadmapRow
import id.yans.emc4mods.ui.components.SectionHeader
import id.yans.emc4mods.ui.components.StatusPill
import id.yans.emc4mods.ui.theme.EmcColors
import kotlinx.coroutines.launch

@Composable
fun IntegrityScreen() {
    var snapshot by remember { mutableStateOf<IntegritySnapshot?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        snapshot = SystemMonitor.readIntegritySnapshot()
    }

    val snap = snapshot

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            EmcCard(
                borderColor = if (snap?.keyboxPresent == true) EmcColors.Teal.copy(alpha = 0.5f)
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
                            text = "Native Play Integrity",
                            color = EmcColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Slot keybox siap untuk Native Attestation Hook (Fase B) tanpa modul eksternal.",
                            color = EmcColors.TextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = if (snap?.keyboxPresent == true) "KEYBOX OK" else "NO KEYBOX",
                        textColor = if (snap?.keyboxPresent == true) EmcColors.Teal else EmcColors.Amber,
                        bgColor = if (snap?.keyboxPresent == true) EmcColors.TealDim else EmcColors.AmberDim
                    )
                }
            }
        }

        if (snap != null) {
            item {
                SectionHeader(title = "Keybox & Security State")
            }

            item {
                EmcCard {
                    CompactSpecRow(
                        label = "Bridge Mode",
                        value = snap.bridgeMode.label,
                        valueColor = EmcColors.Cyan
                    )
                    CompactSpecRow(
                        label = "Keybox Slot",
                        value = if (snap.keyboxPresent) "Terdeteksi" else "Kosong (Siap diisi)",
                        valueColor = if (snap.keyboxPresent) EmcColors.Teal else EmcColors.Amber
                    )
                    CompactSpecRow(
                        label = "Keybox Path",
                        value = snap.keyboxPath
                    )
                    CompactSpecRow(
                        label = "SELinux",
                        value = snap.selinuxState,
                        valueColor = if (snap.selinuxState.equals("Enforcing", true)) EmcColors.Teal else EmcColors.Amber
                    )
                    CompactSpecRow(
                        label = "Verified Boot",
                        value = snap.verifiedBootState.uppercase(),
                        valueColor = if (snap.verifiedBootState.equals("green", true)) EmcColors.Teal else EmcColors.Amber,
                        showDivider = false
                    )
                }
            }

            item {
                SectionHeader(title = "Build Identity")
            }

            item {
                EmcCard {
                    CompactSpecRow("Brand", snap.brand)
                    CompactSpecRow("Device", snap.device)
                    CompactSpecRow("Model", snap.model)
                    CompactSpecRow("Security Patch", snap.securityPatch)
                    CompactSpecRow("Fingerprint", snap.fingerprint, showDivider = false)
                }
            }

            item {
                CompactActionButton(
                    text = "Segarkan Status Integrity",
                    onClick = {
                        scope.launch {
                            snapshot = SystemMonitor.readIntegritySnapshot()
                        }
                    }
                )
            }
        }

        item {
            SectionHeader(title = "Fase B · Native Hook Engine")
        }

        item {
            EmcCard {
                RoadmapRow(
                    title = "Native PIF & Keybox Attestation",
                    subtitle = "Injeksi langsung libemc4native.so untuk BASIC / DEVICE / STRONG tanpa PIF/TrickyStore eksternal.",
                    phaseLabel = "Phase B"
                )
                RoadmapRow(
                    title = "Import Keybox XML",
                    subtitle = "Muat dan validasi keybox.xml langsung dari UI Emc-4 Mods.",
                    phaseLabel = "Phase B",
                    showDivider = false
                )
            }
        }
    }
}
