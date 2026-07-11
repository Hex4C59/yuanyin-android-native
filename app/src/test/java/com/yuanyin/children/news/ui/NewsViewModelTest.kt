package com.yuanyin.children.news.ui

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.news.data.NewsDetailResult
import com.yuanyin.children.news.data.NewsListResult
import com.yuanyin.children.news.data.NewsRepository
import com.yuanyin.children.news.model.NewsDetail
import com.yuanyin.children.news.model.NewsSummary
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeNewsRepository
    private lateinit var viewModel: NewsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeNewsRepository()
        viewModel = NewsViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsOncePerUserAndAllowsManualRefresh() =
        runTest(dispatcher) {
            val news = listOf(NewsSummary(7, "资讯", "摘要", "2024", ""))
            repository.listResult = NewsListResult.Success(news)

            viewModel.loadNews("1001")
            viewModel.loadNews("1001")
            advanceUntilIdle()
            viewModel.loadNews("1001")
            advanceUntilIdle()

            assertEquals(NewsListUiState(hasLoaded = true, news = news), viewModel.listUiState.value)
            assertEquals(1, repository.listCallCount)

            viewModel.loadNews("1001", force = true)
            advanceUntilIdle()
            assertEquals(2, repository.listCallCount)
        }

    @Test
    fun mapsListAndDetailFailures() =
        runTest(dispatcher) {
            repository.listResult = NewsListResult.Failure(AppError.Offline)
            viewModel.loadNews("1001")
            advanceUntilIdle()
            assertEquals(NewsMessage.Offline, viewModel.listUiState.value.message)

            repository.detailResult = NewsDetailResult.NotFound
            viewModel.loadNewsDetail(7)
            advanceUntilIdle()
            assertEquals(NewsMessage.NotFound, viewModel.detailUiState.value.message)
        }

    @Test
    fun loadsAndDeduplicatesSelectedDetail() =
        runTest(dispatcher) {
            val news = NewsDetail(7, "资讯", "正文", "2024", emptyList())
            repository.detailResult = NewsDetailResult.Success(news)

            viewModel.loadNewsDetail(7)
            viewModel.loadNewsDetail(7)
            advanceUntilIdle()

            assertEquals(NewsDetailUiState(newsId = 7, news = news), viewModel.detailUiState.value)
            assertEquals(1, repository.detailCallCount)
        }

    @Test
    fun cancelsOldAccountListBeforeLoadingNewAccount() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            repository.listGate = gate

            viewModel.loadNews("old-user")
            runCurrent()
            viewModel.loadNews("new-user")
            runCurrent()
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(2, repository.listCallCount)
            assertEquals(true, viewModel.listUiState.value.hasLoaded)
        }
}

private class FakeNewsRepository : NewsRepository {
    var listResult: NewsListResult = NewsListResult.Empty
    var detailResult: NewsDetailResult = NewsDetailResult.NotFound
    var listGate: CompletableDeferred<Unit>? = null
    var listCallCount = 0
    var detailCallCount = 0

    override suspend fun getNews(): NewsListResult {
        listCallCount += 1
        listGate?.await()
        return listResult
    }

    override suspend fun getNewsDetail(newsId: Int): NewsDetailResult {
        detailCallCount += 1
        return detailResult
    }
}
