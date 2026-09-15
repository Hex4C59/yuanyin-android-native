package com.yuanyin.children.training.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.analysis.PlpFeatureFile
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.model.TrainingChoiceOption
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingQuestion
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class TrainingRepositoryTest {
    @Test
    fun `legacy aggregate course exposure is exact and role scoped`() =
        runTest {
            val api = FakeTrainingApi()
            api.courseResponse =
                OwnedCourseListResponse(
                    result = "success",
                    courses =
                        listOf(
                            ownedCourse(id = 9001, templateId = 9001),
                            *
                                (9002..9009)
                                    .map { courseId -> ownedCourse(id = courseId, templateId = courseId) }
                                    .toTypedArray(),
                            ownedCourse(id = 101, templateId = 8),
                        ),
                )
            val repository = DefaultTrainingRepository(api)

            assertEquals(
                listOf(9001, 101),
                (repository.getOwnedCourses("1001", UserMode.Elder) as TrainingCourseListResult.Success)
                    .courses
                    .map(TrainingCourse::id),
            )
            assertEquals(
                listOf(101),
                (repository.getOwnedCourses("1001", UserMode.Child) as TrainingCourseListResult.Success)
                    .courses
                    .map(TrainingCourse::id),
            )

            api.courseResponse =
                OwnedCourseListResponse(
                    result = "success",
                    courses = (9002..9009).map { ownedCourse(id = it, templateId = it) },
                )
            assertEquals(
                TrainingCourseListResult.Empty,
                repository.getOwnedCourses("1001", UserMode.Elder),
            )

            api.courseResponse =
                OwnedCourseListResponse(
                    result = "success",
                    courses = listOf(ownedCourse(id = 9001, templateId = 6)),
                )
            assertEquals(
                TrainingCourseListResult.InvalidResponse,
                repository.getOwnedCourses("1001", UserMode.Elder),
            )
        }

    @Test
    fun `legacy aggregate routes reject hidden courses and mismatched templates before side effects`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val hiddenCourse = course().copy(id = 9002, templateId = 9002)
            val pitchStage = pitchStage()
            val pitchCatalog = TrainingStageCatalog(TURN, listOf(pitchStage))

            assertEquals(
                TrainingStageListResult.InvalidResponse,
                repository.getStages("1001", hiddenCourse),
            )
            assertEquals(
                TrainingQuestionResult.InvalidResponse,
                repository.getQuestion("1001", hiddenCourse, pitchStage, 1),
            )
            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completePitchControlTraining(
                    "1001",
                    hiddenCourse,
                    pitchCatalog,
                    pitchStage,
                    pitchQuestion(),
                ),
            )
            assertEquals(0, api.stageCalls)
            assertEquals(0, api.questionCalls)
            assertEquals(0, api.recordCalls)

            val newBreathOneCourse = course().copy(id = 9001, templateId = 9001)
            api.stageResponse = stageResponse(validStage())
            assertEquals(
                TrainingStageListResult.UnsupportedTemplates(setOf("Pitch_control")),
                repository.getStages("1001", newBreathOneCourse),
            )
            assertEquals(1, api.stageCalls)

            api.stageResponse =
                stageResponse(
                    validStage().copy(
                        id = 42,
                        backendTemplateName = "NewBreathOne_training",
                    ),
                )
            assertEquals(
                TrainingStageListResult.UnsupportedTemplates(setOf("NewBreathOne_training")),
                repository.getStages("1001", newBreathOneCourse),
            )
            assertEquals(2, api.stageCalls)

            api.stageResponse =
                stageResponse(
                    validStage().copy(
                        id = 9001,
                        backendTemplateName = "NewBreathOne_training",
                    ),
                )
            val approvedResult = repository.getStages("1001", newBreathOneCourse)
            assertEquals(
                StageTemplate.NewBreathOneTraining,
                (approvedResult as TrainingStageListResult.Success)
                    .catalog
                    .stages
                    .single()
                    .template,
            )
            assertEquals(3, api.stageCalls)
        }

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
                                imageUrl = "https://emotionannotation.siat.ac.cn/course.png",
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
                    imageUrl = "https://emotionannotation.siat.ac.cn/course.png",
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

    @Test
    fun `auditory completion sends the frozen legacy completion fields`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = auditoryStage()

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completeAuditoryChoice(
                    userId = "1001",
                    course = course(),
                    catalog = TrainingStageCatalog(TURN, listOf(stage)),
                    stage = stage,
                    finalQuestion = auditoryQuestion(page = 2),
                ),
            )
            assertEquals(1, api.recordCalls)
            assertEquals("1001", api.recordUserId)
            assertEquals(1, api.recordCourseId)
            assertEquals(192, api.recordPartId)
            assertEquals("", api.recordVoiceUrl)
            assertEquals(TURN, api.recordTurn)
            assertEquals(2, api.recordStatus)
        }

    @Test
    fun `breath completion sends one final empty voice record and rejects nonfinal pages`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = breathStage()
            val catalog = TrainingStageCatalog(TURN, listOf(stage))

            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completeBreathTraining("1001", course(), catalog, stage, breathQuestion(page = 1)),
            )
            assertEquals(0, api.recordCalls)

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completeBreathTraining("1001", course(), catalog, stage, breathQuestion(page = 2)),
            )
            assertEquals(1, api.recordCalls)
            assertEquals(392, api.recordPartId)
            assertEquals("", api.recordVoiceUrl)
            assertEquals(TURN, api.recordTurn)
            assertEquals(2, api.recordStatus)
        }

    @Test
    fun `duration completion sends one final empty voice record and rejects other templates`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = durationStage()
            val catalog = TrainingStageCatalog(TURN, listOf(stage))

            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completeDurationTraining("1001", course(), catalog, breathStage(), durationQuestion()),
            )
            assertEquals(0, api.recordCalls)

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completeDurationTraining("1001", course(), catalog, stage, durationQuestion()),
            )
            assertEquals(1, api.recordCalls)
            assertEquals(473, api.recordPartId)
            assertEquals("", api.recordVoiceUrl)
            assertEquals(TURN, api.recordTurn)
            assertEquals(2, api.recordStatus)
        }

    @Test
    fun `pitch completion sends one final empty voice record and rejects other templates`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = pitchStage()
            val catalog = TrainingStageCatalog(TURN, listOf(stage))

            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completePitchControlTraining("1001", course(), catalog, durationStage(), pitchQuestion()),
            )
            assertEquals(0, api.recordCalls)

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completePitchControlTraining("1001", course(), catalog, stage, pitchQuestion()),
            )
            assertEquals(1, api.recordCalls)
            assertEquals(9002, api.recordPartId)
            assertEquals("", api.recordVoiceUrl)
            assertEquals(TURN, api.recordTurn)
            assertEquals(2, api.recordStatus)
        }

    @Test
    fun `new breath one completion sends one final empty voice record and rejects other templates`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val course = course().copy(id = 9001, templateId = 9001)
            val stage = newBreathOneStage()
            val catalog = TrainingStageCatalog(TURN, listOf(stage))

            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completeNewBreathOneTraining(
                    "1001",
                    course,
                    catalog,
                    durationStage(),
                    newBreathOneQuestion(),
                ),
            )
            assertEquals(0, api.recordCalls)

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completeNewBreathOneTraining(
                    "1001",
                    course,
                    catalog,
                    stage,
                    newBreathOneQuestion(),
                ),
            )
            assertEquals(1, api.recordCalls)
            assertEquals(9001, api.recordCourseId)
            assertEquals(9001, api.recordPartId)
            assertEquals("", api.recordVoiceUrl)
            assertEquals(TURN, api.recordTurn)
            assertEquals(2, api.recordStatus)

            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completeNewBreathOneTraining(
                    "1001",
                    course,
                    catalog,
                    stage,
                    newBreathOneQuestion().copy(partId = 42),
                ),
            )
            assertEquals(1, api.recordCalls)
        }

    @Test
    fun `new breath two completion sends final part 86 with empty voice and rejects other templates`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = newBreathTwoStage()
            val catalog = TrainingStageCatalog(TURN, listOf(stage))

            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completeNewBreathTwoTraining(
                    "1001",
                    course(),
                    catalog,
                    newBreathOneStage(),
                    newBreathTwoQuestion(),
                ),
            )
            assertEquals(0, api.recordCalls)

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completeNewBreathTwoTraining(
                    "1001",
                    course(),
                    catalog,
                    stage,
                    newBreathTwoQuestion(),
                ),
            )
            assertEquals(1, api.recordCalls)
            assertEquals(86, api.recordPartId)
            assertEquals("", api.recordVoiceUrl)
            assertEquals(TURN, api.recordTurn)
            assertEquals(2, api.recordStatus)
        }

    @Test
    fun `pronounce completion sends final part 72 with empty voice and rejects other templates`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = pronounceStage()
            val catalog = TrainingStageCatalog(TURN, listOf(stage))

            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completePronounceTraining(
                    "1001",
                    course(),
                    catalog,
                    newBreathTwoStage(),
                    pronounceQuestion(),
                ),
            )
            assertEquals(0, api.recordCalls)

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completePronounceTraining(
                    "1001",
                    course(),
                    catalog,
                    stage,
                    pronounceQuestion(),
                ),
            )
            assertEquals(1, api.recordCalls)
            assertEquals(72, api.recordPartId)
            assertEquals("", api.recordVoiceUrl)
            assertEquals(TURN, api.recordTurn)
            assertEquals(2, api.recordStatus)
        }

    @Test
    fun `syllable completion sends final part 15 with empty voice and rejects other templates`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = syllableStage()
            val catalog = TrainingStageCatalog(TURN, listOf(stage))

            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completeSyllablePronunciationTraining(
                    "1001",
                    course(),
                    catalog,
                    pronounceStage(),
                    syllableQuestion(),
                ),
            )
            assertEquals(0, api.recordCalls)

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completeSyllablePronunciationTraining(
                    "1001",
                    course(),
                    catalog,
                    stage,
                    syllableQuestion(),
                ),
            )
            assertEquals(1, api.recordCalls)
            assertEquals(15, api.recordPartId)
            assertEquals("", api.recordVoiceUrl)
            assertEquals(TURN, api.recordTurn)
            assertEquals(2, api.recordStatus)
        }

    @Test
    fun `word completion sends final part 20 with empty voice and rejects other templates`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = wordStage()
            val catalog = TrainingStageCatalog(TURN, listOf(stage))

            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completeWordLearning(
                    "1001",
                    course(),
                    catalog,
                    syllableStage(),
                    wordQuestion(),
                ),
            )
            assertEquals(0, api.recordCalls)

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completeWordLearning(
                    "1001",
                    course(),
                    catalog,
                    stage,
                    wordQuestion(),
                ),
            )
            assertEquals(1, api.recordCalls)
            assertEquals(20, api.recordPartId)
            assertEquals("", api.recordVoiceUrl)
            assertEquals(TURN, api.recordTurn)
            assertEquals(2, api.recordStatus)
        }

    @Test
    fun `tone completion uploads pcm and plp pair before recording approved urls`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = toneStage()

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completeToneTraining(
                    userId = "1001",
                    course = course(),
                    catalog = TrainingStageCatalog(TURN, listOf(stage)),
                    stage = stage,
                    finalQuestion = toneQuestion(),
                    rawPcm =
                        AudioFile(
                            id = "tone-pcm",
                            absolutePath = "/cache/tone.pcm",
                            purpose = AudioFilePurpose.Recording,
                            container = AudioContainer.RawPcm,
                        ),
                    plp = PlpFeatureFile("tone-plp", "/cache/tone.plp", 20),
                ),
            )
            assertEquals(1, api.toneUploadCalls)
            assertEquals(1, api.recordCalls)
            assertEquals(11, api.recordPartId)
            assertEquals(
                "{\"pcm_URL\":\"/lansys/local-media/user-generated/training/1001/1/$TURN/11/tone.pcm\"," +
                    "\"plp_URL\":\"/lansys/local-media/user-generated/training/1001/1/$TURN/11/tone.plp\"}",
                api.recordVoiceUrl,
            )
        }

    @Test
    fun `auditory identification completion uses the same frozen final record contract`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = auditoryIdentificationStage()

            assertEquals(
                TrainingCompletionResult.Success,
                repository.completeAuditoryChoice(
                    userId = "1001",
                    course = course(),
                    catalog = TrainingStageCatalog(TURN, listOf(stage)),
                    stage = stage,
                    finalQuestion = auditoryIdentificationQuestion(page = 4),
                ),
            )
            assertEquals(1, api.recordCalls)
            assertEquals(294, api.recordPartId)
            assertEquals("", api.recordVoiceUrl)
            assertEquals(TURN, api.recordTurn)
            assertEquals(2, api.recordStatus)
        }

    @Test
    fun `auditory completion rejects nonfinal or mismatched templates before networking`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api)
            val stage = auditoryStage()

            assertEquals(
                TrainingCompletionResult.InvalidRequest,
                repository.completeAuditoryChoice(
                    "1001",
                    course(),
                    TrainingStageCatalog(TURN, listOf(stage)),
                    stage,
                    auditoryQuestion(page = 1),
                ),
            )
            assertEquals(0, api.recordCalls)
        }

    @Test
    fun `auditory completion maps backend rejection and timeout`() =
        runTest {
            val api = FakeTrainingApi()
            val repository = DefaultTrainingRepository(api, timeoutMillis = 10)
            val stage = auditoryStage()
            val catalog = TrainingStageCatalog(TURN, listOf(stage))

            api.recordResponse = TrainingRecordResponse(result = "failed")
            assertEquals(
                TrainingCompletionResult.InvalidResponse,
                repository.completeAuditoryChoice(
                    "1001",
                    course(),
                    catalog,
                    stage,
                    auditoryQuestion(page = 2),
                ),
            )

            api.waitForever = true
            assertEquals(
                TrainingCompletionResult.Failure(AppError.Timeout),
                repository.completeAuditoryChoice(
                    "1001",
                    course(),
                    catalog,
                    stage,
                    auditoryQuestion(page = 2),
                ),
            )
            assertEquals(2, api.recordCalls)
        }

    private fun course() =
        TrainingCourse(
            id = 1,
            templateId = 6,
            title = "课程",
            imageUrl = "https://emotionannotation.siat.ac.cn/course.png",
            learnedStageCount = 0,
            totalStageCount = 1,
        )

    private fun ownedCourse(
        id: Int,
        templateId: Int,
    ) = OwnedCourseDto(
        id = id,
        templateId = templateId,
        title = "课程$id",
        imageUrl = "https://emotionannotation.siat.ac.cn/course.png",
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

    private fun auditoryStage() =
        TrainingStage(
            id = 17,
            title = "听觉分辨",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 2,
            template = StageTemplate.AuditoryDiscrimination,
            lastCompletedAt = "",
        )

    private fun auditoryQuestion(page: Int) =
        TrainingQuestion(
            partId = 190 + page,
            page = page,
            totalPages = 2,
            template = StageTemplate.AuditoryDiscrimination,
            content =
                TrainingQuestionContent.Choice(
                    promptAudioUrl = "",
                    options =
                        listOf(
                            TrainingChoiceOption(0, "一", "https://emotionannotation.siat.ac.cn/one.png", "", null),
                            TrainingChoiceOption(1, "二", "https://emotionannotation.siat.ac.cn/two.png", "", null),
                        ),
                ),
        )

    private fun auditoryIdentificationStage() =
        TrainingStage(
            id = 18,
            title = "听觉辨识",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 4,
            template = StageTemplate.AuditoryIdentification,
            lastCompletedAt = "",
        )

    private fun auditoryIdentificationQuestion(page: Int) =
        TrainingQuestion(
            partId = 290 + page,
            page = page,
            totalPages = 4,
            template = StageTemplate.AuditoryIdentification,
            content =
                TrainingQuestionContent.Choice(
                    promptAudioUrl = "https://emotionannotation.siat.ac.cn/prompt.mp3",
                    options =
                        listOf(
                            TrainingChoiceOption(0, "坡", "https://emotionannotation.siat.ac.cn/po.png", "", false),
                            TrainingChoiceOption(1, "趴", "https://emotionannotation.siat.ac.cn/pa.png", "", true),
                        ),
                ),
        )

    private fun breathStage() =
        TrainingStage(
            id = 19,
            title = "呼吸训练",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 2,
            template = StageTemplate.BreathTraining,
            lastCompletedAt = "",
        )

    private fun breathQuestion(page: Int) =
        TrainingQuestion(
            partId = 390 + page,
            page = page,
            totalPages = 2,
            template = StageTemplate.BreathTraining,
            content =
                TrainingQuestionContent.Guided(
                    title = "吹灭蜡烛",
                    instruction = "",
                    imageUrl = "",
                    posterUrl = "https://emotionannotation.siat.ac.cn/poster.png",
                    animationUrl = "https://emotionannotation.siat.ac.cn/action.webm",
                    exampleAudioUrl = "https://emotionannotation.siat.ac.cn/prompt.mp3",
                    successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                    failedAudioUrl = "",
                ),
        )

    private fun durationStage() =
        TrainingStage(
            id = 21,
            title = "音长训练",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 1,
            template = StageTemplate.DurationTraining,
            lastCompletedAt = "",
        )

    private fun durationQuestion() =
        TrainingQuestion(
            partId = 473,
            page = 1,
            totalPages = 1,
            template = StageTemplate.DurationTraining,
            content =
                TrainingQuestionContent.Guided(
                    title = "请尽可能持续发音/a:/",
                    instruction = "",
                    imageUrl = "",
                    posterUrl = "https://emotionannotation.siat.ac.cn/tree.png",
                    animationUrl = "https://emotionannotation.siat.ac.cn/tree.webm",
                    exampleAudioUrl = "https://emotionannotation.siat.ac.cn/a.mp3",
                    successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                    failedAudioUrl = "",
                    guideAudioUrl = "https://emotionannotation.siat.ac.cn/a-5.mp3",
                ),
        )

    private fun pitchStage() =
        TrainingStage(
            id = 9002,
            title = "音高控制训练",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 1,
            template = StageTemplate.PitchControl,
            lastCompletedAt = "",
        )

    private fun pitchQuestion() =
        TrainingQuestion(
            partId = 9002,
            page = 1,
            totalPages = 1,
            template = StageTemplate.PitchControl,
            content =
                TrainingQuestionContent.Guided(
                    title = "点击录音按钮并发音ba，点击图片播放标准音",
                    instruction = "",
                    imageUrl = "",
                    posterUrl = "https://emotionannotation.siat.ac.cn/pitch.png",
                    animationUrl = "https://emotionannotation.siat.ac.cn/pitch.webm",
                    exampleAudioUrl = "https://emotionannotation.siat.ac.cn/prompt.mp3",
                    successAudioUrl = "",
                    failedAudioUrl = "",
                    guideAudioUrl = "https://emotionannotation.siat.ac.cn/guide.mp3",
                ),
        )

    private fun newBreathOneStage() =
        TrainingStage(
            id = 9001,
            title = "呼吸训练",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 1,
            template = StageTemplate.NewBreathOneTraining,
            lastCompletedAt = "",
        )

    private fun newBreathOneQuestion() =
        TrainingQuestion(
            partId = 9001,
            page = 1,
            totalPages = 1,
            template = StageTemplate.NewBreathOneTraining,
            content =
                TrainingQuestionContent.Guided(
                    title = "点击图片，根据视频指导开始动作",
                    instruction = "全身放松，一手放腹",
                    imageUrl = "",
                    posterUrl = "https://emotionannotation.siat.ac.cn/poster.png",
                    animationUrl = "https://emotionannotation.siat.ac.cn/guide.mp4",
                    exampleAudioUrl = "",
                    successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                    failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                ),
        )

    private fun newBreathTwoStage() =
        TrainingStage(
            id = 26,
            title = "深呼吸训练",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 2,
            template = StageTemplate.NewBreathTwoTraining,
            lastCompletedAt = "",
        )

    private fun newBreathTwoQuestion() =
        TrainingQuestion(
            partId = 86,
            page = 2,
            totalPages = 2,
            template = StageTemplate.NewBreathTwoTraining,
            content =
                TrainingQuestionContent.Guided(
                    title = "点击图片，根据视频指导开始动作",
                    instruction = "全身放松，一手按腹",
                    imageUrl = "",
                    posterUrl = "https://emotionannotation.siat.ac.cn/deep-two.png",
                    animationUrl = "https://emotionannotation.siat.ac.cn/deep-one-hand.mp4",
                    exampleAudioUrl = "",
                    successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                    failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                ),
        )

    private fun pronounceStage() =
        TrainingStage(
            id = 20,
            title = "发音训练",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 4,
            template = StageTemplate.PronounceTraining,
            lastCompletedAt = "",
        )

    private fun pronounceQuestion() =
        TrainingQuestion(
            partId = 72,
            page = 4,
            totalPages = 4,
            template = StageTemplate.PronounceTraining,
            content =
                TrainingQuestionContent.Guided(
                    title = "bà",
                    instruction = "发音指导",
                    imageUrl = "https://emotionannotation.siat.ac.cn/ba4.png",
                    posterUrl = "https://emotionannotation.siat.ac.cn/preview.png",
                    animationUrl = "https://emotionannotation.siat.ac.cn/ba4.webm",
                    exampleAudioUrl = "",
                    successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                    failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                ),
        )

    private fun syllableStage() =
        TrainingStage(
            id = 6,
            title = "音节发音训练",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 4,
            template = StageTemplate.SyllablePronunciation,
            lastCompletedAt = "",
        )

    private fun syllableQuestion() =
        TrainingQuestion(
            partId = 15,
            page = 4,
            totalPages = 4,
            template = StageTemplate.SyllablePronunciation,
            content =
                TrainingQuestionContent.Guided(
                    title = "pō",
                    instruction = "坡：双唇闭合后送气发音。",
                    imageUrl = "https://emotionannotation.siat.ac.cn/po.png",
                    posterUrl = "https://emotionannotation.siat.ac.cn/preview.png",
                    animationUrl = "https://emotionannotation.siat.ac.cn/po.webm",
                    exampleAudioUrl = "",
                    successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                    failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                ),
        )

    private fun wordStage() =
        TrainingStage(
            id = 7,
            title = "词语学习",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 4,
            template = StageTemplate.WordLearning,
            lastCompletedAt = "",
        )

    private fun wordQuestion() =
        TrainingQuestion(
            partId = 20,
            page = 4,
            totalPages = 4,
            template = StageTemplate.WordLearning,
            content =
                TrainingQuestionContent.Guided(
                    title = "点击录音按钮，朗读图片右侧词语",
                    instruction = "pō shuǐ\n泼 水",
                    imageUrl = "https://emotionannotation.siat.ac.cn/poshui.png",
                    posterUrl = "",
                    animationUrl = "https://emotionannotation.siat.ac.cn/word.webm",
                    exampleAudioUrl = "https://emotionannotation.siat.ac.cn/poshui.mp3",
                    successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                    failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                ),
        )

    private fun toneStage() =
        TrainingStage(
            id = 5,
            title = "声调训练",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 4,
            template = StageTemplate.ToneTraining,
            lastCompletedAt = "",
        )

    private fun toneQuestion() =
        TrainingQuestion(
            partId = 11,
            page = 4,
            totalPages = 4,
            template = StageTemplate.ToneTraining,
            content =
                TrainingQuestionContent.Guided(
                    title = "按照拼音提示发音",
                    instruction = "",
                    imageUrl = "",
                    posterUrl = "https://emotionannotation.siat.ac.cn/tone.png",
                    animationUrl = "https://emotionannotation.siat.ac.cn/tone.webm",
                    exampleAudioUrl = "https://emotionannotation.siat.ac.cn/tone.mp3",
                    successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                    failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                ),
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
    var questionCalls = 0
    var recordCalls = 0
    var toneUploadCalls = 0
    var userId: String? = null
    var roleType: String? = null
    var courseId: Int? = null
    var templateId: Int? = null
    var recordResponse = TrainingRecordResponse(result = "success")
    var recordUserId: String? = null
    var recordCourseId: Int? = null
    var recordPartId: Int? = null
    var recordVoiceUrl: String? = null
    var recordTurn: String? = null
    var recordStatus: Int? = null
    private val toneUploadBasePath =
        "/lansys/local-media/user-generated/training/1001/1/123e4567-e89b-12d3-a456-426614174000/11"
    var toneUploadResponse =
        ToneFeatureUploadResponse(
            result = "success",
            pcmUrl = "$toneUploadBasePath/tone.pcm",
            plpUrl = "$toneUploadBasePath/tone.plp",
        )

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
    ): TrainingPartResponse {
        questionCalls += 1
        return TrainingPartResponse(result = "success", parts = emptyList())
    }

    override suspend fun recordTraining(
        userId: String,
        courseId: Int,
        partId: Int,
        voiceUrl: String,
        turn: String,
        status: Int,
    ): TrainingRecordResponse {
        recordCalls += 1
        recordUserId = userId
        recordCourseId = courseId
        recordPartId = partId
        recordVoiceUrl = voiceUrl
        recordTurn = turn
        recordStatus = status
        if (waitForever) awaitCancellation()
        failure?.let { throw it }
        return recordResponse
    }

    override suspend fun uploadToneFeatures(
        userId: RequestBody,
        courseId: RequestBody,
        partId: RequestBody,
        turn: RequestBody,
        pcm: MultipartBody.Part,
        plp: MultipartBody.Part,
    ): ToneFeatureUploadResponse {
        toneUploadCalls += 1
        if (waitForever) awaitCancellation()
        failure?.let { throw it }
        return toneUploadResponse
    }
}

private fun httpException(statusCode: Int): HttpException =
    HttpException(Response.error<Unit>(statusCode, "error".toResponseBody()))
