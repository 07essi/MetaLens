package com.sanchit.metalens.metadata

import android.content.Context
import android.content.SharedPreferences

/**
 * Hardware and metadata profile for a Meta Smart Glasses model.
 */
data class MetaGlassesPreset(
    val id: String,
    val displayName: String,
    val shortName: String,
    val badgeSubtitle: String,
    val make: String,
    val model: String,
    val hardwareCode: String,
    val bodySerial: String,
    val software: String,
    val firmware: String,
    val lensMake: String,
    val lensModel: String,
    val focalLengthMm: Double,
    val focalLength35mm: Int,
    val fNumber: Double,
    val targetWidth: Int,
    val targetHeight: Int,
    val defaultIso: Int,
    val exposureNumerator: Int,
    val exposureDenominator: Int,
    val artist: String,
    val copyright: String,
    val photoshopSource: String,
    val socialTag: String,
    val socialAttribution: String,
    val captureSource: String,
    val stellaPayload: String,
    val filePrefix: String
)

object MetaGlassesPresets {

    val OAKLEY_META_VANGUARD = MetaGlassesPreset(
        id = "oakley_meta_vanguard",
        displayName = "Oakley Meta Vanguard",
        shortName = "Oakley Vanguard",
        badgeSubtitle = "12MP 122° Centered POV • 3K Sport • Meta AI",
        make = "Meta AI",
        model = "Oakley Meta Vanguard",
        hardwareCode = "OO9494-01 OK4001",
        bodySerial = "OO9494-01",
        software = "Meta View 171.0.0.38.109",
        firmware = "v8.1.0.18-release_stella_oakley",
        lensMake = "Meta & Luxottica (Oakley)",
        lensModel = "Oakley Prizm Ultra-Wide 12MP 122° f/2.2",
        focalLengthMm = 2.12,
        focalLength35mm = 13,
        fNumber = 2.2,
        targetWidth = 3024,
        targetHeight = 4032,
        defaultIso = 100,
        exposureNumerator = 1,
        exposureDenominator = 250,
        artist = "Oakley | Meta",
        copyright = "Captured with Oakley Meta Vanguard Smart Glasses",
        photoshopSource = "Oakley Meta Vanguard Smart Glasses",
        socialTag = "made_with_meta_oakley",
        socialAttribution = "Made with Oakley | Meta",
        captureSource = "OakleyMeta",
        stellaPayload = "stella_device=OK4001;app=com.facebook.stella;version=171.0;social_tag=made_with_meta_oakley;sensor=12mp_122deg;fov=122;video_mode=3k_uhd;model=oakley_meta_vanguard",
        filePrefix = "OAKLEY_VANGUARD"
    )

    val OAKLEY_META_HSTN = MetaGlassesPreset(
        id = "oakley_meta_hstn",
        displayName = "Oakley Meta HSTN",
        shortName = "Oakley HSTN",
        badgeSubtitle = "12MP 100° Ultra-Wide • Heritage Frame",
        make = "Meta AI",
        model = "Oakley Meta HSTN",
        hardwareCode = "OO9464-01 OK4002",
        bodySerial = "OO9464-01",
        software = "Meta View 171.0.0.38.109",
        firmware = "v8.1.0.18-release_stella_oakley",
        lensMake = "Meta & Luxottica (Oakley)",
        lensModel = "Oakley Prizm Ultra-Wide 12MP 100° f/2.2",
        focalLengthMm = 2.24,
        focalLength35mm = 15,
        fNumber = 2.2,
        targetWidth = 3024,
        targetHeight = 4032,
        defaultIso = 100,
        exposureNumerator = 1,
        exposureDenominator = 200,
        artist = "Oakley | Meta",
        copyright = "Captured with Oakley Meta HSTN Smart Glasses",
        photoshopSource = "Oakley Meta HSTN Smart Glasses",
        socialTag = "made_with_meta_oakley",
        socialAttribution = "Made with Oakley | Meta",
        captureSource = "OakleyMeta",
        stellaPayload = "stella_device=OK4002;app=com.facebook.stella;version=171.0;social_tag=made_with_meta_oakley;sensor=12mp_100deg;fov=100;video_mode=3k_uhd;model=oakley_meta_hstn",
        filePrefix = "OAKLEY_HSTN"
    )

    val RAYBAN_META_GEN2 = MetaGlassesPreset(
        id = "rayban_meta_gen2",
        displayName = "Ray-Ban Meta Smart Glasses 2",
        shortName = "Ray-Ban Meta Gen 2",
        badgeSubtitle = "Gen 2 • 12MP Ultra-Wide • Spin View",
        make = "Meta AI",
        model = "Ray-Ban Meta Smart Glasses 2",
        hardwareCode = "RW4002",
        bodySerial = "RW4002",
        software = "Meta View 171.0.0.38.109",
        firmware = "v8.0.0.12-release_stella",
        lensMake = "Meta & Luxottica",
        lensModel = "Ray-Ban Meta Ultra-Wide 12MP f/2.2",
        focalLengthMm = 2.24,
        focalLength35mm = 15,
        fNumber = 2.2,
        targetWidth = 3024,
        targetHeight = 4032,
        defaultIso = 100,
        exposureNumerator = 1,
        exposureDenominator = 120,
        artist = "Ray-Ban | Meta",
        copyright = "Captured with Ray-Ban Meta Smart Glasses",
        photoshopSource = "Ray-Ban Meta Smart Glasses",
        socialTag = "made_with_meta_rayban",
        socialAttribution = "Made with Ray-Ban | Meta",
        captureSource = "RayBanMeta",
        stellaPayload = "stella_device=RW4002;app=com.facebook.stella;version=171.0;social_tag=made_with_meta_rayban",
        filePrefix = "RAYBAN_META"
    )

    val RAYBAN_STORIES_GEN1 = MetaGlassesPreset(
        id = "rayban_stories_gen1",
        displayName = "Ray-Ban Stories",
        shortName = "Ray-Ban Stories",
        badgeSubtitle = "Gen 1 • 5MP Dual Capture",
        make = "Meta",
        model = "Ray-Ban Stories",
        hardwareCode = "RW4001",
        bodySerial = "RW4001",
        software = "Facebook View 42.0",
        firmware = "v4.0.0.0-release_stella",
        lensMake = "Meta & Luxottica",
        lensModel = "Ray-Ban Stories Dual 5MP f/2.2",
        focalLengthMm = 2.24,
        focalLength35mm = 15,
        fNumber = 2.2,
        targetWidth = 2592,
        targetHeight = 2592,
        defaultIso = 100,
        exposureNumerator = 1,
        exposureDenominator = 120,
        artist = "Ray-Ban | Meta",
        copyright = "Captured with Ray-Ban Stories",
        photoshopSource = "Ray-Ban Stories",
        socialTag = "made_with_meta_rayban",
        socialAttribution = "Made with Ray-Ban | Meta",
        captureSource = "RayBanMeta",
        stellaPayload = "app=Meta View&device=Ray-Ban Stories",
        filePrefix = "RAYBAN_STORIES"
    )

    val ALL: List<MetaGlassesPreset> = listOf(
        OAKLEY_META_VANGUARD,
        OAKLEY_META_HSTN,
        RAYBAN_META_GEN2,
        RAYBAN_STORIES_GEN1
    )

    fun byId(id: String?): MetaGlassesPreset {
        return ALL.firstOrNull { it.id == id } ?: OAKLEY_META_VANGUARD
    }
}

/**
 * Persists user configuration in SharedPreferences while keeping MetaExifInjector synchronized.
 */
object MetaSettingsStore {
    private const val PREFS_NAME = "metalens_prefs"
    private const val KEY_PRESET_ID = "selected_preset_id"
    private const val KEY_META_APP_ID = "meta_app_id"
    private const val KEY_BURN_BADGE = "burn_in_pill_badge"
    private const val KEY_AUTO_CROP = "auto_crop_3_4"
    private const val KEY_EXPORT_MOV = "export_video_as_mov"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context) {
        val p = prefs(context)
        val presetId = p.getString(KEY_PRESET_ID, MetaGlassesPresets.OAKLEY_META_VANGUARD.id)
        MetaExifInjector.selectedPreset = MetaGlassesPresets.byId(presetId)
        MetaExifInjector.metaAppId = p.getString(KEY_META_APP_ID, "") ?: ""
        MetaExifInjector.burnInPillBadge = p.getBoolean(KEY_BURN_BADGE, false)
        MetaExifInjector.autoCrop3by4 = p.getBoolean(KEY_AUTO_CROP, true)
        MetaExifInjector.exportVideoAsMov = p.getBoolean(KEY_EXPORT_MOV, false)
    }

    fun save(
        context: Context,
        preset: MetaGlassesPreset,
        metaAppId: String,
        burnInPillBadge: Boolean,
        autoCrop3by4: Boolean,
        exportVideoAsMov: Boolean
    ) {
        MetaExifInjector.selectedPreset = preset
        MetaExifInjector.metaAppId = metaAppId.trim()
        MetaExifInjector.burnInPillBadge = burnInPillBadge
        MetaExifInjector.autoCrop3by4 = autoCrop3by4
        MetaExifInjector.exportVideoAsMov = exportVideoAsMov

        prefs(context).edit()
            .putString(KEY_PRESET_ID, preset.id)
            .putString(KEY_META_APP_ID, metaAppId.trim())
            .putBoolean(KEY_BURN_BADGE, burnInPillBadge)
            .putBoolean(KEY_AUTO_CROP, autoCrop3by4)
            .putBoolean(KEY_EXPORT_MOV, exportVideoAsMov)
            .apply()
    }
}
