package com.yuanyin.children.training.data

import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage

// Match both identity and the old text so that a corrected server lesson takes precedence.
internal fun TrainingQuestionContent.correctLessonText(
    course: TrainingCourse,
    stage: TrainingStage,
    partId: Int,
): TrainingQuestionContent {
    fun matches(
        courseId: Int,
        stageId: Int,
        part: Int,
    ) = course.id == courseId && stage.id == stageId && partId == part

    return when {
        this is TrainingQuestionContent.Choice && matches(38, 2, 5) ->
            copy(options = options.map { if (it.label == "叶(yè))") it.copy(label = "叶(yè)") else it })
        this is TrainingQuestionContent.Guided &&
            matches(104, 20, 70) &&
            title == "yī" &&
            instruction.startsWith("米：") &&
            animationUrl.endsWith("/mi3.webm") ->
            copy(title = "mǐ")
        this is TrainingQuestionContent.Guided && matches(106, 24, 81) && instruction == "xià yǔ\n小 雨" ->
            copy(instruction = "xià yǔ\n下 雨")
        this is TrainingQuestionContent.Guided && matches(40, 7, 18) && instruction == "yoù zi\n柚 子" ->
            copy(instruction = "yòu zi\n柚 子")
        else -> this
    }
}

// Template 6 shares parts 83–86. Only course 1 currently supplies their media and instructions.
internal fun sharedBreathingLesson(
    course: TrainingCourse,
    stage: TrainingStage,
    page: Int,
    partId: Int,
): TrainingQuestionContent.Guided? {
    if (course.templateId != 6 || course.id !in 2..41 || stage.totalParts != 2) return null
    val expectedPart =
        when {
            stage.id == 25 && stage.template == StageTemplate.NewBreathOneTraining -> 82 + page
            stage.id == 26 && stage.template == StageTemplate.NewBreathTwoTraining -> 84 + page
            else -> return null
        }
    if (partId != expectedPart) return null
    val lesson = breathingLessons[partId] ?: return null
    val folder = "/lansys/local-media/course/elder/breathing/"
    val image = "$folder${lesson.image}.png".approvedInternalMediaUrlOrNull() ?: return null
    val animation = "$folder${lesson.video}_subtitle.mp4".approvedInternalMediaUrlOrNull() ?: return null
    return TrainingQuestionContent.Guided(
        title = "点击图片，根据视频指导开始动作",
        instruction = lesson.instruction,
        imageUrl = image,
        posterUrl = image,
        animationUrl = animation,
        exampleAudioUrl = "",
        successAudioUrl = "",
        failedAudioUrl = "",
    )
}

private data class BreathingLesson(
    val image: String,
    val video: String,
    val instruction: String,
)

private val breathingLessons =
    mapOf(
        83 to
            BreathingLesson(
                "smooth_breathing_one_hand",
                "smooth_breathing_one_hand",
                "全身放松，一手放腹。吸气时，自然地向外扩展腹部，手部随动。呼气时，自然地收缩腹部，手部随动。",
            ),
        84 to
            BreathingLesson(
                "smooth_breathing_two_hand",
                "smooth_breathing_two_hand",
                "全身放松，双手下垂。吸气时，自然地向外扩展腹部，胸部保持不动。呼气时，自然地收缩腹部。",
            ),
        85 to
            BreathingLesson(
                "deep_breathing_one",
                "deep_breathing_two_hand",
                "全身放松，双手下垂。吸气时，最大限度地向外扩展腹部，胸部保持不动。呼气时，最大限度地收缩腹部。",
            ),
        86 to
            BreathingLesson(
                "deep_breathing_two",
                "deep_breathing_one_hand",
                "全身放松，一手按腹。吸气时，最大限度地向外扩展腹部，手部下按。呼气时，最大限度地收缩腹部。",
            ),
    )
