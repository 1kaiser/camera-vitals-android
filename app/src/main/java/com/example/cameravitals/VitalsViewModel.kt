package com.example.cameravitals

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cameravitals.camera.AnalyzedFramePayload
import com.example.cameravitals.camera.NormalizedRect
import com.example.cameravitals.core.DualVitalsSnapshot
import com.example.cameravitals.core.FaceProfileMatcher
import com.example.cameravitals.core.MeasurementMode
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
    val isMeasuring: Boolean = false,
    val continuous: Boolean = false,
    val autoTrackEnabled: Boolean = true,
    val ispFaceDetected: Boolean = false,
    val useFrontCamera: Boolean = true,
    val hasBackFlash: Boolean = true,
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
    val snapshot: DualVitalsSnapshot? = null,
    val computeMs: Double = 0.0,
    val statusText: String = "Select Front/Back camera or connect USB thermal camera, then tap Start.",
    val history: List<SavedReading> = emptyList(),
    val lastExportMessage: String? = null,
    val benchmarkResult: BenchmarkSummary? = null
)

class VitalsViewModel(application: Application) : AndroidViewModel(application) {
    private val coordinator = VitalsSessionCoordinator()
    private val profileDb = SqliteProfileDatabase(application)
    private val thermalTracker = ThermalFaceTracker()
    private val tracePoints = ArrayList<TracePoint>(1200)
    private var savedThisRun = false
    private var initializedDefaultMode = false

    private var uprightTempBuf = FloatArray(Xtherm.PIXELS)
    private var lastThermalUpW = 0
    private var lastThermalUpH = 0
    private val thermalResetRequested = AtomicBoolean(false)

    @Volatile private var latestIspFaceRect: NormalizedRect? = null
    @Volatile private var latestIspFaceWallMs: Long = 0L
    @Volatile private var latestLiveFaceRgb32: FloatArray? = null
    @Volatile private var lastThermalFaceNorm: NormalizedRect? = null
    @Volatile private var lastThermalSessionDirPath: String? = null

    private var prevTorsoCyNorm: Double? = null
    private var prevTorsoTrackTsMs: Double? = null
    private var matchStreakId: String? = null
    private var matchStreakCount: Int = 0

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
            _uiState.update {
                it.copy(
                    profiles = all,
                    activeProfile = active,
                    profileSessions = sessions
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
        prevTorsoCyNorm = null
        prevTorsoTrackTsMs = null
        latestIspFaceRect = null
        latestIspFaceWallMs = 0L
        _uiState.update {
            if (it.mode == MeasurementMode.FINGER_PPG && useFront) return@update it
            it.copy(
                useFrontCamera = useFront,
                torchEnabled = if (useFront) false else it.torchEnabled,
                ispFaceDetected = false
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

    fun toggleHeroCardStyle() {
        _uiState.update { it.copy(immersiveHeroCard = !it.immersiveHeroCard) }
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
            latestIspFaceWallMs = System.currentTimeMillis()
        }
    }

    fun recentIspFaceOrNull(): NormalizedRect? {
        val ageMs = System.currentTimeMillis() - latestIspFaceWallMs
        return if (ageMs in 0..800L) latestIspFaceRect else null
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
        val currentlyRunning = _uiState.value.isMeasuring
        if (currentlyRunning) {
            val snap = _uiState.value.snapshot
            if (snap != null && snap.elapsedSec >= 8.0 && !savedThisRun) {
                savedThisRun = true
                persistSessionRecord(snap)
            }
            val savedDir = if (thermalRecorder.isRecording()) thermalRecorder.stopSession() else null
            if (savedDir != null) lastThermalSessionDirPath = savedDir.absolutePath
            _uiState.update {
                it.copy(
                    isMeasuring = false,
                    torchEnabled = false,
                    thermalRecording = thermalRecorder.getStats(),
                    lastExportMessage = savedDir?.let { d -> "Thermal raw saved: ${d.parentFile?.name}/${d.name}/" } ?: it.lastExportMessage,
                    statusText = "Measurement paused."
                )
            }
        } else {
            coordinator.reset()
            synchronized(tracePoints) { tracePoints.clear() }
            savedThisRun = false
            prevTorsoCyNorm = null
            prevTorsoTrackTsMs = null
            thermalResetRequested.set(true)
            lastThermalSessionDirPath = if (thermalRecorder.isRecording()) {
                thermalRecorder.getStats().sessionDirPath.takeIf { it.isNotBlank() }
            } else null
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
        if (payload.mode != state.mode) return
        if (state.mode == MeasurementMode.THERMAL_ONLY) return

        // Update Auto-Track Face -> Chest geometry during both preview and live capture
        if ((payload.mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR || payload.mode == MeasurementMode.RESPIRATORY_ONLY) &&
            state.autoTrackEnabled
        ) {
            val detected = payload.detectedFaceBox
            if (detected != null) {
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
                val tw = (2.5f * nextFace.w).coerceIn(0.40f, 0.88f)
                val th = (1.4f * nextFace.h).coerceIn(0.30f, 0.58f)
                val tx = (nextFace.x + nextFace.w * 0.5f - tw * 0.5f).coerceIn(0.04f, 0.96f - tw)
                val ty = maxOf(nextFace.y + nextFace.h * 0.92f, nextFace.y + nextFace.h + 0.03f)
                    .coerceAtMost(0.97f - th)
                val ispActive = recentIspFaceOrNull() != null
                _uiState.update {
                    it.copy(
                        faceRoi = nextFace,
                        torsoRoi = NormalizedRect(tx, ty, tw, th),
                        ispFaceDetected = ispActive
                    )
                }
            }
        }

        payload.facePatchRgb32?.let { patch ->
            latestLiveFaceRgb32 = patch
            if (!state.hasLiveFacePatch) {
                _uiState.update { it.copy(hasLiveFacePatch = true) }
            }
            if (!state.profileLocked && state.profiles.size > 1) {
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
                var motionGated = false
                val prevCy = prevTorsoCyNorm
                val prevTs = prevTorsoTrackTsMs
                if (prevCy != null && prevTs != null && payload.timestampMs > prevTs + 1.0) {
                    val dCy = torsoCy - prevCy
                    boxDyPatchPx = (dCy / usedTorso.h.coerceAtLeast(0.05f)) * VitalsConstants.DEFAULT_TORSO_HEIGHT
                    val dtSec = (payload.timestampMs - prevTs) / 1000.0
                    motionGated = abs(dCy) / dtSec > 0.09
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
            }
            MeasurementMode.THERMAL_ONLY -> Unit
        }

        val computeMs = (System.nanoTime() - t0) / 1_000_000.0
        publishSnapshot(computeMs)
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
            coordinator.pushThermalSample(
                timestampMs = frame.timestampMs.toDouble(),
                roiMeanTempC = roiMeanC,
                refMeanTempC = refMeanC,
                minTempC = frame.minTempC.toDouble(),
                maxTempC = frame.maxTempC.toDouble(),
                motionGated = motionGated
            )
            val thermalComputeMs = (System.nanoTime() - t0) / 1_000_000.0
            if (state.mode == MeasurementMode.THERMAL_ONLY) {
                publishSnapshot(thermalComputeMs)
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
                rgbFaceBox = if (latestState.mode == MeasurementMode.THERMAL_ONLY) null else latestState.faceRoi
            )
            _uiState.update { it.copy(thermalRecording = thermalRecorder.getStats()) }
        }
    }

    private fun publishSnapshot(computeMs: Double) {
        val state = _uiState.value
        val snap = coordinator.snapshot(forceRecompute = false)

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

        if (snap.progress >= 1.0 && !savedThisRun) {
            savedThisRun = true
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
                nextStatus = "30-second capture complete."
                if (thermalRecorder.isRecording()) {
                    val stoppedDir = thermalRecorder.stopSession()
                    if (stoppedDir != null) lastThermalSessionDirPath = stoppedDir.absolutePath
                }
            }
            persistSessionRecord(snap)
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
                _uiState.update {
                    if (it.profileLocked) it
                    else it.copy(
                        activeProfile = target,
                        profileMatchConfidence = matched.score,
                        profileSessions = sessions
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

    fun selectProfile(profile: PersonProfile, lock: Boolean = true) {
        matchStreakId = null
        matchStreakCount = 0
        viewModelScope.launch(Dispatchers.IO) {
            val filterId = if (_uiState.value.showAllProfilesHistory) null else profile.id
            val sessions = profileDb.listSessions(filterId, limit = 150)
            _uiState.update {
                it.copy(
                    activeProfile = profile,
                    profileLocked = lock,
                    profileMatchConfidence = null,
                    profileSessions = sessions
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
            _uiState.update {
                it.copy(
                    profiles = all,
                    activeProfile = profile,
                    profileLocked = true,
                    profileMatchConfidence = 1.0,
                    profileSessions = sessions,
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
            _uiState.update {
                it.copy(
                    profiles = all,
                    activeProfile = profile,
                    profileLocked = true,
                    profileMatchConfidence = 1.0,
                    profileSessions = sessions,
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
            _uiState.update {
                it.copy(
                    profiles = all,
                    activeProfile = nextActive,
                    profileSessions = sessions,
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
