package com.example.cameravitals.camera

import android.graphics.Rect
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.cameravitals.core.FaceProfileMatcher
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.VitalsConstants
import java.nio.ByteBuffer
import java.util.Arrays
import kotlin.math.max
import kotlin.math.min

data class NormalizedRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

data class AnalyzedFramePayload(
    val timestampMs: Double,
    val mode: MeasurementMode,
    val fingerRois: Array<DoubleArray>?,
    val faceRgb: DoubleArray?,
    val torsoLuma: FloatArray?,
    val usedTorsoRoi: NormalizedRect? = null,
    val detectedFaceBox: NormalizedRect? = null,
    val facePatchRgb32: FloatArray? = null
)

/**
 * Pure mapping between upright display-normalized coordinates [0..1]^2 and
 * raw sensor buffer coordinates, handling 0/90/180/270 degree rotation and front mirroring.
 */
object UprightFrameMapper {
    fun uprightToRawNorm(
        u: Float,
        v: Float,
        rotationDegrees: Int,
        mirrorHorizontal: Boolean
    ): Pair<Float, Float> {
        val ue = if (mirrorHorizontal) 1f - u else u
        val deg = ((rotationDegrees % 360) + 360) % 360
        return when (deg) {
            90 -> v to (1f - ue)
            180 -> (1f - ue) to (1f - v)
            270 -> (1f - v) to ue
            else -> ue to v
        }
    }

    fun rawToUprightNorm(
        rx: Float,
        ry: Float,
        rotationDegrees: Int,
        mirrorHorizontal: Boolean
    ): Pair<Float, Float> {
        val deg = ((rotationDegrees % 360) + 360) % 360
        val (ue, v) = when (deg) {
            90 -> (1f - ry) to rx
            180 -> (1f - rx) to (1f - ry)
            270 -> ry to (1f - rx)
            else -> rx to ry
        }
        val u = if (mirrorHorizontal) 1f - ue else ue
        return u to v
    }

    fun yuvToRgb(y: Int, u: Int, v: Int, outRgb: DoubleArray, offset: Int = 0) {
        val yf = y.toDouble()
        val uf = u.toDouble() - 128.0
        val vf = v.toDouble() - 128.0
        val r = (yf + 1.402 * vf).coerceIn(0.0, 255.0)
        val g = (yf - 0.344136 * uf - 0.714136 * vf).coerceIn(0.0, 255.0)
        val b = (yf + 1.772 * uf).coerceIn(0.0, 255.0)
        outRgb[offset] = r
        outRgb[offset + 1] = g
        outRgb[offset + 2] = b
    }
}

/**
 * Transforms Camera2 hardware ISP `STATISTICS_FACES` rectangles (sensor active-array coordinates)
 * into upright display-normalized coordinates [0..1]^2.
 */
object Camera2FaceMapper {
    fun sensorRectToUprightNorm(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        activeW: Int,
        activeH: Int,
        rotationDegrees: Int,
        mirrorHorizontal: Boolean
    ): NormalizedRect? {
        if (activeW <= 0 || activeH <= 0 || right <= left || bottom <= top) return null
        val rx0 = (left.toFloat() / activeW).coerceIn(0f, 1f)
        val ry0 = (top.toFloat() / activeH).coerceIn(0f, 1f)
        val rx1 = (right.toFloat() / activeW).coerceIn(0f, 1f)
        val ry1 = (bottom.toFloat() / activeH).coerceIn(0f, 1f)

        val corners = arrayOf(
            UprightFrameMapper.rawToUprightNorm(rx0, ry0, rotationDegrees, mirrorHorizontal),
            UprightFrameMapper.rawToUprightNorm(rx1, ry0, rotationDegrees, mirrorHorizontal),
            UprightFrameMapper.rawToUprightNorm(rx0, ry1, rotationDegrees, mirrorHorizontal),
            UprightFrameMapper.rawToUprightNorm(rx1, ry1, rotationDegrees, mirrorHorizontal)
        )
        var minU = 1f
        var maxU = 0f
        var minV = 1f
        var maxV = 0f
        for ((u, v) in corners) {
            if (u < minU) minU = u
            if (u > maxU) maxU = u
            if (v < minV) minV = v
            if (v > maxV) maxV = v
        }
        val x = minU.coerceIn(0.02f, 0.90f)
        val y = minV.coerceIn(0.02f, 0.85f)
        val w = (maxU - minU).coerceIn(0.08f, 0.80f)
        val h = (maxV - minV).coerceIn(0.08f, 0.80f)
        return NormalizedRect(
            x = min(x, 0.96f - w),
            y = min(y, 0.96f - h),
            w = w,
            h = h
        )
    }

    fun sensorRectToUprightNorm(
        faceBounds: Rect,
        activeArray: Rect,
        rotationDegrees: Int,
        mirrorHorizontal: Boolean
    ): NormalizedRect? {
        val aw = activeArray.width()
        val ah = activeArray.height()
        if (aw <= 0 || ah <= 0) return null
        return sensorRectToUprightNorm(
            left = faceBounds.left - activeArray.left,
            top = faceBounds.top - activeArray.top,
            right = faceBounds.right - activeArray.left,
            bottom = faceBounds.bottom - activeArray.top,
            activeW = aw,
            activeH = ah,
            rotationDegrees = rotationDegrees,
            mirrorHorizontal = mirrorHorizontal
        )
    }
}

/**
 * Zero-allocation YUV_420_888 CameraX analyzer extracting:
 * - 5 spatial RGB means (Full, Left, Right, Top, Bottom) in Finger PPG mode
 * - YCbCr skin-filtered Face RGB mean + gravity-vertical 80x96 Chest Y patch + auto-tracked face box in Dual/RR modes
 */
class CameraVitalsAnalyzer(
    private val modeProvider: () -> MeasurementMode,
    private val faceRoiProvider: () -> NormalizedRect,
    private val torsoRoiProvider: () -> NormalizedRect,
    private val mirrorProvider: () -> Boolean,
    private val onAnalyzed: (AnalyzedFramePayload) -> Unit,
    private val autoTrackProvider: () -> Boolean = { true },
    private val ispFaceProvider: () -> NormalizedRect? = { null }
) : ImageAnalysis.Analyzer {

    private val torsoBuffer = FloatArray(VitalsConstants.DEFAULT_TORSO_WIDTH * VitalsConstants.DEFAULT_TORSO_HEIGHT)
    private val facePatchBuf = FloatArray(FaceProfileMatcher.PATCH_SIZE * FaceProfileMatcher.PATCH_SIZE * 3)
    private val rgbScratch = DoubleArray(3)
    private val skinXs = FloatArray(48 * 36)
    private val skinYs = FloatArray(48 * 36)
    private var frameSeq: Int = 0

    override fun analyze(image: ImageProxy) {
        try {
            val w = image.width
            val h = image.height
            val planes = image.planes
            if (w <= 0 || h <= 0 || planes.size < 3) return

            val yPlane = planes[0]
            val uPlane = planes[1]
            val vPlane = planes[2]

            val yBuf = yPlane.buffer
            val uBuf = uPlane.buffer
            val vBuf = vPlane.buffer

            val yRowStride = yPlane.rowStride
            val yPixStride = yPlane.pixelStride
            val uRowStride = uPlane.rowStride
            val uPixStride = uPlane.pixelStride
            val vRowStride = vPlane.rowStride
            val vPixStride = vPlane.pixelStride

            val rot = image.imageInfo.rotationDegrees
            val timestampMs = image.imageInfo.timestamp / 1_000_000.0
            val mode = modeProvider()

            when (mode) {
                MeasurementMode.FINGER_PPG -> {
                    val rois = extractFiveFingerRois(
                        w, h, rot,
                        yBuf, yRowStride, yPixStride,
                        uBuf, uRowStride, uPixStride,
                        vBuf, vRowStride, vPixStride
                    )
                    onAnalyzed(
                        AnalyzedFramePayload(
                            timestampMs = timestampMs,
                            mode = mode,
                            fingerRois = rois,
                            faceRgb = null,
                            torsoLuma = null
                        )
                    )
                }

                MeasurementMode.DUAL_WEBCAM_RPPG_RR, MeasurementMode.RESPIRATORY_ONLY -> {
                    val seq = frameSeq++
                    val mirror = mirrorProvider()
                    val ispFace = ispFaceProvider()
                    val detectedFace = ispFace ?: if (autoTrackProvider() && (seq % 4 == 0)) {
                        detectYCbCrSkinFaceBox(
                            w, h, rot, mirror,
                            yBuf, yRowStride, yPixStride,
                            uBuf, uRowStride, uPixStride,
                            vBuf, vRowStride, vPixStride
                        )
                    } else null

                    val faceRoi = faceRoiProvider()
                    val torsoRoi = torsoRoiProvider()

                    val faceRgb = if (mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR) {
                        extractFaceRgb(
                            faceRoi,
                            w, h, rot, mirror,
                            yBuf, yRowStride, yPixStride,
                            uBuf, uRowStride, uPixStride,
                            vBuf, vRowStride, vPixStride
                        )
                    } else null

                    val facePatch = if (seq == 2 || (seq % 15 == 0)) {
                        extractFacePatchRgb32(
                            detectedFace ?: faceRoi,
                            w, h, rot, mirror,
                            yBuf, yRowStride, yPixStride,
                            uBuf, uRowStride, uPixStride,
                            vBuf, vRowStride, vPixStride
                        )
                    } else null

                    extractTorsoLumaPatch(
                        torsoRoi,
                        w, h, rot, mirror,
                        yBuf, yRowStride, yPixStride,
                        torsoBuffer
                    )

                    onAnalyzed(
                        AnalyzedFramePayload(
                            timestampMs = timestampMs,
                            mode = mode,
                            fingerRois = null,
                            faceRgb = faceRgb,
                            torsoLuma = torsoBuffer.copyOf(),
                            usedTorsoRoi = torsoRoi,
                            detectedFaceBox = detectedFace,
                            facePatchRgb32 = facePatch
                        )
                    )
                }

                MeasurementMode.THERMAL_ONLY -> Unit
            }
        } finally {
            image.close()
        }
    }

    private fun extractFiveFingerRois(
        w: Int,
        h: Int,
        rot: Int,
        yBuf: ByteBuffer, yRowStride: Int, yPixStride: Int,
        uBuf: ByteBuffer, uRowStride: Int, uPixStride: Int,
        vBuf: ByteBuffer, vRowStride: Int, vPixStride: Int
    ): Array<DoubleArray> {
        val sumR = DoubleArray(5)
        val sumG = DoubleArray(5)
        val sumB = DoubleArray(5)
        val cnt = IntArray(5)

        val gridN = 24
        for (gy in 0 until gridN) {
            val vNorm = (gy + 0.5f) / gridN
            val isTop = vNorm < 0.5f
            for (gx in 0 until gridN) {
                val uNorm = (gx + 0.5f) / gridN
                val (rx, ry) = UprightFrameMapper.uprightToRawNorm(uNorm, vNorm, rot, mirrorHorizontal = false)
                val sx = (rx * (w - 1)).toInt().coerceIn(0, w - 1)
                val sy = (ry * (h - 1)).toInt().coerceIn(0, h - 1)

                val yVal = yBuf.get(sy * yRowStride + sx * yPixStride).toInt() and 0xFF
                val uvx = sx shr 1
                val uvy = sy shr 1
                val uVal = uBuf.get(uvy * uRowStride + uvx * uPixStride).toInt() and 0xFF
                val vVal = vBuf.get(uvy * vRowStride + uvx * vPixStride).toInt() and 0xFF
                UprightFrameMapper.yuvToRgb(yVal, uVal, vVal, rgbScratch)

                val r = rgbScratch[0]
                val g = rgbScratch[1]
                val b = rgbScratch[2]

                sumR[0] += r; sumG[0] += g; sumB[0] += b; cnt[0]++
                val lr = if (uNorm < 0.5f) 1 else 2
                sumR[lr] += r; sumG[lr] += g; sumB[lr] += b; cnt[lr]++
                val tb = if (isTop) 3 else 4
                sumR[tb] += r; sumG[tb] += g; sumB[tb] += b; cnt[tb]++
            }
        }

        return Array(5) { idx ->
            val c = max(1, cnt[idx]).toDouble()
            doubleArrayOf(sumR[idx] / c, sumG[idx] / c, sumB[idx] / c)
        }
    }

    private fun extractFaceRgb(
        roi: NormalizedRect,
        w: Int,
        h: Int,
        rot: Int,
        mirror: Boolean,
        yBuf: ByteBuffer, yRowStride: Int, yPixStride: Int,
        uBuf: ByteBuffer, uRowStride: Int, uPixStride: Int,
        vBuf: ByteBuffer, vRowStride: Int, vPixStride: Int
    ): DoubleArray {
        var skinR = 0.0; var skinG = 0.0; var skinB = 0.0; var skinCnt = 0
        var allR = 0.0; var allG = 0.0; var allB = 0.0; var allCnt = 0

        val steps = 20
        for (gy in 0 until steps) {
            val vNorm = roi.y + roi.h * (gy + 0.5f) / steps
            for (gx in 0 until steps) {
                val uNorm = roi.x + roi.w * (gx + 0.5f) / steps
                val (rx, ry) = UprightFrameMapper.uprightToRawNorm(
                    uNorm.coerceIn(0f, 1f),
                    vNorm.coerceIn(0f, 1f),
                    rot,
                    mirrorHorizontal = mirror
                )
                val sx = (rx * (w - 1)).toInt().coerceIn(0, w - 1)
                val sy = (ry * (h - 1)).toInt().coerceIn(0, h - 1)

                val yVal = yBuf.get(sy * yRowStride + sx * yPixStride).toInt() and 0xFF
                val uvx = sx shr 1
                val uvy = sy shr 1
                val uVal = uBuf.get(uvy * uRowStride + uvx * uPixStride).toInt() and 0xFF
                val vVal = vBuf.get(uvy * vRowStride + uvx * vPixStride).toInt() and 0xFF
                UprightFrameMapper.yuvToRgb(yVal, uVal, vVal, rgbScratch)

                val r = rgbScratch[0]
                val g = rgbScratch[1]
                val b = rgbScratch[2]
                allR += r; allG += g; allB += b; allCnt++

                if (yVal > 45 && r > g && uVal in 75..135 && vVal in 129..178) {
                    skinR += r; skinG += g; skinB += b; skinCnt++
                }
            }
        }

        return if (skinCnt >= max(10, allCnt / 5)) {
            val c = skinCnt.toDouble()
            doubleArrayOf(skinR / c, skinG / c, skinB / c)
        } else {
            val c = max(1, allCnt).toDouble()
            doubleArrayOf(allR / c, allG / c, allB / c)
        }
    }

    private fun extractTorsoLumaPatch(
        roi: NormalizedRect,
        w: Int,
        h: Int,
        rot: Int,
        mirror: Boolean,
        yBuf: ByteBuffer, yRowStride: Int, yPixStride: Int,
        dst: FloatArray
    ) {
        val tw = VitalsConstants.DEFAULT_TORSO_WIDTH
        val th = VitalsConstants.DEFAULT_TORSO_HEIGHT
        val inv255 = 1.0f / 255.0f

        for (py in 0 until th) {
            val vNorm = (roi.y + roi.h * (py + 0.5f) / th).coerceIn(0f, 1f)
            val rowOff = py * tw
            for (px in 0 until tw) {
                val uNorm = (roi.x + roi.w * (px + 0.5f) / tw).coerceIn(0f, 1f)
                val (rx, ry) = UprightFrameMapper.uprightToRawNorm(uNorm, vNorm, rot, mirrorHorizontal = mirror)
                val sx = min(w - 1, max(0, (rx * (w - 1)).toInt()))
                val sy = min(h - 1, max(0, (ry * (h - 1)).toInt()))
                val yVal = yBuf.get(sy * yRowStride + sx * yPixStride).toInt() and 0xFF
                dst[rowOff + px] = yVal * inv255
            }
        }
    }

    private fun detectYCbCrSkinFaceBox(
        w: Int,
        h: Int,
        rot: Int,
        mirror: Boolean,
        yBuf: ByteBuffer, yRowStride: Int, yPixStride: Int,
        uBuf: ByteBuffer, uRowStride: Int, uPixStride: Int,
        vBuf: ByteBuffer, vRowStride: Int, vPixStride: Int
    ): NormalizedRect? {
        val sw = 48
        val sh = 36
        val maxGy = (sh * 0.68f).toInt()
        var cnt = 0
        for (gy in 1 until maxGy) {
            val vNorm = (gy + 0.5f) / sh
            for (gx in 2 until sw - 2) {
                val uNorm = (gx + 0.5f) / sw
                val (rx, ry) = UprightFrameMapper.uprightToRawNorm(uNorm, vNorm, rot, mirrorHorizontal = mirror)
                val sx = (rx * (w - 1)).toInt().coerceIn(0, w - 1)
                val sy = (ry * (h - 1)).toInt().coerceIn(0, h - 1)
                val yVal = yBuf.get(sy * yRowStride + sx * yPixStride).toInt() and 0xFF
                val uvx = sx shr 1
                val uvy = sy shr 1
                val uVal = uBuf.get(uvy * uRowStride + uvx * uPixStride).toInt() and 0xFF
                val vVal = vBuf.get(uvy * vRowStride + uvx * vPixStride).toInt() and 0xFF
                UprightFrameMapper.yuvToRgb(yVal, uVal, vVal, rgbScratch)
                if (yVal > 45 && rgbScratch[0] > rgbScratch[1] && uVal in 75..132 && vVal in 131..176) {
                    skinXs[cnt] = uNorm
                    skinYs[cnt] = vNorm
                    cnt++
                }
            }
        }
        if (cnt < (sw * sh * 0.022f).toInt()) return null
        Arrays.sort(skinXs, 0, cnt)
        Arrays.sort(skinYs, 0, cnt)
        val x0 = skinXs[(cnt * 0.10f).toInt()]
        val x1 = skinXs[(cnt * 0.90f).toInt().coerceAtMost(cnt - 1)]
        val y0 = skinYs[(cnt * 0.08f).toInt()]
        val y1 = skinYs[(cnt * 0.90f).toInt().coerceAtMost(cnt - 1)]
        val fw = (x1 - x0).coerceIn(0.15f, 0.46f)
        val fh = (y1 - y0).coerceIn(0.15f, 0.44f)
        return NormalizedRect(
            x = x0.coerceIn(0.04f, 0.96f - fw),
            y = y0.coerceIn(0.02f, 0.64f - fh),
            w = fw,
            h = fh
        )
    }

    private fun extractFacePatchRgb32(
        roi: NormalizedRect,
        w: Int,
        h: Int,
        rot: Int,
        mirror: Boolean,
        yBuf: ByteBuffer, yRowStride: Int, yPixStride: Int,
        uBuf: ByteBuffer, uRowStride: Int, uPixStride: Int,
        vBuf: ByteBuffer, vRowStride: Int, vPixStride: Int
    ): FloatArray {
        val sz = FaceProfileMatcher.PATCH_SIZE
        var idx = 0
        for (py in 0 until sz) {
            val vNorm = (roi.y + roi.h * (py + 0.5f) / sz).coerceIn(0f, 1f)
            for (px in 0 until sz) {
                val uNorm = (roi.x + roi.w * (px + 0.5f) / sz).coerceIn(0f, 1f)
                val (rx, ry) = UprightFrameMapper.uprightToRawNorm(uNorm, vNorm, rot, mirrorHorizontal = mirror)
                val sx = min(w - 1, max(0, (rx * (w - 1)).toInt()))
                val sy = min(h - 1, max(0, (ry * (h - 1)).toInt()))
                val yVal = yBuf.get(sy * yRowStride + sx * yPixStride).toInt() and 0xFF
                val uvx = sx shr 1
                val uvy = sy shr 1
                val uVal = uBuf.get(uvy * uRowStride + uvx * uPixStride).toInt() and 0xFF
                val vVal = vBuf.get(uvy * vRowStride + uvx * vPixStride).toInt() and 0xFF
                UprightFrameMapper.yuvToRgb(yVal, uVal, vVal, rgbScratch)
                facePatchBuf[idx++] = rgbScratch[0].toFloat()
                facePatchBuf[idx++] = rgbScratch[1].toFloat()
                facePatchBuf[idx++] = rgbScratch[2].toFloat()
            }
        }
        return facePatchBuf.copyOf()
    }
}
