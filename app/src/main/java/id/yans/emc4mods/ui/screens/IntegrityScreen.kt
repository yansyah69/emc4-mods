package id.yans.emc4mods.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.EmcBridge
import id.yans.emc4mods.data.EmcConfig
import id.yans.emc4mods.data.IntegritySnapshot
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.ui.components.CompactActionButton
import id.yans.emc4mods.ui.components.CompactSpecRow
import id.yans.emc4mods.ui.components.CompactToggleRow
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.SectionHeader
import id.yans.emc4mods.ui.components.StatusPill
import id.yans.emc4mods.ui.theme.EmcColors
import kotlinx.coroutines.launch

@Composable
fun IntegrityScreen(
    config: EmcConfig,
    onUpdateConfig: ((EmcConfig) -> EmcConfig) -> Unit
) {
    var snapshot by remember { mutableStateOf<IntegritySnapshot?>(null) }
    var importStatus by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = try {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            } catch (_: Exception) {
                null
            }
            val ok = !raw.isNullOrBlank() && EmcBridge.importKeybox(raw)
            importStatus = if (ok) "keybox.xml tersimpan di slot native."
            else "Gagal impor. File harus berisi keybox XML yang valid."
            snapshot = SystemMonitor.readIntegritySnapshot()
        }
    }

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
                            text = "Strong Integrity hanya mungkin dengan keybox.xml yang valid. Slot kosong tidak menghasilkan STRONG.",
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
            SectionHeader(
                title = "Phase B · Keybox & Spoof",
                badgeText = "NATIVE",
                badgeColor = EmcColors.Cyan,
                badgeBg = EmcColors.CyanDim
            )
        }

        item {
            EmcCard {
                CompactToggleRow(
                    title = "Native Attestation Hook",
                    subtitle = "Aktifkan jalur keybox. STRONG tetap butuh keybox.xml asli.",
                    checked = config.strongIntegrityEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(strongIntegrityEnabled = enabled) }
                    }
                )
                Spacer(Modifier.height(10.dp))
                CompactActionButton(
                    text = "Import Keybox XML",
                    onClick = { picker.launch("*/*") }
                )
                if (!importStatus.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = importStatus ?: "",
                        color = EmcColors.Teal,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            EmcCard {
                CompactToggleRow(
                    title = "Device Spoofer",
                    subtitle = "Nilai di bawah dipakai hook Java + native property.",
                    checked = config.deviceSpoofEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateConfig { it.copy(deviceSpoofEnabled = enabled) }
                    },
                    accentColor = EmcColors.Amber
                )
                Spacer(Modifier.height(8.dp))
                SpoofField("Brand", config.deviceSpoofBrand) { value ->
                    onUpdateConfig { it.copy(deviceSpoofBrand = value) }
                }
                SpoofField("Manufacturer", config.deviceSpoofManufacturer) { value ->
                    onUpdateConfig { it.copy(deviceSpoofManufacturer = value) }
                }
                SpoofField("Model", config.deviceSpoofModel) { value ->
                    onUpdateConfig { it.copy(deviceSpoofModel = value) }
                }
                SpoofField("Device", config.deviceSpoofDevice) { value ->
                    onUpdateConfig { it.copy(deviceSpoofDevice = value) }
                }
                SpoofField("Fingerprint", config.deviceSpoofFingerprint) { value ->
                    onUpdateConfig { it.copy(deviceSpoofFingerprint = value) }
                }
            }
        }
    }
}

@Composable
private fun SpoofField(label: String, value: String, onValue: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmcColors.Cyan,
            unfocusedBorderColor = EmcColors.CardBorder,
            focusedTextColor = EmcColors.TextPrimary,
            unfocusedTextColor = EmcColors.TextPrimary,
            focusedLabelColor = EmcColors.Cyan,
            unfocusedLabelColor = EmcColors.TextMuted
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    )
}
