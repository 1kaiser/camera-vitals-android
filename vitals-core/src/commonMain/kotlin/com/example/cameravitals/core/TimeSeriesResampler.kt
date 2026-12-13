package com.example.cameravitals.core

import kotlin.math.max

/**
 * Irregular-timestamp multi-channel time-series buffer and uniform resampler.
 * Converts variable-FPS UVC webcam or mobile camera streams onto an exact
 * uniform temporal grid (e.g., 30.0 Hz) prior to IIR filtering and FFT analysis.
 */
class TimeSeriesResampler(
    private val channelCount: Int,
    private val maxBufferSec: Double = 45.0
) {
    private class Sample(val timestampMs: Double, val values: DoubleArray)

    private val samples = ArrayList<Sample>(1400)
    private var lastTimestampMs: Double = Double.NEGATIVE_INFINITY
    var maxGapMs: Double = 0.0
        private set

    fun clear() {
        samples.clear()
        lastTimestampMs = Double.NEGATIVE_INFINITY
        maxGapMs = 0.0
    }

    fun size(): Int = samples.size

    fun elapsedSeconds(): Double {
        if (samples.size < 2) return 0.0
        return (samples.last().timestampMs - samples.first().timestampMs) / 1000.0
    }

    fun effectiveFps(): Double {
        val elapsed = elapsedSeconds()
        if (samples.size < 2 || elapsed <= 1e-6) return 0.0
        return (samples.size - 1).toDouble() / elapsed
    }

    fun addSample(timestampMs: Double, values: DoubleArray): Boolean {
        if (values.size != channelCount || !timestampMs.isFinite()) return false
        for (v in values) {
            if (!v.isFinite()) return false
        }
        if (samples.isNotEmpty()) {
            val dt = timestampMs - lastTimestampMs
            if (dt <= 1e-3) {
                // Replace duplicate timestamp or drop out-of-order frame.
                return false
            }
            if (samples.size >= 2 && dt > maxGapMs) {
                maxGapMs = dt
            }
        }
        lastTimestampMs = timestampMs
        samples.add(Sample(timestampMs, values.copyOf()))

        val cutoffMs = timestampMs - maxBufferSec * 1000.0
        while (samples.size > 2 && samples.first().timestampMs < cutoffMs) {
            samples.removeAt(0)
        }
        return true
    }

    data class ResampledResult(
        val channels: Array<DoubleArray>,
        val uniformCount: Int,
        val durationSec: Double,
        val effectiveFps: Double,
        val windowStartMs: Double = 0.0
    )

    /**
     * Linearly interpolates the most recent [windowSec] seconds of samples onto
     * an exact uniform sampling rate [targetRateHz].
     */
    fun resampleUniform(
        targetRateHz: Double = VitalsConstants.TARGET_SAMPLE_RATE_HZ,
        windowSec: Double = VitalsConstants.DEFAULT_MEASUREMENT_SEC
    ): ResampledResult? {
        if (samples.size < 4) return null
        val tEnd = samples.last().timestampMs
        val tEarliest = samples.first().timestampMs
        val tStart = max(tEarliest, tEnd - windowSec * 1000.0)
        val durationSec = (tEnd - tStart) / 1000.0
        if (durationSec <= 0.1) return null

        val dtMs = 1000.0 / targetRateHz
        val count = ((tEnd - tStart) / dtMs).toInt() + 1
        if (count < 8) return null

        // Count raw samples inside window for true effective FPS.
        var rawInWindow = 0
        var firstRawInWindow = tEnd
        var srcIdx = 0
        while (srcIdx < samples.size && samples[srcIdx].timestampMs < tStart) {
            srcIdx++
        }
        if (srcIdx > 0) srcIdx--
        for (i in srcIdx until samples.size) {
            if (samples[i].timestampMs >= tStart) {
                if (rawInWindow == 0) firstRawInWindow = samples[i].timestampMs
                rawInWindow++
            }
        }
        val rawSpanSec = (tEnd - firstRawInWindow) / 1000.0
        val fps = if (rawInWindow >= 2 && rawSpanSec > 1e-4) {
            (rawInWindow - 1).toDouble() / rawSpanSec
        } else {
            effectiveFps()
        }

        val out = Array(channelCount) { DoubleArray(count) }
        var idx = srcIdx
        for (k in 0 until count) {
            val t = tStart + k * dtMs
            while (idx + 1 < samples.size && samples[idx + 1].timestampMs < t) {
                idx++
            }
            val s0 = samples[idx]
            val s1 = if (idx + 1 < samples.size) samples[idx + 1] else s0
            val denom = s1.timestampMs - s0.timestampMs
            val alpha = if (denom > 1e-6) ((t - s0.timestampMs) / denom).coerceIn(0.0, 1.0) else 0.0
            for (c in 0 until channelCount) {
                out[c][k] = s0.values[c] + alpha * (s1.values[c] - s0.values[c])
            }
        }

        return ResampledResult(
            channels = out,
            uniformCount = count,
            durationSec = durationSec,
            effectiveFps = fps,
            windowStartMs = tStart
        )
    }
}
