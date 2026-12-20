package com.leclaude.click2play.media.trim

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class TrimOutputTest {

    @Test
    fun `codecs that Android can rewrite keep their format`() {
        assertThat(TrimOutput.forCodec("audio/mp4a-latm")).isEqualTo(TrimOutput.COPY_MP4)
        assertThat(TrimOutput.forCodec("audio/opus")).isEqualTo(TrimOutput.COPY_OGG)
        assertThat(TrimOutput.forCodec("audio/vorbis")).isEqualTo(TrimOutput.COPY_WEBM)
        assertThat(TrimOutput.forCodec("audio/raw")).isEqualTo(TrimOutput.WAV)
    }

    @Test
    fun `other codecs are converted to m4a`() {
        assertThat(TrimOutput.forCodec("audio/mpeg")).isEqualTo(TrimOutput.TRANSCODE_M4A)
        assertThat(TrimOutput.forCodec("audio/flac")).isEqualTo(TrimOutput.TRANSCODE_M4A)
        assertThat(TrimOutput.forCodec(null)).isEqualTo(TrimOutput.TRANSCODE_M4A)
        assertThat(TrimOutput.TRANSCODE_M4A.extension).isEqualTo("m4a")
    }
}

class WavHeaderTest {

    @Test
    fun `header describes 16-bit PCM`() {
        val header = WavHeader.build(sampleRate = 44_100, channelCount = 2, dataSizeBytes = 1_000)
        val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)

        assertThat(header.size).isEqualTo(44)
        assertThat(String(header, 0, 4, Charsets.US_ASCII)).isEqualTo("RIFF")
        assertThat(buf.getInt(4)).isEqualTo(1_036)
        assertThat(String(header, 8, 4, Charsets.US_ASCII)).isEqualTo("WAVE")
        assertThat(buf.getShort(20)).isEqualTo(1.toShort()) // PCM
        assertThat(buf.getShort(22)).isEqualTo(2.toShort()) // canaux
        assertThat(buf.getInt(24)).isEqualTo(44_100)
        assertThat(buf.getInt(28)).isEqualTo(176_400) // octets par seconde
        assertThat(buf.getShort(32)).isEqualTo(4.toShort()) // octets par trame
        assertThat(buf.getShort(34)).isEqualTo(16.toShort())
        assertThat(String(header, 36, 4, Charsets.US_ASCII)).isEqualTo("data")
        assertThat(buf.getInt(40)).isEqualTo(1_000)
    }
}
