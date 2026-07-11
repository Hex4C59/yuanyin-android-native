package com.yuanyin.children.news.model

data class NewsSummary(
    val id: Int,
    val title: String,
    val content: String,
    val time: String,
    val imageUrl: String,
)

data class NewsDetail(
    val id: Int,
    val title: String,
    val content: String,
    val time: String,
    val images: List<NewsImage>,
)

data class NewsImage(
    val url: String,
    val title: String,
)
