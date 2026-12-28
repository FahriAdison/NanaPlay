package com.opencloudgaming.opennow

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.memoryCacheMaxSizePercentWhileInBackground
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.Path.Companion.toOkioPath

class OpenNowApplication : Application(), SingletonImageLoader.Factory {
    private val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var artworkImageLoader: ImageLoader? = null
    internal val httpClient by lazy(::defaultHttpClient)
    internal val settingsStore by lazy { SettingsStore(this) }
    internal val authStore by lazy { AuthStore(this) }
    internal val authRepository by lazy { GfnAuthRepository(this, authStore, httpClient) }
    internal val localTvConnector by lazy { LocalTvConnector() }

    override fun attachBaseContext(base: Context) {
        // Apply the user's chosen app language before any resource is loaded.
        // Uses applyAppLocaleSafe: SettingsStore is not safe here (it touches
        // PackageManager during attachBaseContext which crashes on launch).
        val localized = AppLocale.applyAppLocaleSafe(base)
        super.attachBaseContext(localized)
    }

    override fun onCreate() {
        super.onCreate()
        // Installed before anything else: a force close during launch must land on disk, because the
        // in-app diagnostics buffer is memory-only and dies with the process.
        CrashReporter.install(this)
        // Native (signal-based) capture for force closes that never reach the Java handler
        // (SIGSEGV/SIGABRT/...). Best-effort: if the native library cannot load, this is a no-op.
        NativeCrashReporter.install(this)

        startupScope.launch {
            // Warm up SettingsStore and AuthStore off the main thread (XML parse +
            // Keystore/EncryptedSharedPreferences IPC + PackageManager check).
            val settings = settingsStore.settings.value
            runCatching { authStore.state.value }
            if (isTelevisionDevice()) {
                delay(TV_BACKGROUND_SERVICE_START_DELAY_MS)
            }
            // Schedule WorkManager on IO to avoid SQLite/Room init on the Main thread.
            runCatching { AndroidAuthRefreshScheduler.schedule(this@OpenNowApplication) }
            withContext(Dispatchers.Main) {
                OpenNowAnalytics.setup(this@OpenNowApplication, settings)
            }
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { httpClient }))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, IMAGE_MEMORY_CACHE_FRACTION)
                    .build()
            }
            .memoryCacheMaxSizePercentWhileInBackground(if (isTelevisionDevice()) 0.0 else 0.5)
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve(IMAGE_DISK_CACHE_DIR).toOkioPath())
                    .maxSizeBytes(IMAGE_DISK_CACHE_BYTES)
                    .build()
            }
            .interceptorCoroutineContext(Dispatchers.IO.limitedParallelism(IMAGE_FETCH_PARALLELISM))
            .fetcherCoroutineContext(Dispatchers.IO.limitedParallelism(IMAGE_FETCH_PARALLELISM))
            .decoderCoroutineContext(Dispatchers.IO.limitedParallelism(IMAGE_DECODE_PARALLELISM))
            .crossfade(false)
            .build()
            .also { artworkImageLoader = it }

    internal fun releaseCachedArtworkForStream() {
        artworkImageLoader?.memoryCache?.clear()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        val shouldClear = level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        if (shouldClear) {
            artworkImageLoader?.memoryCache?.clear()
        }
    }

    override fun onTerminate() {
        localTvConnector.close()
        super.onTerminate()
    }

    private fun isTelevisionDevice(): Boolean =
        packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK == Configuration.UI_MODE_TYPE_TELEVISION

    private companion object {
        const val TV_BACKGROUND_SERVICE_START_DELAY_MS = 2_500L
        // Tuned for 4 GB RAM phones: cap memory cache and bound fetch/decode pools.
        const val IMAGE_MEMORY_CACHE_FRACTION = 0.20
        const val IMAGE_DISK_CACHE_DIR = "image_cache"
        const val IMAGE_DISK_CACHE_BYTES = 192L * 1024 * 1024
        const val IMAGE_FETCH_PARALLELISM = 4
        const val IMAGE_DECODE_PARALLELISM = 2
    }
}
