package com.idlix.mobile.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalSubtitleImporterTest {

    @Test
    fun `only srt and vtt extensions are supported`() {
        assertTrue(ExternalSubtitleImporter.isSupportedExtension("film.srt"))
        assertTrue(ExternalSubtitleImporter.isSupportedExtension("film.vtt"))
        assertTrue(ExternalSubtitleImporter.isSupportedExtension("FILM.SRT"))
        assertTrue(ExternalSubtitleImporter.isSupportedExtension("film.SubRip.VTT"))
        assertFalse(ExternalSubtitleImporter.isSupportedExtension("film.txt"))
        assertFalse(ExternalSubtitleImporter.isSupportedExtension("film.ass"))
        assertFalse(ExternalSubtitleImporter.isSupportedExtension("film.srt.exe"))
        assertFalse(ExternalSubtitleImporter.isSupportedExtension("film"))
        assertFalse(ExternalSubtitleImporter.isSupportedExtension(""))
    }

    @Test
    fun `file names are sanitized for disk use`() {
        assertEquals("film_2024.srt", ExternalSubtitleImporter.sanitizeFileName("film 2024.srt"))
        assertEquals("a_b_c", ExternalSubtitleImporter.sanitizeFileName("a/b\\c"))
        assertEquals("subtitle", ExternalSubtitleImporter.sanitizeFileName("..."))
        assertEquals("subtitle", ExternalSubtitleImporter.sanitizeFileName(""))
        assertTrue(ExternalSubtitleImporter.sanitizeFileName("x".repeat(200)).length <= 64)
    }

    @Test
    fun `language is guessed from the file name`() {
        assertEquals("id", ExternalSubtitleImporter.guessLanguage("film-ind.srt"))
        assertEquals("id", ExternalSubtitleImporter.guessLanguage("Film.Indonesian.vtt"))
        assertEquals("en", ExternalSubtitleImporter.guessLanguage("film-eng.srt"))
        assertEquals("en", ExternalSubtitleImporter.guessLanguage("Film.English.vtt"))
        assertEquals("und", ExternalSubtitleImporter.guessLanguage("film.srt"))
    }

    @Test
    fun `binary content is rejected by the text sniff`() {
        val text = "1\n00:00:01,000 --> 00:00:04,000\nHello\n".toByteArray()
        assertTrue(ExternalSubtitleImporter.looksLikeText(text, text.size))

        val binary = byteArrayOf(0x1, 0x2, 0x0, 0x3, 0x4)
        assertFalse(ExternalSubtitleImporter.looksLikeText(binary, binary.size))

        assertTrue(ExternalSubtitleImporter.looksLikeText(ByteArray(0), 0))
    }

    @Test
    fun `size cap is five megabytes`() {
        assertEquals(5L * 1024L * 1024L, ExternalSubtitleImporter.MAX_SIZE_BYTES)
    }
}
