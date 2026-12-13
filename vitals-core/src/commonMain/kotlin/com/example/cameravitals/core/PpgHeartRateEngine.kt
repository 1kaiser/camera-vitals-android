package com.example.cameravitals.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Clean-room contact fingertip Photoplethysmography (PPG) heart-rate estimator
 * following Bae et al. (2022), Communications Medicine 2:40:
 * - 5 spatial ROIs (Full, Left, Right, Top, Bottom) to handle uneven LED/lens illumination
 * - RGB channel weights (0.67 R, 0.33 G, 0.0 B) with saturated-red fallback
 * - Motion-artifact step limiter (3x moving average)
 * - Zero-phase Butterworth bandpass (30-360 BPM / 0.5-6.0 Hz)
 * - Hann-windowed FFT with 1st+2nd+3rd harmonic summation and highest-SNR ROI selection (>= 0 dB)
 */
class PpgHeartRateEngine {
    // Channels 0..4 = weighted PPG for Full, Left, Right, Top, Bottom ROIs;
    // Channels 5..7 = Full ROI R, G, B for contact & saturation gating.
    private val resampler = TimeSeriesResampler(channelCount = 8, maxBufferSec = 45.0)
    private var lastContactOk: Boolean = false
    private var validSampleCount: Int = 0
    private var totalSampleCount: Int = 0

    fun reset() {
        resampler.clear()
        lastContactOk = false
        validSampleCount = 0
        totalSampleCount = 0
    }

    fun elapsedSeconds(): Double = resampler.elapsedSeconds()

    fun addSingleRoiSample(timestampMs: Double, r: Double, g: Double, b: Double): Boolean {
        return addMultiRoiSample(
            timestampMs = timestampMs,
            fullRgb = doubleArrayOf(r, g, b),
            leftRgb = doubleArrayOf(r, g, b),
            rightRgb = doubleArrayOf(r, g, b),
            topRgb = doubleArrayOf(r, g, b),
            bottomRgb = doubleArrayOf(r, g, b)
        )
    }

    fun addMultiRoiSample(
        timestampMs: Double,
        fullRgb: DoubleArray,
        leftRgb: DoubleArray,
        rightRgb: DoubleArray,
        topRgb: DoubleArray,
        bottomRgb: DoubleArray
    ): Boolean {
        val r = fullRgb[0]
        val g = fullRgb[1]
        val b = fullRgb[2]
        totalSampleCount++

        val notClippedAll = !(r > 253.5 && g > 253.5 && b > 253.5)
        val fingerDominantRed = r > 35.0 && (r > 1.18 * b || r > 1.18 * g) && notClippedAll
        lastContactOk = fingerDominantRed

        if (!fingerDominantRed) {
            return false
        }

        val vals = doubleArrayOf(
            weightedPpgChannel(fullRgb),
            weightedPpgChannel(leftRgb),
            weightedPpgChannel(rightRgb),
            weightedPpgChannel(topRgb),
            weightedPpgChannel(bottomRgb),
            r, g, b
        )
        val added = resampler.addSample(timestampMs, vals)
        if (added) validSampleCount++
        return added
    }

    private fun weightedPpgChannel(rgb: DoubleArray): Double {
        val r = rgb[0]
        val g = rgb[1]
        // Bae et al. (2022) empirical grid-search weights: 0.67 R + 0.33 G + 0.0 B.
        // If R is pinned near 255 saturation under a strong torch, blend smoothly toward G.
        return if (r >= 253.0 && g < 245.0) {
            -(0.20 * r + 0.80 * g)
        } else {
            -(0.67 * r + 0.33 * g)
        }
    }

    fun estimate(targetDurationSec: Double = VitalsConstants.DEFAULT_MEASUREMENT_SEC): HeartRateEstimate {
        val elapsed = resampler.elapsedSeconds()
        val fps = resampler.effectiveFps()

        if (!lastContactOk && validSampleCount < 30) {
            return HeartRateEstimate(
                bpm = 0.0,
                snrDb = -20.0,
                confidenceSqi = 0.0,
                qualityLevel = SignalQualityLevel.POOR,
                effectiveFps = fps,
                contactOk = false,
                selectedRoiIndex = 0,
                status = VitalStatus.WAITING_CONTACT,
                spectrumHz = FloatArray(0),
                spectrumPower = FloatArray(0),
                waveform = FloatArray(0)
            )
        }

        val resampled = resampler.resampleUniform(
            targetRateHz = VitalsConstants.TARGET_SAMPLE_RATE_HZ,
            windowSec = targetDurationSec
        ) ?: return HeartRateEstimate(
            bpm = 0.0,
            snrDb = -20.0,
            confidenceSqi = 0.0,
            qualityLevel = SignalQualityLevel.POOR,
            effectiveFps = fps,
            contactOk = lastContactOk,
            selectedRoiIndex = 0,
            status = VitalStatus.STABILIZING,
            spectrumHz = FloatArray(0),
            spectrumPower = FloatArray(0),
            waveform = FloatArray(0)
        )

        val fs = VitalsConstants.TARGET_SAMPLE_RATE_HZ
        val minSamplesForEstimate = (VitalsConstants.MIN_HR_ESTIMATE_SEC * fs).toInt()
        if (resampled.uniformCount < minSamplesForEstimate) {
            val previewWave = SignalFilters.tailNormalizedWaveform(
                SignalFilters.detrendLinear(resampled.channels[0])
            )
            return HeartRateEstimate(
                bpm = 0.0,
                snrDb = -20.0,
                confidenceSqi = 0.0,
                qualityLevel = SignalQualityLevel.POOR,
                effectiveFps = resampled.effectiveFps,
                contactOk = lastContactOk,
                selectedRoiIndex = 0,
                status = VitalStatus.STABILIZING,
                spectrumHz = FloatArray(0),
                spectrumPower = FloatArray(0),
                waveform = previewWave
            )
        }

        // Evaluate all 5 ROIs and pick the one with highest spectral SNR (Bae et al., 2022).
        var bestRoiIdx = 0
        var bestSnrDb = Double.NEGATIVE_INFINITY
        var bestBpm = 0.0
        var bestSqi = 0.0
        var bestFiltered = DoubleArray(0)
        var bestPower = DoubleArray(0)
        var bestDf = 1.0

        for (roiIdx in 0 until 5) {
            val raw = resampled.channels[roiIdx]
            val detrended = SignalFilters.detrendLinear(raw)
            val clamped = SignalFilters.clampMotionSpikes(
                detrended,
                multiplier = VitalsConstants.MOTION_CLAMP_MULTIPLIER,
                maWindow = 15
            )
            val filtered = SignalFilters.butterworthBandpassFiltFilt(
                clamped,
                fs = fs,
                lowHz = VitalsConstants.HR_FILTER_MIN_HZ,
                highHz = VitalsConstants.HR_FILTER_MAX_HZ
            )

            // Skip completely flat ROIs
            if (SignalFilters.std(filtered) < 1e-6) continue

            val power = SignalFilters.hannPowerSpectrum(filtered, minFftSize = 4096)
            val fftSize = (power.size - 1) * 2
            val df = fs / fftSize

            val kMin = max(1, (VitalsConstants.HR_SEARCH_MIN_HZ / df).toInt())
            val kMax = min(power.size - 1, (VitalsConstants.HR_SEARCH_MAX_HZ / df).toInt())
            val kBandMax = min(power.size - 1, (VitalsConstants.HR_FILTER_MAX_HZ / df).toInt())

            var maxSingleFundPower = 1e-18
            for (k in kMin..kMax) {
                if (power[k] > maxSingleFundPower) maxSingleFundPower = power[k]
            }

            var bestBin = kMin
            var bestHarmScore = -1.0
            for (k in kMin..kMax) {
                // Guard against sub-harmonic f0/2 stealing power via 2f+3f summation:
                // candidate fundamental must itself carry significant energy (>= 30% of band max).
                if (power[k] < 0.30 * maxSingleFundPower) continue
                val k2 = 2 * k
                val k3 = 3 * k
                val h2 = if (k2 <= kBandMax) 0.50 * power[k2] else 0.0
                val h3 = if (k3 <= kBandMax) 0.25 * power[k3] else 0.0
                val score = power[k] + h2 + h3
                if (score > bestHarmScore) {
                    bestHarmScore = score
                    bestBin = k
                }
            }

            val peakHz = SignalFilters.parabolicPeakHz(power, bestBin, df)
                .coerceIn(VitalsConstants.HR_SEARCH_MIN_HZ, VitalsConstants.HR_SEARCH_MAX_HZ)
            val snrRes = SignalFilters.computeSpectralSnr(
                power = power,
                df = df,
                peakHz = peakHz,
                bandMinHz = VitalsConstants.HR_FILTER_MIN_HZ,
                bandMaxHz = VitalsConstants.HR_FILTER_MAX_HZ,
                halfWidthHz = 0.14,
                includeHarmonic2 = true
            )

            if (snrRes.snrDb > bestSnrDb) {
                bestSnrDb = snrRes.snrDb
                bestRoiIdx = roiIdx
                bestBpm = peakHz * 60.0
                bestSqi = snrRes.sqi
                bestFiltered = filtered
                bestPower = power
                bestDf = df
            }
        }

        if (bestPower.isEmpty()) {
            return HeartRateEstimate(
                bpm = 0.0,
                snrDb = -20.0,
                confidenceSqi = 0.0,
                qualityLevel = SignalQualityLevel.POOR,
                effectiveFps = resampled.effectiveFps,
                contactOk = lastContactOk,
                selectedRoiIndex = 0,
                status = VitalStatus.LOW_QUALITY,
                spectrumHz = FloatArray(0),
                spectrumPower = FloatArray(0),
                waveform = FloatArray(0)
            )
        }

        val (specHz, specPwr) = SignalFilters.sliceSpectrum(
            bestPower,
            bestDf,
            minHz = VitalsConstants.HR_SEARCH_MIN_HZ,
            maxHz = VitalsConstants.HR_SEARCH_MAX_HZ
        )
        val status = when {
            !lastContactOk -> VitalStatus.WAITING_CONTACT
            bestSnrDb < 0.0 && elapsed >= 10.0 -> VitalStatus.LOW_QUALITY
            elapsed >= targetDurationSec -> VitalStatus.COMPLETE
            else -> VitalStatus.MEASURING
        }

        return HeartRateEstimate(
            bpm = bestBpm,
            snrDb = bestSnrDb,
            confidenceSqi = bestSqi,
            qualityLevel = qualityFromSqi(bestSqi),
            effectiveFps = resampled.effectiveFps,
            contactOk = lastContactOk,
            selectedRoiIndex = bestRoiIdx,
            status = status,
            spectrumHz = specHz,
            spectrumPower = specPwr,
            waveform = SignalFilters.tailNormalizedWaveform(bestFiltered)
        )
    }
}
