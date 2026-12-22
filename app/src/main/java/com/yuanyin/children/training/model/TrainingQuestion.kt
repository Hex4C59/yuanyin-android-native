package com.yuanyin.children.training.model

import com.yuanyin.children.core.stage.StageTemplate

data class TrainingQuestion(
    val partId: Int,
    val page: Int,
    val totalPages: Int,
    val template: StageTemplate,
    val content: TrainingQuestionContent,
) {
    init {
        require(partId > 0 && page in 1..totalPages)
    }
}

enum class SpokenExercise {
    Strength,
    Sentence,
    Rotation,
}

sealed interface TrainingQuestionContent {
    data class Spoken(
        val exercise: SpokenExercise,
        val phrase: String,
        val instruction: String,
    ) : TrainingQuestionContent {
        init {
            require(phrase.isNotBlank() && instruction.isNotBlank())
        }
    }

    data class Choice(
        val promptAudioUrl: String,
        val options: List<TrainingChoiceOption>,
        val feedback: TrainingChoiceFeedback? = null,
    ) : TrainingQuestionContent {
        init {
            require(options.size >= 2)
        }
    }

    data class Guided(
        val title: String,
        val instruction: String,
        val imageUrl: String,
        val posterUrl: String,
        val animationUrl: String,
        val exampleAudioUrl: String,
        val successAudioUrl: String,
        val failedAudioUrl: String,
        val guideAudioUrl: String = "",
    ) : TrainingQuestionContent {
        init {
            require(title.isNotBlank() || instruction.isNotBlank())
            require(imageUrl.isNotBlank() || posterUrl.isNotBlank() || animationUrl.isNotBlank())
        }
    }
}

data class TrainingChoiceOption(
    val id: Int,
    val label: String,
    val imageUrl: String,
    val audioUrl: String,
    val isCorrect: Boolean?,
) {
    init {
        require(id >= 0 && label.isNotBlank() && imageUrl.isNotBlank())
    }
}

data class TrainingChoiceFeedback(
    val success: TrainingFeedbackMedia,
    val failed: TrainingFeedbackMedia,
)

data class TrainingFeedbackMedia(
    val audioUrl: String,
    val imageUrl: String,
    val posterUrl: String,
)
