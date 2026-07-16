package com.yuanyin.children.news.data

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.news.model.NewsDetail
import com.yuanyin.children.news.model.NewsImage
import com.yuanyin.children.news.model.NewsSummary
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class NewsRepositoryTest {
    @Test
    fun parsesCurrentBackendListAndOrderedImageJson() =
        runTest {
            val images =
                """{"pictures":[{"picture_url":"https://emotionannotation.siat.ac.cn/one.png","title":"图一"},{"picture_url":"https://emotionannotation.siat.ac.cn/two.png","title":"图二"}]}"""
            val api = FakeNewsApi()
            api.listResponse =
                NewsListResponse(
                    result = "success",
                    news = listOf(NewsDto(7, "资讯标题", "摘要", images, "2024-01-01")),
                )
            api.detailResponse =
                NewsDetailResponse(
                    result = "success",
                    title = "资讯标题",
                    content = "资讯正文",
                    images = images,
                    time = "2024-01-01",
                )
            val repository = DefaultNewsRepository(api)

            assertEquals(
                NewsListResult.Success(
                    listOf(
                        NewsSummary(
                            id = 7,
                            title = "资讯标题",
                            content = "摘要",
                            time = "2024-01-01",
                            imageUrl = "https://emotionannotation.siat.ac.cn/one.png",
                        ),
                    ),
                ),
                repository.getNews(),
            )
            assertEquals(
                NewsDetailResult.Success(
                    NewsDetail(
                        id = 7,
                        title = "资讯标题",
                        content = "资讯正文",
                        time = "2024-01-01",
                        images =
                            listOf(
                                NewsImage("https://emotionannotation.siat.ac.cn/one.png", "图一"),
                                NewsImage("https://emotionannotation.siat.ac.cn/two.png", "图二"),
                            ),
                    ),
                ),
                repository.getNewsDetail(7),
            )
            assertEquals(7, api.newsId)
        }

    @Test
    fun acceptsNoImagesButRejectsMalformedOrPublicImageData() =
        runTest {
            val api = FakeNewsApi()
            val repository = DefaultNewsRepository(api)

            api.listResponse =
                NewsListResponse(
                    result = "success",
                    news = listOf(NewsDto(7, "无图资讯", "", "", "")),
                )
            assertEquals(
                NewsListResult.Success(listOf(NewsSummary(7, "无图资讯", "", "", ""))),
                repository.getNews(),
            )

            api.listResponse =
                NewsListResponse(
                    result = "success",
                    news = listOf(NewsDto(7, "资讯", "", "not-json", "")),
                )
            assertEquals(NewsListResult.InvalidResponse, repository.getNews())

            api.detailResponse =
                NewsDetailResponse(
                    result = "success",
                    title = "资讯",
                    images =
                        """{"pictures":[{"picture_url":"https://public.example/news.png"}]}""",
                )
            assertEquals(NewsDetailResult.InvalidResponse, repository.getNewsDetail(7))
            assertEquals(NewsDetailResult.InvalidResponse, repository.getNewsDetail(-1))
        }

    @Test
    fun mapsEmptyListAndMissingDetail() =
        runTest {
            val api = FakeNewsApi()
            api.listResponse = NewsListResponse(result = "success", news = emptyList())
            api.detailFailure = httpException(404)
            val repository = DefaultNewsRepository(api)

            assertEquals(NewsListResult.Empty, repository.getNews())
            assertEquals(NewsDetailResult.NotFound, repository.getNewsDetail(7))
        }

    @Test
    fun acceptsTheRealBackendZeroNewsId() =
        runTest {
            val api = FakeNewsApi()
            api.listResponse =
                NewsListResponse(
                    result = "success",
                    news = listOf(NewsDto(0, "真实资讯", "摘要", "", "2024")),
                )
            val repository = DefaultNewsRepository(api)

            assertEquals(
                NewsListResult.Success(listOf(NewsSummary(0, "真实资讯", "摘要", "2024", ""))),
                repository.getNews(),
            )
        }

    @Test
    fun exposesTimeoutWithoutRetrying() =
        runTest {
            val api = FakeNewsApi()
            api.waitForever = true
            val repository = DefaultNewsRepository(api, timeoutMillis = 10)

            assertEquals(NewsListResult.Failure(AppError.Timeout), repository.getNews())
            assertEquals(1, api.listCallCount)
        }
}

private class FakeNewsApi : NewsApi {
    var listResponse = NewsListResponse()
    var detailResponse = NewsDetailResponse()
    var detailFailure: Throwable? = null
    var waitForever = false
    var listCallCount = 0
    var newsId: Int? = null

    override suspend fun getNews(): NewsListResponse {
        listCallCount += 1
        if (waitForever) awaitCancellation()
        return listResponse
    }

    override suspend fun getNewsDetail(newsId: Int): NewsDetailResponse {
        this.newsId = newsId
        detailFailure?.let { throw it }
        return detailResponse
    }
}

private fun httpException(statusCode: Int): HttpException =
    HttpException(Response.error<Unit>(statusCode, "error".toResponseBody()))
