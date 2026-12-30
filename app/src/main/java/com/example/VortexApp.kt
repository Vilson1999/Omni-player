package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.MediaRepository
import com.example.data.RamDetector
import com.example.data.SettingsStore
import com.example.data.VortexDatabase
import com.example.playback.PlaybackController
import java.io.File

class VortexApp : Application(), ImageLoaderFactory {
    lateinit var database: VortexDatabase
        private set
    lateinit var repository: MediaRepository
        private set
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var playbackController: PlaybackController
        private set

    private var imageLoaderRef: ImageLoader? = null

    override fun onCreate() {
        super.onCreate()
        database = VortexDatabase.getInstance(this)
        repository = MediaRepository(this, database.vortexDao())
        settingsStore = SettingsStore(this)
        playbackController = PlaybackController(this, repository)
    }

    override fun newImageLoader(): ImageLoader {
        val ram = RamDetector.inspect(this)
        val isLowRam = ram.recommendedLite
        val loader = ImageLoader.Builder(this)
            // Use RGB_565 on 2–3 GB RAM devices to cut decoded thumbnail RAM in half
            .bitmapConfig(if (isLowRam) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
            .crossfade(!isLowRam)
            .respectCacheHeaders(false)
            .components {
                add(coil.intercept.Interceptor { chain ->
                    val data = chain.request.data
                    val raw = when (data) {
                        is String -> data
                        is android.net.Uri -> data.toString()
                        else -> null
                    }
                    if (raw != null && !com.example.playback.isLocalMediaUri(raw)) {
                        throw java.io.IOException("Offline mode: remote images are disabled.")
                    }
                    chain.proceed(chain.request)
                })
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (isLowRam) 0.10 else 0.18)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "coil_thumb_cache"))
                    .maxSizeBytes(if (isLowRam) 20L * 1024 * 1024 else 60L * 1024 * 1024)
                    .build()
            }
            .build()
        imageLoaderRef = loader
        return loader
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            playbackController.saveCurrentPositionNow()
            playbackController.setUiVisible(false)
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE ||
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
        ) {
            imageLoaderRef?.memoryCache?.clear()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        imageLoaderRef?.memoryCache?.clear()
        playbackController.trimIdleResources()
    }
}
