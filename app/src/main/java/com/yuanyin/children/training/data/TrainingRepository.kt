package com.yuanyin.children.training.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.analysis.PlpFeatureFile
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import com.yuanyin.children.core.network.networkCall
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.core.stage.StageTemplateFamily
import com.yuanyin.children.core.stage.StageTemplateRegistry
import com.yuanyin.children.core.stage.StageTemplateResolution
import com.yuanyin.children.training.model.SpokenExercise
import com.yuanyin.children.training.model.TrainingChoiceFeedback
import com.yuanyin.children.training.model.TrainingChoiceOption
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingFeedbackMedia
import com.yuanyin.children.training.model.TrainingQuestion
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URI
import java.text.Normalizer
import java.util.Locale
import java.util.UUID

interface TrainingRepository {
    suspend fun getOwnedCourses(
        userId: String,
        userMode: UserMode,
    ): TrainingCourseListResult

    suspend fun getStages(
        userId: String,
        course: TrainingCourse,
    ): TrainingStageListResult

    suspend fun getQuestion(
        userId: String,
        course: TrainingCourse,
        stage: TrainingStage,
        page: Int,
    ): TrainingQuestionResult

    suspend fun completeAuditoryChoice(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult

    suspend fun completeBreathTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult

    suspend fun completeDurationTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult

    suspend fun completePitchControlTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult

    suspend fun completeNewBreathOneTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult

    suspend fun completeNewBreathTwoTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult

    suspend fun completePronounceTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult

    suspend fun completeSyllablePronunciationTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult

    suspend fun completeWordLearning(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult

    suspend fun completeToneTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
        rawPcm: AudioFile,
        plp: PlpFeatureFile,
    ): TrainingCompletionResult
}

sealed interface TrainingCourseListResult {
    data class Success(
        val courses: List<TrainingCourse>,
    ) : TrainingCourseListResult

    data object Empty : TrainingCourseListResult

    data object InvalidResponse : TrainingCourseListResult

    data class Failure(
        val error: AppError,
    ) : TrainingCourseListResult
}

sealed interface TrainingStageListResult {
    data class Success(
        val catalog: TrainingStageCatalog,
    ) : TrainingStageListResult

    data class UnsupportedTemplates(
        val backendNames: Set<String>,
    ) : TrainingStageListResult

    data object InvalidResponse : TrainingStageListResult

    data class Failure(
        val error: AppError,
    ) : TrainingStageListResult
}

sealed interface TrainingQuestionResult {
    data class Success(
        val question: TrainingQuestion,
    ) : TrainingQuestionResult

    data object Empty : TrainingQuestionResult

    data object InvalidResponse : TrainingQuestionResult

    data class Failure(
        val error: AppError,
    ) : TrainingQuestionResult
}

sealed interface TrainingCompletionResult {
    data object Success : TrainingCompletionResult

    data object InvalidRequest : TrainingCompletionResult

    data object InvalidResponse : TrainingCompletionResult

    data class Failure(
        val error: AppError,
    ) : TrainingCompletionResult
}

class DefaultTrainingRepository(
    private val api: TrainingApi,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val json: Json = Json { ignoreUnknownKeys = false },
) : TrainingRepository {
    override suspend fun getOwnedCourses(
        userId: String,
        userMode: UserMode,
    ): TrainingCourseListResult {
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { api.getOwnedCourses(userId, userMode.apiValue) }
            } ?: return TrainingCourseListResult.Failure(AppError.Timeout)
        return when (result) {
            is NetworkResult.Success -> result.value.toResult(userMode)
            is NetworkResult.Failure -> TrainingCourseListResult.Failure(result.error)
        }
    }

    override suspend fun getStages(
        userId: String,
        course: TrainingCourse,
    ): TrainingStageListResult {
        if (!TrainingCourseExposurePolicy.isCourseRoutable(course)) {
            return TrainingStageListResult.InvalidResponse
        }
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { api.getStages(userId, course.id, course.templateId) }
            } ?: return TrainingStageListResult.Failure(AppError.Timeout)
        return when (result) {
            is NetworkResult.Success -> result.value.toResult(course)
            is NetworkResult.Failure -> TrainingStageListResult.Failure(result.error)
        }
    }

    override suspend fun getQuestion(
        userId: String,
        course: TrainingCourse,
        stage: TrainingStage,
        page: Int,
    ): TrainingQuestionResult {
        if (
            !TrainingCourseExposurePolicy.isStageRoutable(
                course,
                stage.id,
                stage.template,
                stage.totalParts,
            ) ||
            !stage.isUnlocked ||
            stage.totalParts == 0 ||
            page !in 1..stage.totalParts
        ) {
            return TrainingQuestionResult.InvalidResponse
        }
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { api.getQuestion(userId, course.id, stage.id, page) }
            } ?: return TrainingQuestionResult.Failure(AppError.Timeout)
        return when (result) {
            is NetworkResult.Success -> result.value.toResult(course, stage, page)
            is NetworkResult.Failure -> TrainingQuestionResult.Failure(result.error)
        }
    }

    override suspend fun completeAuditoryChoice(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        if (stage.template !in AUDITORY_CHOICE_TEMPLATES) return TrainingCompletionResult.InvalidRequest
        return completeWithoutVoice(userId, course, catalog, stage, finalQuestion)
    }

    override suspend fun completeBreathTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        if (stage.template != StageTemplate.BreathTraining) return TrainingCompletionResult.InvalidRequest
        return completeWithoutVoice(userId, course, catalog, stage, finalQuestion)
    }

    override suspend fun completeDurationTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        if (stage.template != StageTemplate.DurationTraining) return TrainingCompletionResult.InvalidRequest
        return completeWithoutVoice(userId, course, catalog, stage, finalQuestion)
    }

    override suspend fun completePitchControlTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        if (stage.template != StageTemplate.PitchControl) return TrainingCompletionResult.InvalidRequest
        return completeWithoutVoice(userId, course, catalog, stage, finalQuestion)
    }

    override suspend fun completeNewBreathOneTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        if (stage.template != StageTemplate.NewBreathOneTraining) {
            return TrainingCompletionResult.InvalidRequest
        }
        return completeWithoutVoice(userId, course, catalog, stage, finalQuestion)
    }

    override suspend fun completeNewBreathTwoTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        if (stage.template != StageTemplate.NewBreathTwoTraining) {
            return TrainingCompletionResult.InvalidRequest
        }
        return completeWithoutVoice(userId, course, catalog, stage, finalQuestion)
    }

    override suspend fun completePronounceTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        if (stage.template != StageTemplate.PronounceTraining) {
            return TrainingCompletionResult.InvalidRequest
        }
        return completeWithoutVoice(userId, course, catalog, stage, finalQuestion)
    }

    override suspend fun completeSyllablePronunciationTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        if (stage.template != StageTemplate.SyllablePronunciation) {
            return TrainingCompletionResult.InvalidRequest
        }
        return completeWithoutVoice(userId, course, catalog, stage, finalQuestion)
    }

    override suspend fun completeWordLearning(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        if (stage.template != StageTemplate.WordLearning) {
            return TrainingCompletionResult.InvalidRequest
        }
        return completeWithoutVoice(userId, course, catalog, stage, finalQuestion)
    }

    override suspend fun completeToneTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
        rawPcm: AudioFile,
        plp: PlpFeatureFile,
    ): TrainingCompletionResult {
        if (
            stage.template != StageTemplate.ToneTraining ||
            rawPcm.purpose != AudioFilePurpose.Recording ||
            rawPcm.container != AudioContainer.RawPcm ||
            !validCompletionRequest(course, catalog, stage, finalQuestion)
        ) {
            return TrainingCompletionResult.InvalidRequest
        }
        val upload =
            withTimeoutOrNull(TONE_UPLOAD_TIMEOUT_MILLIS) {
                networkCall {
                    api.uploadToneFeatures(
                        userId = userId.toRequestBody(TEXT_MEDIA_TYPE),
                        courseId = course.id.toString().toRequestBody(TEXT_MEDIA_TYPE),
                        partId = finalQuestion.partId.toString().toRequestBody(TEXT_MEDIA_TYPE),
                        turn = catalog.turn.toRequestBody(TEXT_MEDIA_TYPE),
                        pcm =
                            MultipartBody.Part.createFormData(
                                "pcm",
                                "tone.pcm",
                                File(rawPcm.absolutePath).asRequestBody(BINARY_MEDIA_TYPE),
                            ),
                        plp =
                            MultipartBody.Part.createFormData(
                                "plp",
                                "tone.plp",
                                File(plp.absolutePath).asRequestBody(BINARY_MEDIA_TYPE),
                            ),
                    )
                }
            } ?: return TrainingCompletionResult.Failure(AppError.Timeout)
        val response =
            when (upload) {
                is NetworkResult.Failure -> return TrainingCompletionResult.Failure(upload.error)
                is NetworkResult.Success -> upload.value
            }
        if (response.result != "success") return TrainingCompletionResult.InvalidResponse
        val expectedPrefix =
            "/lansys/local-media/user-generated/training/$userId/${course.id}/${catalog.turn}/${finalQuestion.partId}/"
        val pcmUrl =
            response.pcmUrl?.approvedToneFeatureUrl(expectedPrefix, ".pcm")
                ?: return TrainingCompletionResult.InvalidResponse
        val plpUrl =
            response.plpUrl?.approvedToneFeatureUrl(expectedPrefix, ".plp")
                ?: return TrainingCompletionResult.InvalidResponse
        val voiceUrl =
            json.encodeToString(
                JsonObject.serializer(),
                buildJsonObject {
                    put("pcm_URL", pcmUrl)
                    put("plp_URL", plpUrl)
                },
            )
        return recordCompletion(userId, course, catalog, finalQuestion, voiceUrl)
    }

    private suspend fun completeWithoutVoice(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        if (!validCompletionRequest(course, catalog, stage, finalQuestion)) {
            return TrainingCompletionResult.InvalidRequest
        }
        return recordCompletion(userId, course, catalog, finalQuestion, "")
    }

    private fun validCompletionRequest(
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): Boolean =
        TrainingCourseExposurePolicy.isPartRoutable(
            course,
            stage.id,
            stage.template,
            stage.totalParts,
            finalQuestion.partId,
        ) &&
            finalQuestion.template == stage.template &&
            finalQuestion.page == stage.totalParts &&
            finalQuestion.totalPages == stage.totalParts &&
            catalog.stages.any { it.id == stage.id } &&
            catalog.turn.isUuid()

    private suspend fun recordCompletion(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        finalQuestion: TrainingQuestion,
        voiceUrl: String,
    ): TrainingCompletionResult {
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall {
                    api.recordTraining(
                        userId = userId,
                        courseId = course.id,
                        partId = finalQuestion.partId,
                        voiceUrl = voiceUrl,
                        turn = catalog.turn,
                        status = AUDITORY_CHOICE_COMPLETE_STATUS,
                    )
                }
            } ?: return TrainingCompletionResult.Failure(AppError.Timeout)
        return when (result) {
            is NetworkResult.Success ->
                if (result.value.result == "success") {
                    TrainingCompletionResult.Success
                } else {
                    TrainingCompletionResult.InvalidResponse
                }
            is NetworkResult.Failure -> TrainingCompletionResult.Failure(result.error)
        }
    }

    private fun OwnedCourseListResponse.toResult(userMode: UserMode): TrainingCourseListResult {
        if (result != "success" || courses == null) return TrainingCourseListResult.InvalidResponse
        if (courses.isEmpty()) return TrainingCourseListResult.Empty
        val mapped =
            courses.mapNotNull { course ->
                when (TrainingCourseExposurePolicy.classify(userMode, course.id, course.templateId)) {
                    TrainingCourseExposure.Visible ->
                        course.toModel() ?: return TrainingCourseListResult.InvalidResponse
                    TrainingCourseExposure.Hidden -> null
                    TrainingCourseExposure.Invalid -> return TrainingCourseListResult.InvalidResponse
                }
            }
        if (mapped.isEmpty()) return TrainingCourseListResult.Empty
        if (mapped.distinctBy(TrainingCourse::id).size != mapped.size) {
            return TrainingCourseListResult.InvalidResponse
        }
        return TrainingCourseListResult.Success(mapped)
    }

    private fun OwnedCourseDto.toModel(): TrainingCourse? {
        val courseId = id ?: return null
        val courseTemplateId = templateId ?: return null
        val courseTitle = title?.takeIf(String::isNotBlank) ?: return null
        val learned = learnedStageCount ?: return null
        val total = totalStageCount ?: return null
        if (courseId <= 0 || courseTemplateId <= 0 || learned < 0 || total < 0) return null
        val approvedImage = imageUrl.orEmpty().approvedInternalMediaUrlOrNull() ?: return null
        return TrainingCourse(
            id = courseId,
            templateId = courseTemplateId,
            title = courseTitle,
            imageUrl = approvedImage,
            learnedStageCount = minOf(learned, total),
            totalStageCount = total,
        )
    }

    private fun TrainingStageListResponse.toResult(course: TrainingCourse): TrainingStageListResult {
        if (result != "success" || courses == null || turn == null || !turn.isUuid()) {
            return TrainingStageListResult.InvalidResponse
        }
        val unsupported =
            courses
                .mapNotNull { dto ->
                    when (val resolution = StageTemplateRegistry.resolve(dto.backendTemplateName)) {
                        is StageTemplateResolution.Unsupported -> resolution.backendName
                        is StageTemplateResolution.Supported ->
                            dto.backendTemplateName.takeIf {
                                resolution.template.family != StageTemplateFamily.Training ||
                                    !TrainingCourseExposurePolicy.isStageRoutable(
                                        course,
                                        dto.id,
                                        resolution.template,
                                        dto.totalParts,
                                    )
                            }
                    }
                }.toSet()
        if (unsupported.isNotEmpty()) return TrainingStageListResult.UnsupportedTemplates(unsupported)

        val mapped =
            courses.mapIndexed { index, dto ->
                dto.toModel(firstStage = index == 0) ?: return TrainingStageListResult.InvalidResponse
            }
        if (mapped.distinctBy(TrainingStage::id).size != mapped.size) {
            return TrainingStageListResult.InvalidResponse
        }
        return TrainingStageListResult.Success(TrainingStageCatalog(turn, mapped))
    }

    private fun TrainingStageDto.toModel(firstStage: Boolean): TrainingStage? {
        val stageId = id ?: return null
        val stageTitle = title?.takeIf(String::isNotBlank) ?: return null
        val times = learnedTimes ?: return null
        val stageStatus = status ?: return null
        val parts = totalParts ?: return null
        if (stageId <= 0 || times < 0 || stageStatus !in 0..1 || parts < 0) return null
        val resolution =
            StageTemplateRegistry.resolve(backendTemplateName) as? StageTemplateResolution.Supported ?: return null
        if (resolution.template.family != StageTemplateFamily.Training) return null
        return TrainingStage(
            id = stageId,
            title = stageTitle,
            learnedTimes = times,
            isUnlocked = firstStage || stageStatus == 1,
            totalParts = parts,
            template = resolution.template,
            lastCompletedAt = lastCompletedAt.orEmpty(),
        )
    }

    private fun TrainingPartResponse.toResult(
        course: TrainingCourse,
        stage: TrainingStage,
        page: Int,
    ): TrainingQuestionResult {
        if (result != "success" || parts == null) return TrainingQuestionResult.InvalidResponse
        if (parts.isEmpty()) return TrainingQuestionResult.Empty
        if (parts.size != 1) return TrainingQuestionResult.InvalidResponse
        val dto = parts.single()
        val partId = dto.id?.takeIf { it > 0 } ?: return TrainingQuestionResult.InvalidResponse
        if (
            !TrainingCourseExposurePolicy.isPartRoutable(
                course,
                stage.id,
                stage.template,
                stage.totalParts,
                partId,
            )
        ) {
            return TrainingQuestionResult.InvalidResponse
        }
        val data = dto.data ?: return TrainingQuestionResult.InvalidResponse
        val content =
            if (data.isEmpty()) {
                sharedBreathingLesson(course, stage, page, partId)
            } else {
                val root =
                    runCatching { json.parseToJsonElement(data) as? JsonObject }
                        .getOrNull() ?: return TrainingQuestionResult.InvalidResponse
                when (val exercise = TrainingCourseExposurePolicy.spokenExercise(course, stage.id)) {
                    null -> root.toQuestionContent(stage.template)
                    else -> root.spokenContent(exercise)
                }
            } ?: return TrainingQuestionResult.InvalidResponse
        return TrainingQuestionResult.Success(
            TrainingQuestion(
                partId,
                page,
                stage.totalParts,
                stage.template,
                content.correctLessonText(course, stage, partId),
            ),
        )
    }

    private fun JsonObject.spokenContent(exercise: SpokenExercise): TrainingQuestionContent.Spoken? {
        val text = text("text")?.cleanMarkup().orEmpty()
        val title = text("title")?.cleanMarkup().orEmpty()
        return when (exercise) {
            SpokenExercise.Strength -> {
                val instruction = "点击录音按钮并以舒适音量持续发 /a/。"
                if (text != "请尽可能持续发音/a:/" && text != instruction) return null
                TrainingQuestionContent.Spoken(exercise, "/a/", instruction)
            }
            SpokenExercise.Sentence -> {
                val instruction = "点击录音按钮，朗读完整句子。"
                val sentence =
                    when {
                        title == instruction && text.isNotBlank() -> text
                        title == "点击录音按钮，朗读图片右侧词语" && text == "mā ma\n妈 妈" -> "今天天气很好。"
                        else -> return null
                    }
                TrainingQuestionContent.Spoken(exercise, sentence, instruction)
            }
            SpokenExercise.Rotation -> {
                if (this["rotation_training"] != JsonPrimitive(true)) return null
                val phrase = text("picture_text")?.cleanMarkup()?.takeIf(String::isNotBlank) ?: return null
                val instruction = text("txt_url")?.cleanMarkup()?.takeIf(String::isNotBlank) ?: return null
                TrainingQuestionContent.Spoken(exercise, phrase, instruction)
            }
        }
    }

    private fun JsonObject.toQuestionContent(
        template: com.yuanyin.children.core.stage.StageTemplate,
    ): TrainingQuestionContent? =
        when (template) {
            com.yuanyin.children.core.stage.StageTemplate.AuditoryDiscrimination ->
                choiceContent(withIdentificationFeedback = false)
            com.yuanyin.children.core.stage.StageTemplate.AuditoryIdentification ->
                choiceContent(withIdentificationFeedback = true)
            com.yuanyin.children.core.stage.StageTemplate.BreathTraining,
            com.yuanyin.children.core.stage.StageTemplate.DurationTraining,
            com.yuanyin.children.core.stage.StageTemplate.PitchControl,
            -> guidedContent(template, titleKey = "text", instructionKey = null)
            com.yuanyin.children.core.stage.StageTemplate.NewBreathOneTraining,
            com.yuanyin.children.core.stage.StageTemplate.NewBreathTwoTraining,
            com.yuanyin.children.core.stage.StageTemplate.PronounceTraining,
            com.yuanyin.children.core.stage.StageTemplate.SyllablePronunciation,
            -> guidedContent(template, titleKey = "picture_text", instructionKey = "txt_url")
            com.yuanyin.children.core.stage.StageTemplate.ToneTraining ->
                guidedContent(template, titleKey = "title", instructionKey = null)
            com.yuanyin.children.core.stage.StageTemplate.WordLearning ->
                guidedContent(template, titleKey = "title", instructionKey = "text")
            else -> null
        }

    private fun JsonObject.choiceContent(withIdentificationFeedback: Boolean): TrainingQuestionContent.Choice? {
        val optionsJson = this["content"] as? JsonArray ?: return null
        val promptAudio = media("audiourl", required = withIdentificationFeedback) ?: return null
        val options =
            optionsJson.map { element ->
                val item = element as? JsonObject ?: return null
                val id = item.int("ID") ?: return null
                val label = item.text("text")?.cleanMarkup()?.takeIf(String::isNotBlank) ?: return null
                val image = item.media("picture_url", required = true) ?: return null
                val answer =
                    if (withIdentificationFeedback) {
                        when (item.text("feed_back")) {
                            "success" -> true
                            "failed" -> false
                            else -> return null
                        }
                    } else {
                        null
                    }
                val explicitAudio = item.media("sound_url", required = false) ?: return null
                val audio =
                    when {
                        explicitAudio.isNotBlank() -> explicitAudio
                        answer == true -> promptAudio
                        withIdentificationFeedback -> image.withMp3ExtensionOrNull(label) ?: return null
                        else -> ""
                    }
                TrainingChoiceOption(id, label, image, audio, answer)
            }
        if (options.map(TrainingChoiceOption::id).distinct().size != options.size) return null
        val feedback = if (withIdentificationFeedback) feedback() ?: return null else null
        return runCatching { TrainingQuestionContent.Choice(promptAudio, options, feedback) }.getOrNull()
    }

    private fun JsonObject.feedback(): TrainingChoiceFeedback? {
        val root = this["feed_back"] as? JsonObject ?: return null

        fun JsonObject.mediaSet(): TrainingFeedbackMedia? {
            val audio = media("sound_url", required = true) ?: return null
            val image = media("picture_url", required = true) ?: return null
            val poster = media("poster_url", required = false) ?: return null
            return TrainingFeedbackMedia(audio, image, poster)
        }
        val success = (root["success"] as? JsonObject)?.mediaSet() ?: return null
        val failed = (root["failed"] as? JsonObject)?.mediaSet() ?: return null
        return TrainingChoiceFeedback(success, failed)
    }

    private fun JsonObject.guidedContent(
        template: StageTemplate,
        titleKey: String,
        instructionKey: String?,
    ): TrainingQuestionContent.Guided? {
        val title = text(titleKey)?.cleanMarkup().orEmpty()
        val instruction = instructionKey?.let { text(it) }?.cleanMarkup().orEmpty()
        val image = media("picture_url", required = false) ?: return null
        val poster = media("poster_url", required = false) ?: return null
        val animation = media("animation_url", required = true) ?: return null
        val repeatAudio = media("repeat_soundurl", required = false) ?: return null
        val fallbackAudio = media("sound_url", required = false) ?: return null
        val explicitSuccess =
            (media("success", required = false) ?: return null).ifBlank {
                media("success_sound", required = false) ?: return null
            }
        val failed = media("failed", required = false) ?: return null
        return runCatching {
            TrainingQuestionContent.Guided(
                title = title,
                instruction = instruction,
                imageUrl = image,
                posterUrl = poster,
                animationUrl = animation,
                exampleAudioUrl =
                    if (
                        template == StageTemplate.BreathTraining ||
                        template == StageTemplate.DurationTraining ||
                        template == StageTemplate.PitchControl ||
                        template == StageTemplate.ToneTraining
                    ) {
                        fallbackAudio
                    } else {
                        repeatAudio.ifBlank { fallbackAudio }
                    },
                successAudioUrl =
                    if (template == StageTemplate.BreathTraining) {
                        ""
                    } else {
                        explicitSuccess
                    },
                failedAudioUrl = failed,
                guideAudioUrl = repeatAudio,
            )
        }.getOrNull()
    }

    private fun JsonObject.text(key: String): String? {
        val value = this[key] as? JsonPrimitive ?: return null
        return value.contentOrNull.takeIf { value.isString }
    }

    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.media(
        key: String,
        required: Boolean,
    ): String? {
        val raw = text(key)
        if (raw.isNullOrBlank()) return if (required) null else ""
        return raw.trim().approvedInternalMediaUrlOrNull()
    }

    private fun String.cleanMarkup(): String =
        replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("<[^>]+>"), "")
            .trim()

    private fun String.withMp3ExtensionOrNull(label: String): String? {
        val uri = runCatching { URI(this) }.getOrNull() ?: return null
        val path = uri.path ?: return null
        // These two distractors have alternate artwork with no matching MP3. Use the same
        // pronunciation served for that label when it is the correct answer in the same lesson.
        val courseMedia = "/lansys/local-media/course/"
        if (path == "${courseMedia}standard/once/listening/listening_option_bi.png" && label == "笔(bǐ)") {
            return "${courseMedia}standard/once/listening/bi.mp3".approvedInternalMediaUrlOrNull()
        }
        if (path == "${courseMedia}standard/first/listening/pa.png" && label == "爬(pá)") {
            return "${courseMedia}beginner/first/listening/pa2.mp3".approvedInternalMediaUrlOrNull()
        }
        val extensionStart = path.lastIndexOf('.')
        if (extensionStart <= path.lastIndexOf('/')) return null
        val fileStart = path.lastIndexOf('/') + 1
        val imageStem = path.substring(fileStart, extensionStart)
        val audioStem =
            if (imageStem.all { it.isAsciiLetterDigitOrSeparator() }) {
                imageStem
            } else {
                val pinyin = label.pinyinKeyOrNull() ?: return null
                val prefix = imageStem.substringBeforeLast('_', missingDelimiterValue = "")
                if (prefix.isBlank()) pinyin else "${prefix}_$pinyin"
            }
        val audioPath = path.substring(0, fileStart) + audioStem + ".mp3"
        return runCatching {
            URI(uri.scheme, null, uri.host, uri.port, audioPath, null, null).toString()
        }.getOrNull()?.approvedInternalMediaUrlOrNull()
    }

    private fun String.pinyinKeyOrNull(): String? {
        val pinyin = substringAfterLast('(', missingDelimiterValue = "").substringBefore(')').trim()
        if (pinyin.isBlank()) return null
        return Normalizer
            .normalize(pinyin, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .filter { it in 'a'..'z' || it in '0'..'9' }
            .takeIf(String::isNotBlank)
    }

    private fun Char.isAsciiLetterDigitOrSeparator(): Boolean =
        this in 'a'..'z' || this in 'A'..'Z' || isDigit() || this == '_' || this == '-'

    private fun String.isUuid(): Boolean = runCatching { UUID.fromString(this) }.isSuccess

    private fun String.approvedToneFeatureUrl(
        expectedPrefix: String,
        extension: String,
    ): String? {
        val approved = approvedInternalMediaUrlOrNull() ?: return null
        val uri = runCatching { URI(approved) }.getOrNull() ?: return null
        return uri.path.takeIf {
            it == expectedPrefix + "tone" + extension && uri.query == null && uri.fragment == null
        }
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 5_000L
        const val TONE_UPLOAD_TIMEOUT_MILLIS = 15_000L
        const val AUDITORY_CHOICE_COMPLETE_STATUS = 2
        val BINARY_MEDIA_TYPE = "application/octet-stream".toMediaType()
        val TEXT_MEDIA_TYPE = "text/plain".toMediaType()
        val AUDITORY_CHOICE_TEMPLATES =
            setOf(
                StageTemplate.AuditoryDiscrimination,
                StageTemplate.AuditoryIdentification,
            )
    }
}
