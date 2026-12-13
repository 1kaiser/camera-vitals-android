package com.example.cameravitals.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Contactless facial remote Photoplethysmography (rPPG) heart-rate estimator
 * for desktop webcams and front-facing tablet/phone cameras without rear flash.
 *
 * Implements:
 * - POS (Plane-Orthogonal-to-Skin; Wang et al., IEEE TBME 2017) with overlap-add
 * - CHROM (Chrominance-based; De Haan & Jeanne, IEEE TBME 2013) cross-check
 * - 3x moving-average motion clamping + zero-phase Butterworth bandpass (40-210 BPM)
 */
class RppgHeartRateEngine {
    private val resampler = TimeSeriesResampler(channelCount = 3, maxBufferSec = 45.0)
    private var lastSkinOk: Boolean = false
    private var sampleCount: Int = 0

    fun reset() {
        resampler.clear()
        lastSkinOk = false
        sampleCount = 0
    }

    fun elapsedSeconds(): Double = resampler.elapsedSeconds()

    fun addFaceRgbSample(timestampMs: Double, r: Double, g: Double, b: Double): Boolean {
        val skinValid = r > 18.0 && g > 14.0 && b > 8.0 && !(r > 253.0 && g > 253.0 && b > 253.0)
        lastSkinOk = skinValid
        if (!skinValid) return false
        sampleCount++
        return resampler.addSample(timestampMs, doubleArrayOf(r, g, b))
    }

    fun estimate(targetDurationSec: Double = VitalsConstants.DEFAULT_MEASUREMENT_SEC): HeartRateEstimate {
        val elapsed = resampler.elapsedSeconds()
        val fps = resampler.effectiveFps()

        val resampled = resampler.resampleUniform(
            targetRateHz = VitalsConstants.TARGET_SAMPLE_RATE_HZ,
            windowSec = targetDurationSec
        ) ?: return HeartRateEstimate(
            bpm = 0.0,
            snrDb = -20.0,
            confidenceSqi = 0.0,
            qualityLevel = SignalQualityLevel.POOR,
            effectiveFps = fps,
            contactOk = lastSkinOk,
            selectedRoiIndex = 0,
            status = if (lastSkinOk) VitalStatus.STABILIZING else VitalStatus.WAITING_CONTACT,
            spectrumHz = FloatArray(0),
            spectrumPower = FloatArray(0),
            waveform = FloatArray(0)
        )

        val fs = VitalsConstants.TARGET_SAMPLE_RATE_HZ
        val n = resampled.uniformCount
        if (n < (VitalsConstants.MIN_HR_ESTIMATE_SEC * fs).toInt()) {
            return HeartRateEstimate(
                bpm = 0.0,
                snrDb = -20.0,
                confidenceSqi = 0.0,
                qualityLevel = SignalQualityLevel.POOR,
                effectiveFps = resampled.effectiveFps,
                contactOk = lastSkinOk,
                selectedRoiIndex = 0,
                status = VitalStatus.STABILIZING,
                spectrumHz = FloatArray(0),
                spectrumPower = FloatArray(0),
                waveform = SignalFilters.tailNormalizedWaveform(
                    SignalFilters.detrendLinear(resampled.channels[1])
                )
            )
        }

        val r = resampled.channels[0]
        val g = resampled.channels[1]
        val b = resampled.channels[2]

        // 1. POS projection (Wang et al., 2017) with 1.6 s sliding window (48 samples @ 30 Hz)
        val posRaw = computePosSignal(r, g, b, windowLen = 48)
        val posClamped = SignalFilters.clampMotionSpikes(
            SignalFilters.detrendLinear(posRaw),
            multiplier = VitalsConstants.MOTION_CLAMP_MULTIPLIER,
            maWindow = 15
        )
        val posFiltered = SignalFilters.butterworthBandpassFiltFilt(
            posClamped,
            fs = fs,
            lowHz = VitalsConstants.HR_SEARCH_MIN_HZ,
            highHz = VitalsConstants.HR_SEARCH_MAX_HZ
        )

        // 2. CHROM cross-check signal (De Haan & Jeanne, 2013)
        val chromFiltered = computeChromSignal(r, g, b, fs)

        val posPower = SignalFilters.hannPowerSpectrum(posFiltered, minFftSize = 4096)
        val chromPower = SignalFilters.hannPowerSpectrum(chromFiltered, minFftSize = 4096)
        val fftSize = (posPower.size - 1) * 2
        val df = fs / fftSize

        val kMin = max(1, (VitalsConstants.HR_SEARCH_MIN_HZ / df).toInt())
        val kMax = min(posPower.size - 1, (VitalsConstants.HR_SEARCH_MAX_HZ / df).toInt())

        var posPeakBin = kMin
        var posMax = -1.0
        var chromPeakBin = kMin
        var chromMax = -1.0
        for (k in kMin..kMax) {
            if (posPower[k] > posMax) {
                posMax = posPower[k]
                posPeakBin = k
            }
            if (chromPower[k] > chromMax) {
                chromMax = chromPower[k]
                chromPeakBin = k
            }
        }

        val posHz = SignalFilters.parabolicPeakHz(posPower, posPeakBin, df)
            .coerceIn(VitalsConstants.HR_SEARCH_MIN_HZ, VitalsConstants.HR_SEARCH_MAX_HZ)
        val chromHz = SignalFilters.parabolicPeakHz(chromPower, chromPeakBin, df)
            .coerceIn(VitalsConstants.HR_SEARCH_MIN_HZ, VitalsConstants.HR_SEARCH_MAX_HZ)

        val posBpm = posHz * 60.0
        val chromBpm = chromHz * 60.0
        val snrRes = SignalFilters.computeSpectralSnr(
            power = posPower,
            df = df,
            peakHz = posHz,
            bandMinHz = VitalsConstants.HR_SEARCH_MIN_HZ,
            bandMaxHz = VitalsConstants.HR_SEARCH_MAX_HZ,
            halfWidthHz = 0.14,
            includeHarmonic2 = true
        )

        // Penalize SQI when POS and CHROM diverge significantly (motion/illumination artifact).
        val agreementFactor = if (abs(posBpm - chromBpm) <= 8.0) 1.0 else 0.65
        val adjSqi = (snrRes.sqi * agreementFactor).coerceIn(0.0, 1.0)

        val (specHz, specPwr) = SignalFilters.sliceSpectrum(
            posPower,
            df,
            minHz = VitalsConstants.HR_SEARCH_MIN_HZ,
            maxHz = VitalsConstants.HR_SEARCH_MAX_HZ
        )
        val status = when {
            !lastSkinOk -> VitalStatus.WAITING_CONTACT
            adjSqi < 0.28 && elapsed >= 10.0 -> VitalStatus.LOW_QUALITY
            elapsed >= targetDurationSec -> VitalStatus.COMPLETE
            else -> VitalStatus.MEASURING
        }

        return HeartRateEstimate(
            bpm = posBpm,
            snrDb = snrRes.snrDb,
            confidenceSqi = adjSqi,
            qualityLevel = qualityFromSqi(adjSqi),
            effectiveFps = resampled.effectiveFps,
            contactOk = lastSkinOk,
            selectedRoiIndex = 0,
            status = status,
            spectrumHz = specHz,
            spectrumPower = specPwr,
            waveform = SignalFilters.tailNormalizedWaveform(posFiltered)
        )
    }

    private fun computePosSignal(
        r: DoubleArray,
        g: DoubleArray,
        b: DoubleArray,
        windowLen: Int
    ): DoubleArray {
        val n = r.size
        val h = DoubleArray(n)
        val wLen = min(windowLen, n)
        if (wLen < 4) return DoubleArray(n)

        val rn = DoubleArray(wLen)
        val gn = DoubleArray(wLen)
        val bn = DoubleArray(wLen)
        val s1 = DoubleArray(wLen)
        val s2 = DoubleArray(wLen)

        for (t in 0..n - wLen) {
            val end = t + wLen
            val mr = max(SignalFilters.mean(r, t, end), 1e-6)
            val mg = max(SignalFilters.mean(g, t, end), 1e-6)
            val mb = max(SignalFilters.mean(b, t, end), 1e-6)

            for (i in 0 until wLen) {
                val rVal = r[t + i] / mr
                val gVal = g[t + i] / mg
                val bVal = b[t + i] / mb
                rn[i] = rVal
                gn[i] = gVal
                bn[i] = bVal
                s1[i] = gVal - bVal
                s2[i] = gVal + bVal - 2.0 * rVal
            }

            val std1 = SignalFilters.std(s1)
            val std2 = max(SignalFilters.std(s2), 1e-6)
            val alpha = std1 / std2

            var meanP = 0.0
            for (i in 0 until wLen) {
                meanP += s1[i] + alpha * s2[i]
            }
            meanP /= wLen

            for (i in 0 until wLen) {
                h[t + i] += (s1[i] + alpha * s2[i]) - meanP
            }
        }
        return h
    }

    private fun computeChromSignal(
        r: DoubleArray,
        g: DoubleArray,
        b: DoubleArray,
        fs: Double
    ): DoubleArray {
        val n = r.size
        val mr = max(SignalFilters.mean(r), 1e-6)
        val mg = max(SignalFilters.mean(g), 1e-6)
        val mb = max(SignalFilters.mean(b), 1e-6)

        val xs = DoubleArray(n)
        val ys = DoubleArray(n)
        for (i in 0 until n) {
            val rn = r[i] / mr
            val gn = g[i] / mg
            val bn = b[i] / mb
            xs[i] = 3.0 * rn - 2.0 * gn
            ys[i] = 1.5 * rn + gn - 1.5 * bn
        }

        val xf = SignalFilters.butterworthBandpassFiltFilt(
            SignalFilters.detrendLinear(xs),
            fs,
            VitalsConstants.HR_SEARCH_MIN_HZ,
            VitalsConstants.HR_SEARCH_MAX_HZ
        )
        val yf = SignalFilters.butterworthBandpassFiltFilt(
            SignalFilters.detrendLinear(ys),
            fs,
            VitalsConstants.HR_SEARCH_MIN_HZ,
            VitalsConstants.HR_SEARCH_MAX_HZ
        )

        val alpha = SignalFilters.std(xf) / max(SignalFilters.std(yf), 1e-6)
        val out = DoubleArray(n) { xf[it] - alpha * yf[it] }
        return SignalFilters.clampMotionSpikes(out)
    }
}
