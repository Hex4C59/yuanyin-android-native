package com.yuanyin.children.core.audio.analysis

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.UUID

internal data class ToneResources(
    val range: File,
    val model: File,
)

internal data class ToneWorkFiles(
    val feature: File,
    val scaled: File,
) {
    fun cleanup() {
        feature.delete()
        scaled.delete()
    }
}

internal interface ToneAnalysisFiles {
    suspend fun resources(): ToneResources?

    fun createWorkFiles(): ToneWorkFiles?
}

internal class AndroidToneAnalysisFiles(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
) : ToneAnalysisFiles {
    private val resourceRoot = File(context.noBackupFilesDir, "voice-analysis/v1")
    private val workRoot = File(context.cacheDir, "voice-analysis")

    override suspend fun resources(): ToneResources? =
        withContext(dispatcher) {
            try {
                check(resourceRoot.mkdirs() || resourceRoot.isDirectory)
                ToneResources(
                    range = extractVerified(RANGE_ASSET, RANGE_NAME, RANGE_SHA256),
                    model = extractVerified(MODEL_ASSET, MODEL_NAME, MODEL_SHA256),
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                null
            }
        }

    override fun createWorkFiles(): ToneWorkFiles? =
        runCatching {
            check(workRoot.mkdirs() || workRoot.isDirectory)
            val id = idFactory()
            ToneWorkFiles(
                feature = File(workRoot, "$id.feature").canonicalFile,
                scaled = File(workRoot, "$id.scaled").canonicalFile,
            )
        }.getOrNull()

    private fun extractVerified(
        assetPath: String,
        fileName: String,
        expectedHash: String,
    ): File {
        val target = File(resourceRoot, fileName)
        if (target.isFile && target.sha256() == expectedHash) return target

        val temporary = File(resourceRoot, "$fileName.tmp")
        temporary.delete()
        context.assets.open(assetPath).use { input -> temporary.outputStream().use(input::copyTo) }
        check(temporary.sha256() == expectedHash) { "Tone asset hash mismatch" }
        check(!target.exists() || target.delete())
        check(temporary.renameTo(target))
        return target
    }

    private fun File.sha256(): String =
        inputStream().use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }

    private companion object {
        const val RANGE_ASSET = "audio/tone/rang"
        const val MODEL_ASSET = "audio/tone/tone.scale.model"
        const val RANGE_NAME = "rang"
        const val MODEL_NAME = "tone.scale.model"
        const val RANGE_SHA256 = "d78ddc8927c5a8ba8472df900faf6dfb093e186da9f88a9950994fb62991fb1a"
        const val MODEL_SHA256 = "df67fbb323dfc8b87fc8fc066e05a94e270f4c498bf8935d9da8a6964bc0fbc9"
    }
}
