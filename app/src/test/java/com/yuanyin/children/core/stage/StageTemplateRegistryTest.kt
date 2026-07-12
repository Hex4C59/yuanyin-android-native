package com.yuanyin.children.core.stage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StageTemplateRegistryTest {
    @Test
    fun `registry exactly covers current Widget dynamic stage templates`() {
        assertEquals(TRAINING_NAMES + EVALUATION_NAMES, StageTemplateRegistry.templates.map { it.backendName }.toSet())
        assertEquals(
            TRAINING_NAMES,
            StageTemplateRegistry.templates
                .filter { it.family == StageTemplateFamily.Training }
                .map { it.backendName }
                .toSet(),
        )
        assertEquals(
            EVALUATION_NAMES,
            StageTemplateRegistry.templates
                .filter { it.family == StageTemplateFamily.Evaluation }
                .map { it.backendName }
                .toSet(),
        )
    }

    @Test
    fun `every approved backend name resolves to its typed template`() {
        StageTemplateRegistry.templates.forEach { template ->
            assertEquals(
                StageTemplateResolution.Supported(template),
                StageTemplateRegistry.resolve(template.backendName),
            )
        }
    }

    @Test
    fun `unknown or normalized names never become routes`() {
        listOf(
            null,
            "",
            "pitch_control",
            " Pitch_control",
            "Pitch_control ",
            "../Pitch_control",
            "Accuracy_Eval",
            "Eval_Result",
        ).forEach { backendName ->
            assertTrue(
                "$backendName must remain unsupported",
                StageTemplateRegistry.resolve(backendName) is StageTemplateResolution.Unsupported,
            )
        }
    }

    private companion object {
        val TRAINING_NAMES =
            setOf(
                "Auditory_discrimination",
                "Auditory_identification",
                "Breath_training",
                "Duration_training",
                "NewBreathOne_training",
                "NewBreathTwo_training",
                "Pitch_control",
                "Pronounce_training",
                "Syllable_pronunciation",
                "Tone_training",
                "Word_learning",
            )
        val EVALUATION_NAMES =
            setOf(
                "Clear_Eval",
                "Duration_Eval",
                "Eval_Current_Result",
                "Fluency_Eval",
                "Pitch_Eval",
                "Quality_Eval_down",
                "Quality_Eval_up",
                "Sound_Eval",
            )
    }
}
