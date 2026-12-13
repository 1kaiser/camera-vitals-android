package com.example.cameravitals.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VitalsCoreTest {

    @Test
    fun contactFingerPpgRecoversHeartRateUnderJitteryFpsAndMotionSpikes() {
        val engine = PpgHeartRateEngine()
        val trueBpm = 72.0
        val fHz = trueBpm / 60.0
        val rng = Random(42)

        var tMs = 0.0
        var idx = 0
        while (tMs <= 22_000.0) {
            val tSec = tMs / 1000.0
            val pulse = 2.6 * sin(2.0 * PI * fHz * tSec) + 0.9 * sin(4.0 * PI * fHz * tSec)
            val drift = 0.08 * tSec
            // Inject two sudden motion spikes to verify 3x moving-average limiter
            val spike = if (idx == 180 || idx == 350) 35.0 else 0.0

            val rFull = 195.0 + pulse + drift + spike + (rng.nextDouble() - 0.5) * 0.25
            val gFull = 48.0 + 0.45 * pulse + 0.3 * spike
            val bFull = 22.0

            // Make bottom ROI cleaner (higher SNR) to verify 5-ROI selection
            val rBot = 198.0 + 1.3 * pulse
            val gBot = 50.0 + 0.6 * pulse

            engine.addMultiRoiSample(
                timestampMs = tMs,
                fullRgb = doubleArrayOf(rFull, gFull, bFull),
                leftRgb = doubleArrayOf(rFull, gFull, bFull),
                rightRgb = doubleArrayOf(rFull, gFull, bFull),
                topRgb = doubleArrayOf(rFull, gFull, bFull),
                bottomRgb = doubleArrayOf(rBot, gBot, bFull)
            )

            // Variable FPS between 22 and 31 Hz
            val dtMs = 1000.0 / (22.0 + rng.nextDouble() * 9.0)
            tMs += dtMs
            idx++
        }

        val est = engine.estimate(targetDurationSec = 20.0)
        assertTrue(est.contactOk, "Contact should be detected")
        assertTrue(abs(est.bpm - trueBpm) <= 0.6, "Expected ~$trueBpm BPM, got ${est.bpm}")
        assertTrue(est.confidenceSqi >= 0.70, "Expected SQI >= 0.70, got ${est.confidenceSqi}")
        assertTrue(est.selectedRoiIndex == 4, "Expected bottom ROI (4) to win SNR, got ${est.selectedRoiIndex}")
    }

    @Test
    fun facialRppgPosRecoversHeartRateWithIlluminationDrift() {
        val engine = RppgHeartRateEngine()
        val trueBpm = 64.0
        val fHz = trueBpm / 60.0
        val rng = Random(123)

        var tMs = 0.0
        while (tMs <= 18_000.0) {
            val tSec = tMs / 1000.0
            val illuMod = 1.0 + 0.06 * sin(2.0 * PI * 0.12 * tSec) // Slow illumination drift
            // Physiological BVP weighting strongest in G, weaker in R/B
            val bvp = sin(2.0 * PI * fHz * tSec)
            val r = (175.0 + 0.25 * bvp) * illuMod + (rng.nextDouble() - 0.5) * 0.06
            val g = (132.0 + 0.70 * bvp) * illuMod + (rng.nextDouble() - 0.5) * 0.06
            val b = (112.0 + 0.18 * bvp) * illuMod + (rng.nextDouble() - 0.5) * 0.06

            engine.addFaceRgbSample(tMs, r, g, b)
            tMs += 33.333 + (rng.nextDouble() - 0.5) * 6.0
        }

        val est = engine.estimate(targetDurationSec = 18.0)
        assertTrue(est.contactOk, "Skin ROI should be accepted")
        assertTrue(abs(est.bpm - trueBpm) <= 1.2, "Expected ~$trueBpm BPM, got ${est.bpm}")
        assertTrue(est.confidenceSqi >= 0.55, "Expected SQI >= 0.55, got ${est.confidenceSqi}")
    }

    @Test
    fun eulerianRespRateRecoversSubpixelTorsoMotion() {
        val w = 80
        val h = 96
        val engine = EulerianRespRateEngine(width = w, height = h)
        val trueRr = 15.0 // breaths per min = 0.25 Hz
        val fHz = trueRr / 60.0
        val rng = Random(7)

        // Generate synthetic textured shirt pattern (stripes + plaid)
        fun sampleShirtPattern(x: Double, y: Double): Float {
            val stripes = 0.25 * sin(2.0 * PI * y / 10.0) + 0.15 * cos(2.0 * PI * y / 18.0)
            val collar = 0.20 * exp(-((y - 28.0) * (y - 28.0)) / 18.0) * cos(x * 0.15)
            val grid = 0.10 * cos(2.0 * PI * x / 14.0) * sin(2.0 * PI * y / 14.0)
            return (0.50 + stripes + collar + grid).toFloat().coerceIn(0f, 1f)
        }

        val frame = FloatArray(w * h)
        var tMs = 0.0
        while (tMs <= 20_000.0) {
            val tSec = tMs / 1000.0
            val dy = 1.2 * sin(2.0 * PI * fHz * tSec)
            for (py in 0 until h) {
                for (px in 0 until w) {
                    val noise = ((rng.nextFloat() - 0.5f) * 0.01f)
                    frame[py * w + px] = (sampleShirtPattern(px.toDouble(), py.toDouble() - dy) + noise).coerceIn(0f, 1f)
                }
            }
            engine.addLumaFrame(tMs, frame)
            tMs += 1000.0 / 24.0 // 24 FPS webcam rate
        }

        val est = engine.estimate(targetDurationSec = 20.0)
        assertTrue(abs(est.breathsPerMin - trueRr) <= 0.6, "Expected ~$trueRr br/min, got ${est.breathsPerMin}")
        assertTrue(est.confidenceSqi >= 0.55, "Expected RR SQI >= 0.55, got ${est.confidenceSqi}")
        assertTrue(est.regionWaveforms.size == 5, "Expected 5 region waveforms (full + 4 quadrants)")
    }

    @Test
    fun gatesUncoveredFingerAndStaticScene() {
        val ppg = PpgHeartRateEngine()
        for (i in 0 until 200) {
            // Grey room wall: R == G == B -> not a fingertip
            ppg.addSingleRoiSample(i * 33.3, 140.0, 142.0, 145.0)
        }
        val hrEst = ppg.estimate()
        assertFalse(hrEst.contactOk, "Room scene should fail finger contact check")
        assertTrue(hrEst.status == VitalStatus.WAITING_CONTACT)

        val rr = EulerianRespRateEngine(width = 80, height = 96)
        val flat = FloatArray(80 * 96) { 0.45f }
        for (i in 0 until 320) {
            rr.addLumaFrame(i * 40.0, flat)
        }
        val rrEst = rr.estimate()
        assertTrue(rrEst.confidenceSqi < 0.3, "Static frame should have low SQI, got ${rrEst.confidenceSqi}")
        assertTrue(rrEst.status == VitalStatus.LOW_QUALITY)
    }

    @Test
    fun thermalRespRateRecoversBreathingAcrossFpaDriftAndNucStep() {
        val thermal = ThermalRespRateEngine()
        val trueRr = 18.0 // 0.30 Hz
        val fHz = trueRr / 60.0
        val rng = Random(99)

        for (i in 0 until 500) {
            val tMs = i * 40.0 // 25 Hz
            val tSec = tMs / 1000.0
            val fpaDrift = 0.04 * tSec
            val nucJump = if (tSec >= 10.0) 3.5 else 0.0
            val breathDelta = 0.6 * sin(2.0 * PI * fHz * tSec)
            val refTemp = 31.2 + fpaDrift + nucJump + (rng.nextDouble() - 0.5) * 0.015
            val roiTemp = 32.0 + fpaDrift + nucJump + breathDelta + (rng.nextDouble() - 0.5) * 0.015
            thermal.addThermalSample(tMs, roiTemp, refTemp, minTempC = 22.0, maxTempC = 36.5)
        }

        val est = thermal.estimate(targetDurationSec = 20.0)
        assertTrue(abs(est.breathsPerMin - trueRr) <= 0.5, "Expected ~$trueRr br/min, got ${est.breathsPerMin}")
        assertTrue(est.confidenceSqi >= 0.65, "Expected thermal SQI >= 0.65, got ${est.confidenceSqi}")
        assertTrue(est.roiSwingTempC >= 0.4, "Expected thermal swing >= 0.4 C, got ${est.roiSwingTempC}")
        assertTrue(est.nucStepClamped, "Expected NUC shutter step flag to trigger")
    }

    @Test
    fun thermalRespRateGatesFlatTemperatureNoise() {
        val thermal = ThermalRespRateEngine()
        val rng = Random(11)
        for (i in 0 until 350) {
            val tMs = i * 40.0
            val roiTemp = 28.0 + (rng.nextDouble() - 0.5) * 0.002
            val refTemp = 27.5 + (rng.nextDouble() - 0.5) * 0.002
            thermal.addThermalSample(tMs, roiTemp, refTemp)
        }
        val est = thermal.estimate(targetDurationSec = 14.0)
        assertTrue(est.confidenceSqi < 0.3, "Expected low SQI on flat thermal noise, got ${est.confidenceSqi}")
        assertTrue(est.status == VitalStatus.LOW_QUALITY)
    }
}
