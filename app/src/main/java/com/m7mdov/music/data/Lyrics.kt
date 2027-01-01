package com.m7mdov.music.data

import android.content.Context
import android.net.Uri
import android.util.LruCache
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object LrcParser {
    private val tag = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")

    fun parse(text: String): Lyrics? {
        val lines = ArrayList<LyricLine>()
        text.lineSequence().forEach { raw ->
            val matches = tag.findAll(raw).toList()
            if (matches.isEmpty()) return@forEach
            val content = raw.substring(matches.last().range.last + 1).trim()
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: continue
                val sec = m.groupValues[2].toLongOrNull() ?: continue
                val frac = m.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> frac.toLong() * 100
                    2 -> frac.toLong() * 10
                    else -> frac.take(3).toLong()
                }
                lines += LyricLine(min * 60_000 + sec * 1000 + ms, content)
            }
        }
        if (lines.isEmpty()) return null
        return Lyrics(lines.sortedBy { it.timeMs }, synced = true, source = "")
    }

    fun plain(text: String): Lyrics? {
        val lines = text.lines().map { LyricLine(-1, it.trim()) }
        if (lines.all { it.text.isBlank() }) return null
        return Lyrics(lines, synced = false, source = "")
    }
}

class LyricsRepository(private val context: Context) {
    private val cache = LruCache<Long, Lyrics>(40)
    private var indexKey: String? = null
    private var index: Map<String, Uri> = emptyMap()

    suspend fun load(song: Song, settings: AppSettings): Lyrics? = withContext(Dispatchers.IO) {
        cache.get(song.id)?.let { return@withContext it }
        val result = runCatching { fromFolder(song, settings.lyricsTree) }.getOrNull()
            ?: if (settings.onlineLyrics) runCatching { fromLrclib(song) }.getOrNull() else null
        result?.also { cache.put(song.id, it) }
    }

    fun invalidate() {
        cache.evictAll(); indexKey = null; index = emptyMap()
    }

    @Synchronized
    private fun fromFolder(song: Song, tree: String?): Lyrics? {
        if (tree == null) return null
        if (indexKey != tree) {
            val root = DocumentFile.fromTreeUri(context, Uri.parse(tree)) ?: return null
            val map = HashMap<String, Uri>()
            fun walk(dir: DocumentFile, depth: Int) {
                for (f in dir.listFiles()) {
                    val n = f.name ?: continue
                    if (f.isDirectory && depth < 2) walk(f, depth + 1)
                    else if (n.endsWith(".lrc", ignoreCase = true)) map[n.lowercase()] = f.uri
                }
            }
            walk(root, 0)
            index = map; indexKey = tree
        }
        val base = song.fileName.substringBeforeLast('.')
        val candidates = listOf("$base.lrc", "${song.title}.lrc", "${song.artist} - ${song.title}.lrc")
        val uri = candidates.firstNotNullOfOrNull { index[it.lowercase()] } ?: return null
        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: return null
        return (LrcParser.parse(text) ?: LrcParser.plain(text))?.copy(source = "lrc")
    }

    private fun fromLrclib(song: Song): Lyrics? {
        val params = buildString {
            append("track_name=").append(Http.enc(song.title))
            if (song.artist.isNotBlank()) append("&artist_name=").append(Http.enc(song.artist))
            if (song.album.isNotBlank()) append("&album_name=").append(Http.enc(song.album))
            append("&duration=").append(song.durationMs / 1000)
        }
        val obj: JSONObject = runCatching { JSONObject(Http.get("https://lrclib.net/api/get?$params")) }.getOrNull()
            ?: runCatching {
                val q = buildString {
                    append("track_name=").append(Http.enc(song.title))
                    if (song.artist.isNotBlank()) append("&artist_name=").append(Http.enc(song.artist))
                }
                JSONArray(Http.get("https://lrclib.net/api/search?$q")).optJSONObject(0)
            }.getOrNull()
            ?: return null
        fun field(name: String) = if (obj.isNull(name)) null else obj.optString(name).takeIf { it.isNotBlank() }
        val synced = field("syncedLyrics")?.let(LrcParser::parse)
        val result = synced ?: field("plainLyrics")?.let(LrcParser::plain)
        return result?.copy(source = "LRCLIB")
    }
}
