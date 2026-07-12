package com.yuanyin.children.core.stage

enum class StageTemplateFamily {
    Training,
    Evaluation,
}

enum class StageTemplate(
    val backendName: String,
    val family: StageTemplateFamily,
) {
    AuditoryDiscrimination("Auditory_discrimination", StageTemplateFamily.Training),
    AuditoryIdentification("Auditory_identification", StageTemplateFamily.Training),
    BreathTraining("Breath_training", StageTemplateFamily.Training),
    DurationTraining("Duration_training", StageTemplateFamily.Training),
    NewBreathOneTraining("NewBreathOne_training", StageTemplateFamily.Training),
    NewBreathTwoTraining("NewBreathTwo_training", StageTemplateFamily.Training),
    PitchControl("Pitch_control", StageTemplateFamily.Training),
    PronounceTraining("Pronounce_training", StageTemplateFamily.Training),
    SyllablePronunciation("Syllable_pronunciation", StageTemplateFamily.Training),
    ToneTraining("Tone_training", StageTemplateFamily.Training),
    WordLearning("Word_learning", StageTemplateFamily.Training),
    ClearEvaluation("Clear_Eval", StageTemplateFamily.Evaluation),
    DurationEvaluation("Duration_Eval", StageTemplateFamily.Evaluation),
    CurrentEvaluationResult("Eval_Current_Result", StageTemplateFamily.Evaluation),
    FluencyEvaluation("Fluency_Eval", StageTemplateFamily.Evaluation),
    PitchEvaluation("Pitch_Eval", StageTemplateFamily.Evaluation),
    QualityEvaluationDown("Quality_Eval_down", StageTemplateFamily.Evaluation),
    QualityEvaluationUp("Quality_Eval_up", StageTemplateFamily.Evaluation),
    SoundEvaluation("Sound_Eval", StageTemplateFamily.Evaluation),
}

sealed interface StageTemplateResolution {
    data class Supported(
        val template: StageTemplate,
    ) : StageTemplateResolution

    data class Unsupported(
        val backendName: String?,
    ) : StageTemplateResolution
}

object StageTemplateRegistry {
    val templates: List<StageTemplate> = StageTemplate.entries

    private val byBackendName =
        StageTemplate.entries.associateBy(StageTemplate::backendName).also { indexed ->
            check(indexed.size == StageTemplate.entries.size) { "Duplicate stage backend name" }
        }

    fun resolve(backendName: String?): StageTemplateResolution =
        byBackendName[backendName]?.let(StageTemplateResolution::Supported)
            ?: StageTemplateResolution.Unsupported(backendName)
}
