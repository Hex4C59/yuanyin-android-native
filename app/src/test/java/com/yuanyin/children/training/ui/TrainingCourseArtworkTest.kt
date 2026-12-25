package com.yuanyin.children.training.ui

import com.yuanyin.children.R
import com.yuanyin.children.training.model.TrainingCourse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrainingCourseArtworkTest {
    private fun course(
        id: Int,
        title: String,
        learned: Int = 0,
        total: Int = 9,
    ) = TrainingCourse(
        id = id,
        templateId = id,
        title = title,
        imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/course-$id.png",
        learnedStageCount = learned,
        totalStageCount = total,
    )

    @Test
    fun resolvesSingleVowelCoursesWithMatchingCoverTonesAndBubble() {
        val visualA = resolveTrainingCourseVisual(course(1, "1.【a】基础训练", learned = 7))
        assertEquals(R.drawable.course_cover_a, visualA.coverRes)
        assertEquals("01", visualA.topLeftBadge)
        assertEquals("ā á ǎ à", visualA.topRightBadge)
        assertEquals("a", visualA.speechBubbleText)
        assertEquals("元音基础", visualA.categoryLabel)
        assertEquals(TrainingCourseCategory.Vowel, visualA.category)

        val visualIpaA = resolveTrainingCourseVisual("1.【ɑ】基础训练")
        assertEquals(R.drawable.course_cover_a, visualIpaA.coverRes)
        assertEquals("01", visualIpaA.topLeftBadge)
        assertEquals("ā á ǎ à", visualIpaA.topRightBadge)
        assertEquals("a", visualIpaA.speechBubbleText)
        assertEquals("元音基础", visualIpaA.categoryLabel)
        assertEquals(TrainingCourseCategory.Vowel, visualIpaA.category)

        val visualU = resolveTrainingCourseVisual(course(5, "5.【u】基础训练"))
        assertEquals(R.drawable.course_cover_u, visualU.coverRes)
        assertEquals("05", visualU.topLeftBadge)
        assertEquals("ū ú ǔ ù", visualU.topRightBadge)
        assertEquals("u", visualU.speechBubbleText)
    }

    @Test
    fun resolvesConsonantCoursesWithPlaceLabelAndFormattedBubble() {
        val visualBp = resolveTrainingCourseVisual(course(6, "6.【b、p】基础训练"))
        assertEquals(R.drawable.course_cover_bp, visualBp.coverRes)
        assertEquals("06", visualBp.topLeftBadge)
        assertEquals("双唇音", visualBp.topRightBadge)
        assertEquals("b · p", visualBp.speechBubbleText)
        assertEquals("声母基础", visualBp.categoryLabel)
        assertEquals(TrainingCourseCategory.Consonant, visualBp.category)

        val visualZzh = resolveTrainingCourseVisual("18.【z、zh】基础训练")
        assertEquals(R.drawable.course_cover_sibilant, visualZzh.coverRes)
        assertEquals("18", visualZzh.topLeftBadge)
        assertEquals("平翘舌对比", visualZzh.topRightBadge)
        assertEquals("z · zh", visualZzh.speechBubbleText)
        assertEquals("声母基础", visualZzh.categoryLabel)

        val visualZzhImprove = resolveTrainingCourseVisual("19.【z、zh】提高训练")
        assertEquals(R.drawable.course_cover_improve, visualZzhImprove.coverRes)
        assertEquals("z · zh", visualZzhImprove.speechBubbleText)
        assertEquals("声母提高", visualZzhImprove.categoryLabel)
        assertEquals(TrainingCourseCategory.Consonant, visualZzhImprove.category)

        val visualZzhMaster = resolveTrainingCourseVisual("20.【z、zh】强化训练")
        assertEquals(R.drawable.course_cover_master, visualZzhMaster.coverRes)
        assertEquals("z · zh", visualZzhMaster.speechBubbleText)
        assertEquals("声母强化", visualZzhMaster.categoryLabel)
        assertEquals(TrainingCourseCategory.Consonant, visualZzhMaster.category)

        val visualDt = resolveTrainingCourseVisual("12.【d、t】基础训练")
        assertEquals(R.drawable.course_cover_lingual, visualDt.coverRes)
        assertEquals("舌尖中音", visualDt.topRightBadge)
        assertEquals("d · t", visualDt.speechBubbleText)

        val visualReview = resolveTrainingCourseVisual("7. 复习课一")
        assertEquals(R.drawable.course_cover_review, visualReview.coverRes)
        assertEquals("07", visualReview.topLeftBadge)
        assertEquals("阶段巩固", visualReview.topRightBadge)
        assertNull(visualReview.speechBubbleText)
        assertEquals("综合复习", visualReview.categoryLabel)

        assertEquals(R.drawable.course_cover_listening, resolveTrainingCourseVisual("听觉分辨").coverRes)
        assertEquals(R.drawable.course_cover_auditory_identify, resolveTrainingCourseVisual("听觉辨识").coverRes)
        assertEquals(R.drawable.course_cover_duration, resolveTrainingCourseVisual("音长训练").coverRes)
        assertEquals(R.drawable.course_cover_tone, resolveTrainingCourseVisual("声调训练").coverRes)
        assertEquals(R.drawable.course_cover_words, resolveTrainingCourseVisual("词语训练").coverRes)
        assertEquals(R.drawable.course_cover_words, resolveTrainingCourseVisual("综合训练").coverRes)
    }

    @Test
    fun resolvesBreathAndElderCoursesWithoutSpeechBubble() {
        val visualBreath = resolveTrainingCourseVisual(course(7, "呼吸训练", learned = 2, total = 6))
        assertEquals(R.drawable.course_cover_breath, visualBreath.coverRes)
        assertEquals("专项", visualBreath.topLeftBadge)
        assertEquals("气息节律", visualBreath.topRightBadge)
        assertNull(visualBreath.speechBubbleText)
        assertEquals("呼吸训练", visualBreath.categoryLabel)
        assertEquals(TrainingCourseCategory.BreathAndSpecial, visualBreath.category)

        val visualElder = resolveTrainingCourseVisual(course(8, "老人专项训练", learned = 0, total = 8))
        assertEquals(R.drawable.course_cover_elder, visualElder.coverRes)
        assertEquals("专项", visualElder.topLeftBadge)
        assertEquals("言语强化", visualElder.topRightBadge)
        assertNull(visualElder.speechBubbleText)
        assertEquals("专项训练", visualElder.categoryLabel)
        assertEquals(TrainingCourseCategory.BreathAndSpecial, visualElder.category)
    }

    @Test
    fun filtersCoursesAndComputesNonZeroCategoryFilters() {
        val courses =
            listOf(
                course(1, "1.【a】基础训练", learned = 7, total = 9),
                course(2, "2.【o】基础训练", learned = 9, total = 9),
                course(6, "6.【b、p】基础训练", learned = 0, total = 9),
                course(7, "呼吸训练", learned = 2, total = 6),
                course(8, "老人专项训练", learned = 0, total = 8),
            )

        assertEquals(listOf(1, 7), filterTrainingCourses(courses, TrainingCourseFilter.InProgress).map { it.id })
        assertEquals(listOf(1, 2), filterTrainingCourses(courses, TrainingCourseFilter.Vowel).map { it.id })
        assertEquals(listOf(6), filterTrainingCourses(courses, TrainingCourseFilter.Consonant).map { it.id })
        assertEquals(
            listOf(7, 8),
            filterTrainingCourses(courses, TrainingCourseFilter.BreathAndSpecial).map { it.id },
        )

        val filters = availableTrainingCourseFilters(courses)
        assertEquals(
            listOf(
                TrainingCourseFilter.All to 5,
                TrainingCourseFilter.InProgress to 2,
                TrainingCourseFilter.Vowel to 2,
                TrainingCourseFilter.Consonant to 1,
                TrainingCourseFilter.BreathAndSpecial to 2,
            ),
            filters,
        )
    }
}
