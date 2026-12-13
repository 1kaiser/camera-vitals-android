@file:OptIn(ExperimentalJsExport::class)

package com.example.cameravitals.core

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

private var activeWebSession = VitalsSessionCoordinator()
private val activeBreakAdvisor = BreakAdvisorEngine()
private var activeMultiPerson = MultiPersonVitalsCoordinator()

@JsExport
fun initVitalsSession(
    modeId: String,
    targetDurationSec: Double,
    torsoWidth: Int,
    torsoHeight: Int
) {
    activeWebSession = VitalsSessionCoordinator(
        mode = MeasurementMode.fromId(modeId),
        targetDurationSec = targetDurationSec,
        torsoWidth = torsoWidth,
        torsoHeight = torsoHeight
    )
}

@JsExport
fun resetVitalsSession() {
    activeWebSession.reset()
}

@JsExport
fun pushFingerPpgRois(
    timestampMs: Double,
    rFull: Double, gFull: Double, bFull: Double,
    rLeft: Double, gLeft: Double, bLeft: Double,
    rRight: Double, gRight: Double, bRight: Double,
    rTop: Double, gTop: Double, bTop: Double,
    rBot: Double, gBot: Double, bBot: Double
) {
    activeWebSession.pushFingerPpgRois(
        timestampMs = timestampMs,
        fullRgb = doubleArrayOf(rFull, gFull, bFull),
        leftRgb = doubleArrayOf(rLeft, gLeft, bLeft),
        rightRgb = doubleArrayOf(rRight, gRight, bRight),
        topRgb = doubleArrayOf(rTop, gTop, bTop),
        bottomRgb = doubleArrayOf(rBot, gBot, bBot)
    )
}

@JsExport
fun pushFaceRgb(timestampMs: Double, r: Double, g: Double, b: Double) {
    activeWebSession.pushFaceRgb(timestampMs, r, g, b)
}

/**
 * Accepts a raw Latin-1 / code-unit string where `lumaCodeUnits[i].code in 0..255`,
 * avoiding Base64 overhead and array boxing incompatibilities across wasmJs/js.
 */
@JsExport
fun pushTorsoLumaLatin1(timestampMs: Double, lumaCodeUnits: String) {
    pushTorsoLumaLatin1WithShift(timestampMs, lumaCodeUnits, 0.0, false)
}

@JsExport
fun pushTorsoLumaLatin1WithShift(
    timestampMs: Double,
    lumaCodeUnits: String,
    boxDyPatchPx: Double,
    motionGated: Boolean
) {
    val len = lumaCodeUnits.length
    val floats = FloatArray(len)
    val inv255 = 1.0f / 255.0f
    for (i in 0 until len) {
        floats[i] = (lumaCodeUnits[i].code and 0xFF) * inv255
    }
    activeWebSession.pushTorsoLumaFloats(timestampMs, floats, boxDyPatchPx = boxDyPatchPx, motionGated = motionGated)
}

@JsExport
fun pushThermalTempSample(
    timestampMs: Double,
    roiMeanTempC: Double,
    refMeanTempC: Double,
    minTempC: Double,
    maxTempC: Double
) {
    activeWebSession.pushThermalSample(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC, motionGated = false)
}

@JsExport
fun pushThermalTempSampleGated(
    timestampMs: Double,
    roiMeanTempC: Double,
    refMeanTempC: Double,
    minTempC: Double,
    maxTempC: Double,
    motionGated: Boolean
) {
    activeWebSession.pushThermalSample(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC, motionGated = motionGated)
}

@JsExport
fun extractFaceDescriptorCsv(rgb32Latin1: String): String {
    val desc = FaceProfileMatcher.extractDescriptorFromLatin1Rgb32(rgb32Latin1)
    return FaceProfileMatcher.encodeCsv(desc)
}

/**
 * Accepts `candidatesPipeDelimited` formatted as `id1=csv1|id2=csv2|...`
 * and returns `{"profileId":"...","score":0.91,"margin":0.14}` or `"null"`.
 */
@JsExport
fun matchFaceDescriptorJson(queryCsv: String, candidatesPipeDelimited: String): String {
    val q = FaceProfileMatcher.decodeCsv(queryCsv)
    if (q.size != FaceProfileMatcher.DESCRIPTOR_DIM || candidatesPipeDelimited.isBlank()) return "null"
    val cands = ArrayList<Pair<String, FloatArray>>()
    for (entry in candidatesPipeDelimited.split('|')) {
        val eq = entry.indexOf('=')
        if (eq <= 0) continue
        val id = entry.substring(0, eq)
        val vec = FaceProfileMatcher.decodeCsv(entry.substring(eq + 1))
        if (vec.size == FaceProfileMatcher.DESCRIPTOR_DIM) {
            cands.add(id to vec)
        }
    }
    val m = FaceProfileMatcher.matchProfile(q, cands) ?: return "null"
    val escId = m.profileId.replace("\"", "\\\"")
    val scoreScaled = kotlin.math.round(m.score * 1000.0) / 1000.0
    val marginScaled = kotlin.math.round(m.margin * 1000.0) / 1000.0
    return "{\"profileId\":\"$escId\",\"score\":$scoreScaled,\"margin\":$marginScaled}"
}

@JsExport
fun evalHeadPoseFromMatrixJson(matrixCsv: String, mirrorHorizontal: Boolean): String {
    val parts = matrixCsv.split(',')
    if (parts.size < 16) return "null"
    val floats = FloatArray(16)
    for (i in 0 until 16) {
        val parsed = parts[i].trim().toDoubleOrNull() ?: return "null"
        floats[i] = parsed.toFloat()
    }
    val pose = HeadPoseMath.fromMatrix4x4(floats, mirrorHorizontal = mirrorHorizontal)
    return "{\"yawDeg\":${pose.yawDeg},\"pitchDeg\":${pose.pitchDeg},\"rollDeg\":${pose.rollDeg}," +
        "\"activeCheek\":\"${pose.activeCheek}\",\"motionGated\":${pose.motionGated}," +
        "\"freezeProfile\":${HeadPoseMath.shouldFreezeProfileMatch(pose)}}"
}

@JsExport
fun getVitalsSnapshotJson(forceRecompute: Boolean): String {
    return activeWebSession.snapshotJson(forceRecompute)
}

@JsExport
fun resetBreakAdvisor(seedBaselineRr: Double, seedBaselineHr: Double): String {
    activeBreakAdvisor.reset(seedBaselineRr = seedBaselineRr, seedBaselineHr = seedBaselineHr)
    return activeBreakAdvisor.snapshotJson()
}

@JsExport
fun updateBreakAdvisorJson(
    timestampMs: Double,
    subjectPresent: Boolean,
    rrBrMin: Double,
    rrSqi: Double,
    breathCount: Int,
    breathPhaseName: String,
    lastBreathIntervalSec: Double,
    motionGated: Boolean,
    hrBpm: Double,
    hrSqi: Double,
    thermalSwingC: Double
): String {
    val phase = when (breathPhaseName.trim().uppercase()) {
        "INHALE" -> BreathPhase.INHALE
        "EXHALE" -> BreathPhase.EXHALE
        else -> BreathPhase.IDLE
    }
    activeBreakAdvisor.update(
        timestampMs = timestampMs,
        subjectPresent = subjectPresent,
        rrBrMin = rrBrMin,
        rrSqi = rrSqi,
        breathCount = breathCount,
        breathPhase = phase,
        lastBreathIntervalSec = lastBreathIntervalSec,
        motionGated = motionGated,
        hrBpm = hrBpm,
        hrSqi = hrSqi,
        thermalSwingC = thermalSwingC
    )
    return activeBreakAdvisor.snapshotJson()
}

@JsExport
fun snoozeBreakAdvisorJson(durationSec: Double): String {
    activeBreakAdvisor.snooze(durationSec)
    return activeBreakAdvisor.snapshotJson()
}

@JsExport
fun dismissBreakAdvisorJson(cooldownSec: Double): String {
    activeBreakAdvisor.dismiss(cooldownSec)
    return activeBreakAdvisor.snapshotJson()
}

@JsExport
fun startBreakPacerJson(durationSec: Double): String {
    activeBreakAdvisor.startGuidedPacer(durationSec)
    return activeBreakAdvisor.snapshotJson()
}

@JsExport
fun stopBreakPacerJson(): String {
    activeBreakAdvisor.stopGuidedPacer()
    return activeBreakAdvisor.snapshotJson()
}

@JsExport
fun getBreakAdvisorJson(): String {
    return activeBreakAdvisor.snapshotJson()
}

@JsExport
fun initMultiPersonSession(
    modeId: String,
    targetDurationSec: Double,
    torsoWidth: Int,
    torsoHeight: Int,
    maxPeople: Int
) {
    activeMultiPerson = MultiPersonVitalsCoordinator(
        maxPeople = maxPeople.coerceIn(1, 4),
        targetDurationSec = targetDurationSec,
        torsoWidth = torsoWidth,
        torsoHeight = torsoHeight
    )
    activeMultiPerson.setMode(MeasurementMode.fromId(modeId))
}

@JsExport
fun resetMultiPersonSession() {
    activeMultiPerson.reset()
}

@JsExport
fun matchOrCreatePersonTrack(
    timestampMs: Double,
    fx: Double,
    fy: Double,
    fw: Double,
    fh: Double,
    tx: Double,
    ty: Double,
    tw: Double,
    th: Double,
    excludeCsv: String
): Int {
    val excludes = HashSet<Int>()
    if (excludeCsv.isNotBlank()) {
        for (part in excludeCsv.split(',')) {
            part.trim().toIntOrNull()?.let { excludes.add(it) }
        }
    }
    return activeMultiPerson.matchOrCreateTrack(
        timestampMs = timestampMs,
        faceBox = TrackedBox(fx.toFloat(), fy.toFloat(), fw.toFloat(), fh.toFloat()),
        torsoBox = TrackedBox(tx.toFloat(), ty.toFloat(), tw.toFloat(), th.toFloat()),
        excludeTrackIds = excludes
    )
}

@JsExport
fun pushMultiPersonFrameLatin1(
    trackId: Int,
    timestampMs: Double,
    fx: Double,
    fy: Double,
    fw: Double,
    fh: Double,
    tx: Double,
    ty: Double,
    tw: Double,
    th: Double,
    hasFaceRgb: Boolean,
    r: Double,
    g: Double,
    b: Double,
    torsoLumaLatin1: String,
    motionGated: Boolean
) {
    val len = torsoLumaLatin1.length
    val floats = if (len > 0) {
        FloatArray(len).also { arr ->
            val inv255 = 1.0f / 255.0f
            for (i in 0 until len) {
                arr[i] = (torsoLumaLatin1[i].code and 0xFF) * inv255
            }
        }
    } else null
    activeMultiPerson.pushPersonFrame(
        trackId = trackId,
        timestampMs = timestampMs,
        faceBox = TrackedBox(fx.toFloat(), fy.toFloat(), fw.toFloat(), fh.toFloat()),
        torsoBox = TrackedBox(tx.toFloat(), ty.toFloat(), tw.toFloat(), th.toFloat()),
        faceRgb = if (hasFaceRgb) doubleArrayOf(r, g, b) else null,
        torsoLuma = floats,
        motionGated = motionGated
    )
}

@JsExport
fun assignMultiPersonProfile(
    trackId: Int,
    profileId: String,
    profileName: String,
    matchConfidence: Double
) {
    activeMultiPerson.assignProfile(trackId, profileId, profileName, matchConfidence)
}

@JsExport
fun pruneMultiPersonTracks(timestampMs: Double) {
    activeMultiPerson.pruneStale(timestampMs)
}

@JsExport
fun getMultiPersonSnapshotJson(forceRecompute: Boolean): String {
    return activeMultiPerson.snapshotJson(forceRecompute)
}
