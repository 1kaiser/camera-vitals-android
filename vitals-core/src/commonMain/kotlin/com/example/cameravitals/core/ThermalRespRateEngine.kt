package com.example.cameravitals.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Thermal-camera airflow Respiratory Rate (RR) estimator for radiometric/UVC thermal
 * cameras (e.g., HT-203U, InfiRay, HIKMICRO) or grayscale UVC thermal video streams.
 *
 * Pipeline:
 * - Differential nostril-vs-reference temperature (`deltaTempC = roiMeanTempC - refMeanTempC`)
 *   to cancel global microbolometer FPA drift and ambient temperature shifts
 * - NUC shutter step-jump detector (`|delta| > 1.5 °C`) + 3x MA spike clamp
 * - Uniform 30.0 Hz resampling -> OLS linear detrend -> 4th-order Butterworth bandpass (0.10-1.00 Hz)
 * - 4096-pt Hann-windowed FFT + parabolic peak interpolation + zero-crossing fallback (SNR < -4.0 dB)
 */
class ThermalRespRateEngine {
    // Channel 0 = differential (roi - ref) temperature; Channel 1 = raw roiMeanTempC
    private val resampler = TimeSeriesResampler(channelCount = 2, maxBufferSec = 45.0)
    private var lastRoiTempC: Double = 0.0
    private var lastMinTempC: Double = 0.0
    private var lastMaxTempC: Double = 0.0
    private var prevRawTempC: Double = Double.NaN
    private var nucStepFlag: Boolean = false
    private var lastDiffTemp: Double = 0.0
    private var hasValidDiff: Boolean = false
    private var lastMotionGated: Boolean = false
    private val breathCounter = BreathCounter(invertThermalPolarity = true)

    fun reset() {
        resampler.clear()
        lastRoiTempC = 0.0
        lastMinTempC = 0.0
        lastMaxTempC = 0.0
        prevRawTempC = Double.NaN
        nucStepFlag = false
        lastDiffTemp = 0.0
        hasValidDiff = false
        lastMotionGated = false
        breathCounter.reset()
    }

    fun elapsedSeconds(): Double = resampler.elapsedSeconds()

    fun hasSamples(): Boolean = resampler.size() > 0

    fun addThermalSample(
        timestampMs: Double,
        roiMeanTempC: Double,
        refMeanTempC: Double = Double.NaN,
        minTempC: Double = roiMeanTempC,
        maxTempC: Double = roiMeanTempC,
        motionGated: Boolean = false
    ): Boolean {
        if (!roiMeanTempC.isFinite()) return false
        lastMotionGated = motionGated
        val rawDiff = if (refMeanTempC.isFinite()) roiMeanTempC - refMeanTempC else roiMeanTempC

        // Hold last valid differential reading during rapid head relocation so relocation steps
        // do not ring the 0.10 Hz lower filter edge.
        val diffTemp = if (motionGated && hasValidDiff) {
            lastDiffTemp
        } else {
            lastDiffTemp = rawDiff
            hasValidDiff = true
            rawDiff
        }

        if (!motionGated) {
            if (prevRawTempC.isFinite() && abs(roiMeanTempC - prevRawTempC) > 1.5) {
                nucStepFlag = true
            }
            prevRawTempC = roiMeanTempC
        }
        lastRoiTempC = roiMeanTempC
        if (minTempC.isFinite()) lastMinTempC = minTempC
        if (maxTempC.isFinite()) lastMaxTempC = maxTempC

        return resampler.addSample(timestampMs, doubleArrayOf(diffTemp, roiMeanTempC))
    }

    fun estimate(targetDurationSec: Double = VitalsConstants.DEFAULT_MEASUREMENT_SEC): ThermalRespRateEstimate {
        val elapsed = resampler.elapsedSeconds()
        val fps = resampler.effectiveFps()

        val resampled = resampler.resampleUniform(
            targetRateHz = VitalsConstants.TARGET_SAMPLE_RATE_HZ,
            windowSec = targetDurationSec
        ) ?: return ThermalRespRateEstimate(
            breathsPerMin = 0.0,
            snrDb = -20.0,
            confidenceSqi = 0.0,
            qualityLevel = SignalQualityLevel.POOR,
            effectiveFps = fps,
            roiMeanTempC = lastRoiTempC,
            roiSwingTempC = 0.0,
            minTempC = lastMinTempC,
            maxTempC = lastMaxTempC,
            nucStepClamped = nucStepFlag,
            usedZeroCrossingFallback = false,
            status = if (resampler.size() == 0) VitalStatus.WAITING_CONTACT else VitalStatus.STABILIZING,
            spectrumHz = FloatArray(0),
            spectrumPower = FloatArray(0),
            waveform = FloatArray(0)
        )

        val fs = VitalsConstants.TARGET_SAMPLE_RATE_HZ
        val n = resampled.uniformCount
        val minSamples = (VitalsConstants.MIN_RR_ESTIMATE_SEC * fs).toInt()
        if (n < minSamples) {
            return ThermalRespRateEstimate(
                breathsPerMin = 0.0,
                snrDb = -20.0,
                confidenceSqi = 0.0,
                qualityLevel = SignalQualityLevel.POOR,
                effectiveFps = resampled.effectiveFps,
                roiMeanTempC = lastRoiTempC,
                roiSwingTempC = 0.0,
                minTempC = lastMinTempC,
                maxTempC = lastMaxTempC,
                nucStepClamped = nucStepFlag,
                usedZeroCrossingFallback = false,
                status = VitalStatus.STABILIZING,
                spectrumHz = FloatArray(0),
                spectrumPower = FloatArray(0),
                waveform = SignalFilters.tailNormalizedWaveform(SignalFilters.detrendLinear(resampled.channels[0]))
            )
        }

        val detrended = SignalFilters.detrendLinear(resampled.channels[0])
        val clamped = SignalFilters.clampMotionSpikes(
            detrended,
            multiplier = VitalsConstants.MOTION_CLAMP_MULTIPLIER,
            maWindow = 15
        )
        val filtered = SignalFilters.butterworthBandpassFiltFilt(
            clamped,
            fs = fs,
            lowHz = VitalsConstants.RR_FILTER_MIN_HZ,
            highHz = VitalsConstants.RR_FILTER_MAX_HZ
        )

        val stdC = SignalFilters.std(filtered)
        val swingC = computePeakToPeakSwing(filtered)
        val previewWave = SignalFilters.tailNormalizedWaveform(filtered)

        // Gate flat thermal scenes (< 0.015 °C breathing oscillation)
        if (stdC < 0.015) {
            return ThermalRespRateEstimate(
                breathsPerMin = 0.0,
                snrDb = -20.0,
                confidenceSqi = 0.0,
                qualityLevel = SignalQualityLevel.POOR,
                effectiveFps = resampled.effectiveFps,
                roiMeanTempC = lastRoiTempC,
                roiSwingTempC = swingC,
                minTempC = lastMinTempC,
                maxTempC = lastMaxTempC,
                nucStepClamped = nucStepFlag,
                usedZeroCrossingFallback = false,
                status = VitalStatus.LOW_QUALITY,
                spectrumHz = FloatArray(0),
                spectrumPower = FloatArray(0),
                waveform = previewWave,
                breathCount = breathCounter.count,
                breathPhase = BreathPhase.IDLE,
                lastBreathIntervalSec = breathCounter.lastIntervalSec
            )
        }

        breathCounter.updateFromBandpassed(
            windowStartMs = resampled.windowStartMs,
            fs = fs,
            filtered = filtered,
            minAbsAmp = 0.015,
            motionGated = lastMotionGated
        )

        val power = SignalFilters.hannPowerSpectrum(filtered, minFftSize = 4096)
        val fftSize = (power.size - 1) * 2
        val df = fs / fftSize

        val kMin = max(1, (VitalsConstants.RR_FILTER_MIN_HZ / df).toInt())
        val kMax = min(power.size - 1, (VitalsConstants.RR_FILTER_MAX_HZ / df).toInt())
        var bestBin = kMin
        var bestVal = -1.0
        for (k in kMin..kMax) {
            if (power[k] > bestVal) {
                bestVal = power[k]
                bestBin = k
            }
        }

        val peakHz = SignalFilters.parabolicPeakHz(power, bestBin, df)
            .coerceIn(VitalsConstants.RR_FILTER_MIN_HZ, VitalsConstants.RR_FILTER_MAX_HZ)
        val fftRr = peakHz * 60.0

        val snrRes = SignalFilters.computeSpectralSnr(
            power = power,
            df = df,
            peakHz = peakHz,
            bandMinHz = VitalsConstants.RR_FILTER_MIN_HZ,
            bandMaxHz = VitalsConstants.RR_FILTER_MAX_HZ,
            halfWidthHz = 0.06,
            includeHarmonic2 = false
        )

        var finalRr = fftRr
        var usedZc = false
        if (snrRes.snrDb < VitalsConstants.RR_ZERO_CROSSING_FALLBACK_SNR_DB) {
            val zcRr = estimateZeroCrossingRr(filtered, fs)
            if (zcRr != null && zcRr in 6.0..60.0) {
                finalRr = zcRr
                usedZc = true
            }
        }

        val (specHz, specPwr) = SignalFilters.sliceSpectrum(
            power,
            df,
            minHz = VitalsConstants.RR_FILTER_MIN_HZ,
            maxHz = VitalsConstants.RR_FILTER_MAX_HZ
        )
        val status = when {
            snrRes.sqi < 0.25 && elapsed >= 12.0 -> VitalStatus.LOW_QUALITY
            elapsed >= targetDurationSec -> VitalStatus.COMPLETE
            else -> VitalStatus.MEASURING
        }

        return ThermalRespRateEstimate(
            breathsPerMin = finalRr,
            snrDb = snrRes.snrDb,
            confidenceSqi = snrRes.sqi,
            qualityLevel = qualityFromSqi(snrRes.sqi),
            effectiveFps = resampled.effectiveFps,
            roiMeanTempC = lastRoiTempC,
            roiSwingTempC = swingC,
            minTempC = lastMinTempC,
            maxTempC = lastMaxTempC,
            nucStepClamped = nucStepFlag,
            usedZeroCrossingFallback = usedZc,
            status = status,
            spectrumHz = specHz,
            spectrumPower = specPwr,
            waveform = previewWave,
            breathCount = breathCounter.count,
            breathPhase = breathCounter.currentPhase,
            lastBreathIntervalSec = breathCounter.lastIntervalSec
        )
    }

    private fun computePeakToPeakSwing(x: DoubleArray): Double {
        if (x.size < 4) return 0.0
        val sorted = x.copyOf()
        sorted.sort()
        val lo = sorted[(sorted.size * 0.05).toInt().coerceIn(0, sorted.size - 1)]
        val hi = sorted[(sorted.size * 0.95).toInt().coerceIn(0, sorted.size - 1)]
        return max(0.0, hi - lo)
    }

    private fun estimateZeroCrossingRr(x: DoubleArray, fs: Double): Double? {
        if (x.size < 30) return null
        val threshold = 0.12 * SignalFilters.std(x)
        var lastUpIdx = -1
        var firstUpIdx = -1
        var crossings = 0
        var armed = x[0] < -threshold
        for (i in 1 until x.size) {
            if (!armed && x[i] < -threshold) {
                armed = true
            } else if (armed && x[i] > threshold) {
                if (firstUpIdx < 0) firstUpIdx = i
                lastUpIdx = i
                crossings++
                armed = false
            }
        }
        if (crossings < 2 || lastUpIdx <= firstUpIdx) return null
        val spanSec = (lastUpIdx - firstUpIdx) / fs
        return 60.0 * (crossings - 1).toDouble() / spanSec
    }
}
