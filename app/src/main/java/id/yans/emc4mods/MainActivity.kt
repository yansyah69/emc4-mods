package id.yans.emc4mods

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.BridgeMode
import id.yans.emc4mods.data.DaemonStatus
import id.yans.emc4mods.data.EmcBridge
import id.yans.emc4mods.data.EmcConfig
import id.yans.emc4mods.data.EmcConfigStore
import id.yans.emc4mods.ui.components.StatusPill
import id.yans.emc4mods.ui.screens.GamesScreen
import id.yans.emc4mods.ui.screens.HmaScreen
import id.yans.emc4mods.ui.screens.HomeScreen
import id.yans.emc4mods.ui.screens.IntegrityScreen
import id.yans.emc4mods.ui.screens.ModulesScreen
import id.yans.emc4mods.ui.theme.Emc4ModsTheme
import id.yans.emc4mods.ui.theme.EmcColors
import id.yans.emc4mods.ui.theme.EmcIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

enum class EmcTab(val label: String, val icon: ImageVector) {
    HOME("Home", EmcIcons.Home),
    INTEGRITY("Integrity", EmcIcons.Shield),
    MODULES("Modules", EmcIcons.Modules),
    HMA("HMA", EmcIcons.EyeOff),
    GAMES("Games", EmcIcons.Games)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#07090D")),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0C1017"))
        )
        setContent {
            Emc4ModsTheme {
                Emc4ModsApp()
            }
        }
    }
}

@Composable
private fun Emc4ModsApp() {
    var selectedTab by remember { mutableStateOf(EmcTab.HOME) }
    var config by remember { mutableStateOf(EmcConfig()) }
    var headerStatus by remember { mutableStateOf(DaemonStatus()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        config = EmcConfigStore.load()
        while (true) {
            headerStatus = EmcBridge.readStatus()
            delay(2500L)
        }
    }

    fun updateConfig(transform: (EmcConfig) -> EmcConfig) {
        val updated = transform(config)
        config = updated
        scope.launch {
            EmcConfigStore.save(updated)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = EmcColors.Background,
        topBar = { EmcTopBar(status = headerStatus) },
        bottomBar = {
            EmcDockedNavBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                EmcTab.HOME -> HomeScreen()
                EmcTab.INTEGRITY -> IntegrityScreen(
                    config = config,
                    onUpdateConfig = ::updateConfig
                )
                EmcTab.MODULES -> ModulesScreen(
                    config = config,
                    onUpdateConfig = ::updateConfig
                )
                EmcTab.HMA -> HmaScreen(
                    config = config,
                    onUpdateConfig = ::updateConfig
                )
                EmcTab.GAMES -> GamesScreen(
                    config = config,
                    onUpdateConfig = ::updateConfig
                )
            }
        }
    }
}

@Composable
private fun EmcTopBar(status: DaemonStatus) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EmcColors.NavBarBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (status.alive) EmcColors.Teal else EmcColors.Danger)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "EMC-4 MODS",
                    color = EmcColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val modePill = when {
                    !status.alive -> "OFFLINE"
                    status.mode == BridgeMode.ROOTLESS -> "ROOTLESS"
                    else -> "KSU"
                }
                StatusPill(
                    text = modePill,
                    textColor = when {
                        !status.alive -> EmcColors.Danger
                        status.mode == BridgeMode.ROOTLESS -> EmcColors.Teal
                        else -> EmcColors.Cyan
                    },
                    bgColor = when {
                        !status.alive -> EmcColors.DangerDim
                        status.mode == BridgeMode.ROOTLESS -> EmcColors.TealDim
                        else -> EmcColors.CyanDim
                    }
                )
                val temp = if (status.boardTempC > 0.0) status.boardTempC else status.battTempC
                if (temp > 0.0) {
                    StatusPill(
                        text = String.format(Locale.US, "%.1f°C", temp),
                        textColor = if (temp >= 43.0) EmcColors.Amber else EmcColors.TextPrimary,
                        bgColor = if (temp >= 43.0) EmcColors.AmberDim else EmcColors.SurfaceElevated
                    )
                }
            }
        }
        HorizontalDivider(color = EmcColors.CardBorder, thickness = 1.dp)
    }
}

@Composable
private fun EmcDockedNavBar(
    selectedTab: EmcTab,
    onSelectTab: (EmcTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EmcColors.NavBarBg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = EmcColors.CardBorder, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmcTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val interactionSource = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { onSelectTab(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp))
                            .background(if (selected) EmcColors.Cyan else EmcColors.NavBarBg)
                    )
                    Spacer(Modifier.height(6.dp))
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) EmcColors.Cyan else EmcColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        color = if (selected) EmcColors.Cyan else EmcColors.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(5.dp))
                }
            }
        }
    }
}
