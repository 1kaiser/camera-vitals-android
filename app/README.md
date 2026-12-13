# `:app` — Adaptive Android Phone & Tablet App

Jetpack Compose Material 3 + CameraX application (`com.example.cameravitals`, `minSdk 24`, `targetSdk 36`) sharing `:vitals-core` for on-device vitals monitoring on Android phones, foldables, and tablets.

## Adaptive Behavior & Tablet Design
- **No orientation lock**: [AndroidManifest.xml](src/main/AndroidManifest.xml) sets `android:resizeableActivity="true"` with free portrait, landscape, Split-Screen, and ChromeOS/DeX sizing.
- **Responsive Light-Studio Dual-Archetype Layouts ([VitalsScreen.kt](src/main/java/com/example/cameravitals/ui/VitalsScreen.kt), [MainActivity.kt](src/main/java/com/example/cameravitals/MainActivity.kt))**:
  - Airy `#F3F5F9` studio theme with elevated `#FFFFFF` `28dp` Framed White metric/chart/DB cards (`#F3F4F6` micro-pills, `#4A372B` espresso pills) plus a live **`Card: Overlay` / `Card: Framed`** switcher toggling between Full-Bleed Overlay Hero (warm golden-amber thermal / espresso RGB scrim + white pill CTA) and Framed White Hero cards.
  - `maxWidth < 600.dp` (Phone): vertical compact layout; `maxWidth >= 600.dp` (Tablet / Foldable / Landscape): two-pane dashboard (`1.18f : 1f`) keeping the camera/thermal hero stage on the left and light-studio charts (`WaveformCanvas.kt`) & history on the right.
- **Flash-Aware Default Mode ([MainActivity.kt](src/main/java/com/example/cameravitals/MainActivity.kt))**: Inspects `CameraCharacteristics.FLASH_INFO_AVAILABLE` on the rear lens and screen width; flashless tablets and `>= 600.dp` layouts default to **Dual Front (HR + RR)**, while flash-equipped phones default to **Finger PPG** (with instant switching across all 3 modes).
- **Auto-Tracking & Hardware Camera2 ISP Face Detection ([CameraVitalsAnalyzer.kt](src/main/java/com/example/cameravitals/camera/CameraVitalsAnalyzer.kt), [VitalsScreen.kt](src/main/java/com/example/cameravitals/ui/VitalsScreen.kt))**:
  - Enables Camera2 ISP `STATISTICS_FACE_DETECT_MODE_SIMPLE` via `Camera2Interop` and maps sensor boxes via `Camera2FaceMapper` (with YCbCr skin-centroid fallback) to drive smooth `2.5x / 1.4x` Face -> Chest auto-tracking and rigid box-velocity compensation on **both Front and Back cameras**.
- **USB-C Thermal Camera, Thermal Auto-Tracker & Raw Recorder ([ThermalCameraManager.kt](src/main/java/com/example/cameravitals/thermal/ThermalCameraManager.kt), [ThermalFrameRecorder.kt](src/main/java/com/example/cameravitals/thermal/ThermalFrameRecorder.kt))**:
  - Zero-NDK Bulk-UVC driver (`BulkUvc.kt`, `Xtherm.kt`, `res/xml/device_filter.xml`) supporting HT-203U, InfiRay, and HIKMICRO `256x192` thermal cores with `0°/90°/180°/270°` rotation and horizontal flip for reversible front/back USB-C mounting.
  - Pure-Kotlin two-stage `ThermalFaceTracker` tracks thermal Face, Nostril, Left/Right Cheeks, and Chest overlays + cool-room `P20` reference with motion gating (`> 18 px/s`) while feeding `ThermalRespRateEngine` and live breath counts alongside RGB Chest RR (`RGB vs Thermal Δ`).
  - Asynchronous bounded-queue (`ArrayBlockingQueue(32)`) writer saving lossless little-endian `uint16` `%08d_thermal.raw` (`98,304` B), `thermal_frames.csv`, and `session_meta.json` under `files/thermal_sessions/<profileSlug>/thermal_<timestamp>/`.
- **On-Device SQLite Multi-Person DB ([VitalsProfileDb.kt](src/main/java/com/example/cameravitals/data/VitalsProfileDb.kt))**:
  - Stores enrolled people (`Capture Live` or `Pick Gallery Photo`), `96`-D descriptors (`FaceProfileMatcher`), avatar JPEGs, and timestamped HR + RGB/Thermal RR + breath-count sessions in `camera_vitals_profiles.db` with automatic face matching (~1 Hz) and per-person CSV export.
- **AE/AWB Lock & Torch Control**: Uses CameraX `Camera2CameraControl` interop for best-effort AE/AWB locking during Finger PPG measurements.

## Build, Unit Tests & Benchmarks
```bash
./gradlew --max-workers=3 :app:testDebugUnitTest :app:assembleDebug
```
Measured host JVM throughput in [CameraRotationAndVitalsTest.kt](src/test/java/com/example/cameravitals/CameraRotationAndVitalsTest.kt) (9/9 tests passing):
- Contact PPG: **`0.003 ms/frame`** (`72.00 BPM` vs `72.0 BPM` truth)
- Facial rPPG (POS + CHROM): **`0.008 ms/frame`** (`64.00 BPM` vs `64.0 BPM` truth)
- Eulerian `80x96` Riesz RR: **`0.686 ms/frame`** (`16.01 br/min` vs `16.0 br/min` truth, `5` breaths)
- Thermal Airflow RR: **`0.022 ms/frame`** (`18.00 br/min` vs `18.0 br/min` truth, `5` breaths)
- Two-stage `ThermalFaceTracker`: **`6.290 ms/frame`** on `192x256` moving-head suite (`locked: true`)

Measured **Xiaomi Redmi 13C 5G (`23124RN87I`, `arm64-v8a`)** on-device CPU benchmark (`vitals_bench_result.json`, `passed: true`, zero crashes in `logcat`):
- Contact PPG: **`0.351 ms/frame`** (`72.00 BPM`, `SQI 1.000`)
- Facial rPPG (POS + CHROM): **`0.369 ms/frame`** (`64.00 BPM`, `SQI 1.000`)
- Eulerian `80x96` Riesz RR: **`9.978 ms/frame`** incl. synthetic frame generation loop (`16.01 br/min`, `SQI 1.000`)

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
