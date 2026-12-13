package com.example.cameravitals.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.net.Uri
import android.util.Log
import android.util.Range
import android.util.Size
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ConcurrentCamera
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.cameravitals.VitalsUiState
import com.example.cameravitals.VitalsViewModel
import com.example.cameravitals.camera.Camera2FaceMapper
import com.example.cameravitals.camera.CameraFpsSelector
import com.example.cameravitals.camera.CameraVitalsAnalyzer
import com.example.cameravitals.camera.FillCenterViewportMapper
import com.example.cameravitals.camera.MediaPipeFacePoseDetector
import com.example.cameravitals.camera.NormalizedRect
import com.example.cameravitals.core.BreakAdvisorSnapshot
import com.example.cameravitals.core.BreakCoachStatus
import com.example.cameravitals.core.BreathPhase
import com.example.cameravitals.core.HeadPoseMath
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.PersonVitalsSnapshot
import com.example.cameravitals.core.SignalQualityLevel
import com.example.cameravitals.core.TrackedBox
import com.example.cameravitals.data.ProfileSlugHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

private val AppBg = Color(0xFFF3F5F9)
private val CardBg = Color(0xFFFFFFFF)
private val CardBorder = Color(0xFFEAECEF)
private val SoftPillBg = Color(0xFFF3F4F6)
private val InkPrimary = Color(0xFF181411)
private val MutedText = Color(0xFF6B7280)
private val EspressoPill = Color(0xFF4A372B)
private val EspressoDeep = Color(0xFF2B1F18)
private val ThermalGoldTop = Color(0xFFC97A0C)
private val ThermalGoldBot = Color(0xFF8E4C04)
private val MultiPersonPalette = listOf(
    Color(0xFF0284C7),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFEC4899)
)

@Composable
fun VitalsScreen(
    state: VitalsUiState,
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit,
    viewModel: VitalsViewModel
) {
    val context = LocalContext.current
    var showEnrollDialog by remember { mutableStateOf(false) }
    var showDbDialog by remember { mutableStateOf(false) }
    var enrollName by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val targetName = enrollName.trim().ifEmpty { "Subject ${state.profiles.size}" }
            val bmp = decodeSampledBitmapFromUri(context, uri, maxDim = 512)
            if (bmp != null) {
                viewModel.enrollPhotoProfile(targetName, bmp)
                showEnrollDialog = false
                enrollName = ""
            }
        }
    }

    LaunchedEffect(hasCameraPermission, state.mode) {
        if (hasCameraPermission || state.mode == MeasurementMode.THERMAL_ONLY) {
            viewModel.autoStartIfNeeded()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (state.fullScreenCapture && (hasCameraPermission || state.mode == MeasurementMode.THERMAL_ONLY)) Color(0xFF14171C) else AppBg)
    ) {
        if (!hasCameraPermission && state.mode != MeasurementMode.THERMAL_ONLY) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardBg),
                    border = BorderStroke(1.dp, CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Camera Permission Needed", color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            "Camera Vitals computes finger PPG, facial rPPG, chest motion, and USB thermal airflow locally without uploading video.",
                            color = MutedText,
                            fontSize = 13.sp
                        )
                        Button(
                            onClick = onRequestPermission,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = EspressoPill, contentColor = Color.White)
                        ) {
                            Text("Grant Camera Access")
                        }
                    }
                }
            }
        } else if (state.fullScreenCapture) {
            FullScreenCaptureView(
                state = state,
                viewModel = viewModel,
                onOpenEnroll = { showEnrollDialog = true },
                onOpenDb = { showDbDialog = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppBg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                val isTablet = maxWidth >= 600.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardBg)
                            .border(1.dp, CardBorder)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Camera Vitals + Thermal",
                                color = InkPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Wellness & Research Only • 100% On-Device",
                                color = MutedText,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.setFullScreenCapture(true) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, EspressoPill),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = EspressoPill,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("Full Screen", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = viewModel::toggleHeroCardStyle,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SoftPillBg,
                                contentColor = InkPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(
                                text = if (state.immersiveHeroCard) "Overlay" else "Framed",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (isTablet) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CameraPane(
                                state = state,
                                viewModel = viewModel,
                                compact = false,
                                onOpenEnroll = { showEnrollDialog = true },
                                onOpenDb = { showDbDialog = true },
                                modifier = Modifier
                                    .weight(1.18f)
                                    .fillMaxHeight()
                            )
                            MetricsPane(
                                state = state,
                                viewModel = viewModel,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CameraPane(
                                state = state,
                                viewModel = viewModel,
                                compact = true,
                                onOpenEnroll = { showEnrollDialog = true },
                                onOpenDb = { showDbDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                            MetricsPane(
                                state = state,
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        if (showEnrollDialog) {
            AlertDialog(
                onDismissRequest = { showEnrollDialog = false },
                containerColor = CardBg,
                titleContentColor = InkPrimary,
                textContentColor = InkPrimary,
                title = { Text("Enroll Person Profile", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Save a 96-D illumination-invariant face profile locally (100% on-device SQLite DB). Use the live camera preview or upload a photo.",
                            color = MutedText,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = enrollName,
                            onValueChange = { enrollName = it },
                            singleLine = true,
                            label = { Text("Person name") },
                            placeholder = { Text("e.g. Subject A") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val target = enrollName.trim().ifEmpty { "Subject ${state.profiles.size}" }
                                    viewModel.enrollLiveProfile(target)
                                    showEnrollDialog = false
                                    enrollName = ""
                                },
                                enabled = state.hasLiveFacePatch,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = EspressoPill, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Capture Live", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { photoPicker.launch("image/*") },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Pick Photo", color = InkPrimary, fontSize = 12.sp)
                            }
                        }
                        if (!state.hasLiveFacePatch) {
                            Text(
                                "Switch to Dual HR+RR or Chest RR facing a subject to enable Capture Live, or pick any gallery face photo.",
                                color = ThermalAmber,
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showEnrollDialog = false }) {
                        Text("Close", color = MutedText)
                    }
                }
            )
        }

        if (showDbDialog) {
            val dbTimeFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
            AlertDialog(
                onDismissRequest = { showDbDialog = false },
                containerColor = CardBg,
                titleContentColor = InkPrimary,
                textContentColor = InkPrimary,
                title = { Text("On-Device Person Vitals DB", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = state.showAllProfilesHistory,
                                shape = CircleShape,
                                onClick = { viewModel.toggleAllProfilesHistory(!state.showAllProfilesHistory) },
                                label = { Text("All People", fontSize = 11.sp) }
                            )
                            state.profiles.forEach { prof ->
                                val isSelected = !state.showAllProfilesHistory && state.activeProfile?.id == prof.id
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FilterChip(
                                        selected = isSelected,
                                        shape = CircleShape,
                                        onClick = {
                                            viewModel.toggleAllProfilesHistory(false)
                                            viewModel.selectProfile(prof, lock = true)
                                        },
                                        label = { Text(prof.name, fontSize = 11.sp) }
                                    )
                                    if (prof.id != ProfileSlugHelper.DEFAULT_PROFILE_ID) {
                                        IconButton(
                                            onClick = { viewModel.deleteProfile(prof.id) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete ${prof.name}",
                                                tint = HrRose,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.profileSessions.isEmpty()) {
                            Text("No sessions logged yet.", color = MutedText, fontSize = 12.sp)
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.profileSessions.forEach { s ->
                                    val vitalsStr = buildList {
                                        s.hrBpm?.let { add("HR ${"%.1f".format(it)}") }
                                        s.rgbRrBrMin?.let { add("RGB ${"%.1f".format(it)} (${s.rgbBreathCount}b)") }
                                        s.thermalRrBrMin?.let { add("Thm ${"%.1f".format(it)} (${s.thermalBreathCount}b)") }
                                    }.joinToString(" • ").ifEmpty { "No vitals lock" }
                                    Text(
                                        text = "${dbTimeFmt.format(Date(s.timestampMs))} • ${s.profileName} [${s.mode}]\n$vitalsStr",
                                        color = InkPrimary,
                                        fontSize = 11.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(SoftPillBg, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = viewModel::exportActiveProfileHistoryCsv) {
                        Text("Export CSV", color = RrEmerald, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDbDialog = false }) {
                        Text("Close", color = MutedText)
                    }
                }
            )
        }
    }
}

@Composable
private fun FullScreenCaptureView(
    state: VitalsUiState,
    viewModel: VitalsViewModel,
    onOpenEnroll: () -> Unit,
    onOpenDb: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thermalLive = state.thermalSnapshot.previewBitmap != null
    val isThermalWarm = state.mode == MeasurementMode.THERMAL_ONLY || thermalLive
    val scrimTop = if (isThermalWarm) ThermalGoldTop else EspressoPill
    val scrimBot = if (isThermalWarm) ThermalGoldBot else EspressoDeep
    val snap = state.snapshot
    val hr = snap?.heartRate
    val rr = snap?.respRate
    val thermalRr = snap?.thermalRespRate

    var showProfileMenu by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }

    val heroModeTitle = when (state.mode) {
        MeasurementMode.FINGER_PPG -> if (thermalLive) "Finger PPG (HR) + Thermal RR" else "Contact Finger PPG"
        MeasurementMode.DUAL_WEBCAM_RPPG_RR -> if (state.useFrontCamera) "Dual Front (HR + RR)" else "Dual Back (HR + RR)"
        MeasurementMode.RESPIRATORY_ONLY -> "Chest Respiratory Rate"
        MeasurementMode.THERMAL_ONLY -> "Thermal Airflow RR"
        MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR -> "Dual-Cam (Back PPG + Front RR)"
    }
    val fpsVal = listOfNotNull(hr?.effectiveFps, rr?.effectiveFps, thermalRr?.effectiveFps).maxOrNull() ?: 0.0
    val timingPill = if (snap != null) {
        "${"%.0f".format(fpsVal)} FPS • ${"%.0f".format(snap.elapsedSec)}/${snap.targetDurationSec.toInt()}s"
    } else {
        "AUTO READY"
    }

    val frostedBg = Color(0x8E12100F)
    val frostedBorder = Color(0x38FFFFFF)
    val thermalInMain = (state.mode == MeasurementMode.THERMAL_ONLY) ||
        (thermalLive && ((state.mode == MeasurementMode.FINGER_PPG) != state.thermalAsMainStage))
    val cameraInPip = thermalLive && state.mode != MeasurementMode.THERMAL_ONLY && thermalInMain

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF14171C))) {
        // Layer 1 & 3: Edge-to-edge full-screen stage + persistent Corner PiP (tap-to-swap)
        if (state.mode == MeasurementMode.THERMAL_ONLY) {
            ThermalStageView(
                state = state,
                onDragThermal = viewModel::updateThermalRoiCenter,
                onConnectClick = viewModel::connectOrDisconnectThermal,
                modifier = Modifier.fillMaxSize().zIndex(0f)
            )
        } else {
            val camMod = if (cameraInPip) {
                Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 56.dp, end = 12.dp)
                    .width(114.dp)
                    .height(152.dp)
                    .zIndex(3f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF14171C))
                    .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
            } else {
                Modifier.fillMaxSize().zIndex(0f)
            }
            Box(modifier = camMod) {
                CameraPreviewAndAnalyzer(
                    useFrontCamera = state.useFrontCamera,
                    torchEnabled = state.torchEnabled,
                    state = state,
                    viewModel = viewModel
                )
                if (!cameraInPip) {
                    RoiOverlayCanvas(
                        state = state,
                        onDragFace = viewModel::updateFaceRoiCenter,
                        onDragTorso = viewModel::updateTorsoRoiCenter
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(onClick = viewModel::toggleThermalMainStage)
                    ) {
                        Text(
                            text = if (state.mode == MeasurementMode.FINGER_PPG) "PPG • Tap" else "Cam • Tap",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 6.dp)
                                .background(Color(0x9912100F), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (thermalLive) {
                if (thermalInMain) {
                    ThermalStageView(
                        state = state,
                        onDragThermal = viewModel::updateThermalRoiCenter,
                        onConnectClick = viewModel::connectOrDisconnectThermal,
                        modifier = Modifier.fillMaxSize().zIndex(1f)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(top = 56.dp, end = 12.dp)
                            .width(114.dp)
                            .height(152.dp)
                            .zIndex(3f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF1B0D2E))
                            .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
                    ) {
                        ThermalStageView(
                            state = state,
                            onDragThermal = viewModel::updateThermalRoiCenter,
                            onConnectClick = viewModel::connectOrDisconnectThermal,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = "Swap ⇄",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                                .background(Color(0xAA12100F), CircleShape)
                                .clickable(onClick = viewModel::toggleThermalMainStage)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Layer 2: Top translucent floating controls bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .zIndex(4f)
                .background(Brush.verticalGradient(listOf(Color(0x9E000000), Color.Transparent)))
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box {
                val activeProf = state.activeProfile
                val lockTag = when {
                    state.profileLocked -> "Lock"
                    state.profileMatchConfidence != null -> "${(state.profileMatchConfidence * 100).toInt()}%"
                    else -> "Auto"
                }
                Row(
                    modifier = Modifier
                        .background(frostedBg, CircleShape)
                        .border(1.dp, frostedBorder, CircleShape)
                        .clickable { showProfileMenu = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(if (state.isMeasuring) Color(0xFF34D399) else ThermalAmber, CircleShape)
                    )
                    Text(
                        text = "${activeProf?.name ?: ProfileSlugHelper.DEFAULT_PROFILE_NAME} ▾ • $lockTag",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DropdownMenu(
                    expanded = showProfileMenu,
                    onDismissRequest = { showProfileMenu = false }
                ) {
                    state.profiles.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(if (p.id == activeProf?.id) "✓ ${p.name}" else p.name, fontSize = 13.sp) },
                            onClick = {
                                viewModel.selectProfile(p, lock = true)
                                showProfileMenu = false
                            }
                        )
                    }
                    if (state.profileLocked) {
                        DropdownMenuItem(
                            text = { Text("Enable Auto-Match", fontSize = 13.sp) },
                            onClick = {
                                viewModel.unlockAutoProfile()
                                showProfileMenu = false
                            }
                        )
                    }
                }
            }

            Text(
                text = "+ Enroll",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(frostedBg, CircleShape)
                    .border(1.dp, frostedBorder, CircleShape)
                    .clickable(onClick = onOpenEnroll)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )

            Spacer(Modifier.weight(1f))

            Text(
                text = if (state.thermalSnapshot.isStreaming) {
                    "${"%.1f".format(state.thermalSnapshot.centerTempC)}°C"
                } else {
                    "Thermal"
                },
                color = if (state.thermalSnapshot.isStreaming) Color(0xFFFCD34D) else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(frostedBg, CircleShape)
                    .border(1.dp, frostedBorder, CircleShape)
                    .clickable(onClick = viewModel::connectOrDisconnectThermal)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )

            Text(
                text = "Charts",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(frostedBg, CircleShape)
                    .border(1.dp, frostedBorder, CircleShape)
                    .clickable { viewModel.setFullScreenCapture(false) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        // Layer 4: Option A Progressive Scrim + Overlaid Frosted Metrics + Sparkline + Pure White CTA
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(4f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, scrimTop.copy(alpha = 0.90f))))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(scrimTop.copy(alpha = 0.90f), scrimBot)))
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val bc = state.breakCoach
                if (bc.status == BreakCoachStatus.SUGGESTED) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xB8181411))
                            .border(1.dp, Color(0x99FBBF24), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = bc.headline,
                            color = Color(0xFFFCD34D),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = bc.detail,
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OverlayTagPill(
                                text = "60s Pacer",
                                highlighted = true,
                                onClick = { viewModel.startBreakPacer() }
                            )
                            OverlayTagPill(
                                text = "Snooze 10m",
                                highlighted = false,
                                onClick = { viewModel.snoozeBreakSuggestion() }
                            )
                            OverlayTagPill(
                                text = "Dismiss",
                                highlighted = false,
                                onClick = { viewModel.dismissBreakSuggestion() }
                            )
                        }
                    }
                } else if (bc.pacer.active) {
                    val pacer = bc.pacer
                    val remSec = kotlin.math.max(0, kotlin.math.ceil(pacer.totalSec - pacer.elapsedSec).toInt())
                    val livePhase = (state.snapshot?.thermalRespRate?.breathPhase ?: state.snapshot?.respRate?.breathPhase ?: BreathPhase.IDLE)
                    val prog = pacer.phaseProgress.toFloat().coerceIn(0f, 1f)
                    val radiusScale = if (pacer.targetPhase == BreathPhase.EXHALE) 1.0f - 0.35f * prog else 0.65f + 0.35f * prog
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xBD0C4A6E))
                            .border(1.dp, if (pacer.phaseMatched) Color(0xFF34D399) else Color(0x8838BDF8), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = (size.minDimension * 0.48f) * radiusScale
                                val ringCol = if (pacer.phaseMatched) Color(0xFF34D399) else Color(0xFF38BDF8)
                                drawCircle(color = ringCol.copy(alpha = 0.25f), radius = r)
                                drawCircle(color = ringCol, radius = r, style = Stroke(width = 3f))
                            }
                            Text("${remSec}s", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = pacer.promptText,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Sync ${(pacer.syncRatio * 100.0).toInt()}% • Live: ${formatBreathPhase(livePhase)}",
                                color = if (pacer.phaseMatched) Color(0xFF6EE7B7) else Color(0xFFBAE6FD),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OverlayTagPill(
                            text = "End Pacer",
                            highlighted = true,
                            onClick = { viewModel.stopBreakPacer() }
                        )
                    }
                }

                if (state.trackedPeople.size >= 2) {
                    GroupVitalsStrip(people = state.trackedPeople)
                }

                // Frosted Overlaid Live KPI Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.mode != MeasurementMode.THERMAL_ONLY && state.mode != MeasurementMode.RESPIRATORY_ONLY) {
                        OverlayGlassMetricTile(
                            title = "Heart Rate",
                            quality = hr?.qualityLevel,
                            value = if (hr != null && hr.bpm > 0.0) "${"%.1f".format(hr.bpm)}" else "--",
                            unit = "BPM",
                            valueColor = Color(0xFFFDA4AF),
                            subtitle = if (hr != null) "SQI ${(hr.confidenceSqi * 100).toInt()}% • ${"%.1f".format(hr.snrDb)} dB" else "Auto-measuring...",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (state.mode != MeasurementMode.THERMAL_ONLY && state.mode != MeasurementMode.FINGER_PPG) {
                        OverlayGlassMetricTile(
                            title = "RGB Chest RR",
                            quality = rr?.qualityLevel,
                            value = if (rr != null && rr.breathsPerMin > 0.0) "${"%.1f".format(rr.breathsPerMin)}" else "--",
                            unit = "br/m",
                            valueColor = Color(0xFF6EE7B7),
                            subtitle = if (rr != null) {
                                "${rr.breathCount} breaths • ${formatBreathPhase(rr.breathPhase)} • ${(rr.confidenceSqi * 100).toInt()}%"
                            } else "Auto-tracking...",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (state.mode == MeasurementMode.THERMAL_ONLY || thermalLive) {
                        val deltaTxt = snap?.rrAgreementDeltaBrMin?.let { " • Δ${"%.1f".format(it)}" } ?: ""
                        OverlayGlassMetricTile(
                            title = "Thermal RR",
                            quality = thermalRr?.qualityLevel,
                            value = if (thermalRr != null && thermalRr.breathsPerMin > 0.0) "${"%.1f".format(thermalRr.breathsPerMin)}" else "--",
                            unit = "br/m",
                            valueColor = Color(0xFFFCD34D),
                            subtitle = if (thermalRr != null) {
                                "${thermalRr.breathCount}b • ${formatBreathPhase(thermalRr.breathPhase)}$deltaTxt"
                            } else "${"%.1f".format(state.thermalSnapshot.centerTempC)}°C • Waiting",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Compact Live Waveform Sparkline
                VitalsWaveformCanvas(
                    hrWave = hr?.waveform ?: FloatArray(0),
                    rrWave = rr?.regionWaveforms?.firstOrNull() ?: FloatArray(0),
                    thermalWave = thermalRr?.waveform ?: FloatArray(0),
                    height = 38.dp,
                    darkTranslucent = true
                )

                HeroModeDots(
                    activeMode = state.mode,
                    activeColor = Color.White,
                    inactiveColor = Color.White.copy(alpha = 0.42f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = heroModeTitle,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = timingPill,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(Color(0x99181411), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Frosted Action Pills Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        OverlayTagPill(
                            text = "Mode ▾",
                            highlighted = true,
                            onClick = { showModeMenu = true }
                        )
                        DropdownMenu(
                            expanded = showModeMenu,
                            onDismissRequest = { showModeMenu = false }
                        ) {
                            val modeItems = buildList {
                                add(MeasurementMode.DUAL_WEBCAM_RPPG_RR to "Dual HR + RR")
                                add(MeasurementMode.RESPIRATORY_ONLY to "Chest RR Only")
                                add(MeasurementMode.FINGER_PPG to "Finger PPG (+ Thermal)")
                                if (state.hasConcurrentCameras) {
                                    add(MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR to "Back PPG + Front RR")
                                }
                                add(MeasurementMode.THERMAL_ONLY to "Thermal Airflow RR")
                            }
                            modeItems.forEach { (m, label) ->
                                DropdownMenuItem(
                                    text = { Text(if (m == state.mode) "✓ $label" else label, fontSize = 13.sp) },
                                    onClick = {
                                        viewModel.selectMode(m)
                                        showModeMenu = false
                                    }
                                )
                            }
                        }
                    }

                    if (state.mode != MeasurementMode.FINGER_PPG) {
                        OverlayTagPill(
                            text = if (state.autoTrackEnabled) "Auto-Track: On" else "Manual ROI",
                            highlighted = state.autoTrackEnabled,
                            onClick = { viewModel.setAutoTrack(!state.autoTrackEnabled) }
                        )
                        state.headPose?.let { hp ->
                            val y = "%.0f".format(hp.yawDeg)
                            val p = "%.0f".format(hp.pitchDeg)
                            val r = "%.0f".format(hp.rollDeg)
                            val cheekTag = when (hp.activeCheek) {
                                "LEFT_CHEEK" -> "L-Cheek"
                                "RIGHT_CHEEK" -> "R-Cheek"
                                else -> "Center"
                            }
                            OverlayTagPill(
                                text = if (hp.motionGated) {
                                    "Pose Y${y}° P${p}° R${r}° • GATED"
                                } else {
                                    "Pose Y${y}° P${p}° R${r}° • $cheekTag"
                                },
                                highlighted = !hp.motionGated,
                                onClick = {}
                            )
                        }
                    }

                    if (state.mode != MeasurementMode.THERMAL_ONLY &&
                        state.mode != MeasurementMode.FINGER_PPG &&
                        state.mode != MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR
                    ) {
                        OverlayTagPill(
                            text = if (state.useFrontCamera) "Flip -> Back" else "Flip -> Front",
                            highlighted = false,
                            onClick = viewModel::toggleCameraLens
                        )
                    }

                    if ((!state.useFrontCamera || state.mode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR) &&
                        state.hasBackFlash && state.mode != MeasurementMode.THERMAL_ONLY
                    ) {
                        OverlayTagPill(
                            text = if (state.torchEnabled) "Flash: On" else "Flash: Off",
                            highlighted = state.torchEnabled,
                            onClick = viewModel::toggleTorch
                        )
                    }

                    OverlayTagPill(
                        text = if (state.thermalRecording.isRecording) "REC ${state.thermalRecording.framesSaved} .raw" else "Save .raw",
                        highlighted = state.thermalRecording.isRecording,
                        onClick = viewModel::toggleThermalRecording
                    )

                    OverlayTagPill(
                        text = "DB (${state.profileSessions.size})",
                        highlighted = false,
                        onClick = onOpenDb
                    )

                    OverlayTagPill(
                        text = if (state.lowCpuDeskMode) "Low-CPU: On" else "Low-CPU: Off",
                        highlighted = state.lowCpuDeskMode,
                        onClick = viewModel::toggleLowCpuDeskMode
                    )

                    OverlayTagPill(
                        text = if (state.continuous) "Loop: On" else "30s Stop",
                        highlighted = state.continuous,
                        onClick = { viewModel.setContinuous(!state.continuous) }
                    )
                }

                LinearProgressIndicator(
                    progress = { (state.snapshot?.progress ?: 0.0).toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.24f)
                )

                Button(
                    onClick = viewModel::startOrStopMeasurement,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = InkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = if (state.isMeasuring) "Pause Auto-Capture" else "Resume Capture",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayGlassMetricTile(
    title: String,
    quality: SignalQualityLevel?,
    value: String,
    unit: String,
    valueColor: Color,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val qColor = when (quality) {
        SignalQualityLevel.GOOD -> Color(0xFF6EE7B7)
        SignalQualityLevel.FAIR -> Color(0xFFFCD34D)
        SignalQualityLevel.POOR -> Color(0xFFFDA4AF)
        null -> Color.White.copy(alpha = 0.65f)
    }
    Column(
        modifier = modifier
            .background(Color(0x6B181411), RoundedCornerShape(18.dp))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = Color.White.copy(alpha = 0.80f), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(quality?.name ?: "LIVE", color = qColor, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, color = valueColor, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(3.dp))
            Text(unit, color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 3.dp))
        }
        Text(
            text = subtitle,
            color = Color.White.copy(alpha = 0.90f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OverlayTagPill(
    text: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(if (highlighted) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.18f), CircleShape)
            .border(1.dp, if (highlighted) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

@Composable
private fun CameraPane(
    state: VitalsUiState,
    viewModel: VitalsViewModel,
    compact: Boolean,
    onOpenEnroll: () -> Unit,
    onOpenDb: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thermalLive = state.thermalSnapshot.previewBitmap != null
    var showProfileMenu by remember { mutableStateOf(false) }

    val activeProfile = state.activeProfile
    val avatarBitmap = remember(activeProfile?.avatarPath) {
        activeProfile?.avatarPath?.let { path ->
            runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Card 1: Clean Framed White Controls Card (Profile Bar + Modes + Sensors)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Row 0: On-Device Multi-Person Profile Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SoftPillBg, RoundedCornerShape(16.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE5E7EB))
                            .border(1.5.dp, EspressoPill, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap.asImageBitmap(),
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = EspressoPill,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Box {
                        Text(
                            text = "${activeProfile?.name ?: ProfileSlugHelper.DEFAULT_PROFILE_NAME} ▾",
                            color = InkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clickable { showProfileMenu = true }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                        DropdownMenu(
                            expanded = showProfileMenu,
                            onDismissRequest = { showProfileMenu = false }
                        ) {
                            state.profiles.forEach { p ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (p.id == activeProfile?.id) "✓ ${p.name}" else p.name,
                                            fontSize = 13.sp
                                        )
                                    },
                                    onClick = {
                                        viewModel.selectProfile(p, lock = true)
                                        showProfileMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .background(
                                if (state.profileLocked) EspressoPill else Color(0xFFECFDF5),
                                CircleShape
                            )
                            .clickable {
                                if (state.profileLocked) {
                                    viewModel.unlockAutoProfile()
                                } else if (activeProfile != null) {
                                    viewModel.selectProfile(activeProfile, lock = true)
                                }
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            if (state.profileLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = null,
                            tint = if (state.profileLocked) Color.White else RrEmerald,
                            modifier = Modifier.size(11.dp)
                        )
                        val matchText = when {
                            state.profileLocked -> "Locked"
                            state.profileMatchConfidence != null -> "Auto ${(state.profileMatchConfidence * 100).toInt()}%"
                            else -> "Auto"
                        }
                        Text(
                            matchText,
                            color = if (state.profileLocked) Color.White else Color(0xFF047857),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    OutlinedButton(
                        onClick = onOpenEnroll,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CardBg,
                            contentColor = InkPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Enroll", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onOpenDb,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CardBg,
                            contentColor = InkPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("DB (${state.profileSessions.size})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Row 1: Measurement Mode Pill Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModeChip("Finger PPG", MeasurementMode.FINGER_PPG, state.mode, viewModel::selectMode)
                    ModeChip("Dual HR+RR", MeasurementMode.DUAL_WEBCAM_RPPG_RR, state.mode, viewModel::selectMode)
                    ModeChip("Chest RR", MeasurementMode.RESPIRATORY_ONLY, state.mode, viewModel::selectMode)
                    if (state.hasConcurrentCameras) {
                        ModeChip("Back PPG+Front RR", MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR, state.mode, viewModel::selectMode)
                    }
                    ModeChip("Thermal RR", MeasurementMode.THERMAL_ONLY, state.mode, viewModel::selectMode)
                }

                // Row 2: Explicit Front/Back Camera Facing + USB Thermal + Orientation + Raw Save
                val pillColors = FilterChipDefaults.filterChipColors(
                    containerColor = SoftPillBg,
                    labelColor = InkPrimary,
                    selectedContainerColor = EspressoPill,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.mode != MeasurementMode.THERMAL_ONLY) {
                        FilterChip(
                            selected = state.useFrontCamera,
                            enabled = state.mode != MeasurementMode.FINGER_PPG &&
                                state.mode != MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR,
                            shape = CircleShape,
                            colors = pillColors,
                            onClick = { viewModel.setCameraFacing(true) },
                            label = { Text("Front Cam", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = !state.useFrontCamera,
                            enabled = state.mode != MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR,
                            shape = CircleShape,
                            colors = pillColors,
                            onClick = { viewModel.setCameraFacing(false) },
                            label = { Text("Back Cam", fontSize = 11.sp) }
                        )
                    }

                    if ((!state.useFrontCamera || state.mode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR) &&
                        state.hasBackFlash && state.mode != MeasurementMode.THERMAL_ONLY
                    ) {
                        IconButton(onClick = viewModel::toggleTorch, modifier = Modifier.size(32.dp)) {
                            Icon(
                                if (state.torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "Toggle flash",
                                tint = if (state.torchEnabled) ThermalAmber else MutedText
                            )
                        }
                    }

                    FilterChip(
                        selected = state.thermalSnapshot.isStreaming,
                        shape = CircleShape,
                        colors = pillColors,
                        onClick = viewModel::connectOrDisconnectThermal,
                        leadingIcon = {
                            Icon(
                                Icons.Default.Thermostat,
                                contentDescription = null,
                                tint = if (state.thermalSnapshot.isStreaming) Color.White else ThermalAmber,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Text(
                                if (state.thermalSnapshot.isStreaming) {
                                    "${"%.1f".format(state.thermalSnapshot.centerTempC)}°C"
                                } else {
                                    "USB Thermal"
                                },
                                fontSize = 11.sp
                            )
                        }
                    )

                    if (state.thermalSnapshot.isStreaming) {
                        IconButton(onClick = viewModel::rotateThermal90, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate thermal 90°", tint = ThermalAmber)
                        }
                        IconButton(onClick = viewModel::toggleThermalMirror, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Flip,
                                contentDescription = "Flip thermal",
                                tint = if (state.thermalMirrorH) FaceCyan else MutedText
                            )
                        }
                    }

                    Button(
                        onClick = viewModel::toggleThermalRecording,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.thermalRecording.isRecording) Color(0xFFBE123C) else EspressoPill,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            if (state.thermalRecording.isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                            contentDescription = null,
                            tint = if (state.thermalRecording.isRecording) Color.White else Color(0xFFFDA4AF),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (state.thermalRecording.isRecording) {
                                "REC ${state.thermalRecording.framesSaved}"
                            } else {
                                "Save .raw"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Card 2: Pinterest Dual-Archetype Hero Card (Overlay Hero vs Framed White)
        val isOverlay = state.immersiveHeroCard
        val isThermalWarm = state.mode == MeasurementMode.THERMAL_ONLY || thermalLive
        val scrimTop = if (isThermalWarm) ThermalGoldTop else EspressoPill
        val scrimBot = if (isThermalWarm) ThermalGoldBot else EspressoDeep
        val stageHeightMod = if (compact) Modifier.height(215.dp) else Modifier.aspectRatio(4f / 3f)
        val heroModeTitle = when (state.mode) {
            MeasurementMode.FINGER_PPG -> if (thermalLive) "Finger PPG (HR) + Thermal RR" else "Contact Finger PPG"
            MeasurementMode.DUAL_WEBCAM_RPPG_RR -> "Dual Front/Back (HR + RR)"
            MeasurementMode.RESPIRATORY_ONLY -> "Torso Respiratory Rate"
            MeasurementMode.THERMAL_ONLY -> "Thermal Airflow RR"
            MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR -> "Dual-Cam (Back PPG + Front RR)"
        }
        val heroBadgeText = state.snapshot?.let { snap ->
            val fps = listOfNotNull(
                snap.heartRate?.effectiveFps,
                snap.respRate?.effectiveFps,
                snap.thermalRespRate?.effectiveFps
            ).maxOrNull() ?: 0.0
            "${"%.1f".format(fps)} FPS • ${"%.0f".format(snap.elapsedSec)}s"
        } ?: if (state.thermalSnapshot.isStreaming) {
            "${"%.1f".format(state.thermalSnapshot.centerTempC)}°C"
        } else {
            "30s"
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = if (isOverlay) scrimBot else CardBg),
            border = BorderStroke(1.dp, if (isOverlay) Color(0x1F181411) else CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isOverlay) 0.dp else 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(stageHeightMod)
                        .clip(if (isOverlay) RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) else RoundedCornerShape(18.dp))
                        .background(Color(0xFF14171C))
                        .then(if (isOverlay) Modifier else Modifier.border(1.dp, CardBorder, RoundedCornerShape(18.dp))),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        state.mode == MeasurementMode.THERMAL_ONLY -> {
                            ThermalStageView(
                                state = state,
                                onDragThermal = viewModel::updateThermalRoiCenter,
                                onConnectClick = viewModel::connectOrDisconnectThermal,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        thermalLive -> {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    CameraPreviewAndAnalyzer(
                                        useFrontCamera = state.useFrontCamera,
                                        torchEnabled = state.torchEnabled,
                                        state = state,
                                        viewModel = viewModel
                                    )
                                    RoiOverlayCanvas(
                                        state = state,
                                        onDragFace = viewModel::updateFaceRoiCenter,
                                        onDragTorso = viewModel::updateTorsoRoiCenter
                                    )
                                }
                                ThermalStageView(
                                    state = state,
                                    onDragThermal = viewModel::updateThermalRoiCenter,
                                    onConnectClick = viewModel::connectOrDisconnectThermal,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                        else -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                CameraPreviewAndAnalyzer(
                                    useFrontCamera = state.useFrontCamera,
                                    torchEnabled = state.torchEnabled,
                                    state = state,
                                    viewModel = viewModel
                                )
                                RoiOverlayCanvas(
                                    state = state,
                                    onDragFace = viewModel::updateFaceRoiCenter,
                                    onDragTorso = viewModel::updateTorsoRoiCenter
                                )
                            }
                        }
                    }

                    if (isOverlay) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, scrimTop))),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            HeroModeDots(
                                activeMode = state.mode,
                                activeColor = Color.White,
                                inactiveColor = Color.White.copy(alpha = 0.42f),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isOverlay) {
                                Modifier
                                    .background(Brush.verticalGradient(listOf(scrimTop, scrimBot)))
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            } else {
                                Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 2.dp)
                            }
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isOverlay) {
                        HeroModeDots(
                            activeMode = state.mode,
                            activeColor = EspressoPill,
                            inactiveColor = Color(0xFFD1D5DB),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = heroModeTitle,
                            color = if (isOverlay) Color.White else InkPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = heroBadgeText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(
                                    if (isOverlay) Color(0x99181411) else EspressoPill,
                                    CircleShape
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = state.statusText,
                        color = if (isOverlay) Color.White.copy(alpha = 0.88f) else MutedText,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.mode != MeasurementMode.FINGER_PPG) {
                            val tagBg = if (isOverlay) {
                                if (state.autoTrackEnabled) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.16f)
                            } else {
                                if (state.autoTrackEnabled) Color(0xFFECFDF5) else SoftPillBg
                            }
                            val tagFg = if (isOverlay) Color.White else {
                                if (state.autoTrackEnabled) Color(0xFF047857) else InkPrimary
                            }
                            Text(
                                text = if (state.autoTrackEnabled) "Auto-Track: On" else "Manual ROI",
                                color = tagFg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .background(tagBg, CircleShape)
                                    .clickable { viewModel.setAutoTrack(!state.autoTrackEnabled) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                            state.headPose?.let { hp ->
                                val y = "%.0f".format(hp.yawDeg)
                                val p = "%.0f".format(hp.pitchDeg)
                                val r = "%.0f".format(hp.rollDeg)
                                Text(
                                    text = if (hp.motionGated) {
                                        "Pose Y${y}° P${p}° R${r}° (GATED)"
                                    } else {
                                        "Pose Y${y}° P${p}° R${r}°"
                                    },
                                    color = tagFg,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .background(
                                            if (hp.motionGated) Color(0x33DC2626) else tagBg,
                                            CircleShape
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .background(
                                    if (isOverlay) Color.White.copy(alpha = 0.20f) else SoftPillBg,
                                    CircleShape
                                )
                                .clickable { viewModel.setContinuous(!state.continuous) }
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Loop",
                                color = if (isOverlay) Color.White else InkPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = state.continuous,
                                onCheckedChange = viewModel::setContinuous
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (state.snapshot?.progress ?: 0.0).toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = if (isOverlay) Color.White else EspressoPill,
                        trackColor = if (isOverlay) Color.White.copy(alpha = 0.22f) else SoftPillBg
                    )

                    Button(
                        onClick = viewModel::startOrStopMeasurement,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                isOverlay && state.isMeasuring -> Color(0xFFFFE4E6)
                                isOverlay -> Color.White
                                state.isMeasuring -> Color(0xFFBE123C)
                                else -> EspressoPill
                            },
                            contentColor = when {
                                isOverlay && state.isMeasuring -> Color(0xFF9F1239)
                                isOverlay -> InkPrimary
                                else -> Color.White
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text(
                            text = if (state.isMeasuring) "Stop Measurement" else "Start 30s Capture",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThermalStageView(
    state: VitalsUiState,
    onDragThermal: (Float, Float) -> Unit,
    onConnectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bmp = state.thermalSnapshot.previewBitmap
    if (bmp == null) {
        Column(
            modifier = modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("USB-C Thermal Camera", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            Text(state.thermalSnapshot.statusText, color = MutedText, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onConnectClick) {
                Text("Scan USB Thermal", color = ThermalAmber, fontSize = 12.sp)
            }
        }
        return
    }

    val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .aspectRatio(aspect)
                .fillMaxSize()
        ) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Live USB Thermal Preview",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            onDragThermal(dragAmount.x / w, dragAmount.y / h)
                        }
                    }
            ) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                if (state.autoTrackEnabled && state.thermalTrackerLocked) {
                    state.thermalFaceBox?.let { fb ->
                        drawRect(
                            color = FaceCyan,
                            topLeft = Offset(fb.x * size.width, fb.y * size.height),
                            size = ComposeSize(fb.w * size.width, fb.h * size.height),
                            style = Stroke(width = 3f)
                        )
                    }
                    state.thermalLeftCheekBox?.let { lc ->
                        drawRect(
                            color = RrEmerald.copy(alpha = 0.75f),
                            topLeft = Offset(lc.x * size.width, lc.y * size.height),
                            size = ComposeSize(lc.w * size.width, lc.h * size.height),
                            style = Stroke(width = 2f)
                        )
                    }
                    state.thermalRightCheekBox?.let { rc ->
                        drawRect(
                            color = RrEmerald.copy(alpha = 0.75f),
                            topLeft = Offset(rc.x * size.width, rc.y * size.height),
                            size = ComposeSize(rc.w * size.width, rc.h * size.height),
                            style = Stroke(width = 2f)
                        )
                    }
                    state.thermalChestBox?.let { cb ->
                        drawRect(
                            color = Color(0xFF94A3B8),
                            topLeft = Offset(cb.x * size.width, cb.y * size.height),
                            size = ComposeSize(cb.w * size.width, cb.h * size.height),
                            style = Stroke(width = 2f, pathEffect = dash)
                        )
                    }
                }
                val r = state.thermalRoi
                drawRect(
                    color = if (state.thermalMotionGated) HrRose else ThermalAmber,
                    topLeft = Offset(r.x * size.width, r.y * size.height),
                    size = ComposeSize(r.w * size.width, r.h * size.height),
                    style = Stroke(width = 4f)
                )
            }
        }
        val trackSuffix = when {
            state.thermalMotionGated -> " • MOTION GATE"
            state.autoTrackEnabled && state.thermalTrackerLocked -> " • AUTO"
            else -> ""
        }
        Text(
            text = "${"%.1f".format(state.thermalSnapshot.minTempC)}..${"%.1f".format(state.thermalSnapshot.maxTempC)}°C (${state.thermalRotDeg}°)$trackSuffix",
            color = if (state.thermalMotionGated) HrRose else Color.White,
            fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(Color(0xB30B1220), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun HeroModeDots(
    activeMode: MeasurementMode,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val modes = buildList {
        add(MeasurementMode.DUAL_WEBCAM_RPPG_RR)
        add(MeasurementMode.RESPIRATORY_ONLY)
        add(MeasurementMode.FINGER_PPG)
        if (activeMode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR) {
            add(MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR)
        }
        add(MeasurementMode.THERMAL_ONLY)
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        modes.forEach { m ->
            val selected = m == activeMode
            Box(
                modifier = Modifier
                    .width(if (selected) 14.dp else 6.dp)
                    .height(6.dp)
                    .background(if (selected) activeColor else inactiveColor, CircleShape)
            )
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    mode: MeasurementMode,
    activeMode: MeasurementMode,
    onSelect: (MeasurementMode) -> Unit
) {
    FilterChip(
        selected = mode == activeMode,
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = SoftPillBg,
            labelColor = MutedText,
            selectedContainerColor = EspressoPill,
            selectedLabelColor = Color.White
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = mode == activeMode,
            borderColor = CardBorder,
            selectedBorderColor = EspressoPill
        ),
        onClick = { onSelect(mode) },
        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
    )
}

@Composable
private fun RoiOverlayCanvas(
    state: VitalsUiState,
    onDragFace: (Float, Float) -> Unit,
    onDragTorso: (Float, Float) -> Unit
) {
    val latestMode by rememberUpdatedState(state.mode)
    val latestFace by rememberUpdatedState(state.faceRoi)
    val latestAspect by rememberUpdatedState(state.cameraUprightAspect)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    if (latestMode == MeasurementMode.FINGER_PPG) return@detectDragGestures
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val (px, py) = FillCenterViewportMapper.viewPxToImageNorm(
                        change.position.x,
                        change.position.y,
                        latestAspect,
                        w,
                        h
                    )
                    val (dx, dy) = FillCenterViewportMapper.deltaViewPxToImageNorm(
                        dragAmount.x,
                        dragAmount.y,
                        latestAspect,
                        w,
                        h
                    )

                    val inFace = latestMode == MeasurementMode.DUAL_WEBCAM_RPPG_RR &&
                        px in latestFace.x..(latestFace.x + latestFace.w) &&
                        py in latestFace.y..(latestFace.y + latestFace.h)
                    if (inFace) onDragFace(dx, dy) else onDragTorso(dx, dy)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        if (state.mode == MeasurementMode.FINGER_PPG) {
            drawCircle(
                color = HrRose.copy(alpha = 0.78f),
                radius = minOf(w, h) * 0.24f,
                center = Offset(w * 0.5f, h * 0.5f),
                style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
            )
            return@Canvas
        }

        if (state.trackedPeople.size >= 2) {
            state.trackedPeople.forEachIndexed { idx, person ->
                val personColor = MultiPersonPalette[idx % MultiPersonPalette.size]
                if (state.mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR) {
                    val fr = FillCenterViewportMapper.normRectToViewRect(
                        NormalizedRect(person.faceBox.x, person.faceBox.y, person.faceBox.w, person.faceBox.h),
                        state.cameraUprightAspect,
                        w,
                        h
                    )
                    drawRect(
                        color = personColor,
                        topLeft = Offset(fr.left, fr.top),
                        size = ComposeSize(fr.width, fr.height),
                        style = Stroke(width = 4f)
                    )
                }
                val tr = FillCenterViewportMapper.normRectToViewRect(
                    NormalizedRect(person.torsoBox.x, person.torsoBox.y, person.torsoBox.w, person.torsoBox.h),
                    state.cameraUprightAspect,
                    w,
                    h
                )
                drawRect(
                    color = personColor.copy(alpha = 0.85f),
                    topLeft = Offset(tr.left, tr.top),
                    size = ComposeSize(tr.width, tr.height),
                    style = Stroke(width = 3.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)))
                )
            }
            return@Canvas
        }

        if (state.mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR) {
            val fr = FillCenterViewportMapper.normRectToViewRect(state.faceRoi, state.cameraUprightAspect, w, h)
            drawRect(
                color = FaceCyan,
                topLeft = Offset(fr.left, fr.top),
                size = ComposeSize(fr.width, fr.height),
                style = Stroke(width = 4f)
            )
            val hp = state.headPose
            if (hp != null && hp.activeCheek != "BOTH") {
                val adaptive = HeadPoseMath.computeAdaptiveBoxes(
                    faceBox = TrackedBox(state.faceRoi.x, state.faceRoi.y, state.faceRoi.w, state.faceRoi.h),
                    pose = hp
                )
                val cr = FillCenterViewportMapper.normRectToViewRect(
                    com.example.cameravitals.camera.NormalizedRect(
                        adaptive.rppgFaceBox.x,
                        adaptive.rppgFaceBox.y,
                        adaptive.rppgFaceBox.w,
                        adaptive.rppgFaceBox.h
                    ),
                    state.cameraUprightAspect,
                    w,
                    h
                )
                drawRect(
                    color = FaceCyan.copy(alpha = 0.88f),
                    topLeft = Offset(cr.left, cr.top),
                    size = ComposeSize(cr.width, cr.height),
                    style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                )
            }
        }

        val tr = FillCenterViewportMapper.normRectToViewRect(state.torsoRoi, state.cameraUprightAspect, w, h)
        drawRect(
            color = RrEmerald,
            topLeft = Offset(tr.left, tr.top),
            size = ComposeSize(tr.width, tr.height),
            style = Stroke(width = 4f)
        )
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
        drawLine(
            RrEmerald.copy(alpha = 0.55f),
            Offset(tr.left + tr.width * 0.5f, tr.top),
            Offset(tr.left + tr.width * 0.5f, tr.top + tr.height),
            strokeWidth = 2f,
            pathEffect = dash
        )
        drawLine(
            RrEmerald.copy(alpha = 0.55f),
            Offset(tr.left, tr.top + tr.height * 0.5f),
            Offset(tr.left + tr.width, tr.top + tr.height * 0.5f),
            strokeWidth = 2f,
            pathEffect = dash
        )
    }
}

@OptIn(ExperimentalCamera2Interop::class)
@Composable
private fun CameraPreviewAndAnalyzer(
    useFrontCamera: Boolean,
    torchEnabled: Boolean,
    state: VitalsUiState,
    viewModel: VitalsViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val backAnalysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val activeArrayRef = remember { AtomicReference<Rect?>(null) }
    val maxFpsRangeRef = remember { AtomicReference<Range<Int>?>(null) }
    val sensorOrientRef = remember { AtomicInteger(270) }
    val mirrorRef = remember { AtomicInteger(1) }
    mirrorRef.set(if (useFrontCamera) 1 else 0)

    val latestState by rememberUpdatedState(state)
    val poseDetector = remember { MediaPipeFacePoseDetector(context.applicationContext) }
    val analyzer = remember {
        CameraVitalsAnalyzer(
            modeProvider = {
                if (latestState.mode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR) {
                    MeasurementMode.RESPIRATORY_ONLY
                } else {
                    latestState.mode
                }
            },
            faceRoiProvider = { latestState.faceRoi },
            torsoRoiProvider = { latestState.torsoRoi },
            mirrorProvider = { latestState.useFrontCamera },
            onAnalyzed = viewModel::onFrameAnalyzed,
            autoTrackProvider = { latestState.autoTrackEnabled },
            ispFaceProvider = { viewModel.recentIspFaceOrNull() },
            ispFacesProvider = { viewModel.recentIspFacesOrNull() },
            poseDetector = poseDetector
        )
    }
    val backPpgAnalyzer = remember {
        CameraVitalsAnalyzer(
            modeProvider = { MeasurementMode.FINGER_PPG },
            faceRoiProvider = { latestState.faceRoi },
            torsoRoiProvider = { latestState.torsoRoi },
            mirrorProvider = { false },
            onAnalyzed = viewModel::onFrameAnalyzed,
            autoTrackProvider = { false }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            analyzer.close()
            backPpgAnalyzer.close()
            analysisExecutor.shutdown()
            backAnalysisExecutor.shutdown()
            poseDetector.close()
        }
    }

    val isConcurrentMode = state.mode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR
    LaunchedEffect(useFrontCamera, isConcurrentMode) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val cameraProvider = providerFuture.get()
            val selector = if (useFrontCamera) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }

            fun pickMaxRangeForFacing(facing: Int): Range<Int>? {
                return try {
                    val camMgr = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
                    for (camId in camMgr.cameraIdList) {
                        val chars = camMgr.getCameraCharacteristics(camId)
                        if (chars.get(CameraCharacteristics.LENS_FACING) == facing) {
                            return CameraFpsSelector.selectMaxFpsRange(
                                chars.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                            )
                        }
                    }
                    null
                } catch (_: Exception) {
                    null
                }
            }

            val targetFacing = if (useFrontCamera) {
                CameraCharacteristics.LENS_FACING_FRONT
            } else {
                CameraCharacteristics.LENS_FACING_BACK
            }
            val selectedFpsRange = pickMaxRangeForFacing(targetFacing)
            val backFpsRange = if (isConcurrentMode) pickMaxRangeForFacing(CameraCharacteristics.LENS_FACING_BACK) else selectedFpsRange
            maxFpsRangeRef.set(if (isConcurrentMode) backFpsRange else selectedFpsRange)
            selectedFpsRange?.let {
                Log.i("CameraVitals", "Selected max camera FPS range (front=$useFrontCamera): [${it.lower}, ${it.upper}]")
            }

            val previewBuilder = Preview.Builder()
                .setTargetResolution(Size(640, 480))
            if (selectedFpsRange != null) {
                try {
                    Camera2Interop.Extender(previewBuilder)
                        .setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, selectedFpsRange)
                } catch (_: Exception) {
                }
            }
            val preview = previewBuilder
                .build()
                .also { it.setSurfaceProvider(previewView.surfaceProvider) }

            val analysisBuilder = ImageAnalysis.Builder()
                .setTargetResolution(Size(640, 480))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)

            try {
                val c2Ext = Camera2Interop.Extender(analysisBuilder)
                if (selectedFpsRange != null) {
                    c2Ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, selectedFpsRange)
                }
                c2Ext.setCaptureRequestOption(
                    CaptureRequest.STATISTICS_FACE_DETECT_MODE,
                    CaptureRequest.STATISTICS_FACE_DETECT_MODE_SIMPLE
                )
                c2Ext.setSessionCaptureCallback(object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureCompleted(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        result: TotalCaptureResult
                    ) {
                        val faces = result.get(CaptureResult.STATISTICS_FACES)
                        if (faces.isNullOrEmpty()) return
                        val activeArr = result.get(CaptureResult.SCALER_CROP_REGION) ?: activeArrayRef.get() ?: return
                        val rotDeg = sensorOrientRef.get()
                        val mirrorH = mirrorRef.get() == 1
                        val mappedList = faces.take(4).mapNotNull { f ->
                            Camera2FaceMapper.sensorRectToUprightNorm(
                                faceBounds = f.bounds,
                                activeArray = activeArr,
                                rotationDegrees = rotDeg,
                                mirrorHorizontal = mirrorH
                            )
                        }.sortedBy { it.x + it.w * 0.5f }
                        if (mappedList.isNotEmpty()) {
                            viewModel.onCamera2IspFaces(mappedList)
                        }
                    }
                })
            } catch (_: Exception) {
            }

            val imageAnalysis = analysisBuilder
                .build()
                .also { it.setAnalyzer(analysisExecutor, analyzer) }

            var boundConcurrent = false
            if (isConcurrentMode) {
                try {
                    val supportsPair = cameraProvider.availableConcurrentCameraInfos.any { pair ->
                        pair.any { it.lensFacing == CameraSelector.LENS_FACING_FRONT } &&
                            pair.any { it.lensFacing == CameraSelector.LENS_FACING_BACK }
                    }
                    if (supportsPair) {
                        val backBuilder = ImageAnalysis.Builder()
                            .setTargetResolution(Size(640, 480))
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        if (backFpsRange != null) {
                            try {
                                Camera2Interop.Extender(backBuilder)
                                    .setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, backFpsRange)
                            } catch (_: Exception) {
                            }
                        }
                        val backAnalysis = backBuilder
                            .build()
                            .also { it.setAnalyzer(backAnalysisExecutor, backPpgAnalyzer) }

                        val frontGroup = UseCaseGroup.Builder()
                            .addUseCase(preview)
                            .addUseCase(imageAnalysis)
                            .build()
                        val backGroup = UseCaseGroup.Builder()
                            .addUseCase(backAnalysis)
                            .build()
                        val frontCfg = ConcurrentCamera.SingleCameraConfig(
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            frontGroup,
                            lifecycleOwner
                        )
                        val backCfg = ConcurrentCamera.SingleCameraConfig(
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            backGroup,
                            lifecycleOwner
                        )
                        cameraProvider.unbindAll()
                        val conc = cameraProvider.bindToLifecycle(listOf(frontCfg, backCfg))
                        val frontCam = conc.cameras.firstOrNull { it.cameraInfo.lensFacing == CameraSelector.LENS_FACING_FRONT }
                        val backCam = conc.cameras.firstOrNull { it.cameraInfo.lensFacing == CameraSelector.LENS_FACING_BACK }
                        boundCamera = backCam ?: frontCam
                        frontCam?.let { fc ->
                            try {
                                val c2Info = androidx.camera.camera2.interop.Camera2CameraInfo.from(fc.cameraInfo)
                                activeArrayRef.set(c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE))
                                sensorOrientRef.set(fc.cameraInfo.getSensorRotationDegrees(previewView.display?.rotation ?: Surface.ROTATION_0))
                            } catch (_: Exception) {
                            }
                        }
                        backCam?.let { bc ->
                            bc.cameraControl.enableTorch(torchEnabled && bc.cameraInfo.hasFlashUnit())
                        }
                        boundConcurrent = true
                    }
                } catch (e: Exception) {
                    Log.w("CameraVitals", "Concurrent front+back binding unavailable, falling back: ${e.message}")
                }
            }

            if (!boundConcurrent) {
                try {
                    cameraProvider.unbindAll()
                    val cam = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                    boundCamera = cam
                    try {
                        val c2Info = androidx.camera.camera2.interop.Camera2CameraInfo.from(cam.cameraInfo)
                        activeArrayRef.set(c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE))
                        val rotDeg = cam.cameraInfo.getSensorRotationDegrees(previewView.display?.rotation ?: Surface.ROTATION_0)
                        sensorOrientRef.set(rotDeg)
                    } catch (_: Exception) {
                    }
                    cam.cameraControl.enableTorch(torchEnabled && cam.cameraInfo.hasFlashUnit())
                } catch (_: Exception) {
                    boundCamera = null
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    LaunchedEffect(torchEnabled, state.isMeasuring, boundCamera, state.mode) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(torchEnabled)
        }
        try {
            val c2 = Camera2CameraControl.from(cam.cameraControl)
            val lock = state.isMeasuring &&
                (state.mode == MeasurementMode.FINGER_PPG || state.mode == MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR)
            val optBuilder = CaptureRequestOptions.Builder()
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, lock)
                .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, lock)
            maxFpsRangeRef.get()?.let { fpsRange ->
                optBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, fpsRange)
            }
            c2.setCaptureRequestOptions(optBuilder.build())
        } catch (_: Exception) {
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun MetricsPane(
    state: VitalsUiState,
    viewModel: VitalsViewModel,
    modifier: Modifier = Modifier
) {
    val snap = state.snapshot
    val hr = snap?.heartRate
    val rr = snap?.respRate
    val thermalRr = snap?.thermalRespRate
    val showThermalCard = state.thermalSnapshot.isStreaming ||
        state.mode == MeasurementMode.THERMAL_ONLY ||
        thermalRr != null

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiMetricCard(
                title = "Heart Rate",
                value = if (hr != null && hr.bpm > 0.0) "${"%.1f".format(hr.bpm)}" else "--",
                unit = "BPM",
                accent = HrRose,
                quality = hr?.qualityLevel,
                subtitle = if (hr != null) "SQI ${(hr.confidenceSqi * 100).toInt()}% • ${"%.1f".format(hr.snrDb)} dB" else "Mode off",
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                title = if (state.useFrontCamera) "Front RGB RR" else "Back RGB RR",
                value = if (rr != null && rr.breathsPerMin > 0.0) "${"%.1f".format(rr.breathsPerMin)}" else "--",
                unit = "br/min",
                accent = RrEmerald,
                quality = rr?.qualityLevel,
                subtitle = if (rr != null) {
                    val ph = formatBreathPhase(rr.breathPhase)
                    "${rr.breathCount} breaths • $ph • SQI ${(rr.confidenceSqi * 100).toInt()}%"
                } else "Mode off",
                modifier = Modifier.weight(1f)
            )
        }

        if (showThermalCard) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = "Thermal Airflow RR",
                    value = if (thermalRr != null && thermalRr.breathsPerMin > 0.0) {
                        "${"%.1f".format(thermalRr.breathsPerMin)}"
                    } else "--",
                    unit = "br/min",
                    accent = ThermalAmber,
                    quality = thermalRr?.qualityLevel,
                    subtitle = if (thermalRr != null) {
                        val ph = formatBreathPhase(thermalRr.breathPhase)
                        "${thermalRr.breathCount} breaths • $ph • ΔT ${"%.2f".format(thermalRr.roiSwingTempC)}°C • SQI ${(thermalRr.confidenceSqi * 100).toInt()}%"
                    } else state.thermalSnapshot.statusText,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "RGB vs Thermal Δ",
                    value = snap?.rrAgreementDeltaBrMin?.let { "${"%.1f".format(it)}" } ?: "--",
                    unit = "br/min",
                    accent = FaceCyan,
                    quality = snap?.rrAgreementDeltaBrMin?.let { d ->
                        when {
                            d <= 1.5 -> SignalQualityLevel.GOOD
                            d <= 3.0 -> SignalQualityLevel.FAIR
                            else -> SignalQualityLevel.POOR
                        }
                    },
                    subtitle = if (state.thermalRecording.isRecording) {
                        "REC ${state.thermalRecording.framesSaved} raw frames"
                    } else {
                        "ROI ${"%.1f".format(thermalRr?.roiMeanTempC ?: state.thermalSnapshot.centerTempC)}°C"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.trackedPeople.size >= 2) {
            GroupVitalsCard(people = state.trackedPeople)
        }

        BreakCoachCard(state = state, viewModel = viewModel)

        Card(
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Filtered Waveforms (HR / RGB RR / Thermal)", color = InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${"%.2f".format(state.computeMs)} ms/f",
                        color = MutedText,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .background(SoftPillBg, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                VitalsWaveformCanvas(
                    hrWave = hr?.waveform ?: FloatArray(0),
                    rrWave = rr?.regionWaveforms?.firstOrNull() ?: FloatArray(0),
                    thermalWave = thermalRr?.waveform ?: FloatArray(0)
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("FFT Power Spectra (HR, RGB RR & Thermal RR)", color = InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                VitalsSpectrumCanvas(
                    hrHz = hr?.spectrumHz ?: FloatArray(0),
                    hrPower = hr?.spectrumPower ?: FloatArray(0),
                    rrHz = rr?.spectrumHz ?: FloatArray(0),
                    rrPower = rr?.spectrumPower ?: FloatArray(0),
                    thermalHz = thermalRr?.spectrumHz ?: FloatArray(0),
                    thermalPower = thermalRr?.spectrumPower ?: FloatArray(0)
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "History (${state.activeProfile?.name ?: "Guest"})",
                        color = InkPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = viewModel::exportActiveProfileHistoryCsv,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CardBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Person CSV", color = InkPrimary, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = viewModel::exportCsv,
                            enabled = state.snapshot != null,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CardBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("Run CSV", color = InkPrimary, fontSize = 11.sp)
                        }
                    }
                }
                state.lastExportMessage?.let {
                    Text(it, color = RrEmerald, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
                if (state.profileSessions.isEmpty() && state.history.isEmpty()) {
                    Text("No completed captures yet for this profile.", color = MutedText, fontSize = 12.sp)
                } else {
                    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }
                    if (state.profileSessions.isNotEmpty()) {
                        state.profileSessions.take(4).forEach { s ->
                            val parts = buildList {
                                s.hrBpm?.let { add("HR ${"%.1f".format(it)}") }
                                s.rgbRrBrMin?.let { add("RGB ${"%.1f".format(it)} (${s.rgbBreathCount}b)") }
                                s.thermalRrBrMin?.let { add("Thm ${"%.1f".format(it)} (${s.thermalBreathCount}b)") }
                            }.joinToString(" • ")
                            Text(
                                text = "${timeFmt.format(Date(s.timestampMs))} [${s.profileName}]: $parts",
                                color = InkPrimary,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SoftPillBg, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        state.history.take(4).forEach { r ->
                            val parts = buildList {
                                r.hrBpm?.let { add("HR ${"%.1f".format(it)}") }
                                r.rrBrMin?.let { add("RGB ${"%.1f".format(it)} (${r.rgbBreathCount}b)") }
                                r.thermalRrBrMin?.let { add("Thm ${"%.1f".format(it)} (${r.thermalBreathCount}b)") }
                            }.joinToString(" • ")
                            Text(
                                text = "${r.mode.id}: $parts",
                                color = InkPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SoftPillBg, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakCoachCard(
    state: VitalsUiState,
    viewModel: VitalsViewModel
) {
    val bc = state.breakCoach
    val pacer = bc.pacer
    val badgeBg = when (bc.status) {
        BreakCoachStatus.SUGGESTED -> Color(0xFFFEF3C7)
        BreakCoachStatus.PACING -> Color(0xFFE0F2FE)
        BreakCoachStatus.MONITORING, BreakCoachStatus.COOLDOWN -> Color(0xFFECFDF5)
        else -> SoftPillBg
    }
    val badgeFg = when (bc.status) {
        BreakCoachStatus.SUGGESTED -> Color(0xFFB45309)
        BreakCoachStatus.PACING -> Color(0xFF0369A1)
        BreakCoachStatus.MONITORING, BreakCoachStatus.COOLDOWN -> Color(0xFF047857)
        else -> MutedText
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(
            width = 1.dp,
            color = when (bc.status) {
                BreakCoachStatus.SUGGESTED -> Color(0xFFF59E0B)
                BreakCoachStatus.PACING -> Color(0xFF0EA5E9)
                else -> CardBorder
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Respiration Break Coach",
                        color = InkPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = bc.status.name,
                        color = badgeFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(badgeBg, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Low-CPU", color = MutedText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = state.lowCpuDeskMode,
                        onCheckedChange = { viewModel.toggleLowCpuDeskMode() }
                    )
                }
            }

            Text(bc.headline, color = InkPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text(bc.detail, color = MutedText, fontSize = 11.sp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val baseTxt = if (bc.baselineReady) {
                    "Base ${"%.1f".format(bc.baselineRrBrMin)} br/m"
                } else {
                    "Cal ${bc.baselineSampleSec.toInt()}/90s"
                }
                val driftSign = if (bc.rrDriftPct >= 0.0) "+" else ""
                val rollTxt = if (bc.rollingRrBrMin > 0.0) "${"%.1f".format(bc.rollingRrBrMin)}" else "--"
                val driftTxt = "Drift $driftSign${"%.0f".format(bc.rrDriftPct)}% ($rollTxt)"
                val pauseTxt = "Pause ${"%.1f".format(bc.lastBreathPauseSec)}s • CV ${"%.2f".format(bc.breathIntervalCv)}"
                val deskTxt = if (bc.subjectPresent) "Desk: Present" else "Away ${bc.awaySec.toInt()}/60s"
                listOf(baseTxt, driftTxt, pauseTxt, deskTxt).forEach { chipTxt ->
                    Text(
                        text = chipTxt,
                        color = Color(0xFF374151),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .background(SoftPillBg, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { if (pacer.active) viewModel.stopBreakPacer() else viewModel.startBreakPacer() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = EspressoPill, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(if (pacer.active) "End Pacer" else "Start 60s Pacer", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { viewModel.snoozeBreakSuggestion() },
                    enabled = !pacer.active,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CardBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Snooze 10m", color = InkPrimary, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { viewModel.dismissBreakSuggestion() },
                    enabled = !pacer.active,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CardBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Dismiss", color = InkPrimary, fontSize = 11.sp)
                }
            }

            if (pacer.active) {
                val remSec = kotlin.math.max(0, kotlin.math.ceil(pacer.totalSec - pacer.elapsedSec).toInt())
                val livePhase = (state.snapshot?.thermalRespRate?.breathPhase ?: state.snapshot?.respRate?.breathPhase ?: BreathPhase.IDLE)
                val prog = pacer.phaseProgress.toFloat().coerceIn(0f, 1f)
                val radiusScale = if (pacer.targetPhase == BreathPhase.EXHALE) 1.0f - 0.35f * prog else 0.65f + 0.35f * prog
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFE0F2FE))
                        .border(1.dp, Color(0xFFBAE6FD), RoundedCornerShape(18.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = (size.minDimension * 0.48f) * radiusScale
                            val ringCol = if (pacer.phaseMatched) Color(0xFF059669) else Color(0xFF0284C7)
                            drawCircle(color = ringCol.copy(alpha = 0.22f), radius = r)
                            drawCircle(color = ringCol, radius = r, style = Stroke(width = 4f))
                        }
                        Text("${remSec}s", color = Color(0xFF0C4A6E), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(pacer.promptText, color = Color(0xFF0C4A6E), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Sync ${(pacer.syncRatio * 100.0).toInt()}% • Live: ${formatBreathPhase(livePhase)}",
                            color = if (pacer.phaseMatched) Color(0xFF047857) else Color(0xFF0369A1),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMetricCard(
    title: String,
    value: String,
    unit: String,
    accent: Color,
    quality: SignalQualityLevel?,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val badgeBg = when (quality) {
        SignalQualityLevel.GOOD -> Color(0xFFECFDF5)
        SignalQualityLevel.FAIR -> Color(0xFFFEF3C7)
        SignalQualityLevel.POOR -> Color(0xFFFFE4E6)
        null -> SoftPillBg
    }
    val badgeFg = when (quality) {
        SignalQualityLevel.GOOD -> Color(0xFF047857)
        SignalQualityLevel.FAIR -> Color(0xFFB45309)
        SignalQualityLevel.POOR -> Color(0xFFBE123C)
        null -> MutedText
    }
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(1.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    color = InkPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = quality?.name ?: "IDLE",
                    color = badgeFg,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(badgeBg, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, color = accent, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(4.dp))
                Text(unit, color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 5.dp))
            }
            Text(
                text = subtitle,
                color = Color(0xFF374151),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .background(SoftPillBg, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun GroupVitalsStrip(people: List<PersonVitalsSnapshot>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        people.forEachIndexed { idx, person ->
            val dotColor = MultiPersonPalette[idx % MultiPersonPalette.size]
            val hrStr = person.heartRate?.bpm?.takeIf { it > 0.0 }?.let { "${"%.0f".format(it)}" } ?: "--"
            val rrStr = person.respRate?.breathsPerMin?.takeIf { it > 0.0 }?.let { "${"%.1f".format(it)}" } ?: "--"
            val name = person.profileName.ifBlank { "P${person.trackId}" }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xBA0F172A))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(8.dp).background(dotColor, CircleShape))
                Text(
                    text = "$name: $hrStr BPM · $rrStr br/m",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun GroupVitalsCard(people: List<PersonVitalsSnapshot>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(1.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Simultaneous Group Vitals", color = InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${people.size} people",
                    color = Color(0xFF047857),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Color(0xFFECFDF5), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
            people.forEachIndexed { idx, person ->
                val dotColor = MultiPersonPalette[idx % MultiPersonPalette.size]
                val hrStr = person.heartRate?.bpm?.takeIf { it > 0.0 }?.let { "${"%.1f".format(it)} BPM" } ?: "-- BPM"
                val rrStr = person.respRate?.breathsPerMin?.takeIf { it > 0.0 }?.let { "${"%.1f".format(it)} br/m" } ?: "-- br/m"
                val breaths = person.respRate?.breathCount ?: 0
                val sqiPct = (((person.respRate?.confidenceSqi ?: person.heartRate?.confidenceSqi) ?: 0.0) * 100.0).toInt()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SoftPillBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.size(9.dp).background(dotColor, CircleShape))
                        Column {
                            Text(
                                text = person.profileName.ifBlank { "Person ${idx + 1}" },
                                color = InkPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Track #${person.trackId} • $breaths breaths • SQI $sqiPct%",
                                color = MutedText,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text(
                        text = "$hrStr  •  $rrStr",
                        color = InkPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

private fun formatBreathPhase(phase: BreathPhase): String = when (phase) {
    BreathPhase.INHALE -> "INHALE"
    BreathPhase.EXHALE -> "EXHALE"
    BreathPhase.IDLE -> "--"
}

private fun decodeSampledBitmapFromUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origMax = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (origMax / (sampleSize * 2) >= maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }.getOrNull()
}
