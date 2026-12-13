package com.example.cameravitals.core

/**
 * Shared constants, enums, and output models for camera-based heart rate (HR)
 * and respiratory rate (RR) estimation grounded in:
 * - Bae et al. (2022), Communications Medicine 2:40 (doi:10.1038/s43856-022-00102-x)
 * - Wang et al. (2017) POS facial rPPG & De Haan and Jeanne (2013) CHROM facial rPPG
 * - Radiometric/UVC thermal nostril airflow respiration tracking (6-60 breaths/min)
 */
object VitalsConstants {
    const val TARGET_SAMPLE_RATE_HZ: Double = 30.0
    const val DEFAULT_MEASUREMENT_SEC: Double = 30.0
    const val MIN_HR_ESTIMATE_SEC: Double = 6.0
    const val MIN_RR_ESTIMATE_SEC: Double = 8.0

    // Bae et al. (2022): HR bandpass 30-360 BPM (0.5-6.0 Hz), RR bandpass 6-60 breaths/min (0.1-1.0 Hz)
    const val HR_FILTER_MIN_HZ: Double = 0.5
    const val HR_FILTER_MAX_HZ: Double = 6.0
    const val HR_SEARCH_MIN_HZ: Double = 40.0 / 60.0
    const val HR_SEARCH_MAX_HZ: Double = 210.0 / 60.0

    const val RR_FILTER_MIN_HZ: Double = 6.0 / 60.0
    const val RR_FILTER_MAX_HZ: Double = 60.0 / 60.0

    const val MOTION_CLAMP_MULTIPLIER: Double = 3.0
    const val RR_ZERO_CROSSING_FALLBACK_SNR_DB: Double = -4.0

    const val DEFAULT_TORSO_WIDTH: Int = 80
    const val DEFAULT_TORSO_HEIGHT: Int = 96
    const val MAX_WAVEFORM_PREVIEW_SAMPLES: Int = 240
    const val MAX_SPECTRUM_BINS: Int = 96
}

enum class MeasurementMode(val id: String) {
    FINGER_PPG("finger_ppg"),
    DUAL_WEBCAM_RPPG_RR("dual_rppg"),
    RESPIRATORY_ONLY("resp_only"),
    THERMAL_ONLY("thermal_only"),
    CONCURRENT_BACK_PPG_FRONT_RR("dual_cam_ppg_rr");

    companion object {
        fun fromId(id: String): MeasurementMode =
            entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) } ?: DUAL_WEBCAM_RPPG_RR
    }
}

enum class SignalQualityLevel {
    POOR,
    FAIR,
    GOOD
}

enum class VitalStatus {
    WAITING_CONTACT,
    STABILIZING,
    MEASURING,
    COMPLETE,
    LOW_QUALITY
}

enum class BreathPhase {
    IDLE,
    INHALE,
    EXHALE
}

data class TrackedBox(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

data class HeartRateEstimate(
    val bpm: Double,
    val snrDb: Double,
    val confidenceSqi: Double,
    val qualityLevel: SignalQualityLevel,
    val effectiveFps: Double,
    val contactOk: Boolean,
    val selectedRoiIndex: Int,
    val status: VitalStatus,
    val spectrumHz: FloatArray,
    val spectrumPower: FloatArray,
    val waveform: FloatArray
)

data class RespRateEstimate(
    val breathsPerMin: Double,
    val snrDb: Double,
    val confidenceSqi: Double,
    val qualityLevel: SignalQualityLevel,
    val effectiveFps: Double,
    val rigidMotionFlag: Boolean,
    val usedZeroCrossingFallback: Boolean,
    val status: VitalStatus,
    val spectrumHz: FloatArray,
    val spectrumPower: FloatArray,
    val regionWaveforms: Array<FloatArray>,
    val breathCount: Int = 0,
    val breathPhase: BreathPhase = BreathPhase.IDLE,
    val lastBreathIntervalSec: Double = 0.0
)

data class ThermalRespRateEstimate(
    val breathsPerMin: Double,
    val snrDb: Double,
    val confidenceSqi: Double,
    val qualityLevel: SignalQualityLevel,
    val effectiveFps: Double,
    val roiMeanTempC: Double,
    val roiSwingTempC: Double,
    val minTempC: Double,
    val maxTempC: Double,
    val nucStepClamped: Boolean,
    val usedZeroCrossingFallback: Boolean,
    val status: VitalStatus,
    val spectrumHz: FloatArray,
    val spectrumPower: FloatArray,
    val waveform: FloatArray,
    val breathCount: Int = 0,
    val breathPhase: BreathPhase = BreathPhase.IDLE,
    val lastBreathIntervalSec: Double = 0.0
)

data class DualVitalsSnapshot(
    val mode: MeasurementMode,
    val elapsedSec: Double,
    val targetDurationSec: Double,
    val progress: Double,
    val heartRate: HeartRateEstimate?,
    val respRate: RespRateEstimate?,
    val thermalRespRate: ThermalRespRateEstimate? = null,
    val rrAgreementDeltaBrMin: Double? = null
)

internal fun qualityFromSqi(sqi: Double): SignalQualityLevel = when {
    sqi >= 0.65 -> SignalQualityLevel.GOOD
    sqi >= 0.35 -> SignalQualityLevel.FAIR
    else -> SignalQualityLevel.POOR
}
