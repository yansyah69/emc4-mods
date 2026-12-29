package id.yans.emc4mods

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.yans.emc4mods.data.EmcConfig
import id.yans.emc4mods.data.EmcConfigStore
import id.yans.emc4mods.ui.screens.GamesScreen
import id.yans.emc4mods.ui.screens.HmaScreen
import id.yans.emc4mods.ui.screens.HomeScreen
import id.yans.emc4mods.ui.screens.IntegrityScreen
import id.yans.emc4mods.ui.screens.ModulesScreen
import id.yans.emc4mods.ui.theme.Emc4ModsTheme
import id.yans.emc4mods.ui.theme.EmcColors
import id.yans.emc4mods.ui.theme.EmcIcons
import kotlinx.coroutines.launch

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
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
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
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        config = EmcConfigStore.load()
    }

    fun updateConfig(transform: (EmcConfig) -> EmcConfig) {
        val updated = transform(config)
        config = updated
        scope.launch {
            EmcConfigStore.save(updated)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EmcColors.Background)
            .statusBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 86.dp)
        ) {
            when (selectedTab) {
                EmcTab.HOME -> HomeScreen()
                EmcTab.INTEGRITY -> IntegrityScreen()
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

        FloatingPillNavBar(
            selectedTab = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun FloatingPillNavBar(
    selectedTab: EmcTab,
    onSelect: (EmcTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = EmcColors.Card.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, EmcColors.Stroke),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmcTab.entries.forEach { tab ->
                val active = tab == selectedTab
                val interactionSource = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(
                            if (active) EmcColors.ActionBlueDim else androidx.compose.ui.graphics.Color.Transparent
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelect(tab) }
                        )
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (active) EmcColors.ActionBlue else EmcColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        color = if (active) EmcColors.TextPrimary else EmcColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
