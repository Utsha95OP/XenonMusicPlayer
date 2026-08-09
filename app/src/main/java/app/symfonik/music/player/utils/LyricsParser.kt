package app.symfonik.music.player.utils

import kotlin.math.max

data class LyricLine(
    val timeMs: Long, // 0 for unsynced
    val text: String
)

object LyricsParser {

    private val lrcTimeRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")

    fun parseLrc(lrcText: String): List<LyricLine> {
        if (lrcText.isBlank()) return emptyList()
        val lines = mutableListOf<LyricLine>()
        for (rawLine in lrcText.lines()) {
            val matches = lrcTimeRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) {
                // Could be plain lyric continuation
                if (rawLine.isNotBlank() && !rawLine.startsWith("[") ) {
                    // If no timestamp yet, treat as unsynced
                    if (lines.isEmpty() || lines.last().timeMs == 0L) {
                        lines.add(LyricLine(0L, rawLine.trim()))
                    }
                }
                continue
            }
            val text = rawLine.replace(lrcTimeRegex, "").trim()
            if (text.isEmpty()) continue
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: 0
                val sec = m.groupValues[2].toLongOrNull() ?: 0
                val msPart = m.groupValues[3]
                val ms = when (msPart.length) {
                    1 -> msPart.toLongOrNull()?.let { it * 100 } ?: 0
                    2 -> msPart.toLongOrNull()?.let { it * 10 } ?: 0
                    3 -> msPart.toLongOrNull() ?: 0
                    else -> 0
                }
                val totalMs = min * 60 * 1000 + sec * 1000 + ms
                lines.add(LyricLine(totalMs, text))
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    fun parsePossiblySynced(text: String): List<LyricLine> {
        val lrc = parseLrc(text)
        return if (lrc.isNotEmpty() && lrc.count { it.timeMs > 0 } > 2) lrc else text.lines().filter { it.isNotBlank() }.map { LyricLine(0L, it.trim()) }
    }

    fun findCurrentLineIndex(lyrics: List<LyricLine>, positionMs: Long): Int {
        if (lyrics.isEmpty()) return -1
        if (lyrics.all { it.timeMs == 0L }) return -1
        var idx = -1
        for (i in lyrics.indices) {
            if (lyrics[i].timeMs <= positionMs) idx = i else break
        }
        return idx
    }

    fun formatTime(ms: Long): String {
        val totalSec = ms / 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        val millis = ms % 1000
        return "%02d:%02d.%03d".format(min, sec, millis)
    }
}
