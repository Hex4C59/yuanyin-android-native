package com.yuanyin.children.core.storage

data class TemporaryFileCleanupResult(
    val deletedFiles: Int,
    val failedFiles: Int,
) {
    init {
        require(deletedFiles >= 0 && failedFiles >= 0)
    }

    val isSuccessful: Boolean get() = failedFiles == 0
}
