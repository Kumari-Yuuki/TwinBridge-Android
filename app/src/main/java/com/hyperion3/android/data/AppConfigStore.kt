package com.hyperion3.android.data

import android.content.Context
import com.hyperion3.android.model.AppConfig
import com.hyperion3.android.model.AppLanguage
import com.hyperion3.android.model.ColorMode
import com.hyperion3.android.model.GlassVariant
import com.hyperion3.android.model.OutputMode
import com.hyperion3.android.model.UiTheme

/**
 * SharedPreferences-backed persistence for [AppConfig], isolated from service orchestration.
 */
class AppConfigStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppConfig {
        val mode = parseEnum(
            raw = prefs.getString(KEY_OUTPUT_MODE, null),
            fallback = OutputMode.SHIZUKU_GAMEPAD,
        )
        val theme = parseEnum(
            raw = prefs.getString(KEY_UI_THEME, null),
            fallback = UiTheme.LIQUID_GLASS,
        )
        val colorMode = parseEnum(
            raw = prefs.getString(KEY_COLOR_MODE, null),
            fallback = ColorMode.DARK,
        )
        val glassVariant = parseEnum(
            raw = prefs.getString(KEY_GLASS_VARIANT, null),
            fallback = GlassVariant.CLEAR,
        )
        val appLanguage = parseEnum(
            raw = prefs.getString(KEY_APP_LANGUAGE, null),
            fallback = AppLanguage.SYSTEM,
        )
        return sanitize(
            AppConfig(
                outputMode = mode,
                dsuEnabled = prefs.getBoolean(KEY_DSU_ENABLED, true),
                enableRumble = prefs.getBoolean(KEY_ENABLE_RUMBLE, true),
                physTravel = prefs.getFloat(KEY_PHYS_TRAVEL, 900f),
                deadzone = prefs.getFloat(KEY_DEADZONE, 0.02f),
                responseCurve = prefs.getFloat(KEY_RESPONSE_CURVE, 1.0f),
                nintendoLayout = prefs.getBoolean(KEY_NINTENDO_LAYOUT, false),
                leftStickAsDpad = prefs.getBoolean(KEY_LEFT_STICK_AS_DPAD, false),
                activeProfileId = prefs.getString(KEY_ACTIVE_PROFILE, DEFAULT_PROFILE_ID) ?: DEFAULT_PROFILE_ID,
                cameraSpeedPx = prefs.getFloat(KEY_CAMERA_SPEED_PX, 26f),
                uiTheme = theme,
                colorMode = colorMode,
                glassVariant = glassVariant,
                appLanguage = appLanguage,
            )
        )
    }

    fun save(config: AppConfig) {
        val clean = sanitize(config)
        prefs.edit()
            .putString(KEY_OUTPUT_MODE, clean.outputMode.name)
            .putBoolean(KEY_DSU_ENABLED, clean.dsuEnabled)
            .putBoolean(KEY_ENABLE_RUMBLE, clean.enableRumble)
            .putFloat(KEY_PHYS_TRAVEL, clean.physTravel)
            .putFloat(KEY_DEADZONE, clean.deadzone)
            .putFloat(KEY_RESPONSE_CURVE, clean.responseCurve)
            .putBoolean(KEY_NINTENDO_LAYOUT, clean.nintendoLayout)
            .putBoolean(KEY_LEFT_STICK_AS_DPAD, clean.leftStickAsDpad)
            .putString(KEY_ACTIVE_PROFILE, clean.activeProfileId)
            .putFloat(KEY_CAMERA_SPEED_PX, clean.cameraSpeedPx)
            .putString(KEY_UI_THEME, clean.uiTheme.name)
            .putString(KEY_COLOR_MODE, clean.colorMode.name)
            .putString(KEY_GLASS_VARIANT, clean.glassVariant.name)
            .putString(KEY_APP_LANGUAGE, clean.appLanguage.name)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "hyperion3_prefs"
        private const val DEFAULT_PROFILE_ID = "action_rpg"

        private const val KEY_OUTPUT_MODE = "output_mode"
        private const val KEY_DSU_ENABLED = "dsu_enabled"
        private const val KEY_ENABLE_RUMBLE = "enable_rumble"
        private const val KEY_PHYS_TRAVEL = "phys_travel"
        private const val KEY_DEADZONE = "deadzone"
        private const val KEY_RESPONSE_CURVE = "response_curve"
        private const val KEY_NINTENDO_LAYOUT = "nintendo_layout"
        private const val KEY_LEFT_STICK_AS_DPAD = "left_stick_as_dpad"
        private const val KEY_ACTIVE_PROFILE = "active_profile"
        private const val KEY_CAMERA_SPEED_PX = "camera_speed_px"
        private const val KEY_UI_THEME = "ui_theme"
        private const val KEY_COLOR_MODE = "color_mode"
        private const val KEY_GLASS_VARIANT = "glass_variant"
        private const val KEY_APP_LANGUAGE = "app_language"

        /**
         * Clamps numeric configuration parameters into safe operational bounds.
         */
        fun sanitize(config: AppConfig): AppConfig = config.copy(
            physTravel = config.physTravel.coerceIn(500f, 1600f),
            deadzone = config.deadzone.coerceIn(0f, 0.30f),
            responseCurve = config.responseCurve.coerceIn(0.5f, 2.2f),
            cameraSpeedPx = config.cameraSpeedPx.coerceIn(8f, 65f),
            activeProfileId = config.activeProfileId.ifBlank { DEFAULT_PROFILE_ID },
        )

        private inline fun <reified E : Enum<E>> parseEnum(raw: String?, fallback: E): E {
            if (raw.isNullOrBlank()) return fallback
            return runCatching { enumValueOf<E>(raw) }.getOrDefault(fallback)
        }
    }
}
