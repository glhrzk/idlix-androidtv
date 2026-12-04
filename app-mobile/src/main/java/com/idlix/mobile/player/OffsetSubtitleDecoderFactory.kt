package com.idlix.mobile.player

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.text.SubtitleDecoderFactory
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SimpleSubtitleDecoder
import androidx.media3.extractor.text.Subtitle
import androidx.media3.extractor.text.SubtitleDecoder
import androidx.media3.extractor.text.SubtitleParser

@UnstableApi
internal class OffsetSubtitle(
    private val delegate: Subtitle,
    private val offsetUs: Long
) : Subtitle {

    override fun getNextEventTimeIndex(timeUs: Long): Int =
        delegate.getNextEventTimeIndex(timeUs - offsetUs)

    override fun getEventTimeCount(): Int = delegate.eventTimeCount

    override fun getEventTime(index: Int): Long {
        val eventTime = delegate.getEventTime(index)
        if (eventTime == C.TIME_UNSET) return C.TIME_UNSET
        return (eventTime + offsetUs).coerceAtLeast(0L)
    }

    override fun getCues(timeUs: Long): List<Cue> {
        val shiftedTimeUs = timeUs - offsetUs
        if (shiftedTimeUs < 0L) return emptyList()
        return delegate.getCues(shiftedTimeUs)
    }
}

@UnstableApi
private class OffsetSubtitleDecoder(
    private val subtitleParser: SubtitleParser,
    private val delayUs: () -> Long
) : SimpleSubtitleDecoder("OffsetSubtitleDecoder") {

    override fun decode(data: ByteArray, length: Int, reset: Boolean): Subtitle {
        if (reset) {
            subtitleParser.reset()
        }
        return OffsetSubtitle(
            subtitleParser.parseToLegacySubtitle(data, /* offset= */ 0, length),
            delayUs()
        )
    }
}

@UnstableApi
class OffsetSubtitleDecoderFactory(
    private val delayUs: () -> Long
) : SubtitleDecoderFactory {

    private val parserFactory = DefaultSubtitleParserFactory()

    override fun supportsFormat(format: Format): Boolean =
        SubtitleDecoderFactory.DEFAULT.supportsFormat(format)

    override fun createDecoder(format: Format): SubtitleDecoder {
        val mimeType = format.sampleMimeType
        if (mimeType == MimeTypes.APPLICATION_CEA608 ||
            mimeType == MimeTypes.APPLICATION_MP4CEA608 ||
            mimeType == MimeTypes.APPLICATION_CEA708
        ) {
            return SubtitleDecoderFactory.DEFAULT.createDecoder(format)
        }
        return OffsetSubtitleDecoder(parserFactory.create(format), delayUs)
    }
}
