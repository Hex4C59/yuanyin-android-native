package com.yuanyin.children.core.audio

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

class AndroidAudioFileStore(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
) : AudioFileStore {
    private val root = File(context.cacheDir, AUDIO_DIRECTORY)

    override suspend fun createTemporary(
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFileResult =
        withContext(dispatcher) {
            runCatching {
                check(root.mkdirs() || root.isDirectory) { "Audio cache directory is unavailable" }
                val id = idFactory()
                val file = File(root, "${purpose.filePrefix}-$id.${container.extension}")
                check(file.createNewFile()) { "Audio file ID collision" }
                file.toAudioFile(id, purpose, container)
            }.fold(
                onSuccess = AudioFileResult::Success,
                onFailure = { AudioFileResult.Failure(AudioError.FileIo) },
            )
        }

    override suspend fun inspect(file: AudioFile): AudioFileInfoResult =
        withContext(dispatcher) {
            val localFile = file.resolveOwnedFile() ?: return@withContext AudioFileInfoResult.Failure(AudioError.FileIo)
            if (!localFile.isFile) return@withContext AudioFileInfoResult.Failure(AudioError.FileIo)
            AudioFileInfoResult.Success(
                AudioFileInfo(
                    file = file,
                    sizeBytes = localFile.length(),
                    createdAtEpochMillis = localFile.lastModified().coerceAtLeast(0),
                ),
            )
        }

    override suspend fun delete(file: AudioFile): AudioOperationResult =
        withContext(dispatcher) {
            val localFile =
                file.resolveOwnedFile() ?: return@withContext AudioOperationResult.Failure(AudioError.FileIo)
            if (!localFile.exists() || localFile.delete()) {
                AudioOperationResult.Accepted
            } else {
                AudioOperationResult.Failure(AudioError.FileIo)
            }
        }

    override suspend fun clearExpired(
        purpose: AudioFilePurpose,
        createdBeforeEpochMillis: Long,
    ): AudioCleanupResult =
        withContext(dispatcher) {
            require(createdBeforeEpochMillis in 0..clock())
            var deletedFiles = 0
            var reclaimedBytes = 0L
            var failedFiles = 0
            root
                .listFiles()
                .orEmpty()
                .filter {
                    it.isFile &&
                        it.name.startsWith("${purpose.filePrefix}-") &&
                        it.lastModified() < createdBeforeEpochMillis
                }.forEach { file ->
                    val size = file.length()
                    if (file.delete()) {
                        deletedFiles += 1
                        reclaimedBytes += size
                    } else {
                        failedFiles += 1
                    }
                }
            AudioCleanupResult(deletedFiles, reclaimedBytes, failedFiles)
        }

    override suspend fun clearTemporary(purposes: Set<AudioFilePurpose>): AudioCleanupResult =
        withContext(dispatcher) {
            if (!root.exists()) return@withContext AudioCleanupResult(0, 0, 0)
            val files = root.listFiles() ?: return@withContext AudioCleanupResult(0, 0, 1)
            val prefixes = purposes.map { purpose -> "${purpose.filePrefix}-" }
            var deletedFiles = 0
            var reclaimedBytes = 0L
            var failedFiles = 0
            files
                .filter { file -> prefixes.any(file.name::startsWith) }
                .forEach { file ->
                    val size = file.length()
                    if (file.isFile && file.delete()) {
                        deletedFiles += 1
                        reclaimedBytes += size
                    } else {
                        failedFiles += 1
                    }
                }
            AudioCleanupResult(deletedFiles, reclaimedBytes, failedFiles)
        }

    private fun File.toAudioFile(
        id: String,
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFile =
        AudioFile(
            id = id,
            absolutePath = canonicalPath.replace(File.separatorChar, '/'),
            purpose = purpose,
            container = container,
        )

    private fun AudioFile.resolveOwnedFile(): File? =
        try {
            File(absolutePath).canonicalFile.takeIf { candidate ->
                val canonicalRoot = root.canonicalFile
                candidate.parentFile == canonicalRoot && candidate.name.startsWith("${purpose.filePrefix}-")
            }
        } catch (_: IOException) {
            null
        }

    private val AudioFilePurpose.filePrefix: String
        get() = name.lowercase()

    private val AudioContainer.extension: String
        get() =
            when (this) {
                AudioContainer.RawPcm -> "pcm"
                AudioContainer.Wav -> "wav"
            }

    private companion object {
        const val AUDIO_DIRECTORY = "audio"
    }
}
