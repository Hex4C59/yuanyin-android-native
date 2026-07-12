package com.yuanyin.children.core.audio.analysis

internal interface NativeVoiceAnalysisBindings {
    fun detectSilence(path: String): DoubleArray

    fun detectPitch(path: String): DoubleArray

    fun detectDuration(path: String): DoubleArray

    fun detectStrength(path: String): DoubleArray

    fun detectTone(
        path: String,
        rangePath: String,
        featurePath: String,
        scaledPath: String,
        modelPath: String,
    ): IntArray
}

internal class JniVoiceAnalysisBindings : NativeVoiceAnalysisBindings {
    override fun detectSilence(path: String): DoubleArray = nativeDetectSilence(path)

    override fun detectPitch(path: String): DoubleArray = nativeDetectPitch(path)

    override fun detectDuration(path: String): DoubleArray = nativeDetectDuration(path)

    override fun detectStrength(path: String): DoubleArray = nativeDetectStrength(path)

    override fun detectTone(
        path: String,
        rangePath: String,
        featurePath: String,
        scaledPath: String,
        modelPath: String,
    ): IntArray = nativeDetectTone(path, rangePath, featurePath, scaledPath, modelPath)

    private external fun nativeDetectSilence(path: String): DoubleArray

    private external fun nativeDetectPitch(path: String): DoubleArray

    private external fun nativeDetectDuration(path: String): DoubleArray

    private external fun nativeDetectStrength(path: String): DoubleArray

    private external fun nativeDetectTone(
        path: String,
        rangePath: String,
        featurePath: String,
        scaledPath: String,
        modelPath: String,
    ): IntArray

    private companion object {
        init {
            System.loadLibrary("yuanyin_audio_jni")
        }
    }
}
