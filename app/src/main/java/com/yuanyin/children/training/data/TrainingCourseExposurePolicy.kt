package com.yuanyin.children.training.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.model.SpokenExercise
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
            9000 -> course.templateId == 9000
            else -> true
        }

    // The deployed API reuses ordinary template names for these single-part spoken exercises.
    fun spokenExercise(
        course: TrainingCourse,
        stageId: Int?,
    ): SpokenExercise? =
        when {
            course.id == 9000 && stageId == 9004 -> SpokenExercise.Strength
            course.id == 9000 && stageId == 9008 -> SpokenExercise.Sentence
            course.id == 9000 && stageId == 9009 -> SpokenExercise.Rotation
            course.id in 101..108 && course.templateId == 8 && stageId == 9909 -> SpokenExercise.Rotation
            else -> null
        }

    fun isStageRoutable(
        course: TrainingCourse,
        stageId: Int?,
        stageTemplate: StageTemplate,
        totalParts: Int?,
    ): Boolean {
        if (!isCourseRoutable(course)) return false
        if (course.id == NEW_BREATH_ONE_COURSE_ID) {
            return stageId == NEW_BREATH_ONE_STAGE_ID &&
                stageTemplate == StageTemplate.NewBreathOneTraining &&
                totalParts == NEW_BREATH_ONE_PART_COUNT
        }
        val carrier =
            when (spokenExercise(course, stageId)) {
                SpokenExercise.Strength -> StageTemplate.DurationTraining
                SpokenExercise.Sentence -> StageTemplate.WordLearning
                SpokenExercise.Rotation -> StageTemplate.SyllablePronunciation
                null -> return true
            }
        return totalParts == 1 && stageTemplate == carrier
    }

    fun isPartRoutable(
        course: TrainingCourse,
        stageId: Int,
        stageTemplate: StageTemplate,
        totalParts: Int,
        partId: Int,
    ): Boolean =
        isStageRoutable(course, stageId, stageTemplate, totalParts) &&
            (course.id != NEW_BREATH_ONE_COURSE_ID || partId == NEW_BREATH_ONE_PART_ID) &&
            (spokenExercise(course, stageId) == null || partId == stageId)
}
