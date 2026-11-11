package com.yuanyin.children.rehab.data

import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.rehab.model.RehabVowel
import com.yuanyin.children.rehab.motionFixture
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

class RehabRepositoryTest {
    @Test
    fun `accepts request-bound inference data and requests motion json`() =
        runTest {
            val result = motionFixture()
            val api =
                FakeRehabApi(
                    Response.success(
                        RehabResponse(true, "success", jobId = result.jobId, vowel = "a", motion = result.motion),
                    ),
                )
            assertEquals(RehabUploadResult.Success(result), DefaultRehabRepository(api).upload(RehabVowel.A, wavFile()))
            assertEquals("motion-json", api.format)
            assertEquals("a", api.vowel)
            assertEquals(
                "file",
                api.part
                    ?.headers
                    ?.get("Content-Disposition")
                    ?.substringAfter("name=\"")
                    ?.substringBefore('"'),
            )
        }

    @Test
    fun `rejects demo data wrong vowels malformed points and missing motion`() =
        runTest {
            val valid = motionFixture()
            val response = RehabResponse(true, "success", jobId = valid.jobId, vowel = "a", motion = valid.motion)
            val malformed = valid.motion.reference.copy(frames = listOf(emptyList()))
            val invalid =
                listOf(
                    response.copy(vowel = "o"),
                    response.copy(jobId = "../other-task"),
                    response.copy(motion = null),
                    response.copy(motion = valid.motion.copy(dataSource = "demo")),
                    response.copy(motion = valid.motion.copy(reference = malformed)),
                    response.copy(motion = valid.motion.copy(recording = null)),
                    response.copy(motion = valid.motion.copy(coordinateSpace = "psd-900")),
                )
            for (value in invalid) {
                assertEquals(
                    RehabUploadResult.InvalidResponse,
                    DefaultRehabRepository(FakeRehabApi(Response.success(value))).upload(RehabVowel.A, wavFile()),
                )
            }
        }

    @Test
    fun `preserves server failures for manual retry`() =
        runTest {
            val response =
                Response.error<RehabResponse>(
                    502,
                    """{"success":false,"error":"err_motion_inference"}""".toResponseBody(),
                )
            assertEquals(
                RehabUploadResult.Rejected("err_motion_inference", null, 502),
                DefaultRehabRepository(FakeRehabApi(response)).upload(RehabVowel.A, wavFile()),
            )
        }

    private fun wavFile() =
        AudioFile("rehab-upload", "/audio/rehab-upload.wav", AudioFilePurpose.AlgorithmIntermediate, AudioContainer.Wav)
}

private class FakeRehabApi(
    private val response: Response<RehabResponse>,
) : RehabApi {
    var format: String? = null
    var vowel: String? = null
    var part: MultipartBody.Part? = null

    override suspend fun renderAudio(
        file: MultipartBody.Part,
        vowel: RequestBody,
        outputFormat: RequestBody,
    ): Response<RehabResponse> {
        this.part = file
        this.vowel = okio.Buffer().also(vowel::writeTo).readUtf8()
        format = okio.Buffer().also(outputFormat::writeTo).readUtf8()
        return response
    }
}
