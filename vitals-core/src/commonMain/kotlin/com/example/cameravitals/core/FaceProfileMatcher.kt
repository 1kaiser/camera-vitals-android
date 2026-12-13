package com.example.cameravitals.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.math.sqrt

data class ProfileMatchResult(
    val profileId: String,
    val score: Double,
    val margin: Double
)

/**
 * Pure Kotlin 96-dimensional illumination-invariant face appearance descriptor
 * extracted from a `32x32` RGB face patch (no external ML weights required).
 * Works identically on JVM, Android, and Browser Wasm/JS Workers.
 */
object FaceProfileMatcher {
    const val PATCH_SIZE: Int = 32
    const val GRID_CELLS: Int = 4
    const val FEATURES_PER_CELL: Int = 6
    const val DESCRIPTOR_DIM: Int = GRID_CELLS * GRID_CELLS * FEATURES_PER_CELL // 96

    /**
     * Computes a 96-D L2-normalized descriptor from a row-major `32x32x3` RGB float array
     * (`[0..255]`). Computes 4x4 grid statistics of normalized Y, Cb, Cr, `|Gx|`, `|Gy|`, and
     * local luma std so global exposure/brightness changes are rejected.
     */
    fun extractDescriptorFromRgb32(rgb32x32: FloatArray): FloatArray {
        val pxCount = PATCH_SIZE * PATCH_SIZE
        val out = FloatArray(DESCRIPTOR_DIM)
        if (rgb32x32.size < pxCount * 3) return out

        val yArr = DoubleArray(pxCount)
        val cbArr = DoubleArray(pxCount)
        val crArr = DoubleArray(pxCount)
        var ySum = 0.0
        var cbSum = 0.0
        var crSum = 0.0

        for (i in 0 until pxCount) {
            val base = i * 3
            val r = rgb32x32[base].toDouble().coerceIn(0.0, 255.0)
            val g = rgb32x32[base + 1].toDouble().coerceIn(0.0, 255.0)
            val b = rgb32x32[base + 2].toDouble().coerceIn(0.0, 255.0)
            val y = 0.299 * r + 0.587 * g + 0.114 * b
            val cb = -0.168736 * r - 0.331264 * g + 0.5 * b
            val cr = 0.5 * r - 0.418688 * g - 0.081312 * b
            yArr[i] = y
            cbArr[i] = cb
            crArr[i] = cr
            ySum += y
            cbSum += cb
            crSum += cr
        }

        val yMean = ySum / pxCount
        val cbMean = cbSum / pxCount
        val crMean = crSum / pxCount
        var yVar = 0.0
        var cVar = 0.0
        for (i in 0 until pxCount) {
            val dy = yArr[i] - yMean
            val dcb = cbArr[i] - cbMean
            val dcr = crArr[i] - crMean
            yVar += dy * dy
            cVar += dcb * dcb + dcr * dcr
        }
        val yStd = max(6.0, sqrt(yVar / pxCount))
        val cStd = max(4.0, sqrt(cVar / (2.0 * pxCount)))

        for (i in 0 until pxCount) {
            yArr[i] = (yArr[i] - yMean) / yStd
            cbArr[i] = (cbArr[i] - cbMean) / cStd
            crArr[i] = (crArr[i] - crMean) / cStd
        }

        val cellSz = PATCH_SIZE / GRID_CELLS
        val cellPx = (cellSz * cellSz).toDouble()
        for (cy in 0 until GRID_CELLS) {
            for (cx in 0 until GRID_CELLS) {
                var sY = 0.0
                var sY2 = 0.0
                var sCb = 0.0
                var sCr = 0.0
                var sGx = 0.0
                var sGy = 0.0
                val y0 = cy * cellSz
                val x0 = cx * cellSz
                for (dy in 0 until cellSz) {
                    val py = y0 + dy
                    val pym = max(0, py - 1)
                    val pyp = if (py + 1 < PATCH_SIZE) py + 1 else PATCH_SIZE - 1
                    for (dx in 0 until cellSz) {
                        val px = x0 + dx
                        val pxm = max(0, px - 1)
                        val pxp = if (px + 1 < PATCH_SIZE) px + 1 else PATCH_SIZE - 1
                        val idx = py * PATCH_SIZE + px
                        val yv = yArr[idx]
                        sY += yv
                        sY2 += yv * yv
                        sCb += cbArr[idx]
                        sCr += crArr[idx]
                        sGx += abs(yArr[py * PATCH_SIZE + pxp] - yArr[py * PATCH_SIZE + pxm]) * 0.5
                        sGy += abs(yArr[pyp * PATCH_SIZE + px] - yArr[pym * PATCH_SIZE + px]) * 0.5
                    }
                }
                val mY = sY / cellPx
                val vY = max(0.0, sY2 / cellPx - mY * mY)
                val outIdx = (cy * GRID_CELLS + cx) * FEATURES_PER_CELL
                out[outIdx] = mY.toFloat()
                out[outIdx + 1] = sqrt(vY).toFloat()
                out[outIdx + 2] = (sCb / cellPx).toFloat()
                out[outIdx + 3] = (sCr / cellPx).toFloat()
                out[outIdx + 4] = (sGx / cellPx).toFloat()
                out[outIdx + 5] = (sGy / cellPx).toFloat()
            }
        }

        var norm2 = 0.0
        for (v in out) norm2 += v * v
        val invNorm = if (norm2 > 1e-12) (1.0 / sqrt(norm2)).toFloat() else 0f
        if (invNorm > 0f) {
            for (i in out.indices) out[i] *= invNorm
        }
        return out
    }

    /** Decodes a compact 32*32*3 Latin-1 / RGB string (`code in 0..255`) into 96-D descriptor. */
    fun extractDescriptorFromLatin1Rgb32(rgb32Latin1: String): FloatArray {
        val expected = PATCH_SIZE * PATCH_SIZE * 3
        val floats = FloatArray(expected)
        val limit = if (rgb32Latin1.length < expected) rgb32Latin1.length else expected
        for (i in 0 until limit) {
            floats[i] = (rgb32Latin1[i].code and 0xFF).toFloat()
        }
        return extractDescriptorFromRgb32(floats)
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Double {
        if (a.size != DESCRIPTOR_DIM || b.size != DESCRIPTOR_DIM) return 0.0
        var dot = 0.0
        var na = 0.0
        var nb = 0.0
        for (i in 0 until DESCRIPTOR_DIM) {
            val av = a[i].toDouble()
            val bv = b[i].toDouble()
            dot += av * bv
            na += av * av
            nb += bv * bv
        }
        val denom = sqrt(na * nb)
        return if (denom > 1e-12) (dot / denom).coerceIn(-1.0, 1.0) else 0.0
    }

    fun encodeCsv(desc: FloatArray): String {
        val sb = StringBuilder(desc.size * 7)
        for (i in desc.indices) {
            if (i > 0) sb.append(',')
            val scaled = (desc[i] * 10000.0).roundToLong()
            val neg = scaled < 0
            val a = if (neg) -scaled else scaled
            val whole = a / 10000
            val frac = a % 10000
            if (neg) sb.append('-')
            sb.append(whole).append('.')
            if (frac < 10) sb.append("000")
            else if (frac < 100) sb.append("00")
            else if (frac < 1000) sb.append('0')
            sb.append(frac)
        }
        return sb.toString()
    }

    fun decodeCsv(csv: String): FloatArray {
        if (csv.isBlank()) return FloatArray(0)
        val parts = csv.split(',')
        if (parts.size != DESCRIPTOR_DIM) return FloatArray(0)
        val out = FloatArray(DESCRIPTOR_DIM)
        for (i in parts.indices) {
            out[i] = parts[i].trim().toFloatOrNull() ?: return FloatArray(0)
        }
        return out
    }

    /**
     * Matches [query] against saved profile descriptors `(profileId, descriptor)`.
     * Returns best match when similarity clears threshold (`>= 0.80` for single profile,
     * or `>= 0.78` with `>= 0.04` margin over runner-up across multiple profiles).
     */
    fun matchProfile(
        query: FloatArray,
        candidates: List<Pair<String, FloatArray>>,
        minScore: Double = 0.78,
        minMargin: Double = 0.04
    ): ProfileMatchResult? {
        if (query.size != DESCRIPTOR_DIM || candidates.isEmpty()) return null
        var bestId: String? = null
        var bestScore = -1.0
        var secondScore = -1.0

        for ((id, cand) in candidates) {
            if (cand.size != DESCRIPTOR_DIM) continue
            val s = cosineSimilarity(query, cand)
            if (s > bestScore) {
                secondScore = bestScore
                bestScore = s
                bestId = id
            } else if (s > secondScore) {
                secondScore = s
            }
        }

        val winner = bestId ?: return null
        if (secondScore < -0.5) {
            return if (bestScore >= max(0.80, minScore)) {
                ProfileMatchResult(winner, bestScore, bestScore)
            } else null
        }

        val margin = bestScore - secondScore
        return if (bestScore >= minScore && margin >= minMargin) {
            ProfileMatchResult(winner, bestScore, margin)
        } else null
    }
}
