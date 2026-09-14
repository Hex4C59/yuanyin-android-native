package com.yuanyin.children.news.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.session.SessionScopedViewModel
import com.yuanyin.children.news.data.NewsDetailResult
import com.yuanyin.children.news.data.NewsListResult
import com.yuanyin.children.news.data.NewsRepository
import com.yuanyin.children.news.model.NewsDetail
import com.yuanyin.children.news.model.NewsSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NewsListUiState(
    val hasLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val news: List<NewsSummary> = emptyList(),
    val message: NewsMessage? = null,
)

data class NewsDetailUiState(
    val newsId: Int? = null,
    val isLoading: Boolean = false,
    val news: NewsDetail? = null,
    val message: NewsMessage? = null,
)

enum class NewsMessage {
    NotFound,
    Offline,
    Timeout,
    InvalidResponse,
    Unexpected,
}

class NewsViewModel(
    private val newsRepository: NewsRepository,
) : SessionScopedViewModel() {
    private val mutableListUiState = MutableStateFlow(NewsListUiState())
    private val mutableDetailUiState = MutableStateFlow(NewsDetailUiState())
    private var loadedUserId: String? = null
    private var activeUserId: String? = null
    private var listJob: Job? = null
    private var detailJob: Job? = null

    val listUiState: StateFlow<NewsListUiState> = mutableListUiState.asStateFlow()
    val detailUiState: StateFlow<NewsDetailUiState> = mutableDetailUiState.asStateFlow()

    fun loadNews(
        userId: String,
        force: Boolean = false,
    ) {
        if (!force && (loadedUserId == userId || activeUserId == userId)) return
        listJob?.cancel()
        activeUserId = userId
        mutableListUiState.value =
            NewsListUiState(
                hasLoaded = loadedUserId == userId,
                isLoading = true,
                news = if (loadedUserId == userId) mutableListUiState.value.news else emptyList(),
            )
        listJob =
            viewModelScope.launch {
                mutableListUiState.value =
                    when (val result = newsRepository.getNews()) {
                        is NewsListResult.Success -> NewsListUiState(hasLoaded = true, news = result.news)
                        NewsListResult.Empty -> NewsListUiState(hasLoaded = true)
                        NewsListResult.InvalidResponse ->
                            NewsListUiState(hasLoaded = true, message = NewsMessage.InvalidResponse)
                        is NewsListResult.Failure ->
                            NewsListUiState(hasLoaded = true, message = result.error.toNewsMessage())
                    }
                loadedUserId = userId
                activeUserId = null
            }
    }

    fun loadNewsDetail(
        newsId: Int,
        force: Boolean = false,
    ) {
        val state = mutableDetailUiState.value
        if (!force && state.newsId == newsId && (state.news != null || state.isLoading)) return
        detailJob?.cancel()
        mutableDetailUiState.value = NewsDetailUiState(newsId = newsId, isLoading = true)
        detailJob =
            viewModelScope.launch {
                mutableDetailUiState.value =
                    when (val result = newsRepository.getNewsDetail(newsId)) {
                        is NewsDetailResult.Success ->
                            NewsDetailUiState(newsId = newsId, news = result.news)
                        NewsDetailResult.NotFound ->
                            NewsDetailUiState(newsId = newsId, message = NewsMessage.NotFound)
                        NewsDetailResult.InvalidResponse ->
                            NewsDetailUiState(newsId = newsId, message = NewsMessage.InvalidResponse)
                        is NewsDetailResult.Failure ->
                            NewsDetailUiState(newsId = newsId, message = result.error.toNewsMessage())
                    }
            }
    }

    companion object {
        fun factory(newsRepository: NewsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = NewsViewModel(newsRepository) as T
            }
    }
}

private fun AppError.toNewsMessage(): NewsMessage =
    when (this) {
        AppError.Offline -> NewsMessage.Offline
        AppError.Timeout -> NewsMessage.Timeout
        AppError.InvalidResponse -> NewsMessage.InvalidResponse
        is AppError.Http,
        AppError.Unexpected,
        -> NewsMessage.Unexpected
    }
