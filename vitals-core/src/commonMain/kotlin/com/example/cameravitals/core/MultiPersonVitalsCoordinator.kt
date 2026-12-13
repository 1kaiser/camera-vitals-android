package com.example.cameravitals.core

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

data class MultiPersonGeometry(
    val faceBox: TrackedBox,
    val torsoBox: TrackedBox,
    val rppgFaceBox: TrackedBox
)

object MultiPersonGeometryHelper {
    /**
     * Sorts detected faces left-to-right (up to [maxPeople]), computes per-person adaptive
     * rPPG & sternum torso boxes, and clamps adjacent torsos at neighboring midpoints so
     * side-by-side subjects never bleed respiratory motion into each other's Eulerian ROI.
     */
    fun computeNonOverlappingBoxes(
        faces: List<TrackedBox>,
        poses: List<HeadPose?> = emptyList(),
        chinXs: List<Float?> = emptyList(),
        chinYs: List<Float?> = emptyList(),
        maxPeople: Int = 4
    ): List<MultiPersonGeometry> {
        if (faces.isEmpty() || maxPeople <= 0) return emptyList()

        val indexed = faces.mapIndexed { idx, box ->
            val pose = poses.getOrNull(idx)
            val cx = chinXs.getOrNull(idx)
            val cy = chinYs.getOrNull(idx)
            idx to Triple(box, pose, cx to cy)
        }.sortedBy { (_, t) ->
            val b = t.first
            b.x + b.w * 0.5f
        }.take(maxPeople)

        val rawGeoms = indexed.map { (_, t) ->
            val face = t.first
            val pose = t.second
            val chinX = t.third.first
            val chinY = t.third.second
            val ad = HeadPoseMath.computeAdaptiveBoxes(
                faceBox = face,
                chinX = chinX,
                chinY = chinY,
                pose = pose
            )
            Triple(face, ad.torsoBox, ad.rppgFaceBox)
        }.toMutableList()

        if (rawGeoms.size == 1) {
            val (f, t, r) = rawGeoms[0]
            return listOf(MultiPersonGeometry(faceBox = f, torsoBox = t, rppgFaceBox = r))
        }

        val adjustedTorsos = rawGeoms.map { it.second }.toMutableList()
        for (i in 0 until rawGeoms.size - 1) {
            val fLeft = rawGeoms[i].first
            val fRight = rawGeoms[i + 1].first
            val cxLeft = fLeft.x + fLeft.w * 0.5f
            val cxRight = fRight.x + fRight.w * 0.5f
            val midX = (0.5f * (cxLeft + cxRight)).coerceIn(0.15f, 0.85f)

            val tL = adjustedTorsos[i]
            val maxRightForLeft = (midX - 0.01f).coerceIn(0.14f, 0.96f)
            var leftX0 = tL.x.coerceIn(0.02f, maxRightForLeft - 0.12f)
            var leftX1 = min(tL.x + tL.w, maxRightForLeft)
            if (leftX1 - leftX0 < 0.12f) {
                leftX0 = max(0.02f, leftX1 - 0.12f)
                leftX1 = min(0.98f, max(leftX1, leftX0 + 0.12f))
            }
            adjustedTorsos[i] = TrackedBox(leftX0, tL.y, (leftX1 - leftX0).coerceAtLeast(0.10f), tL.h)

            val tR = adjustedTorsos[i + 1]
            val minLeftForRight = (midX + 0.01f).coerceIn(0.04f, 0.86f)
            val rightX1Orig = (tR.x + tR.w).coerceIn(0.14f, 0.98f)
            var rightX0 = max(tR.x, minLeftForRight).coerceIn(0.02f, 0.86f)
            var rightX1 = rightX1Orig
            if (rightX1 - rightX0 < 0.12f) {
                rightX1 = min(0.98f, rightX0 + 0.12f)
                rightX0 = min(rightX0, rightX1 - 0.12f)
            }
            adjustedTorsos[i + 1] = TrackedBox(rightX0, tR.y, (rightX1 - rightX0).coerceAtLeast(0.10f), tR.h)
        }

        return rawGeoms.mapIndexed { idx, (face, _, rppgFace) ->
            MultiPersonGeometry(
                faceBox = face,
                torsoBox = adjustedTorsos[idx],
                rppgFaceBox = rppgFace
            )
        }
    }
}

data class PersonVitalsSnapshot(
    val trackId: Int,
    val slotIndex: Int,
    val profileId: String,
    val profileName: String,
    val matchConfidence: Double,
    val faceBox: TrackedBox,
    val torsoBox: TrackedBox,
    val heartRate: HeartRateEstimate?,
    val respRate: RespRateEstimate?,
    val elapsedSec: Double,
    val lastSeenMs: Double
)

data class MultiPersonSnapshot(
    val mode: MeasurementMode,
    val people: List<PersonVitalsSnapshot>
)

/**
 * Coordinates simultaneous per-person HR (facial rPPG) + RR + Breath Counting
 * for up to [maxPeople] subjects segmented in the same video frame.
 */
class MultiPersonVitalsCoordinator(
    val maxPeople: Int = 4,
    var targetDurationSec: Double = VitalsConstants.DEFAULT_MEASUREMENT_SEC,
    private val torsoWidth: Int = VitalsConstants.DEFAULT_TORSO_WIDTH,
    private val torsoHeight: Int = VitalsConstants.DEFAULT_TORSO_HEIGHT
) {
    private class PersonSlot(
        val trackId: Int,
        torsoWidth: Int,
        torsoHeight: Int
    ) {
        val rppgEngine = RppgHeartRateEngine()
        val rrEngine = EulerianRespRateEngine(width = torsoWidth, height = torsoHeight)
        var lastFaceBox = TrackedBox(0.35f, 0.14f, 0.28f, 0.24f)
        var lastTorsoBox = TrackedBox(0.14f, 0.44f, 0.68f, 0.46f)
        var prevTorsoCyNorm: Double? = null
        var prevTorsoTsMs: Double? = null
        var lastSeenMs: Double = Double.NEGATIVE_INFINITY
        var lastHrEvalMs: Double = Double.NEGATIVE_INFINITY
        var lastRrEvalMs: Double = Double.NEGATIVE_INFINITY
        var cachedHr: HeartRateEstimate? = null
        var cachedRr: RespRateEstimate? = null
        var profileId: String = "guest"
        var profileName: String = ""
        var matchConfidence: Double = 0.0

        fun resetEngines() {
            rppgEngine.reset()
            rrEngine.reset()
            prevTorsoCyNorm = null
            prevTorsoTsMs = null
            lastHrEvalMs = Double.NEGATIVE_INFINITY
            lastRrEvalMs = Double.NEGATIVE_INFINITY
            cachedHr = null
            cachedRr = null
        }
    }

    var mode: MeasurementMode = MeasurementMode.DUAL_WEBCAM_RPPG_RR
        private set

    private var nextTrackId: Int = 1
    private val slots = ArrayList<PersonSlot>(maxPeople.coerceAtLeast(1))

    fun setMode(newMode: MeasurementMode) {
        if (mode != newMode) {
            mode = newMode
            reset()
        }
    }

    fun reset() {
        slots.clear()
        nextTrackId = 1
    }

    fun pruneStale(timestampMs: Double, maxStaleMs: Double = 4000.0) {
        val it = slots.iterator()
        while (it.hasNext()) {
            val s = it.next()
            if (s.lastSeenMs.isFinite() && timestampMs - s.lastSeenMs > maxStaleMs) {
                it.remove()
            }
        }
    }

    fun matchOrCreateTrack(
        timestampMs: Double,
        faceBox: TrackedBox,
        torsoBox: TrackedBox,
        excludeTrackIds: Set<Int> = emptySet()
    ): Int {
        var bestSlot: PersonSlot? = null
        var bestScore = Double.NEGATIVE_INFINITY
        val newCx = faceBox.x + faceBox.w * 0.5f
        val newCy = faceBox.y + faceBox.h * 0.5f

        for (slot in slots) {
            if (slot.trackId in excludeTrackIds) continue
            val iou = computeIou(slot.lastFaceBox, faceBox)
            val sCx = slot.lastFaceBox.x + slot.lastFaceBox.w * 0.5f
            val sCy = slot.lastFaceBox.y + slot.lastFaceBox.h * 0.5f
            val dist = hypot((newCx - sCx).toDouble(), (newCy - sCy).toDouble())
            if (iou >= 0.12 || dist <= 0.22) {
                val score = iou * 2.0 - dist
                if (score > bestScore) {
                    bestScore = score
                    bestSlot = slot
                }
            }
        }

        if (bestSlot != null) {
            bestSlot.lastFaceBox = faceBox
            bestSlot.lastTorsoBox = torsoBox
            bestSlot.lastSeenMs = timestampMs
            return bestSlot.trackId
        }

        val targetSlot = if (slots.size < maxPeople) {
            PersonSlot(nextTrackId++, torsoWidth, torsoHeight).also { slots.add(it) }
        } else {
            val recycle = slots
                .filter { it.trackId !in excludeTrackIds }
                .minByOrNull { it.lastSeenMs }
                ?: return -1
            recycle.resetEngines()
            recycle.profileId = "guest"
            recycle.profileName = ""
            recycle.matchConfidence = 0.0
            recycle
        }

        targetSlot.lastFaceBox = faceBox
        targetSlot.lastTorsoBox = torsoBox
        targetSlot.lastSeenMs = timestampMs
        return targetSlot.trackId
    }

    fun pushPersonFrame(
        trackId: Int,
        timestampMs: Double,
        faceBox: TrackedBox,
        torsoBox: TrackedBox,
        faceRgb: DoubleArray?,
        torsoLuma: FloatArray?,
        motionGated: Boolean = false
    ) {
        val slot = slots.firstOrNull { it.trackId == trackId } ?: return
        slot.lastFaceBox = faceBox
        slot.lastTorsoBox = torsoBox
        slot.lastSeenMs = timestampMs

        if (mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR && faceRgb != null && faceRgb.size >= 3) {
            slot.rppgEngine.addFaceRgbSample(timestampMs, faceRgb[0], faceRgb[1], faceRgb[2])
            if (slot.cachedHr == null || timestampMs - slot.lastHrEvalMs >= 250.0 || timestampMs < slot.lastHrEvalMs) {
                slot.cachedHr = slot.rppgEngine.estimate(targetDurationSec)
                slot.lastHrEvalMs = timestampMs
            }
        }

        if ((mode == MeasurementMode.DUAL_WEBCAM_RPPG_RR || mode == MeasurementMode.RESPIRATORY_ONLY) && torsoLuma != null) {
            val torsoCy = torsoBox.y + torsoBox.h * 0.5
            var boxDyPatchPx = 0.0
            var gated = motionGated
            val prevCy = slot.prevTorsoCyNorm
            val prevTs = slot.prevTorsoTsMs
            if (prevCy != null && prevTs != null && timestampMs > prevTs + 1.0) {
                val dCy = torsoCy - prevCy
                boxDyPatchPx = (dCy / torsoBox.h.coerceAtLeast(0.05f)) * torsoHeight
                val dtSec = (timestampMs - prevTs) / 1000.0
                gated = gated || (abs(dCy) / dtSec > 0.09)
            }
            slot.prevTorsoCyNorm = torsoCy
            slot.prevTorsoTsMs = timestampMs

            slot.rrEngine.addLumaFrame(timestampMs, torsoLuma, boxDyPatchPx = boxDyPatchPx, motionGated = gated)
            if (slot.cachedRr == null || timestampMs - slot.lastRrEvalMs >= 250.0 || timestampMs < slot.lastRrEvalMs) {
                slot.cachedRr = slot.rrEngine.estimate(targetDurationSec)
                slot.lastRrEvalMs = timestampMs
            }
        }
    }

    fun assignProfile(
        trackId: Int,
        profileId: String,
        profileName: String,
        matchConfidence: Double
    ) {
        val slot = slots.firstOrNull { it.trackId == trackId } ?: return
        slot.profileId = profileId
        slot.profileName = profileName
        slot.matchConfidence = matchConfidence
    }

    fun snapshot(forceRecompute: Boolean = false): MultiPersonSnapshot {
        val sorted = slots.sortedBy { it.lastFaceBox.x + it.lastFaceBox.w * 0.5f }
        val people = sorted.mapIndexed { idx, slot ->
            val hr = when (mode) {
                MeasurementMode.DUAL_WEBCAM_RPPG_RR ->
                    if (forceRecompute || slot.cachedHr == null) slot.rppgEngine.estimate(targetDurationSec).also { slot.cachedHr = it } else slot.cachedHr
                else -> null
            }
            val rr = when (mode) {
                MeasurementMode.DUAL_WEBCAM_RPPG_RR, MeasurementMode.RESPIRATORY_ONLY ->
                    if (forceRecompute || slot.cachedRr == null) slot.rrEngine.estimate(targetDurationSec).also { slot.cachedRr = it } else slot.cachedRr
                else -> null
            }
            val elapsed = max(slot.rppgEngine.elapsedSeconds(), slot.rrEngine.elapsedSeconds())
            val dispName = slot.profileName.ifBlank { "Person ${idx + 1}" }
            PersonVitalsSnapshot(
                trackId = slot.trackId,
                slotIndex = idx,
                profileId = slot.profileId,
                profileName = dispName,
                matchConfidence = slot.matchConfidence,
                faceBox = slot.lastFaceBox,
                torsoBox = slot.lastTorsoBox,
                heartRate = hr,
                respRate = rr,
                elapsedSec = elapsed,
                lastSeenMs = if (slot.lastSeenMs.isFinite()) slot.lastSeenMs else 0.0
            )
        }
        return MultiPersonSnapshot(mode = mode, people = people)
    }

    fun snapshotJson(forceRecompute: Boolean = false): String {
        val snap = snapshot(forceRecompute)
        val sb = StringBuilder(2048)
        sb.append('{')
        sb.append("\"mode\":\"").append(snap.mode.id).append("\",")
        sb.append("\"count\":").append(snap.people.size).append(',')
        sb.append("\"people\":[")
        snap.people.forEachIndexed { idx, p ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"trackId\":").append(p.trackId).append(',')
            sb.append("\"slotIndex\":").append(p.slotIndex).append(',')
            sb.append("\"profileId\":\"").append(escapeJson(p.profileId)).append("\",")
            sb.append("\"profileName\":\"").append(escapeJson(p.profileName)).append("\",")
            sb.append("\"matchConfidence\":").append(fmt3(p.matchConfidence)).append(',')
            sb.append("\"elapsedSec\":").append(fmt2(p.elapsedSec)).append(',')
            sb.append("\"faceBox\":"); appendBoxJson(sb, p.faceBox); sb.append(',')
            sb.append("\"torsoBox\":"); appendBoxJson(sb, p.torsoBox); sb.append(',')
            sb.append("\"heartRate\":"); appendHrSummaryJson(sb, p.heartRate); sb.append(',')
            sb.append("\"respRate\":"); appendRrSummaryJson(sb, p.respRate)
            sb.append('}')
        }
        sb.append("]}")
        return sb.toString()
    }

    private fun computeIou(a: TrackedBox, b: TrackedBox): Double {
        val x0 = max(a.x, b.x)
        val y0 = max(a.y, b.y)
        val x1 = min(a.x + a.w, b.x + b.w)
        val y1 = min(a.y + a.h, b.y + b.h)
        if (x1 <= x0 || y1 <= y0) return 0.0
        val inter = (x1 - x0).toDouble() * (y1 - y0).toDouble()
        val union = (a.w * a.h + b.w * b.h).toDouble() - inter
        return if (union > 1e-6) inter / union else 0.0
    }

    private fun appendBoxJson(sb: StringBuilder, b: TrackedBox) {
        sb.append('{')
        sb.append("\"x\":").append(fmt3(b.x.toDouble())).append(',')
        sb.append("\"y\":").append(fmt3(b.y.toDouble())).append(',')
        sb.append("\"w\":").append(fmt3(b.w.toDouble())).append(',')
        sb.append("\"h\":").append(fmt3(b.h.toDouble()))
        sb.append('}')
    }

    private fun appendHrSummaryJson(sb: StringBuilder, hr: HeartRateEstimate?) {
        if (hr == null) {
            sb.append("null")
            return
        }
        sb.append('{')
        sb.append("\"bpm\":").append(fmt2(hr.bpm)).append(',')
        sb.append("\"snrDb\":").append(fmt2(hr.snrDb)).append(',')
        sb.append("\"confidenceSqi\":").append(fmt3(hr.confidenceSqi)).append(',')
        sb.append("\"qualityLevel\":\"").append(hr.qualityLevel.name).append("\",")
        sb.append("\"effectiveFps\":").append(fmt2(hr.effectiveFps)).append(',')
        sb.append("\"status\":\"").append(hr.status.name).append('"')
        sb.append('}')
    }

    private fun appendRrSummaryJson(sb: StringBuilder, rr: RespRateEstimate?) {
        if (rr == null) {
            sb.append("null")
            return
        }
        sb.append('{')
        sb.append("\"breathsPerMin\":").append(fmt2(rr.breathsPerMin)).append(',')
        sb.append("\"snrDb\":").append(fmt2(rr.snrDb)).append(',')
        sb.append("\"confidenceSqi\":").append(fmt3(rr.confidenceSqi)).append(',')
        sb.append("\"qualityLevel\":\"").append(rr.qualityLevel.name).append("\",")
        sb.append("\"effectiveFps\":").append(fmt2(rr.effectiveFps)).append(',')
        sb.append("\"breathCount\":").append(rr.breathCount).append(',')
        sb.append("\"breathPhase\":\"").append(rr.breathPhase.name).append("\",")
        sb.append("\"lastBreathIntervalSec\":").append(fmt2(rr.lastBreathIntervalSec)).append(',')
        sb.append("\"rigidMotionFlag\":").append(rr.rigidMotionFlag).append(',')
        sb.append("\"status\":\"").append(rr.status.name).append('"')
        sb.append('}')
    }

    private fun escapeJson(text: String): String {
        val out = StringBuilder(text.length + 8)
        for (ch in text) {
            when (ch) {
                '\\' -> out.append("\\\\")
                '"' -> out.append("\\\"")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> out.append(ch)
            }
        }
        return out.toString()
    }

    private fun fmt2(v: Double): String = fmtScaled(v, 100L, 2)
    private fun fmt3(v: Double): String = fmtScaled(v, 1000L, 3)

    private fun fmtScaled(v: Double, mult: Long, decimals: Int): String {
        if (!v.isFinite()) return "0"
        val scaled = (v * mult).roundToLong()
        val sign = if (scaled < 0) "-" else ""
        val absVal = if (scaled < 0) -scaled else scaled
        val whole = absVal / mult
        val frac = (absVal % mult).toString().padStart(decimals, '0')
        return "$sign$whole.$frac"
    }
}
