# Camera Vitals + Thermal — Clean-Room Cross-Platform HR, RR & Thermal Monitor

Standalone **Kotlin Multiplatform (`:vitals-core`)**, **Jetpack Compose Android (`:app`, Phone + Tablet + USB-C HT-203U Thermal)**, **Zero-Bundler Offline Webcam PWA (`web/`)**, and **Linux GNOME 48 Top-Bar Habit Tracker (`linux/`)** for real-time **Single & Multi-Person Heart Rate (PPG / Facial rPPG)**, **RGB Chest Respiratory Rate**, **Thermal Airflow RR**, **Live Breath Counting**, **MediaPipe 3D Head Pose**, and **lossless raw thermal recording**.

Implemented strictly clean-room from published peer-reviewed methods — never derived from or decompiled from proprietary Android APKs:
- **Multi-Person Simultaneous HR + RR (`MultiPersonVitalsCoordinator`):** Supports up to **4 people sitting together** in a single webcam or mobile camera frame (MediaPipe multi-face / Chrome `FaceDetector` / Camera2 `STATISTICS_FACES` / OpenCV Haar & connected-component YCbCr fallback) with **non-overlapping midpoint-clamped torso ROIs**, per-person `POS+CHROM` HR + `80x96` Riesz RR + live breath counting + `96`-D face profile matching across `:vitals-core`, `:app`, `web/`, and `linux/`.

---

## Scientific Foundation & Google Research Reference

If you are building, studying, or using this software for personal breathing/cardiorespiratory wellness, please read the primary peer-reviewed Google Health clinical validation study behind the finger-PPG and upper-torso respiratory-rate methods implemented clean-room in `:vitals-core`:

> **Bae, S.\*, Borac, S.\*, Emre, Y.\*, Wang, J.\*, Wu, J.\*, Kashyap, M., Kang, S.-H., Chen, L., Moran, M., Cannon, J., Teasley, E. S., Chai, A., Liu, Y., Wadhwa, N., Krainin, M., Rubinstein, M., Maciel, A., McConnell, M. V., Patel, S., Corrado, G. S., Taylor, J. A.†, Zhan, J.†, & Po, M. J.† (2022).**
> *"Prospective validation of smartphone-based heart rate and respiratory rate measurement algorithms."*
> **Communications Medicine**, 2, 40 (Nature Portfolio, April 2022).
> - **DOI:** [10.1038/s43856-022-00102-x](https://doi.org/10.1038/s43856-022-00102-x)
> - **Open-Access Full Text (PubMed Central):** [PMC9053269](https://pmc.ncbi.nlm.nih.gov/articles/PMC9053269/) • **PMID:** `35603304`

**Published Clinical Validation Highlights (`Bae et al., 2022`):**
- **Contact Finger PPG Heart Rate:** Mean Absolute Percentage Error (MAPE) of **`1.6%`** across `n = 95` participants evaluated both at rest and post-exercise, with consistent accuracy across skin-tone groups.
- **Contactless Chest Respiratory Rate:** Mean Absolute Error (MAE) of **`0.78 breaths/min`** across `n = 50` participants, including healthy adults and individuals with chronic respiratory conditions, using upper-torso `2.5x` face-width / `1.4x` face-height framing and spatial-phase motion extraction.

<details>
<summary><b>Companion Peer-Reviewed Algorithms &amp; Clean-Room Signal Mapping</b></summary>

1. **Riesz Pyramid Optical Flow for Chest RR:** Wadhwa, N., Rubinstein, M., Durand, F., & Freeman, W. T. (2014). *Riesz Pyramids for Fast Phase-Based Video Magnification.* IEEE ICCP / SIGGRAPH — forms the basis of [`EulerianRespRateEngine.kt`](vitals-core/src/commonMain/kotlin/com/example/cameravitals/core/EulerianRespRateEngine.kt).
2. **POS Facial rPPG Heart Rate:** Wang, W., den Brinker, A. C., Stuijk, S., & de Haan, G. (2017). *Algorithmic Principles of Remote PPG.* IEEE Transactions on Biomedical Engineering (`64(7)`, 1479–1491) — primary projector in [`RppgHeartRateEngine.kt`](vitals-core/src/commonMain/kotlin/com/example/cameravitals/core/RppgHeartRateEngine.kt).
3. **CHROM Chrominance Cross-Check:** de Haan, G., & Jeanne, V. (2013). *Robust Pulse Rate From Chrominance-Based rPPG.* IEEE Transactions on Biomedical Engineering (`60(10)`, 2878–2886) — used alongside POS for rPPG cross-checking under varying lighting.
4. **USB-C Thermal Airflow RR & Break Coach:** Clean-room nasal/nostril differential temperature RR (`ThermalFaceTracker` + `ThermalRespRateEngine`) and baseline-relative desk/apnea wellness monitoring (`BreakAdvisorEngine`).

</details>

> **General Wellness & Research Only:** This project is an independent clean-room research/wellness tool inspired by the open scientific literature above. It is **not** cleared by the FDA/CE or affiliated with Google Fit / Google Health, and must **not** be used for medical diagnosis, clinical triage, or treatment decisions. All camera, thermal, and face-profile data stay **100% locally on-device**.

---

## Quick Start & APK Download

### Download Android APK & Linux Taskbar Installer (GitHub Releases)
- **Latest Release:** [**`v1.4.0-vitals`**](https://github.com/1kaiser/camera-vitals-android/releases/latest) — asset **`camera-vitals-v1.4.0-debug.apk`** (`40 MiB`, `minSdk 24`, `targetSdk 36`, `arm64-v8a` Multi-Person up to 4 subjects + MediaPipe FaceLandmarker + USB-C HT-203U Bulk-UVC + Strict-Physiological Break Coach)
- **SHA-256:** `d25b2dcbc1635f5920991768f4b5d78ee73a997fd4339adb7ed00090ecbbb07d`
- **Xiaomi HyperOS note:** Uninstall any prior debug build of `com.example.cameravitals` before installing a new APK if package update confirmation is restricted.

### Run Locally (Gradle Tests, Webcam PWA, Linux Taskbar, ADB Deploy)
```bash
# 1. Run KMP + Android tests & assemble debug APK
./gradlew --max-workers=2 \
  :vitals-core:jvmTest :vitals-core:wasmJsNodeTest :vitals-core:jsNodeTest \
  :app:testDebugUnitTest :app:assembleDebug

# 2. Sync KMP Wasm/JS bundles & launch Desktop / Mobile Webcam PWA
./scripts/sync_web_core.sh
python3 -m http.server 8080 --directory web

# 3. Install & run Linux GNOME 48 top-bar respiration habit daemon
./linux/install_linux_habit_tracker.sh --enable

# 4. Install & run on-device benchmark over ADB
./scripts/install_and_bench_adb.sh
```

---

## Cross-Surface Modality Matrix

| Mode | Sensors | Supported Surfaces | Summary |
|---|---|---|---|
| **Dual Front/Back (`dual_rppg`)** | **Front or Back** RGB camera (+ optional USB Thermal) | Android Phones/Tablets (`:app`), Webcams (`web/`) | Auto-start Facial rPPG HR (`POS + CHROM`) + Upper-Torso Eulerian RR + `BreathCounter`, MediaPipe 3D pose cheek/sternum adaptation, optional Thermal RR fusion |
| **Finger PPG (+ Thermal RR)** (`finger_ppg`) | **Rear camera + LED torch** (+ simultaneous **USB-C Thermal** on `:app`) | Android Phones (`:app`), Mobile/Dual Webcams (`web/`) | Contact finger PPG HR at max camera FPS (`[30, 30]` AE lock) + full-screen USB-C Thermal Airflow RR with tap-to-swap corner PiP (`PPG • Tap` / `Swap ⇄`) |
| **Back PPG + Front Chest RR** (`dual_cam_ppg_rr`) | **Back Lens (PPG + Flash) + Front Lens (Chest RR)** concurrently | Concurrent-capable Android (`FEATURE_CAMERA_CONCURRENT`) & **Dual-Webcam PWA** (`web/`) | Simultaneous contact Finger PPG heart rate + contactless front-camera Eulerian chest RR + breath counting |
| **Chest RR Only** (`resp_only`) | Front or Back RGB camera (+ optional USB Thermal) | Phones, Tablets, Webcams | `80x96` Riesz-pyramid vertical flow (`6-60 br/min`) w/ box-velocity & pose motion gating |
| **Thermal Airflow RR** (`thermal_only`) | USB-C HT-203U / InfiRay / HIK (`256x192`) or UVC thermal cam | Android Phones/Tablets (`:app`) + Desktop PWA (`web/`) | Zero-ML `ThermalFaceTracker` + NUC-clamped differential nostril RR (`0.10-1.00 Hz`) |

---

## Verified Desktop, Full-Screen Option A & Tablet Previews

<table>
<tr>
<td width="33%"><a href="docs/images/pwa_desktop_verify.png"><img src="docs/images/pwa_desktop_verify.png" alt="Desktop 1280x800 light-studio PWA Overlay Hero showing 72.0 BPM HR and 15.9 br/min RR via wasmJs worker" width="100%"></a></td>
<td width="29%"><a href="docs/images/pwa_desktop_framed_verify.png"><img src="docs/images/pwa_desktop_framed_verify.png" alt="Desktop 1280x800 Framed White card variant with espresso pill badges" width="100%"></a></td>
<td width="19%"><a href="docs/images/pwa_fullscreen_verify.png"><img src="docs/images/pwa_fullscreen_verify.png" alt="Phone 390x844 Full-Screen Option A progressive scrim with overlaid Heart Rate, Chest RR, and translucent sparkline" width="100%"></a></td>
<td width="19%"><a href="docs/images/pwa_tablet_verify.png"><img src="docs/images/pwa_tablet_verify.png" alt="Tablet 1024x768 two-pane light-studio PWA dashboard" width="100%"></a></td>
</tr>
</table>

---

## Technical Details & Verified Benchmarks

<details>
<summary><b>Simultaneous Heart Rate + Respiratory Rate Modes &amp; Hardware Compatibility</b></summary>

- **Full-Screen Thermal RR + Back Finger PPG (`finger_ppg` + USB Thermal):** Because USB-C Bulk-UVC thermal cameras stream outside Android Camera2's ISP pipeline, they run concurrently with the rear camera + flash on all OTG devices (including **Redmi 13C 5G**) with zero resource contention. When USB thermal is streaming in Finger PPG mode, Thermal renders full-screen for nostril ROI positioning while Back Finger PPG runs in a compact top-right corner PiP (`PPG • Tap`), with one-tap stage swapping (`Swap ⇄`) and without restarting CameraX.
- **CameraX `ConcurrentCamera` (`dual_cam_ppg_rr`):** On Android devices advertising `PackageManager.FEATURE_CAMERA_CONCURRENT`, Android unlocks **`Back PPG + Front RR`**, binding rear `ImageAnalysis` (Finger PPG + torch + AE/AWB lock) concurrently with front `Preview + ImageAnalysis` (Chest RR + MediaPipe head pose). On single-ISP devices where each sensor reports `Resource cost: 100` (such as Redmi 13C 5G `MediaTek`), the hardware HAL enforces `sum(cost) <= 100`, so the mode stays cleanly gated behind `hasConcurrentCameras` while `Flip -> Back` (`Dual Back`) and `Finger PPG (+ Thermal)` provide full simultaneous HR + RR.
- **Desktop / Tablet Dual-Webcam PWA (`web/`):** Selecting **`Finger PPG (HR)`** in the `2nd Cam` role dropdown connects a second USB webcam/phone cam as the Contact Finger PPG HR sensor (`33 ms` polling) while the primary webcam measures Front Chest RR simultaneously.

</details>

<details>
<summary><b>DSP Engine, Hardware Max-FPS Pipeline &amp; MediaPipe 3D Head Pose (`Yaw / Pitch / Roll`)</b></summary>

- **Hardware Max-FPS Camera Lock (`CameraFpsSelector`):** Queries `CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES` per lens and selects the highest fixed FPS range (`[30, 30]` on Redmi 13C 5G instead of `[5, 30]`; `[60, 60]` on 60 Hz devices), preserved across `Preview`, `ImageAnalysis`, and `Camera2CameraControl` torch/lock updates. On PWA, `getUserMedia` requests `ideal: 60` FPS and applies `caps.frameRate.max` via `applyConstraints`.
- **Non-Blocking Real-Time Execution:** `MediaPipeFacePoseDetector` (`com.google.mediapipe:tasks-vision:0.10.26`, bundled `face_landmarker.task`) runs asynchronously on a dedicated `MediaPipePoseWorker` thread (`>= 120 ms` cadence) with a recycled-bitmap guard, keeping CameraX's `analysisExecutor` non-blocking. HR/RR FFT recomputations are time-throttled (`>= 250 ms` in `VitalsSessionCoordinator`), and Compose UI state updates are throttled (`>= 60 ms` ROI / `>= 120 ms` snapshots) while 100% of frames feed the DSP resampler.
- **3D Head Pose Compensation (`HeadPoseMath`):** Decomposes `facialTransformationMatrixes` (auto column/row-major + landmark fallback):
  - **`|yaw| > 12°`**: shifts rPPG ROI toward the camera-facing cheek (`LEFT_CHEEK` / `RIGHT_CHEEK`, drawn as a dashed sub-ROI).
  - **Chest Alignment & Roll Rectification**: anchors the chest ROI from chin landmark `152` with `-sin(roll) * 0.35 * faceH` sternum shift and rotates `32x32` face patches by `+roll` before descriptor matching.
  - **Profile Freeze & Angular Motion Gate**: pauses profile auto-switching when `|yaw| > 26°` or `|pitch| > 22°`, and motion-gates Eulerian + thermal engines when `|yaw| > 38°`, `|pitch| > 30°`, or angular speed exceeds `50°/s`.
  - **Dim-Light rPPG Margin**: allows facial POS + CHROM tracking down to `r > 5, g > 4, b > 2` under `33 ms` fixed indoor exposures.

</details>

<details>
<summary><b>Simultaneous Multi-Person Vitals (Up to 4 Subjects in Frame)</b></summary>

- **Cross-Surface Multi-Face Segmentation:** Detects and tracks up to **4 faces** concurrently on `:app` (MediaPipe `FaceLandmarker` `numFaces=4`, Camera2 `STATISTICS_FACES`, connected-component YCbCr fallback), `web/` (`FaceDetector` `maxDetectedFaces: 4` + `40x28` BFS fallback), and `linux/` (`haarcascade_frontalface_default` multi-scale + `cv2.connectedComponentsWithStats`).
- **Midpoint-Clamped Non-Overlapping Torso ROIs (`MultiPersonGeometryHelper`):** Places `Bae et al. (2022)` upper-torso boxes below each person's face/chin and clamps adjacent horizontal torso bounds at neighboring face-center midpoints so subjects sitting side-by-side never leak chest motion into each other's Eulerian ROI.
- **Independent DSP & Profile Binding (`MultiPersonVitalsCoordinator`):** Maintains independent IoU/centroid tracks (`Track #1..#4`), per-person `RppgHeartRateEngine` + `EulerianRespRateEngine` + `BreathCounter` instances, per-person `96`-D `FaceProfileMatcher` auto-identification, and color-coded overlays + group strips across Full-Screen HUD, Two-Pane Cards, and GNOME 48 Top-Bar Popup.

</details>

<details>
<summary><b>UI Architecture, Multi-Person DB, Breath Counting &amp; Lossless Raw Thermal Recording</b></summary>

- **Edge-to-Edge Option A Full-Screen HUD & Dual-Archetype Theme:** Launches directly into continuous auto-start capture on phones (`PreviewView.ScaleType.FILL_CENTER` / CSS `object-fit: cover` mapped via `FillCenterViewportMapper` & `WebcamController._getCoverTransform`) with frosted **Heart Rate**, **RGB Chest RR + Breath Count/Phase**, **Thermal RR + Δ**, translucent sparkline, live **`Pose Y/P/R`** pill, floating corner PiP, and warm espresso / golden-amber progressive scrim (`Charts` & `Card: Overlay` / `Card: Framed` switchers).
- **Live Breath Counting (`BreathCounter`):** Adaptive refractory hysteresis on filtered chest flow and inverted nasal thermal waveform outputs cumulative `breathCount`, `INHALE` / `EXHALE` / `IDLE` phase, and interval (`s`).
- **Strict-Physiological Respiration Break Coach (`BreakAdvisorEngine`):** Shared across Android/Tablet and Desktop PWA (`OS Alerts` Web Notifications + `Desk Low-CPU` background `~10 FPS` throttling). Learns per-person resting RR/HR (`90 s` calibration stored per profile) and suggests breaks **only** on physiological signals (zero fixed desk time cap):
  - **Screen Apnea / Irregular Shallow Breathing (`SCREEN_APNEA`):** Breath pause `>= 10 s` or inter-breath `CV >= 0.45` (or `CV >= 0.38` paired with `< 55%` thermal swing attenuation).
  - **Sustained Elevated RR Drift (`ELEVATED_RR_DRIFT` / `COMBINED_STRAIN`):** `25 s` rolling EWMA RR `>= max(1.20x, +3.0 br/min)` above personal baseline sustained `>= 60 s` (accelerated `1.35x` if HR `>= baseline + 8 BPM`), gated by motion/SQI checks (`SQI >= 0.35`, `!motionGated`).
  - **Auto-Reset on Natural Break (`>= 60 s` Away):** Stepping away from the desk pauses timers and clears accumulated strain, seated counters, and active suggestions once absent `>= 60 s`.
  - **Live 60 s Guided Breathing Pacer:** Interactive `6 br/min` (`4 s` Inhale / `6 s` Exhale) breathing ring synced live against detected `BreathPhase` (`% Sync`).
- **Linux Taskbar / GNOME 48 Top-Bar Habit Tracker (`linux/`):** Standalone background `/dev/video0` daemon (`vitals_habit_daemon.py` at `15 FPS`, `OMP_NUM_THREADS=3`) driving `:vitals-core` in Node 20+ (`vitals_core_node_runner.mjs`), persisting daily calm minutes, strain/apnea/drift episodes, completed resets, natural breaks, and multi-day streaks into SQLite (`habits.db`), with a native GNOME 48 top-bar pill + popup menu (`camera-vitals-habit@1kaiser`), `systemd --user` auto-start, and transparent V4L2 camera handoff when opening `http://127.0.0.1:8765/index.html`.
- **On-Device SQLite & IndexedDB v2 Person DB (`FaceProfileMatcher`):** Extracts illumination-invariant `96`-D `YCbCr + |Gx|,|Gy|` appearance descriptors (`32x32` live patch or photo upload) into `SqliteProfileDatabase` (`camera_vitals_profiles.db`, `DB_VERSION = 2` w/ learned resting baselines) on Android and `IndexedDB v2` (`camera_vitals_db`) in the PWA, with per-person CSV/JSON history export.
- **Lossless Raw Thermal Recorder (`ThermalFrameRecorder`):** Non-blocking `ArrayBlockingQueue(32)` saves up to `25 FPS` sessions under `files/thermal_sessions/<profileSlug>/thermal_<timestamp>/` containing `%08d_thermal.raw` (`uint16_le`, `256x192`, `98,304` B), `session_meta.json`, and `thermal_frames.csv` (including `rgb_breath_count`, `thermal_breath_count`, `thermal_face_box`, `thermal_nostril_box`, `rgb_face_box`, and `head_yaw_deg,head_pitch_deg,head_roll_deg`).
  ```python
  import numpy as np
  raw = np.fromfile("00000000_thermal.raw", dtype="<u2").reshape(192, 256)
  temp_c = (raw.astype(np.float32) - 4405.0) * 0.0373349 + 3.9  # HT-203U linear fit
  ```

</details>

<details>
<summary><b>Verified Tests, Benchmarks &amp; Live Redmi 13C 5G Hardware Measurements</b></summary>

| Target / Suite | Workload / Input | Measured Result |
|---|---|---|
| **`:vitals-core:jvmTest`** | 15 synthetic unit tests (PPG, POS rPPG, Eulerian RR + box shift, Thermal RR + gate, `BreathCounter`, `ThermalFaceTracker`, `FaceProfileMatcher`, `HeadPoseMath`, `CONCURRENT_BACK_PPG_FRONT_RR`, `MultiPersonVitalsCoordinator` 2-person separation, and `BreakAdvisorEngine` 90m calm/apnea/drift/pacer/away) | **15/15 passed** |
| **`:vitals-core:wasmJsNodeTest`** | Same 15 unit tests in Node WasmGC | **15/15 passed** |
| **`:vitals-core:jsNodeTest`** | Same 15 unit tests in Node JS(IR) | **15/15 passed** |
| **`:app:testDebugUnitTest`** | 14 unit tests (rotations/Camera2 inverse mapper, `FillCenterViewportMapper`, `CameraFpsSelector`, `HeadPoseMath`, `Xtherm` + `ThermalRawCodec`, `ThermalFrameRecorder` w/ pose CSV, `FINGER_PPG`+Thermal & Concurrent routing, `BreakAdvisorEngine` + `PersonProfile` baseline parity, `MultiPersonVitalsCoordinator`, `OnDeviceBenchmark`) | **14/14 passed** |
| **Headless Chrome PWA (`verify_pwa_chrome.py`)** | Auto-started `640x480 @ 30 FPS` `.y4m` stream + WASM Break Coach E2E + 2-person simultaneous stream (`72 BPM/16 br/m` left vs `60 BPM/12 br/m` right, `#multiPersonCard` = 2) | **`72.02 BPM / 15.99 br/m`** (1P), **`72.0/15.9` vs `60.0/11.9`** (2P) |
| **Linux Daemon + Habit DB (`test_linux_habit_tracker.py`)** | `HabitStore` SQLite + Node `:vitals-core` runner + 1P & 2P OpenCV `.y4m` -> HTTP `/api/status`, `/api/action`, `/api/telemetry`, `/api/habits/export.csv` + GNOME 48 check | **`72.01 / 15.84`** (1P), **`72.0/15.9` vs `60.0/11.9`** (2P), **`camera-vitals-habit.service` active** |
| **Redmi 13C 5G (`23124RN87I`) ADB** | Prior on-device `OnDeviceBenchmark` (`arm64-v8a`) + live `[30, 30]` Camera2 AE + USB-C HT-203U Thermal + MediaPipe XNNPACK | PPG **`0.212 ms`**, rPPG **`0.134 ms`**, RGB RR **`5.344 ms`** (`5` breaths), Thermal RR **`0.022 ms`** (`5` breaths), `ThermalFaceTracker` **`12.656 ms`** (`locked: true`), `raw_encode` **`0.482 ms`**, **`passed: true`**; live UI **`27 FPS`** w/ `Pose Y-22° P-3° R-13° • R-Cheek` |
| **Android Debug APK (`:app:assembleDebug`)** | Gradle AGP `9.0.1` + Kotlin `2.3.20` + CameraX `1.3.1` + MediaPipe `0.10.26` (`face_landmarker.task`) + Bulk-UVC | **`camera-vitals-v1.4.0-debug.apk`** (`40 MiB`, `minSdk 24`, `targetSdk 36`) |

</details>

See [app/README.md](app/README.md), [vitals-core/README.md](vitals-core/README.md), [web/README.md](web/README.md), and [linux/README.md](linux/README.md) for module-specific documentation.
