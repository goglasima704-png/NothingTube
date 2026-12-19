package com.nothingtube.app.ui.components

import android.content.Context
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.nothingtube.app.data.NetworkClient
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
                val loader = ImageLoader.Builder(appCtx)
                    .okHttpClient(NetworkClient.probeHttpClient.newBuilder().dispatcher(okhttp3.Dispatcher()).build())
                    .memoryCache {
                        MemoryCache.Builder(appCtx)
                            .maxSizePercent(0.30)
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
                    .crossfade(120)
                    .respectCacheHeaders(false)
                    .build()
                Coil.setImageLoader(loader)
                initialized = true
            } catch (_: Throwable) {
            }
        }
    }
}
