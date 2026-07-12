package com.yuanyin.children.profile.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AndroidAvatarImageProcessorInstrumentedTest {
    @Test
    fun pickerImageIsPreparedCroppedAndCleanedWithoutStoragePermission() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val uri =
                context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "yuanyin-avatar-test.png")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/YuanyinTest")
                    },
                ) ?: error("Unable to create picker fixture")
            try {
                val source = Bitmap.createBitmap(800, 400, Bitmap.Config.ARGB_8888)
                source.eraseColor(Color.rgb(3, 169, 244))
                context.contentResolver.openOutputStream(uri).use { output ->
                    checkNotNull(output)
                    check(source.compress(Bitmap.CompressFormat.PNG, 100, output))
                }
                source.recycle()
                val processor = AndroidAvatarImageProcessor(context, idFactory = { "instrumented" })

                val draft = (processor.prepare(uri.toString()) as AvatarImageResult.Success).value
                assertEquals(800, draft.width)
                assertEquals(400, draft.height)
                assertTrue(File(draft.absolutePath).isFile)

                val jpeg =
                    (
                        processor.crop(draft, AvatarCrop(0.5f, 0.5f, 1f)) as
                            AvatarImageResult.Success
                    ).value
                assertTrue(jpeg.size < 2 * 1024 * 1024)
                assertEquals(0xFF.toByte(), jpeg.first())
                assertEquals(0xD9.toByte(), jpeg.last())
                val result = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)
                assertEquals(512, result.width)
                assertEquals(512, result.height)
                result.recycle()

                processor.delete(draft)
                assertFalse(File(draft.absolutePath).exists())
            } finally {
                context.contentResolver.delete(uri, null, null)
            }
        }
}
