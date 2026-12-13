package com.example.cameravitals.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Stateful cumulative breath cycle counter + live inhalation/exhalation phase detector.
 * Operates on the zero-phase bandpassed respiratory trace from `EulerianRespRateEngine`
 * or `ThermalRespRateEngine` and deduplicates cycles across sliding FFT windows using
 * monotonic sample timestamps (`windowStartMs + idx * dtMs`).
 */
class BreathCounter(
    private val invertThermalPolarity: Boolean = false,
    private val minRefractoryMs: Double = 950.0
) {
    var count: Int = 0
        private set
    var currentPhase: BreathPhase = BreathPhase.IDLE
        private set
    var lastIntervalSec: Double = 0.0
        private set

    private var lastCountedTimeMs: Double = Double.NEGATIVE_INFINITY
    private var prevPhaseTimeMs: Double = Double.NEGATIVE_INFINITY

    fun reset() {
        count = 0
        currentPhase = BreathPhase.IDLE
        lastIntervalSec = 0.0
        lastCountedTimeMs = Double.NEGATIVE_INFINITY
        prevPhaseTimeMs = Double.NEGATIVE_INFINITY
    }

    /**
     * Scans interior samples `[10, n - 10)` (excluding `filtfilt` edge transients)
     * with adaptive hysteresis `max(minAbsAmp * 0.6, 0.25 * std)` and counts only
     * newly completed cycles beyond `lastCountedTimeMs + minRefractoryMs`.
     */
    fun updateFromBandpassed(
        windowStartMs: Double,
        fs: Double,
        filtered: DoubleArray,
        minAbsAmp: Double,
        motionGated: Boolean = false
    ) {
        val n = filtered.size
        if (n < 30 || fs <= 1.0) {
            currentPhase = BreathPhase.IDLE
            return
        }

        val sigStd = SignalFilters.std(filtered)
        if (!sigStd.isFinite() || sigStd < minAbsAmp || motionGated) {
            currentPhase = BreathPhase.IDLE
            return
        }

        val dtMs = 1000.0 / fs
        val margin = min(10, n / 6)
        val scanStart = max(1, margin)
        val scanEnd = max(scanStart + 1, n - margin)
        val thresh = max(minAbsAmp * 0.6, 0.25 * sigStd)

        var armed = filtered[scanStart - 1] < -thresh
        for (i in scanStart until scanEnd) {
            val v = filtered[i]
            if (!armed && v < -thresh) {
                armed = true
            } else if (armed && v > thresh) {
                val crossMs = windowStartMs + i * dtMs
                if (crossMs > lastCountedTimeMs + minRefractoryMs) {
                    if (prevPhaseTimeMs.isFinite() && crossMs > prevPhaseTimeMs + minRefractoryMs) {
                        val intervalS = (crossMs - prevPhaseTimeMs) / 1000.0
                        if (intervalS in 0.95..12.0) {
                            lastIntervalSec = intervalS
                        }
                    }
                    count++
                    prevPhaseTimeMs = crossMs
                    lastCountedTimeMs = crossMs
                }
                armed = false
            }
        }

        // Determine instantaneous inhale vs exhale phase from stable near-tail slope & sign
        val tailEnd = max(1, n - 4)
        val tailStart = max(0, tailEnd - 6)
        val tailVal = filtered[tailEnd]
        val slope = tailVal - filtered[tailStart]
        val rising = if (abs(slope) > 0.03 * sigStd) slope > 0.0 else tailVal >= 0.0

        // Thermal nostril airflow warms on exhale (+) and cools on inhale (-);
        // Chest Eulerian optical flow moves upward on chest expansion (+ inhale) and down (- exhale).
        currentPhase = if (invertThermalPolarity) {
            if (rising) BreathPhase.EXHALE else BreathPhase.INHALE
        } else {
            if (rising) BreathPhase.INHALE else BreathPhase.EXHALE
        }
    }
}
