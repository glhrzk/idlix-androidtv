package com.idlix.data

import com.idlix.data.player.SubtitleDelay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubtitleDelayTest {

    @Test
    fun clampKeepsInRangeValues() {
        assertEquals(0L, SubtitleDelay.clamp(0L))
        assertEquals(500L, SubtitleDelay.clamp(500L))
        assertEquals(-500L, SubtitleDelay.clamp(-500L))
    }

    @Test
    fun clampLimitsToPlusMinusTenSeconds() {
        assertEquals(10_000L, SubtitleDelay.clamp(60_000L))
        assertEquals(-10_000L, SubtitleDelay.clamp(-60_000L))
        assertEquals(10_000L, SubtitleDelay.clamp(10_001L))
        assertEquals(-10_000L, SubtitleDelay.clamp(-10_001L))
    }

    @Test
    fun stepsMoveByOneHundredMilliseconds() {
        assertEquals(100L, SubtitleDelay.stepLater(0L))
        assertEquals(-100L, SubtitleDelay.stepEarlier(0L))
        assertEquals(10_000L, SubtitleDelay.stepLater(9_950L))
        assertEquals(-10_000L, SubtitleDelay.stepEarlier(-9_950L))
    }

    @Test
    fun parseAcceptsSignedWholeMilliseconds() {
        assertEquals(200L, SubtitleDelay.parse("200"))
        assertEquals(-500L, SubtitleDelay.parse("-500"))
        assertEquals(500L, SubtitleDelay.parse("+500"))
        assertEquals(0L, SubtitleDelay.parse("  0  "))
    }

    @Test
    fun parseClampsOutOfRangeInput() {
        assertEquals(10_000L, SubtitleDelay.parse("99999"))
        assertEquals(-10_000L, SubtitleDelay.parse("-99999"))
    }

    @Test
    fun parseRejectsNonWholeNumbers() {
        assertNull(SubtitleDelay.parse(""))
        assertNull(SubtitleDelay.parse("   "))
        assertNull(SubtitleDelay.parse("abc"))
        assertNull(SubtitleDelay.parse("1.5"))
        assertNull(SubtitleDelay.parse("200ms"))
        assertNull(SubtitleDelay.parse("--100"))
    }

    @Test
    fun formatShowsSignAndUnit() {
        assertEquals("0 ms", SubtitleDelay.format(0L))
        assertEquals("+500 ms", SubtitleDelay.format(500L))
        assertEquals("-200 ms", SubtitleDelay.format(-200L))
        assertEquals("+10000 ms", SubtitleDelay.format(99_999L))
    }
}
