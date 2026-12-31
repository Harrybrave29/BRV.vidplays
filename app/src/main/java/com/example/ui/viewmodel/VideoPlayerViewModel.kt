package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.GlassSettingsRepository
import com.example.data.VideoMetadataLoader
import com.example.model.AppThemeMode
import com.example.model.BuiltInGlassPresets
import com.example.model.GlassConfig
import com.example.model.GlassPreset
import com.example.model.GlassQuality
import com.example.model.PlayerTab
import com.example.model.VideoItem
import com.example.model.VideoPlayerUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class VideoPlayerViewModel(
    private val repository: GlassSettingsRepository,
    private val metadataLoader: VideoMetadataLoader
) : ViewModel() {

    private val _uiState = MutableStateFlow(VideoPlayerUiState())
    val uiState: StateFlow<VideoPlayerUiState> = _uiState.asStateFlow()

    private var persistConfigJob: Job? = null
    private var persistVideosJob: Job? = null
    private var toastClearJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = repository.persistedFlow.first()
            val matchedPreset = (BuiltInGlassPresets + saved.customPresets)
                .firstOrNull { isConfigMatching(it.config, saved.config) }
            _uiState.update { state ->
                state.copy(
                    themeMode = saved.themeMode,
                    config = saved.config,
                    effectiveQuality = saved.config.resolveEffectiveQuality(),
                    customPresets = saved.customPresets,
                    activePresetId = matchedPreset?.id,
                    videos = saved.videos,
                    selectedVideoId = saved.videos.firstOrNull()?.id,
                    isLoopEnabled = saved.loopEnabled,
                    keepScreenOn = saved.keepScreenOn,
                    playbackSpeed = saved.playbackSpeed
                )
            }
        }
    }

    // --- Theme Switching ---
    fun selectTheme(mode: AppThemeMode) {
        if (_uiState.value.themeMode == mode) return
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch { repository.saveThemeMode(mode) }
        showToast("Theme: ${mode.displayLabel}")
    }

    // --- Video Library & Real Metadata/Thumbnails ---
    fun importVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingVideos = true) }
            val existingByUri = _uiState.value.videos.associateBy { it.uriString }
            val newlyLoaded = mutableListOf<VideoItem>()

            uris.forEach { uri ->
                if (!existingByUri.containsKey(uri.toString())) {
                    val item = metadataLoader.loadVideoItem(uri)
                    newlyLoaded.add(item)
                }
            }

            if (newlyLoaded.isNotEmpty()) {
                val merged = newlyLoaded + _uiState.value.videos
                _uiState.update { state ->
                    state.copy(
                        videos = merged,
                        selectedVideoId = state.selectedVideoId ?: newlyLoaded.first().id,
                        isImportingVideos = false
                    )
                }
                repository.saveVideos(merged)
                val plural = if (newlyLoaded.size == 1) "video" else "videos"
                showToast("Added ${newlyLoaded.size} $plural")
            } else {
                _uiState.update { it.copy(isImportingVideos = false) }
                showToast("Selected videos are already in library")
            }
        }
    }

    fun selectAndPlayVideo(video: VideoItem) {
        _uiState.update {
            it.copy(
                selectedVideoId = video.id,
                activeTab = PlayerTab.PLAYER,
                isDockExpanded = false
            )
        }
    }

    fun playNextVideo() {
        val list = _uiState.value.videos
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == _uiState.value.selectedVideoId }.coerceAtLeast(0)
        val next = list[(currentIdx + 1) % list.size]
        _uiState.update { it.copy(selectedVideoId = next.id) }
    }

    fun playPreviousVideo() {
        val list = _uiState.value.videos
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == _uiState.value.selectedVideoId }.coerceAtLeast(0)
        val prev = if (currentIdx == 0) list.last() else list[currentIdx - 1]
        _uiState.update { it.copy(selectedVideoId = prev.id) }
    }

    fun removeVideo(video: VideoItem) {
        val updated = _uiState.value.videos.filterNot { it.id == video.id }
        _uiState.update { state ->
            state.copy(
                videos = updated,
                selectedVideoId = when (state.selectedVideoId) {
                    video.id -> updated.firstOrNull()?.id
                    else -> state.selectedVideoId
                }
            )
        }
        viewModelScope.launch {
            metadataLoader.deleteThumbnail(video.thumbnailPath)
            repository.saveVideos(updated)
        }
        showToast("Removed ${video.title}")
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateVideoPosition(videoId: String, positionMs: Long, durationMs: Long) {
        val safePos = positionMs.coerceAtLeast(0L)
        _uiState.update { state ->
            val updated = state.videos.map { item ->
                if (item.id == videoId) {
                    item.copy(
                        lastPositionMs = safePos,
                        durationMs = if (durationMs > 0L) durationMs else item.durationMs
                    )
                } else {
                    item
                }
            }
            state.copy(videos = updated)
        }
        persistVideosJob?.cancel()
        persistVideosJob = viewModelScope.launch {
            delay(1500L)
            repository.saveVideos(_uiState.value.videos)
        }
    }

    fun toggleLoop() {
        val next = !_uiState.value.isLoopEnabled
        _uiState.update { it.copy(isLoopEnabled = next) }
        savePlayerPrefs()
    }

    fun toggleMute() {
        _uiState.update { it.copy(isMuted = !it.isMuted) }
    }

    fun toggleKeepScreenOn() {
        val next = !_uiState.value.keepScreenOn
        _uiState.update { it.copy(keepScreenOn = next) }
        savePlayerPrefs()
    }

    fun updatePlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _uiState.update { it.copy(playbackSpeed = clamped) }
        savePlayerPrefs()
    }

    fun toggleFullscreenPlayer() {
        _uiState.update {
            it.copy(
                isFullscreenPlayer = !it.isFullscreenPlayer,
                isDockExpanded = false
            )
        }
    }

    fun exitFullscreenPlayer() {
        _uiState.update { it.copy(isFullscreenPlayer = false) }
    }

    private fun savePlayerPrefs() {
        val s = _uiState.value
        viewModelScope.launch {
            repository.savePlayerPrefs(
                loopEnabled = s.isLoopEnabled,
                keepScreenOn = s.keepScreenOn,
                playbackSpeed = s.playbackSpeed
            )
        }
    }

    // --- Liquid Glass & Motion Schema Parameters ---
    fun updateBlurRadius(radiusPx: Float) {
        val clamped = radiusPx.coerceIn(GlassConfig.MIN_BLUR_RADIUS_PX, GlassConfig.MAX_BLUR_RADIUS_PX)
        updateConfig { it.copy(blurRadiusPx = clamped) }
    }

    fun updateQuality(quality: GlassQuality) {
        updateConfig { it.copy(quality = quality) }
    }

    fun cycleQuality() {
        val entries = GlassQuality.entries
        val currentIdx = entries.indexOf(_uiState.value.config.quality)
        updateQuality(entries[(currentIdx + 1) % entries.size])
    }

    fun updateMotionSpeed(speed: Float) {
        val clamped = speed.coerceIn(GlassConfig.MIN_MOTION_SPEED, GlassConfig.MAX_MOTION_SPEED)
        updateConfig { it.copy(motionSpeed = clamped) }
    }

    fun resetDefaults() {
        updateConfig(immediate = true) { GlassConfig.Default }
        showToast("Restored default glass parameters")
    }

    fun applyPreset(preset: GlassPreset) {
        updateConfig(immediate = true) { preset.config }
        _uiState.update { it.copy(activePresetId = preset.id) }
        showToast("Applied preset: ${preset.name}")
    }

    fun openSavePresetDialog() {
        _uiState.update { it.copy(isSavePresetDialogOpen = true) }
    }

    fun dismissSavePresetDialog() {
        _uiState.update { it.copy(isSavePresetDialogOpen = false) }
    }

    fun saveCustomPreset(name: String, description: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val newPreset = GlassPreset(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = trimmedName.take(28),
            description = description.trim().ifEmpty { "Saved glass configuration" }.take(60),
            config = _uiState.value.config,
            isBuiltIn = false
        )
        val updated = _uiState.value.customPresets + newPreset
        _uiState.update {
            it.copy(
                customPresets = updated,
                activePresetId = newPreset.id,
                isSavePresetDialogOpen = false
            )
        }
        viewModelScope.launch { repository.saveCustomPresets(updated) }
        showToast("Saved preset: ${newPreset.name}")
    }

    fun deleteCustomPreset(preset: GlassPreset) {
        if (preset.isBuiltIn) return
        val updated = _uiState.value.customPresets.filterNot { it.id == preset.id }
        _uiState.update { state ->
            state.copy(
                customPresets = updated,
                activePresetId = if (state.activePresetId == preset.id) null else state.activePresetId
            )
        }
        viewModelScope.launch { repository.saveCustomPresets(updated) }
        showToast("Deleted preset: ${preset.name}")
    }

    // --- Navigation & Optical Toggles ---
    fun selectTab(tab: PlayerTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                isFullscreenPlayer = if (tab != PlayerTab.PLAYER) false else it.isFullscreenPlayer
            )
        }
    }

    fun toggleDockExpanded() {
        _uiState.update { it.copy(isDockExpanded = !it.isDockExpanded) }
    }

    fun setDockExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isDockExpanded = expanded) }
    }

    fun toggleCaustics() {
        _uiState.update { it.copy(isCausticsEnabled = !it.isCausticsEnabled) }
    }

    fun toggleSpecularSweep() {
        _uiState.update { it.copy(isSpecularSweepEnabled = !it.isSpecularSweepEnabled) }
    }

    fun toggleBackdropGlowBoost() {
        _uiState.update { it.copy(isBackdropGlowBoosted = !it.isBackdropGlowBoosted) }
    }

    fun notifyJsonCopied() {
        showToast("JSON config copied to clipboard")
    }

    private fun showToast(message: String) {
        toastClearJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastClearJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { state ->
                if (state.toastMessage == message) state.copy(toastMessage = null) else state
            }
        }
    }

    private fun updateConfig(immediate: Boolean = false, transform: (GlassConfig) -> GlassConfig) {
        lateinit var nextConfig: GlassConfig
        _uiState.update { state ->
            nextConfig = transform(state.config)
            val matched = state.allPresets.firstOrNull { isConfigMatching(it.config, nextConfig) }
            state.copy(
                config = nextConfig,
                effectiveQuality = nextConfig.resolveEffectiveQuality(),
                activePresetId = matched?.id
            )
        }
        persistConfigJob?.cancel()
        persistConfigJob = viewModelScope.launch {
            if (!immediate) delay(180L)
            repository.saveConfig(nextConfig)
        }
    }

    private fun isConfigMatching(a: GlassConfig, b: GlassConfig): Boolean =
        kotlin.math.abs(a.clampedBlurRadius - b.clampedBlurRadius) < 0.25f &&
            a.quality == b.quality &&
            kotlin.math.abs(a.clampedMotionSpeed - b.clampedMotionSpeed) < 0.02f

    class Factory(
        private val repository: GlassSettingsRepository,
        private val metadataLoader: VideoMetadataLoader
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VideoPlayerViewModel(repository, metadataLoader) as T
        }
    }
}
