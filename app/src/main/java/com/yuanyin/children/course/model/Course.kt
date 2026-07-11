package com.yuanyin.children.course.model

data class CourseSummary(
    val id: Int,
    val title: String,
    val imageUrl: String,
    val price: Double,
    val stageCount: Int,
)

data class CourseDetail(
    val id: Int,
    val title: String,
    val imageUrl: String,
    val description: String,
    val content: String,
    val price: Double,
    val createdAt: String,
)
