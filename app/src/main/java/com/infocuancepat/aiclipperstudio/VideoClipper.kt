package com.infocuancepat.aiclipperstudio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import java.io.File
import java.nio.ByteBuffer

/**
 * Creates a real local MP4 trim. This is a deterministic cut from the start,
 * not AI highlight detection.
 */
fun trimVideoFromStart(context: Context, source: Uri, durationSeconds: Int): File {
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

        muxer.start()
        muxerStarted = true

        val buffer = ByteBuffer.allocateDirect(maxBufferSize.coerceAtMost(32 * 1024 * 1024))
        val info = MediaCodec.BufferInfo()
        val endTimeUs = durationSeconds * 1_000_000L

        while (true) {
            val sourceTrack = extractor.sampleTrackIndex
            val sampleTime = extractor.sampleTime
            if (sourceTrack < 0 || sampleTime < 0 || sampleTime >= endTimeUs) break

            val outputTrack = trackMap[sourceTrack]
            if (outputTrack != null) {
                buffer.clear()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                info.set(0, sampleSize, sampleTime, extractor.sampleFlags)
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
