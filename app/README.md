# `:app` — Adaptive Android Phone & Tablet App

Jetpack Compose Material 3 + CameraX application (`com.example.cameravitals`, `minSdk 24`, `targetSdk 36`) sharing `:vitals-core` for on-device vitals monitoring on Android phones, foldables, and tablets.

## Adaptive Behavior & Tablet Design
- **No orientation lock**: [AndroidManifest.xml](src/main/AndroidManifest.xml) sets `android:resizeableActivity="true"` with free portrait, landscape, Split-Screen, and ChromeOS/DeX sizing.
- **Responsive Edge-to-Edge Full-Screen Capture & Dual-Archetype Studio UI ([VitalsScreen.kt](src/main/java/com/example/cameravitals/ui/VitalsScreen.kt), [MainActivity.kt](src/main/java/com/example/cameravitals/MainActivity.kt))**:
  - **Auto-Start Continuous Monitoring**: Automatically starts continuous Dual Front/Back (`HR + RR`) capture on launch and mode switches (`userManuallyStopped` respected), logging snapshots every `30s`.
  - **Option A Edge-to-Edge Full-Screen Mode & Simultaneous Thermal + Back Finger PPG**: Phones launch into full-bleed camera capture (`PreviewView.ScaleType.FILL_CENTER` + `FillCenterViewportMapper` coordinate mapping, zero black pillarboxes) with frosted live **Heart Rate**, **RGB Chest RR + Breath Count/Phase**, **Thermal RR + Δ**, translucent live **sparkline**, live **`Pose Y/P/R`** pill, progressive espresso/golden-amber scrim, and a one-tap **`Charts`** button. When USB-C Thermal streams in **Finger PPG** mode, Thermal fills the full-screen canvas while the back camera + flash runs in the tap-to-swap corner PiP (`PPG • Tap` / `Swap ⇄`) with zero Camera2 conflict.
  - **Concurrent Front + Back Cameras (`CONCURRENT_BACK_PPG_FRONT_RR`)**: On devices advertising `PackageManager.FEATURE_CAMERA_CONCURRENT`, CameraX binds rear Finger PPG (+ torch/locks) and front Chest RR (+ MediaPipe head pose) simultaneously via `ConcurrentCamera`. Single-ISP devices with `Resource cost: 100` cleanly hide this mode and rely on **Dual Back** or **Finger PPG (+ Thermal)**.
  - Tablets (`>= 600.dp`) default to the two-pane dashboard (`1.18f : 1f`) with a **`Full Screen`** button in the top bar.
- **MediaPipe 3D Head Pose + Multi-Person Pipeline ([MediaPipeFacePoseDetector.kt](src/main/java/com/example/cameravitals/camera/MediaPipeFacePoseDetector.kt), [CameraVitalsAnalyzer.kt](src/main/java/com/example/cameravitals/camera/CameraVitalsAnalyzer.kt))**:
  - `CameraFpsSelector` locks `CONTROL_AE_TARGET_FPS_RANGE` to the highest fixed range per lens (`[30, 30]` on Redmi 13C 5G, `27 FPS` live HUD), while `MediaPipePoseWorker` runs `face_landmarker.task` asynchronously (`setNumFaces(4)`, `>= 120 ms` interval, recycled-bitmap guarded).
  - Supports **up to 4 people sitting together**: `detectAllFromUprightBitmap`, Camera2 multi-face `STATISTICS_FACES`, and BFS YCbCr fallback feed `MultiPersonGeometryHelper.computeNonOverlappingBoxes` (midpoint-clamped chest ROIs) and `MultiPersonVitalsCoordinator` (`VitalsViewModel`), rendering color-coded boxes, full-screen `GroupVitalsStrip`, `GroupVitalsCard`, and per-person SQLite profile matching (`FaceProfileMatcher`).
  - Extracts 478 normalized face landmarks + `facialTransformationMatrixes` into `HeadPoseMath`: shifts rPPG sampling toward the camera-facing cheek when `|yaw| > 12°` (shown as dashed inner ROI), aligns the sternum chest ROI using landmark `152` chin + `-sin(roll) * 0.35 * faceH`, roll-rectifies `32x32` face patches for `FaceProfileMatcher`, freezes auto-profile switching during steep turns (`|yaw| > 26°` or `|pitch| > 22°`), motion-gates Eulerian & thermal engines when `|yaw| > 38°`, `|pitch| > 30°`, or angular velocity exceeds `50°/s`, and logs `head_yaw_deg,head_pitch_deg,head_roll_deg` in `thermal_frames.csv`.
  - Falls back transparently to Camera2 ISP `STATISTICS_FACE_DETECT_MODE_SIMPLE` (`Camera2FaceMapper`) and YCbCr skin-centroid detection.
- **USB-C Thermal Camera, Thermal Auto-Tracker & Raw Recorder ([ThermalCameraManager.kt](src/main/java/com/example/cameravitals/thermal/ThermalCameraManager.kt), [ThermalFrameRecorder.kt](src/main/java/com/example/cameravitals/thermal/ThermalFrameRecorder.kt))**:
  - Zero-NDK Bulk-UVC driver (`BulkUvc.kt`, `Xtherm.kt`, `res/xml/device_filter.xml`) supporting HT-203U, InfiRay, and HIKMICRO `256x192` thermal cores with `0°/90°/180°/270°` rotation and horizontal flip for reversible front/back USB-C mounting.
  - Pure-Kotlin two-stage `ThermalFaceTracker` tracks thermal Face, Nostril, Left/Right Cheeks, and Chest overlays + cool-room `P20` reference with motion gating (`> 18 px/s`) while feeding `ThermalRespRateEngine` and live breath counts alongside RGB Chest RR (`RGB vs Thermal Δ`).
  - Asynchronous bounded-queue (`ArrayBlockingQueue(32)`) writer saving lossless little-endian `uint16` `%08d_thermal.raw` (`98,304` B), `thermal_frames.csv`, and `session_meta.json` under `files/thermal_sessions/<profileSlug>/thermal_<timestamp>/`.
- **On-Device SQLite Multi-Person DB ([VitalsProfileDb.kt](src/main/java/com/example/cameravitals/data/VitalsProfileDb.kt)) & Break Coach (`BreakCoachCard`)**:
  - Stores enrolled people (`Capture Live` or `Pick Gallery Photo`), `96`-D descriptors (`FaceProfileMatcher`), avatar JPEGs, learned personal resting `baseline_rr_br_min` / `baseline_hr_bpm` (`DB_VERSION = 2`), and timestamped HR + RGB/Thermal RR + breath-count sessions in `camera_vitals_profiles.db`.
  - Runs the shared strict-physiological `BreakAdvisorEngine` continuously (no fixed time cap), displaying status, physiological drift/apnea telemetry, a `Low-CPU` UI throttle toggle, `>= 60 s` away auto-reset, and an interactive `60 s` Guided Breathing Pacer ring synced to live `BreathPhase` (both in-card and in full-screen HUD).
- **AE/AWB Lock & Torch Control**: Uses CameraX `Camera2CameraControl` interop for best-effort AE/AWB locking during Finger PPG measurements.

## Build, Unit Tests & Benchmarks
```bash
./gradlew --max-workers=3 :app:testDebugUnitTest :app:assembleDebug
```
Measured host JVM throughput in [CameraRotationAndVitalsTest.kt](src/test/java/com/example/cameravitals/CameraRotationAndVitalsTest.kt) (14/14 tests passing, including `multiPersonGeometrySeparationAndIndependentVitalsTest` alongside Bae et al. 2022 PPG/rPPG/RR, `FillCenterViewportMapper`, `CameraFpsSelector`, `HeadPoseMath`, `ThermalFrameRecorder`, Concurrent routing, and `BreakAdvisorEngine` tests):
- Contact PPG: **`0.003 ms/frame`** (`72.00 BPM` vs `72.0 BPM` truth)
- Facial rPPG (POS + CHROM): **`0.008 ms/frame`** (`64.00 BPM` vs `64.0 BPM` truth)
- Eulerian `80x96` Riesz RR: **`0.686 ms/frame`** (`16.01 br/min` vs `16.0 br/min` truth, `5` breaths)
- Thermal Airflow RR: **`0.022 ms/frame`** (`18.00 br/min` vs `18.0 br/min` truth, `5` breaths)
- Two-stage `ThermalFaceTracker`: **`6.290 ms/frame`** on `192x256` moving-head suite (`locked: true`)

Measured **Xiaomi Redmi 13C 5G (`23124RN87I`, `arm64-v8a`)** on-device CPU benchmark (`vitals_bench_result.json`, `passed: true`, MediaPipe XNNPACK delegate + Option A full-screen + USB-C HT-203U thermal PiP verified with zero crashes in `logcat`):
- Contact PPG: **`0.212 ms/frame`** (`72.00 BPM`, `SQI 1.000`)
- Facial rPPG (POS + CHROM): **`0.134 ms/frame`** (`64.00 BPM`, `SQI 1.000`)
- Eulerian `80x96` Riesz RR: **`5.344 ms/frame`** (`16.01 br/min`, `SQI 1.000`, `5` breaths)
- Thermal Airflow RR: **`0.022 ms/frame`** (`18.00 br/min`, `SQI 1.000`, `5` breaths)
- Two-stage `ThermalFaceTracker`: **`12.656 ms/frame`** (`locked: true`), `256x192` raw encode **`0.482 ms`**

Prebuilt APK downloads are published under [GitHub Releases (`v1.4.0-vitals`)](https://github.com/1kaiser/camera-vitals-android/releases/latest) (`camera-vitals-v1.4.0-debug.apk`). Note: on Xiaomi HyperOS, uninstall any previous debug APK before installing if package update confirmation is restricted.

Preview on Redmi 13C 5G: [android_redmi13c_ppg.png](../docs/images/android_redmi13c_ppg.png).

## ADB Install & On-Device Benchmark (`OnDeviceBenchmark.kt`)
When an Android phone or tablet is attached via USB or Wireless Debugging:
```bash
./scripts/install_and_bench_adb.sh
# Or capture screenshots after benchmark:
./scripts/install_and_bench_adb.sh --screenshots
```
The app also supports direct launch extras:
- `--es mode finger_ppg|dual_rppg|resp_only|thermal_only`
- `--ez run_bench true` (writes JSON metrics to `/sdcard/Android/data/com.example.cameravitals/files/bench/vitals_bench_result.json`)
