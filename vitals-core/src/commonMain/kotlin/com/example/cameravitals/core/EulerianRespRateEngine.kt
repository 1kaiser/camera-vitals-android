package com.example.cameravitals.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

/**
 * Clean-room contactless Respiratory Rate (RR) estimator grounded in
 * Bae et al. (2022), Communications Medicine 2:40 & Wadhwa et al. (2013) Riesz Pyramids:
 * - Multi-scale Gaussian + Difference-of-Gaussians bandpass pyramid (3 levels)
 * - 2D vertical Riesz quadrature spatial phase estimation
 * - Linearized vertical optical flow aggregated across scales weighted by local texture energy
 * - 5-region spectral-spatial ensemble (Full torso ROI + 4 quadrants: TL, TR, BL, BR)
 * - Bandpass [6, 60] breaths/min (0.10-1.00 Hz) + ensembled FFT power spectrum
 * - Time-domain zero-crossing fallback when ensembled SNR < -4.0 dB (Version B in Bae et al.)
 */
class EulerianRespRateEngine(
    val width: Int = VitalsConstants.DEFAULT_TORSO_WIDTH,
    val height: Int = VitalsConstants.DEFAULT_TORSO_HEIGHT
) {
    private val resampler = TimeSeriesResampler(channelCount = 5, maxBufferSec = 45.0)
    private val numLevels = 3

    // Reusable pyramid state buffers (previous vs current frame) for zero-GC mobile/Wasm execution.
    private var hasPrevFrame = false
    private val levelWidths = IntArray(numLevels)
    private val levelHeights = IntArray(numLevels)

    private val curGauss: Array<FloatArray>
    private val scratchBlur: Array<FloatArray>
    private val curBp: Array<FloatArray>
    private val prevBp: Array<FloatArray>
    private val curR2: Array<FloatArray>
    private val prevR2: Array<FloatArray>

    private var frameCounter: Int = 0
    private var rigidMotionCount: Int = 0
    private var lastRigidMotionFlag: Boolean = false
    private var lastMotionGated: Boolean = false
    private val breathCounter = BreathCounter(invertThermalPolarity = false)

    init {
        var w = width
        var h = height
        for (l in 0 until numLevels) {
            levelWidths[l] = max(4, w)
            levelHeights[l] = max(4, h)
            w = max(4, w / 2)
            h = max(4, h / 2)
        }
        curGauss = Array(numLevels) { FloatArray(levelWidths[it] * levelHeights[it]) }
        scratchBlur = Array(numLevels) { FloatArray(levelWidths[it] * levelHeights[it]) }
        curBp = Array(numLevels) { FloatArray(levelWidths[it] * levelHeights[it]) }
        prevBp = Array(numLevels) { FloatArray(levelWidths[it] * levelHeights[it]) }
        curR2 = Array(numLevels) { FloatArray(levelWidths[it] * levelHeights[it]) }
        prevR2 = Array(numLevels) { FloatArray(levelWidths[it] * levelHeights[it]) }
    }

    fun reset() {
        resampler.clear()
        hasPrevFrame = false
        frameCounter = 0
        rigidMotionCount = 0
        lastRigidMotionFlag = false
        lastMotionGated = false
        breathCounter.reset()
    }

    fun elapsedSeconds(): Double = resampler.elapsedSeconds()

    /**
     * Pushes a normalized gravity-vertical grayscale torso ROI frame (`[0f..1f]`, row-major `width * height`).
     * [boxDyPatchPx] compensates rigid vertical chest-box translation when Auto-Track is active.
     */
    fun addLumaFrame(
        timestampMs: Double,
        luma: FloatArray,
        boxDyPatchPx: Double = 0.0,
        motionGated: Boolean = false
    ): Boolean {
        val expected = width * height
        if (luma.size != expected) return false

        luma.copyInto(curGauss[0])
        buildPyramidAndRiesz()
        lastMotionGated = motionGated

        if (!hasPrevFrame) {
            swapCurrentToPrev()
            hasPrevFrame = true
            // Seed t0 with 0 flow so resampler starts immediately on frame 0
            return resampler.addSample(timestampMs, DoubleArray(5))
        }

        if (motionGated) {
            swapCurrentToPrev()
            frameCounter++
            rigidMotionCount++
            lastRigidMotionFlag = true
            return resampler.addSample(timestampMs, DoubleArray(5))
        }

        val regionFlowSum = DoubleArray(5)
        val regionWeightSum = DoubleArray(5)

        // Aggregate phase-based vertical optical flow across pyramid levels 0..2
        // weighted by local bandpass amplitude^2 and pyramid scale factor 2^l.
        for (l in 0 until numLevels) {
            val lw = levelWidths[l]
            val lh = levelHeights[l]
            val halfW = lw / 2
            val halfH = lh / 2
            val scaleFactor = (1 shl l).toDouble()
            val cBp = curBp[l]
            val pBp = prevBp[l]
            val cR2 = curR2[l]
            val pR2 = prevR2[l]

            // Skip 2-px boundary where 5-tap filters are truncated.
            for (y in 2 until lh - 2) {
                val isBottom = y >= halfH
                val rowOff = y * lw
                for (x in 2 until lw - 2) {
                    val idx = rowOff + x
                    val i0 = pBp[idx].toDouble()
                    val r0 = pR2[idx].toDouble()
                    val i1 = cBp[idx].toDouble()
                    val r1 = cR2[idx].toDouble()

                    val ampSq = i0 * i0 + r0 * r0
                    if (ampSq < 1e-5) continue

                    // Cross-correlation of local monogenic/Riesz signal:
                    // I0*R1 - R0*I1 = A^2 * sin(-omega * delta_y)
                    val cross = i0 * r1 - r0 * i1
                    val dot = i0 * i1 + r0 * r1
                    val dPhase = atan2(cross, dot)

                    // Convert phase shift into vertical displacement flow (positive = upward or consistent sign)
                    val flow = -scaleFactor * dPhase
                    val weight = ampSq

                    regionFlowSum[0] += weight * flow
                    regionWeightSum[0] += weight

                    val qIdx = when {
                        x < halfW && !isBottom -> 1 // Top-Left
                        x >= halfW && !isBottom -> 2 // Top-Right
                        x < halfW && isBottom -> 3 // Bottom-Left
                        else -> 4 // Bottom-Right
                    }
                    regionFlowSum[qIdx] += weight * flow
                    regionWeightSum[qIdx] += weight
                }
            }
        }

        val flows = DoubleArray(5)
        val boxComp = boxDyPatchPx * 0.55
        for (r in 0 until 5) {
            flows[r] = if (regionWeightSum[r] > 1e-7) {
                (regionFlowSum[r] / regionWeightSum[r]) + boxComp
            } else {
                0.0
            }
        }

        // Rigid-motion check on full ROI vertical flow
        lastRigidMotionFlag = abs(flows[0]) > 1.8
        if (lastRigidMotionFlag) {
            rigidMotionCount++
            for (r in 0 until 5) {
                flows[r] = flows[r].coerceIn(-0.4, 0.4)
            }
        }

        swapCurrentToPrev()
        frameCounter++
        return resampler.addSample(timestampMs, flows)
    }

    /** Convenience overload accepting unsigned 0..255 luma bytes directly. */
    fun addUnsignedByteLumaFrame(timestampMs: Double, lumaBytes: ByteArray): Boolean {
        val expected = width * height
        if (lumaBytes.size != expected) return false
        val floats = FloatArray(expected)
        val inv255 = 1.0f / 255.0f
        for (i in 0 until expected) {
            floats[i] = (lumaBytes[i].toInt() and 0xFF) * inv255
        }
        return addLumaFrame(timestampMs, floats)
    }

    private fun buildPyramidAndRiesz() {
        for (l in 0 until numLevels) {
            val lw = levelWidths[l]
            val lh = levelHeights[l]
            val src = curGauss[l]
            val blur = scratchBlur[l]
            gaussianBlur5x5(src, blur, lw, lh)

            // Spatial bandpass = src - blur (zero-DC bandpassed texture at scale l)
            val bp = curBp[l]
            for (i in src.indices) {
                bp[i] = src[i] - blur[i]
            }

            // Vertical Riesz quadrature transform of bp along y
            verticalRiesz5Tap(bp, curR2[l], lw, lh)

            if (l + 1 < numLevels) {
                downsample2x(blur, curGauss[l + 1], lw, lh, levelWidths[l + 1], levelHeights[l + 1])
            }
        }
    }

    private fun swapCurrentToPrev() {
        for (l in 0 until numLevels) {
            curBp[l].copyInto(prevBp[l])
            curR2[l].copyInto(prevR2[l])
        }
    }

    private fun gaussianBlur5x5(src: FloatArray, dst: FloatArray, w: Int, h: Int) {
        val tmp = FloatArray(w * h)
        // Horizontal 5-tap [1, 4, 6, 4, 1] / 16
        for (y in 0 until h) {
            val off = y * w
            for (x in 0 until w) {
                val xm2 = max(0, x - 2)
                val xm1 = max(0, x - 1)
                val xp1 = min(w - 1, x + 1)
                val xp2 = min(w - 1, x + 2)
                tmp[off + x] = (
                    src[off + xm2] +
                        4f * src[off + xm1] +
                        6f * src[off + x] +
                        4f * src[off + xp1] +
                        src[off + xp2]
                    ) * 0.0625f
            }
        }
        // Vertical 5-tap [1, 4, 6, 4, 1] / 16
        for (y in 0 until h) {
            val ym2 = max(0, y - 2) * w
            val ym1 = max(0, y - 1) * w
            val y0 = y * w
            val yp1 = min(h - 1, y + 1) * w
            val yp2 = min(h - 1, y + 2) * w
            for (x in 0 until w) {
                dst[y0 + x] = (
                    tmp[ym2 + x] +
                        4f * tmp[ym1 + x] +
                        6f * tmp[y0 + x] +
                        4f * tmp[yp1 + x] +
                        tmp[yp2 + x]
                    ) * 0.0625f
            }
        }
    }

    private fun verticalRiesz5Tap(bp: FloatArray, dstR2: FloatArray, w: Int, h: Int) {
        // Antisymmetric 5-tap quadrature filter matched to DoG subband:
        // R2(y) = 0.50 * (bp[y+1] - bp[y-1]) + 0.14 * (bp[y+2] - bp[y-2])
        for (y in 0 until h) {
            val ym2 = max(0, y - 2) * w
            val ym1 = max(0, y - 1) * w
            val y0 = y * w
            val yp1 = min(h - 1, y + 1) * w
            val yp2 = min(h - 1, y + 2) * w
            for (x in 0 until w) {
                val d1 = bp[yp1 + x] - bp[ym1 + x]
                val d2 = bp[yp2 + x] - bp[ym2 + x]
                dstR2[y0 + x] = 0.50f * d1 + 0.14f * d2
            }
        }
    }

    private fun downsample2x(src: FloatArray, dst: FloatArray, sw: Int, sh: Int, dw: Int, dh: Int) {
        for (y in 0 until dh) {
            val sy = min(sh - 1, y * 2) * sw
            val dy = y * dw
            for (x in 0 until dw) {
                val sx = min(sw - 1, x * 2)
                dst[dy + x] = src[sy + sx]
            }
        }
    }

    fun estimate(targetDurationSec: Double = VitalsConstants.DEFAULT_MEASUREMENT_SEC): RespRateEstimate {
        val elapsed = resampler.elapsedSeconds()
        val fps = resampler.effectiveFps()

        val resampled = resampler.resampleUniform(
            targetRateHz = VitalsConstants.TARGET_SAMPLE_RATE_HZ,
            windowSec = targetDurationSec
        ) ?: return RespRateEstimate(
            breathsPerMin = 0.0,
            snrDb = -20.0,
            confidenceSqi = 0.0,
            qualityLevel = SignalQualityLevel.POOR,
            effectiveFps = fps,
            rigidMotionFlag = lastRigidMotionFlag,
            usedZeroCrossingFallback = false,
            status = VitalStatus.STABILIZING,
            spectrumHz = FloatArray(0),
            spectrumPower = FloatArray(0),
            regionWaveforms = Array(5) { FloatArray(0) }
        )

        val fs = VitalsConstants.TARGET_SAMPLE_RATE_HZ
        val n = resampled.uniformCount
        val minSamples = (VitalsConstants.MIN_RR_ESTIMATE_SEC * fs).toInt()
        if (n < minSamples) {
            val previewWaves = Array(5) { r ->
                SignalFilters.tailNormalizedWaveform(SignalFilters.detrendLinear(resampled.channels[r]))
            }
            return RespRateEstimate(
                breathsPerMin = 0.0,
                snrDb = -20.0,
                confidenceSqi = 0.0,
                qualityLevel = SignalQualityLevel.POOR,
                effectiveFps = resampled.effectiveFps,
                rigidMotionFlag = lastRigidMotionFlag,
                usedZeroCrossingFallback = false,
                status = VitalStatus.STABILIZING,
                spectrumHz = FloatArray(0),
                spectrumPower = FloatArray(0),
                regionWaveforms = previewWaves
            )
        }

        val filteredRegions = Array(5) { DoubleArray(n) }
        var ensembledPower: DoubleArray? = null
        var df = 1.0

        for (r in 0 until 5) {
            val detrended = SignalFilters.detrendLinear(resampled.channels[r])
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
            filteredRegions[r] = filtered

            val p = SignalFilters.hannPowerSpectrum(filtered, minFftSize = 4096)
            val existing = ensembledPower
            if (existing == null) {
                ensembledPower = p.copyOf()
                val fftSize = (p.size - 1) * 2
                df = fs / fftSize
            } else {
                for (k in p.indices) {
                    existing[k] += p[k]
                }
            }
        }

        val ensPwr = ensembledPower!!
        val fullStd = SignalFilters.std(filteredRegions[0])
        val previewWaves = Array(5) { r -> SignalFilters.tailNormalizedWaveform(filteredRegions[r]) }

        // Gate completely motionless / uniform scenes so noise doesn't hallucinate breaths
        if (fullStd < 1e-5) {
            return RespRateEstimate(
                breathsPerMin = 0.0,
                snrDb = -20.0,
                confidenceSqi = 0.0,
                qualityLevel = SignalQualityLevel.POOR,
                effectiveFps = resampled.effectiveFps,
                rigidMotionFlag = lastRigidMotionFlag,
                usedZeroCrossingFallback = false,
                status = VitalStatus.LOW_QUALITY,
                spectrumHz = FloatArray(0),
                spectrumPower = FloatArray(0),
                regionWaveforms = previewWaves,
                breathCount = breathCounter.count,
                breathPhase = BreathPhase.IDLE,
                lastBreathIntervalSec = breathCounter.lastIntervalSec
            )
        }

        breathCounter.updateFromBandpassed(
            windowStartMs = resampled.windowStartMs,
            fs = fs,
            filtered = filteredRegions[0],
            minAbsAmp = 0.008,
            motionGated = lastMotionGated
        )

        val kMin = max(1, (VitalsConstants.RR_FILTER_MIN_HZ / df).toInt())
        val kMax = min(ensPwr.size - 1, (VitalsConstants.RR_FILTER_MAX_HZ / df).toInt())
        var bestBin = kMin
        var bestVal = -1.0
        for (k in kMin..kMax) {
            if (ensPwr[k] > bestVal) {
                bestVal = ensPwr[k]
                bestBin = k
            }
        }

        val peakHz = SignalFilters.parabolicPeakHz(ensPwr, bestBin, df)
            .coerceIn(VitalsConstants.RR_FILTER_MIN_HZ, VitalsConstants.RR_FILTER_MAX_HZ)
        val fftBrPerMin = peakHz * 60.0

        val snrRes = SignalFilters.computeSpectralSnr(
            power = ensPwr,
            df = df,
            peakHz = peakHz,
            bandMinHz = VitalsConstants.RR_FILTER_MIN_HZ,
            bandMaxHz = VitalsConstants.RR_FILTER_MAX_HZ,
            halfWidthHz = 0.06,
            includeHarmonic2 = false
        )

        var finalRr = fftBrPerMin
        var usedZc = false
        if (snrRes.snrDb < VitalsConstants.RR_ZERO_CROSSING_FALLBACK_SNR_DB) {
            val zcRr = estimateZeroCrossingRr(filteredRegions[0], fs)
            if (zcRr != null && zcRr in 6.0..60.0) {
                finalRr = zcRr
                usedZc = true
            }
        }

        val (specHz, specPwr) = SignalFilters.sliceSpectrum(
            ensPwr,
            df,
            minHz = VitalsConstants.RR_FILTER_MIN_HZ,
            maxHz = VitalsConstants.RR_FILTER_MAX_HZ
        )
        val rigidPenalty = if (rigidMotionCount > max(3, frameCounter / 8)) 0.75 else 1.0
        val sqi = (snrRes.sqi * rigidPenalty).coerceIn(0.0, 1.0)

        val status = when {
            sqi < 0.25 && elapsed >= 12.0 -> VitalStatus.LOW_QUALITY
            elapsed >= targetDurationSec -> VitalStatus.COMPLETE
            else -> VitalStatus.MEASURING
        }

        return RespRateEstimate(
            breathsPerMin = finalRr,
            snrDb = snrRes.snrDb,
            confidenceSqi = sqi,
            qualityLevel = qualityFromSqi(sqi),
            effectiveFps = resampled.effectiveFps,
            rigidMotionFlag = lastRigidMotionFlag,
            usedZeroCrossingFallback = usedZc,
            status = status,
            spectrumHz = specHz,
            spectrumPower = specPwr,
            regionWaveforms = previewWaves,
            breathCount = breathCounter.count,
            breathPhase = breathCounter.currentPhase,
            lastBreathIntervalSec = breathCounter.lastIntervalSec
        )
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
