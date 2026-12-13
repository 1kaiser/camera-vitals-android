package com.example.cameravitals

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.cameravitals.core.EulerianRespRateEngine
import com.example.cameravitals.core.PpgHeartRateEngine
import com.example.cameravitals.core.RppgHeartRateEngine
import com.example.cameravitals.core.ThermalRespRateEngine
import com.example.cameravitals.core.VitalsConstants
import com.example.cameravitals.thermal.ThermalRawCodec
import com.example.cameravitals.thermal.Xtherm
import java.io.File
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
    val thermalFrameMs: Double,
    val thermalRrBrMin: Double,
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

        val passed = abs(ppgEst.bpm - 72.0) <= 1.0 &&
            abs(rppgEst.bpm - 64.0) <= 1.5 &&
            abs(rrEst.breathsPerMin - 16.0) <= 0.6 &&
            abs(thermalEst.breathsPerMin - 18.0) <= 0.6

        val benchDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "bench")
        if (!benchDir.exists()) benchDir.mkdirs()
        val outFile = File(benchDir, "vitals_bench_result.json")
        val json = """
            {
              "device": "${Build.MANUFACTURER} ${Build.MODEL}",
              "abi": "${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"}",
              "torso_patch": "${w}x$h",
              "ppg_true_bpm": 72.0,
              "ppg_est_bpm": ${"%.2f".format(ppgEst.bpm)},
              "ppg_sqi": ${"%.3f".format(ppgEst.confidenceSqi)},
              "ppg_ms_per_frame": ${"%.3f".format(ppgPerFrameMs)},
              "rppg_true_bpm": 64.0,
              "rppg_est_bpm": ${"%.2f".format(rppgEst.bpm)},
              "rppg_sqi": ${"%.3f".format(rppgEst.confidenceSqi)},
              "rppg_ms_per_frame": ${"%.3f".format(rppgPerFrameMs)},
              "rr_true_br_min": 16.0,
              "rr_est_br_min": ${"%.2f".format(rrEst.breathsPerMin)},
              "rr_sqi": ${"%.3f".format(rrEst.confidenceSqi)},
              "rr_ms_per_frame": ${"%.3f".format(rrPerFrameMs)},
              "thermal_true_br_min": 18.0,
              "thermal_est_br_min": ${"%.2f".format(thermalEst.breathsPerMin)},
              "thermal_sqi": ${"%.3f".format(thermalEst.confidenceSqi)},
              "thermal_ms_per_frame": ${"%.3f".format(thermalPerFrameMs)},
              "raw_256x192_encode_ms": ${"%.3f".format(rawEncodeMs)},
              "passed": $passed
            }
        """.trimIndent()
        outFile.writeText(json)
        Log.i(TAG, "Benchmark complete (passed=$passed) -> ${outFile.absolutePath}\n$json")

        return BenchmarkSummary(
            ppgFrameMs = ppgPerFrameMs,
            ppgBpm = ppgEst.bpm,
            rppgFrameMs = rppgPerFrameMs,
            rppgBpm = rppgEst.bpm,
            rrFrameMs = rrPerFrameMs,
            rrBrMin = rrEst.breathsPerMin,
            thermalFrameMs = thermalPerFrameMs,
            thermalRrBrMin = thermalEst.breathsPerMin,
            rawEncodeMs = rawEncodeMs,
            passed = passed,
            outputPath = outFile.absolutePath
        )
    }
}
