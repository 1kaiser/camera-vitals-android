# `:vitals-core` — Shared Kotlin Multiplatform Signal-Processing Engine

Zero-dependency Kotlin Multiplatform module compiling identically to **JVM** (`:app`), **WebAssembly (`wasmJs`)**, and **JavaScript (`js(IR)`)** ESM bundles (`web/`).

## Build Targets (`build.gradle.kts`)
- **`jvm()`**: Consumed directly by `:app` (Android Phone & Tablet).
- **`wasmJs`**: Emits `vitals-core-wasm.mjs` + `vitals-core-wasm.wasm` (`47 KB` binary, `60 KB` bundle) with TypeScript `.d.mts` declarations.
- **`js(IR)` (`useEsModules()`)**: Emits `vitals-core-js.mjs` (`140 KB` total bundle) as a standards-compliant fallback for browsers lacking WasmGC.

## DSP Modules (`src/commonMain/kotlin/com/example/cameravitals/core/`)

| File | Responsibility |
|---|---|
| [VitalsTypes.kt](src/commonMain/kotlin/com/example/cameravitals/core/VitalsTypes.kt) | Mode enums, physiological cutoff constants, `HeartRateEstimate`, `RespRateEstimate`, `DualVitalsSnapshot` |
| [TimeSeriesResampler.kt](src/commonMain/kotlin/com/example/cameravitals/core/TimeSeriesResampler.kt) | Converts irregular-FPS UVC webcam or mobile camera timestamps onto a uniform `30.0 Hz` grid |
| [SignalFilters.kt](src/commonMain/kotlin/com/example/cameravitals/core/SignalFilters.kt) | OLS linear detrending, `3x` moving-average motion-amplitude clamp, zero-phase `filtfilt` 4th-order Butterworth bandpass, Hann-windowed `4096`-pt radix-2 FFT, parabolic peak interpolation, spectral SNR/SQI |
| [PpgHeartRateEngine.kt](src/commonMain/kotlin/com/example/cameravitals/core/PpgHeartRateEngine.kt) | Bae et al. (2022) Contact Finger PPG across 5 ROIs (Full, L, R, T, B), `0.67 R + 0.33 G` channel weights (with saturated-red guard), `30-360 BPM` filter, `1st+2nd+3rd` harmonic score + best-SNR ROI selection |
| [RppgHeartRateEngine.kt](src/commonMain/kotlin/com/example/cameravitals/core/RppgHeartRateEngine.kt) | Contactless Facial rPPG via **POS** (`1.6 s` overlap-add) + **CHROM** cross-check (`40-210 BPM`) |
| [EulerianRespRateEngine.kt](src/commonMain/kotlin/com/example/cameravitals/core/EulerianRespRateEngine.kt) | 3-level Gaussian + 2D vertical Riesz spatial-phase optical flow, rigid-motion limiter, 5-region (`Full + 4 quadrants`) spectral-spatial FFT ensemble (`6-60 br/min`), and time-domain zero-crossing fallback (`SNR < -4.0 dB`) |
| [ThermalRespRateEngine.kt](src/commonMain/kotlin/com/example/cameravitals/core/ThermalRespRateEngine.kt) | Differential nostril-vs-reference temperature RR (`T_roi - T_ref`), NUC shutter step detector (`|ΔT| > 1.5 °C`), `0.10-1.00 Hz` bandpass FFT + zero-crossing fallback (`SNR < -4.0 dB`), flat-noise gating (`std < 0.015 °C`) |
| [VitalsSessionCoordinator.kt](src/commonMain/kotlin/com/example/cameravitals/core/VitalsSessionCoordinator.kt) | Mode routing (including `THERMAL_ONLY` and simultaneous RGB + Thermal RR agreement `Δ`), cached snapshots, and compact JSON serializer |

## Web Export Bridge (`src/webMain/kotlin/com/example/cameravitals/core/JsVitalsBridge.kt`)
Exposes top-level `@JsExport` primitives across both `wasmJs` and `js(IR)`:
- `initVitalsSession(modeId, targetDurationSec, torsoWidth, torsoHeight)`
- `resetVitalsSession()`
- `pushFingerPpgRois(timestampMs, ...15 RGB scalars)`
- `pushFaceRgb(timestampMs, r, g, b)`
- `pushTorsoLumaLatin1(timestampMs, lumaCodeUnits)` (packs `80x96` grayscale bytes 1:1 in UTF-16 code units `[0..255]`)
- `pushThermalTempSample(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC)`
- `getVitalsSnapshotJson(forceRecompute)`

## Tests
```bash
./gradlew --max-workers=3 :vitals-core:jvmTest :vitals-core:wasmJsNodeTest :vitals-core:jsNodeTest
```
All 6 synthetic tests in [VitalsCoreTest.kt](src/commonTest/kotlin/com/example/cameravitals/core/VitalsCoreTest.kt) (jittery-FPS Finger PPG with motion spikes, drifting-light Facial rPPG, `80x96` sub-pixel translating Torso RR, Thermal RR with FPA drift + `+3.5 °C` NUC jump, and uncovered-lens / flat-thermal / static-scene gating) pass on JVM, WasmJS, and JS.
