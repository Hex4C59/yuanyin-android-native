package com.yuanyin.children.rehab.data

import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.rehab.model.RehabVowel
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class RehabRepositoryTest {
    @Test
    fun `uploads the frozen multipart contract and accepts only trajectory mp4`() =
        runTest {
            val api = FakeRehabApi()
            api.response =
                Response.success(
                    RehabResponse(
                        success = true,
                        status = "success",
                        outputFormat = "mp4",
                        profileTrajectoryVideoUrl = VALID_VIDEO,
                    ),
                )
            val result = DefaultRehabRepository(api).upload(RehabVowel.A, wavFile())

            assertEquals(RehabUploadResult.Success(VALID_VIDEO), result)
            assertTrue(
                api.file
                    ?.headers
                    ?.get("Content-Disposition")
                    .orEmpty()
                    .contains("name=\"file\""),
            )
            assertTrue(
                api.file
                    ?.headers
                    ?.get("Content-Disposition")
                    .orEmpty()
                    .contains("filename=\"a.wav\""),
            )
            assertEquals("a", api.vowel?.bodyText())
            assertEquals("mp4", api.outputFormat?.bodyText())

            api.response =
                Response.success(
                    RehabResponse(
                        success = true,
                        status = "success",
                        outputFormat = "mp4",
                        profileTrajectoryVideoUrl = LEGACY_VIDEO,
                    ),
                )
            assertEquals(
                RehabUploadResult.Success(VALID_VIDEO),
                DefaultRehabRepository(api).upload(RehabVowel.A, wavFile()),
            )

            api.response =
                Response.success(
                    RehabResponse(
                        success = true,
                        status = "success",
                        outputFormat = "mp4",
                        outputUrl = "https://public.example/profile_trajectory.mp4",
                    ),
                )
            assertEquals(
                RehabUploadResult.InvalidResponse,
                DefaultRehabRepository(api).upload(RehabVowel.A, wavFile()),
            )
        }

    @Test
    fun `preserves deployed business errors for explicit retry`() =
        runTest {
            val api = FakeRehabApi()
            api.response =
                Response.error(
                    502,
                    """{"success":false,"error":"err_vowel_unsupported","message":"unsupported"}"""
                        .toResponseBody(),
                )

            assertEquals(
                RehabUploadResult.Rejected("err_vowel_unsupported", "unsupported", 502),
                DefaultRehabRepository(api).upload(RehabVowel.A, wavFile()),
            )

            api.response =
                Response.success(
                    RehabResponse(
                        success = false,
                        status = "failed",
                        error = "err_audio_too_short",
                        message = "有效发音时长不足",
                    ),
                )
            assertEquals(
                RehabUploadResult.Rejected("err_audio_too_short", "有效发音时长不足", 200),
                DefaultRehabRepository(api).upload(RehabVowel.A, wavFile()),
            )
        }

    private fun RequestBody.bodyText(): String = okio.Buffer().also(::writeTo).readUtf8()

    private fun wavFile() =
        AudioFile(
            id = "rehab-upload",
            absolutePath = "/audio/rehab-upload.wav",
            purpose = AudioFilePurpose.AlgorithmIntermediate,
            container = AudioContainer.Wav,
        )

    private companion object {
        const val VALID_VIDEO =
            "https://emotionannotation.siat.ac.cn/ai-service/runtime/outputs/point/job-id/profile_trajectory.mp4"
        const val LEGACY_VIDEO =
            "http://10.10.16.135:5000/ai-service/runtime/outputs/point/job-id/profile_trajectory.mp4"
    }
}

private class FakeRehabApi : RehabApi {
    lateinit var response: Response<RehabResponse>
    var file: MultipartBody.Part? = null
    var vowel: RequestBody? = null
    var outputFormat: RequestBody? = null

    override suspend fun renderAudio(
        file: MultipartBody.Part,
        vowel: RequestBody,
        outputFormat: RequestBody,
    ): Response<RehabResponse> {
        this.file = file
        this.vowel = vowel
        this.outputFormat = outputFormat
        return response
    }
}
