package com.yuanyin.children.core.audio.analysis

import org.junit.Assert.assertEquals
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

internal data class PlpComparisonMetrics(
    val rmse: Double,
    val maximum: Double,
    val perDimension: List<Double>,
)

internal fun decodeCompressedHtk(bytes: ByteArray): List<FloatArray> {
    val input = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
    val frames = input.int - 4
    assertEquals(100_000, input.int)
    val sampleSize = input.short.toInt() and 0xFFFF
    assertEquals(0x344B, input.short.toInt() and 0xFFFF)
    val dimensions = sampleSize / 2
    val scale = FloatArray(dimensions) { input.float }
    val bias = FloatArray(dimensions) { input.float }
    return List(frames) {
        FloatArray(dimensions) { dimension ->
            (input.short + bias[dimension]) / scale[dimension]
        }
    }
}

internal fun comparePlp(
    expected: List<FloatArray>,
    actual: List<FloatArray>,
): PlpComparisonMetrics {
    assertEquals(expected.size, actual.size)
    val squared = DoubleArray(expected.first().size)
    var maximum = 0.0
    expected.indices.forEach { frame ->
        expected[frame].indices.forEach { dimension ->
            val difference = (expected[frame][dimension] - actual[frame][dimension]).toDouble()
            squared[dimension] += difference * difference
            maximum = maxOf(maximum, kotlin.math.abs(difference))
        }
    }
    val perDimension = squared.map { sqrt(it / expected.size) }
    return PlpComparisonMetrics(
        rmse = sqrt(squared.sum() / (expected.size * expected.first().size)),
        maximum = maximum,
        perDimension = perDimension,
    )
}
