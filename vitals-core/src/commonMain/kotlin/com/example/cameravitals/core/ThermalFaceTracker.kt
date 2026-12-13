package com.example.cameravitals.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class ThermalTrackingResult(
    val faceBox: TrackedBox,
    val nostrilBox: TrackedBox,
    val leftCheekBox: TrackedBox,
    val rightCheekBox: TrackedBox,
    val chestBox: TrackedBox,
    val nostrilTempC: Double,
    val cheekRefTempC: Double,
    val bgP20TempC: Double,
    val locked: Boolean,
    val topClipped: Boolean,
    val motionGated: Boolean,
    val headSpeedPxPerSec: Double,
    val subpixelDx: Double,
    val subpixelDy: Double
)

/**
 * Pure Kotlin two-stage thermal Face / Nostril / Bilateral Cheek / Chest tracker:
 * - Stage 1 (`2x` downsampled O(n) histogram + BFS connected components + neck constriction):
 *   localizes the bare face away from arms/collar/clothing regardless of large head excursions.
 * - Stage 2 (`64x64` separable radix-2 DoG phase correlation via `SignalFilters.fftInPlace`):
 *   locks sub-pixel alignment (`~0.5 px` RMSE) so sharp `~2 °C/px` nostril-skin boundaries do not
 *   convert coarse mask threshold jitter into false temperature oscillations.
 * - Velocity gate flags rapid head relocations (`> 18 px/s`) and re-anchors once settled.
 */
class ThermalFaceTracker(
    private val emaAlpha: Double = 0.28,
    private val velocityGatePxPerSec: Double = 18.0
) {
    companion object {
        private const val PATCH = 64
        private const val PATCH_N = PATCH * PATCH
        private const val HIST_BINS = 512
        private const val HIST_MIN_C = -10.0f
        private const val HIST_MAX_C = 65.0f

        /**
         * Orients unrotated sensor temperature matrix `[srcW x srcH]` into upright `[dstW x dstH]`
         * matching Android CameraX / UVC preview rotation & mirroring. Returns `(dstW to dstH)`.
         */
        fun orientTempGrid(
            srcTempC: FloatArray,
            srcW: Int,
            srcH: Int,
            rotationDeg: Int,
            mirrorH: Boolean,
            outUp: FloatArray
        ): Pair<Int, Int> {
            val deg = ((rotationDeg % 360) + 360) % 360
            val dstW = if (deg == 90 || deg == 270) srcH else srcW
            val dstH = if (deg == 90 || deg == 270) srcW else srcH
            if (srcTempC.size < srcW * srcH || outUp.size < dstW * dstH || srcW <= 0 || srcH <= 0) {
                return dstW to dstH
            }
            for (dy in 0 until dstH) {
                val vNorm = (dy + 0.5f) / dstH
                val rowOff = dy * dstW
                for (dx in 0 until dstW) {
                    val uNorm = (dx + 0.5f) / dstW
                    val ue = if (mirrorH) 1f - uNorm else uNorm
                    val rx: Float
                    val ry: Float
                    when (deg) {
                        90 -> { rx = vNorm; ry = 1f - ue }
                        180 -> { rx = 1f - ue; ry = 1f - vNorm }
                        270 -> { rx = 1f - vNorm; ry = ue }
                        else -> { rx = ue; ry = vNorm }
                    }
                    val sx = (rx * (srcW - 1)).toInt().coerceIn(0, srcW - 1)
                    val sy = (ry * (srcH - 1)).toInt().coerceIn(0, srcH - 1)
                    outUp[rowOff + dx] = srcTempC[sy * srcW + sx]
                }
            }
            return dstW to dstH
        }
    }

    // Smooth Stage-1 state: [cxPx, yChinPx, wFacePx, hCanonPx, yTopPx]
    private var hasSmoothFace = false
    private var smCx = 0.0
    private var smYChin = 0.0
    private var smWFace = 0.0
    private var smHCanon = 0.0
    private var smYTop = 0.0

    // Velocity tracking for motion gate
    private var prevTimestampMs = Double.NaN
    private var prevCxPx = 0.0
    private var prevCyPx = 0.0
    private var smoothedSpeed = 0.0
    private var wasMotionGated = false
    private var settledFrames = 0

    // Stage-1 reusable downsampled buffers (max 128 x 128)
    private var dsW = 0
    private var dsH = 0
    private var dsTemp = FloatArray(0)
    private var maskA = ByteArray(0)
    private var maskB = ByteArray(0)
    private var labels = IntArray(0)
    private var bfsQueue = IntArray(0)
    private val histAll = IntArray(HIST_BINS)
    private val histFg = IntArray(HIST_BINS)

    // Stage-2 64x64 phase-correlation reusable buffers
    private val hann1D = DoubleArray(PATCH) { i ->
        0.5 * (1.0 - cos(2.0 * PI * i / (PATCH - 1)))
    }
    private val hann2D = DoubleArray(PATCH_N) { idx ->
        hann1D[idx / PATCH] * hann1D[idx % PATCH]
    }
    private val patchRaw = DoubleArray(PATCH_N)
    private val patchTmp = DoubleArray(PATCH_N)
    private val patchBlur = DoubleArray(PATCH_N)
    private val curBp = DoubleArray(PATCH_N)
    private var hasTmpl = false
    private val tmplBp = DoubleArray(PATCH_N)
    private val tmplRe = DoubleArray(PATCH_N)
    private val tmplIm = DoubleArray(PATCH_N)
    private val curRe = DoubleArray(PATCH_N)
    private val curIm = DoubleArray(PATCH_N)
    private val corrRe = DoubleArray(PATCH_N)
    private val corrIm = DoubleArray(PATCH_N)
    private val fftRowRe = DoubleArray(PATCH)
    private val fftRowIm = DoubleArray(PATCH)

    fun reset() {
        hasSmoothFace = false
        prevTimestampMs = Double.NaN
        smoothedSpeed = 0.0
        wasMotionGated = false
        settledFrames = 0
        hasTmpl = false
    }

    private fun ensureDsBuffers(w: Int, h: Int) {
        val nw = max(8, w / 2)
        val nh = max(8, h / 2)
        if (nw != dsW || nh != dsH) {
            dsW = nw
            dsH = nh
            val n = nw * nh
            dsTemp = FloatArray(n)
            maskA = ByteArray(n)
            maskB = ByteArray(n)
            labels = IntArray(n)
            bfsQueue = IntArray(n)
        }
    }

    private fun tempToBin(t: Float): Int {
        val norm = (t - HIST_MIN_C) / (HIST_MAX_C - HIST_MIN_C)
        return (norm * (HIST_BINS - 1)).toInt().coerceIn(0, HIST_BINS - 1)
    }

    private fun binToTemp(bin: Int): Float =
        HIST_MIN_C + (bin.toFloat() / (HIST_BINS - 1)) * (HIST_MAX_C - HIST_MIN_C)

    private fun percentileFromHist(hist: IntArray, totalCount: Int, q: Double): Float {
        if (totalCount <= 0) return 30.0f
        val target = (totalCount * q).toInt().coerceIn(0, totalCount - 1)
        var acc = 0
        for (b in 0 until HIST_BINS) {
            acc += hist[b]
            if (acc > target) return binToTemp(b)
        }
        return binToTemp(HIST_BINS - 1)
    }

    /** Updates tracker with an upright temperature array `[width x height]` in °C. */
    fun update(timestampMs: Double, tempUp: FloatArray, width: Int, height: Int): ThermalTrackingResult {
        if (width <= 8 || height <= 8 || tempUp.size < width * height) {
            return ThermalTrackingResult(
                faceBox = TrackedBox(0.25f, 0.08f, 0.40f, 0.35f),
                nostrilBox = TrackedBox(0.36f, 0.22f, 0.16f, 0.08f),
                leftCheekBox = TrackedBox(0.27f, 0.22f, 0.07f, 0.08f),
                rightCheekBox = TrackedBox(0.54f, 0.22f, 0.07f, 0.08f),
                chestBox = TrackedBox(0.05f, 0.45f, 0.90f, 0.48f),
                nostrilTempC = 0.0,
                cheekRefTempC = Double.NaN,
                bgP20TempC = 0.0,
                locked = false,
                topClipped = false,
                motionGated = false,
                headSpeedPxPerSec = 0.0,
                subpixelDx = 0.0,
                subpixelDy = 0.0
            )
        }

        ensureDsBuffers(width, height)
        val dw = dsW
        val dh = dsH
        val dn = dw * dh
        histAll.fill(0)
        histFg.fill(0)

        for (y in 0 until dh) {
            val sy = min(height - 1, y * 2) * width
            val rowOff = y * dw
            for (x in 0 until dw) {
                val t = tempUp[sy + min(width - 1, x * 2)]
                val tf = if (t.isFinite()) t else 25.0f
                dsTemp[rowOff + x] = tf
                histAll[tempToBin(tf)]++
            }
        }

        val bgP20 = percentileFromHist(histAll, dn, 0.20)
        val bgP25 = percentileFromHist(histAll, dn, 0.25)
        val bodyThresh = max(bgP25 + 1.6f, 31.2f)

        var fgCount = 0
        for (i in 0 until dn) {
            val t = dsTemp[i]
            if (t > bodyThresh) {
                maskA[i] = 1
                histFg[tempToBin(t)]++
                fgCount++
            } else {
                maskA[i] = 0
            }
        }

        val skinThresh = if (fgCount > 60) {
            val fgP70 = percentileFromHist(histFg, fgCount, 0.70)
            val fgP95 = percentileFromHist(histFg, fgCount, 0.95)
            max(bgP25 + 4.5f, min(37.6f, max(fgP70, fgP95 - 3.5f)))
        } else {
            bgP25 + 4.5f
        }

        // Binary close on bodyMask (dilate3x3 -> erode3x3)
        dilate3x3(maskA, maskB, dw, dh)
        erode3x3(maskB, maskA, dw, dh) // maskA = closed bodyMask

        // skinMask = (dsTemp > skinThresh) & bodyMask -> close3x3 -> open3x3
        for (i in 0 until dn) {
            maskB[i] = if (maskA[i].toInt() == 1 && dsTemp[i] > skinThresh) 1 else 0
        }
        dilate3x3(maskB, labels, dw, dh)
        // Use maskB as temp via helper byte over labels
        val closedSkin = ByteArray(dn)
        erodeFromInt3x3(labels, closedSkin, dw, dh)
        erode3x3(closedSkin, maskB, dw, dh)
        dilate3x3(maskB, closedSkin, dw, dh) // closedSkin = cleaned skinMask; maskA = bodyMask

        // Connected components BFS on closedSkin
        labels.fill(0)
        var nextLabel = 0
        var bestLabel = 0
        var bestScore = -1e9
        var bestX0 = 0; var bestY0 = 0; var bestX1 = 0; var bestY1 = 0
        var bestMeanT = bgP25.toDouble()

        for (i in 0 until dn) {
            if (closedSkin[i].toInt() == 0 || labels[i] != 0) continue
            nextLabel++
            var qHead = 0
            var qTail = 0
            bfsQueue[qTail++] = i
            labels[i] = nextLabel

            var area = 0
            var minX = dw; var minY = dh
            var maxX = 0; var maxY = 0
            var sumX = 0.0; var sumY = 0.0; var sumT = 0.0

            while (qHead < qTail) {
                val p = bfsQueue[qHead++]
                val px = p % dw
                val py = p / dw
                area++
                if (px < minX) minX = px
                if (px > maxX) maxX = px
                if (py < minY) minY = py
                if (py > maxY) maxY = py
                sumX += px; sumY += py; sumT += dsTemp[p]

                val xLo = max(0, px - 1); val xHi = min(dw - 1, px + 1)
                val yLo = max(0, py - 1); val yHi = min(dh - 1, py + 1)
                for (ny in yLo..yHi) {
                    val ro = ny * dw
                    for (nx in xLo..xHi) {
                        val np = ro + nx
                        if (closedSkin[np].toInt() != 0 && labels[np] == 0) {
                            labels[np] = nextLabel
                            bfsQueue[qTail++] = np
                        }
                    }
                }
            }

            if (area < 45) continue
            val cx = sumX / area
            val cy = sumY / area
            if (cy > dh * 0.72) continue
            val bw = maxX - minX + 1
            val meanT = sumT / area
            val topPref = (dh - minY).toDouble() / dh
            val centerPref = 1.0 - abs(cx - 0.5 * dw) / (0.65 * dw)
            val sideArmPenalty = if ((minX <= 1 || maxX >= dw - 2) && (cx < 0.24 * dw || cx > 0.76 * dw)) 1.8 else 0.0
            val score = 2.0 * topPref + 1.1 * centerPref + 0.35 * (meanT - skinThresh) +
                min(area * 4, 3200) / 2200.0 - sideArmPenalty

            if (score > bestScore) {
                bestScore = score
                bestLabel = nextLabel
                bestX0 = minX; bestY0 = minY; bestX1 = maxX; bestY1 = maxY
                bestMeanT = meanT
            }
        }

        val locked = bestLabel > 0
        var topClipped = false

        if (locked) {
            val bw = bestX1 - bestX0 + 1
            val bh = bestY1 - bestY0 + 1
            var x0Eff = bestX0
            var bwEff = bw

            // Arm-touch split guard
            if (bw > (0.58 * dw).toInt() && (bestX0 <= 1 || bestX1 >= dw - 2)) {
                val upperH = max(6, min(bh, (0.65 * bh).toInt()))
                var peakCol = 0
                var peakCnt = -1
                for (dx in 0 until bw) {
                    var cnt = 0
                    for (dy in 0 until upperH) {
                        if (labels[(bestY0 + dy) * dw + (bestX0 + dx)] == bestLabel) cnt++
                    }
                    if (cnt > peakCnt) {
                        peakCnt = cnt; peakCol = dx
                    }
                }
                val halfW = (0.24 * dw).toInt()
                val lx = max(0, peakCol - halfW)
                val rx = min(bw, peakCol + halfW)
                x0Eff = bestX0 + lx
                bwEff = max(12, rx - lx)
            }

            val rowSkinW = IntArray(bh)
            for (r in 0 until bh) {
                var cnt = 0
                val ro = (bestY0 + r) * dw
                for (dx in 0 until bwEff) {
                    if (labels[ro + x0Eff + dx] == bestLabel) cnt++
                }
                rowSkinW[r] = cnt
            }

            val peakSpan = max(1, min(bh, (0.72 * bh).toInt()))
            var wPeakIdx = 0
            var wPeak = 1
            for (r in 0 until peakSpan) {
                if (rowSkinW[r] > wPeak) {
                    wPeak = rowSkinW[r]; wPeakIdx = r
                }
            }

            var yChinDs = bestY0 + bh
            val searchStart = min(bh - 1, wPeakIdx + max(4, (0.18 * wPeak).toInt()))
            for (r in searchStart until bh) {
                var bodyW = 0
                val absRow = bestY0 + r
                if (absRow < dh) {
                    val ro = absRow * dw
                    for (x in 0 until dw) if (maskA[ro + x].toInt() != 0) bodyW++
                }
                if (rowSkinW[r] < 0.42 * wPeak || bodyW > max(1.70 * wPeak, 0.74 * dw)) {
                    yChinDs = absRow
                    break
                }
            }

            val maxAnatH = (1.42 * bwEff).toInt()
            if (yChinDs - bestY0 > maxAnatH && bestY0 > 2) {
                yChinDs = bestY0 + maxAnatH
            }

            val effRows = max(1, yChinDs - bestY0)
            val colMinCnt = max(1, (0.15 * effRows).toInt())
            var fx0Ds = -1
            var fx1Ds = -1
            for (dx in 0 until bwEff) {
                var cnt = 0
                for (ry in bestY0 until min(dh, yChinDs)) {
                    if (labels[ry * dw + x0Eff + dx] == bestLabel) cnt++
                }
                if (cnt > colMinCnt) {
                    if (fx0Ds < 0) fx0Ds = x0Eff + dx
                    fx1Ds = x0Eff + dx + 1
                }
            }
            if (fx0Ds < 0 || fx1Ds <= fx0Ds) {
                fx0Ds = x0Eff; fx1Ds = x0Eff + bwEff
            }

            // Convert back to full-res upright pixels
            val fx0Px = fx0Ds * 2.0
            val fx1Px = fx1Ds * 2.0
            val yTopPx = bestY0 * 2.0
            val yChinPx = yChinDs * 2.0
            val wFacePx = (fx1Px - fx0Px).coerceIn(24.0, 0.56 * width)
            val cxPx = 0.5 * (fx0Px + fx1Px)
            topClipped = yTopPx <= 3.0
            val hObsPx = max(16.0, yChinPx - yTopPx)
            val hCanonPx = if (topClipped) max(hObsPx, 1.25 * wFacePx) else max(hObsPx, 1.05 * wFacePx)

            if (!hasSmoothFace) {
                smCx = cxPx; smYChin = yChinPx; smWFace = wFacePx; smHCanon = hCanonPx; smYTop = yTopPx
                hasSmoothFace = true
            } else {
                smCx += emaAlpha * (cxPx - smCx).coerceIn(-12.0, 12.0)
                smYChin += emaAlpha * (yChinPx - smYChin).coerceIn(-12.0, 12.0)
                smWFace += emaAlpha * (wFacePx - smWFace).coerceIn(-12.0, 12.0)
                smHCanon += emaAlpha * (hCanonPx - smHCanon).coerceIn(-12.0, 12.0)
                smYTop += emaAlpha * (yTopPx - smYTop)
            }
        } else if (!hasSmoothFace) {
            smCx = 0.5 * width
            smYChin = 0.42 * height
            smWFace = 0.30 * width
            smHCanon = 0.30 * height
            smYTop = 0.12 * height
            hasSmoothFace = true
        }

        val faceW = (smWFace / width).toFloat().coerceIn(0.16f, 0.68f)
        val faceH = ((smYChin - max(0.0, smYTop)) / height).toFloat().coerceIn(0.16f, 0.68f)
        val faceX = ((smCx / width).toFloat() - 0.5f * faceW).coerceIn(0.02f, max(0.02f, 0.96f - faceW))
        val faceY = (((smYChin - faceH * height) / height).toFloat()).coerceIn(0f, max(0f, 0.96f - faceH))
        val faceBox = TrackedBox(faceX, faceY, faceW, faceH)

        val hCanonN = max(faceH, 1.25f * faceW * (width.toFloat() / height)).coerceAtMost(0.62f)
        val chinN = (smYChin / height).toFloat().coerceIn(0.18f, 0.88f)
        val cxN = (smCx / width).toFloat().coerceIn(0.08f, 0.92f)

        val nosW = (0.30f * faceW).coerceIn(0.08f, 0.18f)
        val nosH = (0.16f * hCanonN).coerceIn(0.055f, 0.11f)
        val nosY = (chinN - 0.66f * hCanonN).coerceIn(0.02f, max(0.02f, 0.96f - nosH))
        val nosX = (cxN - 0.5f * nosW).coerceIn(0.02f, max(0.02f, 0.98f - nosW))

        val padW = (0.20f * faceW).coerceIn(0.055f, 0.12f)
        val padH = max(nosH, 0.075f)
        val lcX = max(0.02f, min(nosX - padW - 0.015f, faceX + 0.05f * faceW))
        val rcX = max(nosX + nosW + 0.015f, min(0.98f - padW, faceX + faceW - padW - 0.05f * faceW))

        val chestW = (2.5f * faceW).coerceIn(0.38f, 0.92f)
        val chestH = (1.35f * hCanonN).coerceIn(0.24f, 0.56f)
        val chestY = (chinN + 0.08f * hCanonN).coerceIn(0.08f, max(0.08f, 0.98f - chestH))
        val chestX = (cxN - 0.5f * chestW).coerceIn(0.04f, max(0.04f, 0.96f - chestW))
        val chestBox = TrackedBox(chestX, chestY, chestW, chestH)

        // Stage-2: 64x64 sub-pixel phase correlation & velocity gating
        val coarseNosCxPx = (nosX + 0.5f * nosW) * width
        val coarseNosCyPx = (nosY + 0.5f * nosH) * height

        if (prevTimestampMs.isFinite() && timestampMs > prevTimestampMs + 1.0) {
            val dtSec = (timestampMs - prevTimestampMs) / 1000.0
            val instSpeed = hypot(coarseNosCxPx - prevCxPx, coarseNosCyPx - prevCyPx) / max(0.01, dtSec)
            smoothedSpeed = 0.6 * smoothedSpeed + 0.4 * instSpeed
        }
        prevTimestampMs = timestampMs
        prevCxPx = coarseNosCxPx.toDouble()
        prevCyPx = coarseNosCyPx.toDouble()

        val motionGated = !locked || smoothedSpeed > velocityGatePxPerSec
        if (!motionGated && wasMotionGated) {
            settledFrames++
            if (settledFrames >= 3) {
                hasTmpl = false
                settledFrames = 0
                wasMotionGated = false
            }
        } else if (motionGated) {
            wasMotionGated = true
            settledFrames = 0
        }

        val (dxSub, dySub) = computeSubpixelShift(tempUp, width, height, coarseNosCxPx.toDouble(), coarseNosCyPx.toDouble(), !motionGated)

        val du = (dxSub / width).toFloat()
        val dv = (dySub / height).toFloat()
        val stabNosX = (nosX + du).coerceIn(0.01f, 0.99f - nosW)
        val stabNosY = (nosY + dv).coerceIn(0.01f, 0.99f - nosH)
        val stabLeftCheek = TrackedBox(
            (lcX + du).coerceIn(0.01f, 0.99f - padW),
            (nosY + dv).coerceIn(0.01f, 0.99f - padH),
            padW,
            padH
        )
        val stabRightCheek = TrackedBox(
            (rcX + du).coerceIn(0.01f, 0.99f - padW),
            (nosY + dv).coerceIn(0.01f, 0.99f - padH),
            padW,
            padH
        )
        val nostrilBox = TrackedBox(stabNosX, stabNosY, nosW, nosH)

        val nostrilTempC = sampleBoxBilinear(tempUp, width, height, nostrilBox, steps = 12)
        val leftC = sampleBoxBilinear(tempUp, width, height, stabLeftCheek, steps = 8)
        val rightC = sampleBoxBilinear(tempUp, width, height, stabRightCheek, steps = 8)
        val cheekRefTempC = 0.5 * (leftC + rightC)

        return ThermalTrackingResult(
            faceBox = faceBox,
            nostrilBox = nostrilBox,
            leftCheekBox = stabLeftCheek,
            rightCheekBox = stabRightCheek,
            chestBox = chestBox,
            nostrilTempC = nostrilTempC,
            cheekRefTempC = cheekRefTempC,
            bgP20TempC = bgP20.toDouble(),
            locked = locked,
            topClipped = topClipped,
            motionGated = motionGated,
            headSpeedPxPerSec = smoothedSpeed,
            subpixelDx = dxSub,
            subpixelDy = dySub
        )
    }

    private fun computeSubpixelShift(
        tempUp: FloatArray,
        w: Int,
        h: Int,
        cxPx: Double,
        cyPx: Double,
        allowUpdate: Boolean
    ): Pair<Double, Double> {
        extract64x64Bandpass(tempUp, w, h, cxPx, cyPx, curBp)
        if (!hasTmpl) {
            curBp.copyInto(tmplBp)
            hasTmpl = true
            return 0.0 to 0.0
        }

        fft2DForward(curBp, curRe, curIm)
        fft2DForward(tmplBp, tmplRe, tmplIm)

        // Cross-power spectrum: cur * conj(tmpl) / |...|
        for (i in 0 until PATCH_N) {
            val cr = curRe[i]; val ci = curIm[i]
            val tr = tmplRe[i]; val ti = tmplIm[i]
            val pr = cr * tr + ci * ti
            val pi = ci * tr - cr * ti
            val mag = max(1e-8, sqrt(pr * pr + pi * pi))
            corrRe[i] = pr / mag
            corrIm[i] = pi / mag
        }

        ifft2DInPlace(corrRe, corrIm)

        // Peak within [-12..+12] circular shift lag
        val maxLag = 12
        var bestK = 0
        var bestL = 0
        var bestVal = -1e9
        for (ly in -maxLag..maxLag) {
            val ky = (ly + PATCH) and (PATCH - 1)
            val rowOff = ky * PATCH
            for (lx in -maxLag..maxLag) {
                val kx = (lx + PATCH) and (PATCH - 1)
                val v = corrRe[rowOff + kx]
                if (v > bestVal) {
                    bestVal = v
                    bestK = kx
                    bestL = ky
                }
            }
        }

        if (bestVal < 0.025) {
            return 0.0 to 0.0
        }

        val leftV = corrRe[bestL * PATCH + ((bestK - 1 + PATCH) and (PATCH - 1))]
        val rightV = corrRe[bestL * PATCH + ((bestK + 1) and (PATCH - 1))]
        val upV = corrRe[((bestL - 1 + PATCH) and (PATCH - 1)) * PATCH + bestK]
        val dnV = corrRe[((bestL + 1) and (PATCH - 1)) * PATCH + bestK]
        val dXDenom = leftV - 2.0 * bestVal + rightV
        val dYDenom = upV - 2.0 * bestVal + dnV
        val subX = if (abs(dXDenom) > 1e-9) (0.5 * (leftV - rightV) / dXDenom).coerceIn(-0.5, 0.5) else 0.0
        val subY = if (abs(dYDenom) > 1e-9) (0.5 * (upV - dnV) / dYDenom).coerceIn(-0.5, 0.5) else 0.0

        val rawDx = (if (bestK > PATCH / 2) bestK - PATCH else bestK) + subX
        val rawDy = (if (bestL > PATCH / 2) bestL - PATCH else bestL) + subY
        val dx = rawDx.coerceIn(-12.0, 12.0)
        val dy = rawDy.coerceIn(-12.0, 12.0)

        if (allowUpdate) {
            extract64x64Bandpass(tempUp, w, h, cxPx + dx, cyPx + dy, curBp)
            for (i in 0 until PATCH_N) {
                tmplBp[i] = 0.94 * tmplBp[i] + 0.06 * curBp[i]
            }
        }
        return dx to dy
    }

    private fun extract64x64Bandpass(
        tempUp: FloatArray,
        w: Int,
        h: Int,
        cxPx: Double,
        cyPx: Double,
        outBp: DoubleArray
    ) {
        val half = PATCH * 0.5 - 0.5
        var sum = 0.0
        for (py in 0 until PATCH) {
            val sy = cyPx - half + py
            val rowOff = py * PATCH
            for (px in 0 until PATCH) {
                val sx = cxPx - half + px
                val v = bilinearAt(tempUp, w, h, sx, sy)
                patchRaw[rowOff + px] = v
                sum += v
            }
        }
        val mean = sum / PATCH_N
        var varSum = 0.0
        for (i in 0 until PATCH_N) {
            val d = patchRaw[i] - mean
            patchRaw[i] = d
            varSum += d * d
        }
        val invStd = 1.0 / max(0.2, sqrt(varSum / PATCH_N))
        for (i in 0 until PATCH_N) patchRaw[i] *= invStd

        // Fast separable 9x9 box blur -> spatial DoG bandpass
        val rad = 4
        val kSize = (rad * 2 + 1).toDouble()
        for (py in 0 until PATCH) {
            val ro = py * PATCH
            for (px in 0 until PATCH) {
                var acc = 0.0
                for (k in -rad..rad) acc += patchRaw[ro + (px + k).coerceIn(0, PATCH - 1)]
                patchTmp[ro + px] = acc / kSize
            }
        }
        for (px in 0 until PATCH) {
            for (py in 0 until PATCH) {
                var acc = 0.0
                for (k in -rad..rad) acc += patchTmp[((py + k).coerceIn(0, PATCH - 1)) * PATCH + px]
                val idx = py * PATCH + px
                patchBlur[idx] = acc / kSize
                outBp[idx] = (patchRaw[idx] - patchBlur[idx]) * hann2D[idx]
            }
        }
    }

    private fun fft2DForward(src: DoubleArray, re: DoubleArray, im: DoubleArray) {
        src.copyInto(re)
        im.fill(0.0)
        // Row FFTs
        for (r in 0 until PATCH) {
            val off = r * PATCH
            for (c in 0 until PATCH) {
                fftRowRe[c] = re[off + c]; fftRowIm[c] = im[off + c]
            }
            SignalFilters.fftInPlace(fftRowRe, fftRowIm)
            for (c in 0 until PATCH) {
                re[off + c] = fftRowRe[c]; im[off + c] = fftRowIm[c]
            }
        }
        // Col FFTs
        for (c in 0 until PATCH) {
            for (r in 0 until PATCH) {
                fftRowRe[r] = re[r * PATCH + c]; fftRowIm[r] = im[r * PATCH + c]
            }
            SignalFilters.fftInPlace(fftRowRe, fftRowIm)
            for (r in 0 until PATCH) {
                re[r * PATCH + c] = fftRowRe[r]; im[r * PATCH + c] = fftRowIm[r]
            }
        }
    }

    private fun ifft2DInPlace(re: DoubleArray, im: DoubleArray) {
        for (i in 0 until PATCH_N) im[i] = -im[i]
        // Reuse row & col forward FFT on conjugated array
        for (r in 0 until PATCH) {
            val off = r * PATCH
            for (c in 0 until PATCH) {
                fftRowRe[c] = re[off + c]; fftRowIm[c] = im[off + c]
            }
            SignalFilters.fftInPlace(fftRowRe, fftRowIm)
            for (c in 0 until PATCH) {
                re[off + c] = fftRowRe[c]; im[off + c] = fftRowIm[c]
            }
        }
        val invN = 1.0 / PATCH_N
        for (c in 0 until PATCH) {
            for (r in 0 until PATCH) {
                fftRowRe[r] = re[r * PATCH + c]; fftRowIm[r] = im[r * PATCH + c]
            }
            SignalFilters.fftInPlace(fftRowRe, fftRowIm)
            for (r in 0 until PATCH) {
                re[r * PATCH + c] = fftRowRe[r] * invN
                im[r * PATCH + c] = -fftRowIm[r] * invN
            }
        }
    }

    private fun bilinearAt(arr: FloatArray, w: Int, h: Int, x: Double, y: Double): Double {
        val cx = x.coerceIn(0.0, (w - 1).toDouble())
        val cy = y.coerceIn(0.0, (h - 1).toDouble())
        val x0 = cx.toInt()
        val y0 = cy.toInt()
        val x1 = min(w - 1, x0 + 1)
        val y1 = min(h - 1, y0 + 1)
        val fx = cx - x0
        val fy = cy - y0
        val v00 = arr[y0 * w + x0].toDouble()
        val v10 = arr[y0 * w + x1].toDouble()
        val v01 = arr[y1 * w + x0].toDouble()
        val v11 = arr[y1 * w + x1].toDouble()
        val top = v00 + fx * (v10 - v00)
        val bot = v01 + fx * (v11 - v01)
        return top + fy * (bot - top)
    }

    private fun sampleBoxBilinear(tempUp: FloatArray, w: Int, h: Int, box: TrackedBox, steps: Int): Double {
        var sum = 0.0
        var cnt = 0
        for (gy in 0 until steps) {
            val v = (box.y + box.h * (gy + 0.5f) / steps).coerceIn(0f, 1f)
            val py = v * (h - 1)
            for (gx in 0 until steps) {
                val u = (box.x + box.w * (gx + 0.5f) / steps).coerceIn(0f, 1f)
                val px = u * (w - 1)
                val t = bilinearAt(tempUp, w, h, px.toDouble(), py.toDouble())
                if (t.isFinite()) {
                    sum += t; cnt++
                }
            }
        }
        return if (cnt > 0) sum / cnt else 0.0
    }

    private fun dilate3x3(src: ByteArray, dst: ByteArray, w: Int, h: Int) {
        for (y in 0 until h) {
            val yLo = max(0, y - 1); val yHi = min(h - 1, y + 1)
            val rowOff = y * w
            for (x in 0 until w) {
                val xLo = max(0, x - 1); val xHi = min(w - 1, x + 1)
                var hit = 0
                for (ny in yLo..yHi) {
                    val ro = ny * w
                    for (nx in xLo..xHi) {
                        if (src[ro + nx].toInt() != 0) { hit = 1; break }
                    }
                    if (hit == 1) break
                }
                dst[rowOff + x] = hit.toByte()
            }
        }
    }

    private fun dilate3x3(src: ByteArray, dst: IntArray, w: Int, h: Int) {
        for (y in 0 until h) {
            val yLo = max(0, y - 1); val yHi = min(h - 1, y + 1)
            val rowOff = y * w
            for (x in 0 until w) {
                val xLo = max(0, x - 1); val xHi = min(w - 1, x + 1)
                var hit = 0
                for (ny in yLo..yHi) {
                    val ro = ny * w
                    for (nx in xLo..xHi) {
                        if (src[ro + nx].toInt() != 0) { hit = 1; break }
                    }
                    if (hit == 1) break
                }
                dst[rowOff + x] = hit
            }
        }
    }

    private fun erode3x3(src: ByteArray, dst: ByteArray, w: Int, h: Int) {
        for (y in 0 until h) {
            val yLo = max(0, y - 1); val yHi = min(h - 1, y + 1)
            val rowOff = y * w
            for (x in 0 until w) {
                val xLo = max(0, x - 1); val xHi = min(w - 1, x + 1)
                var all = 1
                for (ny in yLo..yHi) {
                    val ro = ny * w
                    for (nx in xLo..xHi) {
                        if (src[ro + nx].toInt() == 0) { all = 0; break }
                    }
                    if (all == 0) break
                }
                dst[rowOff + x] = all.toByte()
            }
        }
    }

    private fun erodeFromInt3x3(src: IntArray, dst: ByteArray, w: Int, h: Int) {
        for (y in 0 until h) {
            val yLo = max(0, y - 1); val yHi = min(h - 1, y + 1)
            val rowOff = y * w
            for (x in 0 until w) {
                val xLo = max(0, x - 1); val xHi = min(w - 1, x + 1)
                var all = 1
                for (ny in yLo..yHi) {
                    val ro = ny * w
                    for (nx in xLo..xHi) {
                        if (src[ro + nx] == 0) { all = 0; break }
                    }
                    if (all == 0) break
                }
                dst[rowOff + x] = all.toByte()
            }
        }
    }
}
