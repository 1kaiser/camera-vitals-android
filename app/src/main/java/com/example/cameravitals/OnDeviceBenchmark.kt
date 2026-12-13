package com.example.cameravitals

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.cameravitals.core.EulerianRespRateEngine
import com.example.cameravitals.core.PpgHeartRateEngine
import com.example.cameravitals.core.RppgHeartRateEngine
import com.example.cameravitals.core.ThermalFaceTracker
import com.example.cameravitals.core.ThermalRespRateEngine
import com.example.cameravitals.core.VitalsConstants
import com.example.cameravitals.thermal.ThermalRawCodec
import com.example.cameravitals.thermal.Xtherm
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

data class BenchmarkSummary(
    val ppgFrameMs: Double,
    val ppgBpm: Double,
    val rppgFrameMs: Double,
    val rppgBpm: Double,
    val rrFrameMs: Double,
    val rrBrMin: Double,
    val rgbBreathCount: Int,
    val thermalFrameMs: Double,
    val thermalRrBrMin: Double,
    val thermalBreathCount: Int,
    val thermalTrackerFrameMs: Double,
    val rawEncodeMs: Double,
    val passed: Boolean,
    val outputPath: String
)

/**
 * Self-contained on-device CPU benchmark invoked via `--ez run_bench true`
 * to measure per-frame latency and algorithmic accuracy directly on Android hardware.
 */
object OnDeviceBenchmark {
    private const val TAG = "CameraVitalsBench"

    fun runAndSave(context: Context): BenchmarkSummary {
        val benchDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "bench")
        return run(benchDir)
    }

    fun run(benchDir: File? = null): BenchmarkSummary {
        // 1. Finger PPG (20s @ 30 FPS = 600 frames, true = 72.0 BPM)
        val ppg = PpgHeartRateEngine()
        val ppgT0 = System.nanoTime()
        for (i in 0 until 600) {
            val tMs = i * (1000.0 / 30.0)
            val p = 2.4 * sin(2.0 * PI * (72.0 / 60.0) * (tMs / 1000.0))
            ppg.addSingleRoiSample(tMs, 196.0 + p, 48.0 + 0.4 * p, 20.0)
        }
        val ppgEst = ppg.estimate(targetDurationSec = 20.0)
        val ppgPerFrameMs = (System.nanoTime() - ppgT0) / 1_000_000.0 / 600.0

        // 2. Facial rPPG POS+CHROM (20s @ 30 FPS = 600 frames, true = 64.0 BPM)
        val rppg = RppgHeartRateEngine()
        val rppgT0 = System.nanoTime()
        for (i in 0 until 600) {
            val tMs = i * (1000.0 / 30.0)
            val p = sin(2.0 * PI * (64.0 / 60.0) * (tMs / 1000.0))
            rppg.addFaceRgbSample(tMs, 175.0 + 0.25 * p, 132.0 + 0.70 * p, 112.0 + 0.18 * p)
        }
        val rppgEst = rppg.estimate(targetDurationSec = 20.0)
        val rppgPerFrameMs = (System.nanoTime() - rppgT0) / 1_000_000.0 / 600.0

        // 3. Eulerian Riesz Pyramid RR (20s @ 24 FPS = 480 frames, 80x96 patch, true = 16.0 br/min)
        val w = VitalsConstants.DEFAULT_TORSO_WIDTH
        val h = VitalsConstants.DEFAULT_TORSO_HEIGHT
        val rr = EulerianRespRateEngine(width = w, height = h)
        val patch = FloatArray(w * h)
        val rrT0 = System.nanoTime()
        for (i in 0 until 480) {
            val tMs = i * (1000.0 / 24.0)
            val dy = 1.4 * sin(2.0 * PI * (16.0 / 60.0) * (tMs / 1000.0))
            for (py in 0 until h) {
                val ys = py - dy
                val stripe = 0.28 * sin(2.0 * PI * ys / 11.0) + 0.16 * cos(2.0 * PI * ys / 19.0)
                val rowOff = py * w
                for (px in 0 until w) {
                    val grid = 0.12 * cos(2.0 * PI * px / 15.0) * exp(-((ys - 32.0) * (ys - 32.0)) / 400.0)
                    patch[rowOff + px] = (0.50 + stripe + grid).toFloat().coerceIn(0f, 1f)
                }
            }
            rr.addLumaFrame(tMs, patch)
        }
        val rrEst = rr.estimate(targetDurationSec = 20.0)
        val rrPerFrameMs = (System.nanoTime() - rrT0) / 1_000_000.0 / 480.0

        // 4. Thermal Airflow RR (20s @ 25 FPS = 500 frames, true = 18.0 br/min) + Raw LE encode
        val thermal = ThermalRespRateEngine()
        val thermalT0 = System.nanoTime()
        for (i in 0 until 500) {
            val tMs = i * 40.0
            val tSec = tMs / 1000.0
            val drift = 0.03 * tSec
            val breath = 0.55 * sin(2.0 * PI * (18.0 / 60.0) * tSec)
            thermal.addThermalSample(tMs, 32.0 + drift + breath, 31.2 + drift, 22.0, 36.0)
        }
        val thermalEst = thermal.estimate(targetDurationSec = 20.0)
        val thermalPerFrameMs = (System.nanoTime() - thermalT0) / 1_000_000.0 / 500.0

        val sampleU16 = ShortArray(Xtherm.PIXELS) { (4800 + (it % 500)).toShort() }
        val encT0 = System.nanoTime()
        for (i in 0 until 100) {
            ThermalRawCodec.encodeShortsLe(sampleU16)
        }
        val rawEncodeMs = (System.nanoTime() - encT0) / 1_000_000.0 / 100.0

        // 5. Two-Stage Zero-ML Thermal Face + Nostril Tracker (90 frames @ 192x256 upright)
        val tw = 192
        val th = 256
        val tracker = ThermalFaceTracker()
        val thermalGrid = FloatArray(tw * th)
        var lastLocked = false
        val trkT0 = System.nanoTime()
        for (i in 0 until 90) {
            val tMs = i * 40.0
            val tSec = tMs / 1000.0
            val hcx = 96.0 + 12.0 * sin(0.6 * tSec)
            val hcy = 82.0 + 5.0 * cos(0.5 * tSec)
            for (y in 0 until th) {
                val dyHead = (y - hcy) / 36.0
                val dyTorso = (y - (hcy + 102.0)) / 56.0
                val row = y * tw
                for (x in 0 until tw) {
                    val dxHead = (x - hcx) / 28.0
                    val dxTorso = (x - hcx) / 58.0
                    var temp = 22.0f
                    if (dxHead * dxHead + dyHead * dyHead <= 1.0) {
                        temp = 35.4f
                        val eyeL = ((x - (hcx - 10.0)) * (x - (hcx - 10.0)) + (y - (hcy - 8.0)) * (y - (hcy - 8.0))) < 20.0
                        val eyeR = ((x - (hcx + 10.0)) * (x - (hcx + 10.0)) + (y - (hcy - 8.0)) * (y - (hcy - 8.0))) < 20.0
                        if (eyeL || eyeR) temp = 36.2f
                        val noseDist = (x - hcx) * (x - hcx) / 36.0 + (y - (hcy + 12.0)) * (y - (hcy + 12.0)) / 25.0
                        if (noseDist < 1.0) {
                            temp = (32.8 + 0.5 * sin(2.0 * PI * (18.0 / 60.0) * tSec)).toFloat()
                        }
                    } else if (y > hcy + 46.0 && dxTorso * dxTorso + dyTorso * dyTorso <= 1.0) {
                        temp = 30.2f
                    }
                    thermalGrid[row + x] = temp
                }
            }
            val tr = tracker.update(tMs, thermalGrid, tw, th)
            lastLocked = tr.locked
        }
        val thermalTrackerFrameMs = (System.nanoTime() - trkT0) / 1_000_000.0 / 90.0

        val passed = abs(ppgEst.bpm - 72.0) <= 1.0 &&
            abs(rppgEst.bpm - 64.0) <= 1.5 &&
            abs(rrEst.breathsPerMin - 16.0) <= 0.6 &&
            rrEst.breathCount >= 4 &&
            abs(thermalEst.breathsPerMin - 18.0) <= 0.6 &&
            thermalEst.breathCount >= 4 &&
            lastLocked

        val outFile = benchDir?.let {
            if (!it.exists()) it.mkdirs()
            File(it, "vitals_bench_result.json")
        }
        val mfg = Build.MANUFACTURER ?: "JVM"
        val mdl = Build.MODEL ?: "Host"
        val abi = Build.SUPPORTED_ABIS?.firstOrNull() ?: "jvm"
        val json = """
            {
              "device": "$mfg $mdl",
              "abi": "$abi",
              "torso_patch": "${w}x$h",
              "ppg_true_bpm": 72.0,
              "ppg_est_bpm": ${String.format(Locale.US, "%.2f", ppgEst.bpm)},
              "ppg_sqi": ${String.format(Locale.US, "%.3f", ppgEst.confidenceSqi)},
              "ppg_ms_per_frame": ${String.format(Locale.US, "%.3f", ppgPerFrameMs)},
              "rppg_true_bpm": 64.0,
              "rppg_est_bpm": ${String.format(Locale.US, "%.2f", rppgEst.bpm)},
              "rppg_sqi": ${String.format(Locale.US, "%.3f", rppgEst.confidenceSqi)},
              "rppg_ms_per_frame": ${String.format(Locale.US, "%.3f", rppgPerFrameMs)},
              "rr_true_br_min": 16.0,
              "rr_est_br_min": ${String.format(Locale.US, "%.2f", rrEst.breathsPerMin)},
              "rr_sqi": ${String.format(Locale.US, "%.3f", rrEst.confidenceSqi)},
              "rgb_breath_count": ${rrEst.breathCount},
              "rr_ms_per_frame": ${String.format(Locale.US, "%.3f", rrPerFrameMs)},
              "thermal_true_br_min": 18.0,
              "thermal_est_br_min": ${String.format(Locale.US, "%.2f", thermalEst.breathsPerMin)},
              "thermal_sqi": ${String.format(Locale.US, "%.3f", thermalEst.confidenceSqi)},
              "thermal_breath_count": ${thermalEst.breathCount},
              "thermal_ms_per_frame": ${String.format(Locale.US, "%.3f", thermalPerFrameMs)},
              "thermal_tracker_ms_per_frame": ${String.format(Locale.US, "%.3f", thermalTrackerFrameMs)},
              "thermal_tracker_locked": $lastLocked,
              "raw_256x192_encode_ms": ${String.format(Locale.US, "%.3f", rawEncodeMs)},
              "passed": $passed
            }
        """.trimIndent()
        if (outFile != null) {
            outFile.writeText(json)
            Log.i(TAG, "Benchmark complete (passed=$passed) -> ${outFile.absolutePath}\n$json")
        }

        return BenchmarkSummary(
            ppgFrameMs = ppgPerFrameMs,
            ppgBpm = ppgEst.bpm,
            rppgFrameMs = rppgPerFrameMs,
            rppgBpm = rppgEst.bpm,
            rrFrameMs = rrPerFrameMs,
            rrBrMin = rrEst.breathsPerMin,
            rgbBreathCount = rrEst.breathCount,
            thermalFrameMs = thermalPerFrameMs,
            thermalRrBrMin = thermalEst.breathsPerMin,
            thermalBreathCount = thermalEst.breathCount,
            thermalTrackerFrameMs = thermalTrackerFrameMs,
            rawEncodeMs = rawEncodeMs,
            passed = passed,
            outputPath = outFile?.absolutePath ?: ""
        )
    }
}
