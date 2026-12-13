# Camera Vitals — Clean-Room Cross-Platform HR & RR Monitor

Standalone **Kotlin Multiplatform (`:vitals-core`)**, **Jetpack Compose Android (`:app`, Phone + Tablet)**, and **Zero-Bundler Offline Webcam PWA (`web/`)** for camera-based **Heart Rate (HR)** and **Respiratory Rate (RR)** estimation.

Implemented strictly clean-room from published peer-reviewed methods — never derived from or decompiled from proprietary Android APKs:
- **Contact Finger PPG (HR)** and **Contactless Upper-Torso Eulerian RR**: grounded in **Bae et al. (2022)**, *Prospective validation of smartphone-based heart rate and respiratory rate measurement algorithms*, *Communications Medicine* 2:40 (`doi:10.1038/s43856-022-00102-x`, `PMC9053269`), plus **Riesz Pyramid** phase-based optical flow (Wadhwa et al., 2014).
- **Contactless Facial rPPG (HR)** for desktop webcams and flashless tablets: **POS** (Wang et al., 2017) with **CHROM** (De Haan & Jeanne, 2013) cross-check.

> **General Wellness & Research Only:** This software is intended strictly for wellness experimentation and signal-processing research. It is **not** a medical device and must not be used for clinical diagnosis, triage, or medical decision-making. All video and pixel processing runs **100% locally on-device** with zero network upload.

---

## Cross-Surface Modality Matrix

| Mode | Camera & Lighting | Supported Surfaces | Core DSP Pipeline (`:vitals-core`) |
|---|---|---|---|
| **Finger PPG (HR)** (`finger_ppg`) | Rear camera + LED torch (or ambient light) | Android Phones & flash-equipped Tablets (`:app`), mobile Chrome PWA | 5 spatial ROIs (Full, Left, Right, Top, Bottom), `0.67 R + 0.33 G` channel weights, `3x` moving-average motion clamp, `30-360 BPM` zero-phase Butterworth bandpass, FFT with `1st+2nd+3rd` harmonic sum, highest-SNR ROI (`>= 0 dB`) |
| **Dual Webcam (HR + RR)** (`dual_rppg`) | Front camera / USB or built-in laptop webcam | **Desktop & Laptop Webcams (`web/`)**, **Android Tablets (`:app`)**, **Android Phones (`:app`)** | Simultaneous Facial rPPG (POS + CHROM cross-check, `40-210 BPM`) + Upper-Torso Eulerian Riesz-pyramid vertical optical flow with 5-region ensemble (`6-60 br/min`) |
| **Torso RR Only** (`resp_only`) | Front camera / Desktop webcam | Desktop Webcams, Tablets, Phones | 3-level Gaussian/Riesz pyramid (`80x96` gravity-vertical luma patch), 5-region ensemble (Full + 4 quadrants), `6-60 br/min` bandpass FFT + zero-crossing fallback when `SNR < -4.0 dB` |

---

## Verified Desktop, Tablet, Phone PWA & Redmi 13C 5G Previews

Captured from isolated headless Google Chrome running the live `web/` PWA against a deterministic `640x480 @ 30 FPS` `.y4m` synthetic webcam stream (`72.0 BPM` facial pulse + `16.0 br/min` `±1.8 px` vertical torso motion), plus live Android capture on **Xiaomi Redmi 13C 5G (`23124RN87I`)**:

<table>
<tr>
<td width="35%"><a href="docs/images/pwa_desktop_verify.png"><img src="docs/images/pwa_desktop_verify.png" alt="Desktop 1280x800 PWA showing 72.0 BPM HR and 16.0 br/min RR via wasmJs worker" width="100%"></a></td>
<td width="31%"><a href="docs/images/pwa_tablet_verify.png"><img src="docs/images/pwa_tablet_verify.png" alt="Tablet 1024x768 two-pane PWA dashboard" width="100%"></a></td>
<td width="17%"><a href="docs/images/pwa_phone_verify.png"><img src="docs/images/pwa_phone_verify.png" alt="Phone 390x844 single-column PWA layout" width="100%"></a></td>
<td width="17%"><a href="docs/images/android_redmi13c_ppg.png"><img src="docs/images/android_redmi13c_ppg.png" alt="Redmi 13C 5G Android Finger PPG screen" width="100%"></a></td>
</tr>
</table>

- **Desktop ([pwa_desktop_verify.png](docs/images/pwa_desktop_verify.png))**: `1280x800`, `wasmJs` Web Worker (`0.7-1.9 ms/frame`) recovering **`72.0 BPM`** (`SQI 100%`, `SNR 30.8 dB`) and **`16.0 br/min`** (`SQI 85%`, `SNR 7.5 dB`).
- **Tablet ([pwa_tablet_verify.png](docs/images/pwa_tablet_verify.png))**: `1024x768` two-pane split dashboard.
- **Mobile PWA ([pwa_phone_verify.png](docs/images/pwa_phone_verify.png))**: `390x844` responsive vertical layout keeping camera framing and live HR/RR KPIs above the fold.
- **Android Redmi 13C 5G ([android_redmi13c_ppg.png](docs/images/android_redmi13c_ppg.png))**: Native Jetpack Compose + CameraX Finger PPG mode (`Xiaomi 23124RN87I`, `arm64-v8a`).

---

## Measured Verification & Benchmarks

| Target / Suite | Workload / Input | Measured Result |
|---|---|---|
| **`:vitals-core:jvmTest`** | 4 synthetic unit tests (`PPG`, `POS rPPG`, `Eulerian RR`, gating) | **4/4 passed** |
| **`:vitals-core:wasmJsNodeTest`** | Same 4 synthetic unit tests in Node WasmGC | **4/4 passed** |
| **`:vitals-core:jsNodeTest`** | Same 4 synthetic unit tests in Node JS(IR) | **4/4 passed** |
| **Host JVM Throughput (`:app:testDebugUnitTest`)** | 20 s PPG (`72 BPM`), rPPG (`64 BPM`), `80x96` Eulerian RR (`16 br/min`) | PPG **`0.002 ms/frame`** (`72.00 BPM`), rPPG **`0.011 ms/frame`** (`64.00 BPM`), RR **`0.919 ms/frame`** (`16.01 br/min`) |
| **Redmi 13C 5G On-Device (`OnDeviceBenchmark.kt`)** | `Xiaomi 23124RN87I` (`arm64-v8a`) synthetic 20 s streams via ADB | PPG **`0.351 ms/frame`** (`72.00 BPM`, `SQI 1.000`), rPPG **`0.369 ms/frame`** (`64.00 BPM`, `SQI 1.000`), RR **`9.978 ms/frame`** incl. synthetic frame gen (`16.01 br/min`, `SQI 1.000`), **`passed: true`** |
| **Headless Chrome PWA (`scripts/verify_pwa_chrome.py`)** | Live `640x480 @ 30 FPS` `.y4m` stream in `wasmJs` Web Worker | **`HR = 71.98–72.01 BPM`**, **`RR = 15.78–15.94 br/min`**, `0.7–1.9 ms/frame`, `0` JS errors |
| **JS(IR) Fallback Check (Node ESM)** | `web/vendor/vitals-core/js/vitals-core-js.mjs` (`72.0 BPM` rPPG) | **`72.0 BPM`**, `SQI = 1.0` |
| **Android Debug APK (`:app:assembleDebug`)** | Gradle AGP `9.0.1` + Kotlin `2.3.20` + CameraX `1.3.1` | Built `app-debug.apk` cleanly (`minSdk 24`, `targetSdk 36`, `21 MB`) |

---

## Repository Structure

```text
camera-vitals-android/
├── vitals-core/            # Shared Kotlin Multiplatform DSP engine (jvm + wasmJs + js)
│   ├── src/commonMain/...  # TimeSeriesResampler, SignalFilters, Ppg/Rppg/Eulerian engines
│   ├── src/webMain/...     # Top-level @JsExport bridge (JsVitalsBridge.kt)
│   └── src/commonTest/...  # Cross-target synthetic unit tests
├── app/                    # Android Phone + Tablet Jetpack Compose + CameraX app
│   └── src/main/...        # CameraVitalsAnalyzer, Adaptive VitalsScreen, Benchmark, CSV export
├── web/                    # Zero-bundler installable offline Desktop/Tablet/Mobile PWA
│   ├── vendor/vitals-core/ # Synced wasmJs (60 KB) + js(IR) fallback (140 KB) ES modules
│   ├── src/                # vitals-worker.js, webcam-controller.js, storage-export.js, app.js
│   ├── manifest.webmanifest
│   └── sw.js
├── scripts/                # sync_web_core.sh, verify_pwa_chrome.py, install_and_bench_adb.sh
├── docs/images/            # Verified Desktop, Tablet, and Phone Chrome PWA screenshots
└── references/             # Symlink to open-access Bae et al. (2022) PDF
```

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
# Optional after editing :vitals-core: sync updated wasmJs & js(IR) bundles
./scripts/sync_web_core.sh

# Serve locally (works directly in desktop Chrome/Edge/Firefox on http://localhost:8080)
python3 -m http.server 8080 --directory web
```
See [web/README.md](web/README.md) for Tailscale HTTPS LAN testing and GitHub Pages hosting.

### 3. Deploy & Benchmark on Android Phone or Tablet via ADB
```bash
./scripts/install_and_bench_adb.sh
# Optional screenshot capture after benchmark:
./scripts/install_and_bench_adb.sh --screenshots
```
See [app/README.md](app/README.md) and [vitals-core/README.md](vitals-core/README.md) for module-level details.
