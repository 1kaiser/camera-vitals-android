package com.example.cameravitals.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

data class HeadPose(
    val yawDeg: Double,
    val pitchDeg: Double,
    val rollDeg: Double,
    val angularSpeedDegPerSec: Double = 0.0,
    val motionGated: Boolean = false,
    val activeCheek: String = "BOTH",
    val source: String = "mediapipe"
)

data class PoseAdaptiveBoxes(
    val rppgFaceBox: TrackedBox,
    val torsoBox: TrackedBox,
    val activeCheek: String
)

object HeadPoseMath {
    private const val RAD_TO_DEG = 180.0 / PI
    private const val DEG_TO_RAD = PI / 180.0

    const val CHEEK_YAW_THRESHOLD_DEG = 12.0
    const val PROFILE_FREEZE_YAW_DEG = 26.0
    const val PROFILE_FREEZE_PITCH_DEG = 22.0
    const val MOTION_GATE_YAW_DEG = 38.0
    const val MOTION_GATE_PITCH_DEG = 30.0
    const val MOTION_GATE_OMEGA_DEG_PER_SEC = 50.0

    /**
     * Decomposes a 4x4 homogeneous transform matrix from MediaPipe (`facialTransformationMatrixes`)
     * into head Euler angles in degrees:
     * - `yawDeg`: positive when nose points toward viewer's right (`+X` in upright image)
     * - `pitchDeg`: positive when chin lifts / face tilts upward
     * - `rollDeg`: positive for clockwise tilt in the upright image plane
     *
     * Auto-detects column-major (MediaPipe Android / OpenGL: translation in m[12..14])
     * vs row-major (m[3], m[7], m[11]) unless explicitly specified via [rowMajor].
     */
    fun fromMatrix4x4(
        m: FloatArray,
        mirrorHorizontal: Boolean = false,
        rowMajor: Boolean? = null,
        source: String = "mediapipe"
    ): HeadPose {
        require(m.size >= 16) { "Expected 16-element 4x4 matrix, got ${m.size}" }
        val isRowMajor = rowMajor ?: (abs(m[11]) > abs(m[14]) + 0.5f)

        val r00: Double
        val r01: Double
        val r02: Double
        val r11: Double
        val r12: Double
        val r22: Double

        if (isRowMajor) {
            r00 = m[0].toDouble()
            r01 = m[1].toDouble()
            r02 = m[2].toDouble()
            r11 = m[5].toDouble()
            r12 = m[6].toDouble()
            r22 = m[10].toDouble()
        } else {
            // Column-major: col 0 = [0,1,2], col 1 = [4,5,6], col 2 = [8,9,10]
            r00 = m[0].toDouble()
            r01 = m[4].toDouble()
            r02 = m[8].toDouble()
            r11 = m[5].toDouble()
            r12 = m[9].toDouble()
            r22 = m[10].toDouble()
        }

        // Handle unnormalized scale safely; rotation columns share isotropic scale in MediaPipe Procrustes solver.
        val rawYaw = atan2(r02, hypot(r12, r22)) * RAD_TO_DEG
        val rawPitch = atan2(r12, hypot(r02, r22)) * RAD_TO_DEG
        val rawRoll = if (hypot(r01, r11) > 1e-5) {
            atan2(r01, r11) * RAD_TO_DEG
        } else {
            atan2(r00, 1.0) * RAD_TO_DEG
        }

        val yaw = if (mirrorHorizontal) -rawYaw else rawYaw
        val pitch = rawPitch
        val roll = if (mirrorHorizontal) -rawRoll else rawRoll

        return HeadPose(
            yawDeg = roundTenth(yaw),
            pitchDeg = roundTenth(pitch),
            rollDeg = roundTenth(roll),
            angularSpeedDegPerSec = 0.0,
            motionGated = abs(yaw) > MOTION_GATE_YAW_DEG || abs(pitch) > MOTION_GATE_PITCH_DEG,
            activeCheek = classifyActiveCheek(yaw),
            source = source
        )
    }

    /**
     * Fallback pose estimation from upright normalized face landmarks (`u` in [0..1] right, `v` in [0..1] down).
     */
    fun fromUprightLandmarks(
        leftEyeX: Float,
        leftEyeY: Float,
        rightEyeX: Float,
        rightEyeY: Float,
        noseX: Float,
        noseY: Float,
        chinX: Float,
        chinY: Float,
        source: String = "mediapipe_landmarks"
    ): HeadPose {
        val eyeMidX = (leftEyeX + rightEyeX) * 0.5f
        val eyeMidY = (leftEyeY + rightEyeY) * 0.5f
        val interOcular = hypot((rightEyeX - leftEyeX).toDouble(), (rightEyeY - leftEyeY).toDouble())
            .coerceAtLeast(1e-4)

        val rollDeg = atan2((rightEyeY - leftEyeY).toDouble(), (rightEyeX - leftEyeX).toDouble()) * RAD_TO_DEG
        // Nose offset relative to eye midpoint gives yaw approximation (~42 deg per half-interocular shift).
        val yawDeg = (((noseX - eyeMidX) / interOcular) * 70.0).coerceIn(-60.0, 60.0)
        // Vertical ratio of nose between eye midpoint and chin (~0.45 neutral).
        val faceVertical = (chinY - eyeMidY).toDouble().coerceAtLeast(interOcular * 0.7)
        val noseFrac = ((noseY - eyeMidY) / faceVertical).coerceIn(0.15, 0.85)
        val pitchDeg = ((0.44 - noseFrac) * 95.0).coerceIn(-45.0, 45.0)

        return HeadPose(
            yawDeg = roundTenth(yawDeg),
            pitchDeg = roundTenth(pitchDeg),
            rollDeg = roundTenth(rollDeg),
            angularSpeedDegPerSec = 0.0,
            motionGated = abs(yawDeg) > MOTION_GATE_YAW_DEG || abs(pitchDeg) > MOTION_GATE_PITCH_DEG,
            activeCheek = classifyActiveCheek(yawDeg),
            source = source
        )
    }

    fun classifyActiveCheek(yawDeg: Double): String {
        return when {
            yawDeg > CHEEK_YAW_THRESHOLD_DEG -> "LEFT_CHEEK"
            yawDeg < -CHEEK_YAW_THRESHOLD_DEG -> "RIGHT_CHEEK"
            else -> "BOTH"
        }
    }

    fun withAngularMotion(
        prev: HeadPose?,
        prevTsMs: Double?,
        cur: HeadPose,
        tsMs: Double
    ): HeadPose {
        val omega = if (prev != null && prevTsMs != null && tsMs > prevTsMs + 5.0) {
            val dtSec = ((tsMs - prevTsMs) / 1000.0).coerceAtLeast(0.015)
            val dYaw = cur.yawDeg - prev.yawDeg
            val dPitch = cur.pitchDeg - prev.pitchDeg
            val dRoll = cur.rollDeg - prev.rollDeg
            sqrt(dYaw * dYaw + dPitch * dPitch + dRoll * dRoll) / dtSec
        } else {
            prev?.angularSpeedDegPerSec ?: 0.0
        }

        val smoothedOmega = if (prev != null) {
            0.35 * omega + 0.65 * prev.angularSpeedDegPerSec
        } else {
            omega
        }

        val gated = abs(cur.yawDeg) > MOTION_GATE_YAW_DEG ||
            abs(cur.pitchDeg) > MOTION_GATE_PITCH_DEG ||
            smoothedOmega > MOTION_GATE_OMEGA_DEG_PER_SEC

        return cur.copy(
            angularSpeedDegPerSec = roundTenth(smoothedOmega),
            motionGated = gated,
            activeCheek = classifyActiveCheek(cur.yawDeg)
        )
    }

    fun shouldFreezeProfileMatch(pose: HeadPose?): Boolean {
        if (pose == null) return false
        return abs(pose.yawDeg) > PROFILE_FREEZE_YAW_DEG ||
            abs(pose.pitchDeg) > PROFILE_FREEZE_PITCH_DEG
    }

    /**
     * Adjusts the rPPG face sampling ROI toward the camera-facing cheek under large yaw,
     * and keeps the respiratory chest ROI anchored over the sternum under head roll and chin movement.
     */
    fun computeAdaptiveBoxes(
        faceBox: TrackedBox,
        chinX: Float? = null,
        chinY: Float? = null,
        pose: HeadPose? = null
    ): PoseAdaptiveBoxes {
        val activeCheek = pose?.let { classifyActiveCheek(it.yawDeg) } ?: "BOTH"

        val rppgFaceBox = when (activeCheek) {
            "LEFT_CHEEK" -> {
                val cw = (faceBox.w * 0.56f).coerceIn(0.08f, faceBox.w)
                val ch = (faceBox.h * 0.72f).coerceIn(0.08f, faceBox.h)
                val cx = (faceBox.x + faceBox.w * 0.04f).coerceIn(0.02f, 0.98f - cw)
                val cy = (faceBox.y + faceBox.h * 0.14f).coerceIn(0.02f, 0.96f - ch)
                TrackedBox(cx, cy, cw, ch)
            }
            "RIGHT_CHEEK" -> {
                val cw = (faceBox.w * 0.56f).coerceIn(0.08f, faceBox.w)
                val ch = (faceBox.h * 0.72f).coerceIn(0.08f, faceBox.h)
                val cx = (faceBox.x + faceBox.w * 0.40f).coerceIn(0.02f, 0.98f - cw)
                val cy = (faceBox.y + faceBox.h * 0.14f).coerceIn(0.02f, 0.96f - ch)
                TrackedBox(cx, cy, cw, ch)
            }
            else -> faceBox
        }

        val tw = (2.5f * faceBox.w).coerceIn(0.40f, 0.88f)
        val th = (1.4f * faceBox.h).coerceIn(0.30f, 0.58f)

        val faceCenterX = faceBox.x + faceBox.w * 0.5f
        val anchorCenterX = if (chinX != null) {
            (0.5f * chinX + 0.5f * faceCenterX).coerceIn(0.08f, 0.92f)
        } else {
            faceCenterX
        }
        val rollShift = if (pose != null) {
            (-sin(pose.rollDeg * DEG_TO_RAD) * 0.35 * faceBox.h).toFloat()
        } else {
            0f
        }
        val tx = (anchorCenterX + rollShift - tw * 0.5f).coerceIn(0.04f, 0.96f - tw)

        val baseChinY = chinY?.coerceIn(faceBox.y + faceBox.h * 0.65f, 0.72f)
            ?: (faceBox.y + faceBox.h)
        val ty = maxOf(faceBox.y + faceBox.h * 0.92f, baseChinY + 0.03f)
            .coerceAtMost(0.97f - th)

        return PoseAdaptiveBoxes(
            rppgFaceBox = rppgFaceBox,
            torsoBox = TrackedBox(tx, ty, tw, th),
            activeCheek = activeCheek
        )
    }

    private fun roundTenth(v: Double): Double = round(v * 10.0) / 10.0
}
