# Camera Vitals + Thermal — Clean-Room Cross-Platform HR, RR & Thermal Monitor

Standalone **Kotlin Multiplatform (`:vitals-core`)**, **Jetpack Compose Android (`:app`, Phone + Tablet + USB-C HT-203U Thermal)**, and **Zero-Bundler Offline Webcam PWA (`web/`)** for camera-based **Heart Rate (HR)**, **Front/Back RGB Respiratory Rate (RR)**, **Thermal Airflow RR**, and **lossless raw thermal frame recording**.

Implemented strictly clean-room from published peer-reviewed methods — never derived from or decompiled from proprietary Android APKs:
- **Contact Finger PPG (HR)** and **Contactless Upper-Torso Eulerian RR**: grounded in **Bae et al. (2022)**, *Prospective validation of smartphone-based heart rate and respiratory rate measurement algorithms*, *Communications Medicine* 2:40 (`doi:10.1038/s43856-022-00102-x`, `PMC9053269`), plus **Riesz Pyramid** phase-based optical flow (Wadhwa et al., 2014).
- **Contactless Facial rPPG (HR)** for desktop webcams and flashless tablets: **POS** (Wang et al., 2017) with **CHROM** (De Haan & Jeanne, 2013) cross-check.
- **USB-C Thermal Airflow RR & Lossless Raw Recording**: native Android USB Host Bulk-UVC driver supporting HT-203U / InfiRay / HIKMICRO (`256x192` radiometric Celsius) with differential FPA-drift-canceling nasal airflow tracking and `uint16` `.raw` capture.

> **General Wellness & Research Only:** This software is intended strictly for wellness experimentation and signal-processing research. It is **not** a medical device and must not be used for clinical diagnosis, triage, or medical decision-making. All video and thermal processing runs **100% locally on-device** with zero network upload.

---

## Cross-Surface Modality Matrix

| Mode | Camera & Sensors | Supported Surfaces | Core DSP Pipeline (`:vitals-core`) |
|---|---|---|---|
| **Finger PPG (HR)** (`finger_ppg`) | Rear camera + LED torch | Android Phones & flash-equipped Tablets (`:app`), mobile Chrome PWA | 5 spatial ROIs (Full, Left, Right, Top, Bottom), `0.67 R + 0.33 G`, `3x` MA clamp, `30-360 BPM` Butterworth bandpass, FFT + `1st+2nd+3rd` harmonic sum |
| **Dual Front/Back (HR + RR)** (`dual_rppg`) | **Front or Back** RGB camera (+ optional USB Thermal) | **Desktop/Laptop Webcams (`web/`)**, **Android Tablets (`:app`)**, **Android Phones (`:app`)** | Continuous auto-tracked face skin ROI (Camera2 ISP `STATISTICS_FACE_DETECT_MODE_SIMPLE` + YCbCr fallback / Browser `FaceDetector`), Bae et al. `2.5x / 1.4x` chest ROI w/ box-velocity compensation & Eulerian Riesz-pyramid flow (`6-60 br/min`), live `BreathCounter` (`INHALE`/`EXHALE`/`IDLE`), + Facial rPPG (`POS + CHROM`) |
| **Front/Back Chest RR** (`resp_only`) | **Front or Back** RGB camera (+ optional USB Thermal) | Phones, Tablets, Desktop Webcams | Auto-tracked or draggable `80x96` gravity-vertical luma patch, 3-level Riesz pyramid w/ box-velocity compensation & high-speed motion gate, 5-region ensemble + zero-crossing fallback + cumulative breath counter |
| **Thermal Airflow RR** (`thermal_only`) | USB-C HT-203U / InfiRay / HIK (`256x192`) or UVC thermal webcam | Android Phones/Tablets (`:app`) + Desktop PWA (`web/`) | Pure-Kotlin zero-ML `ThermalFaceTracker` (coarse warm-skin/neck-constriction lock + `64x64` DoG FFT sub-pixel phase correlation + `> 18 px/s` velocity gate), differential nostril vs cool-room `P20` `°C`, NUC step clamp, `0.10-1.00 Hz` bandpass + `BreathCounter` |

---

## Multi-Person Profiles & Breath Counting (`:app` & `web/`)

- **Live Breath Counting (`BreathCounter`)**: Tracks cumulative breaths (`breathCount`), instantaneous respiratory phase (`INHALE` / `EXHALE` / `IDLE`), and last breath interval (`s`) for both RGB Chest RR and Thermal Airflow RR using adaptive refractory hysteresis on the filtered signal (inverted polarity for thermal nostril cooling on inhalation).
- **100% On-Device Person Database & Face Matching (`FaceProfileMatcher`)**: Extracts an illumination-invariant `96`-dimensional normalized `YCbCr + |Gx|,|Gy| + local std` appearance descriptor from `32x32` face patches (live camera preview **or** uploaded/gallery photo).
  - **Android (`:app`)**: `SqliteProfileDatabase` (`camera_vitals_profiles.db`) persists people, avatar thumbnails, and timestamped vitals/breath sessions; raw thermal captures are grouped into `files/thermal_sessions/<profileSlug>/thermal_<timestamp>/` and exportable per person to CSV.
  - **Webcam PWA (`web/`)**: `IndexedDB v2` (`camera_vitals_db`) stores enrolled profiles & per-person sessions (`Person CSV`, `Run CSV`, `JSON`, `All People` filter).

---

## Lossless Raw Thermal Recording (`:app` & `web/`)

- **Android (`:app`)**: Tap **`Save .raw`** (runs at up to `25 FPS` on a dedicated non-blocking writer thread using `ArrayBlockingQueue(32)`) to save sessions under `files/thermal_sessions/<profileSlug>/thermal_<timestamp>/`:
  - `%08d_thermal.raw`: lossless little-endian `uint16` `256x192` matrix (`98,304` bytes)
  - `thermal_frames.csv`: synchronized timestamps, `min/roi/ref/center/max °C`, `hr_bpm`, `rgb_rr_br_min`, `thermal_rr_br_min`, `camera_facing`, `thermal_rot_deg`, `profile_slug`, `rgb_breath_count`, `thermal_breath_count`, and tracked normalized `thermal_face_box` / `thermal_nostril_box` / `rgb_face_box`
  - `session_meta.json`: resolution, calibration mode (`xtherm_lut` / `ht203u_linear` / `kelvin64`), orientation, breath totals, and tracked ROIs
- **Python loader for saved `.raw` frames**:
  ```python
  import numpy as np
  raw = np.fromfile("00000000_thermal.raw", dtype="<u2").reshape(192, 256)
  temp_c = (raw.astype(np.float32) - 4405.0) * 0.0373349 + 3.9  # HT-203U linear fit
  ```
- **Webcam PWA (`web/`)**: Connects any secondary UVC thermal camera alongside the primary webcam and exports packed `160x120` `.bin` frames + `thermal_frames.csv` + `thermal_session_meta.json`.

---

## Dual-Archetype Studio Design (`:app` & `web/`)

Both the Android Compose app and the Webcam PWA share an airy `#F3F5F9` light-studio card system with a live **`Card: Overlay` / `Card: Framed`** switcher in the top bar:
- **Overlay Hero (`Card: Overlay`)**: Edge-to-edge camera/thermal stage blending into a warm espresso (or golden-amber thermal) progressive bottom scrim with frosted micro-pills, 4-dot mode indicator, and pure-white pill CTA.
- **Framed White (`Card: Framed`)**: Elevated `#FFFFFF` `28dp`/`28px` cards with `12px`/`12dp` inset `18px`/`18dp`-rounded viewports/charts, `#F3F4F6` micro-tag pills, and `#4A372B` espresso badges & CTAs.

---

## Verified Desktop, Tablet, Phone PWA & Redmi 13C 5G Previews

<table>
<tr>
<td width="35%"><a href="docs/images/pwa_desktop_verify.png"><img src="docs/images/pwa_desktop_verify.png" alt="Desktop 1280x800 light-studio PWA Overlay Hero showing 72.0 BPM HR and 16.0 br/min RR via wasmJs worker" width="100%"></a></td>
<td width="31%"><a href="docs/images/pwa_desktop_framed_verify.png"><img src="docs/images/pwa_desktop_framed_verify.png" alt="Desktop 1280x800 Framed White card variant with espresso pill badges" width="100%"></a></td>
<td width="17%"><a href="docs/images/pwa_phone_verify.png"><img src="docs/images/pwa_phone_verify.png" alt="Phone 390x844 responsive light-studio PWA Overlay card layout" width="100%"></a></td>
<td width="17%"><a href="docs/images/pwa_tablet_verify.png"><img src="docs/images/pwa_tablet_verify.png" alt="Tablet 1024x768 two-pane light-studio PWA dashboard" width="100%"></a></td>
</tr>
</table>

---

## Measured Verification & Benchmarks

| Target / Suite | Workload / Input | Measured Result |
|---|---|---|
| **`:vitals-core:jvmTest`** | 9 synthetic unit tests (PPG, POS rPPG, Eulerian RR + box shift, Thermal RR + gate, `BreathCounter`, `ThermalFaceTracker`, `FaceProfileMatcher`) | **9/9 passed** |
| **`:vitals-core:wasmJsNodeTest`** | Same 9 synthetic unit tests in Node WasmGC | **9/9 passed** |
| **`:vitals-core:jsNodeTest`** | Same 9 synthetic unit tests in Node JS(IR) | **9/9 passed** |
| **`:app:testDebugUnitTest`** | 9 unit tests (rotations/inverse Camera2 mapping, YUV, `Xtherm` + `ThermalRawCodec`, per-profile `ThermalFrameRecorder`, SQLite CSV helper, `OnDeviceBenchmark`) | **9/9 passed**; host JVM: PPG **`0.003 ms`**, rPPG **`0.008 ms`**, RR **`0.686 ms`**, Thermal RR **`0.022 ms`**, `ThermalFaceTracker` **`6.290 ms/frame`** (`rgbBreaths=5`, `thermalBreaths=5`, `passed: true`) |
| **Redmi 13C 5G (`23124RN87I`) ADB** | Baseline on-device `OnDeviceBenchmark` (`arm64-v8a`) | PPG **`0.351 ms/frame`**, rPPG **`0.369 ms/frame`**, RR **`9.978 ms/frame`** incl. synthetic gen, `passed: true` *(updated breath-count + auto-track APK built cleanly as `app-debug.apk`)* |
| **Headless Chrome PWA (`verify_pwa_chrome.py`)** | Live `640x480 @ 30 FPS` `.y4m` stream in `wasmJs` Web Worker (`16s` + IndexedDB v2 enrollment check) | **`HR = 72.01 BPM`**, **`RR = 16.25 br/min`**, **`Breaths = 3 (INHALE)`**, **`Profiles = 2`**, `0` JS errors |
| **Android Debug APK (`:app:assembleDebug`)** | Gradle AGP `9.0.1` + Kotlin `2.3.20` + CameraX `1.3.1` + USB Host Bulk-UVC | Built `app-debug.apk` cleanly (`minSdk 24`, `targetSdk 36`) |

---

## Quick Start

### 1. Run All KMP & Android Tests + Build Debug APK
```bash
./gradlew --max-workers=3 \
  :vitals-core:jvmTest :vitals-core:wasmJsNodeTest :vitals-core:jsNodeTest \
  :app:testDebugUnitTest :app:assembleDebug
```

### 2. Run the Desktop / Tablet / Mobile Webcam PWA
```bash
./scripts/sync_web_core.sh
python3 -m http.server 8080 --directory web
```
See [web/README.md](web/README.md) for Tailscale HTTPS and GitHub Pages PWA deployment.

### 3. Deploy & Benchmark on Android Phone or Tablet via ADB
```bash
./scripts/install_and_bench_adb.sh
```
See [app/README.md](app/README.md) and [vitals-core/README.md](vitals-core/README.md) for module details.
