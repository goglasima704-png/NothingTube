package com.nothingtube.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

data class VideoChapter(
    val title: String,
    val startSec: Float
)

data class StoryboardLevel(
    val baseUrl: String,
    val levelIndex: Int,
    val frameW: Int,
    val frameH: Int,
    val totalFrames: Int,
    val cols: Int,
    val rows: Int,
    val intervalMs: Float,
    val nameTemplate: String,
    val sigh: String
)

fun parseChaptersFromDescription(description: String, durationSec: Float): List<VideoChapter> {
    if (description.isBlank()) return emptyList()
    val timeRegex = Regex("(?:^|\\s|\\[|\\()(\\d{1,2}:\\d{2}(?::\\d{2})?)(?:\\]|\\))?")
    val result = ArrayList<VideoChapter>()
    val seenSec = HashSet<Int>()

    for (rawLine in description.lines()) {
        val line = rawLine.trim()
        if (line.length < 4) continue
        val match = timeRegex.find(line) ?: continue
        val rawTime = match.groupValues[1]
        val sec = parseChapterSec(rawTime) ?: continue
        if (durationSec > 5f && sec >= durationSec) continue
        val secInt = sec.toInt()
        if (!seenSec.add(secInt)) continue

        val before = line.substring(0, match.range.first).trim()
        val after = line.substring(match.range.last + 1).trim()
        val rawTitle = if (after.isNotBlank()) after else before
        val cleaned = rawTitle
            .trimStart('-', '—', '–', ':', '|', '•', '.', ')', ']', ' ')
            .trimEnd('-', '—', '–', ':', '|', '•', '(', '[', ' ')
            .trim()
        if (cleaned.isNotBlank()) {
            result.add(VideoChapter(title = cleaned, startSec = sec))
        }
    }
    if (result.size < 2) return emptyList()
    return result.sortedBy { it.startSec }
}

fun findCurrentChapter(chapters: List<VideoChapter>, sec: Float): VideoChapter? {
    if (chapters.isEmpty()) return null
    var active: VideoChapter? = null
    for (ch in chapters) {
        if (ch.startSec <= sec + 0.5f) {
            active = ch
        } else {
            break
        }
    }
    return active
}

private fun parseChapterSec(raw: String): Float? {
    val parts = raw.split(":").mapNotNull { it.toIntOrNull() }
    return when (parts.size) {
        2 -> if (parts[1] < 60) (parts[0] * 60 + parts[1]).toFloat() else null
        3 -> if (parts[1] < 60 && parts[2] < 60) (parts[0] * 3600 + parts[1] * 60 + parts[2]).toFloat() else null
        else -> null
    }
}

fun parseStoryboardSpec(spec: String, durationSec: Float): StoryboardLevel? {
    if (spec.isBlank() || !spec.contains("|")) return null
    val parts = spec.split("|")
    if (parts.size < 2) return null
    val baseUrl = parts[0].trim()
    if (!baseUrl.startsWith("http")) return null
    val levels = parts.drop(1)
    val preferredOrder = buildList {
        if (levels.size > 2) add(2)
        if (levels.size > 1) add(1)
        for (i in levels.lastIndex downTo 0) {
            if (i !in this) add(i)
        }
    }
    for (idx in preferredOrder) {
        val fields = levels[idx].split("#")
        if (fields.size < 8) continue
        val w = fields[0].toIntOrNull() ?: continue
        val h = fields[1].toIntOrNull() ?: continue
        val count = fields[2].toIntOrNull() ?: continue
        val cols = fields[3].toIntOrNull() ?: continue
        val rows = fields[4].toIntOrNull() ?: continue
        val rawInterval = fields[5].toFloatOrNull() ?: 0f
        val nameTpl = fields[6].trim()
        val sigh = fields[7].trim()
        if (w <= 0 || h <= 0 || count <= 0 || cols <= 0 || rows <= 0 || nameTpl.isBlank() || sigh.isBlank()) continue
        val intervalMs = if (rawInterval > 0f) {
            rawInterval
        } else {
            (durationSec.coerceAtLeast(1f) * 1000f) / count.toFloat()
        }
        return StoryboardLevel(
            baseUrl = baseUrl,
            levelIndex = idx,
            frameW = w,
            frameH = h,
            totalFrames = count,
            cols = cols,
            rows = rows,
            intervalMs = intervalMs.coerceAtLeast(200f),
            nameTemplate = nameTpl,
            sigh = sigh
        )
    }
    return null
}

object StoryboardFrameLoader {
    private val sheetCache = object : LruCache<String, Bitmap>(10) {}

    suspend fun loadFrame(level: StoryboardLevel, sec: Float): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val idx = ((sec.coerceAtLeast(0f) * 1000f) / level.intervalMs)
                .toInt()
                .coerceIn(0, (level.totalFrames - 1).coerceAtLeast(0))
            val perSheet = (level.cols * level.rows).coerceAtLeast(1)
            val sheetIdx = idx / perSheet
            val inSheet = idx % perSheet
            val row = inSheet / level.cols
            val col = inSheet % level.cols

            val name = level.nameTemplate.replace("\$M", sheetIdx.toString())
            val urlWithPath = level.baseUrl
                .replace("\$L", level.levelIndex.toString())
                .replace("\$N", name)
            val finalUrl = if (urlWithPath.contains("?")) {
                "$urlWithPath&sigh=${level.sigh}"
            } else {
                "$urlWithPath?sigh=${level.sigh}"
            }

            val sheet = synchronized(sheetCache) { sheetCache.get(finalUrl) } ?: run {
                val req = Request.Builder()
                    .url(finalUrl)
                    .header("User-Agent", NetworkClient.USER_AGENT)
                    .get()
                    .build()
                NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body?.bytes() ?: return@use null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { bmp ->
                        synchronized(sheetCache) { sheetCache.put(finalUrl, bmp) }
                    }
                }
            } ?: return@withContext null

            val sx = (col * level.frameW).coerceIn(0, (sheet.width - 1).coerceAtLeast(0))
            val sy = (row * level.frameH).coerceIn(0, (sheet.height - 1).coerceAtLeast(0))
            val cw = level.frameW.coerceAtMost(sheet.width - sx).coerceAtLeast(1)
            val ch = level.frameH.coerceAtMost(sheet.height - sy).coerceAtLeast(1)
            Bitmap.createBitmap(sheet, sx, sy, cw, ch).asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }
}
