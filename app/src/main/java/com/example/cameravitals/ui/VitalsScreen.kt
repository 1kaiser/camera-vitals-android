package com.example.cameravitals.ui

import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.cameravitals.camera.CameraVitalsAnalyzer
import com.example.cameravitals.core.MeasurementMode
import com.example.cameravitals.core.SignalQualityLevel
import java.util.concurrent.Executors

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

            // Row 2: Explicit Front/Back Camera Facing + USB Thermal + Orientation + Raw Save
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
                val r = state.thermalRoi
                drawRect(
                    color = ThermalAmber,
                    topLeft = Offset(r.x * size.width, r.y * size.height),
                    size = ComposeSize(r.w * size.width, r.h * size.height),
                    style = Stroke(width = 4f)
                )
            }
        }
        Text(
            text = "${"%.1f".format(state.thermalSnapshot.minTempC)}..${"%.1f".format(state.thermalSnapshot.maxTempC)}°C (${state.thermalRotDeg}°)",
            color = Color.White,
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

    val latestState by rememberUpdatedState(state)
    val analyzer = remember {
        CameraVitalsAnalyzer(
            modeProvider = { latestState.mode },
            faceRoiProvider = { latestState.faceRoi },
            torsoRoiProvider = { latestState.torsoRoi },
            mirrorProvider = { latestState.useFrontCamera },
            onAnalyzed = viewModel::onFrameAnalyzed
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

            val imageAnalysis = ImageAnalysis.Builder()
                .setTargetResolution(Size(640, 480))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { it.setAnalyzer(analysisExecutor, analyzer) }

            try {
                cameraProvider.unbindAll()
                val cam = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                boundCamera = cam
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
                subtitle = if (rr != null) "SQI ${(rr.confidenceSqi * 100).toInt()}% • ${"%.1f".format(rr.snrDb)} dB" else "Mode off",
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
                        "ΔT ${"%.2f".format(thermalRr.roiSwingTempC)}°C • SQI ${(thermalRr.confidenceSqi * 100).toInt()}%"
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
                    Text("Session History & Export", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(
                        onClick = viewModel::exportCsv,
                        enabled = state.snapshot != null
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("CSV", fontSize = 12.sp)
                    }
                }
                state.lastExportMessage?.let {
                    Text(it, color = RrEmerald, fontSize = 11.sp)
                }
                if (state.history.isEmpty()) {
                    Text("No completed 30s captures yet.", color = MutedText, fontSize = 12.sp)
                } else {
                    state.history.take(4).forEach { r ->
                        val parts = buildList {
                            r.hrBpm?.let { add("HR ${"%.1f".format(it)}") }
                            r.rrBrMin?.let { add("RGB ${"%.1f".format(it)}") }
                            r.thermalRrBrMin?.let { add("Thm ${"%.1f".format(it)}") }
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
