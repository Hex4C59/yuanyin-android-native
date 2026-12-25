package com.yuanyin.children.training.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanyin.children.R
import com.yuanyin.children.training.model.TrainingCourse

enum class TrainingCourseCategory {
    Vowel,
    Consonant,
    BreathAndSpecial,
    Other,
}

enum class TrainingCourseFilter(
    val label: String,
) {
    All("全部课程"),
    InProgress("进行中"),
    Vowel("元音基础"),
    Consonant("声母基础"),
    BreathAndSpecial("呼吸与专项"),
}

data class TrainingCourseVisual(
    @param:DrawableRes val coverRes: Int,
    val topLeftBadge: String,
    val topRightBadge: String,
    val speechBubbleText: String?,
    val categoryLabel: String,
    val category: TrainingCourseCategory,
)

private val leadingIndexRegex = Regex("""^\s*(\d{1,2})\s*[.、．\-]""")
private val bracketPhonemeRegex =
    Regex("""[【\[（(]\s*([a-zA-ZüÜvVɑΑαɡ][a-zA-ZüÜvVɑΑαɡ\s、,，/·\-]*)\s*[】\]）)]""")
private val singleVowels = setOf("a", "o", "e", "i", "u", "ü", "v")
private val compoundOrNasalFinals =
    setOf(
        "ai",
        "ei",
        "ui",
        "ao",
        "ou",
        "iu",
        "ie",
        "üe",
        "ve",
        "er",
        "an",
        "en",
        "in",
        "un",
        "ün",
        "vn",
        "ang",
        "eng",
        "ing",
        "ong",
        "ia",
        "ua",
        "uo",
        "iao",
        "ian",
        "uan",
        "iang",
        "uang",
        "iong",
    )

fun resolveTrainingCourseVisual(course: TrainingCourse): TrainingCourseVisual =
    resolveTrainingCourseVisual(course.title)

fun resolveTrainingCourseVisual(courseTitle: String): TrainingCourseVisual {
    val title = courseTitle.trim()
    val indexText =
        leadingIndexRegex
            .find(title)
            ?.groupValues
            ?.getOrNull(1)
            ?.padStart(2, '0')

    if (title.contains("呼吸") || title.contains("气息") || title.contains("吹气")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_breath,
            topLeftBadge = indexText ?: "专项",
            topRightBadge = "气息节律",
            speechBubbleText = null,
            categoryLabel = "呼吸训练",
            category = TrainingCourseCategory.BreathAndSpecial,
        )
    }

    if (title.contains("老人") || title.contains("长者") || title.contains("中老年") || title.contains("老年")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_elder,
            topLeftBadge = indexText ?: "专项",
            topRightBadge = "言语强化",
            speechBubbleText = null,
            categoryLabel = "专项训练",
            category = TrainingCourseCategory.BreathAndSpecial,
        )
    }

    val rawPhonemes =
        bracketPhonemeRegex
            .find(title)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()

    if (!rawPhonemes.isNullOrEmpty()) {
        val tokens =
            rawPhonemes
                .split(Regex("""[\s、,，/·\-]+"""))
                .map { token ->
                    token
                        .trim()
                        .lowercase()
                        .replace('ɑ', 'a')
                        .replace('α', 'a')
                        .replace('ɡ', 'g')
                }.filter { it.isNotEmpty() }
                .map { if (it == "v") "ü" else it }

        if (tokens.isNotEmpty()) {
            val bubbleText = tokens.joinToString(" · ")
            val first = tokens.first()
            val allSingleVowels = tokens.all { it in singleVowels }
            val allFinals = tokens.all { it in singleVowels || it in compoundOrNasalFinals }
            val isImprove = title.contains("提高")
            val isMaster = title.contains("强化")

            return when {
                allSingleVowels ->
                    TrainingCourseVisual(
                        coverRes =
                            when {
                                isMaster -> R.drawable.course_cover_master
                                isImprove -> R.drawable.course_cover_improve
                                else -> vowelCoverRes(first)
                            },
                        topLeftBadge = indexText.orEmpty(),
                        topRightBadge = if (tokens.size == 1) singleVowelTones(first) else "单韵母",
                        speechBubbleText = bubbleText,
                        categoryLabel =
                            when {
                                isMaster -> "元音强化"
                                isImprove -> "元音提高"
                                else -> "元音基础"
                            },
                        category = TrainingCourseCategory.Vowel,
                    )
                allFinals ->
                    TrainingCourseVisual(
                        coverRes =
                            when {
                                isMaster -> R.drawable.course_cover_master
                                isImprove -> R.drawable.course_cover_improve
                                else -> finalCoverRes(first)
                            },
                        topLeftBadge = indexText.orEmpty(),
                        topRightBadge = if (first.endsWith("n") || first.endsWith("ng")) "鼻韵母" else "复韵母",
                        speechBubbleText = bubbleText,
                        categoryLabel =
                            when {
                                isMaster -> "元音强化"
                                isImprove -> "元音提高"
                                else -> "元音基础"
                            },
                        category = TrainingCourseCategory.Vowel,
                    )
                else ->
                    TrainingCourseVisual(
                        coverRes =
                            when {
                                isMaster -> R.drawable.course_cover_master
                                isImprove -> R.drawable.course_cover_improve
                                else -> consonantCoverRes(tokens)
                            },
                        topLeftBadge = indexText.orEmpty(),
                        topRightBadge = consonantPlaceLabel(tokens),
                        speechBubbleText = bubbleText,
                        categoryLabel =
                            when {
                                isMaster -> "声母强化"
                                isImprove -> "声母提高"
                                else -> "声母基础"
                            },
                        category = TrainingCourseCategory.Consonant,
                    )
            }
        }
    }

    if (title.contains("听觉") && title.contains("辨识")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_auditory_identify,
            topLeftBadge = indexText ?: "专项",
            topRightBadge = "听音选图",
            speechBubbleText = null,
            categoryLabel = "听觉训练",
            category = TrainingCourseCategory.BreathAndSpecial,
        )
    }

    if (title.contains("听觉")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_listening,
            topLeftBadge = indexText ?: "专项",
            topRightBadge = "听觉感知",
            speechBubbleText = null,
            categoryLabel = "听觉训练",
            category = TrainingCourseCategory.BreathAndSpecial,
        )
    }

    if (title.contains("音长")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_duration,
            topLeftBadge = indexText ?: "专项",
            topRightBadge = "持续发声",
            speechBubbleText = null,
            categoryLabel = "音长训练",
            category = TrainingCourseCategory.BreathAndSpecial,
        )
    }

    if (title.contains("声调")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_tone,
            topLeftBadge = indexText ?: "专项",
            topRightBadge = "四声调值",
            speechBubbleText = null,
            categoryLabel = "专项训练",
            category = TrainingCourseCategory.BreathAndSpecial,
        )
    }

    if (title.contains("3D") || title.contains("发音")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_lingual,
            topLeftBadge = indexText ?: "专项",
            topRightBadge = "发音模仿",
            speechBubbleText = null,
            categoryLabel = "专项训练",
            category = TrainingCourseCategory.BreathAndSpecial,
        )
    }

    if (title.contains("词语") || title.contains("词汇")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_words,
            topLeftBadge = indexText ?: "专项",
            topRightBadge = "词汇表达",
            speechBubbleText = null,
            categoryLabel = "专项训练",
            category = TrainingCourseCategory.BreathAndSpecial,
        )
    }

    if (title.contains("复习")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_review,
            topLeftBadge = indexText.orEmpty(),
            topRightBadge = "阶段巩固",
            speechBubbleText = null,
            categoryLabel = "综合复习",
            category = TrainingCourseCategory.Other,
        )
    }

    if (title.contains("综合")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_words,
            topLeftBadge = indexText.orEmpty(),
            topRightBadge = "综合巩固",
            speechBubbleText = null,
            categoryLabel = "综合训练",
            category = TrainingCourseCategory.Other,
        )
    }

    if (title.contains("专项") || title.contains("口腔") || title.contains("吞咽")) {
        return TrainingCourseVisual(
            coverRes = R.drawable.course_cover_breath,
            topLeftBadge = indexText ?: "专项",
            topRightBadge = "专项练习",
            speechBubbleText = null,
            categoryLabel = "专项训练",
            category = TrainingCourseCategory.BreathAndSpecial,
        )
    }

    return TrainingCourseVisual(
        coverRes = R.drawable.course_cover_lingual,
        topLeftBadge = indexText.orEmpty(),
        topRightBadge = "言语基础",
        speechBubbleText = null,
        categoryLabel = "言语训练",
        category = TrainingCourseCategory.Other,
    )
}

@Composable
fun CourseArtworkBanner(
    title: String,
    visual: TrainingCourseVisual,
    aspectRatio: Float,
    modifier: Modifier = Modifier,
    compactBubble: Boolean = false,
    showTopRightBadge: Boolean = true,
    alignBubbleBottomEnd: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .background(Color(0xFFE3EFEA)),
    ) {
        Image(
            painter = painterResource(visual.coverRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (visual.topLeftBadge.isNotEmpty()) {
            Text(
                text = visual.topLeftBadge,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 10.dp),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
        }
        if (showTopRightBadge && visual.topRightBadge.isNotEmpty()) {
            Text(
                text = visual.topRightBadge,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = 10.dp),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
        }
        val bubbleText = visual.speechBubbleText
        if (bubbleText != null) {
            Surface(
                modifier =
                    Modifier
                        .align(if (alignBubbleBottomEnd) Alignment.BottomEnd else Alignment.CenterEnd)
                        .padding(
                            end = if (alignBubbleBottomEnd) 12.dp else 14.dp,
                            top = if (alignBubbleBottomEnd) 0.dp else 8.dp,
                            bottom = if (alignBubbleBottomEnd) 10.dp else 0.dp,
                        ).widthIn(min = if (compactBubble) 56.dp else 68.dp)
                        .heightIn(min = if (compactBubble) 38.dp else 46.dp),
                shape = RoundedCornerShape(if (compactBubble) 12.dp else 14.dp),
                color = scheme.surfaceContainerLowest.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.25f)),
                shadowElevation = 1.dp,
            ) {
                Box(
                    modifier =
                        Modifier.padding(
                            horizontal = if (compactBubble) 12.dp else 14.dp,
                            vertical = if (compactBubble) 5.dp else 8.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = bubbleText,
                        color = scheme.onPrimaryContainer,
                        fontSize =
                            when {
                                compactBubble && bubbleText.length <= 2 -> 20.sp
                                bubbleText.length <= 2 -> 24.sp
                                compactBubble -> 15.sp
                                else -> 18.sp
                            },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

fun filterTrainingCourses(
    courses: List<TrainingCourse>,
    filter: TrainingCourseFilter,
): List<TrainingCourse> =
    when (filter) {
        TrainingCourseFilter.All -> courses
        TrainingCourseFilter.InProgress ->
            courses.filter { course ->
                course.learnedStageCount > 0 &&
                    (course.totalStageCount <= 0 || course.learnedStageCount < course.totalStageCount)
            }
        TrainingCourseFilter.Vowel ->
            courses.filter { resolveTrainingCourseVisual(it).category == TrainingCourseCategory.Vowel }
        TrainingCourseFilter.Consonant ->
            courses.filter { resolveTrainingCourseVisual(it).category == TrainingCourseCategory.Consonant }
        TrainingCourseFilter.BreathAndSpecial ->
            courses.filter { resolveTrainingCourseVisual(it).category == TrainingCourseCategory.BreathAndSpecial }
    }

fun availableTrainingCourseFilters(courses: List<TrainingCourse>): List<Pair<TrainingCourseFilter, Int>> {
    val result = mutableListOf<Pair<TrainingCourseFilter, Int>>()
    result += TrainingCourseFilter.All to courses.size
    result += TrainingCourseFilter.InProgress to filterTrainingCourses(courses, TrainingCourseFilter.InProgress).size
    listOf(
        TrainingCourseFilter.Vowel,
        TrainingCourseFilter.Consonant,
        TrainingCourseFilter.BreathAndSpecial,
    ).forEach { categoryFilter ->
        val count = filterTrainingCourses(courses, categoryFilter).size
        if (count > 0) {
            result += categoryFilter to count
        }
    }
    return result
}

@DrawableRes
private fun vowelCoverRes(vowel: String): Int =
    when (vowel) {
        "a" -> R.drawable.course_cover_a
        "o" -> R.drawable.course_cover_o
        "e" -> R.drawable.course_cover_e
        "i" -> R.drawable.course_cover_i
        "u", "ü" -> R.drawable.course_cover_u
        else -> R.drawable.course_cover_a
    }

private fun singleVowelTones(vowel: String): String =
    when (vowel) {
        "a" -> "ā á ǎ à"
        "o" -> "ō ó ǒ ò"
        "e" -> "ē é ě è"
        "i" -> "ī í ǐ ì"
        "u" -> "ū ú ǔ ù"
        "ü" -> "ǖ ǘ ǚ ǜ"
        else -> "单韵母"
    }

@DrawableRes
private fun finalCoverRes(phoneme: String): Int =
    when {
        phoneme.startsWith("o") || phoneme == "ao" -> R.drawable.course_cover_o
        phoneme.startsWith("u") || phoneme.startsWith("ü") -> R.drawable.course_cover_u
        phoneme.startsWith("i") || phoneme == "ei" -> R.drawable.course_cover_i
        phoneme.startsWith("e") -> R.drawable.course_cover_e
        else -> R.drawable.course_cover_a
    }

@DrawableRes
private fun consonantCoverRes(tokens: List<String>): Int =
    when {
        tokens.any { it in setOf("b", "p", "m", "f") } -> R.drawable.course_cover_bp
        tokens.any { it in setOf("j", "q", "x", "z", "c", "s", "zh", "ch", "sh", "r") } ->
            R.drawable.course_cover_sibilant
        else -> R.drawable.course_cover_lingual
    }

private fun consonantPlaceLabel(tokens: List<String>): String =
    when {
        tokens.all { it in setOf("b", "p", "m") } -> "双唇音"
        tokens.any { it == "f" } && tokens.all { it in setOf("b", "p", "m", "f") } -> "唇音"
        tokens.all { it in setOf("h", "f") } -> "擦音练习"
        tokens.all { it in setOf("d", "t", "n", "l") } -> "舌尖中音"
        tokens.all { it in setOf("g", "k", "h") } -> "舌根音"
        tokens.all { it in setOf("j", "q", "x") } -> "舌面音"
        tokens.all { it in setOf("zh", "ch", "sh", "r") } -> "翘舌音"
        tokens.all { it in setOf("z", "c", "s") } -> "平舌音"
        tokens.any { it in setOf("z", "c", "s") } && tokens.any { it in setOf("zh", "ch", "sh") } -> "平翘舌对比"
        tokens.all { it in setOf("x", "r") } -> "擦音对比"
        tokens.all { it in setOf("y", "w") } -> "半元音"
        else -> "声母练习"
    }
