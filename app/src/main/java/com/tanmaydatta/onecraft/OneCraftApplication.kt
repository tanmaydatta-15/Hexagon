package com.tanmaydatta.onecraft

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.tanmaydatta.onecraft.converter.FfmpegKitEngine
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * OneCraft global Application entry point.
 * - Provides global Coil ImageLoader with VideoFrameDecoder.Factory() so every local and
 *   downloaded video automatically renders real video frames instead of generic placeholders.
 * - Warms up YoutubeDL, FFmpeg, Aria2c, and PDFBox on Dispatchers.IO and exposes isEngineReady.
 */
class OneCraftApplication : Application(), ImageLoaderFactory {

    companion object {
        private const val TAG = "OneCraftApplication"

        private val _isEngineReady = MutableStateFlow(false)
        val isEngineReady: StateFlow<Boolean> = _isEngineReady.asStateFlow()

        private val _isFfmpegReady = MutableStateFlow(false)
        val isFfmpegReady: StateFlow<Boolean> = _isFfmpegReady.asStateFlow()

        private val _isAria2cReady = MutableStateFlow(false)
        val isAria2cReady: StateFlow<Boolean> = _isAria2cReady.asStateFlow()

        @Volatile
        lateinit var appContext: android.content.Context
            private set
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        FfmpegKitEngine.attachContext(applicationContext)

        appScope.launch {
            runCatching { PDFBoxResourceLoader.init(applicationContext) }
                .onFailure { Log.w(TAG, "PDFBox init deferred: ${it.message}") }

            val ytdlOk = runCatching {
                YoutubeDL.getInstance().init(applicationContext)
                true
            }.onFailure {
                Log.w(TAG, "YoutubeDL init failed: ${it.message}")
            }.getOrDefault(false)

            val ffmpegOk = runCatching {
                FFmpeg.getInstance().init(applicationContext)
                true
            }.onFailure {
                Log.w(TAG, "youtubedl-ffmpeg init failed: ${it.message}")
            }.getOrDefault(false)

            val ariaOk = runCatching {
                Aria2c.getInstance().init(applicationContext)
                true
            }.onFailure {
                Log.w(TAG, "youtubedl-aria2c init failed: ${it.message}")
            }.getOrDefault(false)

            _isFfmpegReady.value = ffmpegOk
            _isAria2cReady.value = ariaOk
            _isEngineReady.value = ytdlOk
            if (ffmpegOk) {
                FfmpegKitEngine.ensureInitialized()
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("onecraft_image_cache"))
                    .maxSizePercent(0.05)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
