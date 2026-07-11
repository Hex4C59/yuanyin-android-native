package com.yuanyin.children.news.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface NewsApi {
    @POST("news/getNews")
    suspend fun getNews(): NewsListResponse

    @FormUrlEncoded
    @POST("news/getNewsInfo")
    suspend fun getNewsDetail(
        @Field("newsID") newsId: Int,
    ): NewsDetailResponse
}

@Serializable
data class NewsListResponse(
    val result: String? = null,
    val news: List<NewsDto>? = null,
)

@Serializable
data class NewsDto(
    @SerialName("newsID") val id: Int? = null,
    val title: String? = null,
    val content: String? = null,
    val images: String? = null,
    val time: String? = null,
)

@Serializable
data class NewsDetailResponse(
    val result: String? = null,
    val title: String? = null,
    val content: String? = null,
    val images: String? = null,
    val time: String? = null,
)

@Serializable
internal data class NewsImagesDto(
    val pictures: List<NewsImageDto> = emptyList(),
)

@Serializable
internal data class NewsImageDto(
    @SerialName("picture_url") val url: String? = null,
    val title: String? = null,
)
