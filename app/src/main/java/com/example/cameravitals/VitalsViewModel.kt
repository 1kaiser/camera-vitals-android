package com.example.cameravitals

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cameravitals.camera.AnalyzedFramePayload
import com.example.cameravitals.camera.NormalizedRect
import com.example.cameravitals.core.BreakAdvisorEngine
import com.example.cameravitals.core.BreakAdvisorSnapshot
import com.example.cameravitals.core.BreathPhase
import com.example.cameravitals.core.DualVitalsSnapshot
import com.example.cameravitals.core.FaceProfileMatcher
import com.example.cameravitals.core.HeadPose
import com.example.cameravitals.core.HeadPoseMath
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.MultiPersonVitalsCoordinator
import com.example.cameravitals.core.PersonVitalsSnapshot
import com.example.cameravitals.core.ThermalFaceTracker
import com.example.cameravitals.core.TrackedBox
import com.example.cameravitals.core.VitalsConstants
import com.example.cameravitals.core.VitalsSessionCoordinator
import com.example.cameravitals.data.FaceBitmapDescriptorHelper
import com.example.cameravitals.data.LoggedVitalsSession
import com.example.cameravitals.data.PersonProfile
import com.example.cameravitals.data.ProfileSlugHelper
import com.example.cameravitals.data.SqliteProfileDatabase
import com.example.cameravitals.thermal.ThermalCameraManager
import com.example.cameravitals.thermal.ThermalFrameData
import com.example.cameravitals.thermal.ThermalFrameRecorder
import com.example.cameravitals.thermal.ThermalRecordingStats
import com.example.cameravitals.thermal.ThermalTempSampler
import com.example.cameravitals.thermal.ThermalUiSnapshot
import com.example.cameravitals.thermal.Xtherm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

data class SavedReading(
    val id: Long,
    val mode: MeasurementMode,
    val hrBpm: Double?,
    val rrBrMin: Double?,
    val thermalRrBrMin: Double?,
    val hrSqi: Double,
    val rrSqi: Double,
    val rgbBreathCount: Int = 0,
    val thermalBreathCount: Int = 0,
    val profileName: String = ProfileSlugHelper.DEFAULT_PROFILE_NAME
)

data class VitalsUiState(
    val mode: MeasurementMode = MeasurementMode.DUAL_WEBCAM_RPPG_RR,
    val immersiveHeroCard: Boolean = true,
    val fullScreenCapture: Boolean = true,
    val cameraUprightAspect: Float = 0.75f,
    val headPose: HeadPose? = null,
    val poseMotionGated: Boolean = false,
    val isMeasuring: Boolean = false,
    val continuous: Boolean = true,
    val autoTrackEnabled: Boolean = true,
    val ispFaceDetected: Boolean = false,
    val useFrontCamera: Boolean = true,
    val hasBackFlash: Boolean = true,
    val hasConcurrentCameras: Boolean = false,
    val thermalAsMainStage: Boolean = false,
    val torchEnabled: Boolean = false,
    val faceRoi: NormalizedRect = NormalizedRect(0.35f, 0.14f, 0.30f, 0.24f),
    val torsoRoi: NormalizedRect = NormalizedRect(0.14f, 0.44f, 0.72f, 0.48f),
    val thermalRoi: NormalizedRect = NormalizedRect(0.36f, 0.34f, 0.28f, 0.24f),
    val thermalFaceBox: TrackedBox? = null,
    val thermalNostrilBox: TrackedBox? = null,
    val thermalLeftCheekBox: TrackedBox? = null,
    val thermalRightCheekBox: TrackedBox? = null,
    val thermalChestBox: TrackedBox? = null,
    val thermalMotionGated: Boolean = false,
    val thermalTrackerLocked: Boolean = false,
    val thermalRotDeg: Int = 90,
    val thermalMirrorH: Boolean = false,
    val thermalSnapshot: ThermalUiSnapshot = ThermalUiSnapshot(),
    val thermalRecording: ThermalRecordingStats = ThermalRecordingStats(),
    val profiles: List<PersonProfile> = emptyList(),
    val activeProfile: PersonProfile? = null,
    val profileMatchConfidence: Double? = null,
    val profileLocked: Boolean = false,
    val profileSessions: List<LoggedVitalsSession> = emptyList(),
    val showAllProfilesHistory: Boolean = false,
    val hasLiveFacePatch: Boolean = false,
    val lowCpuDeskMode: Boolean = false,
    val breakCoach: BreakAdvisorSnapshot = BreakAdvisorEngine().snapshot(),
    val snapshot: DualVitalsSnapshot? = null,
    val trackedPeople: List<PersonVitalsSnapshot> = emptyList(),
    val computeMs: Double = 0.0,
    val statusText: String = "Select Front/Back camera or connect USB thermal camera, then tap Start.",
    val history: List<SavedReading> = emptyList(),
    val lastExportMessage: String? = null,
    val benchmarkResult: BenchmarkSummary? = null
)

class VitalsViewModel(application: Application) : AndroidViewModel(application) {
    private val coordinator = VitalsSessionCoordinator()
    private val multiCoordinator = MultiPersonVitalsCoordinator(maxPeople = 4)
    private val profileDb = SqliteProfileDatabase(application)
    private val thermalTracker = ThermalFaceTracker()
    private val breakAdvisor = BreakAdvisorEngine()
    private val tracePoints = ArrayList<TracePoint>(1200)
    private var savedThisRun = false
    private var nextContinuousLogSec = 30.0
    private var userManuallyStopped = false
    private var initializedDefaultMode = false
    @Volatile private var lastSubjectSeenWallMs: Long = System.currentTimeMillis()
    private var measurementStartedWallMs: Long = System.currentTimeMillis()
    private var lastBaselinePersistWallMs: Long = 0L

    private var uprightTempBuf = FloatArray(Xtherm.PIXELS)
    private var lastThermalUpW = 0
    private var lastThermalUpH = 0
    private val thermalResetRequested = AtomicBoolean(false)

    @Volatile private var latestIspFaceRect: NormalizedRect? = null
    @Volatile private var latestIspFaces: List<NormalizedRect> = emptyList()
    @Volatile private var latestIspFaceWallMs: Long = 0L
    @Volatile private var latestLiveFaceRgb32: FloatArray? = null
    @Volatile private var lastThermalFaceNorm: NormalizedRect? = null
    @Volatile private var lastThermalSessionDirPath: String? = null

    private var prevTorsoCyNorm: Double? = null
    private var prevTorsoTrackTsMs: Double? = null
    private var prevHeadPose: HeadPose? = null
    private var prevHeadPoseTsMs: Double? = null
    private var prevRawPoseRef: HeadPose? = null
    private var activeTrackedPose: HeadPose? = null
    private var matchStreakId: String? = null
    private var matchStreakCount: Int = 0
    private var lastPreviewUiUpdateWallMs: Long = 0L
    private var lastSnapshotUiUpdateWallMs: Long = 0L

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
        viewModelScope.launch(Dispatchers.IO) {
            val def = profileDb.ensureDefaultProfile()
            val all = profileDb.listProfiles()
            val active = all.firstOrNull { it.id == def.id } ?: all.firstOrNull() ?: def
            val sessions = profileDb.listSessions(active.id, limit = 150)
            breakAdvisor.reset(active.baselineRrBrMin ?: 0.0, active.baselineHrBpm ?: 0.0)
            _uiState.update {
                it.copy(
                    profiles = all,
                    activeProfile = active,
                    profileSessions = sessions,
                    breakCoach = breakAdvisor.snapshot()
                )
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
        hasConcurrentCameras: Boolean = false,
        explicitModeId: String? = null
    ) {
        if (initializedDefaultMode && explicitModeId == null) return
        initializedDefaultMode = true

        val initialMode = explicitModeId?.let { MeasurementMode.fromId(it) }
            ?: MeasurementMode.DUAL_WEBCAM_RPPG_RR
        coordinator.setMode(initialMode)
        multiCoordinator.setMode(
            if (initialMode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR) MeasurementMode.RESPIRATORY_ONLY else initialMode
        )
        _uiState.update {
            it.copy(
                mode = initialMode,
                fullScreenCapture = !isTabletLayout,
                hasBackFlash = hasBackFlash,
                hasConcurrentCameras = hasConcurrentCameras,
                useFrontCamera = initialMode != MeasurementMode.FINGER_PPG,
                torchEnabled = (initialMode == MeasurementMode.FINGER_PPG || initialMode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR) && hasBackFlash,
                statusText = defaultPromptForMode(initialMode)
            )
        }
    }

    fun toggleThermalMainStage() {
        _uiState.update { it.copy(thermalAsMainStage = !it.thermalAsMainStage) }
    }

    fun selectMode(mode: MeasurementMode) {
        coordinator.setMode(mode)
        multiCoordinator.setMode(
            if (mode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR) MeasurementMode.RESPIRATORY_ONLY else mode
        )
        synchronized(tracePoints) { tracePoints.clear() }
        savedThisRun = false
        nextContinuousLogSec = 30.0
        userManuallyStopped = false
        _uiState.update {
            val nextFront = when (mode) {
                MeasurementMode.FINGER_PPG -> false
                MeasurementMode.DUAL_WEBCAM_RPPG_RR, MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR -> true
                MeasurementMode.RESPIRATORY_ONLY, MeasurementMode.THERMAL_ONLY -> it.useFrontCamera
            }
            it.copy(
                mode = mode,
                isMeasuring = false,
                useFrontCamera = nextFront,
                thermalAsMainStage = false,
                torchEnabled = false,
                snapshot = null,
                statusText = defaultPromptForMode(mode)
            )
        }
        if (mode == MeasurementMode.THERMAL_ONLY && !_uiState.value.thermalSnapshot.isStreaming) {
            thermalManager.startStreaming()
        }
        startMeasurementInternal()
    }

    fun setCameraFacing(useFront: Boolean) {
        prevTorsoCyNorm = null
        prevTorsoTrackTsMs = null
        prevHeadPose = null
        prevHeadPoseTsMs = null
        prevRawPoseRef = null
        activeTrackedPose = null
        latestIspFaceRect = null
        latestIspFaces = emptyList()
        latestIspFaceWallMs = 0L
        lastPreviewUiUpdateWallMs = 0L
        lastSnapshotUiUpdateWallMs = 0L
        _uiState.update {
            if (it.mode == MeasurementMode.FINGER_PPG && useFront) return@update it
            it.copy(
                useFrontCamera = useFront,
                torchEnabled = if (useFront) false else it.torchEnabled,
                ispFaceDetected = false,
                headPose = null,
                poseMotionGated = false
            )
        }
    }

    fun toggleCameraLens() = setCameraFacing(!_uiState.value.useFrontCamera)

    fun toggleTorch() {
        _uiState.update {
            if ((it.useFrontCamera && it.mode != MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR) || !it.hasBackFlash) {
                it
            } else {
                it.copy(torchEnabled = !it.torchEnabled)
            }
        }
    }

    fun toggleLowCpuDeskMode() {
        _uiState.update { it.copy(lowCpuDeskMode = !it.lowCpuDeskMode) }
    }

    fun snoozeBreakSuggestion(durationSec: Double = 600.0) {
        val bc = breakAdvisor.snooze(durationSec)
        _uiState.update { it.copy(breakCoach = bc) }
    }

    fun dismissBreakSuggestion(cooldownSec: Double = 300.0) {
        val bc = breakAdvisor.dismiss(cooldownSec)
        _uiState.update { it.copy(breakCoach = bc) }
    }

    fun startBreakPacer(durationSec: Double = 60.0) {
        val bc = breakAdvisor.startGuidedPacer(durationSec)
        _uiState.update { it.copy(breakCoach = bc) }
    }

    fun stopBreakPacer() {
        val bc = breakAdvisor.stopGuidedPacer()
        _uiState.update { it.copy(breakCoach = bc) }
    }

    fun setContinuous(enabled: Boolean) {
        _uiState.update { it.copy(continuous = enabled) }
    }

    fun toggleHeroCardStyle() {
        _uiState.update { it.copy(immersiveHeroCard = !it.immersiveHeroCard) }
    }

    fun setFullScreenCapture(enabled: Boolean) {
        _uiState.update { it.copy(fullScreenCapture = enabled) }
    }

    fun toggleFullScreenCapture() {
        _uiState.update { it.copy(fullScreenCapture = !it.fullScreenCapture) }
    }

    fun autoStartIfNeeded() {
        val st = _uiState.value
        if (st.isMeasuring || userManuallyStopped) return
        startMeasurementInternal()
    }

    fun setAutoTrack(enabled: Boolean) {
        prevTorsoCyNorm = null
        prevTorsoTrackTsMs = null
        if (enabled) {
            thermalResetRequested.set(true)
        }
        _uiState.update {
            it.copy(
                autoTrackEnabled = enabled,
                thermalTrackerLocked = if (enabled) it.thermalTrackerLocked else false,
                thermalMotionGated = if (enabled) it.thermalMotionGated else false,
                thermalFaceBox = if (enabled) it.thermalFaceBox else null,
                thermalNostrilBox = if (enabled) it.thermalNostrilBox else null,
                thermalLeftCheekBox = if (enabled) it.thermalLeftCheekBox else null,
                thermalRightCheekBox = if (enabled) it.thermalRightCheekBox else null,
                thermalChestBox = if (enabled) it.thermalChestBox else null
            )
        }
    }

    fun onCamera2IspFace(normRect: NormalizedRect?) {
        if (normRect != null) {
            latestIspFaceRect = normRect
            latestIspFaces = listOf(normRect)
            latestIspFaceWallMs = System.currentTimeMillis()
        }
    }

    fun onCamera2IspFaces(rects: List<NormalizedRect>) {
        if (rects.isNotEmpty()) {
            latestIspFaces = rects
            latestIspFaceRect = rects.maxByOrNull { it.w * it.h }
            latestIspFaceWallMs = System.currentTimeMillis()
        }
    }

    fun recentIspFaceOrNull(): NormalizedRect? {
        val ageMs = System.currentTimeMillis() - latestIspFaceWallMs
        return if (ageMs in 0..800L) latestIspFaceRect else null
    }

    fun recentIspFacesOrNull(): List<NormalizedRect> {
        val ageMs = System.currentTimeMillis() - latestIspFaceWallMs
        return if (ageMs in 0..800L) latestIspFaces else emptyList()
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
        thermalResetRequested.set(true)
        _uiState.update { it.copy(thermalRotDeg = next) }
    }

    fun toggleThermalMirror() {
        val next = !_uiState.value.thermalMirrorH
        thermalManager.mirrorHorizontal = next
        thermalResetRequested.set(true)
        _uiState.update { it.copy(thermalMirrorH = next) }
    }

    fun toggleThermalRecording() {
        if (thermalRecorder.isRecording()) {
            val dir = thermalRecorder.stopSession()
            lastThermalSessionDirPath = dir?.absolutePath ?: lastThermalSessionDirPath
            _uiState.update {
                it.copy(
                    thermalRecording = thermalRecorder.getStats(),
                    lastExportMessage = dir?.let { d -> "Thermal raw saved: ${d.parentFile?.name}/${d.name}/" }
                )
            }
        } else {
            if (!_uiState.value.thermalSnapshot.isStreaming) {
                thermalManager.startStreaming()
            }
            val slug = _uiState.value.activeProfile?.slug ?: ProfileSlugHelper.DEFAULT_PROFILE_ID
            val dir = thermalRecorder.startSession(targetFps = 25, profileSlug = slug)
            lastThermalSessionDirPath = dir.absolutePath
            _uiState.update {
                it.copy(
                    thermalRecording = thermalRecorder.getStats(),
                    lastExportMessage = "Recording raw 16-bit thermal -> $slug/${dir.name}/"
                )
            }
        }
    }

    fun updateTorsoRoiCenter(dxNorm: Float, dyNorm: Float) {
        _uiState.update { st ->
            val r = st.torsoRoi
            val nx = (r.x + dxNorm).coerceIn(0.02f, 0.98f - r.w)
            val ny = (r.y + dyNorm).coerceIn(0.02f, 0.98f - r.h)
            st.copy(torsoRoi = r.copy(x = nx, y = ny), autoTrackEnabled = false)
        }
    }

    fun updateFaceRoiCenter(dxNorm: Float, dyNorm: Float) {
        _uiState.update { st ->
            val r = st.faceRoi
            val nx = (r.x + dxNorm).coerceIn(0.02f, 0.98f - r.w)
            val ny = (r.y + dyNorm).coerceIn(0.02f, 0.98f - r.h)
            st.copy(faceRoi = r.copy(x = nx, y = ny), autoTrackEnabled = false)
        }
    }

    fun updateThermalRoiCenter(dxNorm: Float, dyNorm: Float) {
        _uiState.update { st ->
            val r = st.thermalRoi
            val nx = (r.x + dxNorm).coerceIn(0.02f, 0.98f - r.w)
            val ny = (r.y + dyNorm).coerceIn(0.02f, 0.98f - r.h)
            st.copy(thermalRoi = r.copy(x = nx, y = ny), autoTrackEnabled = false)
        }
    }

    fun startOrStopMeasurement() {
        if (_uiState.value.isMeasuring) {
            userManuallyStopped = true
            pauseMeasurementInternal()
        } else {
            userManuallyStopped = false
            startMeasurementInternal()
        }
    }

    private fun pauseMeasurementInternal() {
        val snap = _uiState.value.snapshot
        if (snap != null && snap.elapsedSec >= 8.0 && !savedThisRun) {
            savedThisRun = true
            persistSessionRecord(snap)
        }
        val savedDir = if (thermalRecorder.isRecording()) thermalRecorder.stopSession() else null
        if (savedDir != null) lastThermalSessionDirPath = savedDir.absolutePath
        prevHeadPose = null
        prevHeadPoseTsMs = null
        prevRawPoseRef = null
        activeTrackedPose = null
        lastPreviewUiUpdateWallMs = 0L
        lastSnapshotUiUpdateWallMs = 0L
        _uiState.update {
            it.copy(
                isMeasuring = false,
                torchEnabled = false,
                headPose = null,
                poseMotionGated = false,
                thermalRecording = thermalRecorder.getStats(),
                lastExportMessage = savedDir?.let { d -> "Thermal raw saved: ${d.parentFile?.name}/${d.name}/" } ?: it.lastExportMessage,
                statusText = "Measurement paused."
            )
        }
    }

    private fun startMeasurementInternal() {
        coordinator.reset()
        multiCoordinator.reset()
        synchronized(tracePoints) { tracePoints.clear() }
        savedThisRun = false
        nextContinuousLogSec = 30.0
        prevTorsoCyNorm = null
        prevTorsoTrackTsMs = null
        prevHeadPose = null
        prevHeadPoseTsMs = null
        prevRawPoseRef = null
        activeTrackedPose = null
        lastPreviewUiUpdateWallMs = 0L
        lastSnapshotUiUpdateWallMs = 0L
        measurementStartedWallMs = System.currentTimeMillis()
        lastSubjectSeenWallMs = measurementStartedWallMs
        thermalResetRequested.set(true)
        lastThermalSessionDirPath = if (thermalRecorder.isRecording()) {
            thermalRecorder.getStats().sessionDirPath.takeIf { it.isNotBlank() }
        } else null
        _uiState.update {
            val useTorch = (it.mode == MeasurementMode.FINGER_PPG && !it.useFrontCamera && it.hasBackFlash) ||
                (it.mode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR && it.hasBackFlash)
            it.copy(
                isMeasuring = true,
                torchEnabled = useTorch,
                snapshot = null,
                trackedPeople = emptyList(),
                headPose = null,
                poseMotionGated = false,
                lastExportMessage = null,
                statusText = activePromptForMode(it.mode)
            )
        }
    }

    fun onFrameAnalyzed(payload: AnalyzedFramePayload) {
        val state = _uiState.value
        val allowConcurrentStream = state.mode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR &&
            (payload.mode == MeasurementMode.FINGER_PPG || payload.mode == MeasurementMode.RESPIRATORY_ONLY)
        if (payload.mode != state.mode && !allowConcurrentStream) return
        if (state.mode == MeasurementMode.THERMAL_ONLY) return
        if (payload.mode != MeasurementMode.FINGER_PPG && abs(payload.uprightAspect - state.cameraUprightAspect) > 0.01f) {
            _uiState.update { it.copy(cameraUprightAspect = payload.uprightAspect) }
        }

        val rawPose = payload.headPose
        if (rawPose !== prevRawPoseRef) {
            prevRawPoseRef = rawPose
            activeTrackedPose = if (rawPose != null) {
                val tracked = HeadPoseMath.withAngularMotion(prevHeadPose, prevHeadPoseTsMs, rawPose, payload.timestampMs)
                prevHeadPose = tracked
                prevHeadPoseTsMs = payload.timestampMs
                tracked
            } else {
                null
            }
        }
        val currentPose = activeTrackedPose

        val nowWallMs = System.currentTimeMillis()
        if (payload.detectedFaceBox != null || recentIspFaceOrNull() != null) {
            lastSubjectSeenWallMs = nowWallMs
        } else if (payload.mode == MeasurementMode.FINGER_PPG && (_uiState.value.snapshot?.heartRate?.contactOk == true)) {
            lastSubjectSeenWallMs = nowWallMs
        }
        // Update Auto-Track Face -> Chest geometry during both preview and live capture (UI throttled to >= 60ms)
        if ((payload.mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR || payload.mode == MeasurementMode.RESPIRATORY_ONLY) &&
            state.autoTrackEnabled
        ) {
            val detected = payload.detectedFaceBox
            if (detected != null && nowWallMs - lastPreviewUiUpdateWallMs >= 60L) {
                lastPreviewUiUpdateWallMs = nowWallMs
                val alpha = 0.22f
                val targetFw = detected.w.coerceIn(0.16f, 0.45f)
                val targetFh = detected.h.coerceIn(0.16f, 0.42f)
                val targetFx = detected.x.coerceIn(0.04f, 0.96f - targetFw)
                val targetFy = detected.y.coerceIn(0.02f, 0.62f - targetFh)
                val prevFace = state.faceRoi
                val nextFace = NormalizedRect(
                    x = prevFace.x + alpha * (targetFx - prevFace.x),
                    y = prevFace.y + alpha * (targetFy - prevFace.y),
                    w = prevFace.w + alpha * (targetFw - prevFace.w),
                    h = prevFace.h + alpha * (targetFh - prevFace.h)
                )
                val boxes = HeadPoseMath.computeAdaptiveBoxes(
                    faceBox = TrackedBox(nextFace.x, nextFace.y, nextFace.w, nextFace.h),
                    chinX = payload.chinNormX,
                    chinY = payload.chinNormY,
                    pose = currentPose
                )
                val ispActive = recentIspFaceOrNull() != null
                _uiState.update {
                    it.copy(
                        faceRoi = nextFace,
                        torsoRoi = NormalizedRect(boxes.torsoBox.x, boxes.torsoBox.y, boxes.torsoBox.w, boxes.torsoBox.h),
                        ispFaceDetected = ispActive,
                        headPose = currentPose,
                        poseMotionGated = currentPose?.motionGated == true
                    )
                }
            } else if (currentPose != state.headPose && nowWallMs - lastPreviewUiUpdateWallMs >= 60L) {
                lastPreviewUiUpdateWallMs = nowWallMs
                _uiState.update {
                    it.copy(
                        headPose = currentPose,
                        poseMotionGated = currentPose?.motionGated == true
                    )
                }
            }
        } else if (currentPose != state.headPose && nowWallMs - lastPreviewUiUpdateWallMs >= 60L) {
            lastPreviewUiUpdateWallMs = nowWallMs
            _uiState.update {
                it.copy(
                    headPose = currentPose,
                    poseMotionGated = currentPose?.motionGated == true
                )
            }
        }

        payload.facePatchRgb32?.let { patch ->
            latestLiveFaceRgb32 = patch
            if (!state.hasLiveFacePatch) {
                _uiState.update { it.copy(hasLiveFacePatch = true) }
            }
            if (!state.profileLocked && state.profiles.size > 1 && !HeadPoseMath.shouldFreezeProfileMatch(currentPose)) {
                attemptAutoMatchProfile(patch, state.profiles, state.activeProfile)
            }
        }

        if (!state.isMeasuring) return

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
            MeasurementMode.DUAL_WEBCAM_RPPG_RR, MeasurementMode.RESPIRATORY_ONLY -> {
                if (payload.mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR) {
                    payload.faceRgb?.let {
                        coordinator.pushFaceRgb(payload.timestampMs, it[0], it[1], it[2])
                    }
                }
                val usedTorso = payload.usedTorsoRoi ?: _uiState.value.torsoRoi
                val torsoCy = usedTorso.y + usedTorso.h * 0.5
                var boxDyPatchPx = 0.0
                var motionGated = currentPose?.motionGated == true
                val prevCy = prevTorsoCyNorm
                val prevTs = prevTorsoTrackTsMs
                if (prevCy != null && prevTs != null && payload.timestampMs > prevTs + 1.0) {
                    val dCy = torsoCy - prevCy
                    boxDyPatchPx = (dCy / usedTorso.h.coerceAtLeast(0.05f)) * VitalsConstants.DEFAULT_TORSO_HEIGHT
                    val dtSec = (payload.timestampMs - prevTs) / 1000.0
                    motionGated = motionGated || (abs(dCy) / dtSec > 0.09)
                }
                prevTorsoCyNorm = torsoCy
                prevTorsoTrackTsMs = payload.timestampMs

                payload.torsoLuma?.let {
                    coordinator.pushTorsoLumaFloats(
                        timestampMs = payload.timestampMs,
                        luma = it,
                        boxDyPatchPx = boxDyPatchPx,
                        motionGated = motionGated
                    )
                }

                if (payload.multiPeople.size >= 2) {
                    val candidates = if (state.profiles.size > 1) {
                        state.profiles.mapNotNull { p ->
                            if (p.descriptorCsv.isBlank()) null
                            else p.id to FaceProfileMatcher.decodeCsv(p.descriptorCsv)
                        }
                    } else emptyList()
                    val usedTrackIds = HashSet<Int>(4)
                    for (sample in payload.multiPeople) {
                        val fBox = TrackedBox(sample.faceBox.x, sample.faceBox.y, sample.faceBox.w, sample.faceBox.h)
                        val tBox = TrackedBox(sample.torsoBox.x, sample.torsoBox.y, sample.torsoBox.w, sample.torsoBox.h)
                        val trackId = multiCoordinator.matchOrCreateTrack(
                            timestampMs = payload.timestampMs,
                            faceBox = fBox,
                            torsoBox = tBox,
                            excludeTrackIds = usedTrackIds
                        )
                        if (trackId > 0) {
                            usedTrackIds.add(trackId)
                            val pGated = (sample.headPose?.motionGated == true) || state.poseMotionGated
                            multiCoordinator.pushPersonFrame(
                                trackId = trackId,
                                timestampMs = payload.timestampMs,
                                faceBox = fBox,
                                torsoBox = tBox,
                                faceRgb = sample.faceRgb,
                                torsoLuma = sample.torsoLuma,
                                motionGated = pGated
                            )
                            val patch = sample.facePatchRgb32
                            if (patch != null && candidates.isNotEmpty() && !HeadPoseMath.shouldFreezeProfileMatch(sample.headPose)) {
                                val query = FaceProfileMatcher.extractDescriptorFromRgb32(patch)
                                val matched = FaceProfileMatcher.matchProfile(query, candidates)
                                if (matched != null) {
                                    val matchedName = state.profiles.firstOrNull { it.id == matched.profileId }?.name
                                        ?: matched.profileId
                                    multiCoordinator.assignProfile(trackId, matched.profileId, matchedName, matched.score)
                                }
                            }
                        }
                    }
                    multiCoordinator.pruneStale(payload.timestampMs)
                } else if (multiCoordinator.snapshot(forceRecompute = false).people.isNotEmpty()) {
                    multiCoordinator.pruneStale(payload.timestampMs + 5000.0)
                }
            }
            MeasurementMode.THERMAL_ONLY -> Unit
            MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR -> Unit
        }

        val computeMs = (System.nanoTime() - t0) / 1_000_000.0
        publishSnapshot(computeMs, motionGated = state.poseMotionGated)
    }

    private fun onThermalFrameArrived(frame: ThermalFrameData) {
        val state = _uiState.value
        val needed = frame.tempGridC.size
        if (uprightTempBuf.size != needed) uprightTempBuf = FloatArray(needed)
        val (upW, upH) = ThermalFaceTracker.orientTempGrid(
            srcTempC = frame.tempGridC,
            srcW = frame.width,
            srcH = frame.height,
            rotationDeg = state.thermalRotDeg,
            mirrorH = state.thermalMirrorH,
            outUp = uprightTempBuf
        )
        if (thermalResetRequested.compareAndSet(true, false) || upW != lastThermalUpW || upH != lastThermalUpH) {
            thermalTracker.reset()
            lastThermalUpW = upW
            lastThermalUpH = upH
        }

        val roiMeanC: Double
        val refMeanC: Double
        val usedRoi: NormalizedRect
        val motionGated: Boolean

        if (state.autoTrackEnabled) {
            val tr = thermalTracker.update(frame.timestampMs.toDouble(), uprightTempBuf, upW, upH)
            if (tr.locked) {
                lastSubjectSeenWallMs = System.currentTimeMillis()
            }
            roiMeanC = tr.nostrilTempC
            refMeanC = tr.bgP20TempC
            motionGated = tr.motionGated
            usedRoi = NormalizedRect(tr.nostrilBox.x, tr.nostrilBox.y, tr.nostrilBox.w, tr.nostrilBox.h)
            lastThermalFaceNorm = NormalizedRect(tr.faceBox.x, tr.faceBox.y, tr.faceBox.w, tr.faceBox.h)
            _uiState.update {
                it.copy(
                    thermalRoi = usedRoi,
                    thermalFaceBox = tr.faceBox,
                    thermalNostrilBox = tr.nostrilBox,
                    thermalLeftCheekBox = tr.leftCheekBox,
                    thermalRightCheekBox = tr.rightCheekBox,
                    thermalChestBox = tr.chestBox,
                    thermalMotionGated = tr.motionGated,
                    thermalTrackerLocked = tr.locked
                )
            }
        } else {
            val sample = ThermalTempSampler.sampleRoiAndReference(
                tempGridC = frame.tempGridC,
                srcW = frame.width,
                srcH = frame.height,
                rotationDeg = state.thermalRotDeg,
                mirrorH = state.thermalMirrorH,
                roi = state.thermalRoi
            )
            roiMeanC = sample.roiMeanTempC
            refMeanC = sample.refMeanTempC
            usedRoi = state.thermalRoi
            motionGated = false
            lastThermalFaceNorm = null
        }

        if (state.isMeasuring) {
            val t0 = System.nanoTime()
            val combinedMotionGated = motionGated || state.poseMotionGated
            coordinator.pushThermalSample(
                timestampMs = frame.timestampMs.toDouble(),
                roiMeanTempC = roiMeanC,
                refMeanTempC = refMeanC,
                minTempC = frame.minTempC.toDouble(),
                maxTempC = frame.maxTempC.toDouble(),
                motionGated = combinedMotionGated
            )
            val thermalComputeMs = (System.nanoTime() - t0) / 1_000_000.0
            if (state.mode == MeasurementMode.THERMAL_ONLY) {
                publishSnapshot(thermalComputeMs, combinedMotionGated)
            }
        }

        if (thermalRecorder.isRecording()) {
            val latestState = _uiState.value
            val snap = latestState.snapshot
            thermalRecorder.enqueueFrame(
                frame = frame,
                roiMeanC = roiMeanC,
                refMeanC = refMeanC,
                roi = usedRoi,
                hrBpm = snap?.heartRate?.bpm?.takeIf { it > 0.0 },
                rgbRrBrMin = snap?.respRate?.breathsPerMin?.takeIf { it > 0.0 },
                thermalRrBrMin = snap?.thermalRespRate?.breathsPerMin?.takeIf { it > 0.0 },
                cameraFacing = if (latestState.useFrontCamera) "front" else "back",
                thermalRotDeg = latestState.thermalRotDeg,
                profileSlug = latestState.activeProfile?.slug ?: ProfileSlugHelper.DEFAULT_PROFILE_ID,
                rgbBreathCount = snap?.respRate?.breathCount ?: 0,
                thermalBreathCount = snap?.thermalRespRate?.breathCount ?: 0,
                thermalFaceBox = lastThermalFaceNorm,
                rgbFaceBox = if (latestState.mode == MeasurementMode.THERMAL_ONLY) null else latestState.faceRoi,
                headYawDeg = latestState.headPose?.yawDeg,
                headPitchDeg = latestState.headPose?.pitchDeg,
                headRollDeg = latestState.headPose?.rollDeg
            )
            _uiState.update { it.copy(thermalRecording = thermalRecorder.getStats()) }
        }
    }

    private fun publishSnapshot(computeMs: Double, motionGated: Boolean = false) {
        val state = _uiState.value
        val snap = coordinator.snapshot(forceRecompute = false)
        val multiSnap = multiCoordinator.snapshot(forceRecompute = false)
        val activePeople = if (multiSnap.people.size >= 2) multiSnap.people else emptyList()
        val nowWallMs = System.currentTimeMillis()
        val subjectPresent = (nowWallMs - measurementStartedWallMs < 3500L) ||
            (nowWallMs - lastSubjectSeenWallMs <= 3500L) ||
            (state.mode == MeasurementMode.FINGER_PPG && snap.heartRate?.contactOk == true) ||
            (state.thermalSnapshot.isStreaming && state.thermalTrackerLocked)
        val rrSrc = snap.respRate
        val thmSrc = snap.thermalRespRate
        val useThermal = thmSrc != null && (thmSrc.confidenceSqi >= 0.35 || rrSrc == null || rrSrc.breathsPerMin <= 0.0)
        val chosenRr = if (useThermal) thmSrc?.breathsPerMin ?: 0.0 else rrSrc?.breathsPerMin ?: 0.0
        val chosenSqi = if (useThermal) thmSrc?.confidenceSqi ?: 0.0 else rrSrc?.confidenceSqi ?: 0.0
        val chosenBreaths = if (useThermal) thmSrc?.breathCount ?: 0 else rrSrc?.breathCount ?: 0
        val chosenPhase = if (useThermal) thmSrc?.breathPhase ?: BreathPhase.IDLE else rrSrc?.breathPhase ?: BreathPhase.IDLE
        val chosenInterval = if (useThermal) thmSrc?.lastBreathIntervalSec ?: 0.0 else rrSrc?.lastBreathIntervalSec ?: 0.0
        val breakSnap = breakAdvisor.update(
            timestampMs = nowWallMs.toDouble(),
            subjectPresent = subjectPresent,
            rrBrMin = chosenRr,
            rrSqi = chosenSqi,
            breathCount = chosenBreaths,
            breathPhase = chosenPhase,
            lastBreathIntervalSec = chosenInterval,
            motionGated = motionGated || state.poseMotionGated || (rrSrc?.rigidMotionFlag == true),
            hrBpm = snap.heartRate?.bpm ?: 0.0,
            hrSqi = snap.heartRate?.confidenceSqi ?: 0.0,
            thermalSwingC = thmSrc?.roiSwingTempC ?: Double.NaN
        )

        if (breakSnap.baselineReady && state.activeProfile != null && nowWallMs - lastBaselinePersistWallMs >= 60_000L) {
            lastBaselinePersistWallMs = nowWallMs
            val profId = state.activeProfile.id
            val baseRr = breakSnap.baselineRrBrMin.takeIf { it > 0.0 }
            val baseHr = breakSnap.baselineHrBpm.takeIf { it > 40.0 }
            viewModelScope.launch(Dispatchers.IO) {
                profileDb.updateProfileBaseline(profId, baseRr, baseHr)
            }
        }

        synchronized(tracePoints) {
            tracePoints.add(
                TracePoint(
                    elapsedMs = (snap.elapsedSec * 1000.0).toLong(),
                    hrBpm = snap.heartRate?.bpm?.takeIf { it > 0.0 },
                    hrSqi = snap.heartRate?.confidenceSqi,
                    rrBrMin = snap.respRate?.breathsPerMin?.takeIf { it > 0.0 },
                    rrSqi = snap.respRate?.confidenceSqi,
                    thermalRrBrMin = snap.thermalRespRate?.breathsPerMin?.takeIf { it > 0.0 },
                    thermalSqi = snap.thermalRespRate?.confidenceSqi,
                    rgbBreathCount = snap.respRate?.breathCount ?: 0,
                    thermalBreathCount = snap.thermalRespRate?.breathCount ?: 0
                )
            )
        }

        var nextMeasuring = state.isMeasuring
        var nextTorch = state.torchEnabled
        var nextHistory = state.history
        var nextStatus = activePromptForMode(state.mode)

        val shouldLogNow = if (state.continuous) {
            snap.elapsedSec >= nextContinuousLogSec
        } else {
            snap.progress >= 1.0 && !savedThisRun
        }

        if (shouldLogNow) {
            savedThisRun = true
            if (state.continuous) {
                nextContinuousLogSec = snap.elapsedSec + 30.0
            }
            val reading = SavedReading(
                id = System.currentTimeMillis(),
                mode = snap.mode,
                hrBpm = snap.heartRate?.bpm?.takeIf { it > 0.0 },
                rrBrMin = snap.respRate?.breathsPerMin?.takeIf { it > 0.0 },
                thermalRrBrMin = snap.thermalRespRate?.breathsPerMin?.takeIf { it > 0.0 },
                hrSqi = snap.heartRate?.confidenceSqi ?: 0.0,
                rrSqi = snap.respRate?.confidenceSqi ?: (snap.thermalRespRate?.confidenceSqi ?: 0.0),
                rgbBreathCount = snap.respRate?.breathCount ?: 0,
                thermalBreathCount = snap.thermalRespRate?.breathCount ?: 0,
                profileName = state.activeProfile?.name ?: ProfileSlugHelper.DEFAULT_PROFILE_NAME
            )
            nextHistory = listOf(reading) + state.history.take(9)
            if (!state.continuous) {
                nextMeasuring = false
                nextTorch = false
                nextStatus = if (activePeople.size >= 2) {
                    "30-second group capture complete (${activePeople.size} people)."
                } else {
                    "30-second capture complete."
                }
                if (thermalRecorder.isRecording()) {
                    val stoppedDir = thermalRecorder.stopSession()
                    if (stoppedDir != null) lastThermalSessionDirPath = stoppedDir.absolutePath
                }
            }
            if (activePeople.size >= 2) {
                persistMultiPersonRecords(activePeople, snap)
            } else {
                persistSessionRecord(snap)
            }
        }

        val uiIntervalMs = if (state.lowCpuDeskMode) 400L else 120L
        val forceEmit = shouldLogNow || !nextMeasuring || state.snapshot == null || breakSnap.pacer.active
        if (forceEmit || nowWallMs - lastSnapshotUiUpdateWallMs >= uiIntervalMs) {
            lastSnapshotUiUpdateWallMs = nowWallMs
            _uiState.update {
                it.copy(
                    snapshot = snap,
                    trackedPeople = activePeople,
                    breakCoach = breakSnap,
                    computeMs = computeMs,
                    isMeasuring = nextMeasuring,
                    torchEnabled = nextTorch,
                    history = nextHistory,
                    thermalRecording = thermalRecorder.getStats(),
                    statusText = nextStatus
                )
            }
        }
    }

    private fun attemptAutoMatchProfile(
        patchRgb32: FloatArray,
        profiles: List<PersonProfile>,
        currentActive: PersonProfile?
    ) {
        val candidates = profiles.mapNotNull { p ->
            if (p.descriptorCsv.isBlank()) null
            else p.id to FaceProfileMatcher.decodeCsv(p.descriptorCsv)
        }
        if (candidates.isEmpty()) return
        val query = FaceProfileMatcher.extractDescriptorFromRgb32(patchRgb32)
        val matched = FaceProfileMatcher.matchProfile(query, candidates) ?: return

        if (matchStreakId == matched.profileId) {
            matchStreakCount++
        } else {
            matchStreakId = matched.profileId
            matchStreakCount = 1
        }
        if (currentActive?.id == matched.profileId) {
            _uiState.update { it.copy(profileMatchConfidence = matched.score) }
            return
        }
        if (matchStreakCount >= 2) {
            val target = profiles.firstOrNull { it.id == matched.profileId } ?: return
            viewModelScope.launch(Dispatchers.IO) {
                val filterId = if (_uiState.value.showAllProfilesHistory) null else target.id
                val sessions = profileDb.listSessions(filterId, limit = 150)
                breakAdvisor.reset(target.baselineRrBrMin ?: 0.0, target.baselineHrBpm ?: 0.0)
                _uiState.update {
                    if (it.profileLocked) it
                    else it.copy(
                        activeProfile = target,
                        profileMatchConfidence = matched.score,
                        profileSessions = sessions,
                        breakCoach = breakAdvisor.snapshot()
                    )
                }
            }
        }
    }

    private fun persistSessionRecord(snap: DualVitalsSnapshot) {
        val st = _uiState.value
        val active = st.activeProfile ?: return
        val session = LoggedVitalsSession(
            profileId = active.id,
            profileName = active.name,
            timestampMs = System.currentTimeMillis(),
            mode = snap.mode.id,
            durationSec = snap.elapsedSec,
            hrBpm = snap.heartRate?.bpm?.takeIf { it > 0.0 },
            hrSqi = snap.heartRate?.confidenceSqi,
            rgbRrBrMin = snap.respRate?.breathsPerMin?.takeIf { it > 0.0 },
            rgbRrSqi = snap.respRate?.confidenceSqi,
            rgbBreathCount = snap.respRate?.breathCount ?: 0,
            thermalRrBrMin = snap.thermalRespRate?.breathsPerMin?.takeIf { it > 0.0 },
            thermalSqi = snap.thermalRespRate?.confidenceSqi,
            thermalBreathCount = snap.thermalRespRate?.breathCount ?: 0,
            thermalSessionDir = lastThermalSessionDirPath
        )
        viewModelScope.launch(Dispatchers.IO) {
            profileDb.insertSession(session)
            val filterId = if (_uiState.value.showAllProfilesHistory) null else _uiState.value.activeProfile?.id
            val updated = profileDb.listSessions(filterId, limit = 150)
            _uiState.update { it.copy(profileSessions = updated) }
        }
    }

    private fun persistMultiPersonRecords(people: List<PersonVitalsSnapshot>, baseSnap: DualVitalsSnapshot) {
        if (people.isEmpty()) return
        val baseTs = System.currentTimeMillis()
        val sessions = people.mapIndexed { idx, person ->
            val profId = if (person.profileId != "guest" && person.profileId.isNotBlank()) {
                person.profileId
            } else {
                "track_${person.trackId}"
            }
            LoggedVitalsSession(
                profileId = profId,
                profileName = person.profileName.ifBlank { "Person ${idx + 1}" },
                timestampMs = baseTs + idx,
                mode = baseSnap.mode.id,
                durationSec = baseSnap.elapsedSec,
                hrBpm = person.heartRate?.bpm?.takeIf { it > 0.0 },
                hrSqi = person.heartRate?.confidenceSqi,
                rgbRrBrMin = person.respRate?.breathsPerMin?.takeIf { it > 0.0 },
                rgbRrSqi = person.respRate?.confidenceSqi,
                rgbBreathCount = person.respRate?.breathCount ?: 0,
                thermalRrBrMin = null,
                thermalSqi = null,
                thermalBreathCount = 0,
                thermalSessionDir = null
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            sessions.forEach { profileDb.insertSession(it) }
            val filterId = if (_uiState.value.showAllProfilesHistory) null else _uiState.value.activeProfile?.id
            val updated = profileDb.listSessions(filterId, limit = 150)
            _uiState.update { it.copy(profileSessions = updated) }
        }
    }

    fun selectProfile(profile: PersonProfile, lock: Boolean = true) {
        matchStreakId = null
        matchStreakCount = 0
        viewModelScope.launch(Dispatchers.IO) {
            val filterId = if (_uiState.value.showAllProfilesHistory) null else profile.id
            val sessions = profileDb.listSessions(filterId, limit = 150)
            breakAdvisor.reset(profile.baselineRrBrMin ?: 0.0, profile.baselineHrBpm ?: 0.0)
            _uiState.update {
                it.copy(
                    activeProfile = profile,
                    profileLocked = lock,
                    profileMatchConfidence = null,
                    profileSessions = sessions,
                    breakCoach = breakAdvisor.snapshot()
                )
            }
        }
    }

    fun unlockAutoProfile() {
        matchStreakId = null
        matchStreakCount = 0
        _uiState.update { it.copy(profileLocked = false, profileMatchConfidence = null) }
    }

    fun enrollLiveProfile(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty()) return
        val patch = latestLiveFaceRgb32
        if (patch == null) {
            _uiState.update { it.copy(lastExportMessage = "Center face in camera preview first to capture live face.") }
            return
        }
        val patchCopy = patch.copyOf()
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val slug = ProfileSlugHelper.slugify(name)
            val id = "${slug}_$now"
            val desc = FaceProfileMatcher.extractDescriptorFromRgb32(patchCopy)
            val avatarPath = FaceBitmapDescriptorHelper.saveAvatarFromRgb32(getApplication(), id, patchCopy)
            val profile = PersonProfile(
                id = id,
                name = name,
                slug = slug,
                descriptorCsv = FaceProfileMatcher.encodeCsv(desc),
                avatarPath = avatarPath,
                createdAtMs = now,
                updatedAtMs = now
            )
            profileDb.upsertProfile(profile)
            val all = profileDb.listProfiles()
            val filterId = if (_uiState.value.showAllProfilesHistory) null else profile.id
            val sessions = profileDb.listSessions(filterId, limit = 150)
            breakAdvisor.reset(0.0, 0.0)
            _uiState.update {
                it.copy(
                    profiles = all,
                    activeProfile = profile,
                    profileLocked = true,
                    profileMatchConfidence = 1.0,
                    profileSessions = sessions,
                    breakCoach = breakAdvisor.snapshot(),
                    lastExportMessage = "Enrolled $name (live face)"
                )
            }
        }
    }

    fun enrollPhotoProfile(rawName: String, bitmap: Bitmap) {
        val name = rawName.trim()
        if (name.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val slug = ProfileSlugHelper.slugify(name)
            val id = "${slug}_$now"
            val desc = FaceBitmapDescriptorHelper.extractDescriptorFromBitmap(bitmap)
            val avatarPath = FaceBitmapDescriptorHelper.saveAvatarFromBitmap(getApplication(), id, bitmap)
            val profile = PersonProfile(
                id = id,
                name = name,
                slug = slug,
                descriptorCsv = FaceProfileMatcher.encodeCsv(desc),
                avatarPath = avatarPath,
                createdAtMs = now,
                updatedAtMs = now
            )
            profileDb.upsertProfile(profile)
            val all = profileDb.listProfiles()
            val filterId = if (_uiState.value.showAllProfilesHistory) null else profile.id
            val sessions = profileDb.listSessions(filterId, limit = 150)
            breakAdvisor.reset(0.0, 0.0)
            _uiState.update {
                it.copy(
                    profiles = all,
                    activeProfile = profile,
                    profileLocked = true,
                    profileMatchConfidence = 1.0,
                    profileSessions = sessions,
                    breakCoach = breakAdvisor.snapshot(),
                    lastExportMessage = "Enrolled $name from photo"
                )
            }
        }
    }

    fun deleteProfile(profileId: String) {
        if (profileId == ProfileSlugHelper.DEFAULT_PROFILE_ID) return
        viewModelScope.launch(Dispatchers.IO) {
            profileDb.deleteProfile(profileId)
            val all = profileDb.listProfiles()
            val nextActive = if (_uiState.value.activeProfile?.id == profileId) {
                all.firstOrNull { it.id == ProfileSlugHelper.DEFAULT_PROFILE_ID } ?: all.firstOrNull()
            } else {
                _uiState.value.activeProfile
            }
            val filterId = if (_uiState.value.showAllProfilesHistory) null else nextActive?.id
            val sessions = profileDb.listSessions(filterId, limit = 150)
            breakAdvisor.reset(nextActive?.baselineRrBrMin ?: 0.0, nextActive?.baselineHrBpm ?: 0.0)
            _uiState.update {
                it.copy(
                    profiles = all,
                    activeProfile = nextActive,
                    profileSessions = sessions,
                    breakCoach = breakAdvisor.snapshot(),
                    lastExportMessage = "Deleted profile & sessions"
                )
            }
        }
    }

    fun toggleAllProfilesHistory(showAll: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val filterId = if (showAll) null else _uiState.value.activeProfile?.id
            val sessions = profileDb.listSessions(filterId, limit = 150)
            _uiState.update {
                it.copy(
                    showAllProfilesHistory = showAll,
                    profileSessions = sessions
                )
            }
        }
    }

    fun exportActiveProfileHistoryCsv() {
        viewModelScope.launch(Dispatchers.IO) {
            val st = _uiState.value
            val filterProfile = if (st.showAllProfilesHistory) null else st.activeProfile
            val sessions = profileDb.listSessions(filterProfile?.id, limit = 2000)
            val file = profileDb.exportProfileHistoryCsv(filterProfile, sessions)
            _uiState.update { it.copy(lastExportMessage = "Exported DB CSV: ${file.name}") }
        }
    }

    fun exportCsv() {
        val snap = _uiState.value.snapshot ?: return
        val traceCopy = synchronized(tracePoints) { tracePoints.toList() }
        val profileName = _uiState.value.activeProfile?.name ?: ProfileSlugHelper.DEFAULT_PROFILE_NAME
        val file = SessionCsvExporter.export(getApplication(), snap, traceCopy, profileName)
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
        MeasurementMode.FINGER_PPG -> "Cover rear camera + flash with fingertip; connect USB thermal for simultaneous RR."
        MeasurementMode.DUAL_WEBCAM_RPPG_RR -> "Align face & torso (Front/Back cam); plug USB thermal to fuse nasal RR."
        MeasurementMode.RESPIRATORY_ONLY -> "Choose Front or Back camera for chest RR; optionally connect USB thermal."
        MeasurementMode.THERMAL_ONLY -> "Connect USB-C thermal camera and drag Amber ROI over nostrils/mouth."
        MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR -> "Place fingertip on rear lens + flash while facing front camera for simultaneous HR + Chest RR."
    }

    private fun activePromptForMode(mode: MeasurementMode): String = when (mode) {
        MeasurementMode.FINGER_PPG -> "Measuring fingertip PPG (+ USB Thermal RR if streaming)..."
        MeasurementMode.DUAL_WEBCAM_RPPG_RR -> "Measuring facial rPPG & chest motion (+ thermal if connected)..."
        MeasurementMode.RESPIRATORY_ONLY -> "Measuring chest breathing motion (+ thermal airflow if connected)..."
        MeasurementMode.THERMAL_ONLY -> "Measuring thermal nostril airflow oscillation..."
        MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR -> "Dual-camera active: Rear Finger PPG HR + Front Chest RR..."
    }
}
