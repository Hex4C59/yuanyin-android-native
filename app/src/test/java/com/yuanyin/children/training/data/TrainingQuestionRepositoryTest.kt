package com.yuanyin.children.training.data

import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingQuestionRepositoryTest {
    @Test
    fun `parses all eleven deployed training template resource families`() =
        runTest {
            val samples =
                mapOf(
                    StageTemplate.AuditoryDiscrimination to
                        """{"content":[{"ID":0,"text":"包(bāo)","picture_url":"/lansys/local-media/bao.png","sound_url":"/lansys/local-media/bao.mp3"},{"ID":1,"text":"拍(pāi)","picture_url":"/lansys/local-media/pai.png","sound_url":"/lansys/local-media/pai.mp3"}]}""",
                    StageTemplate.AuditoryIdentification to IDENTIFICATION,
                    StageTemplate.BreathTraining to guided(text = "吹灭蜡烛"),
                    StageTemplate.DurationTraining to guided(text = "持续发音/a:/"),
                    StageTemplate.PitchControl to guided(text = "发音ba"),
                    StageTemplate.NewBreathOneTraining to elderGuide("腹式呼吸一"),
                    StageTemplate.NewBreathTwoTraining to elderGuide("腹式呼吸二"),
                    StageTemplate.PronounceTraining to pronunciation("i"),
                    StageTemplate.SyllablePronunciation to pronunciation("bǐ"),
                    StageTemplate.ToneTraining to
                        """{"title":"按照拼音提示发音","repeat_soundurl":"/lansys/local-media/guide.mp3","poster_url":"/lansys/local-media/poster.png","animation_url":"/lansys/local-media/one.webm","sound_url":"/lansys/local-media/a.mp3","success":"/lansys/local-media/success.mp3","failed":"/lansys/local-media/failed.mp3"}""",
                    StageTemplate.WordLearning to
                        """{"title":"朗读词语","text":"bà ba<br>爸 爸","picture_url":"/lansys/local-media/baba.png","poster_url":"/lansys/local-media/poster.png","animation_url":"/lansys/local-media/word.webm","sound_url":"/lansys/local-media/baba.mp3","success":"/lansys/local-media/success.mp3","failed":"/lansys/local-media/failed.mp3"}""",
                )
            val api = QuestionApi()
            val repository = DefaultTrainingRepository(api)

            samples.forEach { (template, payload) ->
                api.response = response(payload)
                val result = repository.getQuestion("1001", COURSE, stage(template), 1)
                val question = expect<TrainingQuestionResult.Success>(result).question
                assertEquals(template, question.template)
                assertEquals(1, question.page)
                if (template == StageTemplate.AuditoryDiscrimination ||
                    template == StageTemplate.AuditoryIdentification
                ) {
                    expect<TrainingQuestionContent.Choice>(question.content)
                } else {
                    expect<TrainingQuestionContent.Guided>(question.content)
                }
            }
        }

    @Test
    fun `normalizes media and markup at repository boundary`() =
        runTest {
            val api = QuestionApi(response = response(IDENTIFICATION))
            val repository = DefaultTrainingRepository(api)
            val choice =
                expect<TrainingQuestionContent.Choice>(
                    expect<TrainingQuestionResult.Success>(
                        repository.getQuestion("1001", COURSE, stage(StageTemplate.AuditoryIdentification), 1),
                    ).question.content,
                )

            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/prompt.mp3", choice.promptAudioUrl)
            assertEquals(listOf(false, true), choice.options.map { it.isCorrect })
            assertEquals(
                listOf(
                    "https://emotionannotation.siat.ac.cn/lansys/local-media/child_course_once_tingbian_bi.mp3",
                    "https://emotionannotation.siat.ac.cn/lansys/local-media/prompt.mp3",
                ),
                choice.options.map { it.audioUrl },
            )
            assertEquals(
                "https://emotionannotation.siat.ac.cn/lansys/local-media/success.mp3",
                choice.feedback?.success?.audioUrl,
            )

            api.response = response(samplesWord())
            val guided =
                expect<TrainingQuestionContent.Guided>(
                    expect<TrainingQuestionResult.Success>(
                        repository.getQuestion("1001", COURSE, stage(StageTemplate.WordLearning), 1),
                    ).question.content,
                )
            assertEquals("bà ba\n爸 爸", guided.instruction)
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/baba.mp3", guided.exampleAudioUrl)

            api.response = response(guided(text = "吹灭蜡烛"))
            val breath =
                expect<TrainingQuestionContent.Guided>(
                    expect<TrainingQuestionResult.Success>(
                        repository.getQuestion("1001", COURSE, stage(StageTemplate.BreathTraining), 1),
                    ).question.content,
                )
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/example.mp3", breath.exampleAudioUrl)
            assertEquals("", breath.successAudioUrl)
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/guide.mp3", breath.guideAudioUrl)

            api.response = response(guided(text = "持续发音/a:/"))
            val duration =
                expect<TrainingQuestionContent.Guided>(
                    expect<TrainingQuestionResult.Success>(
                        repository.getQuestion("1001", COURSE, stage(StageTemplate.DurationTraining), 1),
                    ).question.content,
                )
            assertEquals(
                "https://emotionannotation.siat.ac.cn/lansys/local-media/example.mp3",
                duration.exampleAudioUrl,
            )
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/guide.mp3", duration.guideAudioUrl)
            assertEquals(
                "https://emotionannotation.siat.ac.cn/lansys/local-media/success.mp3",
                duration.successAudioUrl,
            )

            api.response = response(guided(text = "点击录音按钮并发音ba，点击图片播放标准音"))
            val pitch =
                expect<TrainingQuestionContent.Guided>(
                    expect<TrainingQuestionResult.Success>(
                        repository.getQuestion("1001", COURSE, stage(StageTemplate.PitchControl), 1),
                    ).question.content,
                )
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/example.mp3", pitch.exampleAudioUrl)
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/guide.mp3", pitch.guideAudioUrl)

            api.response =
                response(
                    """{"title":"点击录音按钮，按照画面中的拼音提示发音","repeat_soundurl":"/lansys/local-media/tone-guide.mp3","poster_url":"/lansys/local-media/tone.png","animation_url":"/lansys/local-media/tone.webm","sound_url":"/lansys/local-media/tone-prompt.mp3","success":"/lansys/local-media/success.mp3","failed":"/lansys/local-media/failed.mp3"}""",
                )
            val tone =
                expect<TrainingQuestionContent.Guided>(
                    expect<TrainingQuestionResult.Success>(
                        repository.getQuestion("1001", COURSE, stage(StageTemplate.ToneTraining), 1),
                    ).question.content,
                )
            assertEquals(
                "https://emotionannotation.siat.ac.cn/lansys/local-media/tone-prompt.mp3",
                tone.exampleAudioUrl,
            )
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/tone-guide.mp3", tone.guideAudioUrl)
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/success.mp3", tone.successAudioUrl)
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/failed.mp3", tone.failedAudioUrl)

            api.response = response(pronunciation("ɑ"))
            val pronounce =
                expect<TrainingQuestionContent.Guided>(
                    expect<TrainingQuestionResult.Success>(
                        repository.getQuestion("1001", COURSE, stage(StageTemplate.PronounceTraining), 1),
                    ).question.content,
                )
            assertEquals("", pronounce.exampleAudioUrl)
            assertEquals("", pronounce.guideAudioUrl)
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/action.webm", pronounce.animationUrl)
            assertEquals(
                "https://emotionannotation.siat.ac.cn/lansys/local-media/success.mp3",
                pronounce.successAudioUrl,
            )

            api.response = response(pronunciation("bá"))
            val syllable =
                expect<TrainingQuestionContent.Guided>(
                    expect<TrainingQuestionResult.Success>(
                        repository.getQuestion("1001", COURSE, stage(StageTemplate.SyllablePronunciation), 1),
                    ).question.content,
                )
            assertEquals("", syllable.exampleAudioUrl)
            assertEquals("", syllable.guideAudioUrl)
            assertEquals("https://emotionannotation.siat.ac.cn/lansys/local-media/action.webm", syllable.animationUrl)
            assertEquals(
                "https://emotionannotation.siat.ac.cn/lansys/local-media/success.mp3",
                syllable.successAudioUrl,
            )
        }

    @Test
    fun `rejects unsafe malformed duplicate and out of range questions`() =
        runTest {
            val api = QuestionApi()
            val repository = DefaultTrainingRepository(api)
            val stage = stage(StageTemplate.AuditoryDiscrimination)

            api.response = response("not-json")
            assertEquals(TrainingQuestionResult.InvalidResponse, repository.getQuestion("1001", COURSE, stage, 1))

            api.response =
                response(
                    """{"content":[{"ID":1,"text":"a","picture_url":"https://public.example/a.png"},{"ID":1,"text":"b","picture_url":"/lansys/local-media/b.png"}]}""",
                )
            assertEquals(TrainingQuestionResult.InvalidResponse, repository.getQuestion("1001", COURSE, stage, 1))

            assertEquals(TrainingQuestionResult.InvalidResponse, repository.getQuestion("1001", COURSE, stage, 3))
            assertEquals(2, api.calls)

            api.response = TrainingPartResponse(result = "success", parts = emptyList())
            assertEquals(TrainingQuestionResult.Empty, repository.getQuestion("1001", COURSE, stage, 1))
        }

    @Test
    fun `corrects only confirmed mismatched labels without replacing new content`() =
        runTest {
            val api = QuestionApi()
            val repository = DefaultTrainingRepository(api)

            suspend fun read(
                courseId: Int,
                stageId: Int,
                part: Int,
                template: StageTemplate,
                payload: String,
            ): TrainingQuestionContent {
                api.response = response(payload, part)
                val course = COURSE.copy(id = courseId, templateId = if (courseId >= 100) 8 else 6)
                val result = repository.getQuestion("1001", course, stage(template).copy(id = stageId), 1)
                return expect<TrainingQuestionResult.Success>(result).question.content
            }

            val leaf = read(38, 2, 5, StageTemplate.AuditoryIdentification, IDENTIFICATION.replace("笔(bǐ)", "叶(yè))"))
            assertEquals("叶(yè)", expect<TrainingQuestionContent.Choice>(leaf).options.first().label)
            val rice = """{"picture_text":"yī","txt_url":"米：练习","animation_url":"/lansys/local-media/mi3.webm"}"""
            val corrected = read(104, 20, 70, StageTemplate.PronounceTraining, rice)
            assertEquals("mǐ", expect<TrainingQuestionContent.Guided>(corrected).title)
            val other = read(103, 20, 70, StageTemplate.PronounceTraining, rice)
            assertEquals("yī", expect<TrainingQuestionContent.Guided>(other).title)

            suspend fun word(
                id: Int,
                stageId: Int,
                part: Int,
                text: String,
            ): String {
                val data = """{"title":"词语","text":"$text","animation_url":"/lansys/local-media/word.webm"}"""
                val content = read(id, stageId, part, StageTemplate.WordLearning, data)
                return expect<TrainingQuestionContent.Guided>(content).instruction
            }
            assertEquals("xià yǔ\n下 雨", word(106, 24, 81, "xià yǔ<br>小 雨"))
            assertEquals("xiǎo yǔ\n小 雨", word(106, 24, 81, "xiǎo yǔ<br>小 雨"))
            assertEquals("yòu zi\n柚 子", word(40, 7, 18, "yoù zi<br>柚 子"))
        }

    @Test
    fun `alternate listening artwork uses the same pronunciation as the correct answer`() =
        runTest {
            val api = QuestionApi()
            val repository = DefaultTrainingRepository(api)
            val cases =
                listOf(
                    Triple(
                        "笔(bǐ)",
                        "standard/once/listening/listening_option_bi.png",
                        "standard/once/listening/bi.mp3",
                    ),
                    Triple("爬(pá)", "standard/first/listening/pa.png", "beginner/first/listening/pa2.mp3"),
                )
            for ((label, image, expected) in cases) {
                val path = "/lansys/local-media/course/"
                val payload =
                    IDENTIFICATION
                        .replace("笔(bǐ)", label)
                        .replace("/lansys/local-media/child_course_once_tingbian_笔.png", "$path$image")
                api.response = response(payload)
                val result = repository.getQuestion("1001", COURSE, stage(StageTemplate.AuditoryIdentification), 1)
                val question = expect<TrainingQuestionResult.Success>(result).question
                val choices = expect<TrainingQuestionContent.Choice>(question.content)
                assertEquals(
                    "https://emotionannotation.siat.ac.cn$path$expected",
                    choices.options.single { it.id == 0 }.audioUrl,
                )
            }
        }

    @Test
    fun `missing shared breathing lessons map only to their original stage page and part`() =
        runTest {
            val api = QuestionApi()
            val repository = DefaultTrainingRepository(api)
            val course = COURSE.copy(id = 2, templateId = 6)
            val videos =
                listOf(
                    "smooth_breathing_one_hand",
                    "smooth_breathing_two_hand",
                    "deep_breathing_two_hand",
                    "deep_breathing_one_hand",
                )
            videos.forEachIndexed { index, video ->
                val part = 83 + index
                val page = index % 2 + 1
                val template =
                    if (index < 2) StageTemplate.NewBreathOneTraining else StageTemplate.NewBreathTwoTraining
                val stage = stage(template).copy(id = 25 + index / 2)
                api.response = response("", part)
                val result = repository.getQuestion("1001", course, stage, page)
                val question = expect<TrainingQuestionResult.Success>(result).question
                val guide = expect<TrainingQuestionContent.Guided>(question.content)
                assertEquals(part, question.partId)
                assertTrue(guide.animationUrl.endsWith("/${video}_subtitle.mp4"))
                assertTrue(guide.imageUrl.startsWith("https://emotionannotation.siat.ac.cn/lansys/local-media/"))
                val invalid = TrainingQuestionResult.InvalidResponse
                assertEquals(invalid, repository.getQuestion("1001", course, stage, 3 - page))
                assertEquals(invalid, repository.getQuestion("1001", COURSE, stage, page))
                api.response = response("{}", part)
                assertEquals(invalid, repository.getQuestion("1001", course, stage, page))
                api.response = response(elderGuide("新指引"), part)
                val updated =
                    expect<TrainingQuestionResult.Success>(repository.getQuestion("1001", course, stage, page))
                assertEquals("新指引", expect<TrainingQuestionContent.Guided>(updated.question.content).title)
            }
        }

    @Test
    fun `spoken lessons require their exact course stage template and part`() =
        runTest {
            val api = QuestionApi()
            val repository = DefaultTrainingRepository(api)
            val elder = COURSE.copy(id = 9000, templateId = 9000)
            val vowel = COURSE.copy(id = 101, templateId = 8)
            val rotation = """{"rotation_training":true,"picture_text":"pa-ta-ka","txt_url":"连续朗读 pa-ta-ka。"}"""
            val duration = guided("请尽可能持续发音/a:/")
            val word =
                """{"title":"点击录音按钮，朗读图片右侧词语","text":"mā ma<br>妈 妈","animation_url":"/lansys/local-media/word.webm"}"""

            suspend fun read(
                course: TrainingCourse,
                id: Int,
                template: StageTemplate,
                payload: String,
                part: Int = id,
            ): TrainingQuestionResult {
                api.response = response(payload, part)
                return repository.getQuestion("1001", course, stage(template).copy(id = id, totalParts = 1), 1)
            }

            fun spoken(result: TrainingQuestionResult) =
                expect<TrainingQuestionContent.Spoken>(expect<TrainingQuestionResult.Success>(result).question.content)

            assertEquals("/a/", spoken(read(elder, 9004, StageTemplate.DurationTraining, duration)).phrase)
            assertEquals("今天天气很好。", spoken(read(elder, 9008, StageTemplate.WordLearning, word)).phrase)
            val sentence = """{"title":"点击录音按钮，朗读完整句子。","text":"今天下雨了。"}"""
            assertEquals("今天下雨了。", spoken(read(elder, 9008, StageTemplate.WordLearning, sentence)).phrase)
            val syllable = StageTemplate.SyllablePronunciation
            assertEquals("pa-ta-ka", spoken(read(elder, 9009, syllable, rotation)).phrase)
            assertEquals("pa-ta-ka", spoken(read(vowel, 9909, syllable, rotation)).phrase)
            val invalid = TrainingQuestionResult.InvalidResponse
            assertEquals(invalid, read(elder, 9004, StageTemplate.WordLearning, word))
            assertEquals(invalid, read(elder, 9008, StageTemplate.WordLearning, word, part = 9007))
            assertEquals(invalid, read(elder, 9008, StageTemplate.WordLearning, "{}"))
            assertEquals(invalid, read(vowel, 9909, syllable, rotation.replace("true", "false")))
            assertEquals(invalid, read(vowel, 6, syllable, rotation))
            val normalDuration = read(elder, 9005, StageTemplate.DurationTraining, duration)
            val normalWord = read(elder, 9007, StageTemplate.WordLearning, word)
            for (result in listOf(normalDuration, normalWord)) {
                expect<TrainingQuestionContent.Guided>(expect<TrainingQuestionResult.Success>(result).question.content)
            }
        }

    private fun stage(template: StageTemplate) =
        TrainingStage(
            id = 7,
            title = "训练阶段",
            learnedTimes = 0,
            isUnlocked = true,
            totalParts = 2,
            template = template,
            lastCompletedAt = "",
        )

    private fun response(
        data: String,
        part: Int = 91,
    ) = TrainingPartResponse(
        result = "success",
        parts = listOf(TrainingPartDto(id = part, data = data)),
    )

    private inline fun <reified T> expect(value: Any?): T {
        assertTrue("Expected ${T::class.java.simpleName}, got ${value?.javaClass?.simpleName}", value is T)
        return value as T
    }

    private companion object {
        val COURSE = TrainingCourse(3, 8, "课程", "https://emotionannotation.siat.ac.cn/course.png", 0, 1)
        const val IDENTIFICATION =
            """{"audiourl":"/lansys/local-media/prompt.mp3","feed_back":{"success":{"sound_url":"/lansys/local-media/success.mp3","picture_url":"/lansys/local-media/success.webm","poster_url":"/lansys/local-media/success.png"},"failed":{"sound_url":"/lansys/local-media/failed.mp3","picture_url":"/lansys/local-media/failed.webm"}},"content":[{"ID":0,"text":"笔(bǐ)","picture_url":"/lansys/local-media/child_course_once_tingbian_笔.png","feed_back":"failed"},{"ID":1,"text":"e","picture_url":"/lansys/local-media/e.png","feed_back":"success"}]}"""

        fun guided(text: String) =
            """{"text":"$text","repeat_soundurl":"/lansys/local-media/guide.mp3","poster_url":"/lansys/local-media/poster.png","animation_url":"/lansys/local-media/action.webm","success_sound":"/lansys/local-media/success.mp3","sound_url":"/lansys/local-media/example.mp3"}"""

        fun elderGuide(label: String) =
            """{"poster_url":"/lansys/local-media/poster.png","animation_url":"/lansys/local-media/action.mp4","picture_text":"$label","picture_url":"/lansys/local-media/action.png","txt_url":"动作指导","success":"/lansys/local-media/success.mp3","failed":"/lansys/local-media/failed.mp3"}"""

        fun pronunciation(label: String) =
            """{"poster_url":"/lansys/local-media/poster.png","animation_url":"/lansys/local-media/action.webm","picture_text":"$label","picture_url":"/lansys/local-media/action.png","txt_url":"发音指导","success":"/lansys/local-media/success.mp3","failed":"/lansys/local-media/failed.mp3"}"""

        fun samplesWord() =
            """{"title":"朗读词语","text":"bà ba<br>爸 爸","picture_url":"/lansys/local-media/baba.png","animation_url":"/lansys/local-media/word.webm","sound_url":"/lansys/local-media/baba.mp3","success":"/lansys/local-media/success.mp3","failed":"/lansys/local-media/failed.mp3"}"""
    }
}

private class QuestionApi(
    var response: TrainingPartResponse = TrainingPartResponse(),
) : TrainingApi {
    var calls = 0

    override suspend fun getOwnedCourses(
        userId: String,
        roleType: String,
    ) = OwnedCourseListResponse()

    override suspend fun getStages(
        userId: String,
        courseId: Int,
        templateId: Int,
    ) = TrainingStageListResponse()

    override suspend fun getQuestion(
        userId: String,
        courseId: Int,
        stageId: Int,
        page: Int,
    ): TrainingPartResponse {
        calls += 1
        return response
    }

    override suspend fun recordTraining(
        userId: String,
        courseId: Int,
        partId: Int,
        voiceUrl: String,
        turn: String,
        status: Int,
    ): TrainingRecordResponse = TrainingRecordResponse(result = "success")

    override suspend fun uploadToneFeatures(
        userId: RequestBody,
        courseId: RequestBody,
        partId: RequestBody,
        turn: RequestBody,
        pcm: MultipartBody.Part,
        plp: MultipartBody.Part,
    ): ToneFeatureUploadResponse = ToneFeatureUploadResponse(result = "success")
}
