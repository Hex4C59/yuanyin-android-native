package com.yuanyin.children.profile.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.yuanyin.children.core.storage.TemporaryFileCleanupResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

data class AvatarDraft(
    val absolutePath: String,
    val width: Int,
    val height: Int,
)

data class AvatarCrop(
    val centerX: Float,
    val centerY: Float,
    val visibleFraction: Float,
) {
    init {
        require(centerX in 0f..1f)
        require(centerY in 0f..1f)
        require(visibleFraction in 0.25f..1f)
    }
}

sealed interface AvatarImageResult<out T> {
    data class Success<T>(
        val value: T,
    ) : AvatarImageResult<T>

    data object InvalidImage : AvatarImageResult<Nothing>

    data object FileFailure : AvatarImageResult<Nothing>
}

interface AvatarImageProcessor {
    suspend fun prepare(uri: String): AvatarImageResult<AvatarDraft>

    suspend fun crop(
        draft: AvatarDraft,
        crop: AvatarCrop,
    ): AvatarImageResult<ByteArray>

    suspend fun delete(draft: AvatarDraft)

    suspend fun clearTemporary(): TemporaryFileCleanupResult
}

class AndroidAvatarImageProcessor(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
) : AvatarImageProcessor {
    private val resolver = context.contentResolver
    private val root = File(context.cacheDir, AVATAR_DRAFT_DIRECTORY)

    override suspend fun prepare(uri: String): AvatarImageResult<AvatarDraft> =
        withContext(dispatcher) {
            try {
                check(root.mkdirs() || root.isDirectory)
                cleanupExpired()
                val bitmap =
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri.toUri())) { decoder, info, _ ->
                        val width = info.size.width
                        val height = info.size.height
                        if (width <= 0 || height <= 0 || width > MAX_SOURCE_EDGE || height > MAX_SOURCE_EDGE) {
                            throw InvalidAvatarImageException()
                        }
                        if (width.toLong() * height > MAX_SOURCE_PIXELS) throw InvalidAvatarImageException()
                        val sample = ceil(maxOf(width, height).toDouble() / MAX_DRAFT_EDGE).toInt().coerceAtLeast(1)
                        decoder.setTargetSampleSize(sample)
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                val target = File(root, "${idFactory()}.jpg").canonicalFile
                try {
                    check(target.parentFile == root.canonicalFile)
                    target.outputStream().use { output ->
                        check(bitmap.compress(Bitmap.CompressFormat.JPEG, DRAFT_JPEG_QUALITY, output))
                    }
                    AvatarImageResult.Success(AvatarDraft(target.absolutePath, bitmap.width, bitmap.height))
                } catch (failure: Throwable) {
                    target.delete()
                    throw failure
                } finally {
                    bitmap.recycle()
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: InvalidAvatarImageException) {
                AvatarImageResult.InvalidImage
            } catch (_: Throwable) {
                AvatarImageResult.FileFailure
            }
        }

    override suspend fun crop(
        draft: AvatarDraft,
        crop: AvatarCrop,
    ): AvatarImageResult<ByteArray> =
        withContext(dispatcher) {
            try {
                val sourceFile = draft.ownedFile() ?: return@withContext AvatarImageResult.FileFailure
                val source =
                    BitmapFactory.decodeFile(sourceFile.absolutePath)
                        ?: return@withContext AvatarImageResult.InvalidImage
                if (source.width != draft.width || source.height != draft.height) {
                    source.recycle()
                    return@withContext AvatarImageResult.InvalidImage
                }
                try {
                    val minimumEdge = min(source.width, source.height)
                    val cropEdge = (minimumEdge * crop.visibleFraction).roundToInt().coerceIn(1, minimumEdge)
                    val left =
                        (source.width * crop.centerX - cropEdge / 2f).roundToInt().coerceIn(
                            0,
                            source.width - cropEdge,
                        )
                    val top =
                        (source.height * crop.centerY - cropEdge / 2f).roundToInt().coerceIn(
                            0,
                            source.height - cropEdge,
                        )
                    val cropped = Bitmap.createBitmap(source, left, top, cropEdge, cropEdge)
                    try {
                        val scaled = cropped.scale(OUTPUT_EDGE, OUTPUT_EDGE)
                        try {
                            val output = ByteArrayOutputStream()
                            check(scaled.compress(Bitmap.CompressFormat.JPEG, OUTPUT_JPEG_QUALITY, output))
                            AvatarImageResult.Success(output.toByteArray())
                        } finally {
                            if (scaled !== cropped) scaled.recycle()
                        }
                    } finally {
                        if (cropped !== source) cropped.recycle()
                    }
                } finally {
                    source.recycle()
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: IllegalArgumentException) {
                AvatarImageResult.InvalidImage
            } catch (_: Throwable) {
                AvatarImageResult.FileFailure
            }
        }

    override suspend fun delete(draft: AvatarDraft) {
        withContext(dispatcher) { draft.ownedFile()?.delete() }
    }

    override suspend fun clearTemporary(): TemporaryFileCleanupResult =
        withContext(dispatcher) {
            if (!root.exists()) return@withContext TemporaryFileCleanupResult(0, 0)
            val files = root.listFiles() ?: return@withContext TemporaryFileCleanupResult(0, 1)
            var deletedFiles = 0
            var failedFiles = 0
            files.forEach { file ->
                if (file.isFile && file.delete()) {
                    deletedFiles += 1
                } else {
                    failedFiles += 1
                }
            }
            TemporaryFileCleanupResult(deletedFiles, failedFiles)
        }

    private fun AvatarDraft.ownedFile(): File? {
        val file = runCatching { File(absolutePath).canonicalFile }.getOrNull() ?: return null
        return file.takeIf { it.parentFile == root.canonicalFile && it.isFile }
    }

    private fun cleanupExpired() {
        val threshold = System.currentTimeMillis() - DRAFT_MAX_AGE_MILLIS
        root
            .listFiles()
            .orEmpty()
            .filter { it.isFile && it.lastModified() < threshold }
            .forEach(File::delete)
    }

    private class InvalidAvatarImageException : RuntimeException()

    private companion object {
        const val AVATAR_DRAFT_DIRECTORY = "avatar-draft"
        const val MAX_SOURCE_EDGE = 8192
        const val MAX_SOURCE_PIXELS = 32_000_000L
        const val MAX_DRAFT_EDGE = 2048
        const val OUTPUT_EDGE = 512
        const val DRAFT_JPEG_QUALITY = 94
        const val OUTPUT_JPEG_QUALITY = 90
        const val DRAFT_MAX_AGE_MILLIS = 24 * 60 * 60 * 1000L
    }
}
