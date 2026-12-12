package com.infocuancepat.aiclipperstudio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import java.io.File
import java.nio.ByteBuffer

/** Reads source duration in whole seconds. Returns null when metadata is unavailable. */
fun getVideoDurationSeconds(context: Context, source: Uri): Int? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, source)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()
            ?.div(1_000L)
            ?.toInt()
            ?.takeIf { it > 0 }
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

/**
 * Copies a keyframe-aligned segment from a local video into a new MP4.
 *
 * This is a fast stream-copy operation: the actual first frame may begin at the
 * previous video keyframe (a small pre-roll), because no video re-encoding occurs.
 * It is a deterministic trim, not AI highlight detection.
 */
fun trimVideoSegment(
    context: Context,
    source: Uri,
    startSeconds: Int,
    durationSeconds: Int
): File {
    require(startSeconds >= 0) { "Waktu mulai tidak boleh negatif." }
    require(durationSeconds > 0) { "Durasi klip harus lebih dari 0 detik." }

    val extractor = MediaExtractor()
    var muxer: MediaMuxer? = null
    var muxerStarted = false
    var output: File? = null

    try {
        extractor.setDataSource(context, source, null)

        val trackMap = mutableMapOf<Int, Int>()
        var hasVideo = false
        var maxBufferSize = 1024 * 1024

        for (trackIndex in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                val outputTrack = trackMap.size
                trackMap[trackIndex] = outputTrack
                muxer = muxer ?: run {
                    val directory = File(context.getExternalFilesDir("Movies"), "AIClipperStudio")
                    if (!directory.exists() && !directory.mkdirs()) {
                        throw IllegalStateException("Tidak bisa membuat folder hasil video.")
                    }
                    output = File(directory, "clip_${System.currentTimeMillis()}.mp4")
                    MediaMuxer(output!!.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                }
                muxer.addTrack(format)
                if (mime.startsWith("video/")) hasVideo = true
                if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                }
                extractor.selectTrack(trackIndex)
            }
        }

        if (!hasVideo || trackMap.isEmpty() || muxer == null || output == null) {
            throw IllegalArgumentException("File tidak berisi trek video yang bisa diproses.")
        }

        val requestedStartUs = startSeconds * 1_000_000L
        val requestedEndUs = requestedStartUs + durationSeconds * 1_000_000L
        extractor.seekTo(requestedStartUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val firstSampleUs = extractor.sampleTime
        if (firstSampleUs < 0L) {
            throw IllegalArgumentException("Tidak ada frame video pada rentang waktu yang dipilih.")
        }

        muxer.start()
        muxerStarted = true

        var buffer = ByteBuffer.allocateDirect(maxBufferSize.coerceAtLeast(1024 * 1024))
        val info = MediaCodec.BufferInfo()

        while (true) {
            val sourceTrack = extractor.sampleTrackIndex
            val sampleTimeUs = extractor.sampleTime
            if (sourceTrack < 0 || sampleTimeUs < 0L || sampleTimeUs >= requestedEndUs) break

            val outputTrack = trackMap[sourceTrack]
            if (outputTrack != null && sampleTimeUs >= firstSampleUs) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                if (sampleSize > buffer.capacity()) {
                    buffer = ByteBuffer.allocateDirect(sampleSize)
                    extractor.readSampleData(buffer, 0)
                }
                info.set(0, sampleSize, sampleTimeUs - firstSampleUs, extractor.sampleFlags)
                buffer.position(0)
                buffer.limit(sampleSize)
                muxer.writeSampleData(outputTrack, buffer, info)
            }
            if (!extractor.advance()) break
        }

        muxer.stop()
        muxerStarted = false
        val result = output
        if (result == null || !result.exists() || result.length() == 0L) {
            throw IllegalStateException("Video tidak menghasilkan file klip.")
        }
        return result
    } catch (error: Exception) {
        output?.delete()
        throw error
    } finally {
        if (muxerStarted) runCatching { muxer?.stop() }
        runCatching { muxer?.release() }
        runCatching { extractor.release() }
    }
}

/** Backward-compatible helper used by the existing instrumentation test. */
fun trimVideoFromStart(context: Context, source: Uri, durationSeconds: Int): File =
    trimVideoSegment(context, source, startSeconds = 0, durationSeconds = durationSeconds)


/**
 * Publishes a completed MP4 to the public Movies/AIClipperStudio collection.
 * Returns null on Android versions before scoped storage (API 29); callers can
 * keep the app-specific file and share it through FileProvider on those devices.
 */
fun publishVideoToGallery(context: Context, source: File): Uri? {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) return null

    val values = android.content.ContentValues().apply {
        put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, source.name)
        put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        put(
            android.provider.MediaStore.Video.Media.RELATIVE_PATH,
            android.os.Environment.DIRECTORY_MOVIES + "/AIClipperStudio"
        )
        put(android.provider.MediaStore.Video.Media.IS_PENDING, 1)
    }

    val resolver = context.contentResolver
    val collection = android.provider.MediaStore.Video.Media.getContentUri(
        android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY
    )
    val destination = resolver.insert(collection, values)
        ?: throw IllegalStateException("Tidak bisa membuat file video di Galeri.")

    try {
        resolver.openOutputStream(destination, "w")?.use { output ->
            source.inputStream().use { input -> input.copyTo(output) }
        } ?: throw IllegalStateException("Tidak bisa menulis hasil video ke Galeri.")

        val ready = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Video.Media.IS_PENDING, 0)
        }
        resolver.update(destination, ready, null, null)
        return destination
    } catch (error: Exception) {
        resolver.delete(destination, null, null)
        throw error
    }
}
