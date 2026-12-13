# `:vitals-core` — Shared Kotlin Multiplatform Signal-Processing Engine

Zero-dependency Kotlin Multiplatform module compiling identically to **JVM** (`:app`), **WebAssembly (`wasmJs`)**, and **JavaScript (`js(IR)`)** ESM bundles (`web/`).

## Build Targets (`build.gradle.kts`)
- **`jvm()`**: Consumed directly by `:app` (Android Phone & Tablet).
- **`wasmJs`**: Emits `vitals-core-wasm.mjs` + `vitals-core-wasm.wasm` (`47 KB` binary, `60 KB` bundle) with TypeScript `.d.mts` declarations.
- **`js(IR)` (`useEsModules()`)**: Emits `vitals-core-js.mjs` (`140 KB` total bundle) as a standards-compliant fallback for browsers lacking WasmGC.

## DSP Modules (`src/commonMain/kotlin/com/example/cameravitals/core/`)

| File | Responsibility |
|---|---|
| [VitalsTypes.kt](src/commonMain/kotlin/com/example/cameravitals/core/VitalsTypes.kt) | Mode enums (incl. `CONCURRENT_BACK_PPG_FRONT_RR`), `BreathPhase`, `TrackedBox`, physiological cutoff constants, `HeartRateEstimate`, `RespRateEstimate`, `DualVitalsSnapshot` |
| [TimeSeriesResampler.kt](src/commonMain/kotlin/com/example/cameravitals/core/TimeSeriesResampler.kt) | Converts irregular-FPS UVC webcam or mobile camera timestamps onto a uniform `30.0 Hz` grid |
| [SignalFilters.kt](src/commonMain/kotlin/com/example/cameravitals/core/SignalFilters.kt) | OLS linear detrending, `3x` moving-average motion-amplitude clamp, zero-phase `filtfilt` 4th-order Butterworth bandpass, Hann-windowed `4096`-pt radix-2 FFT, parabolic peak interpolation, spectral SNR/SQI |
| [BreathCounter.kt](src/commonMain/kotlin/com/example/cameravitals/core/BreathCounter.kt) | Cumulative refractory hysteresis breath cycle counter (`breathCount`, `INHALE` / `EXHALE` / `IDLE`, `lastBreathIntervalSec`) with polarity option for RGB chest vs thermal nasal airflow |
| [PpgHeartRateEngine.kt](src/commonMain/kotlin/com/example/cameravitals/core/PpgHeartRateEngine.kt) | Bae et al. (2022) Contact Finger PPG across 5 ROIs (Full, L, R, T, B), `0.67 R + 0.33 G` channel weights (with saturated-red guard), `30-360 BPM` filter, `1st+2nd+3rd` harmonic score + best-SNR ROI selection |
| [RppgHeartRateEngine.kt](src/commonMain/kotlin/com/example/cameravitals/core/RppgHeartRateEngine.kt) | Contactless Facial rPPG via **POS** (`1.6 s` overlap-add) + **CHROM** cross-check (`40-210 BPM`, dim-light floor `r > 5, g > 4, b > 2`) |
| [EulerianRespRateEngine.kt](src/commonMain/kotlin/com/example/cameravitals/core/EulerianRespRateEngine.kt) | 3-level Gaussian + 2D vertical Riesz spatial-phase optical flow, tracked `boxDyPatchPx` rigid-shift compensation & velocity gate, 5-region spectral-spatial FFT ensemble (`6-60 br/min`), zero-crossing fallback, + `BreathCounter` |
| [ThermalRespRateEngine.kt](src/commonMain/kotlin/com/example/cameravitals/core/ThermalRespRateEngine.kt) | Differential nostril-vs-reference temperature RR (`T_roi - T_ref`), NUC shutter step detector (`|ΔT| > 1.5 °C`), motion-gated hold, `0.10-1.00 Hz` bandpass FFT + zero-crossing fallback, flat-noise gating, + `BreathCounter` |
| [ThermalFaceTracker.kt](src/commonMain/kotlin/com/example/cameravitals/core/ThermalFaceTracker.kt) | Pure-Kotlin zero-ML two-stage thermal head/nostril/cheek/chest tracker (`orientTempGrid`, 2x warm-skin + neck-constriction coarse lock, `64x64` DoG FFT phase correlation, `> 18 px/s` velocity gate, cool-room `P20` ref) |
| [FaceProfileMatcher.kt](src/commonMain/kotlin/com/example/cameravitals/core/FaceProfileMatcher.kt) | Pure-Kotlin `96`-D illumination-invariant `YCbCr + |Gx|,|Gy|` face descriptor extractor (`32x32` RGB patch) and L2 cosine profile matcher |
| [HeadPoseMath.kt](src/commonMain/kotlin/com/example/cameravitals/core/HeadPoseMath.kt) | 4x4 transformation matrix & landmark 3D head pose solver (`Yaw`/`Pitch`/`Roll`), angular velocity motion gate (`>50°/s`), active camera-facing cheek ROI selection (`|yaw|>12°`), roll/chin-compensated chest sternum placement, and steep-pose profile freeze (`|yaw|>26°` or `|pitch|>22°`) |
| [BreakAdvisorEngine.kt](src/commonMain/kotlin/com/example/cameravitals/core/BreakAdvisorEngine.kt) | Strict-physiological desktop/mobile Break Coach (`CALIBRATING`/`MONITORING`/`SUGGESTED`/`PACING`/`SNOOZED`/`AWAY`/`COOLDOWN`): personal baseline (`90s`), `SCREEN_APNEA` & sustained `ELEVATED_RR_DRIFT` triggers with zero fixed time cap, `>=60s` away auto-reset, and live `BreathPhase`-synced 60s guided breathing pacer |
| [VitalsSessionCoordinator.kt](src/commonMain/kotlin/com/example/cameravitals/core/VitalsSessionCoordinator.kt) | Time-throttled (`>= 250 ms`) HR/RR recomputation, simultaneous Finger PPG + Thermal/Concurrent Chest RR routing, `boxDyPatchPx`/`motionGated`, and JSON serializer |
| [MultiPersonVitalsCoordinator.kt](src/commonMain/kotlin/com/example/cameravitals/core/MultiPersonVitalsCoordinator.kt) | Simultaneous multi-person segmentation geometry (`MultiPersonGeometryHelper.computeNonOverlappingBoxes`, neighbor-midpoint torso clamping) and up-to-4 independent track DSP + `FaceProfileMatcher` slots (`MultiPersonVitalsCoordinator`) |

## Web Export Bridge (`src/webMain/kotlin/com/example/cameravitals/core/JsVitalsBridge.kt`)
Exposes top-level `@JsExport` primitives across both `wasmJs` and `js(IR)`:
- `initVitalsSession(modeId, targetDurationSec, torsoWidth, torsoHeight)`
- `resetVitalsSession()`
- `pushFingerPpgRois(timestampMs, ...15 RGB scalars)`
- `pushFaceRgb(timestampMs, r, g, b)`
- `pushTorsoLumaLatin1(timestampMs, lumaCodeUnits)` & `pushTorsoLumaLatin1WithShift(timestampMs, lumaCodeUnits, boxDyPatchPx, motionGated)`
- `pushThermalTempSample(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC)` & `pushThermalTempSampleGated(..., motionGated)`
- `extractFaceDescriptorCsv(rgbLatin1)` & `matchFaceDescriptorJson(queryCsv, profilesPipeCsv, minScore, minMargin)`
- `evalHeadPoseFromMatrixJson(matrixCsv, mirrorHorizontal)`
- `resetBreakAdvisor(...)`, `updateBreakAdvisorJson(...)`, `snoozeBreakAdvisorJson(...)`, `dismissBreakAdvisorJson(...)`, `startBreakPacerJson(...)`, `stopBreakPacerJson()`, `getBreakAdvisorJson()`
- `initMultiPersonSession(...)`, `resetMultiPersonSession()`, `matchOrCreatePersonTrack(...)`, `pushMultiPersonFrameLatin1(...)`, `assignMultiPersonProfile(...)`, `pruneMultiPersonTracks(ts)`, `getMultiPersonSnapshotJson(forceRecompute)`
- `getVitalsSnapshotJson(forceRecompute)`

## Tests
```bash
./gradlew --max-workers=3 :vitals-core:jvmTest :vitals-core:wasmJsNodeTest :vitals-core:jsNodeTest
```
All 15 synthetic tests in [VitalsCoreTest.kt](src/commonTest/kotlin/com/example/cameravitals/core/VitalsCoreTest.kt) (including `multiPersonCoordinatorSeparatesTwoSimultaneousSubjects` separating two simultaneous `72 BPM / 16 br/min` vs `60 BPM / 12 br/min` subjects alongside all Bae et al. 2022 PPG/rPPG/Eulerian/Thermal/BreakCoach suites) pass identically on JVM, WasmJS, and JS.
