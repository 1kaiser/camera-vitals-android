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
        assertTrue(est.breathCount == 0, "Flat noise should record 0 breaths, got ${est.breathCount}")
    }

    @Test
    fun breathCounterTracksEulerianAndThermalCyclesAndHonorsMotionGate() {
        val euler = EulerianRespRateEngine(width = 80, height = 96)
        val fRr = 15.0 / 60.0 // 15 br/min -> 5 cycles in 20 s
        val frame = FloatArray(80 * 96)
        for (i in 0..480) {
            val tMs = i * (1000.0 / 24.0)
            val dy = 1.1 * sin(2.0 * PI * fRr * (tMs / 1000.0))
            for (py in 0 until 96) {
                val stripe = 0.5 + 0.3 * sin(2.0 * PI * (py - dy) / 10.0)
                for (px in 0 until 80) frame[py * 80 + px] = stripe.toFloat().coerceIn(0f, 1f)
            }
            euler.addLumaFrame(tMs, frame)
        }
        val rEst = euler.estimate(20.0)
        assertTrue(rEst.breathCount in 4..5, "Expected 4-5 Eulerian breaths in 20s at 15 br/min, got ${rEst.breathCount}")
        assertTrue(rEst.lastBreathIntervalSec in 3.2..4.8, "Expected ~4.0s breath interval, got ${rEst.lastBreathIntervalSec}")

        val thm = ThermalRespRateEngine()
        val fThm = 18.0 / 60.0 // 18 br/min -> 6 cycles in 20 s
        for (i in 0 until 500) {
            val tMs = i * 40.0
            val breath = 0.55 * sin(2.0 * PI * fThm * (tMs / 1000.0))
            thm.addThermalSample(tMs, 35.5 + breath, 34.8, motionGated = false)
        }
        val tEstBeforeGate = thm.estimate(20.0)
        assertTrue(tEstBeforeGate.breathCount in 5..6, "Expected 5-6 thermal breaths in 20s at 18 br/min, got ${tEstBeforeGate.breathCount}")
        val savedCount = tEstBeforeGate.breathCount

        // Push synthetic relocation spike while motionGated=true -> must not increment breaths or corrupt RR
        for (k in 0 until 25) {
            val tMs = 20_000.0 + k * 40.0
            thm.addThermalSample(tMs, 39.0 + k * 0.2, 30.0, motionGated = true)
        }
        val tEstGated = thm.estimate(21.0)
        assertTrue(tEstGated.breathCount == savedCount, "Motion gate should hold breathCount=$savedCount, got ${tEstGated.breathCount}")
    }

    @Test
    fun thermalFaceTrackerLocksOntoMovingHeadAndRecoversBreathing() {
        val w = 192
        val h = 256
        val tracker = ThermalFaceTracker()
        val rrEngine = ThermalRespRateEngine()
        val temp = FloatArray(w * h)
        val trueRr = 18.0
        val fHz = trueRr / 60.0
        var lockedFrames = 0

        for (i in 0 until 420) {
            val tMs = i * 50.0 // 20 FPS -> 21 s
            val tSec = tMs / 1000.0
            val headCx = 96.0 + 16.0 * sin(2.0 * PI * 0.08 * tSec)
            val headCy = 66.0 + 8.0 * sin(2.0 * PI * 0.06 * tSec)
            val breathAir = -0.65 * sin(2.0 * PI * fHz * tSec)

            for (y in 0 until h) {
                val ro = y * w
                for (x in 0 until w) {
                    var t = 29.2f
                    // Clothed torso shoulders
                    val dxTorso = (x - headCx) / 68.0
                    val dyTorso = (y - (headCy + 95.0)) / 92.0
                    if (y > headCy + 34.0 && dxTorso * dxTorso + dyTorso * dyTorso < 1.0) {
                        t = 33.4f
                    }
                    // Warm exposed face oval
                    val dxFace = (x - headCx) / 30.0
                    val dyFace = (y - headCy) / 38.0
                    if (dxFace * dxFace + dyFace * dyFace < 1.0) {
                        t = 39.2f
                        // Upper-third eye sockets for strong DoG phase-correlation structure
                        val dyEye = (y - (headCy - 22.0)) / 5.5
                        val dEyeL = (x - (headCx - 12.0)) / 6.5
                        val dEyeR = (x - (headCx + 12.0)) / 6.5
                        if (dEyeL * dEyeL + dyEye * dyEye < 1.0 || dEyeR * dEyeR + dyEye * dyEye < 1.0) {
                            t = 36.2f
                        }
                        // Breathing nostril vents at mid-face
                        val dNosX = (x - headCx) / 8.0
                        val dNosY = (y - (headCy - 5.0)) / 6.5
                        if (dNosX * dNosX + dNosY * dNosY < 1.0) {
                            t = (38.0 + breathAir).toFloat()
                        }
                    }
                    temp[ro + x] = t
                }
            }

            val tr = tracker.update(tMs, temp, w, h)
            if (tr.locked) lockedFrames++
            rrEngine.addThermalSample(
                timestampMs = tMs,
                roiMeanTempC = tr.nostrilTempC,
                refMeanTempC = tr.bgP20TempC,
                motionGated = false
            )
        }

        assertTrue(lockedFrames >= 400, "Expected >= 400 locked frames out of 420, got $lockedFrames")
        val est = rrEngine.estimate(21.0)
        assertTrue(
            abs(est.breathsPerMin - trueRr) <= 0.8,
            "Expected ~$trueRr br/min under motion, got ${est.breathsPerMin} (sqi=${est.confidenceSqi}, swing=${est.roiSwingTempC}, roi=${est.roiMeanTempC})"
        )
        assertTrue(est.breathCount >= 4, "Expected >= 4 breaths recovered under motion, got ${est.breathCount}")
    }

    @Test
    fun faceProfileMatcherSeparatesDifferentFacesUnderBrightnessShift() {
        fun makeFacePatch(skinTone: DoubleArray, featureBias: Double): FloatArray {
            val out = FloatArray(32 * 32 * 3)
            for (y in 0 until 32) {
                for (x in 0 until 32) {
                    var mul = 1.0
                    // Eyes
                    if (y in 9..12 && (x in 6..11 || x in 20..25)) mul -= 0.35 + featureBias
                    // Nose ridge & mouth
                    if (x in 14..17 && y in 13..21) mul += 0.12 - featureBias * 0.5
                    if (y in 23..25 && x in 10..21) mul -= 0.25 - featureBias * 0.6
                    val idx = (y * 32 + x) * 3
                    out[idx] = (skinTone[0] * mul).toFloat().coerceIn(0f, 255f)
                    out[idx + 1] = (skinTone[1] * mul).toFloat().coerceIn(0f, 255f)
                    out[idx + 2] = (skinTone[2] * mul).toFloat().coerceIn(0f, 255f)
                }
            }
            return out
        }

        val personA = FaceProfileMatcher.extractDescriptorFromRgb32(makeFacePatch(doubleArrayOf(190.0, 145.0, 120.0), 0.0))
        // Darker lighting (0.65x exposure) + encoded/decoded through CSV
        val personADimRaw = makeFacePatch(doubleArrayOf(123.5, 94.3, 78.0), 0.0)
        val personADim = FaceProfileMatcher.decodeCsv(
            FaceProfileMatcher.encodeCsv(FaceProfileMatcher.extractDescriptorFromRgb32(personADimRaw))
        )
        // Distinct person B (different proportions & cooler undertone gradient)
        val personB = FaceProfileMatcher.extractDescriptorFromRgb32(makeFacePatch(doubleArrayOf(140.0, 155.0, 175.0), 0.25))

        val simSame = FaceProfileMatcher.cosineSimilarity(personA, personADim)
        val simDiff = FaceProfileMatcher.cosineSimilarity(personA, personB)
        assertTrue(simSame >= 0.92, "Same person under dimming should score >= 0.92, got $simSame")
        assertTrue(simSame > simDiff + 0.08, "Same person ($simSame) should beat different person ($simDiff) clearly")

        val matched = FaceProfileMatcher.matchProfile(personADim, listOf("alice" to personA, "bob" to personB))
        assertTrue(matched?.profileId == "alice", "Expected match alice, got ${matched?.profileId}")
    }

    @Test
    fun headPoseMathDecomposesRotationMatricesAndCompensatesRollAndYaw() {
        // 1. Pure yaw +25 deg around +Y in OpenGL column-major order (tz = -50 in m[14])
        val yawRad = 25.0 * kotlin.math.PI / 180.0
        val cy = kotlin.math.cos(yawRad).toFloat()
        val sy = kotlin.math.sin(yawRad).toFloat()
        val colMajorYaw = floatArrayOf(
            cy, 0f, -sy, 0f,
            0f, 1f, 0f, 0f,
            sy, 0f, cy, 0f,
            0f, 0f, -50f, 1f
        )
        val yawPose = HeadPoseMath.fromMatrix4x4(colMajorYaw)
        assertTrue(abs(yawPose.yawDeg - 25.0) < 0.3, "Expected yaw ~25 deg, got ${yawPose.yawDeg}")
        assertTrue(abs(yawPose.pitchDeg) < 0.3, "Expected pitch ~0 deg, got ${yawPose.pitchDeg}")
        assertTrue(abs(yawPose.rollDeg) < 0.3, "Expected roll ~0 deg, got ${yawPose.rollDeg}")
        assertTrue(yawPose.activeCheek == "LEFT_CHEEK", "Expected LEFT_CHEEK at +25 yaw, got ${yawPose.activeCheek}")

        // Negative yaw via horizontal mirroring should pick RIGHT_CHEEK & freeze steep >26 deg profiles
        val mirroredSteep = HeadPoseMath.fromMatrix4x4(
            floatArrayOf(
                kotlin.math.cos(30.0 * kotlin.math.PI / 180.0).toFloat(), 0f, -kotlin.math.sin(30.0 * kotlin.math.PI / 180.0).toFloat(), 0f,
                0f, 1f, 0f, 0f,
                kotlin.math.sin(30.0 * kotlin.math.PI / 180.0).toFloat(), 0f, kotlin.math.cos(30.0 * kotlin.math.PI / 180.0).toFloat(), 0f,
                0f, 0f, -50f, 1f
            ),
            mirrorHorizontal = true
        )
        assertTrue(abs(mirroredSteep.yawDeg + 30.0) < 0.3, "Expected yaw ~-30 deg mirrored, got ${mirroredSteep.yawDeg}")
        assertTrue(mirroredSteep.activeCheek == "RIGHT_CHEEK", "Expected RIGHT_CHEEK, got ${mirroredSteep.activeCheek}")
        assertTrue(HeadPoseMath.shouldFreezeProfileMatch(mirroredSteep), "Expected profile match freeze at -30 deg")

        // 2. Row-major matrix with clockwise +20 deg roll (tz = -50 in m[11])
        val rollRad = 20.0 * kotlin.math.PI / 180.0
        val cr = kotlin.math.cos(rollRad).toFloat()
        val sr = kotlin.math.sin(rollRad).toFloat()
        val rowMajorRoll = floatArrayOf(
            cr, sr, 0f, 0f,
            -sr, cr, 0f, 0f,
            0f, 0f, 1f, -50f,
            0f, 0f, 0f, 1f
        )
        val rollPose = HeadPoseMath.fromMatrix4x4(rowMajorRoll)
        assertTrue(abs(rollPose.rollDeg - 20.0) < 0.3, "Expected roll ~20 deg, got ${rollPose.rollDeg}")

        val faceBox = TrackedBox(0.35f, 0.12f, 0.30f, 0.28f)
        val neutralBoxes = HeadPoseMath.computeAdaptiveBoxes(faceBox, pose = yawPose.copy(yawDeg = 0.0, rollDeg = 0.0))
        val tiltedBoxes = HeadPoseMath.computeAdaptiveBoxes(faceBox, pose = rollPose)
        val yawBoxes = HeadPoseMath.computeAdaptiveBoxes(faceBox, pose = yawPose)
        assertTrue(tiltedBoxes.torsoBox.x < neutralBoxes.torsoBox.x - 0.01f, "Positive roll must shift sternum box left")
        assertTrue(yawBoxes.rppgFaceBox.x <= faceBox.x + 0.02f && yawBoxes.rppgFaceBox.w < faceBox.w, "LEFT_CHEEK ROI should focus on viewer-left half")

        // 3. Angular velocity motion gate (> 50 deg/s triggers motionGated = true)
        val fastTurn = HeadPoseMath.withAngularMotion(
            prev = rollPose,
            prevTsMs = 1000.0,
            cur = rollPose.copy(yawDeg = 22.0),
            tsMs = 1080.0
        )
        assertTrue(fastTurn.angularSpeedDegPerSec > 50.0 && fastTurn.motionGated, "Rapid yaw turn should set motionGated=true")
    }

    @Test
    fun concurrentBackPpgAndFrontChestRrEstimateSimultaneously() {
        val coord = VitalsSessionCoordinator(
            mode = MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR,
            targetDurationSec = 18.0,
            torsoWidth = 24,
            torsoHeight = 24
        )
        val patch = FloatArray(24 * 24)
        for (i in 0 until 540) {
            val tMs = i * (1000.0 / 30.0)
            val tSec = tMs / 1000.0
            val pulse = 2.0 * sin(2.0 * kotlin.math.PI * (72.0 / 60.0) * tSec)
            val roi = doubleArrayOf(210.0 + pulse, 80.0 + 0.5 * pulse, 45.0 + 0.2 * pulse)
            coord.pushFingerPpgRois(tMs, roi, roi, roi, roi, roi)

            val dy = 1.4 * sin(2.0 * kotlin.math.PI * (16.0 / 60.0) * tSec)
            for (y in 0 until 24) {
                val ys = y - dy
                val v = (0.5 + 0.28 * sin(2.0 * kotlin.math.PI * ys / 8.0)).toFloat().coerceIn(0f, 1f)
                val rowOff = y * 24
                for (x in 0 until 24) patch[rowOff + x] = v
            }
            coord.pushTorsoLumaFloats(tMs, patch)
        }
        val snap = coord.snapshot(forceRecompute = true)
        val hr = snap.heartRate
        val rr = snap.respRate
        assertTrue(hr != null && abs(hr.bpm - 72.0) <= 1.0, "Expected PPG HR ~72 BPM, got ${hr?.bpm}")
        assertTrue(rr != null && abs(rr.breathsPerMin - 16.0) <= 0.8 && rr.breathCount >= 4, "Expected RR ~16 br/min, got $rr")
    }

    @Test
    fun breakAdvisorStrictPhysiologicalNeverTriggersOnLongCalmSession() {
        val advisor = BreakAdvisorEngine()
        var tMs = 0.0
        var breaths = 0
        var snap = advisor.snapshot()
        // 90 minutes (5400s) of calm breathing at 14.0 br/min (~1 breath every 4.28s)
        for (sec in 0..5400) {
            tMs = sec * 1000.0
            if (sec > 0 && sec % 4 == 0) {
                breaths++
            }
            val phase = if ((sec % 4) < 2) BreathPhase.INHALE else BreathPhase.EXHALE
            snap = advisor.update(
                timestampMs = tMs,
                subjectPresent = true,
                rrBrMin = 14.0,
                rrSqi = 0.85,
                breathCount = breaths,
                breathPhase = phase,
                lastBreathIntervalSec = 4.28,
                motionGated = false,
                hrBpm = 68.0,
                hrSqi = 0.82
            )
            assertTrue(
                snap.status != BreakCoachStatus.SUGGESTED && snap.notificationSeq == 0,
                "Strict physiological mode must not fire timed break during calm 90m session (t=$sec, status=${snap.status})"
            )
        }
        assertTrue(snap.baselineReady, "Baseline should be calibrated after 90m")
        assertTrue(abs(snap.baselineRrBrMin - 14.0) < 0.2, "Expected ~14.0 br/min baseline, got ${snap.baselineRrBrMin}")
        assertTrue(snap.status == BreakCoachStatus.MONITORING, "Expected MONITORING, got ${snap.status}")
        assertTrue(snap.reason == BreakTriggerReason.NONE, "Expected NONE reason, got ${snap.reason}")
        assertTrue(snap.seatedActiveSec >= 5395.0, "Expected seatedActiveSec >= 5395, got ${snap.seatedActiveSec}")
    }

    @Test
    fun breakAdvisorDetectsScreenApneaAndElevatedRrDriftWithMotionGating() {
        val advisor = BreakAdvisorEngine()
        var tMs = 0.0
        var breaths = 0
        var snap = advisor.snapshot()

        // 1. Calibrate for 95s at 14.0 br/min
        for (sec in 0..95) {
            tMs = sec * 1000.0
            if (sec > 0 && sec % 4 == 0) breaths++
            snap = advisor.update(
                timestampMs = tMs,
                subjectPresent = true,
                rrBrMin = 14.0,
                rrSqi = 0.82,
                breathCount = breaths,
                breathPhase = if ((sec % 4) < 2) BreathPhase.INHALE else BreathPhase.EXHALE,
                lastBreathIntervalSec = 4.25,
                motionGated = false,
                hrBpm = 68.0,
                hrSqi = 0.80
            )
        }
        assertTrue(snap.baselineReady && snap.status == BreakCoachStatus.MONITORING, "Expected ready baseline, got $snap")

        // 2. Motion-gated noisy frames with 28 br/min & frozen breathCount must NOT trigger
        for (k in 1..20) {
            tMs += 1000.0
            snap = advisor.update(
                timestampMs = tMs,
                subjectPresent = true,
                rrBrMin = 28.0,
                rrSqi = 0.85,
                breathCount = breaths,
                breathPhase = BreathPhase.IDLE,
                lastBreathIntervalSec = 14.0,
                motionGated = true,
                hrBpm = 110.0,
                hrSqi = 0.80
            )
            assertTrue(snap.notificationSeq == 0 && snap.status == BreakCoachStatus.MONITORING, "Motion-gated frame must not trigger: $snap")
        }

        // 3. Clean breath pause (screen apnea >= 10s -> confirmed after ~12s clean)
        for (k in 1..13) {
            tMs += 1000.0
            snap = advisor.update(
                timestampMs = tMs,
                subjectPresent = true,
                rrBrMin = 14.0,
                rrSqi = 0.78,
                breathCount = breaths,
                breathPhase = BreathPhase.EXHALE,
                lastBreathIntervalSec = 4.25,
                motionGated = false,
                hrBpm = 70.0,
                hrSqi = 0.78
            )
        }
        assertTrue(snap.status == BreakCoachStatus.SUGGESTED, "Expected SUGGESTED for apnea, got $snap")
        assertTrue(snap.reason == BreakTriggerReason.SCREEN_APNEA, "Expected SCREEN_APNEA, got $snap")
        assertTrue(snap.notificationSeq == 1, "Expected notificationSeq=1, got ${snap.notificationSeq}")

        // 4. Snooze for 60s and resume calm breathing so apnea clears during snooze
        snap = advisor.snooze(60.0)
        assertTrue(snap.status == BreakCoachStatus.SNOOZED, "Expected SNOOZED, got $snap")
        for (k in 1..65) {
            tMs += 1000.0
            if (k % 4 == 0) breaths++
            snap = advisor.update(
                timestampMs = tMs,
                subjectPresent = true,
                rrBrMin = 14.0,
                rrSqi = 0.82,
                breathCount = breaths,
                breathPhase = if ((k % 4) < 2) BreathPhase.INHALE else BreathPhase.EXHALE,
                lastBreathIntervalSec = 4.25,
                motionGated = false,
                hrBpm = 68.0,
                hrSqi = 0.80
            )
        }
        assertTrue(snap.status == BreakCoachStatus.MONITORING && snap.notificationSeq == 1, "Expected calm MONITORING after snooze, got $snap")

        // 5. Sustained elevated RR drift (18.5 br/min vs ~14.0 baseline) -> triggers ELEVATED_RR_DRIFT (seq=2)
        for (k in 1..100) {
            tMs += 1000.0
            if (k % 3 == 0) breaths++
            snap = advisor.update(
                timestampMs = tMs,
                subjectPresent = true,
                rrBrMin = 18.5,
                rrSqi = 0.84,
                breathCount = breaths,
                breathPhase = if ((k % 3) == 0) BreathPhase.INHALE else BreathPhase.EXHALE,
                lastBreathIntervalSec = 3.24,
                motionGated = false,
                hrBpm = 78.0,
                hrSqi = 0.80
            )
        }
        assertTrue(snap.status == BreakCoachStatus.SUGGESTED, "Expected SUGGESTED for RR drift, got $snap")
        assertTrue(snap.reason == BreakTriggerReason.ELEVATED_RR_DRIFT, "Expected ELEVATED_RR_DRIFT, got $snap")
        assertTrue(snap.notificationSeq == 2, "Expected notificationSeq=2, got ${snap.notificationSeq}")
    }

    @Test
    fun breakAdvisorAwayAutoResetAndGuidedPacerBiofeedbackSync() {
        val advisor = BreakAdvisorEngine()
        advisor.reset(seedBaselineRr = 14.0, seedBaselineHr = 68.0)

        // 1. Trigger sustained elevated RR drift
        var tMs = 1000.0
        var breaths = 1
        var snap = advisor.update(tMs, true, 14.0, 0.8, breaths, BreathPhase.INHALE, 4.2, false)
        for (k in 1..100) {
            tMs += 1000.0
            if (k % 3 == 0) breaths++
            snap = advisor.update(tMs, true, 18.8, 0.85, breaths, BreathPhase.EXHALE, 3.2, false, 78.0, 0.80)
        }
        assertTrue(snap.status == BreakCoachStatus.SUGGESTED && snap.reason == BreakTriggerReason.ELEVATED_RR_DRIFT)

        // 2. Run 60s guided pacer with matching live INHALE (0..4s) / EXHALE (4..10s) phases
        snap = advisor.startGuidedPacer(60.0)
        assertTrue(snap.status == BreakCoachStatus.PACING && snap.pacer.active)
        var maxSyncSeen = 0.0
        for (k in 1..59) {
            tMs += 1000.0
            val inCycle = k % 10
            val matchedPhase = if (inCycle < 4) BreathPhase.INHALE else BreathPhase.EXHALE
            if (k % 10 == 0) breaths++
            snap = advisor.update(tMs, true, 6.5, 0.85, breaths, matchedPhase, 9.2, false, 64.0, 0.80)
            if (snap.pacer.syncRatio > maxSyncSeen) maxSyncSeen = snap.pacer.syncRatio
        }
        assertTrue(maxSyncSeen >= 0.9, "Expected syncRatio >= 0.9 with matched phases, got $maxSyncSeen")
        // Final second completes the 60s pacer -> transitions to COOLDOWN
        tMs += 1000.0
        snap = advisor.update(tMs, true, 6.5, 0.85, breaths, BreathPhase.EXHALE, 9.2, false, 64.0, 0.80)
        assertTrue(!snap.pacer.active && snap.status == BreakCoachStatus.COOLDOWN, "Expected pacer completion -> COOLDOWN, got $snap")

        // 3. Re-trigger suggestion and verify >= 60s Away auto-resets strain & clears suggestion
        advisor.reset(seedBaselineRr = 14.0, seedBaselineHr = 68.0)
        tMs = 1000.0
        breaths = 1
        snap = advisor.update(tMs, true, 14.0, 0.8, breaths, BreathPhase.INHALE, 4.2, false)
        for (k in 1..100) {
            tMs += 1000.0
            if (k % 3 == 0) breaths++
            snap = advisor.update(tMs, true, 19.0, 0.85, breaths, BreathPhase.EXHALE, 3.1, false, 78.0, 0.80)
        }
        assertTrue(snap.status == BreakCoachStatus.SUGGESTED && snap.strainScore >= 0.9, "Expected SUGGESTED before away test, got $snap")

        for (k in 1..65) {
            tMs += 1000.0
            snap = advisor.update(tMs, false, 0.0, 0.0, breaths, BreathPhase.IDLE, 0.0, false)
        }
        assertTrue(snap.status == BreakCoachStatus.AWAY, "Expected AWAY while away for 65s, got $snap")
        assertTrue(snap.reason == BreakTriggerReason.NONE, "Expected NONE reason after >=60s away reset, got $snap")
        assertTrue(snap.strainScore == 0.0 && snap.seatedActiveSec == 0.0, "Expected zero strain & seated time after reset, got $snap")
        assertTrue(snap.headline.contains("Reset", ignoreCase = true) || snap.detail.contains("reset", ignoreCase = true))

        // Subject returns to desk -> no stale break suggestion
        tMs += 1000.0
        snap = advisor.update(tMs, true, 14.0, 0.82, breaths + 1, BreathPhase.INHALE, 4.2, false)
        assertTrue(snap.status != BreakCoachStatus.SUGGESTED && snap.reason == BreakTriggerReason.NONE, "Expected no stale suggestion on return, got $snap")
    }

    @Test
    fun multiPersonCoordinatorSeparatesTwoSimultaneousSubjects() {
        val fLeft = TrackedBox(0.16f, 0.14f, 0.20f, 0.22f)
        val fRight = TrackedBox(0.64f, 0.14f, 0.20f, 0.22f)
        val geoms = MultiPersonGeometryHelper.computeNonOverlappingBoxes(listOf(fRight, fLeft))
        assertTrue(geoms.size == 2, "Expected 2 sorted geometries")
        val g1 = geoms[0]
        val g2 = geoms[1]
        assertTrue(g1.faceBox.x < g2.faceBox.x, "Geometries must be sorted left-to-right")
        assertTrue(
            g1.torsoBox.x + g1.torsoBox.w < g2.torsoBox.x,
            "Adjacent torso ROIs must not overlap: left=${g1.torsoBox}, right=${g2.torsoBox}"
        )

        val multi = MultiPersonVitalsCoordinator(
            maxPeople = 4,
            targetDurationSec = 18.0,
            torsoWidth = 24,
            torsoHeight = 24
        )
        multi.setMode(MeasurementMode.DUAL_WEBCAM_RPPG_RR)
        val patch1 = FloatArray(24 * 24)
        val patch2 = FloatArray(24 * 24)
        var t1 = -1
        var t2 = -1

        for (i in 0 until 540) {
            val tMs = i * (1000.0 / 30.0)
            val tSec = tMs / 1000.0
            val used = HashSet<Int>()
            t1 = multi.matchOrCreateTrack(tMs, g1.faceBox, g1.torsoBox, used)
            used.add(t1)
            t2 = multi.matchOrCreateTrack(tMs, g2.faceBox, g2.torsoBox, used)
            assertTrue(t1 != t2 && t1 > 0 && t2 > 0, "Expected distinct track IDs: t1=$t1 t2=$t2")

            val p1 = sin(2.0 * kotlin.math.PI * (72.0 / 60.0) * tSec)
            val rgb1 = doubleArrayOf(175.0 + 0.25 * p1, 132.0 + 0.85 * p1, 112.0 + 0.18 * p1)
            val dy1 = 1.4 * sin(2.0 * kotlin.math.PI * (16.0 / 60.0) * tSec)
            for (y in 0 until 24) {
                val ys = y - dy1
                val v = (0.5 + 0.28 * sin(2.0 * kotlin.math.PI * ys / 8.0)).toFloat().coerceIn(0f, 1f)
                val rowOff = y * 24
                for (x in 0 until 24) patch1[rowOff + x] = v
            }
            multi.pushPersonFrame(t1, tMs, g1.faceBox, g1.torsoBox, rgb1, patch1)

            val p2 = sin(2.0 * kotlin.math.PI * (60.0 / 60.0) * tSec)
            val rgb2 = doubleArrayOf(175.0 + 0.25 * p2, 132.0 + 0.85 * p2, 112.0 + 0.18 * p2)
            val dy2 = 1.4 * sin(2.0 * kotlin.math.PI * (12.0 / 60.0) * tSec)
            for (y in 0 until 24) {
                val ys = y - dy2
                val v = (0.5 + 0.28 * sin(2.0 * kotlin.math.PI * ys / 8.0)).toFloat().coerceIn(0f, 1f)
                val rowOff = y * 24
                for (x in 0 until 24) patch2[rowOff + x] = v
            }
            multi.pushPersonFrame(t2, tMs, g2.faceBox, g2.torsoBox, rgb2, patch2)
        }

        multi.assignProfile(t1, "alice_1", "Alice", 0.94)
        multi.assignProfile(t2, "bob_1", "Bob", 0.91)
        val snap = multi.snapshot(forceRecompute = true)
        assertTrue(snap.people.size == 2, "Expected 2 tracked people, got ${snap.people.size}")

        val alice = snap.people[0]
        val bob = snap.people[1]
        assertTrue(alice.profileName == "Alice" && bob.profileName == "Bob")
        assertTrue(abs((alice.heartRate?.bpm ?: 0.0) - 72.0) <= 1.5, "Expected Alice HR ~72, got ${alice.heartRate?.bpm}")
        assertTrue(abs((alice.respRate?.breathsPerMin ?: 0.0) - 16.0) <= 0.8, "Expected Alice RR ~16, got ${alice.respRate?.breathsPerMin}")
        assertTrue(abs((bob.heartRate?.bpm ?: 0.0) - 60.0) <= 1.5, "Expected Bob HR ~60, got ${bob.heartRate?.bpm}")
        assertTrue(abs((bob.respRate?.breathsPerMin ?: 0.0) - 12.0) <= 0.8, "Expected Bob RR ~12, got ${bob.respRate?.breathsPerMin}")
        assertTrue((alice.respRate?.breathCount ?: 0) >= 3 && (bob.respRate?.breathCount ?: 0) >= 2)
    }
}
