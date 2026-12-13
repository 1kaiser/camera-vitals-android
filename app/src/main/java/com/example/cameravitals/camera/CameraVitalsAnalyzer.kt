package com.example.cameravitals.camera

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.VitalsConstants
import java.nio.ByteBuffer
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
    val torsoLuma: FloatArray?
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
 * Zero-allocation YUV_420_888 CameraX analyzer extracting:
 * - 5 spatial RGB means (Full, Left, Right, Top, Bottom) in Finger PPG mode
 * - YCbCr skin-filtered Face RGB mean + gravity-vertical 80x96 Chest Y patch in Dual/RR modes
 */
class CameraVitalsAnalyzer(
    private val modeProvider: () -> MeasurementMode,
    private val faceRoiProvider: () -> NormalizedRect,
    private val torsoRoiProvider: () -> NormalizedRect,
    private val mirrorProvider: () -> Boolean,
    private val onAnalyzed: (AnalyzedFramePayload) -> Unit
) : ImageAnalysis.Analyzer {

    private val torsoBuffer = FloatArray(VitalsConstants.DEFAULT_TORSO_WIDTH * VitalsConstants.DEFAULT_TORSO_HEIGHT)
    private val rgbScratch = DoubleArray(3)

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
                    val mirror = mirrorProvider()
                    val faceRgb = if (mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR) {
                        extractFaceRgb(
                            faceRoiProvider(),
                            w, h, rot, mirror,
                            yBuf, yRowStride, yPixStride,
                            uBuf, uRowStride, uPixStride,
                            vBuf, vRowStride, vPixStride
                        )
                    } else null

                    extractTorsoLumaPatch(
                        torsoRoiProvider(),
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
                            torsoLuma = torsoBuffer.copyOf()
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
}
