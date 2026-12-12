package com.infocuancepat.aiclipperstudio

import android.media.MediaExtractor
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ClipperInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScreenDisplaysWorkingClipControls() {
        composeRule.onNodeWithText("AI CLIPPER STUDIO", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("＋  Pilih video dari perangkat").assertExists()
        composeRule.onNodeWithText("Potong & Ekspor Klip", substring = true).assertExists()
    }

    @Test
    fun trimsSelectedTimeRangeAndProducesPlayableMp4() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val input = File(context.getExternalFilesDir("Movies"), "clipper-test.mp4")
        assertTrue("Test video must be copied to emulator before test", input.exists())

        val output = trimVideoSegment(context, Uri.fromFile(input), startSeconds = 1, durationSeconds = 2)
        assertTrue("Output MP4 must exist", output.exists())
        assertTrue("Output MP4 must not be empty", output.length() > 1_000L)

        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(output.absolutePath)
            val durations = (0 until extractor.trackCount).mapNotNull { index ->
                val format = extractor.getTrackFormat(index)
                if (format.containsKey(android.media.MediaFormat.KEY_DURATION)) {
                    format.getLong(android.media.MediaFormat.KEY_DURATION)
                } else null
            }
            assertTrue("Output must contain a segment close to the selected 2 seconds", durations.any { it in 1_500_000L..2_500_000L })
        } finally {
            extractor.release()
            output.delete()
        }
    }

    @Test
    fun trimsSampleVideoAndProducesPlayableMp4() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val input = File(context.getExternalFilesDir("Movies"), "clipper-test.mp4")
        assertTrue("Test video must be copied to emulator before test", input.exists())

        val output = trimVideoFromStart(context, Uri.fromFile(input), 2)
        assertTrue("Output MP4 must exist", output.exists())
        assertTrue("Output MP4 must not be empty", output.length() > 1_000L)

        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(output.absolutePath)
            val durations = (0 until extractor.trackCount).mapNotNull { index ->
                val format = extractor.getTrackFormat(index)
                if (format.containsKey(android.media.MediaFormat.KEY_DURATION)) {
                    format.getLong(android.media.MediaFormat.KEY_DURATION)
                } else null
            }
            assertTrue("Output must contain a short video/audio track", durations.any { it in 500_000L..2_500_000L })
        } finally {
            extractor.release()
            output.delete()
        }
    }
    @Test
    fun publishesExportToGalleryOnScopedStorageDevices() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) return

        val input = File(context.getExternalFilesDir("Movies"), "clipper-test.mp4")
        assertTrue("Test video must be copied to emulator before test", input.exists())
        val uri = publishVideoToGallery(context, input)
        assertTrue("Export must be published to the public gallery", uri != null)

        try {
            context.contentResolver.openFileDescriptor(uri!!, "r").use { descriptor ->
                assertTrue("Published video must be readable", descriptor != null && descriptor.statSize > 1_000L)
            }
        } finally {
            context.contentResolver.delete(uri!!, null, null)
        }
    }

}
