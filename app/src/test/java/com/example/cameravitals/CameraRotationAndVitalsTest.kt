package com.example.cameravitals

import com.example.cameravitals.camera.UprightFrameMapper
import com.example.cameravitals.core.EulerianRespRateEngine
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.PpgHeartRateEngine
import com.example.cameravitals.core.RppgHeartRateEngine
import com.example.cameravitals.core.VitalsConstants
import com.example.cameravitals.core.VitalsSessionCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class CameraRotationAndVitalsTest {

    @Test
    fun uprightToRawNormHandlesAllRotationsAndMirroring() {
        // 0 deg unmirrored -> identity
        val (x0, y0) = UprightFrameMapper.uprightToRawNorm(0.25f, 0.75f, 0, mirrorHorizontal = false)
        assertEquals(0.25f, x0, 1e-5f)
        assertEquals(0.75f, y0, 1e-5f)

        // 90 deg CW: upright top (v=0) maps to raw x=0; upright right (u=1) maps to raw y=0
        val (x90, y90) = UprightFrameMapper.uprightToRawNorm(1.0f, 0.0f, 90, mirrorHorizontal = false)
        assertEquals(0.0f, x90, 1e-5f)
        assertEquals(0.0f, y90, 1e-5f)

        // 270 deg CW (typical Android front portrait sensor): upright top (v=0) maps to raw x=1
        val (x270, y270) = UprightFrameMapper.uprightToRawNorm(0.2f, 0.0f, 270, mirrorHorizontal = true)
        assertEquals(1.0f, x270, 1e-5f)
        assertEquals(0.8f, y270, 1e-5f)

        // 180 deg unmirrored
        val (x180, y180) = UprightFrameMapper.uprightToRawNorm(0.2f, 0.3f, 180, mirrorHorizontal = false)
        assertEquals(0.8f, x180, 1e-5f)
        assertEquals(0.7f, y180, 1e-5f)
    }

    @Test
    fun yuvToRgbConvertsSkinAndNeutralCorrectly() {
        val out = DoubleArray(3)
        // Neutral gray (Y=128, U=128, V=128) -> (128, 128, 128)
        UprightFrameMapper.yuvToRgb(128, 128, 128, out)
        assertEquals(128.0, out[0], 0.5)
        assertEquals(128.0, out[1], 0.5)
        assertEquals(128.0, out[2], 0.5)

        // Red-dominant fingertip (high V)
        UprightFrameMapper.yuvToRgb(100, 100, 190, out)
        assertTrue(out[0] > out[1] && out[0] > out[2])
    }

    @Test
    fun coordinatorProducesValidSnapshotInFingerPpgMode() {
        val coord = VitalsSessionCoordinator(mode = MeasurementMode.FINGER_PPG, targetDurationSec = 15.0)
        for (i in 0 until 450) {
            val tMs = i * (1000.0 / 30.0)
            val pulse = 2.5 * sin(2.0 * PI * (68.0 / 60.0) * (tMs / 1000.0))
            val rgb = doubleArrayOf(196.0 + pulse, 48.0 + 0.4 * pulse, 20.0)
            coord.pushFingerPpgRois(tMs, rgb, rgb, rgb, rgb, rgb)
        }
        val snap = coord.snapshot(forceRecompute = true)
        val bpm = snap.heartRate?.bpm ?: 0.0
        assertTrue("Expected ~68 BPM, got $bpm", abs(bpm - 68.0) <= 0.8)
    }

    @Test
    fun benchmarkHostJvmThroughputAndAccuracy() {
        // Warm up JIT briefly then measure 20s streams across all 3 engines
        val ppg = PpgHeartRateEngine()
        val ppgT0 = System.nanoTime()
        for (i in 0 until 600) {
            val tMs = i * (1000.0 / 30.0)
            val p = 2.4 * sin(2.0 * PI * (72.0 / 60.0) * (tMs / 1000.0))
            ppg.addSingleRoiSample(tMs, 196.0 + p, 48.0 + 0.4 * p, 20.0)
        }
        val ppgEst = ppg.estimate(20.0)
        val ppgMsPerFrame = (System.nanoTime() - ppgT0) / 1_000_000.0 / 600.0

        val rppg = RppgHeartRateEngine()
        val rppgT0 = System.nanoTime()
        for (i in 0 until 600) {
            val tMs = i * (1000.0 / 30.0)
            val p = sin(2.0 * PI * (64.0 / 60.0) * (tMs / 1000.0))
            rppg.addFaceRgbSample(tMs, 175.0 + 0.25 * p, 132.0 + 0.70 * p, 112.0 + 0.18 * p)
        }
        val rppgEst = rppg.estimate(20.0)
        val rppgMsPerFrame = (System.nanoTime() - rppgT0) / 1_000_000.0 / 600.0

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
        val rrEst = rr.estimate(20.0)
        val rrMsPerFrame = (System.nanoTime() - rrT0) / 1_000_000.0 / 480.0

        println(
            "HOST_JVM_BENCH: ppg=${"%.3f".format(ppgMsPerFrame)}ms (${"%.2f".format(ppgEst.bpm)} BPM), " +
                "rppg=${"%.3f".format(rppgMsPerFrame)}ms (${"%.2f".format(rppgEst.bpm)} BPM), " +
                "rr=${"%.3f".format(rrMsPerFrame)}ms (${"%.2f".format(rrEst.breathsPerMin)} br/min)"
        )

        assertTrue("Expected PPG ~72 BPM, got ${ppgEst.bpm}", abs(ppgEst.bpm - 72.0) <= 0.6)
        assertTrue("Expected rPPG ~64 BPM, got ${rppgEst.bpm}", abs(rppgEst.bpm - 64.0) <= 1.2)
        assertTrue("Expected RR ~16 br/min, got ${rrEst.breathsPerMin}", abs(rrEst.breathsPerMin - 16.0) <= 0.6)
        assertTrue("Expected RR < 10 ms/frame on JVM, got $rrMsPerFrame", rrMsPerFrame < 10.0)
    }
}
