package com.yuanyin.children.training.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.model.TrainingCourse

internal enum class TrainingCourseExposure {
    Visible,
    Hidden,
    Invalid,
}

/** Keeps deployed legacy aggregate courses closed until each mapping is explicitly approved. */
internal object TrainingCourseExposurePolicy {
    private const val NEW_BREATH_ONE_COURSE_ID = 9001
    private const val NEW_BREATH_ONE_TEMPLATE_ID = 9001
    private const val NEW_BREATH_ONE_STAGE_ID = 9001
    private const val NEW_BREATH_ONE_PART_ID = 9001
    private const val NEW_BREATH_ONE_PART_COUNT = 1
    private val hiddenLegacyCourseIds = 9002..9009

    fun classify(
        userMode: UserMode,
        courseId: Int?,
        templateId: Int?,
    ): TrainingCourseExposure =
        when {
            courseId == null -> TrainingCourseExposure.Invalid
            courseId in hiddenLegacyCourseIds -> TrainingCourseExposure.Hidden
            courseId == NEW_BREATH_ONE_COURSE_ID && templateId != NEW_BREATH_ONE_TEMPLATE_ID ->
                TrainingCourseExposure.Invalid
            courseId == NEW_BREATH_ONE_COURSE_ID && userMode != UserMode.Elder ->
                TrainingCourseExposure.Hidden
            else -> TrainingCourseExposure.Visible
        }

    fun isCourseRoutable(course: TrainingCourse): Boolean =
        when (course.id) {
            in hiddenLegacyCourseIds -> false
            NEW_BREATH_ONE_COURSE_ID -> course.templateId == NEW_BREATH_ONE_TEMPLATE_ID
            else -> true
        }

    fun isStageRoutable(
        course: TrainingCourse,
        stageId: Int?,
        stageTemplate: StageTemplate,
        totalParts: Int?,
    ): Boolean =
        isCourseRoutable(course) &&
            (
                course.id != NEW_BREATH_ONE_COURSE_ID ||
                    (
                        stageId == NEW_BREATH_ONE_STAGE_ID &&
                            stageTemplate == StageTemplate.NewBreathOneTraining &&
                            totalParts == NEW_BREATH_ONE_PART_COUNT
                    )
            )

    fun isPartRoutable(
        course: TrainingCourse,
        stageId: Int,
        stageTemplate: StageTemplate,
        totalParts: Int,
        partId: Int,
    ): Boolean =
        isStageRoutable(course, stageId, stageTemplate, totalParts) &&
            (course.id != NEW_BREATH_ONE_COURSE_ID || partId == NEW_BREATH_ONE_PART_ID)
}
