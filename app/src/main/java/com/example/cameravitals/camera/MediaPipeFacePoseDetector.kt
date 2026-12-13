package com.example.cameravitals.camera

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.cameravitals.core.HeadPose
import com.example.cameravitals.core.HeadPoseMath
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker

data class PoseDetectionResult(
    val faceBox: NormalizedRect,
    val headPose: HeadPose,
    val chinNormX: Float,
    val chinNormY: Float,
    val noseNormX: Float,
    val noseNormY: Float
)

/**
 * Wraps MediaPipe FaceLandmarker (`VIDEO` mode) to extract 478 normalized face landmarks
 * and 3D `facialTransformationMatrixes` for yaw/pitch/roll estimation and chin/nose anchoring.
 */
class MediaPipeFacePoseDetector(
    private val context: Context
) : AutoCloseable {

    companion object {
        private const val TAG = "MediaPipeFacePoseDetector"
        private const val MODEL_ASSET_PATH = "face_landmarker.task"
        private const val LANDMARK_NOSE_TIP = 1
        private const val LANDMARK_CHIN = 152
        private const val LANDMARK_LEFT_EYE_OUTER = 33
        private const val LANDMARK_LEFT_EYE_INNER = 133
        private const val LANDMARK_RIGHT_EYE_OUTER = 263
        private const val LANDMARK_RIGHT_EYE_INNER = 362
    }

    private val lock = Any()
    private var landmarker: FaceLandmarker? = null
    private var initAttempted = false
    private var closed = false
    private var lastTimestampMs = 0L

    fun detectFromUprightBitmap(bitmap: Bitmap, timestampMs: Long): PoseDetectionResult? =
        detectAllFromUprightBitmap(bitmap, timestampMs).firstOrNull()

    fun detectAllFromUprightBitmap(bitmap: Bitmap, timestampMs: Long): List<PoseDetectionResult> {
        synchronized(lock) {
            if (closed) return emptyList()
            val lm = ensureLandmarkerLocked() ?: return emptyList()
            val safeTs = maxOf(lastTimestampMs + 1L, timestampMs)
            lastTimestampMs = safeTs

            return try {
                val mpImage = BitmapImageBuilder(bitmap).build()
                val res = try {
                    lm.detectForVideo(mpImage, safeTs)
                } finally {
                    try {
                        mpImage.close()
                    } catch (_: Exception) {
                    }
                }
                val allLandmarks = res.faceLandmarks()
                if (allLandmarks.isEmpty()) return emptyList()
                val matrixOpt = res.facialTransformationMatrixes()
                val matrices = if (matrixOpt.isPresent) matrixOpt.get() else emptyList()

                val results = ArrayList<PoseDetectionResult>(allLandmarks.size)
                for (faceIdx in allLandmarks.indices) {
                    val landmarks = allLandmarks[faceIdx]
                    if (landmarks.size <= LANDMARK_RIGHT_EYE_INNER) continue

                    var minX = 1f
                    var minY = 1f
                    var maxX = 0f
                    var maxY = 0f
                    for (i in landmarks.indices) {
                        val p = landmarks[i]
                        val px = p.x()
                        val py = p.y()
                        if (px < minX) minX = px
                        if (py < minY) minY = py
                        if (px > maxX) maxX = px
                        if (py > maxY) maxY = py
                    }

                    val fw = (maxX - minX).coerceIn(0.14f, 0.56f)
                    val fh = (maxY - minY).coerceIn(0.14f, 0.54f)
                    val fx = minX.coerceIn(0.02f, 0.98f - fw)
                    val fy = minY.coerceIn(0.02f, 0.72f - fh)
                    val faceBox = NormalizedRect(fx, fy, fw, fh)

                    val chin = landmarks[LANDMARK_CHIN]
                    val nose = landmarks[LANDMARK_NOSE_TIP]
                    val leftEyeX = (landmarks[LANDMARK_LEFT_EYE_OUTER].x() + landmarks[LANDMARK_LEFT_EYE_INNER].x()) * 0.5f
                    val leftEyeY = (landmarks[LANDMARK_LEFT_EYE_OUTER].y() + landmarks[LANDMARK_LEFT_EYE_INNER].y()) * 0.5f
                    val rightEyeX = (landmarks[LANDMARK_RIGHT_EYE_OUTER].x() + landmarks[LANDMARK_RIGHT_EYE_INNER].x()) * 0.5f
                    val rightEyeY = (landmarks[LANDMARK_RIGHT_EYE_OUTER].y() + landmarks[LANDMARK_RIGHT_EYE_INNER].y()) * 0.5f

                    val chinX = chin.x().coerceIn(0f, 1f)
                    val chinY = chin.y().coerceIn(0f, 1f)
                    val noseX = nose.x().coerceIn(0f, 1f)
                    val noseY = nose.y().coerceIn(0f, 1f)

                    val matrix = matrices.getOrNull(faceIdx)
                    val pose = if (matrix != null && matrix.size >= 16) {
                        HeadPoseMath.fromMatrix4x4(
                            m = matrix,
                            mirrorHorizontal = false,
                            source = "mediapipe"
                        )
                    } else {
                        HeadPoseMath.fromUprightLandmarks(
                            leftEyeX = leftEyeX,
                            leftEyeY = leftEyeY,
                            rightEyeX = rightEyeX,
                            rightEyeY = rightEyeY,
                            noseX = noseX,
                            noseY = noseY,
                            chinX = chinX,
                            chinY = chinY,
                            source = "mediapipe_landmarks"
                        )
                    }

                    results.add(
                        PoseDetectionResult(
                            faceBox = faceBox,
                            headPose = pose,
                            chinNormX = chinX,
                            chinNormY = chinY,
                            noseNormX = noseX,
                            noseNormY = noseY
                        )
                    )
                }
                results.sortedBy { it.faceBox.x + it.faceBox.w * 0.5f }
            } catch (t: Throwable) {
                Log.w(TAG, "FaceLandmarker inference warning: ${t.message}")
                emptyList()
            }
        }
    }

    private fun ensureLandmarkerLocked(): FaceLandmarker? {
        if (initAttempted) return landmarker
        initAttempted = true
        return try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MODEL_ASSET_PATH)
                .setDelegate(Delegate.CPU)
                .build()
            val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.VIDEO)
                .setNumFaces(4)
                .setMinFaceDetectionConfidence(0.45f)
                .setMinFacePresenceConfidence(0.45f)
                .setMinTrackingConfidence(0.45f)
                .setOutputFaceBlendshapes(false)
                .setOutputFacialTransformationMatrixes(true)
                .build()
            FaceLandmarker.createFromOptions(context, options).also {
                landmarker = it
                Log.i(TAG, "MediaPipe FaceLandmarker initialized successfully (CPU delegate)")
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize MediaPipe FaceLandmarker: ${t.message}", t)
            null
        }
    }

    override fun close() {
        synchronized(lock) {
            closed = true
            try {
                landmarker?.close()
            } catch (_: Throwable) {
            }
            landmarker = null
        }
    }
}
