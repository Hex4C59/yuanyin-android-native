package com.yuanyin.children.history.model

data class LearningHistoryItem(
    val courseId: Int,
    val courseName: String,
    val templateId: Int,
    val dateTime: String,
    val learnedTimes: Int,
)

data class EvaluationHistoryItem(
    val id: String,
    val templateId: Int,
    val templateName: String,
    val dateTime: String,
    val score: Double,
)
