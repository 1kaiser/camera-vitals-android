package com.example.cameravitals.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Unified measurement coordinator shared by Android (:app) and the Browser PWA (wasmJs / js).
 * Supports simultaneous RGB (Finger PPG / Facial rPPG / Chest Eulerian RR) and Thermal RR.
 */
class VitalsSessionCoordinator(
    mode: MeasurementMode = MeasurementMode.DUAL_WEBCAM_RPPG_RR,
    var targetDurationSec: Double = VitalsConstants.DEFAULT_MEASUREMENT_SEC,
    torsoWidth: Int = VitalsConstants.DEFAULT_TORSO_WIDTH,
    torsoHeight: Int = VitalsConstants.DEFAULT_TORSO_HEIGHT
) {
    var mode: MeasurementMode = mode
        private set

    val ppgEngine = PpgHeartRateEngine()
    val rppgEngine = RppgHeartRateEngine()
    val rrEngine = EulerianRespRateEngine(width = torsoWidth, height = torsoHeight)
    val thermalRrEngine = ThermalRespRateEngine()

    private var cachedHr: HeartRateEstimate? = null
    private var cachedRr: RespRateEstimate? = null
    private var cachedThermalRr: ThermalRespRateEstimate? = null
    private var frameIndex = 0
    private var thermalFrameIndex = 0
    private var lastHrEstimateTsMs = Double.NEGATIVE_INFINITY
    private var lastRrEstimateTsMs = Double.NEGATIVE_INFINITY

    fun setMode(newMode: MeasurementMode) {
        if (mode != newMode) {
            mode = newMode
            reset()
        }
    }

    fun reset() {
        ppgEngine.reset()
        rppgEngine.reset()
        rrEngine.reset()
        thermalRrEngine.reset()
        cachedHr = null
        cachedRr = null
        cachedThermalRr = null
        frameIndex = 0
        thermalFrameIndex = 0
        lastHrEstimateTsMs = Double.NEGATIVE_INFINITY
        lastRrEstimateTsMs = Double.NEGATIVE_INFINITY
    }

    private fun shouldRecomputeHr(timestampMs: Double): Boolean {
        return cachedHr == null || timestampMs - lastHrEstimateTsMs >= 250.0 || timestampMs < lastHrEstimateTsMs
    }

    private fun shouldRecomputeRr(timestampMs: Double): Boolean {
        return cachedRr == null || timestampMs - lastRrEstimateTsMs >= 250.0 || timestampMs < lastRrEstimateTsMs
    }

    fun pushFingerPpgRois(
        timestampMs: Double,
        fullRgb: DoubleArray,
        leftRgb: DoubleArray,
        rightRgb: DoubleArray,
        topRgb: DoubleArray,
        bottomRgb: DoubleArray
    ) {
        ppgEngine.addMultiRoiSample(timestampMs, fullRgb, leftRgb, rightRgb, topRgb, bottomRgb)
        frameIndex++
        if (shouldRecomputeHr(timestampMs)) {
            cachedHr = ppgEngine.estimate(targetDurationSec)
            lastHrEstimateTsMs = timestampMs
        }
    }

    fun pushFaceRgb(timestampMs: Double, r: Double, g: Double, b: Double) {
        rppgEngine.addFaceRgbSample(timestampMs, r, g, b)
        if (shouldRecomputeHr(timestampMs)) {
            cachedHr = rppgEngine.estimate(targetDurationSec)
            lastHrEstimateTsMs = timestampMs
        }
    }

    fun pushTorsoLumaFloats(
        timestampMs: Double,
        luma: FloatArray,
        boxDyPatchPx: Double = 0.0,
        motionGated: Boolean = false
    ) {
        rrEngine.addLumaFrame(timestampMs, luma, boxDyPatchPx = boxDyPatchPx, motionGated = motionGated)
        frameIndex++
        if (shouldRecomputeRr(timestampMs)) {
            cachedRr = rrEngine.estimate(targetDurationSec)
            lastRrEstimateTsMs = timestampMs
        }
    }

    fun pushTorsoLumaBytes(timestampMs: Double, lumaBytes: ByteArray) {
        rrEngine.addUnsignedByteLumaFrame(timestampMs, lumaBytes)
        frameIndex++
        if (shouldRecomputeRr(timestampMs)) {
            cachedRr = rrEngine.estimate(targetDurationSec)
            lastRrEstimateTsMs = timestampMs
        }
    }

    fun pushThermalSample(
        timestampMs: Double,
        roiMeanTempC: Double,
        refMeanTempC: Double = Double.NaN,
        minTempC: Double = roiMeanTempC,
        maxTempC: Double = roiMeanTempC,
        motionGated: Boolean = false
    ) {
        thermalRrEngine.addThermalSample(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC, motionGated = motionGated)
        thermalFrameIndex++
        if (thermalFrameIndex % 5 == 0 || thermalRrEngine.elapsedSeconds() < 1.0) {
            cachedThermalRr = thermalRrEngine.estimate(targetDurationSec)
        }
    }

    fun snapshot(forceRecompute: Boolean = false): DualVitalsSnapshot {
        val hr = when (mode) {
            MeasurementMode.FINGER_PPG, MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR ->
                if (forceRecompute || cachedHr == null) ppgEngine.estimate(targetDurationSec).also { cachedHr = it } else cachedHr
            MeasurementMode.DUAL_WEBCAM_RPPG_RR ->
                if (forceRecompute || cachedHr == null) rppgEngine.estimate(targetDurationSec).also { cachedHr = it } else cachedHr
            MeasurementMode.RESPIRATORY_ONLY, MeasurementMode.THERMAL_ONLY -> null
        }

        val rr = when (mode) {
            MeasurementMode.FINGER_PPG, MeasurementMode.THERMAL_ONLY -> null
            MeasurementMode.DUAL_WEBCAM_RPPG_RR, MeasurementMode.RESPIRATORY_ONLY, MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR ->
                if (forceRecompute || cachedRr == null) rrEngine.estimate(targetDurationSec).also { cachedRr = it } else cachedRr
        }

        val thermalRr = if (mode == MeasurementMode.THERMAL_ONLY || thermalRrEngine.hasSamples()) {
            if (forceRecompute || cachedThermalRr == null) {
                thermalRrEngine.estimate(targetDurationSec).also { cachedThermalRr = it }
            } else {
                cachedThermalRr
            }
        } else {
            null
        }

        val agreementDelta = if (
            rr != null && thermalRr != null &&
            rr.breathsPerMin > 0.0 && thermalRr.breathsPerMin > 0.0
        ) {
            abs(rr.breathsPerMin - thermalRr.breathsPerMin)
        } else {
            null
        }

        val elapsed = when (mode) {
            MeasurementMode.FINGER_PPG -> max(ppgEngine.elapsedSeconds(), thermalRrEngine.elapsedSeconds())
            MeasurementMode.DUAL_WEBCAM_RPPG_RR ->
                max(max(rppgEngine.elapsedSeconds(), rrEngine.elapsedSeconds()), thermalRrEngine.elapsedSeconds())
            MeasurementMode.RESPIRATORY_ONLY ->
                max(rrEngine.elapsedSeconds(), thermalRrEngine.elapsedSeconds())
            MeasurementMode.CONCURRENT_BACK_PPG_FRONT_RR ->
                max(max(ppgEngine.elapsedSeconds(), rrEngine.elapsedSeconds()), thermalRrEngine.elapsedSeconds())
            MeasurementMode.THERMAL_ONLY -> thermalRrEngine.elapsedSeconds()
        }

        val dur = max(1.0, targetDurationSec)
        val progress = (elapsed / dur).coerceIn(0.0, 1.0)
        return DualVitalsSnapshot(
            mode = mode,
            elapsedSec = elapsed,
            targetDurationSec = targetDurationSec,
            progress = progress,
            heartRate = hr,
            respRate = rr,
            thermalRespRate = thermalRr,
            rrAgreementDeltaBrMin = agreementDelta
        )
    }

    fun snapshotJson(forceRecompute: Boolean = false): String {
        val snap = snapshot(forceRecompute)
        val sb = StringBuilder(4096)
        sb.append('{')
        sb.append("\"mode\":\"").append(snap.mode.id).append("\",")
        sb.append("\"elapsedSec\":").append(fmt2(snap.elapsedSec)).append(',')
        sb.append("\"targetDurationSec\":").append(fmt2(snap.targetDurationSec)).append(',')
        sb.append("\"progress\":").append(fmt3(snap.progress)).append(',')
        sb.append("\"heartRate\":")
        appendHrJson(sb, snap.heartRate)
        sb.append(",\"respRate\":")
        appendRrJson(sb, snap.respRate)
        sb.append(",\"thermalRespRate\":")
        appendThermalRrJson(sb, snap.thermalRespRate)
        sb.append(",\"rrAgreementDeltaBrMin\":")
        val delta = snap.rrAgreementDeltaBrMin
        if (delta == null) sb.append("null") else sb.append(fmt2(delta))
        sb.append('}')
        return sb.toString()
    }

    private fun appendHrJson(sb: StringBuilder, hr: HeartRateEstimate?) {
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
        sb.append("\"contactOk\":").append(hr.contactOk).append(',')
        sb.append("\"selectedRoiIndex\":").append(hr.selectedRoiIndex).append(',')
        sb.append("\"status\":\"").append(hr.status.name).append("\",")
        sb.append("\"spectrumHz\":"); appendFloatArray(sb, hr.spectrumHz); sb.append(',')
        sb.append("\"spectrumPower\":"); appendFloatArray(sb, hr.spectrumPower); sb.append(',')
        sb.append("\"waveform\":"); appendFloatArray(sb, hr.waveform)
        sb.append('}')
    }

    private fun appendRrJson(sb: StringBuilder, rr: RespRateEstimate?) {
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
        sb.append("\"rigidMotionFlag\":").append(rr.rigidMotionFlag).append(',')
        sb.append("\"usedZeroCrossingFallback\":").append(rr.usedZeroCrossingFallback).append(',')
        sb.append("\"breathCount\":").append(rr.breathCount).append(',')
        sb.append("\"breathPhase\":\"").append(rr.breathPhase.name).append("\",")
        sb.append("\"lastBreathIntervalSec\":").append(fmt2(rr.lastBreathIntervalSec)).append(',')
        sb.append("\"status\":\"").append(rr.status.name).append("\",")
        sb.append("\"spectrumHz\":"); appendFloatArray(sb, rr.spectrumHz); sb.append(',')
        sb.append("\"spectrumPower\":"); appendFloatArray(sb, rr.spectrumPower); sb.append(',')
        sb.append("\"waveform\":"); appendFloatArray(sb, rr.regionWaveforms.firstOrNull() ?: FloatArray(0))
        sb.append('}')
    }

    private fun appendThermalRrJson(sb: StringBuilder, trr: ThermalRespRateEstimate?) {
        if (trr == null) {
            sb.append("null")
            return
        }
        sb.append('{')
        sb.append("\"breathsPerMin\":").append(fmt2(trr.breathsPerMin)).append(',')
        sb.append("\"snrDb\":").append(fmt2(trr.snrDb)).append(',')
        sb.append("\"confidenceSqi\":").append(fmt3(trr.confidenceSqi)).append(',')
        sb.append("\"qualityLevel\":\"").append(trr.qualityLevel.name).append("\",")
        sb.append("\"effectiveFps\":").append(fmt2(trr.effectiveFps)).append(',')
        sb.append("\"roiMeanTempC\":").append(fmt2(trr.roiMeanTempC)).append(',')
        sb.append("\"roiSwingTempC\":").append(fmt3(trr.roiSwingTempC)).append(',')
        sb.append("\"minTempC\":").append(fmt2(trr.minTempC)).append(',')
        sb.append("\"maxTempC\":").append(fmt2(trr.maxTempC)).append(',')
        sb.append("\"nucStepClamped\":").append(trr.nucStepClamped).append(',')
        sb.append("\"usedZeroCrossingFallback\":").append(trr.usedZeroCrossingFallback).append(',')
        sb.append("\"breathCount\":").append(trr.breathCount).append(',')
        sb.append("\"breathPhase\":\"").append(trr.breathPhase.name).append("\",")
        sb.append("\"lastBreathIntervalSec\":").append(fmt2(trr.lastBreathIntervalSec)).append(',')
        sb.append("\"status\":\"").append(trr.status.name).append("\",")
        sb.append("\"spectrumHz\":"); appendFloatArray(sb, trr.spectrumHz); sb.append(',')
        sb.append("\"spectrumPower\":"); appendFloatArray(sb, trr.spectrumPower); sb.append(',')
        sb.append("\"waveform\":"); appendFloatArray(sb, trr.waveform)
        sb.append('}')
    }

    private fun appendFloatArray(sb: StringBuilder, arr: FloatArray) {
        sb.append('[')
        for (i in arr.indices) {
            if (i > 0) sb.append(',')
            val v = arr[i]
            if (v.isFinite()) sb.append(fmt3(v.toDouble())) else sb.append("0")
        }
        sb.append(']')
    }

    private fun fmt2(v: Double): String {
        if (!v.isFinite()) return "0"
        val scaled = (v * 100.0).roundToLong()
        val sign = if (scaled < 0) "-" else ""
        val absVal = if (scaled < 0) -scaled else scaled
        val whole = absVal / 100
        val frac = absVal % 100
        val fracStr = if (frac < 10) "0$frac" else "$frac"
        return "$sign$whole.$fracStr"
    }

    private fun fmt3(v: Double): String {
        if (!v.isFinite()) return "0"
        val scaled = (v * 1000.0).roundToLong()
        val sign = if (scaled < 0) "-" else ""
        val absVal = if (scaled < 0) -scaled else scaled
        val whole = absVal / 1000
        val frac = absVal % 1000
        val fracStr = when {
            frac < 10 -> "00$frac"
            frac < 100 -> "0$frac"
            else -> "$frac"
        }
        return "$sign$whole.$fracStr"
    }
}
