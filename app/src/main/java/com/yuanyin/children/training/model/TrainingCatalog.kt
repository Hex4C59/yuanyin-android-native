package com.yuanyin.children.training.model

import com.yuanyin.children.core.stage.StageTemplate

data class TrainingCourse(
    val id: Int,
    val templateId: Int,
    val title: String,
    val imageUrl: String,
    val learnedStageCount: Int,
    val totalStageCount: Int,
) {
    init {
        require(id > 0 && templateId > 0)
        require(title.isNotBlank() && imageUrl.isNotBlank())
        require(learnedStageCount in 0..totalStageCount)
    }
}

data class TrainingStage(
    val id: Int,
    val title: String,
    val learnedTimes: Int,
    val isUnlocked: Boolean,
    val totalParts: Int,
    val template: StageTemplate,
    val lastCompletedAt: String,
) {
    init {
        require(id > 0 && title.isNotBlank())
        require(learnedTimes >= 0 && totalParts >= 0)
    }
}

data class TrainingStageCatalog(
    val turn: String,
    val stages: List<TrainingStage>,
) {
    init {
        require(turn.isNotBlank())
    }
}
