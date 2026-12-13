package com.example.cameravitals

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.usb.UsbManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.cameravitals.ui.VitalsScreen

class MainActivity : ComponentActivity() {
    private val viewModel: VitalsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val hasBackFlash = detectBackFlashAvailability()
        val isTablet = resources.configuration.smallestScreenWidthDp >= 600
        val explicitMode = intent.getStringExtra("mode")
        viewModel.applyInitialConfiguration(isTablet, hasBackFlash, explicitMode)

        if (intent.getBooleanExtra("run_bench", false)) {
            viewModel.runBenchmark()
        }
        if (intent.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            viewModel.thermalManager.scanAndConnect()
        }

        setContent {
            var hasCameraPerm by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                )
            }
            val permLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                hasCameraPerm = granted
            }

            LaunchedEffect(hasCameraPerm) {
                if (!hasCameraPerm) {
                    permLauncher.launch(Manifest.permission.CAMERA)
                }
            }

            val uiState by viewModel.uiState.collectAsState()
            MaterialTheme(colorScheme = darkColorScheme()) {
                VitalsScreen(
                    state = uiState,
                    hasCameraPermission = hasCameraPerm,
                    onRequestPermission = { permLauncher.launch(Manifest.permission.CAMERA) },
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("mode")?.let { modeId ->
            viewModel.applyInitialConfiguration(
                isTabletLayout = resources.configuration.smallestScreenWidthDp >= 600,
                hasBackFlash = detectBackFlashAvailability(),
                explicitModeId = modeId
            )
        }
        if (intent.getBooleanExtra("run_bench", false)) {
            viewModel.runBenchmark()
        }
        if (intent.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            viewModel.thermalManager.scanAndConnect()
        }
    }

    private fun detectBackFlashAvailability(): Boolean {
        return try {
            val cm = getSystemService(CAMERA_SERVICE) as CameraManager
            cm.cameraIdList.any { id ->
                val chars = cm.getCameraCharacteristics(id)
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                val flash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                facing == CameraCharacteristics.LENS_FACING_BACK && flash
            }
        } catch (_: Exception) {
            packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        }
    }
}
