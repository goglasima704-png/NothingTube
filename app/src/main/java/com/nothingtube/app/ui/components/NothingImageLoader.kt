package com.nothingtube.app.ui.components

import android.app.ActivityManager
import android.content.Context
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.NetworkClient
import okhttp3.Dispatcher
import java.io.File

object NothingImageLoader {
    @Volatile
    private var initialized = false

    fun isLowEndDevice(context: Context): Boolean {
        return try {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val lowRam = am?.isLowRamDevice == true
            val memClass = am?.memoryClass ?: 256
            lowRam || memClass <= 192 || AppSettings.liteModeEnabled.value
        } catch (_: Throwable) {
            AppSettings.liteModeEnabled.value
        }
    }

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            try {
                val appCtx = context.applicationContext
                val lowEnd = isLowEndDevice(appCtx)
                val imgDispatcher = Dispatcher().apply {
                    maxRequests = if (lowEnd) 32 else 96
                    maxRequestsPerHost = if (lowEnd) 14 else 36
                }
                val imgClient = NetworkClient.okHttpClient.newBuilder()
                    .dispatcher(imgDispatcher)
                    .connectTimeout(4, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
                    .callTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                val loader = ImageLoader.Builder(appCtx)
                    .okHttpClient(imgClient)
                    .memoryCache {
                        MemoryCache.Builder(appCtx)
                            .maxSizePercent(if (lowEnd) 0.20 else 0.32)
                            .build()
                    }
                    .diskCache {
                        DiskCache.Builder()
                            .directory(File(appCtx.cacheDir, "nothing_thumb_cache"))
                            .maxSizeBytes(if (lowEnd) 100L * 1024L * 1024L else 200L * 1024L * 1024L)
                            .build()
                    }
                    .allowHardware(true)
                    .allowRgb565(true)
                    .bitmapFactoryMaxParallelism(if (lowEnd) 2 else 4)
                    .crossfade(false)
                    .respectCacheHeaders(false)
                    .build()
                Coil.setImageLoader(loader)
                initialized = true
            } catch (_: Throwable) {
            }
        }
    }

    fun getDiskCacheSizeBytes(context: Context): Long {
        return try {
            val dir = File(context.applicationContext.cacheDir, "nothing_thumb_cache")
            if (!dir.exists()) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } catch (_: Throwable) {
            0L
        }
    }

    fun clearAllCaches(context: Context) {
        try {
            val appCtx = context.applicationContext
            val loader = Coil.imageLoader(appCtx)
            loader.memoryCache?.clear()
            val dir = File(appCtx.cacheDir, "nothing_thumb_cache")
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.deleteRecursively() }
            }
            NetworkClient.log("Кэш обложек (RAM + диск) очищен")
        } catch (_: Throwable) {
        }
    }

    fun prefetchThumbnails(context: Context, urls: List<String>, portrait: Boolean = false) {
        if (AppSettings.liteModeEnabled.value) return
        try {
            val appCtx = context.applicationContext
            val loader = Coil.imageLoader(appCtx)
            val w = 720
            val h = if (portrait) 1280 else 405
            urls.distinct().forEach { url ->
                if (url.isNotBlank()) {
                    val req = coil.request.ImageRequest.Builder(appCtx)
                        .data(url)
                        .size(w, h)
                        .precision(coil.size.Precision.INEXACT)
                        .allowRgb565(true)
                        .allowHardware(true)
                        .build()
                    loader.enqueue(req)
                }
            }
        } catch (_: Throwable) {
        }
    }
}
