package com.example.cameravitals

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cameravitals.camera.AnalyzedFramePayload
import com.example.cameravitals.camera.NormalizedRect
import com.example.cameravitals.core.DualVitalsSnapshot
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.VitalsSessionCoordinator
import com.example.cameravitals.thermal.ThermalCameraManager
import com.example.cameravitals.thermal.ThermalFrameData
import com.example.cameravitals.thermal.ThermalFrameRecorder
import com.example.cameravitals.thermal.ThermalRecordingStats
import com.example.cameravitals.thermal.ThermalTempSampler
import com.example.cameravitals.thermal.ThermalUiSnapshot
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
    val thermalRrBrMin: Double?,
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
    val thermalRoi: NormalizedRect = NormalizedRect(0.36f, 0.34f, 0.28f, 0.24f),
    val thermalRotDeg: Int = 90,
    val thermalMirrorH: Boolean = false,
    val thermalSnapshot: ThermalUiSnapshot = ThermalUiSnapshot(),
    val thermalRecording: ThermalRecordingStats = ThermalRecordingStats(),
    val snapshot: DualVitalsSnapshot? = null,
    val computeMs: Double = 0.0,
    val statusText: String = "Select Front/Back camera or connect USB thermal camera, then tap Start.",
    val history: List<SavedReading> = emptyList(),
    val lastExportMessage: String? = null,
    val benchmarkResult: BenchmarkSummary? = null
)

class VitalsViewModel(application: Application) : AndroidViewModel(application) {
    private val coordinator = VitalsSessionCoordinator()
    private val tracePoints = ArrayList<TracePoint>(1200)
    private var savedThisRun = false
    private var initializedDefaultMode = false

    private val thermalRecorder = ThermalFrameRecorder(application)
    val thermalManager = ThermalCameraManager(application, ::onThermalFrameArrived)

    private val _uiState = MutableStateFlow(VitalsUiState())
    val uiState: StateFlow<VitalsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            thermalManager.uiState.collect { tSnap ->
                _uiState.update {
                    it.copy(
                        thermalSnapshot = tSnap,
                        thermalRecording = thermalRecorder.getStats()
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        thermalRecorder.shutdown()
        thermalManager.close()
    }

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
            val nextFront = when (mode) {
                MeasurementMode.FINGER_PPG -> false
                MeasurementMode.DUAL_WEBCAM_RPPG_RR -> true
                MeasurementMode.RESPIRATORY_ONLY, MeasurementMode.THERMAL_ONLY -> it.useFrontCamera
            }
            it.copy(
                mode = mode,
                isMeasuring = false,
                useFrontCamera = nextFront,
                torchEnabled = false,
                snapshot = null,
                statusText = defaultPromptForMode(mode)
            )
        }
        if (mode == MeasurementMode.THERMAL_ONLY && !_uiState.value.thermalSnapshot.isStreaming) {
            thermalManager.startStreaming()
        }
    }

    fun setCameraFacing(useFront: Boolean) {
        _uiState.update {
            if (it.mode == MeasurementMode.FINGER_PPG && useFront) return@update it
            it.copy(
                useFrontCamera = useFront,
                torchEnabled = if (useFront) false else it.torchEnabled
            )
        }
    }

    fun toggleCameraLens() = setCameraFacing(!_uiState.value.useFrontCamera)

    fun toggleTorch() {
        _uiState.update {
            if (it.useFrontCamera || !it.hasBackFlash) it else it.copy(torchEnabled = !it.torchEnabled)
        }
    }

    fun setContinuous(enabled: Boolean) {
        _uiState.update { it.copy(continuous = enabled) }
    }

    fun connectOrDisconnectThermal() {
        if (_uiState.value.thermalSnapshot.isStreaming) {
            if (thermalRecorder.isRecording()) {
                val dir = thermalRecorder.stopSession()
                _uiState.update {
                    it.copy(
                        thermalRecording = thermalRecorder.getStats(),
                        lastExportMessage = dir?.let { d -> "Thermal raw saved: ${d.name}" }
                    )
                }
            }
            thermalManager.stopStreaming()
        } else {
            thermalManager.scanAndConnect()
        }
    }

    fun rotateThermal90() {
        val next = (_uiState.value.thermalRotDeg + 90) % 360
        thermalManager.rotationDeg = next
        _uiState.update { it.copy(thermalRotDeg = next) }
    }

    fun toggleThermalMirror() {
        val next = !_uiState.value.thermalMirrorH
        thermalManager.mirrorHorizontal = next
        _uiState.update { it.copy(thermalMirrorH = next) }
    }

    fun toggleThermalRecording() {
        if (thermalRecorder.isRecording()) {
            val dir = thermalRecorder.stopSession()
            _uiState.update {
                it.copy(
                    thermalRecording = thermalRecorder.getStats(),
                    lastExportMessage = dir?.let { d -> "Thermal raw saved: ${d.name}/" }
                )
            }
        } else {
            if (!_uiState.value.thermalSnapshot.isStreaming) {
                thermalManager.startStreaming()
            }
            val dir = thermalRecorder.startSession(targetFps = 25)
            _uiState.update {
                it.copy(
                    thermalRecording = thermalRecorder.getStats(),
                    lastExportMessage = "Recording raw 16-bit thermal -> ${dir.name}/"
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

    fun updateThermalRoiCenter(dxNorm: Float, dyNorm: Float) {
        _uiState.update { st ->
            val r = st.thermalRoi
            val nx = (r.x + dxNorm).coerceIn(0.02f, 0.98f - r.w)
            val ny = (r.y + dyNorm).coerceIn(0.02f, 0.98f - r.h)
            st.copy(thermalRoi = r.copy(x = nx, y = ny))
        }
    }

    fun startOrStopMeasurement() {
        val currentlyRunning = _uiState.value.isMeasuring
        if (currentlyRunning) {
            val savedDir = if (thermalRecorder.isRecording()) thermalRecorder.stopSession() else null
            _uiState.update {
                it.copy(
                    isMeasuring = false,
                    torchEnabled = false,
                    thermalRecording = thermalRecorder.getStats(),
                    lastExportMessage = savedDir?.let { d -> "Thermal raw saved: ${d.name}/" } ?: it.lastExportMessage,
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

    fun onFrameAnalyzed(payload: AnalyzedFramePayload) {
        val state = _uiState.value
        if (!state.isMeasuring || payload.mode != state.mode) return
        if (state.mode == MeasurementMode.THERMAL_ONLY) return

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
            MeasurementMode.THERMAL_ONLY -> Unit
        }

        val computeMs = (System.nanoTime() - t0) / 1_000_000.0
        publishSnapshot(computeMs)
    }

    private fun onThermalFrameArrived(frame: ThermalFrameData) {
        val state = _uiState.value
        val sample = ThermalTempSampler.sampleRoiAndReference(
            tempGridC = frame.tempGridC,
            srcW = frame.width,
            srcH = frame.height,
            rotationDeg = state.thermalRotDeg,
            mirrorH = state.thermalMirrorH,
            roi = state.thermalRoi
        )

        var thermalComputeMs = state.computeMs
        if (state.isMeasuring) {
            val t0 = System.nanoTime()
            coordinator.pushThermalSample(
                timestampMs = frame.timestampMs.toDouble(),
                roiMeanTempC = sample.roiMeanTempC,
                refMeanTempC = sample.refMeanTempC,
                minTempC = frame.minTempC.toDouble(),
                maxTempC = frame.maxTempC.toDouble()
            )
            thermalComputeMs = (System.nanoTime() - t0) / 1_000_000.0
            if (state.mode == MeasurementMode.THERMAL_ONLY) {
                publishSnapshot(thermalComputeMs)
            }
        }

        if (thermalRecorder.isRecording()) {
            val snap = _uiState.value.snapshot
            thermalRecorder.enqueueFrame(
                frame = frame,
                roiMeanC = sample.roiMeanTempC,
                refMeanC = sample.refMeanTempC,
                roi = state.thermalRoi,
                hrBpm = snap?.heartRate?.bpm?.takeIf { it > 0.0 },
                rgbRrBrMin = snap?.respRate?.breathsPerMin?.takeIf { it > 0.0 },
                thermalRrBrMin = snap?.thermalRespRate?.breathsPerMin?.takeIf { it > 0.0 },
                cameraFacing = if (state.useFrontCamera) "front" else "back",
                thermalRotDeg = state.thermalRotDeg
            )
            _uiState.update { it.copy(thermalRecording = thermalRecorder.getStats()) }
        }
    }

    private fun publishSnapshot(computeMs: Double) {
        val state = _uiState.value
        val snap = coordinator.snapshot(forceRecompute = false)

        tracePoints.add(
            TracePoint(
                elapsedMs = (snap.elapsedSec * 1000.0).toLong(),
                hrBpm = snap.heartRate?.bpm?.takeIf { it > 0.0 },
                hrSqi = snap.heartRate?.confidenceSqi,
                rrBrMin = snap.respRate?.breathsPerMin?.takeIf { it > 0.0 },
                rrSqi = snap.respRate?.confidenceSqi,
                thermalRrBrMin = snap.thermalRespRate?.breathsPerMin?.takeIf { it > 0.0 },
                thermalSqi = snap.thermalRespRate?.confidenceSqi
            )
        )

        var nextMeasuring = state.isMeasuring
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
                thermalRrBrMin = snap.thermalRespRate?.breathsPerMin?.takeIf { it > 0.0 },
                hrSqi = snap.heartRate?.confidenceSqi ?: 0.0,
                rrSqi = snap.respRate?.confidenceSqi ?: (snap.thermalRespRate?.confidenceSqi ?: 0.0)
            )
            nextHistory = listOf(reading) + state.history.take(9)
            if (!state.continuous) {
                nextMeasuring = false
                nextTorch = false
                nextStatus = "30-second capture complete."
                if (thermalRecorder.isRecording()) {
                    thermalRecorder.stopSession()
                }
            }
        }

        _uiState.update {
            it.copy(
                snapshot = snap,
                computeMs = computeMs,
                isMeasuring = nextMeasuring,
                torchEnabled = nextTorch,
                history = nextHistory,
                thermalRecording = thermalRecorder.getStats(),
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
                        "RR ${"%.2f".format(summary.rrFrameMs)}ms, " +
                        "Thermal ${"%.2f".format(summary.thermalFrameMs)}ms"
                )
            }
        }
    }

    private fun defaultPromptForMode(mode: MeasurementMode): String = when (mode) {
        MeasurementMode.FINGER_PPG -> "Cover rear camera + flash gently with fingertip, then tap Start."
        MeasurementMode.DUAL_WEBCAM_RPPG_RR -> "Align face & torso (Front/Back cam); plug USB thermal to fuse nasal RR."
        MeasurementMode.RESPIRATORY_ONLY -> "Choose Front or Back camera for chest RR; optionally connect USB thermal."
        MeasurementMode.THERMAL_ONLY -> "Connect USB-C thermal camera and drag Amber ROI over nostrils/mouth."
    }

    private fun activePromptForMode(mode: MeasurementMode): String = when (mode) {
        MeasurementMode.FINGER_PPG -> "Measuring fingertip PPG... keep finger steady without pressing hard."
        MeasurementMode.DUAL_WEBCAM_RPPG_RR -> "Measuring facial rPPG & chest motion (+ thermal if connected)..."
        MeasurementMode.RESPIRATORY_ONLY -> "Measuring chest breathing motion (+ thermal airflow if connected)..."
        MeasurementMode.THERMAL_ONLY -> "Measuring thermal nostril airflow oscillation..."
    }
}
