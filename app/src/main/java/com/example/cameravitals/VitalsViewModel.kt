package com.example.cameravitals

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cameravitals.camera.AnalyzedFramePayload
import com.example.cameravitals.camera.NormalizedRect
import com.example.cameravitals.core.DualVitalsSnapshot
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.VitalsConstants
import com.example.cameravitals.core.VitalsSessionCoordinator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SavedReading(
    val id: Long,
    val mode: MeasurementMode,
    val hrBpm: Double?,
    val rrBrMin: Double?,
    val hrSqi: Double,
    val rrSqi: Double
)

data class VitalsUiState(
    val mode: MeasurementMode = MeasurementMode.DUAL_WEBCAM_RPPG_RR,
    val isMeasuring: Boolean = false,
    val continuous: Boolean = false,
    val useFrontCamera: Boolean = true,
    val hasBackFlash: Boolean = true,
    val torchEnabled: Boolean = false,
    val faceRoi: NormalizedRect = NormalizedRect(0.35f, 0.14f, 0.30f, 0.24f),
    val torsoRoi: NormalizedRect = NormalizedRect(0.14f, 0.44f, 0.72f, 0.48f),
    val snapshot: DualVitalsSnapshot? = null,
    val computeMs: Double = 0.0,
    val statusText: String = "Align face and chest (or place fingertip over rear camera for PPG).",
    val history: List<SavedReading> = emptyList(),
    val lastExportMessage: String? = null,
    val benchmarkResult: BenchmarkSummary? = null
)

class VitalsViewModel(application: Application) : AndroidViewModel(application) {
    private val coordinator = VitalsSessionCoordinator()
    private val tracePoints = ArrayList<TracePoint>(1000)
    private var savedThisRun = false
    private var initializedDefaultMode = false

    private val _uiState = MutableStateFlow(VitalsUiState())
    val uiState: StateFlow<VitalsUiState> = _uiState.asStateFlow()

    fun applyInitialConfiguration(
        isTabletLayout: Boolean,
        hasBackFlash: Boolean,
        explicitModeId: String?
    ) {
        if (initializedDefaultMode && explicitModeId == null) return
        initializedDefaultMode = true

        val initialMode = when {
            explicitModeId != null -> MeasurementMode.fromId(explicitModeId)
            isTabletLayout || !hasBackFlash -> MeasurementMode.DUAL_WEBCAM_RPPG_RR
            else -> MeasurementMode.FINGER_PPG
        }
        coordinator.setMode(initialMode)
        _uiState.update {
            it.copy(
                mode = initialMode,
                hasBackFlash = hasBackFlash,
                useFrontCamera = initialMode != MeasurementMode.FINGER_PPG,
                torchEnabled = initialMode == MeasurementMode.FINGER_PPG && hasBackFlash,
                statusText = defaultPromptForMode(initialMode)
            )
        }
    }

    fun selectMode(mode: MeasurementMode) {
        coordinator.setMode(mode)
        tracePoints.clear()
        savedThisRun = false
        _uiState.update {
            it.copy(
                mode = mode,
                isMeasuring = false,
                useFrontCamera = mode != MeasurementMode.FINGER_PPG,
                torchEnabled = false,
                snapshot = null,
                statusText = defaultPromptForMode(mode)
            )
        }
    }

    fun toggleCameraLens() {
        _uiState.update {
            val nextFront = !it.useFrontCamera
            it.copy(useFrontCamera = nextFront, torchEnabled = if (nextFront) false else it.torchEnabled)
        }
    }

    fun toggleTorch() {
        _uiState.update {
            if (it.useFrontCamera || !it.hasBackFlash) it else it.copy(torchEnabled = !it.torchEnabled)
        }
    }

    fun setContinuous(enabled: Boolean) {
        _uiState.update { it.copy(continuous = enabled) }
    }

    fun startOrStopMeasurement() {
        val currentlyRunning = _uiState.value.isMeasuring
        if (currentlyRunning) {
            _uiState.update {
                it.copy(
                    isMeasuring = false,
                    torchEnabled = false,
                    statusText = "Measurement paused."
                )
            }
        } else {
            coordinator.reset()
            tracePoints.clear()
            savedThisRun = false
            _uiState.update {
                val useTorch = it.mode == MeasurementMode.FINGER_PPG && !it.useFrontCamera && it.hasBackFlash
                it.copy(
                    isMeasuring = true,
                    torchEnabled = useTorch,
                    snapshot = null,
                    lastExportMessage = null,
                    statusText = activePromptForMode(it.mode)
                )
            }
        }
    }

    fun updateTorsoRoiCenter(dxNorm: Float, dyNorm: Float) {
        _uiState.update { st ->
            val r = st.torsoRoi
            val nx = (r.x + dxNorm).coerceIn(0.02f, 0.98f - r.w)
            val ny = (r.y + dyNorm).coerceIn(0.02f, 0.98f - r.h)
            st.copy(torsoRoi = r.copy(x = nx, y = ny))
        }
    }

    fun updateFaceRoiCenter(dxNorm: Float, dyNorm: Float) {
        _uiState.update { st ->
            val r = st.faceRoi
            val nx = (r.x + dxNorm).coerceIn(0.02f, 0.98f - r.w)
            val ny = (r.y + dyNorm).coerceIn(0.02f, 0.98f - r.h)
            st.copy(faceRoi = r.copy(x = nx, y = ny))
        }
    }

    fun onFrameAnalyzed(payload: AnalyzedFramePayload) {
        val state = _uiState.value
        if (!state.isMeasuring || payload.mode != state.mode) return

        val t0 = System.nanoTime()
        when (payload.mode) {
            MeasurementMode.FINGER_PPG -> {
                val rois = payload.fingerRois ?: return
                coordinator.pushFingerPpgRois(
                    timestampMs = payload.timestampMs,
                    fullRgb = rois[0],
                    leftRgb = rois[1],
                    rightRgb = rois[2],
                    topRgb = rois[3],
                    bottomRgb = rois[4]
                )
            }
            MeasurementMode.DUAL_WEBCAM_RPPG_RR -> {
                payload.faceRgb?.let {
                    coordinator.pushFaceRgb(payload.timestampMs, it[0], it[1], it[2])
                }
                payload.torsoLuma?.let {
                    coordinator.pushTorsoLumaFloats(payload.timestampMs, it)
                }
            }
            MeasurementMode.RESPIRATORY_ONLY -> {
                payload.torsoLuma?.let {
                    coordinator.pushTorsoLumaFloats(payload.timestampMs, it)
                }
            }
        }

        val snap = coordinator.snapshot(forceRecompute = false)
        val computeMs = (System.nanoTime() - t0) / 1_000_000.0

        tracePoints.add(
            TracePoint(
                elapsedMs = (snap.elapsedSec * 1000.0).toLong(),
                hrBpm = snap.heartRate?.bpm?.takeIf { it > 0.0 },
                hrSqi = snap.heartRate?.confidenceSqi,
                rrBrMin = snap.respRate?.breathsPerMin?.takeIf { it > 0.0 },
                rrSqi = snap.respRate?.confidenceSqi
            )
        )

        var nextMeasuring = true
        var nextTorch = state.torchEnabled
        var nextHistory = state.history
        var nextStatus = activePromptForMode(state.mode)

        if (snap.progress >= 1.0 && !savedThisRun) {
            savedThisRun = true
            val reading = SavedReading(
                id = System.currentTimeMillis(),
                mode = snap.mode,
                hrBpm = snap.heartRate?.bpm?.takeIf { it > 0.0 },
                rrBrMin = snap.respRate?.breathsPerMin?.takeIf { it > 0.0 },
                hrSqi = snap.heartRate?.confidenceSqi ?: 0.0,
                rrSqi = snap.respRate?.confidenceSqi ?: 0.0
            )
            nextHistory = listOf(reading) + state.history.take(9)
            if (!state.continuous) {
                nextMeasuring = false
                nextTorch = false
                nextStatus = "30-second capture complete."
            }
        }

        _uiState.update {
            it.copy(
                snapshot = snap,
                computeMs = computeMs,
                isMeasuring = nextMeasuring,
                torchEnabled = nextTorch,
                history = nextHistory,
                statusText = nextStatus
            )
        }
    }

    fun exportCsv() {
        val snap = _uiState.value.snapshot ?: return
        val file = SessionCsvExporter.export(getApplication(), snap, tracePoints.toList())
        _uiState.update { it.copy(lastExportMessage = "Saved: ${file.name}") }
    }

    fun runBenchmark() {
        viewModelScope.launch(Dispatchers.Default) {
            val summary = OnDeviceBenchmark.runAndSave(getApplication())
            _uiState.update {
                it.copy(
                    benchmarkResult = summary,
                    statusText = "Benchmark ${if (summary.passed) "PASSED" else "FAILED"}: " +
                        "PPG ${"%.2f".format(summary.ppgFrameMs)}ms, " +
                        "rPPG ${"%.2f".format(summary.rppgFrameMs)}ms, " +
                        "RR ${"%.2f".format(summary.rrFrameMs)}ms/frame"
                )
            }
        }
    }

    private fun defaultPromptForMode(mode: MeasurementMode): String = when (mode) {
        MeasurementMode.FINGER_PPG -> "Cover rear camera + flash gently with fingertip, then tap Start."
        MeasurementMode.DUAL_WEBCAM_RPPG_RR -> "Position face in Cyan box & upper torso in Green box, then tap Start."
        MeasurementMode.RESPIRATORY_ONLY -> "Keep upper torso centered in the Green 5-ROI box and breathe naturally."
    }

    private fun activePromptForMode(mode: MeasurementMode): String = when (mode) {
        MeasurementMode.FINGER_PPG -> "Measuring fingertip PPG... keep finger steady without pressing hard."
        MeasurementMode.DUAL_WEBCAM_RPPG_RR -> "Measuring facial rPPG & chest motion... sit comfortably."
        MeasurementMode.RESPIRATORY_ONLY -> "Measuring upper-torso breathing motion..."
    }
}
