package id.yans.emc4mods.data

import org.json.JSONObject

data class MonetColorOption(
    val id: String,
    val label: String,
    val hex: String?,
    val previewColor: Long
)

data class MonetStyleOption(
    val id: String,
    val label: String,
    val androidStyle: String
)

object MonetManager {

    val colorOptions = listOf(
        MonetColorOption("auto", "Auto", null, 0xFF6B7280),
        MonetColorOption("blue", "Blue", "3B82F6", 0xFF3B82F6),
        MonetColorOption("sakura", "Sakura", "F472B6", 0xFFF472B6),
        MonetColorOption("emerald", "Emerald", "10B981", 0xFF10B981),
        MonetColorOption("purple", "Purple", "A855F7", 0xFFA855F7),
        MonetColorOption("orange", "Orange", "F97316", 0xFFF97316),
        MonetColorOption("crimson", "Crimson", "EF4444", 0xFFEF4444),
        MonetColorOption("cyan", "Cyan", "06B6D4", 0xFF06B6D4)
    )

    val styleOptions = listOf(
        MonetStyleOption("tonal", "Tonal", "TONAL_SPOT"),
        MonetStyleOption("vibrant", "Vibrant", "VIBRANT"),
        MonetStyleOption("expressive", "Expressive", "EXPRESSIVE"),
        MonetStyleOption("pastel", "Pastel", "SPRITZ"),
        MonetStyleOption("mono", "Mono", "MONOCHROMATIC")
    )

    suspend fun apply(colorId: String, styleId: String): Boolean {
        val colorOpt = colorOptions.firstOrNull { it.id == colorId } ?: colorOptions.first()
        val styleOpt = styleOptions.firstOrNull { it.id == styleId } ?: styleOptions.first()

        val existing = RootShell.exec(
            "settings get secure theme_customization_overlay_packages 2>/dev/null"
        ).stdout.trim()

        val json = try {
            if (existing.startsWith("{")) JSONObject(existing) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }

        if (colorOpt.hex == null) {
            json.put("android.theme.customization.color_source", "home_wallpaper")
            json.remove("android.theme.customization.system_palette")
            json.remove("android.theme.customization.accent_color")
        } else {
            json.put("android.theme.customization.color_source", "preset")
            json.put("android.theme.customization.system_palette", colorOpt.hex)
            json.put("android.theme.customization.accent_color", colorOpt.hex)
        }
        json.put("android.theme.customization.theme_style", styleOpt.androidStyle)
        json.put("_applied_timestamp", System.currentTimeMillis())

        val payload = json.toString().replace("'", "'\\''")
        val res = RootShell.exec(
            "settings put secure theme_customization_overlay_packages '$payload'"
        )
        return res.isSuccess
    }
}
