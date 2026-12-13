package com.example.cameravitals.camera

import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Range
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.cameravitals.core.FaceProfileMatcher
import com.example.cameravitals.core.HeadPose
import com.example.cameravitals.core.HeadPoseMath
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.MultiPersonGeometryHelper
import com.example.cameravitals.core.TrackedBox
import com.example.cameravitals.core.VitalsConstants
import java.nio.ByteBuffer
import java.util.ArrayDeque
import java.util.Arrays
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class NormalizedRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

data class DetectedPersonSample(
    val faceBox: NormalizedRect,
    val torsoBox: NormalizedRect,
    val rppgFaceBox: NormalizedRect,
    val faceRgb: DoubleArray?,
    val torsoLuma: FloatArray,
    val facePatchRgb32: FloatArray?,
    val headPose: HeadPose?
)

data class AnalyzedFramePayload(
    val timestampMs: Double,
    val mode: MeasurementMode,
    val fingerRois: Array<DoubleArray>?,
    val faceRgb: DoubleArray?,
    val torsoLuma: FloatArray?,
    val usedTorsoRoi: NormalizedRect? = null,
    val detectedFaceBox: NormalizedRect? = null,
    val facePatchRgb32: FloatArray? = null,
    val uprightAspect: Float = 0.75f,
    val headPose: HeadPose? = null,
    val chinNormX: Float? = null,
    val chinNormY: Float? = null,
    val rppgFaceBox: NormalizedRect? = null,
    val multiPeople: List<DetectedPersonSample> = emptyList()
)

/**
 * Pure mapping between normalized upright camera frame coordinates [0..1]^2 and
 * `PreviewView.ScaleType.FILL_CENTER` displayed viewport pixel coordinates (zero pillarbox).
 */
object FillCenterViewportMapper {
    data class MappedRect(
        val left: Float,
        val top: Float,
        val width: Float,
        val height: Float
    )

    private fun layoutParams(imgAspect: Float, viewW: Float, viewH: Float): FloatArray {
        val safeW = viewW.coerceAtLeast(1f)
        val safeH = viewH.coerceAtLeast(1f)
        val safeAspect = imgAspect.coerceAtLeast(0.1f)
        val viewAspect = safeW / safeH
        val dispW: Float
        val dispH: Float
        if (viewAspect >= safeAspect) {
            dispW = safeW
            dispH = safeW / safeAspect
        } else {
            dispH = safeH
            dispW = safeH * safeAspect
        }
        val cropX = (dispW - safeW) * 0.5f
        val cropY = (dispH - safeH) * 0.5f
        return floatArrayOf(dispW, dispH, cropX, cropY)
    }

    fun imageNormToViewPx(
        u: Float,
        v: Float,
        imgAspect: Float,
        viewW: Float,
        viewH: Float
    ): Pair<Float, Float> {
        val p = layoutParams(imgAspect, viewW, viewH)
        return (u * p[0] - p[2]) to (v * p[1] - p[3])
    }

    fun viewPxToImageNorm(
        xPx: Float,
        yPx: Float,
        imgAspect: Float,
        viewW: Float,
        viewH: Float
    ): Pair<Float, Float> {
        val p = layoutParams(imgAspect, viewW, viewH)
        return ((xPx + p[2]) / p[0]) to ((yPx + p[3]) / p[1])
    }

    fun deltaViewPxToImageNorm(
        dxPx: Float,
        dyPx: Float,
        imgAspect: Float,
        viewW: Float,
        viewH: Float
    ): Pair<Float, Float> {
        val p = layoutParams(imgAspect, viewW, viewH)
        return (dxPx / p[0]) to (dyPx / p[1])
    }

    fun normRectToViewRect(
        rect: NormalizedRect,
        imgAspect: Float,
        viewW: Float,
        viewH: Float
    ): MappedRect {
        val p = layoutParams(imgAspect, viewW, viewH)
        return MappedRect(
            left = rect.x * p[0] - p[2],
            top = rect.y * p[1] - p[3],
            width = rect.w * p[0],
            height = rect.h * p[1]
        )
    }
}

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
 * Picks the highest camera AE target FPS range (preferring fixed max FPS e.g. [30, 30] over [5, 30],
 * and [60, 60] over [30, 60] when available).
 */
object CameraFpsSelector {
    fun selectMaxFpsPair(ranges: List<Pair<Int, Int>>): Pair<Int, Int>? {
        return ranges
            .asSequence()
            .filter { (lo, hi) -> hi in 15..240 && lo in 1..hi }
            .maxWithOrNull(compareBy<Pair<Int, Int>> { it.second }.thenBy { it.first })
    }

    fun selectMaxFpsRange(ranges: Array<Range<Int>>?): Range<Int>? {
        if (ranges.isNullOrEmpty()) return null
        val chosen = selectMaxFpsPair(ranges.map { it.lower to it.upper }) ?: return null
        return Range(chosen.first, chosen.second)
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
    private val ispFaceProvider: () -> NormalizedRect? = { null },
    private val ispFacesProvider: () -> List<NormalizedRect> = { emptyList() },
    private val poseDetector: MediaPipeFacePoseDetector? = null
) : ImageAnalysis.Analyzer {

    private val torsoBuffer = FloatArray(VitalsConstants.DEFAULT_TORSO_WIDTH * VitalsConstants.DEFAULT_TORSO_HEIGHT)
    private val facePatchBuf = FloatArray(FaceProfileMatcher.PATCH_SIZE * FaceProfileMatcher.PATCH_SIZE * 3)
    private val rgbScratch = DoubleArray(3)
    private val skinXs = FloatArray(48 * 36)
    private val skinYs = FloatArray(48 * 36)
    private val skinGrid = BooleanArray(48 * 36)
    private val skinVisited = BooleanArray(48 * 36)
    private var frameSeq: Int = 0
    private val poseExecutor: ExecutorService? = if (poseDetector != null) {
        Executors.newSingleThreadExecutor { r ->
            Thread(r, "MediaPipePoseWorker").apply { isDaemon = true }
        }
    } else null
    private val poseBusy = AtomicBoolean(false)
    private var posePixels: IntArray? = null
    @Volatile private var latestPoseResults: List<PoseDetectionResult> = emptyList()
    private var lastMultiSkinFaces: List<NormalizedRect> = emptyList()
    private var lastMultiSkinWallMs: Long = 0L
    @Volatile private var closed: Boolean = false
    private var lastPoseSubmitWallMs: Long = 0L
    private var consecutivePoseMisses: Int = 0

    fun close() {
        closed = true
        poseExecutor?.shutdown()
    }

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
            val uprightAspect = if (rot == 90 || rot == 270) {
                h.toFloat() / w.toFloat()
            } else {
                w.toFloat() / h.toFloat()
            }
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
                            torsoLuma = null,
                            uprightAspect = uprightAspect
                        )
                    )
                }

                MeasurementMode.DUAL_WEBCAM_RPPG_RR, MeasurementMode.RESPIRATORY_ONLY -> {
                    val seq = frameSeq++
                    val mirror = mirrorProvider()
                    if (poseDetector != null && !closed && poseExecutor != null) {
                        val nowWallMs = System.currentTimeMillis()
                        if (nowWallMs - lastPoseSubmitWallMs >= 120L && poseBusy.compareAndSet(false, true)) {
                            lastPoseSubmitWallMs = nowWallMs
                            val poseBmp = createUprightPoseBitmapCopy(
                                uprightAspect, w, h, rot, mirror,
                                yBuf, yRowStride, yPixStride,
                                uBuf, uRowStride, uPixStride,
                                vBuf, vRowStride, vPixStride
                            )
                            val tsLong = timestampMs.toLong()
                            try {
                                poseExecutor.execute {
                                    try {
                                        if (closed) return@execute
                                        val poseRes = poseDetector.detectAllFromUprightBitmap(poseBmp, tsLong)
                                        if (poseRes.isNotEmpty()) {
                                            latestPoseResults = poseRes
                                            consecutivePoseMisses = 0
                                        } else if (++consecutivePoseMisses >= 4) {
                                            latestPoseResults = emptyList()
                                        }
                                    } finally {
                                        if (!poseBmp.isRecycled) {
                                            poseBmp.recycle()
                                        }
                                        poseBusy.set(false)
                                    }
                                }
                            } catch (_: Throwable) {
                                if (!poseBmp.isRecycled) {
                                    poseBmp.recycle()
                                }
                                poseBusy.set(false)
                            }
                        }
                    }

                    val nowWallMs = System.currentTimeMillis()
                    val poseList = latestPoseResults
                    val activePose = poseList.maxByOrNull { it.faceBox.w * it.faceBox.h }
                    val ispFaces = ispFacesProvider()
                    val ispFace = ispFaceProvider() ?: ispFaces.maxByOrNull { it.w * it.h }
                    val autoTrackOn = autoTrackProvider()
                    if (autoTrackOn && poseList.size < 2 && ispFaces.size < 2 && (seq % 4 == 0)) {
                        val skinFaces = detectMultiYCbCrSkinFaceBoxes(
                            w, h, rot, mirror,
                            yBuf, yRowStride, yPixStride,
                            uBuf, uRowStride, uPixStride,
                            vBuf, vRowStride, vPixStride
                        )
                        if (skinFaces.size >= 2) {
                            lastMultiSkinFaces = skinFaces
                            lastMultiSkinWallMs = nowWallMs
                        } else if (nowWallMs - lastMultiSkinWallMs > 1500L) {
                            lastMultiSkinFaces = emptyList()
                        }
                    } else if (nowWallMs - lastMultiSkinWallMs > 1500L) {
                        lastMultiSkinFaces = emptyList()
                    }

                    val detectedFace = activePose?.faceBox ?: ispFace ?: if (autoTrackOn && (seq % 4 == 0)) {
                        detectYCbCrSkinFaceBox(
                            w, h, rot, mirror,
                            yBuf, yRowStride, yPixStride,
                            uBuf, uRowStride, uPixStride,
                            vBuf, vRowStride, vPixStride
                        )
                    } else null

                    val faceRoi = faceRoiProvider()
                    val torsoRoi = torsoRoiProvider()
                    val headPose = activePose?.headPose
                    val adaptive = HeadPoseMath.computeAdaptiveBoxes(
                        faceBox = TrackedBox(faceRoi.x, faceRoi.y, faceRoi.w, faceRoi.h),
                        chinX = activePose?.chinNormX,
                        chinY = activePose?.chinNormY,
                        pose = headPose
                    )
                    val rppgFaceBox = NormalizedRect(
                        adaptive.rppgFaceBox.x,
                        adaptive.rppgFaceBox.y,
                        adaptive.rppgFaceBox.w,
                        adaptive.rppgFaceBox.h
                    )

                    val faceRgb = if (mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR) {
                        extractFaceRgb(
                            rppgFaceBox,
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
                            vBuf, vRowStride, vPixStride,
                            rollDeg = (headPose?.rollDeg ?: 0.0).toFloat()
                        )
                    } else null

                    extractTorsoLumaPatch(
                        torsoRoi,
                        w, h, rot, mirror,
                        yBuf, yRowStride, yPixStride,
                        torsoBuffer
                    )

                    val multiSamples = if (autoTrackOn) {
                        val candidateFaces: List<TrackedBox>
                        val candidatePoses: List<HeadPose?>
                        val candidateChinXs: List<Float?>
                        val candidateChinYs: List<Float?>
                        when {
                            poseList.size >= 2 -> {
                                candidateFaces = poseList.map { TrackedBox(it.faceBox.x, it.faceBox.y, it.faceBox.w, it.faceBox.h) }
                                candidatePoses = poseList.map { it.headPose }
                                candidateChinXs = poseList.map { it.chinNormX }
                                candidateChinYs = poseList.map { it.chinNormY }
                            }
                            ispFaces.size >= 2 -> {
                                candidateFaces = ispFaces.map { TrackedBox(it.x, it.y, it.w, it.h) }
                                candidatePoses = emptyList()
                                candidateChinXs = emptyList()
                                candidateChinYs = emptyList()
                            }
                            lastMultiSkinFaces.size >= 2 -> {
                                candidateFaces = lastMultiSkinFaces.map { TrackedBox(it.x, it.y, it.w, it.h) }
                                candidatePoses = emptyList()
                                candidateChinXs = emptyList()
                                candidateChinYs = emptyList()
                            }
                            else -> {
                                candidateFaces = emptyList()
                                candidatePoses = emptyList()
                                candidateChinXs = emptyList()
                                candidateChinYs = emptyList()
                            }
                        }

                        if (candidateFaces.size >= 2) {
                            val geoms = MultiPersonGeometryHelper.computeNonOverlappingBoxes(
                                faces = candidateFaces,
                                poses = candidatePoses,
                                chinXs = candidateChinXs,
                                chinYs = candidateChinYs,
                                maxPeople = 4
                            )
                            val extractPatchesNow = (seq == 2 || (seq % 20 == 5))
                            geoms.mapIndexed { idx, geom ->
                                val fNorm = NormalizedRect(geom.faceBox.x, geom.faceBox.y, geom.faceBox.w, geom.faceBox.h)
                                val tNorm = NormalizedRect(geom.torsoBox.x, geom.torsoBox.y, geom.torsoBox.w, geom.torsoBox.h)
                                val rNorm = NormalizedRect(geom.rppgFaceBox.x, geom.rppgFaceBox.y, geom.rppgFaceBox.w, geom.rppgFaceBox.h)
                                val pPose = candidatePoses.getOrNull(idx)
                                val pFaceRgb = if (mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR) {
                                    extractFaceRgb(
                                        rNorm,
                                        w, h, rot, mirror,
                                        yBuf, yRowStride, yPixStride,
                                        uBuf, uRowStride, uPixStride,
                                        vBuf, vRowStride, vPixStride
                                    )
                                } else null
                                val pTorsoBuf = FloatArray(VitalsConstants.DEFAULT_TORSO_WIDTH * VitalsConstants.DEFAULT_TORSO_HEIGHT)
                                extractTorsoLumaPatch(
                                    tNorm,
                                    w, h, rot, mirror,
                                    yBuf, yRowStride, yPixStride,
                                    pTorsoBuf
                                )
                                val pPatch = if (extractPatchesNow) {
                                    extractFacePatchRgb32(
                                        fNorm,
                                        w, h, rot, mirror,
                                        yBuf, yRowStride, yPixStride,
                                        uBuf, uRowStride, uPixStride,
                                        vBuf, vRowStride, vPixStride,
                                        rollDeg = (pPose?.rollDeg ?: 0.0).toFloat()
                                    )
                                } else null
                                DetectedPersonSample(
                                    faceBox = fNorm,
                                    torsoBox = tNorm,
                                    rppgFaceBox = rNorm,
                                    faceRgb = pFaceRgb,
                                    torsoLuma = pTorsoBuf,
                                    facePatchRgb32 = pPatch,
                                    headPose = pPose
                                )
                            }
                        } else emptyList()
                    } else emptyList()

                    onAnalyzed(
                        AnalyzedFramePayload(
                            timestampMs = timestampMs,
                            mode = mode,
                            fingerRois = null,
                            faceRgb = faceRgb,
                            torsoLuma = torsoBuffer.copyOf(),
                            usedTorsoRoi = torsoRoi,
                            detectedFaceBox = detectedFace,
                            facePatchRgb32 = facePatch,
                            uprightAspect = uprightAspect,
                            headPose = headPose,
                            chinNormX = activePose?.chinNormX,
                            chinNormY = activePose?.chinNormY,
                            rppgFaceBox = rppgFaceBox,
                            multiPeople = multiSamples
                        )
                    )
                }

                MeasurementMode.THERMAL_ONLY, MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR -> Unit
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

    private fun detectMultiYCbCrSkinFaceBoxes(
        w: Int,
        h: Int,
        rot: Int,
        mirror: Boolean,
        yBuf: ByteBuffer, yRowStride: Int, yPixStride: Int,
        uBuf: ByteBuffer, uRowStride: Int, uPixStride: Int,
        vBuf: ByteBuffer, vRowStride: Int, vPixStride: Int,
        maxPeople: Int = 4
    ): List<NormalizedRect> {
        val sw = 48
        val sh = 36
        val maxGy = (sh * 0.68f).toInt()
        Arrays.fill(skinGrid, false)
        Arrays.fill(skinVisited, false)

        for (gy in 1 until maxGy) {
            val vNorm = (gy + 0.5f) / sh
            val rowOff = gy * sw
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
                    skinGrid[rowOff + gx] = true
                }
            }
        }

        val queue = ArrayDeque<Int>(64)
        val components = ArrayList<Pair<Int, NormalizedRect>>(4)
        for (gy in 1 until maxGy) {
            for (gx in 2 until sw - 2) {
                val startIdx = gy * sw + gx
                if (!skinGrid[startIdx] || skinVisited[startIdx]) continue
                skinVisited[startIdx] = true
                queue.clear()
                queue.addLast(startIdx)
                var count = 0
                var minGx = gx
                var maxGx = gx
                var minGy = gy
                var maxGyComp = gy
                while (queue.isNotEmpty()) {
                    val cur = queue.removeFirst()
                    val cy = cur / sw
                    val cx = cur % sw
                    count++
                    if (cx < minGx) minGx = cx
                    if (cx > maxGx) maxGx = cx
                    if (cy < minGy) minGy = cy
                    if (cy > maxGyComp) maxGyComp = cy
                    for (dy in -1..1) {
                        val ny = cy + dy
                        if (ny < 1 || ny >= maxGy) continue
                        for (dx in -1..1) {
                            val nx = cx + dx
                            if (nx < 2 || nx >= sw - 2) continue
                            val nIdx = ny * sw + nx
                            if (skinGrid[nIdx] && !skinVisited[nIdx]) {
                                skinVisited[nIdx] = true
                                queue.addLast(nIdx)
                            }
                        }
                    }
                }
                if (count >= 14) {
                    val x0 = minGx.toFloat() / sw
                    val y0 = minGy.toFloat() / sh
                    val fw = ((maxGx - minGx + 1).toFloat() / sw).coerceIn(0.14f, 0.44f)
                    val fh = ((maxGyComp - minGy + 1).toFloat() / sh).coerceIn(0.14f, 0.42f)
                    components.add(
                        count to NormalizedRect(
                            x = x0.coerceIn(0.02f, 0.98f - fw),
                            y = y0.coerceIn(0.02f, 0.64f - fh),
                            w = fw,
                            h = fh
                        )
                    )
                }
            }
        }
        return components
            .sortedByDescending { it.first }
            .take(maxPeople)
            .map { it.second }
            .sortedBy { it.x + it.w * 0.5f }
    }

    private fun createUprightPoseBitmapCopy(
        uprightAspect: Float,
        w: Int,
        h: Int,
        rot: Int,
        mirror: Boolean,
        yBuf: ByteBuffer, yRowStride: Int, yPixStride: Int,
        uBuf: ByteBuffer, uRowStride: Int, uPixStride: Int,
        vBuf: ByteBuffer, vRowStride: Int, vPixStride: Int
    ): Bitmap {
        val bw = if (uprightAspect >= 1f) 160 else (160f * uprightAspect).roundToInt().coerceIn(96, 160)
        val bh = if (uprightAspect >= 1f) (160f / uprightAspect).roundToInt().coerceIn(96, 160) else 160
        var pxBuf = posePixels
        if (pxBuf == null || pxBuf.size != bw * bh) {
            pxBuf = IntArray(bw * bh)
            posePixels = pxBuf
        }
        for (py in 0 until bh) {
            val vNorm = (py + 0.5f) / bh
            val rowOff = py * bw
            for (px in 0 until bw) {
                val uNorm = (px + 0.5f) / bw
                val (rx, ry) = UprightFrameMapper.uprightToRawNorm(uNorm, vNorm, rot, mirrorHorizontal = mirror)
                val sx = min(w - 1, max(0, (rx * (w - 1)).toInt()))
                val sy = min(h - 1, max(0, (ry * (h - 1)).toInt()))
                val yVal = yBuf.get(sy * yRowStride + sx * yPixStride).toInt() and 0xFF
                val uvx = sx shr 1
                val uvy = sy shr 1
                val uVal = uBuf.get(uvy * uRowStride + uvx * uPixStride).toInt() and 0xFF
                val vVal = vBuf.get(uvy * vRowStride + uvx * vPixStride).toInt() and 0xFF
                UprightFrameMapper.yuvToRgb(yVal, uVal, vVal, rgbScratch)
                val r = rgbScratch[0].toInt().coerceIn(0, 255)
                val g = rgbScratch[1].toInt().coerceIn(0, 255)
                val b = rgbScratch[2].toInt().coerceIn(0, 255)
                pxBuf[rowOff + px] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(pxBuf, bw, bh, Bitmap.Config.ARGB_8888)
    }

    private fun extractFacePatchRgb32(
        roi: NormalizedRect,
        w: Int,
        h: Int,
        rot: Int,
        mirror: Boolean,
        yBuf: ByteBuffer, yRowStride: Int, yPixStride: Int,
        uBuf: ByteBuffer, uRowStride: Int, uPixStride: Int,
        vBuf: ByteBuffer, vRowStride: Int, vPixStride: Int,
        rollDeg: Float = 0f
    ): FloatArray {
        val sz = FaceProfileMatcher.PATCH_SIZE
        val cx = roi.x + roi.w * 0.5f
        val cy = roi.y + roi.h * 0.5f
        val rollRad = rollDeg.toDouble() * (PI / 180.0)
        val c = cos(rollRad).toFloat()
        val s = sin(rollRad).toFloat()
        var idx = 0
        for (py in 0 until sz) {
            val dy = roi.h * ((py + 0.5f) / sz - 0.5f)
            for (px in 0 until sz) {
                val dx = roi.w * ((px + 0.5f) / sz - 0.5f)
                val uNorm = (cx + dx * c - dy * s).coerceIn(0f, 1f)
                val vNorm = (cy + dx * s + dy * c).coerceIn(0f, 1f)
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
