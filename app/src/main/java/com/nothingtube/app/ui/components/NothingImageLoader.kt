package com.nothingtube.app.ui.components

import android.content.Context
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.nothingtube.app.data.NetworkClient
import okhttp3.Dispatcher
import java.io.File

object NothingImageLoader {
    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            try {
                val appCtx = context.applicationContext
                val imgDispatcher = Dispatcher().apply {
                    maxRequests = 64
                    maxRequestsPerHost = 24
                }
                val imgClient = NetworkClient.okHttpClient.newBuilder()
                    .dispatcher(imgDispatcher)
                    .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                    .callTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                val loader = ImageLoader.Builder(appCtx)
                    .okHttpClient(imgClient)
                    .memoryCache {
                        MemoryCache.Builder(appCtx)
                            .maxSizePercent(0.32)
                            .build()
                    }
                    .diskCache {
                        DiskCache.Builder()
                            .directory(File(appCtx.cacheDir, "nothing_thumb_cache"))
                            .maxSizeBytes(120L * 1024L * 1024L)
                            .build()
                    }
                    .allowHardware(true)
                    .allowRgb565(true)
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
                        .allowHardware(true)
                        .build()
                    loader.enqueue(req)
                }
            }
        } catch (_: Throwable) {
        }
    }
}
