package com.example.cameravitals.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure Kotlin signal-processing utilities shared across Contact PPG,
 * Facial rPPG (POS/CHROM), and Eulerian Respiratory Rate pipelines.
 */
object SignalFilters {

    /** Removes ordinary least-squares linear trend and DC offset from [x]. */
    fun detrendLinear(x: DoubleArray): DoubleArray {
        val n = x.size
        val out = DoubleArray(n)
        if (n < 2) return out

        val meanT = (n - 1) * 0.5
        var meanX = 0.0
        for (i in 0 until n) meanX += x[i]
        meanX /= n

        var num = 0.0
        var den = 0.0
        for (i in 0 until n) {
            val dt = i - meanT
            num += dt * (x[i] - meanX)
            den += dt * dt
        }
        val slope = if (den > 1e-12) num / den else 0.0
        val intercept = meanX - slope * meanT
        for (i in 0 until n) {
            out[i] = x[i] - (intercept + slope * i)
        }
        return out
    }

    /**
     * Motion-artifact amplitude limiter (Bae et al., 2022):
     * suppresses sudden step changes exceeding [multiplier] * local moving average of |Δx|.
     */
    fun clampMotionSpikes(
        x: DoubleArray,
        multiplier: Double = VitalsConstants.MOTION_CLAMP_MULTIPLIER,
        maWindow: Int = 15
    ): DoubleArray {
        val n = x.size
        if (n < 4) return x.copyOf()

        val diffs = DoubleArray(n)
        val absDiffs = DoubleArray(n)
        var nonZeroSum = 0.0
        for (i in 1 until n) {
            val d = x[i] - x[i - 1]
            diffs[i] = d
            val ad = abs(d)
            absDiffs[i] = ad
            nonZeroSum += ad
        }
        val globalMeanAbsDiff = max(nonZeroSum / (n - 1), 1e-9)
        val halfWin = max(1, maWindow / 2)

        val out = DoubleArray(n)
        out[0] = x[0]
        for (i in 1 until n) {
            val lo = max(1, i - halfWin)
            val hi = min(n - 1, i + halfWin)
            var sum = 0.0
            var cnt = 0
            for (j in lo..hi) {
                if (j != i) {
                    sum += absDiffs[j]
                    cnt++
                }
            }
            val localMa = if (cnt > 0) max(sum / cnt, globalMeanAbsDiff * 0.25) else globalMeanAbsDiff
            val maxAllowed = multiplier * localMa
            val clampedDiff = diffs[i].coerceIn(-maxAllowed, maxAllowed)
            out[i] = out[i - 1] + clampedDiff
        }

        return detrendLinear(out)
    }

    private class Biquad(
        val b0: Double,
        val b1: Double,
        val b2: Double,
        val a1: Double,
        val a2: Double
    ) {
        fun filterForward(x: DoubleArray): DoubleArray {
            val y = DoubleArray(x.size)
            var z1 = 0.0
            var z2 = 0.0
            for (i in x.indices) {
                val xi = x[i]
                val yi = b0 * xi + z1
                z1 = b1 * xi - a1 * yi + z2
                z2 = b2 * xi - a2 * yi
                y[i] = yi
            }
            return y
        }
    }

    private fun designButterworthLowPass(fs: Double, cutoffHz: Double): Biquad {
        val fc = cutoffHz.coerceIn(0.01, fs * 0.45)
        val k = tan(PI * fc / fs)
        val norm = 1.0 / (1.0 + sqrt(2.0) * k + k * k)
        val b0 = k * k * norm
        val b1 = 2.0 * b0
        val b2 = b0
        val a1 = 2.0 * (k * k - 1.0) * norm
        val a2 = (1.0 - sqrt(2.0) * k + k * k) * norm
        return Biquad(b0, b1, b2, a1, a2)
    }

    private fun designButterworthHighPass(fs: Double, cutoffHz: Double): Biquad {
        val fc = cutoffHz.coerceIn(0.005, fs * 0.42)
        val k = tan(PI * fc / fs)
        val norm = 1.0 / (1.0 + sqrt(2.0) * k + k * k)
        val b0 = norm
        val b1 = -2.0 * norm
        val b2 = norm
        val a1 = 2.0 * (k * k - 1.0) * norm
        val a2 = (1.0 - sqrt(2.0) * k + k * k) * norm
        return Biquad(b0, b1, b2, a1, a2)
    }

    /**
     * Zero-phase 4th-order-effective Butterworth bandpass using odd-symmetric edge reflection
     * and forward-backward biquad filtering (`filtfilt`).
     */
    fun butterworthBandpassFiltFilt(
        x: DoubleArray,
        fs: Double,
        lowHz: Double,
        highHz: Double
    ): DoubleArray {
        val n = x.size
        if (n < 12) return detrendLinear(x)

        val lpf = designButterworthLowPass(fs, highHz)
        val hpf = designButterworthHighPass(fs, lowHz)
        val padLen = min(n - 1, (2.5 * fs / max(lowHz, 0.05)).toInt().coerceIn(12, 90))

        val paddedLen = n + 2 * padLen
        val padded = DoubleArray(paddedLen)
        val xFirst = x[0]
        val xLast = x[n - 1]
        for (i in 0 until padLen) {
            padded[i] = 2.0 * xFirst - x[padLen - i]
        }
        for (i in 0 until n) {
            padded[padLen + i] = x[i]
        }
        for (i in 0 until padLen) {
            padded[padLen + n + i] = 2.0 * xLast - x[n - 2 - i]
        }

        // Forward pass: HPF -> LPF
        val fwd = lpf.filterForward(hpf.filterForward(padded))
        // Reverse
        val revIn = DoubleArray(paddedLen) { fwd[paddedLen - 1 - it] }
        val revOut = lpf.filterForward(hpf.filterForward(revIn))

        val out = DoubleArray(n)
        for (i in 0 until n) {
            out[i] = revOut[paddedLen - 1 - (padLen + i)]
        }
        return out
    }

    /** Next power of 2 >= [n]. */
    fun nextPow2(n: Int): Int {
        var p = 1
        while (p < n) p = p shl 1
        return p
    }

    /**
     * Hann-windowed, zero-padded real signal single-sided power spectrum.
     * Returns array of length `fftSize / 2 + 1` with frequency spacing `df = fs / fftSize`.
     */
    fun hannPowerSpectrum(x: DoubleArray, minFftSize: Int = 4096): DoubleArray {
        val n = x.size
        val fftSize = max(minFftSize, nextPow2(n))
        val re = DoubleArray(fftSize)
        val im = DoubleArray(fftSize)

        if (n > 1) {
            val denom = (n - 1).toDouble()
            for (i in 0 until n) {
                val w = 0.5 * (1.0 - cos(2.0 * PI * i / denom))
                re[i] = x[i] * w
            }
        } else if (n == 1) {
            re[0] = x[0]
        }

        fftInPlace(re, im)

        val half = fftSize / 2
        val power = DoubleArray(half + 1)
        val scale = 1.0 / max(1, n)
        for (k in 0..half) {
            val mag2 = (re[k] * re[k] + im[k] * im[k]) * scale * scale
            power[k] = if (k == 0 || k == half) mag2 else 2.0 * mag2
        }
        return power
    }

    /** Iterative radix-2 Cooley-Tukey FFT on arrays of power-of-2 length. */
    fun fftInPlace(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while ((j and bit) != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val halfLen = len shr 1
            val ang = -2.0 * PI / len
            val wLenRe = cos(ang)
            val wLenIm = sin(ang)
            var i = 0
            while (i < n) {
                var wRe = 1.0
                var wIm = 0.0
                for (k in 0 until halfLen) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + halfLen] * wRe - im[i + k + halfLen] * wIm
                    val vIm = re[i + k + halfLen] * wIm + im[i + k + halfLen] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + halfLen] = uRe - vRe
                    im[i + k + halfLen] = uIm - vIm
                    val nextRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    /** Sub-bin quadratic peak interpolation on log-power spectrum. */
    fun parabolicPeakHz(power: DoubleArray, binIdx: Int, df: Double): Double {
        if (binIdx <= 0 || binIdx >= power.size - 1) return binIdx * df
        val a = ln(max(power[binIdx - 1], 1e-18))
        val b = ln(max(power[binIdx], 1e-18))
        val c = ln(max(power[binIdx + 1], 1e-18))
        val denom = a - 2.0 * b + c
        val delta = if (abs(denom) > 1e-12) (0.5 * (a - c) / denom).coerceIn(-0.5, 0.5) else 0.0
        return (binIdx + delta) * df
    }

    data class SnrResult(val snrDb: Double, val sqi: Double)

    /**
     * Computes spectral Signal-to-Noise Ratio in dB and maps to [0, 1] SQI.
     */
    fun computeSpectralSnr(
        power: DoubleArray,
        df: Double,
        peakHz: Double,
        bandMinHz: Double,
        bandMaxHz: Double,
        halfWidthHz: Double,
        includeHarmonic2: Boolean
    ): SnrResult {
        var sigPower = 0.0
        var noisePower = 0.0
        val kMin = max(1, (bandMinHz / df).toInt())
        val kMax = min(power.size - 1, (bandMaxHz / df).toInt())

        for (k in kMin..kMax) {
            val f = k * df
            val inFund = abs(f - peakHz) <= halfWidthHz
            val inHarm2 = includeHarmonic2 && abs(f - 2.0 * peakHz) <= halfWidthHz
            if (inFund || inHarm2) {
                sigPower += power[k]
            } else {
                noisePower += power[k]
            }
        }
        val snrDb = 10.0 * log10(max(sigPower, 1e-15) / max(noisePower, 1e-15))
        // Smooth mapping: -6 dB -> 0.0, 0 dB -> 0.45, +8 dB -> 0.90, +12 dB -> 1.0
        val sqi = ((snrDb + 6.0) / 16.0).coerceIn(0.0, 1.0)
        return SnrResult(snrDb = snrDb, sqi = sqi)
    }

    fun sliceSpectrum(
        power: DoubleArray,
        df: Double,
        minHz: Double,
        maxHz: Double,
        maxBins: Int = VitalsConstants.MAX_SPECTRUM_BINS
    ): Pair<FloatArray, FloatArray> {
        val kStart = max(0, (minHz / df).toInt())
        val kEnd = min(power.size - 1, (maxHz / df).toInt())
        val span = max(1, kEnd - kStart + 1)
        val outCount = min(span, maxBins)
        val hz = FloatArray(outCount)
        val pwr = FloatArray(outCount)
        var maxVal = 1e-15
        for (i in 0 until outCount) {
            val bin = kStart + ((i.toDouble() / max(1, outCount - 1)) * (span - 1)).toInt()
            hz[i] = (bin * df).toFloat()
            val v = power[bin]
            pwr[i] = v.toFloat()
            if (v > maxVal) maxVal = v
        }
        val invMax = (1.0 / maxVal).toFloat()
        for (i in 0 until outCount) {
            pwr[i] *= invMax
        }
        return hz to pwr
    }

    fun tailNormalizedWaveform(
        x: DoubleArray,
        maxSamples: Int = VitalsConstants.MAX_WAVEFORM_PREVIEW_SAMPLES
    ): FloatArray {
        if (x.isEmpty()) return FloatArray(0)
        val start = max(0, x.size - maxSamples)
        val count = x.size - start
        var mean = 0.0
        for (i in start until x.size) mean += x[i]
        mean /= count
        var varSum = 0.0
        for (i in start until x.size) {
            val d = x[i] - mean
            varSum += d * d
        }
        val std = max(sqrt(varSum / count), 1e-9)
        return FloatArray(count) { ((x[start + it] - mean) / std).toFloat() }
    }

    fun mean(x: DoubleArray, from: Int = 0, to: Int = x.size): Double {
        val count = max(1, to - from)
        var s = 0.0
        for (i in from until to) s += x[i]
        return s / count
    }

    fun std(x: DoubleArray, from: Int = 0, to: Int = x.size): Double {
        val count = max(1, to - from)
        val m = mean(x, from, to)
        var s = 0.0
        for (i in from until to) {
            val d = x[i] - m
            s += d * d
        }
        return sqrt(s / count)
    }
}
