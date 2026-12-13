package com.example.cameravitals.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.net.Uri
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
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.cameravitals.VitalsUiState
import com.example.cameravitals.VitalsViewModel
import com.example.cameravitals.camera.Camera2FaceMapper
import com.example.cameravitals.camera.CameraVitalsAnalyzer
import com.example.cameravitals.core.BreathPhase
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.SignalQualityLevel
import com.example.cameravitals.data.ProfileSlugHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

private val AppBg = Color(0xFF0B1220)
private val CardBg = Color(0xFF111B2E)
private val CardBorder = Color(0xFF24344F)
private val MutedText = Color(0xFF94A3B8)

@Composable
fun VitalsScreen(
    state: VitalsUiState,
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit,
    viewModel: VitalsViewModel
) {
    Scaffold(containerColor = AppBg) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(AppBg)
        ) {
            val isTablet = maxWidth >= 600.dp

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardBg)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Camera Vitals + Thermal",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "General Wellness & Research Only • 100% On-Device",
                            color = MutedText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    state.snapshot?.let { snap ->
                        val fps = snap.heartRate?.effectiveFps
                            ?: snap.respRate?.effectiveFps
                            ?: snap.thermalRespRate?.effectiveFps
                            ?: 0.0
                        Text(
                            text = "${"%.1f".format(fps)} FPS • ${"%.1f".format(snap.elapsedSec)}/${snap.targetDurationSec.toInt()}s",
                            color = FaceCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (!hasCameraPermission && state.mode != MeasurementMode.THERMAL_ONLY) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardBg),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Camera Permission Needed", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Text(
                                    "Camera Vitals computes finger PPG, facial rPPG, chest motion, and USB thermal airflow locally without uploading video.",
                                    color = MutedText,
                                    fontSize = 13.sp
                                )
                                Button(
                                    onClick = onRequestPermission,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7), contentColor = Color.White)
                                ) {
                                    Text("Grant Camera Access")
                                }
                            }
                        }
                    }
                } else if (isTablet) {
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
}

@Composable
private fun CameraPane(
    state: VitalsUiState,
    viewModel: VitalsViewModel,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val thermalLive = state.thermalSnapshot.previewBitmap != null
    val context = LocalContext.current
    var showProfileMenu by remember { mutableStateOf(false) }
    var showEnrollDialog by remember { mutableStateOf(false) }
    var showDbDialog by remember { mutableStateOf(false) }
    var enrollName by remember { mutableStateOf("") }

    val activeProfile = state.activeProfile
    val avatarBitmap = remember(activeProfile?.avatarPath) {
        activeProfile?.avatarPath?.let { path ->
            runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        }
    }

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

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 0: On-Device Multi-Person Profile Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A1120), RoundedCornerShape(10.dp))
                    .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E293B)),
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
                            tint = FaceCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Box {
                    Text(
                        text = "${activeProfile?.name ?: ProfileSlugHelper.DEFAULT_PROFILE_NAME} ▾",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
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
                            if (state.profileLocked) Color(0xFF1E293B) else Color(0xFF0F291E),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            if (state.profileLocked) {
                                viewModel.unlockAutoProfile()
                            } else if (activeProfile != null) {
                                viewModel.selectProfile(activeProfile, lock = true)
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        if (state.profileLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                        tint = if (state.profileLocked) ThermalAmber else RrEmerald,
                        modifier = Modifier.size(12.dp)
                    )
                    val matchText = when {
                        state.profileLocked -> "Locked"
                        state.profileMatchConfidence != null -> "Auto ${(state.profileMatchConfidence * 100).toInt()}%"
                        else -> "Auto"
                    }
                    Text(matchText, color = Color.White, fontSize = 10.sp)
                }

                Spacer(Modifier.weight(1f))

                OutlinedButton(
                    onClick = { showEnrollDialog = true },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Enroll", fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = { showDbDialog = true },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("DB (${state.profileSessions.size})", fontSize = 11.sp)
                }
            }

            // Row 1: Measurement Mode Chips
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
                ModeChip("Thermal RR", MeasurementMode.THERMAL_ONLY, state.mode, viewModel::selectMode)
            }

            // Row 2: Explicit Front/Back Camera Facing + Auto-Track + USB Thermal + Orientation + Raw Save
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
                        enabled = state.mode != MeasurementMode.FINGER_PPG,
                        onClick = { viewModel.setCameraFacing(true) },
                        label = { Text("Front Cam", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = !state.useFrontCamera,
                        onClick = { viewModel.setCameraFacing(false) },
                        label = { Text("Back Cam", fontSize = 11.sp) }
                    )
                }

                if (state.mode != MeasurementMode.FINGER_PPG) {
                    FilterChip(
                        selected = state.autoTrackEnabled,
                        onClick = { viewModel.setAutoTrack(!state.autoTrackEnabled) },
                        label = {
                            Text(
                                if (state.autoTrackEnabled) "Auto-Track" else "Manual ROI",
                                fontSize = 11.sp
                            )
                        }
                    )
                }

                if (!state.useFrontCamera && state.hasBackFlash && state.mode != MeasurementMode.THERMAL_ONLY) {
                    IconButton(onClick = viewModel::toggleTorch) {
                        Icon(
                            if (state.torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Toggle flash",
                            tint = if (state.torchEnabled) ThermalAmber else MutedText
                        )
                    }
                }

                FilterChip(
                    selected = state.thermalSnapshot.isStreaming,
                    onClick = viewModel::connectOrDisconnectThermal,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Thermostat,
                            contentDescription = null,
                            tint = if (state.thermalSnapshot.isStreaming) ThermalAmber else MutedText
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
                    IconButton(onClick = viewModel::rotateThermal90) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate thermal 90°", tint = ThermalAmber)
                    }
                    IconButton(onClick = viewModel::toggleThermalMirror) {
                        Icon(
                            Icons.Default.Flip,
                            contentDescription = "Flip thermal",
                            tint = if (state.thermalMirrorH) FaceCyan else MutedText
                        )
                    }
                }

                Button(
                    onClick = viewModel::toggleThermalRecording,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.thermalRecording.isRecording) Color(0xFFDC2626) else Color(0xFF1E293B),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        if (state.thermalRecording.isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                        contentDescription = null,
                        tint = if (state.thermalRecording.isRecording) Color.White else HrRose
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (state.thermalRecording.isRecording) {
                            "REC ${state.thermalRecording.framesSaved}"
                        } else {
                            "Save .raw"
                        },
                        fontSize = 11.sp
                    )
                }
            }

            // CameraX + Live USB Thermal Stage
            val stageHeightMod = if (compact) Modifier.height(210.dp) else Modifier.aspectRatio(4f / 3f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(stageHeightMod)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF060A13))
                    .border(1.dp, CardBorder, RoundedCornerShape(12.dp)),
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
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(modifier = Modifier.aspectRatio(4f / 3f).fillMaxSize()) {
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
                        Box(
                            modifier = Modifier
                                .aspectRatio(4f / 3f)
                                .fillMaxSize()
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
                    }
                }
            }

            // Start/Stop + Continuous Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = viewModel::startOrStopMeasurement,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isMeasuring) Color(0xFFE11D48) else Color(0xFF0284C7),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (state.isMeasuring) "Stop Measurement" else "Start 30s Capture")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Loop", color = MutedText, fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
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
                    .clip(RoundedCornerShape(4.dp)),
                color = RrEmerald,
                trackColor = Color(0xFF1E293B)
            )

            Text(
                text = state.statusText,
                color = MutedText,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (showEnrollDialog) {
        AlertDialog(
            onDismissRequest = { showEnrollDialog = false },
            containerColor = CardBg,
            titleContentColor = Color.White,
            textContentColor = Color.White,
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
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Capture Live", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { photoPicker.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Pick Gallery Photo", fontSize = 12.sp)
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
            titleContentColor = Color.White,
            textContentColor = Color.White,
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
                            onClick = { viewModel.toggleAllProfilesHistory(!state.showAllProfilesHistory) },
                            label = { Text("All People", fontSize = 11.sp) }
                        )
                        state.profiles.forEach { prof ->
                            val isSelected = !state.showAllProfilesHistory && state.activeProfile?.id == prof.id
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = isSelected,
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
                                    color = Color.White,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::exportActiveProfileHistoryCsv) {
                    Text("Export CSV", color = RrEmerald)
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
private fun ModeChip(
    label: String,
    mode: MeasurementMode,
    activeMode: MeasurementMode,
    onSelect: (MeasurementMode) -> Unit
) {
    FilterChip(
        selected = mode == activeMode,
        onClick = { onSelect(mode) },
        label = { Text(label, fontSize = 12.sp) }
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

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    if (latestMode == MeasurementMode.FINGER_PPG) return@detectDragGestures
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val px = change.position.x / w
                    val py = change.position.y / h
                    val dx = dragAmount.x / w
                    val dy = dragAmount.y / h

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

        if (state.mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR) {
            val f = state.faceRoi
            drawRect(
                color = FaceCyan,
                topLeft = Offset(f.x * w, f.y * h),
                size = ComposeSize(f.w * w, f.h * h),
                style = Stroke(width = 4f)
            )
        }

        val t = state.torsoRoi
        val tx = t.x * w
        val ty = t.y * h
        val tw = t.w * w
        val th = t.h * h
        drawRect(
            color = RrEmerald,
            topLeft = Offset(tx, ty),
            size = ComposeSize(tw, th),
            style = Stroke(width = 4f)
        )
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
        drawLine(RrEmerald.copy(alpha = 0.55f), Offset(tx + tw * 0.5f, ty), Offset(tx + tw * 0.5f, ty + th), strokeWidth = 2f, pathEffect = dash)
        drawLine(RrEmerald.copy(alpha = 0.55f), Offset(tx, ty + th * 0.5f), Offset(tx + tw, ty + th * 0.5f), strokeWidth = 2f, pathEffect = dash)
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
            scaleType = PreviewView.ScaleType.FIT_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val activeArrayRef = remember { AtomicReference<Rect?>(null) }
    val sensorOrientRef = remember { AtomicInteger(270) }
    val mirrorRef = remember { AtomicInteger(1) }
    mirrorRef.set(if (useFrontCamera) 1 else 0)

    val latestState by rememberUpdatedState(state)
    val analyzer = remember {
        CameraVitalsAnalyzer(
            modeProvider = { latestState.mode },
            faceRoiProvider = { latestState.faceRoi },
            torsoRoiProvider = { latestState.torsoRoi },
            mirrorProvider = { latestState.useFrontCamera },
            onAnalyzed = viewModel::onFrameAnalyzed,
            autoTrackProvider = { latestState.autoTrackEnabled },
            ispFaceProvider = { viewModel.recentIspFaceOrNull() }
        )
    }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    LaunchedEffect(useFrontCamera) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val cameraProvider = providerFuture.get()
            val selector = if (useFrontCamera) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }

            val preview = Preview.Builder()
                .setTargetResolution(Size(640, 480))
                .build()
                .also { it.setSurfaceProvider(previewView.surfaceProvider) }

            val analysisBuilder = ImageAnalysis.Builder()
                .setTargetResolution(Size(640, 480))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)

            try {
                val c2Ext = Camera2Interop.Extender(analysisBuilder)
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
                        val best = faces.maxByOrNull { it.bounds.width() * it.bounds.height() } ?: return
                        val activeArr = result.get(CaptureResult.SCALER_CROP_REGION) ?: activeArrayRef.get() ?: return
                        val mapped = Camera2FaceMapper.sensorRectToUprightNorm(
                            faceBounds = best.bounds,
                            activeArray = activeArr,
                            rotationDegrees = sensorOrientRef.get(),
                            mirrorHorizontal = (mirrorRef.get() == 1)
                        )
                        viewModel.onCamera2IspFace(mapped)
                    }
                })
            } catch (_: Exception) {
            }

            val imageAnalysis = analysisBuilder
                .build()
                .also { it.setAnalyzer(analysisExecutor, analyzer) }

            try {
                cameraProvider.unbindAll()
                val cam = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                boundCamera = cam
                try {
                    val c2Info = androidx.camera.camera2.interop.Camera2CameraInfo.from(cam.cameraInfo)
                    activeArrayRef.set(c2Info.getCameraCharacteristic(android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE))
                    val rotDeg = cam.cameraInfo.getSensorRotationDegrees(previewView.display?.rotation ?: Surface.ROTATION_0)
                    sensorOrientRef.set(rotDeg)
                } catch (_: Exception) {
                }
                cam.cameraControl.enableTorch(torchEnabled && cam.cameraInfo.hasFlashUnit())
            } catch (_: Exception) {
                boundCamera = null
            }
        }, ContextCompat.getMainExecutor(context))
    }

    LaunchedEffect(torchEnabled, state.isMeasuring, boundCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(torchEnabled)
        }
        try {
            val c2 = Camera2CameraControl.from(cam.cameraControl)
            val lock = state.isMeasuring && state.mode == MeasurementMode.FINGER_PPG
            c2.setCaptureRequestOptions(
                CaptureRequestOptions.Builder()
                    .setCaptureRequestOption(android.hardware.camera2.CaptureRequest.CONTROL_AE_LOCK, lock)
                    .setCaptureRequestOption(android.hardware.camera2.CaptureRequest.CONTROL_AWB_LOCK, lock)
                    .build()
            )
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

        Card(
            colors = CardDefaults.cardColors(containerColor = CardBg),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Filtered Waveforms (HR / RGB RR / Thermal)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${"%.2f".format(state.computeMs)} ms/f", color = MutedText, fontSize = 11.sp)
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
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("FFT Power Spectra (HR, RGB RR & Thermal RR)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "History (${state.activeProfile?.name ?: "Guest"})",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = viewModel::exportActiveProfileHistoryCsv
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text("Person CSV", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = viewModel::exportCsv,
                            enabled = state.snapshot != null
                        ) {
                            Text("Run CSV", fontSize = 11.sp)
                        }
                    }
                }
                state.lastExportMessage?.let {
                    Text(it, color = RrEmerald, fontSize = 11.sp)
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
                                color = Color.White,
                                fontSize = 11.sp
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
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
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
    val badgeColor = when (quality) {
        SignalQualityLevel.GOOD -> RrEmerald
        SignalQualityLevel.FAIR -> ThermalAmber
        SignalQualityLevel.POOR -> HrRose
        null -> MutedText
    }
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(quality?.name ?: "IDLE", color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, color = accent, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(4.dp))
                Text(unit, color = MutedText, fontSize = 11.sp, modifier = Modifier.padding(bottom = 5.dp))
            }
            Text(subtitle, color = MutedText, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
