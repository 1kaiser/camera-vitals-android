@file:OptIn(ExperimentalJsExport::class)

package com.example.cameravitals.core

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

private var activeWebSession = VitalsSessionCoordinator()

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
    val len = lumaCodeUnits.length
    val floats = FloatArray(len)
    val inv255 = 1.0f / 255.0f
    for (i in 0 until len) {
        floats[i] = (lumaCodeUnits[i].code and 0xFF) * inv255
    }
    activeWebSession.pushTorsoLumaFloats(timestampMs, floats)
}

@JsExport
fun pushThermalTempSample(
    timestampMs: Double,
    roiMeanTempC: Double,
    refMeanTempC: Double,
    minTempC: Double,
    maxTempC: Double
) {
    activeWebSession.pushThermalSample(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC)
}

@JsExport
fun getVitalsSnapshotJson(forceRecompute: Boolean): String {
    return activeWebSession.snapshotJson(forceRecompute)
}
