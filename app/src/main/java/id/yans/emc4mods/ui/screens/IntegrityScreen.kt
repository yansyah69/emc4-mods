package id.yans.emc4mods.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.IntegritySnapshot
import id.yans.emc4mods.data.SystemMonitor
import id.yans.emc4mods.ui.components.EmcCard
import id.yans.emc4mods.ui.components.SectionTitle
import id.yans.emc4mods.ui.components.SpecRow
import id.yans.emc4mods.ui.components.StatusBadge
import id.yans.emc4mods.ui.theme.EmcColors
import kotlinx.coroutines.launch

@Composable
fun IntegrityScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<IntegritySnapshot?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            loading = true
            status = SystemMonitor.readIntegritySnapshot()
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        reload()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EmcCard {
            SectionTitle(
                title = "Play Integrity & Keamanan",
                subtitle = "Pemeriksaan live modul integritas, KernelSU, SELinux, dan Verified Boot"
            )
            Spacer(modifier = Modifier.height(12.dp))
            val cur = status
            if (cur != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge(
                        text = if (cur.trickyStoreActive) "TrickyStore Aktif" else "TrickyStore Tidak Aktif",
                        accentColor = if (cur.trickyStoreActive) EmcColors.Emerald else EmcColors.Amber,
                        backgroundColor = if (cur.trickyStoreActive) EmcColors.EmeraldDim else EmcColors.AmberDim
                    )
                    val enforcing = cur.selinuxState.equals("Enforcing", ignoreCase = true)
                    StatusBadge(
                        text = "SELinux: ${cur.selinuxState}",
                        accentColor = if (enforcing) EmcColors.Emerald else EmcColors.Amber,
                        backgroundColor = if (enforcing) EmcColors.EmeraldDim else EmcColors.AmberDim
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = EmcColors.Stroke)
                Spacer(modifier = Modifier.height(6.dp))
                SpecRow("TrickyStore", cur.trickyStoreInfo)
                SpecRow("PIF Prop / JSON", cur.pifInfo)
                SpecRow("KernelSU", cur.ksuVersion)
                SpecRow("SELinux", cur.selinuxState)
                SpecRow("Verified Boot", cur.verifiedBootState)
            } else {
                Text(
                    text = "Memeriksa status integritas...",
                    color = EmcColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        status?.let { cur ->
            EmcCard {
                SectionTitle(
                    title = "Identitas Build Aktif",
                    subtitle = "Properti perangkat yang terbaca saat ini"
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = EmcColors.Stroke)
                Spacer(modifier = Modifier.height(6.dp))
                SpecRow("Brand", cur.brand)
                SpecRow("Device", cur.device)
                SpecRow("Model", cur.model)
                SpecRow("Fingerprint", cur.fingerprint)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { reload() },
                enabled = !loading,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmcColors.ActionBlue,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (loading) "Memuat..." else "Muat Ulang Status",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = {
                    val intent = context.packageManager.getLaunchIntentForPackage("com.android.vending")
                    if (intent != null) {
                        context.startActivity(intent)
                    } else {
                        Toast.makeText(context, "Play Store tidak ditemukan", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmcColors.CardElevated,
                    contentColor = EmcColors.TextPrimary
                )
            ) {
                Text(
                    text = "Buka Play Store",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }
    }
}
