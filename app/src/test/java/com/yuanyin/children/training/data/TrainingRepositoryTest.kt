package com.yuanyin.children.training.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class TrainingRepositoryTest {
    @Test
    fun `maps legacy owned course fields and registered training stages`() =
        runTest {
            val api = FakeTrainingApi()
            api.courseResponse =
                OwnedCourseListResponse(
                    result = "success",
                    courses =
                        listOf(
                            OwnedCourseDto(
                                id = 101,
                                templateId = 8,
                                title = "元音基础训练",
                                imageUrl = "http://10.10.16.135/course.png",
                                learnedStageCount = 12,
                                totalStageCount = 9,
                            ),
                        ),
                )
            api.stageResponse =
                stageResponse(
                    TrainingStageDto(
                        id = 17,
                        title = "听觉分辨",
                        learnedTimes = 0,
                        status = 0,
                        totalParts = 2,
                        backendTemplateName = "Auditory_discrimination",
                    ),
                    TrainingStageDto(
                        id = 18,
                        title = "听觉辨识",
                        learnedTimes = 3,
                        status = 0,
                        totalParts = 4,
                        backendTemplateName = "Auditory_identification",
                        lastCompletedAt = "2026-07-12 10:00:00",
                    ),
                )
            val repository = DefaultTrainingRepository(api)
            val course =
                TrainingCourse(
                    id = 101,
                    templateId = 8,
                    title = "元音基础训练",
                    imageUrl = "http://10.10.16.135/course.png",
                    learnedStageCount = 9,
                    totalStageCount = 9,
                )

            assertEquals(
                TrainingCourseListResult.Success(listOf(course)),
                repository.getOwnedCourses("1001", UserMode.Child),
            )
            assertEquals(
                TrainingStageListResult.Success(
                    TrainingStageCatalog(
                        turn = TURN,
                        stages =
                            listOf(
                                TrainingStage(
                                    id = 17,
                                    title = "听觉分辨",
                                    learnedTimes = 0,
                                    isUnlocked = true,
                                    totalParts = 2,
                                    template = StageTemplate.AuditoryDiscrimination,
                                    lastCompletedAt = "",
                                ),
                                TrainingStage(
                                    id = 18,
                                    title = "听觉辨识",
                                    learnedTimes = 3,
                                    isUnlocked = false,
                                    totalParts = 4,
                                    template = StageTemplate.AuditoryIdentification,
                                    lastCompletedAt = "2026-07-12 10:00:00",
                                ),
                            ),
                    ),
                ),
                repository.getStages("1001", course),
            )
            assertEquals("1001", api.userId)
            assertEquals("child", api.roleType)
            assertEquals(101, api.courseId)
            assertEquals(8, api.templateId)
        }

    @Test
    fun `empty catalog and unsupported stage names remain explicit`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val course = course()

            api.courseResponse = OwnedCourseListResponse(result = "success", courses = emptyList())
            assertEquals(TrainingCourseListResult.Empty, repository.getOwnedCourses("1001", UserMode.Elder))

            api.stageResponse =
                stageResponse(
                    validStage().copy(backendTemplateName = "Unknown_training"),
                    validStage().copy(id = 2, backendTemplateName = "Pitch_Eval"),
                )
            assertEquals(
                TrainingStageListResult.UnsupportedTemplates(setOf("Unknown_training", "Pitch_Eval")),
                repository.getStages("1001", course),
            )
        }

    @Test
    fun `rejects invalid urls identifiers duplicate stages and malformed turns`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)

            api.courseResponse =
                OwnedCourseListResponse(
                    result = "success",
                    courses =
                        listOf(
                            OwnedCourseDto(
                                id = 1,
                                templateId = 6,
                                title = "课程",
                                imageUrl = "https://public.example/course.png",
                                learnedStageCount = 0,
                                totalStageCount = 1,
                            ),
                        ),
                )
            assertEquals(
                TrainingCourseListResult.InvalidResponse,
                repository.getOwnedCourses("1001", UserMode.Child),
            )

            api.stageResponse = stageResponse(validStage(), validStage())
            assertEquals(
                TrainingStageListResult.InvalidResponse,
                repository.getStages("1001", course()),
            )

            api.stageResponse = stageResponse(validStage()).copy(turn = "not-a-uuid")
            assertEquals(
                TrainingStageListResult.InvalidResponse,
                repository.getStages("1001", course()),
            )
        }

    @Test
    fun `maps network errors and bounds timeouts without retrying`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api, timeoutMillis = 10)
            api.failure = httpException(503)

            assertEquals(
                TrainingCourseListResult.Failure(AppError.Http(503)),
                repository.getOwnedCourses("1001", UserMode.Child),
            )
            assertEquals(1, api.courseCalls)

            api.failure = null
            api.waitForever = true
            assertEquals(
                TrainingStageListResult.Failure(AppError.Timeout),
                repository.getStages("1001", course()),
            )
            assertEquals(1, api.stageCalls)
        }

    private fun course() =
        TrainingCourse(
            id = 1,
            templateId = 6,
            title = "课程",
            imageUrl = "http://10.10.16.135/course.png",
            learnedStageCount = 0,
            totalStageCount = 1,
        )

    private fun validStage() =
        TrainingStageDto(
            id = 1,
            title = "音高训练",
            learnedTimes = 0,
            status = 1,
            totalParts = 1,
            backendTemplateName = "Pitch_control",
        )

    private fun stageResponse(vararg stages: TrainingStageDto) =
        TrainingStageListResponse(result = "success", turn = TURN, courses = stages.toList())

    private companion object {
        const val TURN = "123e4567-e89b-12d3-a456-426614174000"
    }
}

private class FakeTrainingApi : TrainingApi {
    var courseResponse = OwnedCourseListResponse()
    var stageResponse = TrainingStageListResponse()
    var failure: Throwable? = null
    var waitForever = false
    var courseCalls = 0
    var stageCalls = 0
    var userId: String? = null
    var roleType: String? = null
    var courseId: Int? = null
    var templateId: Int? = null

    override suspend fun getOwnedCourses(
        userId: String,
        roleType: String,
    ): OwnedCourseListResponse {
        courseCalls += 1
        this.userId = userId
        this.roleType = roleType
        if (waitForever) awaitCancellation()
        failure?.let { throw it }
        return courseResponse
    }

    override suspend fun getStages(
        userId: String,
        courseId: Int,
        templateId: Int,
    ): TrainingStageListResponse {
        stageCalls += 1
        this.userId = userId
        this.courseId = courseId
        this.templateId = templateId
        if (waitForever) awaitCancellation()
        failure?.let { throw it }
        return stageResponse
    }

    override suspend fun getQuestion(
        userId: String,
        courseId: Int,
        stageId: Int,
        page: Int,
    ): TrainingPartResponse = TrainingPartResponse(result = "success", parts = emptyList())
}

private fun httpException(statusCode: Int): HttpException =
    HttpException(Response.error<Unit>(statusCode, "error".toResponseBody()))
