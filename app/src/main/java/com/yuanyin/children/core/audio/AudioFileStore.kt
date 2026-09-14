package com.yuanyin.children.core.audio

enum class AudioFilePurpose {
    Recording,
    PlaybackCache,
    AlgorithmIntermediate,
}

data class AudioFile(
    val id: String,
    val absolutePath: String,
    val purpose: AudioFilePurpose,
    val container: AudioContainer,
) {
    init {
        require(ID_PATTERN.matches(id)) { "Audio file ID is invalid" }
        require(absolutePath.startsWith('/') && ".." !in absolutePath.split('/')) {
            "Audio path must be absolute and normalized"
        }
    }

    private companion object {
        val ID_PATTERN = Regex("^[A-Za-z0-9_-]{1,80}$")
    }
}

data class AudioFileInfo(
    val file: AudioFile,
    val sizeBytes: Long,
    val createdAtEpochMillis: Long,
) {
    init {
        require(sizeBytes >= 0)
        require(createdAtEpochMillis >= 0)
    }
}

sealed interface AudioFileResult {
    data class Success(
        val file: AudioFile,
    ) : AudioFileResult

    data class Failure(
        val error: AudioError,
    ) : AudioFileResult
}

sealed interface AudioFileInfoResult {
    data class Success(
        val info: AudioFileInfo,
    ) : AudioFileInfoResult

    data class Failure(
        val error: AudioError,
    ) : AudioFileInfoResult
}

data class AudioCleanupResult(
    val deletedFiles: Int,
    val reclaimedBytes: Long,
    val failedFiles: Int,
) {
    init {
        require(deletedFiles >= 0 && reclaimedBytes >= 0 && failedFiles >= 0)
    }
}

interface AudioFileStore {
    suspend fun createTemporary(
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFileResult

    suspend fun inspect(file: AudioFile): AudioFileInfoResult

    suspend fun delete(file: AudioFile): AudioOperationResult

    suspend fun clearExpired(
        purpose: AudioFilePurpose,
        createdBeforeEpochMillis: Long,
    ): AudioCleanupResult

    suspend fun clearTemporary(purposes: Set<AudioFilePurpose>): AudioCleanupResult =
        purposes
            .map { purpose -> clearExpired(purpose, Long.MAX_VALUE) }
            .fold(AudioCleanupResult(0, 0, 0)) { total, result ->
                AudioCleanupResult(
                    deletedFiles = total.deletedFiles + result.deletedFiles,
                    reclaimedBytes = total.reclaimedBytes + result.reclaimedBytes,
                    failedFiles = total.failedFiles + result.failedFiles,
                )
            }
}
