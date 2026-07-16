package com.yuanyin.children.rehab.model

import com.yuanyin.children.BuildConfig

enum class RehabVowel(
    val code: String,
    val displayLabel: String,
    val referenceFileName: String,
) {
    A("a", "a", "speaker00012_M_s1_stn00004_profile_trajectory_with_audio.mp4"),
    O("o", "o", "speaker00012_M_s1_stn00005_profile_trajectory_with_audio.mp4"),
    E("e", "e", "speaker00012_M_s1_stn00006_profile_trajectory_with_audio.mp4"),
    I("i", "i", "speaker00020_F_s1_stn00019_profile_trajectory_with_audio.mp4"),
    U("u", "u", "speaker00014_M_s1_stn00014_profile_trajectory_with_audio.mp4"),
    V("v", "ü", "speaker00014_M_s1_stn00015_profile_trajectory_with_audio.mp4"),
    ;

    val referenceVideoUrl: String
        get() = "$REFERENCE_BASE_URL$code/$referenceFileName"

    companion object {
        private val REFERENCE_BASE_URL =
            BuildConfig.API_BASE_URL + "local-media/ai/reference_video_by_vowel/current_reference/"
    }
}
