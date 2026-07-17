package com.yuanyin.children.evaluation.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.CognitiveQuestionSet
import com.yuanyin.children.evaluation.model.EvaluationExercise
import com.yuanyin.children.evaluation.model.EvaluationPromptOption
import com.yuanyin.children.evaluation.model.EvaluationStage
import com.yuanyin.children.evaluation.model.EvaluationStageCatalog
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.File

class EvaluationRepositoryTest {
    @Test
    fun mapsChildTemplatesWithoutRequestingCognitiveGroups() =
        runTest {
            val api = FakeEvaluationApi()
            api.templatesResponse =
                EvaluationTemplatesResponse(
                    result = "success",
                    evaluations =
                        listOf(
                            EvaluationTemplateDto(
                                status = 0,
                                templateId = 4,
                                name = "课程评估",
                                imageUrl = LEGACY_MEDIA_URL + "evaluation.png",
                            ),
                        ),
                )
            val repository = DefaultEvaluationRepository(api)

            assertEquals(
                EvaluationCatalogResult.Success(
                    templates =
                        listOf(
                            EvaluationTemplate(
                                id = 4,
                                name = "课程评估",
                                imageUrl = PUBLIC_MEDIA_URL + "evaluation.png",
                                isCompleted = false,
                                isCollection = true,
                            ),
                        ),
                    cognitiveGroups = emptyList(),
                ),
                repository.getCatalog("1001", UserMode.Child),
            )
            assertEquals("child", api.roleType)
            assertEquals(1, api.templatesCallCount)
            assertEquals(0, api.groupsCallCount)
        }

    @Test
    fun mapsElderSpeechAndCognitiveCatalogs() =
        runTest {
            val api = FakeEvaluationApi()
            api.templatesResponse =
                EvaluationTemplatesResponse(
                    result = "success",
                    evaluations =
                        listOf(
                            EvaluationTemplateDto(0, 9401, "声强评估", LEGACY_MEDIA_URL + "sound.png"),
                        ),
                )
            api.groupsResponse =
                CognitiveGroupsResponse(
                    result = "success",
                    groups =
                        listOf(
                            CognitiveGroupDto(4, "MoCA", "慧脑智能", 10, 22, "量表总分30分"),
                        ),
                )
            val repository = DefaultEvaluationRepository(api)

            assertEquals(
                EvaluationCatalogResult.Success(
                    templates =
                        listOf(
                            EvaluationTemplate(
                                id = 9401,
                                name = "声强评估",
                                imageUrl = PUBLIC_MEDIA_URL + "sound.png",
                                isCompleted = false,
                            ),
                        ),
                    cognitiveGroups =
                        listOf(
                            CognitiveGroup(4, "MoCA", 10, 22, "量表总分30分"),
                        ),
                ),
                repository.getCatalog("2002", UserMode.Elder),
            )
            assertEquals("elder", api.roleType)
            assertEquals(1, api.groupsCallCount)
        }

    @Test
    fun mapsEvaluationStagesAndRejectsUnknownDynamicTemplates() =
        runTest {
            val api = FakeEvaluationApi()
            api.stagesResponse =
                EvaluationStagesResponse(
                    result = "success",
                    turn = "turn-1",
                    stages =
                        listOf(
                            EvaluationStageDto(
                                id = 8,
                                name = "声强评估",
                                imageUrl = LEGACY_MEDIA_URL + "sound.png",
                                totalParts = 1,
                                backendName = "Sound_Eval",
                                evaluationCount = 2,
                                lastEvaluatedAt = "2026-07-16 10:00:00",
                            ),
                        ),
                )
            val repository = DefaultEvaluationRepository(api)

            assertEquals(
                EvaluationStagesResult.Success(
                    EvaluationStageCatalog(
                        templateId = 4,
                        turn = "turn-1",
                        stages =
                            listOf(
                                EvaluationStage(
                                    id = 8,
                                    name = "声强评估",
                                    imageUrl = PUBLIC_MEDIA_URL + "sound.png",
                                    totalParts = 1,
                                    template = StageTemplate.SoundEvaluation,
                                    evaluationCount = 2,
                                    lastEvaluatedAt = "2026-07-16 10:00:00",
                                ),
                            ),
                    ),
                ),
                repository.getStages("1001", 4),
            )

            api.stagesResponse =
                api.stagesResponse.copy(
                    stages = api.stagesResponse.stages?.map { it.copy(backendName = "Unknown_Eval") },
                )
            assertEquals(EvaluationStagesResult.InvalidResponse, repository.getStages("1001", 4))
        }

    @Test
    fun mapsUniqueStageAndPartDirectlyToExecutableAssessment() =
        runTest {
            val api = FakeEvaluationApi()
            api.stagesResponse =
                EvaluationStagesResponse(
                    result = "success",
                    turn = "turn-1",
                    stages =
                        listOf(
                            EvaluationStageDto(9505, "发音清晰度评估", LEGACY_MEDIA_URL + "clear.png", 1, "Clear_Eval"),
                        ),
                )
            api.partResponse =
                EvaluationPartResponse(
                    result = "success",
                    partId = 9505,
                    data =
                        """{"text":"点击录音开始朗读","pictures":{"text":"qiān bǐ<br>铅 笔","sound_Url":"${LEGACY_MEDIA_URL}qianbi.mp3","picture_url":"${LEGACY_MEDIA_URL}qianbi.png"}}""",
                )

            val result = DefaultEvaluationRepository(api).getExercise("1001", 9505)

            val exercise = (result as EvaluationExerciseResult.Success).exercise
            assertEquals(9505, exercise.partId)
            assertEquals("turn-1", exercise.turn)
            assertEquals("qiān bǐ\n铅 笔", exercise.promptText)
            assertEquals(PUBLIC_MEDIA_URL + "qianbi.mp3", exercise.sampleAudioUrl)
            assertEquals(PUBLIC_MEDIA_URL + "qianbi.png", exercise.posterUrl)
            assertEquals(1, api.partCallCount)
        }

    @Test
    fun guidedAssessmentsUsePosterAndIgnoreLegacyPictureMaps() =
        runTest {
            val cases =
                listOf(
                    Triple("Sound_Eval", "sound.png", "man"),
                    Triple("Duration_Eval", "tree.png", "door"),
                    Triple("Pitch_Eval", "pitch.png", "aircraft"),
                )

            cases.forEachIndexed { index, (backendName, posterName, pictureLabel) ->
                val api = FakeEvaluationApi()
                val stageId = 9510 + index
                api.stagesResponse =
                    EvaluationStagesResponse(
                        result = "success",
                        turn = "turn-$index",
                        stages =
                            listOf(
                                EvaluationStageDto(
                                    stageId,
                                    "引导评估",
                                    LEGACY_MEDIA_URL + "stage.png",
                                    1,
                                    backendName,
                                ),
                            ),
                    )
                api.partResponse =
                    EvaluationPartResponse(
                        result = "success",
                        partId = stageId,
                        data =
                            """{"text":"点击录音并持续发音","poster_url":"$LEGACY_MEDIA_URL$posterName","sound_url":"${LEGACY_MEDIA_URL}sample.mp3","pictures":{"$pictureLabel":"${LEGACY_MEDIA_URL}unrelated.png"}}""",
                    )

                val exercise =
                    (
                        DefaultEvaluationRepository(api).getExercise("1001", stageId)
                            as EvaluationExerciseResult.Success
                    ).exercise

                assertEquals(PUBLIC_MEDIA_URL + posterName, exercise.posterUrl)
                assertEquals(emptyList<EvaluationPromptOption>(), exercise.options)
            }
        }

    @Test
    fun mapsQualityVowelOptionsAndRejectsNonUniqueStages() =
        runTest {
            val api = FakeEvaluationApi()
            api.stagesResponse =
                EvaluationStagesResponse(
                    result = "success",
                    turn = "turn-2",
                    stages =
                        listOf(
                            EvaluationStageDto(9504, "嗓音质量评估", LEGACY_MEDIA_URL + "quality.png", 1, "Quality_Eval_up"),
                        ),
                )
            api.partResponse =
                EvaluationPartResponse(
                    result = "success",
                    partId = 9504,
                    data =
                        """{"text":"分别点击图片并发音","pictures":{"sound_Url":"${LEGACY_MEDIA_URL}guide.mp3","picture_url":[{"picture_url":"${LEGACY_MEDIA_URL}a.png","text":"a"},{"picture_url":"${LEGACY_MEDIA_URL}o.png","text":"o"}]}}""",
                )

            val exercise =
                (
                    DefaultEvaluationRepository(
                        api,
                    ).getExercise("1001", 9504) as EvaluationExerciseResult.Success
                ).exercise

            assertEquals(
                listOf(
                    EvaluationPromptOption("a", PUBLIC_MEDIA_URL + "a.png"),
                    EvaluationPromptOption("o", PUBLIC_MEDIA_URL + "o.png"),
                ),
                exercise.options,
            )
            api.stagesResponse =
                api.stagesResponse.copy(
                    stages =
                        api.stagesResponse.stages.orEmpty() + api.stagesResponse.stages.orEmpty(),
                )
            assertEquals(
                EvaluationExerciseResult.InvalidResponse,
                DefaultEvaluationRepository(api).getExercise("1001", 9504),
            )
        }

    @Test
    fun uploadsPcmAndRecordsSoundAssessmentWithBoundVoiceUrl() =
        runTest {
            val api = FakeEvaluationApi()
            val file = File.createTempFile("evaluation", ".pcm").apply { writeBytes(ByteArray(640) { 1 }) }
            val exercise = executableAssessment(StageTemplate.SoundEvaluation)
            api.uploadResponse =
                EvaluationVoiceUploadResponse(
                    result = "success",
                    voiceUrl = "/lansys/local-media/user-generated/evaluation/1001/turn-1/9501/voice.pcm",
                )
            api.recordResponse = EvaluationRecordResponse(result = "success")

            val result =
                DefaultEvaluationRepository(api).submitRecording(
                    userId = "1001",
                    exercise = exercise,
                    upload = EvaluationUploadFile(file.absolutePath, EvaluationUploadFormat.Pcm),
                    score = 9f,
                )

            assertEquals(EvaluationSubmissionResult.Success, result)
            assertEquals(2, api.recordedStatus)
            assertEquals(9f, api.recordedScore)
            assertEquals("evaluation.pcm", api.uploadedFilename)
            file.delete()
        }

    @Test
    fun mapsCognitiveImagesTextAndApprovedAudio() =
        runTest {
            val api = FakeEvaluationApi()
            api.questionsResponse =
                CognitiveQuestionsResponse(
                    result = "success",
                    groupId = 4,
                    groupName = "MoCA",
                    estimatedMinutes = 10,
                    questions =
                        listOf(
                            CognitiveQuestionDto(
                                id = 1001,
                                groupId = 4,
                                title = "按序连线",
                                type = "draw_line",
                                content = "/lansys/local-media/cognitive/line.jpg",
                                questionAudio = LEGACY_MEDIA_URL + "question.mp3",
                                titleAudio = "/lansys/local-media/cognitive/title.mp3",
                                goal = "执行功能",
                                description = "请按顺序连线",
                                questionRemark = "关键词突出",
                                titleRemark = "无需按顺序",
                                answerSeconds = 30,
                                showSeconds = 40,
                                weight = 1,
                            ),
                            CognitiveQuestionDto(
                                id = 1002,
                                groupId = 4,
                                title = "复述词语",
                                type = "repeat",
                                content = "请复述五个词语",
                            ),
                        ),
                )
            val repository = DefaultEvaluationRepository(api)

            assertEquals(
                CognitiveQuestionsResult.Success(
                    CognitiveQuestionSet(
                        groupId = 4,
                        groupName = "MoCA",
                        estimatedMinutes = 10,
                        questions =
                            listOf(
                                CognitiveQuestion(
                                    id = 1001,
                                    groupId = 4,
                                    title = "按序连线",
                                    type = "draw_line",
                                    contentText = "",
                                    imageUrl = PUBLIC_ORIGIN + "/lansys/local-media/cognitive/line.jpg",
                                    questionAudioUrl = PUBLIC_MEDIA_URL + "question.mp3",
                                    titleAudioUrl = PUBLIC_ORIGIN + "/lansys/local-media/cognitive/title.mp3",
                                    goal = "执行功能",
                                    description = "请按顺序连线",
                                    questionRemark = "关键词突出",
                                    titleRemark = "无需按顺序",
                                    answerSeconds = 30,
                                    showSeconds = 40,
                                    weight = 1,
                                ),
                                CognitiveQuestion(
                                    id = 1002,
                                    groupId = 4,
                                    title = "复述词语",
                                    type = "repeat",
                                    contentText = "请复述五个词语",
                                ),
                            ),
                    ),
                ),
                repository.getCognitiveQuestions("2002", 4),
            )
        }

    @Test
    fun rejectsMismatchedGroupsAndUnapprovedMedia() =
        runTest {
            val api = FakeEvaluationApi()
            val repository = DefaultEvaluationRepository(api)
            api.questionsResponse =
                CognitiveQuestionsResponse(
                    result = "success",
                    groupId = 5,
                    groupName = "MMSE",
                    estimatedMinutes = 15,
                    questions = listOf(CognitiveQuestionDto(1, 5, "题目", "image", "https://evil.example/a.jpg")),
                )

            assertEquals(CognitiveQuestionsResult.InvalidResponse, repository.getCognitiveQuestions("2002", 4))
        }

    @Test
    fun mapsAudioOnlyCognitiveQuestions() =
        runTest {
            val api = FakeEvaluationApi()
            api.questionsResponse =
                CognitiveQuestionsResponse(
                    result = "success",
                    groupId = 4,
                    groupName = "MoCA",
                    estimatedMinutes = 10,
                    questions =
                        listOf(
                            CognitiveQuestionDto(
                                id = 1,
                                groupId = 4,
                                title = "听声音作答",
                                type = "sound",
                                content = "",
                                questionAudio = LEGACY_MEDIA_URL + "question.mp3",
                            ),
                        ),
                )

            val result = DefaultEvaluationRepository(api).getCognitiveQuestions("2002", 4)

            assertEquals(
                CognitiveQuestion(
                    id = 1,
                    groupId = 4,
                    title = "听声音作答",
                    type = "sound",
                    questionAudioUrl = PUBLIC_MEDIA_URL + "question.mp3",
                ),
                (result as CognitiveQuestionsResult.Success).questionSet.questions.single(),
            )
        }

    @Test
    fun exposesTimeoutAndNetworkFailureWithoutRetrying() =
        runTest {
            val api = FakeEvaluationApi()
            val repository = DefaultEvaluationRepository(api, timeoutMillis = 10)
            api.templatesFailure = httpException(500)

            assertEquals(
                EvaluationCatalogResult.Failure(AppError.Http(500)),
                repository.getCatalog("1001", UserMode.Child),
            )
            assertEquals(1, api.templatesCallCount)

            api.templatesFailure = null
            api.waitForever = true
            assertEquals(
                EvaluationCatalogResult.Failure(AppError.Timeout),
                repository.getCatalog("1001", UserMode.Child),
            )
            assertEquals(2, api.templatesCallCount)
        }
}

private class FakeEvaluationApi : EvaluationApi {
    var templatesResponse = EvaluationTemplatesResponse()
    var stagesResponse = EvaluationStagesResponse()
    var groupsResponse = CognitiveGroupsResponse()
    var questionsResponse = CognitiveQuestionsResponse()
    var partResponse = EvaluationPartResponse()
    var uploadResponse = EvaluationVoiceUploadResponse()
    var recordResponse = EvaluationRecordResponse()
    var templatesFailure: Throwable? = null
    var waitForever = false
    var templatesCallCount = 0
    var groupsCallCount = 0
    var partCallCount = 0
    var uploadedFilename: String? = null
    var recordedStatus: Int? = null
    var recordedScore: Float? = null
    var roleType: String? = null

    override suspend fun getTemplates(
        userId: String,
        roleType: String,
    ): EvaluationTemplatesResponse {
        templatesCallCount += 1
        this.roleType = roleType
        if (waitForever) awaitCancellation()
        templatesFailure?.let { throw it }
        return templatesResponse
    }

    override suspend fun getStages(
        userId: String,
        templateId: Int,
    ): EvaluationStagesResponse = stagesResponse

    override suspend fun getPart(
        userId: String,
        stageId: Int,
        page: Int,
    ): EvaluationPartResponse {
        partCallCount += 1
        return partResponse
    }

    override suspend fun uploadVoice(
        userId: RequestBody,
        partId: RequestBody,
        turn: RequestBody,
        file: MultipartBody.Part,
    ): EvaluationVoiceUploadResponse {
        uploadedFilename =
            file.headers
                ?.get("Content-Disposition")
                ?.substringAfter("filename=\"")
                ?.substringBefore('"')
        return uploadResponse
    }

    override suspend fun recordEvaluation(
        userId: String,
        partId: Int,
        voiceUrl: String,
        score: Float,
        turn: String,
        status: Int,
    ): EvaluationRecordResponse {
        recordedStatus = status
        recordedScore = score
        return recordResponse
    }

    override suspend fun getCognitiveGroups(userId: String): CognitiveGroupsResponse {
        groupsCallCount += 1
        return groupsResponse
    }

    override suspend fun getCognitiveQuestions(
        userId: String,
        groupId: Int,
    ): CognitiveQuestionsResponse = questionsResponse
}

private fun httpException(statusCode: Int): HttpException =
    HttpException(Response.error<Unit>(statusCode, "error".toResponseBody()))

private fun executableAssessment(template: StageTemplate): EvaluationExercise =
    EvaluationExercise(
        templateId = 9501,
        turn = "turn-1",
        stage =
            EvaluationStage(
                id = 9501,
                name = "声强评估",
                imageUrl = PUBLIC_MEDIA_URL + "sound.png",
                totalParts = 1,
                template = template,
                evaluationCount = 0,
                lastEvaluatedAt = "",
            ),
        partId = 9501,
        instruction = "点击录音并持续发音bā",
    )

private const val LEGACY_MEDIA_URL = "http://10.10.16.135:5000/lansys/local-media/"
private const val PUBLIC_ORIGIN = "https://emotionannotation.siat.ac.cn"
private const val PUBLIC_MEDIA_URL = "$PUBLIC_ORIGIN/lansys/local-media/"
