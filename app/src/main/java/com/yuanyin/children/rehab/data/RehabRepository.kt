package com.yuanyin.children.rehab.data

import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import com.yuanyin.children.core.network.networkCall
import com.yuanyin.children.rehab.model.RehabVowel
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URI

interface RehabRepository {
    suspend fun upload(
        vowel: RehabVowel,
        wavFile: AudioFile,
    ): RehabUploadResult
}

sealed interface RehabUploadResult {
    data class Success(
        val videoUrl: String,
    ) : RehabUploadResult

    data class Rejected(
        val errorCode: String?,
        val message: String?,
        val httpStatus: Int,
    ) : RehabUploadResult

    data object InvalidResponse : RehabUploadResult

    data class Failure(
        val error: AppError,
    ) : RehabUploadResult
}

class DefaultRehabRepository(
    private val api: RehabApi,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val timeoutMillis: Long = 181_000L,
) : RehabRepository {
    override suspend fun upload(
        vowel: RehabVowel,
        wavFile: AudioFile,
    ): RehabUploadResult {
        if (
            wavFile.purpose != AudioFilePurpose.AlgorithmIntermediate ||
            wavFile.container != AudioContainer.Wav
        ) {
            return RehabUploadResult.InvalidResponse
        }
        val responseResult =
            withTimeoutOrNull(timeoutMillis) {
                networkCall {
                    api.renderAudio(
                        file =
                            MultipartBody.Part.createFormData(
                                "file",
                                "${vowel.code}.wav",
                                File(wavFile.absolutePath).asRequestBody(WAV_MEDIA_TYPE),
                            ),
                        vowel = vowel.code.toRequestBody(TEXT_MEDIA_TYPE),
                        outputFormat = "mp4".toRequestBody(TEXT_MEDIA_TYPE),
                    )
                }
            } ?: return RehabUploadResult.Failure(AppError.Timeout)

        return when (responseResult) {
            is NetworkResult.Failure -> RehabUploadResult.Failure(responseResult.error)
            is NetworkResult.Success -> {
                val response = responseResult.value
                if (!response.isSuccessful) {
                    val rejected =
                        runCatching { response.errorBody()?.string() }
                            .getOrNull()
                            ?.toRehabResponseOrNull()
                    RehabUploadResult.Rejected(
                        errorCode = rejected?.error,
                        message = rejected?.message,
                        httpStatus = response.code(),
                    )
                } else {
                    response.body().toUploadResult(response.code())
                }
            }
        }
    }

    private fun String.toRehabResponseOrNull(): RehabResponse? =
        try {
            json.decodeFromString<RehabResponse>(this)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    private fun RehabResponse?.toUploadResult(httpStatus: Int): RehabUploadResult {
        val response = this ?: return RehabUploadResult.InvalidResponse
        if (response.success == false) {
            return RehabUploadResult.Rejected(
                errorCode = response.error,
                message = response.message,
                httpStatus = httpStatus,
            )
        }
        if (response.success != true || response.status != "success" || response.outputFormat != "mp4") {
            return RehabUploadResult.InvalidResponse
        }
        val videoUrl =
            listOfNotNull(response.profileTrajectoryVideoUrl, response.outputUrl).firstNotNullOfOrNull {
                it.approvedTrajectoryVideoUrlOrNull()
            } ?: return RehabUploadResult.InvalidResponse
        return RehabUploadResult.Success(videoUrl)
    }

    private fun String.approvedTrajectoryVideoUrlOrNull(): String? {
        val approved = approvedInternalMediaUrlOrNull() ?: return null
        val uri = runCatching { URI(approved) }.getOrNull() ?: return null
        return approved.takeIf {
            uri.port == -1 &&
                uri.path.startsWith("/ai-service/runtime/outputs/point/") &&
                uri.path.endsWith("/profile_trajectory.mp4") &&
                uri.query == null &&
                uri.fragment == null
        }
    }

    private companion object {
        val WAV_MEDIA_TYPE = "audio/wav".toMediaType()
        val TEXT_MEDIA_TYPE = "text/plain".toMediaType()
    }
}
