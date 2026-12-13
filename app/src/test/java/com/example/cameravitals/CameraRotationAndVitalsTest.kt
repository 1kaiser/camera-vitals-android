package com.example.cameravitals

import com.example.cameravitals.camera.Camera2FaceMapper
import com.example.cameravitals.camera.CameraFpsSelector
import com.example.cameravitals.camera.FillCenterViewportMapper
import com.example.cameravitals.camera.NormalizedRect
import com.example.cameravitals.camera.UprightFrameMapper
import com.example.cameravitals.core.BreakAdvisorEngine
import com.example.cameravitals.core.BreakCoachStatus
import com.example.cameravitals.core.BreakTriggerReason
import com.example.cameravitals.core.BreathPhase
import com.example.cameravitals.core.EulerianRespRateEngine
import com.example.cameravitals.core.HeadPoseMath
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.MultiPersonGeometryHelper
import com.example.cameravitals.core.MultiPersonVitalsCoordinator
import com.example.cameravitals.core.PpgHeartRateEngine
import com.example.cameravitals.core.RppgHeartRateEngine
import com.example.cameravitals.core.ThermalRespRateEngine
import com.example.cameravitals.core.TrackedBox
import com.example.cameravitals.core.VitalsConstants
import com.example.cameravitals.core.VitalsSessionCoordinator
import com.example.cameravitals.data.LoggedVitalsSession
import com.example.cameravitals.data.PersonProfile
import com.example.cameravitals.data.ProfileSlugHelper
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

    @Test
    fun rawToUprightRoundTripAndCamera2FaceMapperMatchInverseGeometry() {
        val rots = intArrayOf(0, 90, 180, 270)
        val mirrors = booleanArrayOf(false, true)
        for (rot in rots) {
            for (mirror in mirrors) {
                val u = 0.34f
                val v = 0.27f
                val (rx, ry) = UprightFrameMapper.uprightToRawNorm(u, v, rot, mirror)
                val (uBack, vBack) = UprightFrameMapper.rawToUprightNorm(rx, ry, rot, mirror)
                assertEquals("rot=$rot mirror=$mirror u", u, uBack, 1e-4f)
                assertEquals("rot=$rot mirror=$mirror v", v, vBack, 1e-4f)
            }
        }

        // Check Camera2 sensor box mapping on 1000x800 active array at 270deg mirrored (front portrait)
        val mapped = Camera2FaceMapper.sensorRectToUprightNorm(
            left = 200,
            top = 300,
            right = 450,
            bottom = 550,
            activeW = 1000,
            activeH = 800,
            rotationDegrees = 270,
            mirrorHorizontal = true
        )
        assertNotNull(mapped)
        val b = mapped!!
        assertTrue(b.x in 0.02f..0.90f && b.y in 0.02f..0.85f)
        assertTrue(b.w in 0.15f..0.40f && b.h in 0.15f..0.40f)
    }

    @Test
    fun profileSlugHelperFormatsUtcCsvAndRecorderStoresUnderProfileSubfolder() {
        assertEquals("person_one_2", ProfileSlugHelper.slugify("  Person One #2! "))
        assertEquals("subject", ProfileSlugHelper.slugify("   ***   "))

        val csv = ProfileSlugHelper.formatCsvText(
            listOf(
                LoggedVitalsSession(
                    id = 7L,
                    profileId = "alice_1",
                    profileName = "Alice",
                    timestampMs = 1_765_600_000_000L,
                    mode = "dual_rppg",
                    durationSec = 30.0,
                    hrBpm = 70.5,
                    hrSqi = 0.94,
                    rgbRrBrMin = 15.8,
                    rgbRrSqi = 0.89,
                    rgbBreathCount = 8,
                    thermalRrBrMin = 16.0,
                    thermalSqi = 0.92,
                    thermalBreathCount = 8,
                    thermalSessionDir = "/tmp/alice/thermal_1"
                )
            )
        )
        assertTrue(csv.contains("rgb_breath_count"))
        assertTrue(csv.contains("thermal_breath_count"))
        assertTrue(csv.contains(",8,") && csv.contains("Z,"))

        val tmpRoot = Files.createTempDirectory("thermal_profile_test").toFile()
        try {
            val recorder = ThermalFrameRecorder(tmpRoot)
            val sessionDir = recorder.startSession(targetFps = 25, profileSlug = "Alice Demo!")
            assertEquals("alice_demo", sessionDir.parentFile?.name)
            assertTrue(sessionDir.name.startsWith("thermal_"))

            val ok = recorder.enqueueFrame(
                frame = ThermalFrameData(
                    previewBitmap = null,
                    rawU16 = ShortArray(Xtherm.PIXELS) { 4900 },
                    tempGridC = FloatArray(Xtherm.PIXELS) { 32.0f },
                    width = Xtherm.WIDTH,
                    height = Xtherm.HEIGHT,
                    minTempC = 23.0f,
                    centerTempC = 32.0f,
                    maxTempC = 36.5f,
                    calibrationMode = "ht203u_linear",
                    timestampMs = 2000L
                ),
                roiMeanC = 32.8,
                refMeanC = 25.1,
                roi = NormalizedRect(0.40f, 0.36f, 0.16f, 0.12f),
                hrBpm = 72.0,
                rgbRrBrMin = 16.0,
                thermalRrBrMin = 16.1,
                cameraFacing = "front",
                thermalRotDeg = 90,
                profileSlug = "alice_demo",
                rgbBreathCount = 7,
                thermalBreathCount = 7,
                thermalFaceBox = NormalizedRect(0.30f, 0.15f, 0.35f, 0.38f),
                rgbFaceBox = NormalizedRect(0.32f, 0.16f, 0.30f, 0.28f),
                headYawDeg = 14.5,
                headPitchDeg = -3.2,
                headRollDeg = 8.0
            )
            assertTrue(ok)
            recorder.stopSession()
            recorder.shutdown()

            val csvLines = File(sessionDir, "thermal_frames.csv").readLines()
            assertEquals(2, csvLines.size)
            assertTrue(csvLines[0].contains("rgb_breath_count,thermal_breath_count,thermal_face_box,thermal_nostril_box,rgb_face_box,head_yaw_deg,head_pitch_deg,head_roll_deg"))
            assertTrue(csvLines[1].contains("alice_demo,7,7") && csvLines[1].contains(",14.5,-3.2,8.0"))
            val meta = File(sessionDir, "session_meta.json").readText()
            assertTrue(meta.contains("\"profile_slug\": \"alice_demo\""))
            assertTrue(meta.contains("\"thermal_breath_count\": 7"))
        } finally {
            tmpRoot.deleteRecursively()
        }
    }

    @Test
    fun onDeviceBenchmarkRunsFullSuiteIncludingThermalTrackerAndBreathCounts() {
        val tmpOut = Files.createTempDirectory("vitals_bench_jvm").toFile()
        try {
            val summary = OnDeviceBenchmark.run(tmpOut)
            println(
                "ON_DEVICE_BENCH_JVM: passed=${summary.passed}, rgbBreaths=${summary.rgbBreathCount}, " +
                    "thermalBreaths=${summary.thermalBreathCount}, trackerMs=${"%.3f".format(summary.thermalTrackerFrameMs)}"
            )
            assertTrue("Expected OnDeviceBenchmark to pass, got $summary", summary.passed)
            assertTrue("Expected rgbBreathCount >= 4, got ${summary.rgbBreathCount}", summary.rgbBreathCount >= 4)
            assertTrue("Expected thermalBreathCount >= 4, got ${summary.thermalBreathCount}", summary.thermalBreathCount >= 4)
            assertTrue("Expected thermalTrackerFrameMs < 25ms, got ${summary.thermalTrackerFrameMs}", summary.thermalTrackerFrameMs < 25.0)
            assertTrue(File(summary.outputPath).exists())
        } finally {
            tmpOut.deleteRecursively()
        }
    }

    @Test
    fun fillCenterViewportMapperPreservesAspectCenterAndInvertsClicksUnderCrop() {
        // 3:4 portrait camera (aspect 0.75) inside 9:20 full-screen phone viewport (450x1000, aspect 0.45):
        // dispH = 1000, dispW = 750, cropX = 150, cropY = 0
        val (cx, cy) = FillCenterViewportMapper.imageNormToViewPx(0.5f, 0.5f, 0.75f, 450f, 1000f)
        assertEquals(225f, cx, 1e-3f)
        assertEquals(500f, cy, 1e-3f)

        val (lx, _) = FillCenterViewportMapper.imageNormToViewPx(0.2f, 0.5f, 0.75f, 450f, 1000f)
        assertEquals(0f, lx, 1e-3f) // 0.2 * 750 - 150 == 0 (left edge of cropped viewport)

        val (nx, ny) = FillCenterViewportMapper.viewPxToImageNorm(225f, 500f, 0.75f, 450f, 1000f)
        assertEquals(0.5f, nx, 1e-4f)
        assertEquals(0.5f, ny, 1e-4f)

        val pose = HeadPoseMath.fromUprightLandmarks(
            leftEyeX = 0.40f, leftEyeY = 0.24f,
            rightEyeX = 0.58f, rightEyeY = 0.32f,
            noseX = 0.50f, noseY = 0.35f,
            chinX = 0.49f, chinY = 0.48f
        )
        assertTrue("Clockwise eye tilt must yield positive roll, got ${pose.rollDeg}", pose.rollDeg > 15.0)
    }

    @Test
    fun cameraFpsSelectorPrefersHighestFixedFpsRange() {
        assertEquals(
            30 to 30,
            CameraFpsSelector.selectMaxFpsPair(listOf(10 to 10, 15 to 15, 15 to 20, 20 to 20, 5 to 30, 30 to 30))
        )
        assertEquals(
            60 to 60,
            CameraFpsSelector.selectMaxFpsPair(listOf(5 to 30, 30 to 30, 30 to 60, 60 to 60))
        )
        assertEquals(
            30 to 60,
            CameraFpsSelector.selectMaxFpsPair(listOf(15 to 30, 30 to 30, 30 to 60))
        )
    }

    @Test
    fun coordinatorSupportsSimultaneousBackFingerPpgWithThermalOrConcurrentFrontRr() {
        val fingerPlusThermal = VitalsSessionCoordinator(
            mode = MeasurementMode.FINGER_PPG,
            targetDurationSec = 18.0
        )
        for (i in 0 until 540) {
            val tMs = i * (1000.0 / 30.0)
            val tSec = tMs / 1000.0
            val pulse = 2.0 * sin(2.0 * PI * (70.0 / 60.0) * tSec)
            val roi = doubleArrayOf(210.0 + pulse, 80.0 + 0.4 * pulse, 42.0 + 0.1 * pulse)
            fingerPlusThermal.pushFingerPpgRois(tMs, roi, roi, roi, roi, roi)
            val tempC = 32.2 + 0.55 * sin(2.0 * PI * (18.0 / 60.0) * tSec)
            fingerPlusThermal.pushThermalSample(tMs, tempC, 30.5, 24.0, 36.0)
        }
        val snap1 = fingerPlusThermal.snapshot(forceRecompute = true)
        assertTrue(snap1.elapsedSec >= 17.5)
        assertTrue(abs((snap1.heartRate?.bpm ?: 0.0) - 70.0) <= 1.0)
        assertTrue(abs((snap1.thermalRespRate?.breathsPerMin ?: 0.0) - 18.0) <= 0.8)

        val dualCam = VitalsSessionCoordinator(
            mode = MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR,
            targetDurationSec = 18.0
        )
        val tw = VitalsConstants.DEFAULT_TORSO_WIDTH
        val th = VitalsConstants.DEFAULT_TORSO_HEIGHT
        val patch = FloatArray(tw * th)
        for (i in 0 until 540) {
            val tMs = i * (1000.0 / 30.0)
            val tSec = tMs / 1000.0
            val pulse = 2.0 * sin(2.0 * PI * (68.0 / 60.0) * tSec)
            val roi = doubleArrayOf(205.0 + pulse, 78.0 + 0.4 * pulse, 40.0)
            dualCam.pushFingerPpgRois(tMs, roi, roi, roi, roi, roi)
            val dy = 1.4 * sin(2.0 * PI * (15.0 / 60.0) * tSec)
            for (py in 0 until th) {
                val ys = py - dy
                val v = (0.5 + 0.25 * sin(2.0 * PI * ys / 12.0)).toFloat().coerceIn(0f, 1f)
                val off = py * tw
                for (px in 0 until tw) patch[off + px] = v
            }
            dualCam.pushTorsoLumaFloats(tMs, patch)
        }
        val snap2 = dualCam.snapshot(forceRecompute = true)
        assertTrue(abs((snap2.heartRate?.bpm ?: 0.0) - 68.0) <= 1.0)
        assertTrue(abs((snap2.respRate?.breathsPerMin ?: 0.0) - 15.0) <= 0.8)
    }

    @Test
    fun breakAdvisorAndProfileBaselineMetadataParity() {
        val prof = PersonProfile(
            id = "p_1",
            name = "Desk User",
            slug = "desk_user",
            descriptorCsv = "",
            avatarPath = null,
            createdAtMs = 1000L,
            updatedAtMs = 1000L,
            baselineRrBrMin = 13.5,
            baselineHrBpm = 66.0
        )
        val advisor = BreakAdvisorEngine()
        advisor.reset(prof.baselineRrBrMin ?: 0.0, prof.baselineHrBpm ?: 0.0)
        var tMs = 1000.0
        var breaths = 1
        var snap = advisor.update(tMs, true, 13.5, 0.85, breaths, BreathPhase.INHALE, 4.4, false, 66.0, 0.8)
        assertTrue(snap.baselineReady)
        assertEquals(BreakCoachStatus.MONITORING, snap.status)

        // Sustained elevated drift triggers suggestion cleanly
        for (k in 1..95) {
            tMs += 1000.0
            if (k % 3 == 0) breaths++
            snap = advisor.update(tMs, true, 18.2, 0.85, breaths, BreathPhase.EXHALE, 3.2, false, 78.0, 0.8)
        }
        assertEquals(BreakCoachStatus.SUGGESTED, snap.status)
        assertEquals(BreakTriggerReason.ELEVATED_RR_DRIFT, snap.reason)

        // >= 60s Away resets strain cleanly
        for (k in 1..65) {
            tMs += 1000.0
            snap = advisor.update(tMs, false, 0.0, 0.0, breaths, BreathPhase.IDLE, 0.0, false)
        }
        assertEquals(BreakCoachStatus.AWAY, snap.status)
        assertEquals(BreakTriggerReason.NONE, snap.reason)
        assertEquals(0.0, snap.strainScore, 1e-6)
    }

    @Test
    fun multiPersonGeometrySeparationAndIndependentVitalsTest() {
        val leftFace = TrackedBox(0.16f, 0.14f, 0.18f, 0.22f)
        val rightFace = TrackedBox(0.64f, 0.14f, 0.18f, 0.22f)
        val geoms = MultiPersonGeometryHelper.computeNonOverlappingBoxes(
            faces = listOf(leftFace, rightFace),
            maxPeople = 4
        )
        assertEquals(2, geoms.size)
        val leftTorsoRight = geoms[0].torsoBox.x + geoms[0].torsoBox.w
        val rightTorsoLeft = geoms[1].torsoBox.x
        assertTrue(leftTorsoRight < rightTorsoLeft)

        val coord = MultiPersonVitalsCoordinator(maxPeople = 4, targetDurationSec = 18.0)
        val tidLeft = coord.matchOrCreateTrack(0.0, geoms[0].faceBox, geoms[0].torsoBox)
        val tidRight = coord.matchOrCreateTrack(0.0, geoms[1].faceBox, geoms[1].torsoBox, excludeTrackIds = setOf(tidLeft))
        assertTrue(tidLeft > 0 && tidRight > 0 && tidLeft != tidRight)

        coord.assignProfile(tidLeft, "alice", "Alice", 0.94)
        coord.assignProfile(tidRight, "bob", "Bob", 0.91)

        val tw = VitalsConstants.DEFAULT_TORSO_WIDTH
        val th = VitalsConstants.DEFAULT_TORSO_HEIGHT
        val leftPatch = FloatArray(tw * th)
        val rightPatch = FloatArray(tw * th)
        for (i in 0 until 540) {
            val tMs = i * (1000.0 / 30.0)
            val tSec = tMs / 1000.0
            val pL = 2.0 * sin(2.0 * PI * (72.0 / 60.0) * tSec)
            val pR = 2.0 * sin(2.0 * PI * (60.0 / 60.0) * tSec)
            val dyL = 1.4 * sin(2.0 * PI * (16.0 / 60.0) * tSec)
            val dyR = 1.4 * sin(2.0 * PI * (12.0 / 60.0) * tSec)
            for (py in 0 until th) {
                val vL = (0.5 + 0.25 * sin(2.0 * PI * (py - dyL) / 12.0)).toFloat().coerceIn(0f, 1f)
                val vR = (0.5 + 0.25 * sin(2.0 * PI * (py - dyR) / 12.0)).toFloat().coerceIn(0f, 1f)
                val off = py * tw
                for (px in 0 until tw) {
                    leftPatch[off + px] = vL
                    rightPatch[off + px] = vR
                }
            }
            coord.pushPersonFrame(
                tidLeft, tMs, geoms[0].faceBox, geoms[0].torsoBox,
                doubleArrayOf(180.0 + 0.4 * pL, 140.0 + pL, 120.0 + 0.2 * pL), leftPatch
            )
            coord.pushPersonFrame(
                tidRight, tMs, geoms[1].faceBox, geoms[1].torsoBox,
                doubleArrayOf(180.0 + 0.4 * pR, 140.0 + pR, 120.0 + 0.2 * pR), rightPatch
            )
        }
        val multi = coord.snapshot(forceRecompute = true)
        assertEquals(2, multi.people.size)
        assertEquals("Alice", multi.people[0].profileName)
        assertEquals("Bob", multi.people[1].profileName)
        assertTrue(abs((multi.people[0].heartRate?.bpm ?: 0.0) - 72.0) <= 1.5)
        assertTrue(abs((multi.people[0].respRate?.breathsPerMin ?: 0.0) - 16.0) <= 1.0)
        assertTrue(abs((multi.people[1].heartRate?.bpm ?: 0.0) - 60.0) <= 1.5)
        assertTrue(abs((multi.people[1].respRate?.breathsPerMin ?: 0.0) - 12.0) <= 1.0)
    }
}
