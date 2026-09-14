package com.yuanyin.children.core.audio.analysis

import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.storage.TemporaryFileCleanupResult

enum class PlpExtractionError {
    FileUnavailable,
    InvalidWav,
    UnsupportedFormat,
    TooShort,
    ProcessingFailure,
}

data class PlpFeatureFile(
    val id: String,
    val absolutePath: String,
    val frameCount: Int,
    val dimensionCount: Int = 14,
) {
    init {
        require(id.matches(Regex("^[A-Za-z0-9_-]{1,80}$")))
        require(absolutePath.startsWith('/') && ".." !in absolutePath.split('/'))
        require(frameCount > 0)
        require(dimensionCount == 14)
    }
}

sealed interface PlpExtractionResult {
    data class Success(
        val file: PlpFeatureFile,
    ) : PlpExtractionResult

    data class Failure(
        val error: PlpExtractionError,
    ) : PlpExtractionResult
}

interface PlpExtractor {
    suspend fun extract(wav: AudioFile): PlpExtractionResult

    suspend fun delete(file: PlpFeatureFile): Boolean

    suspend fun clearTemporary(): TemporaryFileCleanupResult
}
