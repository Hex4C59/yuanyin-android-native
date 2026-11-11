package com.yuanyin.children.rehab.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TonguePoint(
    val x: Double,
    val y: Double,
)

@Serializable
data class TongueMotionSeries(
    val frames: List<List<TonguePoint>>,
    @SerialName("duration_ms") val durationMillis: Double,
) {
    fun isValid(): Boolean =
        durationMillis.isFinite() &&
            durationMillis in 1.0..60_000.0 &&
            frames.size in 1..4096 &&
            frames.all { frame ->
                frame.size == 9 && frame.all { it.x.isFinite() && it.y.isFinite() }
            }
}

@Serializable
data class TongueMotion(
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("template_version") val templateVersion: String,
    @SerialName("coordinate_space") val coordinateSpace: String,
    @SerialName("point_order") val pointOrder: String,
    @SerialName("data_source") val dataSource: String,
    val reference: TongueMotionSeries,
    val recording: TongueMotionSeries? = null,
) {
    fun isInferenceResult(): Boolean =
        schemaVersion == 1 &&
            templateVersion.startsWith("psd-900-") &&
            coordinateSpace == "point-224" &&
            pointOrder == "root-to-tip" &&
            dataSource == "inference" &&
            reference.isValid() &&
            recording?.isValid() == true
}

@Serializable
data class TongueMotionResult(
    @SerialName("job_id") val jobId: String,
    val vowel: String,
    val motion: TongueMotion,
)
