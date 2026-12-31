package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeMode
import com.example.model.GlassConfig
import com.example.model.GlassPreset
import com.example.model.GlassQuality
import com.example.model.VideoItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.brvDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "brv_video_player_settings"
)

data class PersistedAppData(
    val themeMode: AppThemeMode = AppThemeMode.DEEP_OCEAN_AURORA,
    val config: GlassConfig = GlassConfig.Default,
    val customPresets: List<GlassPreset> = emptyList(),
    val videos: List<VideoItem> = emptyList(),
    val loopEnabled: Boolean = false,
    val keepScreenOn: Boolean = true,
    val playbackSpeed: Float = 1.0f
)

class GlassSettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("ui.themeMode")
        val BLUR_RADIUS = floatPreferencesKey("glass.blurRadius")
        val QUALITY = stringPreferencesKey("glass.quality")
        val MOTION_SPEED = floatPreferencesKey("motion.speed")
        val CUSTOM_PRESETS = stringPreferencesKey("custom.presets")
        val VIDEO_LIBRARY = stringPreferencesKey("player.videoLibrary")
        val LOOP_ENABLED = booleanPreferencesKey("player.loopEnabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("player.keepScreenOn")
        val PLAYBACK_SPEED = floatPreferencesKey("player.playbackSpeed")
    }

    val persistedFlow: Flow<PersistedAppData> = context.brvDataStore.data.map { prefs ->
        PersistedAppData(
            themeMode = AppThemeMode.fromWireValue(prefs[Keys.THEME_MODE]),
            config = GlassConfig(
                blurRadiusPx = (prefs[Keys.BLUR_RADIUS] ?: GlassConfig.DEFAULT_BLUR_RADIUS_PX)
                    .coerceIn(GlassConfig.MIN_BLUR_RADIUS_PX, GlassConfig.MAX_BLUR_RADIUS_PX),
                quality = GlassQuality.fromWireValue(prefs[Keys.QUALITY]),
                motionSpeed = (prefs[Keys.MOTION_SPEED] ?: GlassConfig.DEFAULT_MOTION_SPEED)
                    .coerceIn(GlassConfig.MIN_MOTION_SPEED, GlassConfig.MAX_MOTION_SPEED)
            ),
            customPresets = decodePresets(prefs[Keys.CUSTOM_PRESETS]),
            videos = decodeVideos(prefs[Keys.VIDEO_LIBRARY]),
            loopEnabled = prefs[Keys.LOOP_ENABLED] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f)
        )
    }

    suspend fun saveThemeMode(mode: AppThemeMode) {
        context.brvDataStore.edit { it[Keys.THEME_MODE] = mode.wireValue }
    }

    suspend fun saveConfig(config: GlassConfig) {
        context.brvDataStore.edit { prefs ->
            prefs[Keys.BLUR_RADIUS] = config.clampedBlurRadius
            prefs[Keys.QUALITY] = config.quality.wireValue
            prefs[Keys.MOTION_SPEED] = config.clampedMotionSpeed
        }
    }

    suspend fun savePlayerPrefs(loopEnabled: Boolean, keepScreenOn: Boolean, playbackSpeed: Float) {
        context.brvDataStore.edit { prefs ->
            prefs[Keys.LOOP_ENABLED] = loopEnabled
            prefs[Keys.KEEP_SCREEN_ON] = keepScreenOn
            prefs[Keys.PLAYBACK_SPEED] = playbackSpeed.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun saveCustomPresets(presets: List<GlassPreset>) {
        context.brvDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_PRESETS] = encodePresets(presets)
        }
    }

    suspend fun saveVideos(videos: List<VideoItem>) {
        context.brvDataStore.edit { prefs ->
            prefs[Keys.VIDEO_LIBRARY] = encodeVideos(videos)
        }
    }

    private fun encodePresets(presets: List<GlassPreset>): String {
        val array = JSONArray()
        presets.forEach { preset ->
            array.put(
                JSONObject()
                    .put("id", preset.id)
                    .put("name", preset.name)
                    .put("description", preset.description)
                    .put("blurRadius", preset.config.clampedBlurRadius.toDouble())
                    .put("quality", preset.config.quality.wireValue)
                    .put("motionSpeed", preset.config.clampedMotionSpeed.toDouble())
            )
        }
        return array.toString()
    }

    private fun decodePresets(raw: String?): List<GlassPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        GlassPreset(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            description = obj.optString("description", "Saved studio configuration"),
                            config = GlassConfig(
                                blurRadiusPx = obj.optDouble("blurRadius", GlassConfig.DEFAULT_BLUR_RADIUS_PX.toDouble()).toFloat(),
                                quality = GlassQuality.fromWireValue(obj.optString("quality")),
                                motionSpeed = obj.optDouble("motionSpeed", GlassConfig.DEFAULT_MOTION_SPEED.toDouble()).toFloat()
                            ),
                            isBuiltIn = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeVideos(videos: List<VideoItem>): String {
        val array = JSONArray()
        videos.forEach { v ->
            array.put(
                JSONObject()
                    .put("id", v.id)
                    .put("uri", v.uriString)
                    .put("title", v.title)
                    .put("durationMs", v.durationMs)
                    .put("width", v.width)
                    .put("height", v.height)
                    .put("sizeBytes", v.sizeBytes)
                    .put("lastPositionMs", v.lastPositionMs)
                    .put("thumb", v.thumbnailPath ?: "")
            )
        }
        return array.toString()
    }

    private fun decodeVideos(raw: String?): List<VideoItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val thumb = obj.optString("thumb").ifBlank { null }
                    add(
                        VideoItem(
                            id = obj.getString("id"),
                            uriString = obj.getString("uri"),
                            title = obj.getString("title"),
                            durationMs = obj.optLong("durationMs", 0L),
                            width = obj.optInt("width", 0),
                            height = obj.optInt("height", 0),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            lastPositionMs = obj.optLong("lastPositionMs", 0L),
                            thumbnailPath = thumb
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
