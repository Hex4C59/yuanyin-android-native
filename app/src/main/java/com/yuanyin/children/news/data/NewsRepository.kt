package com.yuanyin.children.news.data

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import com.yuanyin.children.core.network.networkCall
import com.yuanyin.children.news.model.NewsDetail
import com.yuanyin.children.news.model.NewsImage
import com.yuanyin.children.news.model.NewsSummary
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

interface NewsRepository {
    suspend fun getNews(): NewsListResult

    suspend fun getNewsDetail(newsId: Int): NewsDetailResult
}

sealed interface NewsListResult {
    data class Success(
        val news: List<NewsSummary>,
    ) : NewsListResult

    data object Empty : NewsListResult

    data object InvalidResponse : NewsListResult

    data class Failure(
        val error: AppError,
    ) : NewsListResult
}

sealed interface NewsDetailResult {
    data class Success(
        val news: NewsDetail,
    ) : NewsDetailResult

    data object NotFound : NewsDetailResult

    data object InvalidResponse : NewsDetailResult

    data class Failure(
        val error: AppError,
    ) : NewsDetailResult
}

class DefaultNewsRepository(
    private val newsApi: NewsApi,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
) : NewsRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun getNews(): NewsListResult {
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { newsApi.getNews() }
            } ?: return NewsListResult.Failure(AppError.Timeout)

        return when (result) {
            is NetworkResult.Failure -> NewsListResult.Failure(result.error)
            is NetworkResult.Success -> result.value.toNewsListResult()
        }
    }

    override suspend fun getNewsDetail(newsId: Int): NewsDetailResult {
        if (newsId < 0) return NewsDetailResult.InvalidResponse
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { newsApi.getNewsDetail(newsId) }
            } ?: return NewsDetailResult.Failure(AppError.Timeout)

        return when (result) {
            is NetworkResult.Failure -> {
                if (result.error == AppError.Http(404)) {
                    NewsDetailResult.NotFound
                } else {
                    NewsDetailResult.Failure(result.error)
                }
            }
            is NetworkResult.Success -> result.value.toNewsDetailResult(newsId)
        }
    }

    private fun NewsListResponse.toNewsListResult(): NewsListResult {
        if (result != "success" || news == null) return NewsListResult.InvalidResponse
        if (news.isEmpty()) return NewsListResult.Empty
        val mappedNews = news.map { it.toNewsSummary() ?: return NewsListResult.InvalidResponse }
        if (mappedNews.distinctBy(NewsSummary::id).size != mappedNews.size) {
            return NewsListResult.InvalidResponse
        }
        return NewsListResult.Success(mappedNews)
    }

    private fun NewsDto.toNewsSummary(): NewsSummary? {
        val newsId = id ?: return null
        val newsTitle = title?.takeIf(String::isNotBlank) ?: return null
        if (newsId < 0) return null
        val parsedImages = parseImages(images) ?: return null
        return NewsSummary(
            id = newsId,
            title = newsTitle,
            content = content.orEmpty(),
            time = time.orEmpty(),
            imageUrl = parsedImages.firstOrNull()?.url.orEmpty(),
        )
    }

    private fun NewsDetailResponse.toNewsDetailResult(newsId: Int): NewsDetailResult {
        if (result != "success") return NewsDetailResult.InvalidResponse
        val newsTitle = title?.takeIf(String::isNotBlank) ?: return NewsDetailResult.InvalidResponse
        val parsedImages = parseImages(images) ?: return NewsDetailResult.InvalidResponse
        return NewsDetailResult.Success(
            NewsDetail(
                id = newsId,
                title = newsTitle,
                content = content.orEmpty(),
                time = time.orEmpty(),
                images = parsedImages,
            ),
        )
    }

    private fun parseImages(value: String?): List<NewsImage>? {
        if (value.isNullOrBlank()) return emptyList()
        val envelope =
            try {
                json.decodeFromString<NewsImagesDto>(value)
            } catch (_: SerializationException) {
                return null
            }
        return envelope.pictures.map { image ->
            val url = image.url.orEmpty().approvedInternalMediaUrlOrNull() ?: return null
            if (url.isBlank()) return null
            NewsImage(url = url, title = image.title.orEmpty())
        }
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 5_000L
    }
}
