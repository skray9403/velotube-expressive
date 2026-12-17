package com.velotube.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Collections

@OptIn(UnstableApi::class)
object VeloTubeMediaCache {
    private const val TAG = "VeloTubeCache"
    private const val MAX_CACHE_BYTES = 100L * 1024L * 1024L // 100 MB LRU disk cache
    private const val MAX_PREFETCHED_TRACKED = 200

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var simpleCache: SimpleCache? = null

    private val prefetchedUrls: MutableSet<String> = Collections.synchronizedSet(
        object : LinkedHashMap<String, Boolean>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
                size > MAX_PREFETCHED_TRACKED
        }.let { Collections.newSetFromMap(it) }
    )

    fun init(context: Context) {
        appContext = context.applicationContext
        getCache(context.applicationContext)
    }

    fun getCache(context: Context): SimpleCache {
        appContext = context.applicationContext
        return simpleCache ?: synchronized(this) {
            simpleCache ?: run {
                val appCtx = context.applicationContext
                val dir = File(appCtx.cacheDir, "velotube_media_cache")
                val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES)
                val dbProvider = StandaloneDatabaseProvider(appCtx)
                SimpleCache(dir, evictor, dbProvider).also { simpleCache = it }
            }
        }
    }

    fun cacheDataSourceFactory(
        context: Context,
        upstreamFactory: DataSource.Factory
    ): DataSource.Factory {
        return CacheDataSource.Factory()
            .setCache(getCache(context))
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    suspend fun prefetchFirstBytes(url: String, userAgent: String, maxBytes: Long) {
        val ctx = appContext ?: return
        if (!SecurityGuards.isTrustedMediaOrCaptionHttpsUrl(url)) return
        if (!prefetchedUrls.add(url)) return
        withContext(Dispatchers.IO) {
            runCatching {
                val headers = buildMap {
                    put("Origin", "https://www.youtube.com")
                    put("Referer", "https://www.youtube.com/")
                }
                val upstream = OkHttpDataSource.Factory(NewPipeEngine.sharedOkHttpClient)
                    .setUserAgent(userAgent)
                    .setDefaultRequestProperties(headers)
                val cacheDs = CacheDataSource.Factory()
                    .setCache(getCache(ctx))
                    .setUpstreamDataSourceFactory(upstream)
                    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                    .createDataSource()
                val spec = DataSpec.Builder()
                    .setUri(Uri.parse(url))
                    .setPosition(0L)
                    .setLength(maxBytes)
                    .build()
                CacheWriter(cacheDs, spec, null, null).cache()
                Log.i(TAG, "PREFETCH_WARMED ${maxBytes / 1024}KB")
            }.onFailure {
                prefetchedUrls.remove(url)
            }
        }
    }

    suspend fun clearAll() {
        prefetchedUrls.clear()
        val cache = simpleCache ?: return
        withContext(Dispatchers.IO) {
            runCatching {
                cache.keys.toList().forEach { key ->
                    cache.removeResource(key)
                }
            }
        }
    }

    fun usedBytes(context: Context): Long = runCatching { getCache(context).cacheSpace }.getOrDefault(0L)
}
