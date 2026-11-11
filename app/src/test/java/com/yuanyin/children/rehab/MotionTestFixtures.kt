package com.yuanyin.children.rehab

import com.yuanyin.children.rehab.model.TongueMotion
import com.yuanyin.children.rehab.model.TongueMotionResult
import com.yuanyin.children.rehab.model.TongueMotionSeries
import com.yuanyin.children.rehab.model.TonguePoint

fun motionFixture(
    jobId: String = "job-a",
    vowel: String = "a",
): TongueMotionResult {
    val frames = List(2) { frame -> List(9) { point -> TonguePoint(40.0 + point * 12, 90.0 + frame) } }
    val series = TongueMotionSeries(frames, 2000.0)
    return TongueMotionResult(
        jobId,
        vowel,
        TongueMotion(1, "psd-900-259a2b6e930c7948", "point-224", "root-to-tip", "inference", series, series),
    )
}
