package com.yuanyin.children.rehab.data

import android.content.Context
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioError
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.AudioFileResult
import com.yuanyin.children.core.audio.AudioFileStore
import com.yuanyin.children.rehab.model.RehabVowel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

fun interface RehabReferenceAudio {
    suspend fun prepare(vowel: RehabVowel): AudioFileResult
}

class AssetRehabReferenceAudio(
    context: Context,
    private val files: AudioFileStore,
) : RehabReferenceAudio {
    private val assets = context.applicationContext.assets

    override suspend fun prepare(vowel: RehabVowel): AudioFileResult =
        withContext(Dispatchers.IO) {
            when (val created = files.createTemporary(AudioFilePurpose.PlaybackCache, AudioContainer.Wav)) {
                is AudioFileResult.Failure -> created
                is AudioFileResult.Success -> {
                    try {
                        assets.open("tongue-motion/reference-${vowel.code}.wav").use { input ->
                            File(created.file.absolutePath).outputStream().use { output -> input.copyTo(output) }
                        }
                        created
                    } catch (_: IOException) {
                        files.delete(created.file)
                        AudioFileResult.Failure(AudioError.FileIo)
                    }
                }
            }
        }
}
