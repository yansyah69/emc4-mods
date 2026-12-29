package id.yans.emc4mods.data

import org.json.JSONArray
import org.json.JSONObject

data class EmcConfig(
    val chargingControlEnabled: Boolean = false,
    val chargingWattLimit: Int = 90,
    val bypassChargingEnabled: Boolean = false,
    val bypassTargetGames: List<String> = emptyList(),
    val thermalProfile: String = "stock",
    val unlock120Fps: Boolean = false,
    val disableThermalDimming: Boolean = false,
    val fpsOverlayMode: String = "off",
    val monetColor: String = "auto",
    val monetStyle: String = "tonal",
    val hiddenStoragePaths: List<String> = emptyList()
) {
    fun toJson(): String {
        val obj = JSONObject()
        obj.put("charging_control_enabled", chargingControlEnabled)
        obj.put("charging_watt_limit", chargingWattLimit.coerceIn(10, 90))
        obj.put("bypass_charging_enabled", bypassChargingEnabled)
        obj.put("bypass_target_games", JSONArray(bypassTargetGames.distinct().sorted()))
        obj.put("thermal_profile", thermalProfile)
        obj.put("unlock_120fps", unlock120Fps)
        obj.put("disable_thermal_dimming", disableThermalDimming)
        obj.put("fps_overlay_mode", fpsOverlayMode)
        obj.put("monet_color", monetColor)
        obj.put("monet_style", monetStyle)
        obj.put("hidden_storage_paths", JSONArray(hiddenStoragePaths.distinct()))
        return obj.toString(2) + "\n"
    }

    companion object {
        fun fromJson(raw: String): EmcConfig {
            return try {
                val obj = JSONObject(raw)
                val games = mutableListOf<String>()
                val gamesArr = obj.optJSONArray("bypass_target_games")
                if (gamesArr != null) {
                    for (i in 0 until gamesArr.length()) {
                        val pkg = gamesArr.optString(i).trim()
                        if (pkg.isNotEmpty()) games.add(pkg)
                    }
                }
                val hiddenPaths = mutableListOf<String>()
                val hiddenArr = obj.optJSONArray("hidden_storage_paths")
                if (hiddenArr != null) {
                    for (i in 0 until hiddenArr.length()) {
                        val path = hiddenArr.optString(i).trim()
                        if (path.isNotEmpty()) hiddenPaths.add(path)
                    }
                }
                EmcConfig(
                    chargingControlEnabled = obj.optBoolean("charging_control_enabled", false),
                    chargingWattLimit = obj.optInt("charging_watt_limit", 90).coerceIn(10, 90),
                    bypassChargingEnabled = obj.optBoolean("bypass_charging_enabled", false),
                    bypassTargetGames = games,
                    thermalProfile = obj.optString("thermal_profile", "stock").ifBlank { "stock" },
                    unlock120Fps = obj.optBoolean("unlock_120fps", false),
                    disableThermalDimming = obj.optBoolean("disable_thermal_dimming", false),
                    fpsOverlayMode = obj.optString("fps_overlay_mode", "off").ifBlank { "off" },
                    monetColor = obj.optString("monet_color", "auto").ifBlank { "auto" },
                    monetStyle = obj.optString("monet_style", "tonal").ifBlank { "tonal" },
                    hiddenStoragePaths = hiddenPaths
                )
            } catch (_: Exception) {
                EmcConfig()
            }
        }
    }
}

object EmcConfigStore {
    const val CONFIG_DIR = "/data/adb/emc4_mods"
    const val CONFIG_PATH = "/data/adb/emc4_mods/config.json"
    const val RELOAD_FLAG = "/data/adb/emc4_mods/.reload"

    suspend fun load(): EmcConfig {
        val raw = RootShell.readText(CONFIG_PATH) ?: return EmcConfig()
        return EmcConfig.fromJson(raw)
    }

    suspend fun save(config: EmcConfig): Boolean {
        val ok = RootShell.writeFile(CONFIG_PATH, config.toJson(), mode = "0644")
        if (ok) {
            RootShell.exec("touch $RELOAD_FLAG 2>/dev/null || true", timeoutMs = 2000L)
        }
        return ok
    }
}
