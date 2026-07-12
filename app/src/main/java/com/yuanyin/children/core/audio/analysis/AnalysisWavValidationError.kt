package com.yuanyin.children.core.audio.analysis

import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException

internal enum class AnalysisWavValidationError {
    InvalidWav,
    UnsupportedFormat,
}

internal fun validateAnalysisWav(file: File): AnalysisWavValidationError? =
    try {
        val header = ByteArray(44)
        DataInputStream(FileInputStream(file)).use { it.readFully(header) }
        if (
            header.ascii(0, 4) != "RIFF" ||
            header.ascii(8, 8) != "WAVEfmt " ||
            header.intLe(16) != 16 ||
            header.ascii(36, 4) != "data"
        ) {
            AnalysisWavValidationError.InvalidWav
        } else if (
            header.shortLe(20) != 1 ||
            header.shortLe(22) != 1 ||
            header.intLe(24) != 16_000 ||
            header.intLe(28) != 32_000 ||
            header.shortLe(32) != 2 ||
            header.shortLe(34) != 16
        ) {
            AnalysisWavValidationError.UnsupportedFormat
        } else {
            val dataSize = header.intLe(40)
            if (dataSize <= 0 || dataSize % 2 != 0 || 44L + dataSize > file.length()) {
                AnalysisWavValidationError.InvalidWav
            } else {
                null
            }
        }
    } catch (_: IOException) {
        AnalysisWavValidationError.InvalidWav
    }

private fun ByteArray.ascii(
    offset: Int,
    count: Int,
): String = String(this, offset, count, Charsets.US_ASCII)

private fun ByteArray.shortLe(offset: Int): Int =
    (this[offset].toInt() and 0xFF) or ((this[offset + 1].toInt() and 0xFF) shl 8)

private fun ByteArray.intLe(offset: Int): Int = shortLe(offset) or (shortLe(offset + 2) shl 16)
