package com.example.cameravitals

import com.example.cameravitals.camera.NormalizedRect
import com.example.cameravitals.camera.UprightFrameMapper
import com.example.cameravitals.core.EulerianRespRateEngine
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.PpgHeartRateEngine
import com.example.cameravitals.core.RppgHeartRateEngine
import com.example.cameravitals.core.ThermalRespRateEngine
import com.example.cameravitals.core.VitalsConstants
import com.example.cameravitals.core.VitalsSessionCoordinator
import com.example.cameravitals.thermal.ThermalFrameData
import com.example.cameravitals.thermal.ThermalFrameRecorder
import com.example.cameravitals.thermal.ThermalRawCodec
import com.example.cameravitals.thermal.ThermalTempSampler
import com.example.cameravitals.thermal.Xtherm
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class CameraRotationAndVitalsTest {

    @Test
    fun uprightToRawNormHandlesAllRotationsAndMirroring() {
        val (x0, y0) = UprightFrameMapper.uprightToRawNorm(0.25f, 0.75f, 0, mirrorHorizontal = false)
        assertEquals(0.25f, x0, 1e-5f)
        assertEquals(0.75f, y0, 1e-5f)

        val (x90, y90) = UprightFrameMapper.uprightToRawNorm(1.0f, 0.0f, 90, mirrorHorizontal = false)
        assertEquals(0.0f, x90, 1e-5f)
        assertEquals(0.0f, y90, 1e-5f)

        val (x270, y270) = UprightFrameMapper.uprightToRawNorm(0.2f, 0.0f, 270, mirrorHorizontal = true)
        assertEquals(1.0f, x270, 1e-5f)
        assertEquals(0.8f, y270, 1e-5f)

        val (x180, y180) = UprightFrameMapper.uprightToRawNorm(0.2f, 0.3f, 180, mirrorHorizontal = false)
        assertEquals(0.8f, x180, 1e-5f)
        assertEquals(0.7f, y180, 1e-5f)
    }

    @Test
    fun yuvToRgbConvertsSkinAndNeutralCorrectly() {
        val out = DoubleArray(3)
        UprightFrameMapper.yuvToRgb(128, 128, 128, out)
        assertEquals(128.0, out[0], 0.5)
        assertEquals(128.0, out[1], 0.5)
        assertEquals(128.0, out[2], 0.5)

        UprightFrameMapper.yuvToRgb(100, 100, 190, out)
        assertTrue(out[0] > out[1] && out[0] > out[2])
    }

    @Test
    fun xthermLinearCalibrationAndRawLeCodecRoundTrip() {
        assertEquals(3.9f, Xtherm.rawToCelsius(4405), 0.01f)
        assertEquals(100.0f, Xtherm.rawToCelsius(6979), 0.1f)

        val raw = ShortArray(Xtherm.PIXELS) { (4500 + (it % 1024)).toShort() }
        val encoded = ThermalRawCodec.encodeShortsLe(raw)
        assertEquals(Xtherm.PIXELS * 2, encoded.size)
        val decoded = ThermalRawCodec.decodeShortsLe(encoded)
        assertArrayEquals(raw, decoded)
    }

    @Test
    fun thermalSamplerAndCoordinatorTrackSimultaneousRgbAndThermalRr() {
        val w = Xtherm.WIDTH
        val h = Xtherm.HEIGHT
        val tempGrid = FloatArray(w * h) { 29.0f }
        // Place warm region (34.5 C) in center of 256x192 frame
        for (y in (h / 3)..(2 * h / 3)) {
            for (x in (w / 3)..(2 * w / 3)) {
                tempGrid[y * w + x] = 34.5f
            }
        }
        val roiSample = ThermalTempSampler.sampleRoiAndReference(
            tempGridC = tempGrid,
            srcW = w,
            srcH = h,
            rotationDeg = 90,
            mirrorH = false,
            roi = NormalizedRect(0.36f, 0.36f, 0.28f, 0.28f)
        )
        assertTrue("Expected warm center ROI (~34.5 C), got ${roiSample.roiMeanTempC}", roiSample.roiMeanTempC > 33.5)
        assertTrue("Expected cooler ref ring (~29 C), got ${roiSample.refMeanTempC}", roiSample.refMeanTempC < 30.5)

        val coord = VitalsSessionCoordinator(mode = MeasurementMode.RESPIRATORY_ONLY, targetDurationSec = 18.0)
        val tw = VitalsConstants.DEFAULT_TORSO_WIDTH
        val th = VitalsConstants.DEFAULT_TORSO_HEIGHT
        val patch = FloatArray(tw * th)
        for (i in 0 until 432) {
            val tMs = i * (1000.0 / 24.0)
            val tSec = tMs / 1000.0
            val dy = 1.4 * sin(2.0 * PI * (15.0 / 60.0) * tSec)
            for (py in 0 until th) {
                val ys = py - dy
                val v = 0.5 + 0.25 * sin(2.0 * PI * ys / 12.0)
                val off = py * tw
                for (px in 0 until tw) patch[off + px] = v.toFloat().coerceIn(0f, 1f)
            }
            coord.pushTorsoLumaFloats(tMs, patch)
            val noseC = 32.0 + 0.55 * sin(2.0 * PI * (15.0 / 60.0) * tSec)
            coord.pushThermalSample(tMs, noseC, 31.0, 24.0, 36.0)
        }
        val snap = coord.snapshot(forceRecompute = true)
        val delta = snap.rrAgreementDeltaBrMin ?: 99.0
        assertTrue("Expected RGB & Thermal RR agreement <= 0.8 br/min, got $delta", delta <= 0.8)
    }

    @Test
    fun thermalFrameRecorderWritesRawCsvAndMetadata() {
        val tmpRoot = Files.createTempDirectory("thermal_rec_test").toFile()
        try {
            val recorder = ThermalFrameRecorder(tmpRoot)
            val sessionDir = recorder.startSession(targetFps = 25)
            val raw = ShortArray(Xtherm.PIXELS) { (4800 + (it % 200)).toShort() }
            val temps = FloatArray(Xtherm.PIXELS) { 31.5f }

            for (i in 0 until 3) {
                val ok = recorder.enqueueFrame(
                    frame = ThermalFrameData(
                        previewBitmap = null,
                        rawU16 = raw,
                        tempGridC = temps,
                        width = Xtherm.WIDTH,
                        height = Xtherm.HEIGHT,
                        minTempC = 25.0f,
                        centerTempC = 31.5f,
                        maxTempC = 35.0f,
                        calibrationMode = "ht203u_linear",
                        timestampMs = 1000L + i * 50L
                    ),
                    roiMeanC = 32.1,
                    refMeanC = 30.8,
                    roi = NormalizedRect(0.36f, 0.34f, 0.28f, 0.24f),
                    hrBpm = 72.0,
                    rgbRrBrMin = 15.0,
                    thermalRrBrMin = 15.2,
                    cameraFacing = "front",
                    thermalRotDeg = 90
                )
                assertTrue(ok)
            }

            val closedDir = recorder.stopSession()
            recorder.shutdown()
            assertNotNull(closedDir)
            assertEquals(3, recorder.getStats().framesSaved)
            assertTrue(File(sessionDir, "00000000_thermal.raw").length() == (Xtherm.PIXELS * 2).toLong())
            assertTrue(File(sessionDir, "00000002_thermal.raw").exists())
            assertTrue(File(sessionDir, "thermal_frames.csv").readLines().size == 4)
            assertTrue(File(sessionDir, "session_meta.json").readText().contains("ht203u_linear"))
        } finally {
            tmpRoot.deleteRecursively()
        }
    }

    @Test
    fun benchmarkHostJvmThroughputAndAccuracy() {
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

        val thermal = ThermalRespRateEngine()
        val thermalT0 = System.nanoTime()
        for (i in 0 until 500) {
            val tMs = i * 40.0
            val breath = 0.55 * sin(2.0 * PI * (18.0 / 60.0) * (tMs / 1000.0))
            thermal.addThermalSample(tMs, 32.0 + breath, 31.2, 22.0, 36.0)
        }
        val thermalEst = thermal.estimate(20.0)
        val thermalMsPerFrame = (System.nanoTime() - thermalT0) / 1_000_000.0 / 500.0

        println(
            "HOST_JVM_BENCH: ppg=${"%.3f".format(ppgMsPerFrame)}ms (${"%.2f".format(ppgEst.bpm)} BPM), " +
                "rppg=${"%.3f".format(rppgMsPerFrame)}ms (${"%.2f".format(rppgEst.bpm)} BPM), " +
                "rr=${"%.3f".format(rrMsPerFrame)}ms (${"%.2f".format(rrEst.breathsPerMin)} br/min), " +
                "thermal=${"%.3f".format(thermalMsPerFrame)}ms (${"%.2f".format(thermalEst.breathsPerMin)} br/min)"
        )

        assertTrue("Expected PPG ~72 BPM, got ${ppgEst.bpm}", abs(ppgEst.bpm - 72.0) <= 0.6)
        assertTrue("Expected rPPG ~64 BPM, got ${rppgEst.bpm}", abs(rppgEst.bpm - 64.0) <= 1.2)
        assertTrue("Expected RR ~16 br/min, got ${rrEst.breathsPerMin}", abs(rrEst.breathsPerMin - 16.0) <= 0.6)
        assertTrue("Expected Thermal RR ~18 br/min, got ${thermalEst.breathsPerMin}", abs(thermalEst.breathsPerMin - 18.0) <= 0.5)
        assertTrue("Expected RR < 10 ms/frame on JVM, got $rrMsPerFrame", rrMsPerFrame < 10.0)
    }
}
