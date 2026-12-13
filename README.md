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
| **Dual Front/Back (HR + RR)** (`dual_rppg`) | **Front or Back** RGB camera (+ optional USB Thermal) | **Desktop/Laptop Webcams (`web/`)**, **Android Tablets (`:app`)**, **Android Phones (`:app`)** | Facial rPPG (`POS + CHROM`, `40-210 BPM`) + Upper-Torso Eulerian Riesz-pyramid vertical flow (`6-60 br/min`) + concurrent Thermal RR (`Δ` cross-check) |
| **Front/Back Chest RR** (`resp_only`) | **Front or Back** RGB camera (+ optional USB Thermal) | Phones, Tablets, Desktop Webcams | 3-level Gaussian/Riesz pyramid (`80x96` gravity-vertical luma patch), 5-region spectral-spatial ensemble, `6-60 br/min` bandpass + zero-crossing fallback (`SNR < -4.0 dB`) |
| **Thermal Airflow RR** (`thermal_only`) | USB-C HT-203U / InfiRay / HIK (`256x192`) or UVC thermal webcam | Android Phones/Tablets (`:app`) + Desktop PWA (`web/`) | Differential nostril-vs-reference `°C` (`T_roi - T_ref`), NUC shutter step clamp (`|ΔT| > 1.5 °C`), `0.10-1.00 Hz` bandpass FFT + zero-crossing fallback |

---

## Lossless Raw Thermal Recording (`:app` & `web/`)

- **Android (`:app`)**: Tap **`Save .raw`** (runs at up to `25 FPS` on a dedicated non-blocking writer thread using `ArrayBlockingQueue(32)`) to save sessions under `files/thermal_sessions/thermal_<timestamp>/`:
  - `%08d_thermal.raw`: lossless little-endian `uint16` `256x192` matrix (`98,304` bytes)
  - `thermal_frames.csv`: synchronized timestamps, `min/roi/ref/center/max °C`, `hr_bpm`, `rgb_rr_br_min`, `thermal_rr_br_min`, `camera_facing`, `thermal_rot_deg`
  - `session_meta.json`: resolution, calibration mode (`xtherm_lut` / `ht203u_linear` / `kelvin64`), orientation, and thermal ROI rectangle
- **Python loader for saved `.raw` frames**:
  ```python
  import numpy as np
  raw = np.fromfile("00000000_thermal.raw", dtype="<u2").reshape(192, 256)
  temp_c = (raw.astype(np.float32) - 4405.0) * 0.0373349 + 3.9  # HT-203U linear fit
  ```
- **Webcam PWA (`web/`)**: Connects any secondary UVC thermal camera alongside the primary webcam and exports packed `160x120` `.bin` frames + `thermal_frames.csv` + `thermal_session_meta.json`.

---

## Verified Desktop, Tablet, Phone PWA & Redmi 13C 5G Previews

<table>
<tr>
<td width="35%"><a href="docs/images/pwa_desktop_verify.png"><img src="docs/images/pwa_desktop_verify.png" alt="Desktop 1280x800 PWA showing 72.0 BPM HR and 16.2 br/min RR via wasmJs worker" width="100%"></a></td>
<td width="31%"><a href="docs/images/pwa_tablet_verify.png"><img src="docs/images/pwa_tablet_verify.png" alt="Tablet 1024x768 two-pane PWA dashboard" width="100%"></a></td>
<td width="17%"><a href="docs/images/pwa_phone_verify.png"><img src="docs/images/pwa_phone_verify.png" alt="Phone 390x844 single-column PWA layout" width="100%"></a></td>
<td width="17%"><a href="docs/images/android_redmi13c_ppg.png"><img src="docs/images/android_redmi13c_ppg.png" alt="Redmi 13C 5G Android Finger PPG screen" width="100%"></a></td>
</tr>
</table>

---

## Measured Verification & Benchmarks

| Target / Suite | Workload / Input | Measured Result |
|---|---|---|
| **`:vitals-core:jvmTest`** | 6 synthetic unit tests (PPG, POS rPPG, Eulerian RR, Thermal RR w/ NUC jump, gating) | **6/6 passed** |
| **`:vitals-core:wasmJsNodeTest`** | Same 6 synthetic unit tests in Node WasmGC | **6/6 passed** |
| **`:vitals-core:jsNodeTest`** | Same 6 synthetic unit tests in Node JS(IR) | **6/6 passed** |
| **`:app:testDebugUnitTest`** | 6 unit tests (rotations, YUV, `Xtherm` + `ThermalRawCodec`, `ThermalFrameRecorder`, host benchmark) | **6/6 passed**; host JVM: PPG **`0.005 ms`**, rPPG **`0.010 ms`**, RR **`0.617 ms`**, Thermal **`0.001 ms/frame`** |
| **Redmi 13C 5G (`23124RN87I`) ADB** | On-device `OnDeviceBenchmark.kt` (`arm64-v8a`) | PPG **`0.351 ms/frame`** (`72.00 BPM`), rPPG **`0.369 ms/frame`** (`64.00 BPM`), RR **`9.978 ms/frame`** incl. synthetic gen (`16.01 br/min`), **`passed: true`** *(note: physical USB-C HT-203U live dongle capture awaits interactive plug-in)* |
| **Headless Chrome PWA (`verify_pwa_chrome.py`)** | Live `640x480 @ 30 FPS` `.y4m` stream in `wasmJs` Web Worker | **`HR = 72.01 BPM`**, **`RR = 16.18 br/min`**, `1.4–1.5 ms/frame`, `0` JS errors |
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
