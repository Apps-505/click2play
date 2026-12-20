// Disposition binaire de l'en-tête RIFF/WAVE, documentée champ par champ.
@file:Suppress("MagicNumber")

package com.leclaude.click2play.media.trim

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * En-tête RIFF/WAVE de 44 octets pour du PCM 16 bits.
 */
object WavHeader {
    const val SIZE = 44
    private const val BITS_PER_SAMPLE = 16

    fun build(
        sampleRate: Int,
        channelCount: Int,
        dataSizeBytes: Long,
    ): ByteArray {
        val byteRate = sampleRate * channelCount * BITS_PER_SAMPLE / 8
        val blockAlign = channelCount * BITS_PER_SAMPLE / 8
        val dataSize = dataSizeBytes.coerceIn(0, UInt.MAX_VALUE.toLong() - 36).toInt()
        return ByteBuffer
            .allocate(SIZE)
            .order(ByteOrder.LITTLE_ENDIAN)
            .apply {
                put("RIFF".toByteArray(Charsets.US_ASCII))
                putInt(36 + dataSize)
                put("WAVE".toByteArray(Charsets.US_ASCII))
                put("fmt ".toByteArray(Charsets.US_ASCII))
                putInt(16) // taille du bloc fmt
                putShort(1) // PCM
                putShort(channelCount.toShort())
                putInt(sampleRate)
                putInt(byteRate)
                putShort(blockAlign.toShort())
                putShort(BITS_PER_SAMPLE.toShort())
                put("data".toByteArray(Charsets.US_ASCII))
                putInt(dataSize)
            }.array()
    }
}
