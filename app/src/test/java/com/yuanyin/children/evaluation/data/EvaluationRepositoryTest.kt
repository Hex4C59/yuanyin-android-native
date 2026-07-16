package com.yuanyin.children.evaluation.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.CognitiveQuestionSet
import com.yuanyin.children.evaluation.model.EvaluationStage
import com.yuanyin.children.evaluation.model.EvaluationStageCatalog
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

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
    var templatesFailure: Throwable? = null
    var waitForever = false
    var templatesCallCount = 0
    var groupsCallCount = 0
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

private const val LEGACY_MEDIA_URL = "http://10.10.16.135:5000/lansys/local-media/"
private const val PUBLIC_ORIGIN = "https://emotionannotation.siat.ac.cn"
private const val PUBLIC_MEDIA_URL = "$PUBLIC_ORIGIN/lansys/local-media/"
