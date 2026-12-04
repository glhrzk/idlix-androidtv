package com.idlix.mobile.player

import androidx.media3.common.C
import androidx.media3.common.text.Cue
import androidx.media3.extractor.text.Subtitle
import org.junit.Assert.assertEquals
import org.junit.Test

class OffsetSubtitleTest {

    private class FakeSubtitle(
        private val eventTimesUs: LongArray
    ) : Subtitle {
        override fun getNextEventTimeIndex(timeUs: Long): Int {
            for (i in eventTimesUs.indices) {
                if (eventTimesUs[i] > timeUs) return i
            }
            return C.INDEX_UNSET
        }

        override fun getEventTimeCount(): Int = eventTimesUs.size

        override fun getEventTime(index: Int): Long = eventTimesUs[index]

        override fun getCues(timeUs: Long): List<Cue> = emptyList()
    }

    @Test
    fun `positive delay shifts event times later`() {
        val shifted = OffsetSubtitle(FakeSubtitle(longArrayOf(10_000_000L, 12_000_000L)), 500_000L)

        assertEquals(10_500_000L, shifted.getEventTime(0))
        assertEquals(12_500_000L, shifted.getEventTime(1))
        assertEquals(2, shifted.eventTimeCount)
    }

    @Test
    fun `negative delay shifts event times earlier`() {
        val shifted = OffsetSubtitle(FakeSubtitle(longArrayOf(10_000_000L, 12_000_000L)), -500_000L)

        assertEquals(9_500_000L, shifted.getEventTime(0))
        assertEquals(11_500_000L, shifted.getEventTime(1))
    }

    @Test
    fun `event times never shift before zero`() {
        val shifted = OffsetSubtitle(FakeSubtitle(longArrayOf(200_000L)), -500_000L)

        assertEquals(0L, shifted.getEventTime(0))
    }

    @Test
    fun `unset event times stay unset`() {
        val shifted = OffsetSubtitle(FakeSubtitle(longArrayOf(C.TIME_UNSET)), 500_000L)

        assertEquals(C.TIME_UNSET, shifted.getEventTime(0))
    }

    @Test
    fun `next event index is answered in shifted time`() {
        val shifted = OffsetSubtitle(FakeSubtitle(longArrayOf(10_000_000L, 12_000_000L)), 500_000L)

        assertEquals(0, shifted.getNextEventTimeIndex(10_400_000L))
        assertEquals(1, shifted.getNextEventTimeIndex(10_500_000L))
        assertEquals(C.INDEX_UNSET, shifted.getNextEventTimeIndex(12_500_000L))
    }

    @Test
    fun `zero delay leaves event times untouched`() {
        val shifted = OffsetSubtitle(FakeSubtitle(longArrayOf(10_000_000L)), 0L)

        assertEquals(10_000_000L, shifted.getEventTime(0))
        assertEquals(0, shifted.getNextEventTimeIndex(9_999_999L))
    }
}
