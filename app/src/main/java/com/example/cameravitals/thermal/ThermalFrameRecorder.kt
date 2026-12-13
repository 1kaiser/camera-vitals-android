package com.example.cameravitals.thermal

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.cameravitals.camera.NormalizedRect
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

object ThermalRawCodec {
    fun encodeShortsLe(shorts: ShortArray): ByteArray {
        val out = ByteArray(shorts.size * 2)
        for (i in shorts.indices) {
            val v = shorts[i].toInt()
            out[i * 2] = (v and 0xFF).toByte()
            out[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
        }
        return out
    }

    fun decodeShortsLe(bytes: ByteArray): ShortArray {
        val count = bytes.size / 2
        val out = ShortArray(count)
        for (i in 0 until count) {
            val lo = bytes[i * 2].toInt() and 0xFF
            val hi = bytes[i * 2 + 1].toInt() and 0xFF
            out[i] = ((hi shl 8) or lo).toShort()
        }
        return out
    }
}

data class ThermalRecordingStats(
    val isRecording: Boolean = false,
    val sessionName: String = "",
    val sessionDirPath: String = "",
    val framesSaved: Int = 0,
    val droppedFrames: Int = 0
)

/**
 * Non-blocking asynchronous raw 16-bit thermal frame recorder.
 * Writes lossless little-endian uint16 `.raw` matrices (`256x192` = 98,304 B) plus
 * `thermal_frames.csv` and `session_meta.json` using a bounded queue so USB bulk transfers never stall.
 */
class ThermalFrameRecorder(private val rootSessionsDir: File) {
    constructor(context: Context) : this(
        context.getExternalFilesDir("thermal_sessions") ?: File(context.filesDir, "thermal_sessions")
    )

    private data class QueuedFrame(
        val sessionDir: File,
        val frameIdx: Int,
        val timestampMs: Long,
        val rawU16: ShortArray,
        val width: Int,
        val height: Int,
        val minC: Float,
        val roiMeanC: Double,
        val refMeanC: Double,
        val centerC: Float,
        val maxC: Float,
        val hrBpm: Double?,
        val rgbRrBrMin: Double?,
        val thermalRrBrMin: Double?,
        val cameraFacing: String,
        val thermalRotDeg: Int,
        val profileSlug: String,
        val rgbBreathCount: Int,
        val thermalBreathCount: Int,
        val thermalFaceBox: NormalizedRect?,
        val thermalNostrilBox: NormalizedRect?,
        val rgbFaceBox: NormalizedRect?,
        val headYawDeg: Double?,
        val headPitchDeg: Double?,
        val headRollDeg: Double?
    )

    companion object {
        private const val TAG = "ThermalFrameRecorder"
        private const val QUEUE_CAPACITY = 32
        private const val CSV_HEADER =
            "frame_idx,timestamp_ms,raw_file,width,height,min_c,roi_mean_c,ref_mean_c,center_c,max_c,hr_bpm,rgb_rr_br_min,thermal_rr_br_min,camera_facing,thermal_rot_deg,profile_slug,rgb_breath_count,thermal_breath_count,thermal_face_box,thermal_nostril_box,rgb_face_box,head_yaw_deg,head_pitch_deg,head_roll_deg"
    }

    private val queue = ArrayBlockingQueue<QueuedFrame>(QUEUE_CAPACITY)
    private val writerExecutor: ExecutorService = Executors.newSingleThreadExecutor { r ->
        Thread(r, "ThermalRecorder-Writer").apply { isDaemon = true }
    }

    private val recording = AtomicBoolean(false)
    private val isShutdown = AtomicBoolean(false)
    private val workerStarted = AtomicBoolean(false)

    private val frameIdx = AtomicInteger(0)
    private val framesSaved = AtomicInteger(0)
    private val droppedFrames = AtomicInteger(0)
    private val lastAcceptedMs = AtomicLong(-1L)

    @Volatile private var activeDir: File? = null
    @Volatile private var startMs: Long = 0L
    @Volatile private var minIntervalMs: Long = 40L
    @Volatile private var lastCalibrationMode: String = "ht203u_linear"
    @Volatile private var lastWidth: Int = Xtherm.WIDTH
    @Volatile private var lastHeight: Int = Xtherm.HEIGHT
    @Volatile private var lastRoi: NormalizedRect = NormalizedRect(0.38f, 0.36f, 0.24f, 0.22f)
    @Volatile private var lastFacing: String = "front"
    @Volatile private var lastRotDeg: Int = 90
    @Volatile private var lastProfileSlug: String = "guest"
    @Volatile private var lastRgbBreathCount: Int = 0
    @Volatile private var lastThermalBreathCount: Int = 0
    @Volatile private var lastThermalFaceBox: NormalizedRect? = null
    @Volatile private var lastRgbFaceBox: NormalizedRect? = null

    fun isRecording(): Boolean = recording.get()

    fun getStats(): ThermalRecordingStats {
        val dir = activeDir
        return ThermalRecordingStats(
            isRecording = recording.get(),
            sessionName = dir?.name ?: "",
            sessionDirPath = dir?.absolutePath ?: "",
            framesSaved = framesSaved.get(),
            droppedFrames = droppedFrames.get()
        )
    }

    fun startSession(targetFps: Int = 25, profileSlug: String = "guest"): File {
        if (isShutdown.get()) throw IllegalStateException("ThermalFrameRecorder shut down")
        if (recording.get()) stopSession()
        if (workerStarted.compareAndSet(false, true)) {
            writerExecutor.execute(::writerLoop)
        }

        val cleanSlug = profileSlug.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_]+"), "_")
            .trim('_')
        lastProfileSlug = cleanSlug.ifBlank { "guest" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val parentDir = if (cleanSlug.isNotBlank()) File(rootSessionsDir, cleanSlug) else rootSessionsDir
        val dir = File(parentDir, "thermal_$stamp").apply { mkdirs() }
        File(dir, "thermal_frames.csv").writeText("$CSV_HEADER\n")

        frameIdx.set(0)
        framesSaved.set(0)
        droppedFrames.set(0)
        lastAcceptedMs.set(-1L)
        minIntervalMs = if (targetFps > 0) (1000L / targetFps).coerceAtLeast(10L) else 0L
        startMs = System.currentTimeMillis()
        activeDir = dir
        recording.set(true)
        return dir
    }

    fun enqueueFrame(
        frame: ThermalFrameData,
        roiMeanC: Double,
        refMeanC: Double,
        roi: NormalizedRect,
        hrBpm: Double?,
        rgbRrBrMin: Double?,
        thermalRrBrMin: Double?,
        cameraFacing: String,
        thermalRotDeg: Int,
        profileSlug: String = lastProfileSlug,
        rgbBreathCount: Int = 0,
        thermalBreathCount: Int = 0,
        thermalFaceBox: NormalizedRect? = null,
        rgbFaceBox: NormalizedRect? = null,
        headYawDeg: Double? = null,
        headPitchDeg: Double? = null,
        headRollDeg: Double? = null
    ): Boolean {
        if (!recording.get()) return false
        val dir = activeDir ?: return false
        val prev = lastAcceptedMs.get()
        if (prev >= 0 && frame.timestampMs - prev < minIntervalMs) {
            return false
        }
        lastAcceptedMs.set(frame.timestampMs)
        lastCalibrationMode = frame.calibrationMode
        lastWidth = frame.width
        lastHeight = frame.height
        lastRoi = roi
        lastFacing = cameraFacing
        lastRotDeg = thermalRotDeg
        val activeSlug = profileSlug.ifBlank { lastProfileSlug }
        lastProfileSlug = activeSlug
        lastRgbBreathCount = rgbBreathCount
        lastThermalBreathCount = thermalBreathCount
        lastThermalFaceBox = thermalFaceBox
        lastRgbFaceBox = rgbFaceBox

        val idx = frameIdx.getAndIncrement()
        val ok = queue.offer(
            QueuedFrame(
                sessionDir = dir,
                frameIdx = idx,
                timestampMs = frame.timestampMs,
                rawU16 = frame.rawU16.copyOf(),
                width = frame.width,
                height = frame.height,
                minC = frame.minTempC,
                roiMeanC = roiMeanC,
                refMeanC = refMeanC,
                centerC = frame.centerTempC,
                maxC = frame.maxTempC,
                hrBpm = hrBpm,
                rgbRrBrMin = rgbRrBrMin,
                thermalRrBrMin = thermalRrBrMin,
                cameraFacing = cameraFacing,
                thermalRotDeg = thermalRotDeg,
                profileSlug = activeSlug,
                rgbBreathCount = rgbBreathCount,
                thermalBreathCount = thermalBreathCount,
                thermalFaceBox = thermalFaceBox,
                thermalNostrilBox = roi,
                rgbFaceBox = rgbFaceBox,
                headYawDeg = headYawDeg,
                headPitchDeg = headPitchDeg,
                headRollDeg = headRollDeg
            )
        )
        if (!ok) droppedFrames.incrementAndGet()
        return ok
    }

    fun stopSession(): File? {
        if (!recording.compareAndSet(true, false)) return activeDir
        val dir = activeDir ?: return null

        // Drain bounded queue cleanly (up to 3s)
        val deadline = System.currentTimeMillis() + 3000L
        while (queue.isNotEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(20L)
        }
        writeSessionMeta(dir)
        return dir
    }

    fun shutdown() {
        stopSession()
        if (isShutdown.compareAndSet(false, true)) {
            writerExecutor.shutdown()
            try { writerExecutor.awaitTermination(1500L, TimeUnit.MILLISECONDS) } catch (_: InterruptedException) {}
        }
    }

    private fun writerLoop() {
        while (!isShutdown.get() || queue.isNotEmpty()) {
            val item = try {
                queue.poll(150L, TimeUnit.MILLISECONDS)
            } catch (_: InterruptedException) {
                continue
            } ?: continue
            try {
                writeQueuedFrame(item)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed writing thermal frame ${item.frameIdx}", t)
            }
        }
    }

    private fun writeQueuedFrame(item: QueuedFrame) {
        val rawName = String.format(Locale.US, "%08d_thermal.raw", item.frameIdx)
        val bytes = ThermalRawCodec.encodeShortsLe(item.rawU16)
        BufferedOutputStream(FileOutputStream(File(item.sessionDir, rawName))).use { it.write(bytes) }

        val row = String.format(
            Locale.US,
            "%d,%d,%s,%d,%d,%.3f,%.3f,%s,%.3f,%.3f,%s,%s,%s,%s,%d,%s,%d,%d,%s,%s,%s,%s,%s,%s",
            item.frameIdx,
            item.timestampMs,
            rawName,
            item.width,
            item.height,
            item.minC,
            item.roiMeanC,
            if (item.refMeanC.isFinite()) String.format(Locale.US, "%.3f", item.refMeanC) else "",
            item.centerC,
            item.maxC,
            item.hrBpm?.let { String.format(Locale.US, "%.2f", it) } ?: "",
            item.rgbRrBrMin?.let { String.format(Locale.US, "%.2f", it) } ?: "",
            item.thermalRrBrMin?.let { String.format(Locale.US, "%.2f", it) } ?: "",
            item.cameraFacing,
            item.thermalRotDeg,
            item.profileSlug,
            item.rgbBreathCount,
            item.thermalBreathCount,
            formatBoxCompact(item.thermalFaceBox),
            formatBoxCompact(item.thermalNostrilBox),
            formatBoxCompact(item.rgbFaceBox),
            item.headYawDeg?.let { String.format(Locale.US, "%.1f", it) } ?: "",
            item.headPitchDeg?.let { String.format(Locale.US, "%.1f", it) } ?: "",
            item.headRollDeg?.let { String.format(Locale.US, "%.1f", it) } ?: ""
        )
        FileOutputStream(File(item.sessionDir, "thermal_frames.csv"), true).bufferedWriter().use { bw ->
            bw.write(row)
            bw.newLine()
        }
        framesSaved.incrementAndGet()
    }

    private fun writeSessionMeta(dir: File) {
        val stopMs = System.currentTimeMillis()
        val elapsed = (stopMs - startMs) / 1000.0
        val deviceStr = "${Build.MANUFACTURER ?: "unknown"} ${Build.MODEL ?: "unknown"}".trim().replace("\"", "'")
        val json = """
            {
              "device": "$deviceStr",
              "profile_slug": "$lastProfileSlug",
              "resolution": "${lastWidth}x$lastHeight",
              "dtype": "uint16_le",
              "calibration_mode": "$lastCalibrationMode",
              "frames_saved": ${framesSaved.get()},
              "dropped_frames": ${droppedFrames.get()},
              "elapsed_sec": ${String.format(Locale.US, "%.3f", elapsed)},
              "camera_facing": "$lastFacing",
              "thermal_rotation_deg": $lastRotDeg,
              "rgb_breath_count": $lastRgbBreathCount,
              "thermal_breath_count": $lastThermalBreathCount,
              "thermal_roi": {
                "x": ${String.format(Locale.US, "%.4f", lastRoi.x)},
                "y": ${String.format(Locale.US, "%.4f", lastRoi.y)},
                "w": ${String.format(Locale.US, "%.4f", lastRoi.w)},
                "h": ${String.format(Locale.US, "%.4f", lastRoi.h)}
              },
              "thermal_nostril_box": "${formatBoxCompact(lastRoi)}",
              "thermal_face_box": "${formatBoxCompact(lastThermalFaceBox)}",
              "rgb_face_box": "${formatBoxCompact(lastRgbFaceBox)}"
            }
        """.trimIndent()
        File(dir, "session_meta.json").writeText(json)
    }

    private fun formatBoxCompact(box: NormalizedRect?): String =
        box?.let { String.format(Locale.US, "%.3f;%.3f;%.3f;%.3f", it.x, it.y, it.w, it.h) } ?: ""
}
