package com.example.di

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.ai.BookEnhancerAiRepository
import com.example.data.local.AppDatabase
import com.example.data.network.ClassicBooksRepository
import com.example.data.prefs.PreferencesRepository
import com.example.data.tts.SpeechTtsController
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val isLowRamDevice: Boolean by lazy {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice == true || (am?.memoryClass ?: 64) <= 96
    }

    val httpClient: OkHttpClient by lazy {
        val httpCacheDir = File(appContext.cacheDir, "http_cache")
        val cacheSize = if (isLowRamDevice) 16L * 1024L * 1024L else 32L * 1024L * 1024L
        OkHttpClient.Builder()
            .cache(Cache(httpCacheDir, cacheSize))
            .connectionPool(ConnectionPool(6, 2, TimeUnit.MINUTES))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "ZhivoeSlovoAndroid/2.1 (literary-reading-app)")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    init {
        val lowRam = isLowRamDevice
        val imageCacheDir = File(appContext.cacheDir, "coil_image_cache")
        val maxDiskBytes = if (lowRam) 32L * 1024L * 1024L else 64L * 1024L * 1024L
        val memFraction = if (lowRam) 0.12 else 0.20

        Coil.setImageLoader(
            ImageLoader.Builder(appContext)
                .okHttpClient { httpClient }
                .memoryCache {
                    MemoryCache.Builder(appContext)
                        .maxSizePercent(memFraction)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(imageCacheDir)
                        .maxSizeBytes(maxDiskBytes)
                        .build()
                }
                .bitmapConfig(if (lowRam) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
                .allowHardware(!lowRam && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                .crossfade(if (lowRam) 0 else 120)
                .respectCacheHeaders(false)
                .build()
        )
    }

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val dao by lazy { database.libraryDao() }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(appContext) }
    val classicBooks: ClassicBooksRepository by lazy {
        ClassicBooksRepository(dao = dao, appContext = appContext, sharedClient = httpClient)
    }
    val bookEnhancerAi: BookEnhancerAiRepository by lazy { BookEnhancerAiRepository() }
    val ttsController: SpeechTtsController by lazy { SpeechTtsController(appContext) }

    fun release() {
        ttsController.release()
    }
}
