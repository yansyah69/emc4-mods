package id.yans.emc4mods.data

import org.json.JSONArray
import org.json.JSONObject

data class EmcConfig(
    val chargingControlEnabled: Boolean = false,
    val chargingWattLimit: Int = 90,
    val bypassChargingEnabled: Boolean = false,
    val bypassTargetGames: List<String> = emptyList(),
    val thermalProfile: String = "stock",
    val perAppThermal: Map<String, String> = emptyMap(),
    val unlock120Fps: Boolean = false,
    val disableThermalDimming: Boolean = false,
    val fpsOverlayMode: String = "off",
    val monetColor: String = "auto",
    val monetStyle: String = "tonal",
    val hiddenStoragePaths: List<String> = emptyList(),
    val hiddenStorageTargetApps: List<String> = emptyList(),
    val hmaTargetApps: List<String> = emptyList(),
    val corepatchEnabled: Boolean = true,
    val disableFlagSecure: Boolean = false,
    val disableFlagSecureApps: List<String> = emptyList(),
    val hidePrivacyDot: Boolean = false,
    val deviceSpoofEnabled: Boolean = false,
    val deviceSpoofBrand: String = "",
    val deviceSpoofManufacturer: String = "",
    val deviceSpoofModel: String = "",
    val deviceSpoofDevice: String = "",
    val deviceSpoofFingerprint: String = "",
    val deviceSpoofTargetApps: List<String> = emptyList(),
    val strongIntegrityEnabled: Boolean = false,
    val fuseHideEnabled: Boolean = false,
    val hmaEnabled: Boolean = false,
    val hyperislandGlow: Boolean = false,
    val hyperislandMedia: Boolean = false,
    val hyperislandCharging: Boolean = false,
    val mediaProgressStyle: Boolean = false
) {
    fun toJson(): String {
        val obj = JSONObject()
        obj.put("charging_control_enabled", chargingControlEnabled)
        obj.put("charging_watt_limit", chargingWattLimit.coerceIn(10, 90))
        obj.put("bypass_charging_enabled", bypassChargingEnabled)
        obj.put("bypass_target_games", JSONArray(bypassTargetGames.distinct().sorted()))
        obj.put("thermal_profile", thermalProfile)

        val perAppObj = JSONObject()
        perAppThermal.toSortedMap().forEach { (pkg, prof) ->
            val cleanPkg = pkg.trim()
            val cleanProf = prof.trim().lowercase()
            if (cleanPkg.isNotEmpty() && cleanProf in VALID_THERMAL_PROFILES) {
                perAppObj.put(cleanPkg, cleanProf)
            }
        }
        obj.put("per_app_thermal", perAppObj)

        obj.put("unlock_120fps", unlock120Fps)
        obj.put("disable_thermal_dimming", disableThermalDimming)
        obj.put("fps_overlay_mode", fpsOverlayMode)
        obj.put("monet_color", monetColor)
        obj.put("monet_style", monetStyle)
        obj.put("hidden_storage_paths", JSONArray(hiddenStoragePaths.distinct()))
        obj.put("hidden_storage_target_apps", JSONArray(hiddenStorageTargetApps.distinct().sorted()))
        obj.put("hma_target_apps", JSONArray(hmaTargetApps.distinct().sorted()))
        obj.put("corepatch_enabled", corepatchEnabled)
        obj.put("disable_flag_secure", disableFlagSecure)
        obj.put("disable_flag_secure_apps", JSONArray(disableFlagSecureApps.distinct().sorted()))
        obj.put("hide_privacy_dot", hidePrivacyDot)
        obj.put("device_spoof_enabled", deviceSpoofEnabled)
        obj.put("device_spoof_brand", deviceSpoofBrand.trim())
        obj.put("device_spoof_manufacturer", deviceSpoofManufacturer.trim())
        obj.put("device_spoof_model", deviceSpoofModel.trim())
        obj.put("device_spoof_device", deviceSpoofDevice.trim())
        obj.put("device_spoof_fingerprint", deviceSpoofFingerprint.trim())
        obj.put("device_spoof_target_apps", JSONArray(deviceSpoofTargetApps.distinct().sorted()))
        obj.put("strong_integrity_enabled", strongIntegrityEnabled)
        obj.put("fuse_hide_enabled", fuseHideEnabled)
        obj.put("hma_enabled", hmaEnabled)
        obj.put("hyperisland_glow", hyperislandGlow)
        obj.put("hyperisland_media", hyperislandMedia)
        obj.put("hyperisland_charging", hyperislandCharging)
        obj.put("media_progress_style", mediaProgressStyle)
        return obj.toString(2) + "\n"
    }

    companion object {
        val VALID_THERMAL_PROFILES = setOf("stock", "balanced", "gaming", "extreme")

        private fun readStringList(obj: JSONObject, key: String): List<String> {
            val out = mutableListOf<String>()
            val arr = obj.optJSONArray(key) ?: return out
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) out.add(item)
            }
            return out.distinct()
        }

        fun fromJson(raw: String): EmcConfig {
            return try {
                val obj = JSONObject(raw)
                val perApp = mutableMapOf<String, String>()
                val perAppObj = obj.optJSONObject("per_app_thermal")
                if (perAppObj != null) {
                    val keys = perAppObj.keys()
                    while (keys.hasNext()) {
                        val pkg = keys.next().trim()
                        val prof = perAppObj.optString(pkg).trim().lowercase()
                        if (pkg.isNotEmpty() && prof in VALID_THERMAL_PROFILES) {
                            perApp[pkg] = prof
                        }
                    }
                }
                EmcConfig(
                    chargingControlEnabled = obj.optBoolean("charging_control_enabled", false),
                    chargingWattLimit = obj.optInt("charging_watt_limit", 90).coerceIn(10, 90),
                    bypassChargingEnabled = obj.optBoolean("bypass_charging_enabled", false),
                    bypassTargetGames = readStringList(obj, "bypass_target_games"),
                    thermalProfile = obj.optString("thermal_profile", "stock")
                        .ifBlank { "stock" }.lowercase(),
                    perAppThermal = perApp,
                    unlock120Fps = obj.optBoolean("unlock_120fps", false),
                    disableThermalDimming = obj.optBoolean("disable_thermal_dimming", false),
                    fpsOverlayMode = obj.optString("fps_overlay_mode", "off").ifBlank { "off" },
                    monetColor = obj.optString("monet_color", "auto").ifBlank { "auto" },
                    monetStyle = obj.optString("monet_style", "tonal").ifBlank { "tonal" },
                    hiddenStoragePaths = readStringList(obj, "hidden_storage_paths"),
                    hiddenStorageTargetApps = readStringList(obj, "hidden_storage_target_apps"),
                    hmaTargetApps = readStringList(obj, "hma_target_apps"),
                    corepatchEnabled = obj.optBoolean("corepatch_enabled", true),
                    disableFlagSecure = obj.optBoolean("disable_flag_secure", false),
                    disableFlagSecureApps = readStringList(obj, "disable_flag_secure_apps"),
                    hidePrivacyDot = obj.optBoolean("hide_privacy_dot", false),
                    deviceSpoofEnabled = obj.optBoolean("device_spoof_enabled", false),
                    deviceSpoofBrand = obj.optString("device_spoof_brand", ""),
                    deviceSpoofManufacturer = obj.optString("device_spoof_manufacturer", ""),
                    deviceSpoofModel = obj.optString("device_spoof_model", ""),
                    deviceSpoofDevice = obj.optString("device_spoof_device", ""),
                    deviceSpoofFingerprint = obj.optString("device_spoof_fingerprint", ""),
                    deviceSpoofTargetApps = readStringList(obj, "device_spoof_target_apps"),
                    strongIntegrityEnabled = obj.optBoolean("strong_integrity_enabled", false),
                    fuseHideEnabled = obj.optBoolean("fuse_hide_enabled", false),
                    hmaEnabled = obj.optBoolean("hma_enabled", false),
                    hyperislandGlow = obj.optBoolean("hyperisland_glow", false),
                    hyperislandMedia = obj.optBoolean("hyperisland_media", false),
                    hyperislandCharging = obj.optBoolean("hyperisland_charging", false),
                    mediaProgressStyle = obj.optBoolean("media_progress_style", false)
                )
            } catch (_: Exception) {
                EmcConfig()
            }
        }
    }
}

object EmcConfigStore {
    suspend fun load(): EmcConfig = EmcBridge.loadConfig()
    suspend fun save(config: EmcConfig): Boolean = EmcBridge.saveConfig(config)
}
