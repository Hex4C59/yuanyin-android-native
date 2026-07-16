package com.yuanyin.children.evaluation.model

import com.yuanyin.children.core.stage.StageTemplate

data class EvaluationTemplate(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val isCompleted: Boolean,
    val isCollection: Boolean = false,
) {
    init {
        require(id > 0)
        require(name.isNotBlank())
        require(imageUrl.isNotBlank())
    }
}

data class EvaluationStage(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val totalParts: Int,
    val template: StageTemplate,
    val evaluationCount: Int,
    val lastEvaluatedAt: String,
) {
    init {
        require(id > 0)
        require(name.isNotBlank())
        require(imageUrl.isNotBlank())
        require(totalParts >= 0)
        require(evaluationCount >= 0)
    }
}

data class EvaluationStageCatalog(
    val templateId: Int,
    val turn: String,
    val stages: List<EvaluationStage>,
) {
    init {
        require(templateId > 0)
        require(turn.isNotBlank())
    }
}

data class EvaluationPromptOption(
    val label: String,
    val imageUrl: String,
)

data class EvaluationExercise(
    val templateId: Int,
    val turn: String,
    val stage: EvaluationStage,
    val partId: Int,
    val instruction: String,
    val promptText: String = "",
    val posterUrl: String = "",
    val animationUrl: String = "",
    val sampleAudioUrl: String = "",
    val options: List<EvaluationPromptOption> = emptyList(),
) {
    init {
        require(templateId > 0 && turn.isNotBlank() && partId > 0)
        require(instruction.isNotBlank())
    }
}

data class CognitiveGroup(
    val id: Int,
    val name: String,
    val estimatedMinutes: Int,
    val questionCount: Int,
    val description: String,
) {
    init {
        require(id > 0)
        require(name.isNotBlank())
        require(estimatedMinutes >= 0)
        require(questionCount > 0)
    }
}

data class CognitiveQuestion(
    val id: Int,
    val groupId: Int,
    val title: String,
    val type: String,
    val contentText: String = "",
    val imageUrl: String = "",
    val questionAudioUrl: String = "",
    val titleAudioUrl: String = "",
    val goal: String = "",
    val description: String = "",
    val questionRemark: String = "",
    val titleRemark: String = "",
    val answerSeconds: Int? = null,
    val showSeconds: Int? = null,
    val weight: Int? = null,
) {
    init {
        require(id > 0 && groupId > 0)
        require(title.isNotBlank() && type.isNotBlank())
        require(contentText.isNotBlank() || imageUrl.isNotBlank() || questionAudioUrl.isNotBlank())
        require(answerSeconds == null || answerSeconds >= 0)
        require(showSeconds == null || showSeconds >= 0)
        require(weight == null || weight >= 0)
    }
}

data class CognitiveQuestionSet(
    val groupId: Int,
    val groupName: String,
    val estimatedMinutes: Int,
    val questions: List<CognitiveQuestion>,
) {
    init {
        require(groupId > 0)
        require(groupName.isNotBlank())
        require(estimatedMinutes >= 0)
        require(questions.isNotEmpty())
        require(questions.all { it.groupId == groupId })
    }
}
