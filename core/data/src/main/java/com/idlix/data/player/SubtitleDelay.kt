package com.idlix.data.player

object SubtitleDelay {

    const val MIN_DELAY_MS = -10_000L

    const val MAX_DELAY_MS = 10_000L

    const val DEFAULT_DELAY_MS = 0L

    const val STEP_MS = 100L

    fun clamp(delayMs: Long): Long = delayMs.coerceIn(MIN_DELAY_MS, MAX_DELAY_MS)

    fun stepEarlier(delayMs: Long): Long = clamp(delayMs - STEP_MS)

    fun stepLater(delayMs: Long): Long = clamp(delayMs + STEP_MS)

    fun parse(raw: String): Long? {
        val normalized = raw.trim()
        if (normalized.isEmpty()) return null
        val value = normalized.toLongOrNull() ?: return null
        return clamp(value)
    }

    fun format(delayMs: Long): String {
        val clamped = clamp(delayMs)
        val sign = if (clamped > 0) "+" else ""
        return "$sign$clamped ms"
    }
}
