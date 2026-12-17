package com.velotube.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.velotube.model.Channel
import com.velotube.model.Playlist
import com.velotube.model.Video
import org.json.JSONArray
import org.json.JSONObject

data class CachedFeedSnapshot(
    val videos: List<Video>,
    val channels: List<Channel>,
    val playlists: List<Playlist>,
    val historyIds: List<String>,
    val updatedAtMs: Long
)

object VeloTubeLocalStore {
    private const val TAG = "VeloTubeLocalStore"
    private const val DB_NAME = "velotube_local.db"
    private const val DB_VERSION = 1

    private const val TABLE_POSITIONS = "watch_positions"
    private const val TABLE_CACHE = "feed_cache"
    private const val SNAPSHOT_KEY = "home_snapshot_v1"

    @Volatile
    private var dbHelper: Helper? = null

    fun init(context: Context) {
        if (dbHelper == null) {
            synchronized(this) {
                if (dbHelper == null) {
                    dbHelper = Helper(context.applicationContext)
                }
            }
        }
    }

    private class Helper(ctx: Context) : SQLiteOpenHelper(ctx, DB_NAME, null, DB_VERSION) {
        override fun onConfigure(db: SQLiteDatabase) {
            super.onConfigure(db)
            db.enableWriteAheadLogging()
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_POSITIONS (
                    video_id TEXT PRIMARY KEY,
                    position_ms INTEGER NOT NULL,
                    duration_ms INTEGER NOT NULL,
                    updated_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_CACHE (
                    cache_key TEXT PRIMARY KEY,
                    payload TEXT NOT NULL,
                    updated_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    fun clearFeedCache() {
        val helper = dbHelper ?: return
        runCatching {
            helper.writableDatabase.delete(TABLE_CACHE, null, null)
        }
    }

    fun saveWatchPosition(videoId: String, positionMs: Long, durationMs: Long) {
        val helper = dbHelper ?: return
        if (videoId.isBlank() || positionMs < 0L) return
        runCatching {
            val db = helper.writableDatabase
            val finished = durationMs > 10_000L && positionMs >= (durationMs * 0.95).toLong()
            if (finished) {
                db.delete(TABLE_POSITIONS, "video_id = ?", arrayOf(videoId))
            } else if (positionMs >= 3_000L) {
                val cv = ContentValues().apply {
                    put("video_id", videoId)
                    put("position_ms", positionMs)
                    put("duration_ms", durationMs.coerceAtLeast(1L))
                    put("updated_at", System.currentTimeMillis())
                }
                db.insertWithOnConflict(TABLE_POSITIONS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
        }.onFailure { Log.w(TAG, "saveWatchPosition failed: ${it.message}") }
    }

    fun getWatchPositionMs(videoId: String): Long {
        val helper = dbHelper ?: return 0L
        return runCatching {
            helper.readableDatabase.rawQuery(
                "SELECT position_ms FROM $TABLE_POSITIONS WHERE video_id = ? LIMIT 1",
                arrayOf(videoId)
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0).coerceAtLeast(0L) else 0L
            }
        }.getOrDefault(0L)
    }

    fun getAllWatchProgress(): Map<String, Float> {
        val helper = dbHelper ?: return emptyMap()
        return runCatching {
            val map = LinkedHashMap<String, Float>()
            helper.readableDatabase.rawQuery(
                "SELECT video_id, position_ms, duration_ms FROM $TABLE_POSITIONS ORDER BY updated_at DESC LIMIT 300",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0)
                    val pos = cursor.getLong(1)
                    val dur = cursor.getLong(2).coerceAtLeast(1L)
                    map[id] = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveFeedSnapshot(
        videos: List<Video>,
        channels: List<Channel>,
        playlists: List<Playlist>,
        historyIds: List<String>
    ) {
        val helper = dbHelper ?: return
        if (videos.isEmpty() && playlists.isEmpty()) return
        runCatching {
            val root = JSONObject().apply {
                put("channels", JSONArray().apply {
                    channels.take(80).forEach { ch ->
                        put(JSONObject().apply {
                            put("id", ch.id)
                            put("name", ch.name)
                            put("handle", ch.handle)
                            put("initials", ch.initials)
                            put("sub", ch.subscriberCount)
                            put("color", ch.accentColor.toArgb())
                            if (!ch.avatarUrl.isNullOrBlank()) put("avatar", ch.avatarUrl)
                        })
                    }
                })
                put("videos", JSONArray().apply {
                    videos.take(80).forEach { v ->
                        put(JSONObject().apply {
                            put("id", v.id)
                            put("chId", v.channelId)
                            put("title", v.title)
                            put("dur", v.durationSec)
                            put("prog", v.initialProgress.toDouble())
                            put("views", v.viewsLabel)
                            put("age", v.ageLabel)
                            put("today", v.isToday)
                            put("hdr", v.is4kHdr)
                            put("long", v.isLongForm)
                            put("tag", v.tag)
                            put("qb", v.qualityBadge)
                            put("likes", v.likesCount)
                            put("dislikes", v.dislikesCount)
                            put("glow", v.ambientGlow.toArgb())
                            if (!v.thumbnailUrl.isNullOrBlank()) put("thumb", v.thumbnailUrl)
                            put("real", v.isRealYouTube)
                        })
                    }
                })
                put("playlists", JSONArray().apply {
                    playlists.take(40).forEach { pl ->
                        put(JSONObject().apply {
                            put("id", pl.id)
                            put("name", pl.name)
                            put("ids", JSONArray(pl.videoIds.take(100)))
                        })
                    }
                })
                put("history", JSONArray(historyIds.take(100)))
            }
            val cv = ContentValues().apply {
                put("cache_key", SNAPSHOT_KEY)
                put("payload", root.toString())
                put("updated_at", System.currentTimeMillis())
            }
            helper.writableDatabase.insertWithOnConflict(
                TABLE_CACHE,
                null,
                cv,
                SQLiteDatabase.CONFLICT_REPLACE
            )
        }.onFailure { Log.w(TAG, "saveFeedSnapshot failed: ${it.message}") }
    }

    fun loadFeedSnapshot(): CachedFeedSnapshot? {
        val helper = dbHelper ?: return null
        return runCatching {
            helper.readableDatabase.rawQuery(
                "SELECT payload, updated_at FROM $TABLE_CACHE WHERE cache_key = ? LIMIT 1",
                arrayOf(SNAPSHOT_KEY)
            ).use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val raw = cursor.getString(0)
                val updatedAt = cursor.getLong(1)
                val root = JSONObject(raw)

                val channels = mutableListOf<Channel>()
                val chArr = root.optJSONArray("channels") ?: JSONArray()
                for (i in 0 until chArr.length()) {
                    val o = chArr.optJSONObject(i) ?: continue
                    channels += Channel(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        handle = o.optString("handle"),
                        initials = o.optString("initials", "YT"),
                        subscriberCount = o.optString("sub", "YouTube"),
                        accentColor = Color(o.optInt("color", 0xFFE53935.toInt())),
                        avatarUrl = o.optString("avatar").takeIf { it.isNotBlank() }
                    )
                }

                val videos = mutableListOf<Video>()
                val vArr = root.optJSONArray("videos") ?: JSONArray()
                for (i in 0 until vArr.length()) {
                    val o = vArr.optJSONObject(i) ?: continue
                    val glow = Color(o.optInt("glow", 0xFF1E88E5.toInt()))
                    videos += Video(
                        id = o.optString("id"),
                        channelId = o.optString("chId"),
                        title = o.optString("title"),
                        durationSec = o.optInt("dur", 600),
                        initialProgress = o.optDouble("prog", 0.0).toFloat(),
                        viewsLabel = o.optString("views", "YouTube"),
                        ageLabel = o.optString("age", ""),
                        isToday = o.optBoolean("today", false),
                        is4kHdr = o.optBoolean("hdr", false),
                        isLongForm = o.optBoolean("long", false),
                        tag = o.optString("tag", "HD"),
                        qualityBadge = o.optString("qb", "YouTube HD"),
                        likesCount = o.optInt("likes", 0),
                        dislikesCount = o.optInt("dislikes", 0),
                        captionLine = "Live captions available in player",
                        artworkGradient = listOf(glow, Color(0xFF121216)),
                        ambientGlow = glow,
                        thumbnailUrl = o.optString("thumb").takeIf { it.isNotBlank() },
                        isRealYouTube = o.optBoolean("real", true)
                    )
                }

                val playlists = mutableListOf<Playlist>()
                val pArr = root.optJSONArray("playlists") ?: JSONArray()
                for (i in 0 until pArr.length()) {
                    val o = pArr.optJSONObject(i) ?: continue
                    val idsArr = o.optJSONArray("ids") ?: JSONArray()
                    val ids = List(idsArr.length()) { idx -> idsArr.optString(idx) }.filter { it.isNotBlank() }
                    playlists += Playlist(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        videoIds = ids
                    )
                }

                val historyArr = root.optJSONArray("history") ?: JSONArray()
                val historyIds = List(historyArr.length()) { idx -> historyArr.optString(idx) }.filter { it.isNotBlank() }

                CachedFeedSnapshot(
                    videos = videos,
                    channels = channels,
                    playlists = playlists,
                    historyIds = historyIds,
                    updatedAtMs = updatedAt
                )
            }
        }.getOrNull()
    }
}
