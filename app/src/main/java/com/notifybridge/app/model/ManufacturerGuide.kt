package com.notifybridge.app.model

import android.os.Build
import java.util.Locale

data class ManufacturerGuidance(
    val brandKey: String,
    val displayName: String,
    val interfaceName: String,
    val steps: List<String>
)

object ManufacturerGuideProvider {
    val guides: List<ManufacturerGuidance> = listOf(
        ManufacturerGuidance(
            brandKey = "realme",
            displayName = "Realme",
            interfaceName = "Realme UI",
            steps = listOf(
                "Open Settings > Apps > App management > NotifyBridge.",
                "Tap Battery usage and enable 'Allow background activity' and 'Allow auto launch'.",
                "Open Recent Apps, swipe down on NotifyBridge (or tap the menu icon), and tap Lock."
            )
        ),
        ManufacturerGuidance(
            brandKey = "oppo",
            displayName = "Oppo",
            interfaceName = "ColorOS",
            steps = listOf(
                "Open Settings > Apps > App management > NotifyBridge.",
                "Go to Battery usage and turn on 'Allow foreground activity', 'Allow background activity', and 'Allow auto launch'.",
                "Lock NotifyBridge in the Recent Apps switcher to prevent background cleanup."
            )
        ),
        ManufacturerGuidance(
            brandKey = "oneplus",
            displayName = "OnePlus",
            interfaceName = "OxygenOS",
            steps = listOf(
                "Open Settings > Battery > More settings > Optimize battery use > NotifyBridge > Don't optimize.",
                "In App info > Battery usage, enable 'Allow background activity' and 'Allow auto launch'.",
                "Optionally lock the app card in Recent Apps."
            )
        ),
        ManufacturerGuidance(
            brandKey = "xiaomi",
            displayName = "Xiaomi / Redmi / Poco",
            interfaceName = "HyperOS / MIUI",
            steps = listOf(
                "Open Security app > Permissions > Autostart and enable NotifyBridge.",
                "Open Settings > Apps > Manage apps > NotifyBridge > Battery saver > select 'No restrictions'.",
                "Open Recent Apps, long-press NotifyBridge, and tap the Lock icon."
            )
        ),
        ManufacturerGuidance(
            brandKey = "samsung",
            displayName = "Samsung",
            interfaceName = "One UI",
            steps = listOf(
                "Open Settings > Apps > NotifyBridge > Battery and choose 'Unrestricted'.",
                "Open Settings > Device care > Battery > Background usage limits > Never auto sleeping apps, and add NotifyBridge."
            )
        ),
        ManufacturerGuidance(
            brandKey = "vivo",
            displayName = "Vivo / iQOO",
            interfaceName = "Funtouch OS",
            steps = listOf(
                "Open Settings > Battery > Background power consumption management > NotifyBridge > select 'Don't restrict background power usage'.",
                "In iManager > App Manager > Autostart, enable NotifyBridge."
            )
        ),
        ManufacturerGuidance(
            brandKey = "google",
            displayName = "Google Pixel",
            interfaceName = "Stock Android",
            steps = listOf(
                "Open Settings > Apps > NotifyBridge > App battery usage.",
                "Tap 'Allow background usage' and choose 'Unrestricted'."
            )
        ),
        ManufacturerGuidance(
            brandKey = "motorola",
            displayName = "Motorola",
            interfaceName = "My UX",
            steps = listOf(
                "Open Settings > Apps > NotifyBridge > App battery usage > select 'Unrestricted'.",
                "Disable Adaptive Battery restrictions if delayed sync occurs."
            )
        ),
        ManufacturerGuidance(
            brandKey = "nothing",
            displayName = "Nothing",
            interfaceName = "Nothing OS",
            steps = listOf(
                "Open Settings > Apps > NotifyBridge > App battery usage > select 'Unrestricted'.",
                "Ensure Background restriction is not active under Battery settings."
            )
        )
    )

    fun currentDeviceManufacturer(): String = Build.MANUFACTURER.orEmpty()

    fun detectGuideForCurrentDevice(): ManufacturerGuidance? {
        val mfr = Build.MANUFACTURER.orEmpty().lowercase(Locale.ROOT)
        val brand = Build.BRAND.orEmpty().lowercase(Locale.ROOT)
        return guides.firstOrNull { guide ->
            when (guide.brandKey) {
                "xiaomi" -> mfr.contains("xiaomi") || mfr.contains("redmi") || mfr.contains("poco") ||
                    brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco")
                "vivo" -> mfr.contains("vivo") || mfr.contains("iqoo") || brand.contains("iqoo")
                else -> mfr.contains(guide.brandKey) || brand.contains(guide.brandKey)
            }
        }
    }
}
