package com.laconical.player.core.data

import android.media.AudioFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioMetadataExtractorTest {

    @Test
    fun `flac decoded by the extractor keeps its container codec`() {
        assertEquals("FLAC", codecLabel(trackMime = "audio/raw", containerMime = "audio/flac"))
    }

    @Test
    fun `wav is labelled as pcm`() {
        assertEquals("PCM", codecLabel(trackMime = "audio/raw", containerMime = "audio/x-wav"))
        assertEquals("PCM", codecLabel(trackMime = "audio/raw", containerMime = null))
    }

    @Test
    fun `lossy codecs get their common names`() {
        assertEquals("MP3", codecLabel(trackMime = "audio/mpeg", containerMime = "audio/mpeg"))
        assertEquals("AAC", codecLabel(trackMime = "audio/mp4a-latm", containerMime = "audio/mp4"))
        assertEquals("OPUS", codecLabel(trackMime = "audio/opus", containerMime = "audio/ogg"))
    }

    @Test
    fun `pcm encodings map to bits and unknown ones stay unknown`() {
        assertEquals(16, pcmEncodingBits(AudioFormat.ENCODING_PCM_16BIT))
        assertEquals(24, pcmEncodingBits(AudioFormat.ENCODING_PCM_24BIT_PACKED))
        assertEquals(32, pcmEncodingBits(AudioFormat.ENCODING_PCM_32BIT))
        assertEquals(32, pcmEncodingBits(AudioFormat.ENCODING_PCM_FLOAT))
        assertNull(pcmEncodingBits(AudioFormat.ENCODING_INVALID))
    }

    @Test
    fun `only pcm containers expose a source bit depth`() {
        assertTrue(isPcmContainer("audio/x-wav"))
        assertFalse(isPcmContainer("audio/flac"))
        assertFalse(isPcmContainer("audio/mpeg"))
        assertFalse(isPcmContainer(null))
    }
}
