package com.yuanyin.children.core.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel

abstract class SessionScopedViewModel : ViewModel() {
    internal fun cancelSessionWork(): Job = viewModelScope.coroutineContext[Job]!!.also { viewModelScope.cancel() }
}
