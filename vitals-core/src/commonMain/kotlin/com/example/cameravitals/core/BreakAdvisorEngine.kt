package com.example.cameravitals.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.math.sqrt

enum class BreakCoachStatus {
    CALIBRATING,
    MONITORING,
    SUGGESTED,
    PACING,
    SNOOZED,
    AWAY,
    COOLDOWN
}

enum class BreakTriggerReason {
    NONE,
    SCREEN_APNEA,
    ELEVATED_RR_DRIFT,
    COMBINED_STRAIN
}

data class BreakPacerState(
    val active: Boolean = false,
    val elapsedSec: Double = 0.0,
    val totalSec: Double = 60.0,
    val targetPhase: BreathPhase = BreathPhase.IDLE,
    val phaseProgress: Double = 0.0,
    val cycleSec: Double = 10.0,
    val phaseMatched: Boolean = false,
    val syncRatio: Double = 0.0,
    val promptText: String = "Ready for 60s guided slow breathing"
)

data class BreakAdvisorSnapshot(
    val status: BreakCoachStatus,
    val reason: BreakTriggerReason,
    val headline: String,
    val detail: String,
    val recommendedActionSec: Int,
    val baselineReady: Boolean,
    val baselineRrBrMin: Double,
    val baselineHrBpm: Double,
    val baselineSampleSec: Double,
    val rollingRrBrMin: Double,
    val rrDriftPct: Double,
    val breathIntervalCv: Double,
    val lastBreathPauseSec: Double,
    val strainScore: Double,
    val subjectPresent: Boolean,
    val awaySec: Double,
    val seatedActiveSec: Double,
    val snoozeRemainingSec: Double,
    val cooldownRemainingSec: Double,
    val notificationSeq: Int,
    val pacer: BreakPacerState
)

/**
 * Strict-physiological continuous respiration & cardiorespiratory break advisor.
 *
 * Trigger policy (zero fixed-time desk caps):
 * 1. Screen apnea / breath-holding / irregular shallow breathing (long pause >= 10s
 *    or elevated inter-breath coefficient of variation + optional thermal swing attenuation).
 * 2. Sustained elevated respiratory rate drift (>= max(20%, +3.0 br/min) above each
 *    person's adaptive resting baseline for >= 60s, accelerated slightly when HR is elevated).
 *
 * Auto-resets accumulated strain and clears active suggestions when the user leaves the desk
 * for >= 60s, and supports a 60s guided breathing pacer synced live to [BreathPhase].
 */
class BreakAdvisorEngine {
    companion object {
        const val CALIBRATION_TARGET_SEC: Double = 90.0
        const val AWAY_STATUS_THRESHOLD_SEC: Double = 5.0
        const val AWAY_AUTO_RESET_SEC: Double = 60.0
        const val RR_ROLLING_TAU_SEC: Double = 25.0
        const val ELEVATED_DRIFT_REQUIRED_SEC: Double = 60.0
        const val APNEA_PAUSE_THRESHOLD_SEC: Double = 10.0
        const val PACER_CYCLE_SEC: Double = 10.0
        const val PACER_INHALE_SEC: Double = 4.0
        private const val INTERVAL_BUFFER_SIZE: Int = 12
    }

    private var prevTimestampMs: Double = Double.NaN
    private var baselineReady: Boolean = false
    private var baselineRrBrMin: Double = 0.0
    private var baselineRrWeightedSum: Double = 0.0
    private var baselineRrTimeWeight: Double = 0.0
    private var baselineSampleSec: Double = 0.0

    private var baselineHrBpm: Double = 0.0
    private var baselineHrWeightedSum: Double = 0.0
    private var baselineHrTimeWeight: Double = 0.0

    private var baselineThermalSwingC: Double = 0.0
    private var baselineThermalWeightedSum: Double = 0.0
    private var baselineThermalTimeWeight: Double = 0.0

    private var rollingRrBrMin: Double = 0.0
    private var rrDriftSustainedSec: Double = 0.0
    private var elevatedRrTriggered: Boolean = false

    private var prevBreathCount: Int = -1
    private var observedBreaths: Int = 0
    private var timeSinceLastBreathSec: Double = 0.0
    private var lastObservedIntervalSec: Double = 0.0
    private val recentIntervals = ArrayList<Double>(INTERVAL_BUFFER_SIZE)
    private var breathIntervalCv: Double = 0.0
    private var apneaStreakSec: Double = 0.0
    private var apneaTriggered: Boolean = false

    private var lastSubjectPresent: Boolean = true
    private var awaySec: Double = 0.0
    private var seatedActiveSec: Double = 0.0
    private var naturalBreakResetDone: Boolean = false
    private var naturalResetBannerActive: Boolean = false

    private var snoozeRemainingSec: Double = 0.0
    private var cooldownRemainingSec: Double = 0.0

    private var pacerActive: Boolean = false
    private var pacerElapsedSec: Double = 0.0
    private var pacerTotalSec: Double = 60.0
    private var pacerSyncTimeSec: Double = 0.0
    private var pacerBreathTimeSec: Double = 0.0
    private var lastPacerPhaseMatched: Boolean = false

    private var prevStatus: BreakCoachStatus = BreakCoachStatus.CALIBRATING
    private var notificationSeq: Int = 0
    private var lastSnapshot: BreakAdvisorSnapshot = buildSnapshot()

    fun reset(seedBaselineRr: Double = 0.0, seedBaselineHr: Double = 0.0) {
        prevTimestampMs = Double.NaN
        recentIntervals.clear()
        prevBreathCount = -1
        observedBreaths = 0
        timeSinceLastBreathSec = 0.0
        lastObservedIntervalSec = 0.0
        breathIntervalCv = 0.0
        apneaStreakSec = 0.0
        apneaTriggered = false

        rollingRrBrMin = 0.0
        rrDriftSustainedSec = 0.0
        elevatedRrTriggered = false

        lastSubjectPresent = true
        awaySec = 0.0
        seatedActiveSec = 0.0
        naturalBreakResetDone = false
        naturalResetBannerActive = false

        snoozeRemainingSec = 0.0
        cooldownRemainingSec = 0.0

        pacerActive = false
        pacerElapsedSec = 0.0
        pacerTotalSec = 60.0
        pacerSyncTimeSec = 0.0
        pacerBreathTimeSec = 0.0
        lastPacerPhaseMatched = false

        baselineThermalSwingC = 0.0
        baselineThermalWeightedSum = 0.0
        baselineThermalTimeWeight = 0.0

        if (seedBaselineRr.isFinite() && seedBaselineRr in 6.0..30.0) {
            baselineRrBrMin = seedBaselineRr
            baselineRrTimeWeight = CALIBRATION_TARGET_SEC
            baselineRrWeightedSum = seedBaselineRr * CALIBRATION_TARGET_SEC
            baselineSampleSec = CALIBRATION_TARGET_SEC
            baselineReady = true
            rollingRrBrMin = seedBaselineRr
        } else {
            baselineRrBrMin = 0.0
            baselineRrTimeWeight = 0.0
            baselineRrWeightedSum = 0.0
            baselineSampleSec = 0.0
            baselineReady = false
        }

        if (seedBaselineHr.isFinite() && seedBaselineHr in 40.0..140.0) {
            baselineHrBpm = seedBaselineHr
            baselineHrTimeWeight = CALIBRATION_TARGET_SEC
            baselineHrWeightedSum = seedBaselineHr * CALIBRATION_TARGET_SEC
        } else {
            baselineHrBpm = 0.0
            baselineHrTimeWeight = 0.0
            baselineHrWeightedSum = 0.0
        }

        notificationSeq = 0
        prevStatus = if (baselineReady) BreakCoachStatus.MONITORING else BreakCoachStatus.CALIBRATING
        lastSnapshot = buildSnapshot()
    }

    fun update(
        timestampMs: Double,
        subjectPresent: Boolean,
        rrBrMin: Double,
        rrSqi: Double,
        breathCount: Int,
        breathPhase: BreathPhase,
        lastBreathIntervalSec: Double,
        motionGated: Boolean,
        hrBpm: Double = 0.0,
        hrSqi: Double = 0.0,
        thermalSwingC: Double = Double.NaN
    ): BreakAdvisorSnapshot {
        val dtSec = if (prevTimestampMs.isFinite() && timestampMs > prevTimestampMs) {
            ((timestampMs - prevTimestampMs) / 1000.0).coerceIn(0.0, 5.0)
        } else {
            0.0
        }
        prevTimestampMs = timestampMs

        if (snoozeRemainingSec > 0.0) snoozeRemainingSec = max(0.0, snoozeRemainingSec - dtSec)
        if (cooldownRemainingSec > 0.0) cooldownRemainingSec = max(0.0, cooldownRemainingSec - dtSec)

        // 1. Presence & >= 60s Away-from-Desk auto-reset
        lastSubjectPresent = subjectPresent
        if (!subjectPresent) {
            awaySec += dtSec
            if (awaySec >= AWAY_AUTO_RESET_SEC && !naturalBreakResetDone) {
                naturalBreakResetDone = true
                naturalResetBannerActive = true
                seatedActiveSec = 0.0
                rrDriftSustainedSec = 0.0
                elevatedRrTriggered = false
                apneaStreakSec = 0.0
                apneaTriggered = false
                timeSinceLastBreathSec = 0.0
                lastObservedIntervalSec = 0.0
                recentIntervals.clear()
                breathIntervalCv = 0.0
                snoozeRemainingSec = 0.0
                cooldownRemainingSec = 0.0
                if (pacerActive) {
                    pacerActive = false
                    pacerElapsedSec = 0.0
                    pacerSyncTimeSec = 0.0
                    pacerBreathTimeSec = 0.0
                }
            }
        } else {
            if (naturalBreakResetDone || awaySec >= AWAY_AUTO_RESET_SEC) {
                cooldownRemainingSec = max(cooldownRemainingSec, 60.0)
            }
            awaySec = 0.0
            naturalBreakResetDone = false
            seatedActiveSec += dtSec
            if (naturalResetBannerActive && seatedActiveSec >= 15.0) {
                naturalResetBannerActive = false
            }
        }

        // 2. Baseline calibration & clean-signal rolling RR
        val validRr = subjectPresent && !motionGated && rrSqi >= 0.35 && rrBrMin.isFinite() && rrBrMin in 6.0..45.0
        val calRrOk = validRr && rrBrMin <= 35.0
        if (!baselineReady && calRrOk) {
            if (dtSec > 0.0) {
                baselineSampleSec += dtSec
                baselineRrTimeWeight += dtSec
                baselineRrWeightedSum += rrBrMin * dtSec
                baselineRrBrMin = baselineRrWeightedSum / baselineRrTimeWeight
            } else if (baselineRrBrMin <= 0.0) {
                baselineRrBrMin = rrBrMin
            }
            if (baselineSampleSec >= CALIBRATION_TARGET_SEC) {
                baselineReady = true
            }
        }

        if (validRr) {
            if (rollingRrBrMin <= 0.0) {
                rollingRrBrMin = rrBrMin
            } else if (dtSec > 0.0) {
                val alphaRoll = (dtSec / RR_ROLLING_TAU_SEC).coerceIn(0.0, 0.5)
                rollingRrBrMin += alphaRoll * (rrBrMin - rollingRrBrMin)
            }
        }

        // 3. Elevated RR drift trigger (>= max(20%, +3.0 br/min) sustained >= 60s)
        val elevatedThresh = max(baselineRrBrMin * 1.20, baselineRrBrMin + 3.0)
        val isRrElevatedNow = baselineReady && validRr && rollingRrBrMin >= elevatedThresh
        if (subjectPresent && !motionGated && rrSqi >= 0.35) {
            if (isRrElevatedNow) {
                naturalResetBannerActive = false
                val hrElevated = baselineHrBpm > 40.0 && hrSqi >= 0.35 && hrBpm.isFinite() && hrBpm >= baselineHrBpm + 8.0
                val hrBoost = if (hrElevated) 1.35 else 1.0
                rrDriftSustainedSec += dtSec * hrBoost
                if (rrDriftSustainedSec >= ELEVATED_DRIFT_REQUIRED_SEC) {
                    elevatedRrTriggered = true
                }
            } else if (validRr) {
                rrDriftSustainedSec = max(0.0, rrDriftSustainedSec - 0.5 * dtSec)
                if (rrDriftSustainedSec <= 20.0) {
                    elevatedRrTriggered = false
                }
            }
        }

        // 4. Screen apnea / breath-holding / irregular shallow breathing
        if (prevBreathCount < 0) {
            prevBreathCount = breathCount
        } else if (breathCount > prevBreathCount) {
            val deltaB = breathCount - prevBreathCount
            prevBreathCount = breathCount
            if (subjectPresent && !motionGated) {
                timeSinceLastBreathSec = 0.0
                observedBreaths += deltaB
                if (lastBreathIntervalSec.isFinite() && lastBreathIntervalSec in 0.95..18.0) {
                    lastObservedIntervalSec = lastBreathIntervalSec
                    if (recentIntervals.size >= INTERVAL_BUFFER_SIZE) {
                        recentIntervals.removeAt(0)
                    }
                    recentIntervals.add(lastBreathIntervalSec)
                }
            }
        } else if (breathCount < prevBreathCount) {
            prevBreathCount = breathCount
            timeSinceLastBreathSec = 0.0
        }

        if (subjectPresent && !motionGated && rrSqi >= 0.30) {
            if (observedBreaths >= 2) {
                timeSinceLastBreathSec += dtSec
            }
        }

        breathIntervalCv = computeCv(recentIntervals)

        val longPauseNow = baselineReady && subjectPresent && !motionGated && rrSqi >= 0.30 && (
            (observedBreaths >= 2 && timeSinceLastBreathSec >= APNEA_PAUSE_THRESHOLD_SEC) ||
                (lastBreathIntervalSec.isFinite() && lastBreathIntervalSec >= APNEA_PAUSE_THRESHOLD_SEC && timeSinceLastBreathSec >= 1.5)
            )
        val shallowThermal = thermalSwingC.isFinite() && baselineThermalSwingC > 0.1 && thermalSwingC < 0.55 * baselineThermalSwingC
        val irregularShallowNow = baselineReady && subjectPresent && !motionGated && rrSqi >= 0.30 &&
            recentIntervals.size >= 6 &&
            (breathIntervalCv >= 0.45 || (breathIntervalCv >= 0.38 && shallowThermal))

        if (subjectPresent && !motionGated && rrSqi >= 0.30) {
            if (longPauseNow) {
                naturalResetBannerActive = false
                apneaStreakSec += dtSec
                if (apneaStreakSec >= 1.5) apneaTriggered = true
            } else if (irregularShallowNow) {
                naturalResetBannerActive = false
                apneaStreakSec += dtSec * 0.25
                if (apneaStreakSec >= 7.5) apneaTriggered = true
            } else {
                apneaStreakSec = max(0.0, apneaStreakSec - dtSec)
                if (apneaStreakSec <= 0.2) apneaTriggered = false
            }
        }

        // Slow adaptation for calm baseline RR / HR / Thermal swing
        if (baselineReady && !isRrElevatedNow && !longPauseNow && !irregularShallowNow && !apneaTriggered) {
            if (rrSqi >= 0.45 && !motionGated && rrBrMin.isFinite() && rrBrMin in 6.0..35.0 && dtSec > 0.0) {
                val aBase = (dtSec / 1800.0).coerceIn(0.0, 0.05)
                baselineRrBrMin += aBase * (rrBrMin - baselineRrBrMin)
            }
        }
        if (subjectPresent && !motionGated && hrSqi >= 0.40 && hrBpm.isFinite() && hrBpm in 40.0..150.0) {
            if (baselineHrBpm <= 0.0) {
                baselineHrBpm = hrBpm
            } else if (dtSec > 0.0) {
                if (baselineHrTimeWeight < CALIBRATION_TARGET_SEC) {
                    baselineHrTimeWeight += dtSec
                    baselineHrWeightedSum += hrBpm * dtSec
                    baselineHrBpm = baselineHrWeightedSum / baselineHrTimeWeight
                } else if (!isRrElevatedNow && !apneaTriggered) {
                    val aHr = (dtSec / 1800.0).coerceIn(0.0, 0.05)
                    baselineHrBpm += aHr * (hrBpm - baselineHrBpm)
                }
            }
        }
        if (subjectPresent && !motionGated && thermalSwingC.isFinite() && thermalSwingC > 0.05 && !apneaTriggered) {
            if (baselineThermalSwingC <= 0.0) {
                baselineThermalSwingC = thermalSwingC
            } else if (dtSec > 0.0) {
                if (baselineThermalTimeWeight < CALIBRATION_TARGET_SEC) {
                    baselineThermalTimeWeight += dtSec
                    baselineThermalWeightedSum += thermalSwingC * dtSec
                    baselineThermalSwingC = baselineThermalWeightedSum / baselineThermalTimeWeight
                } else {
                    val aTh = (dtSec / 1800.0).coerceIn(0.0, 0.05)
                    baselineThermalSwingC += aTh * (thermalSwingC - baselineThermalSwingC)
                }
            }
        }

        // 5. Guided Breathing Pacer progression & live BreathPhase biofeedback sync
        if (pacerActive) {
            pacerElapsedSec += dtSec
            if (pacerElapsedSec >= pacerTotalSec) {
                pacerActive = false
                pacerElapsedSec = 0.0
                rrDriftSustainedSec = 0.0
                elevatedRrTriggered = false
                apneaStreakSec = 0.0
                apneaTriggered = false
                timeSinceLastBreathSec = 0.0
                cooldownRemainingSec = 300.0
                lastPacerPhaseMatched = false
            } else {
                val targetPhase = currentPacerPhase(pacerElapsedSec)
                val matched = (breathPhase == targetPhase)
                lastPacerPhaseMatched = matched
                if (dtSec > 0.0 && breathPhase != BreathPhase.IDLE) {
                    pacerBreathTimeSec += dtSec
                    if (matched) pacerSyncTimeSec += dtSec
                }
            }
        } else {
            lastPacerPhaseMatched = false
        }

        val snap = buildSnapshot()
        if (snap.status == BreakCoachStatus.SUGGESTED && prevStatus != BreakCoachStatus.SUGGESTED) {
            notificationSeq++
        }
        prevStatus = snap.status
        val finalized = if (snap.notificationSeq == notificationSeq) snap else snap.copy(notificationSeq = notificationSeq)
        lastSnapshot = finalized
        return finalized
    }

    fun snooze(durationSec: Double = 600.0): BreakAdvisorSnapshot {
        snoozeRemainingSec = durationSec.coerceIn(60.0, 3600.0)
        val snap = buildSnapshot()
        prevStatus = snap.status
        lastSnapshot = snap
        return snap
    }

    fun dismiss(cooldownSec: Double = 300.0): BreakAdvisorSnapshot {
        cooldownRemainingSec = cooldownSec.coerceIn(30.0, 3600.0)
        rrDriftSustainedSec = 0.0
        elevatedRrTriggered = false
        apneaStreakSec = 0.0
        apneaTriggered = false
        timeSinceLastBreathSec = 0.0
        val snap = buildSnapshot()
        prevStatus = snap.status
        lastSnapshot = snap
        return snap
    }

    fun startGuidedPacer(durationSec: Double = 60.0): BreakAdvisorSnapshot {
        pacerActive = true
        pacerElapsedSec = 0.0
        pacerTotalSec = durationSec.coerceIn(10.0, 300.0)
        pacerSyncTimeSec = 0.0
        pacerBreathTimeSec = 0.0
        lastPacerPhaseMatched = false
        snoozeRemainingSec = 0.0
        naturalResetBannerActive = false
        val snap = buildSnapshot()
        prevStatus = snap.status
        lastSnapshot = snap
        return snap
    }

    fun stopGuidedPacer(): BreakAdvisorSnapshot {
        pacerActive = false
        pacerElapsedSec = 0.0
        lastPacerPhaseMatched = false
        cooldownRemainingSec = max(cooldownRemainingSec, 60.0)
        val snap = buildSnapshot()
        prevStatus = snap.status
        lastSnapshot = snap
        return snap
    }

    fun snapshot(): BreakAdvisorSnapshot = lastSnapshot

    fun snapshotJson(): String = serializeSnapshotJson(lastSnapshot)

    private fun currentPacerPhase(elapsed: Double): BreathPhase {
        val inCycle = elapsed % PACER_CYCLE_SEC
        return if (inCycle < PACER_INHALE_SEC) BreathPhase.INHALE else BreathPhase.EXHALE
    }

    private fun buildSnapshot(): BreakAdvisorSnapshot {
        val reason = when {
            apneaTriggered && elevatedRrTriggered -> BreakTriggerReason.COMBINED_STRAIN
            apneaTriggered -> BreakTriggerReason.SCREEN_APNEA
            elevatedRrTriggered -> BreakTriggerReason.ELEVATED_RR_DRIFT
            else -> BreakTriggerReason.NONE
        }

        val status = when {
            pacerActive -> BreakCoachStatus.PACING
            !lastSubjectPresent && awaySec >= AWAY_STATUS_THRESHOLD_SEC -> BreakCoachStatus.AWAY
            snoozeRemainingSec > 0.0 -> BreakCoachStatus.SNOOZED
            cooldownRemainingSec > 0.0 -> BreakCoachStatus.COOLDOWN
            !baselineReady -> BreakCoachStatus.CALIBRATING
            reason != BreakTriggerReason.NONE -> BreakCoachStatus.SUGGESTED
            else -> BreakCoachStatus.MONITORING
        }

        val rrDriftPct = if (baselineReady && baselineRrBrMin > 0.0 && rollingRrBrMin > 0.0) {
            ((rollingRrBrMin - baselineRrBrMin) / baselineRrBrMin) * 100.0
        } else {
            0.0
        }

        val driftFrac = (rrDriftSustainedSec / ELEVATED_DRIFT_REQUIRED_SEC).coerceIn(0.0, 1.0)
        val pauseFrac = ((timeSinceLastBreathSec - 5.5) / 4.5).coerceIn(0.0, 1.0)
        val apneaFrac = if (apneaTriggered) 1.0 else max(pauseFrac, (apneaStreakSec / 7.5).coerceIn(0.0, 1.0))
        val strainScore = max(driftFrac, apneaFrac).coerceIn(0.0, 1.0)

        val inCycle = pacerElapsedSec % PACER_CYCLE_SEC
        val targetPhase = if (pacerActive) currentPacerPhase(pacerElapsedSec) else BreathPhase.IDLE
        val phaseProgress = if (!pacerActive) {
            0.0
        } else if (inCycle < PACER_INHALE_SEC) {
            (inCycle / PACER_INHALE_SEC).coerceIn(0.0, 1.0)
        } else {
            ((inCycle - PACER_INHALE_SEC) / (PACER_CYCLE_SEC - PACER_INHALE_SEC)).coerceIn(0.0, 1.0)
        }
        val syncRatio = if (pacerBreathTimeSec > 0.0) (pacerSyncTimeSec / pacerBreathTimeSec).coerceIn(0.0, 1.0) else 0.0
        val pacerPrompt = when {
            !pacerActive -> "Ready for 60s guided slow breathing (6 br/min)"
            targetPhase == BreathPhase.INHALE -> "Inhale slowly through nose (4s)"
            else -> "Exhale long & relaxed (6s)"
        }
        val pacer = BreakPacerState(
            active = pacerActive,
            elapsedSec = pacerElapsedSec,
            totalSec = pacerTotalSec,
            targetPhase = targetPhase,
            phaseProgress = phaseProgress,
            cycleSec = PACER_CYCLE_SEC,
            phaseMatched = lastPacerPhaseMatched,
            syncRatio = syncRatio,
            promptText = pacerPrompt
        )

        val recommendedActionSec = when (reason) {
            BreakTriggerReason.COMBINED_STRAIN, BreakTriggerReason.ELEVATED_RR_DRIFT -> 120
            BreakTriggerReason.SCREEN_APNEA -> 60
            BreakTriggerReason.NONE -> 0
        }

        val lastPauseOut = max(
            timeSinceLastBreathSec,
            if (apneaTriggered && lastObservedIntervalSec >= APNEA_PAUSE_THRESHOLD_SEC) lastObservedIntervalSec else 0.0
        )
        val baseStr = if (baselineReady) fmt1(baselineRrBrMin) else "--"
        val rollStr = if (rollingRrBrMin > 0.0) fmt1(rollingRrBrMin) else "--"
        val (headline, detail) = when (status) {
            BreakCoachStatus.PACING -> {
                val rem = max(0.0, pacerTotalSec - pacerElapsedSec).toInt()
                "Guided Pacer (${rem}s left)" to "${pacerPrompt} • Breath sync ${(syncRatio * 100.0).toInt()}%"
            }
            BreakCoachStatus.AWAY -> {
                if (naturalBreakResetDone) {
                    "Away (${awaySec.toInt()}s) — Reset" to "Natural break detected (>=60s away) — physiological strain reset."
                } else {
                    "Away from Desk (${awaySec.toInt()}s)" to "Auto-resets physiological strain after 60s away."
                }
            }
            BreakCoachStatus.SNOOZED -> {
                "Break Alerts Snoozed (${(snoozeRemainingSec / 60.0).toInt()}m left)" to
                    "Monitoring breathing passively against $baseStr br/min baseline."
            }
            BreakCoachStatus.COOLDOWN -> {
                if (naturalResetBannerActive) {
                    "Natural Break Reset" to "Natural break detected (>=60s away) — strain reset. Monitoring resumed."
                } else {
                    "Recovery Cooldown (${cooldownRemainingSec.toInt()}s)" to
                        "Resting RR $rollStr br/min vs baseline $baseStr br/min."
                }
            }
            BreakCoachStatus.CALIBRATING -> {
                val pct = ((baselineSampleSec / CALIBRATION_TARGET_SEC) * 100.0).coerceIn(0.0, 100.0).toInt()
                "Calibrating Resting Baseline ($pct%)" to
                    "Strict physiological mode: learning resting RR (${baselineSampleSec.toInt()}/${CALIBRATION_TARGET_SEC.toInt()}s) with no fixed time limit."
            }
            BreakCoachStatus.SUGGESTED -> when (reason) {
                BreakTriggerReason.SCREEN_APNEA ->
                    "Screen Apnea / Shallow Breathing" to
                        "Pause ${fmt1(lastPauseOut)}s (CV ${fmt2(breathIntervalCv)}). Take a 60s guided breathing reset."
                BreakTriggerReason.ELEVATED_RR_DRIFT ->
                    "Elevated Breathing Drift (+${fmt1(rrDriftPct)}%)" to
                        "Sustained RR $rollStr vs $baseStr br/min baseline. Take a 2m slow-breathing break."
                BreakTriggerReason.COMBINED_STRAIN ->
                    "Respiratory Strain & Apnea Alert" to
                        "RR $rollStr br/min (+${fmt1(rrDriftPct)}%) + irregular pauses (${fmt1(lastPauseOut)}s). Pause for 2m recovery."
                BreakTriggerReason.NONE ->
                    "Monitoring Breathing" to "Breathing near baseline ($rollStr vs $baseStr br/min)."
            }
            BreakCoachStatus.MONITORING -> {
                if (naturalResetBannerActive) {
                    "Calm Focus (Reset Done)" to "Natural break detected (>=60s away) — strain reset. RR $rollStr br/min."
                } else {
                    "Calm Breathing Near Baseline" to
                        "Rolling $rollStr br/min vs $baseStr br/min baseline • No fixed desk timer."
                }
            }
        }

        return BreakAdvisorSnapshot(
            status = status,
            reason = reason,
            headline = headline,
            detail = detail,
            recommendedActionSec = recommendedActionSec,
            baselineReady = baselineReady,
            baselineRrBrMin = baselineRrBrMin,
            baselineHrBpm = baselineHrBpm,
            baselineSampleSec = baselineSampleSec,
            rollingRrBrMin = rollingRrBrMin,
            rrDriftPct = rrDriftPct,
            breathIntervalCv = breathIntervalCv,
            lastBreathPauseSec = lastPauseOut,
            strainScore = strainScore,
            subjectPresent = lastSubjectPresent,
            awaySec = awaySec,
            seatedActiveSec = seatedActiveSec,
            snoozeRemainingSec = snoozeRemainingSec,
            cooldownRemainingSec = cooldownRemainingSec,
            notificationSeq = notificationSeq,
            pacer = pacer
        )
    }

    private fun computeCv(values: List<Double>): Double {
        if (values.size < 6) return 0.0
        var sum = 0.0
        for (v in values) sum += v
        val mean = sum / values.size
        if (mean <= 0.1) return 0.0
        var sq = 0.0
        for (v in values) {
            val d = v - mean
            sq += d * d
        }
        val std = sqrt(sq / values.size)
        return (std / mean).coerceAtLeast(0.0)
    }

    private fun serializeSnapshotJson(s: BreakAdvisorSnapshot): String {
        val sb = StringBuilder(1024)
        sb.append('{')
        sb.append("\"status\":\"").append(s.status.name).append("\",")
        sb.append("\"reason\":\"").append(s.reason.name).append("\",")
        sb.append("\"headline\":\"").append(escapeJson(s.headline)).append("\",")
        sb.append("\"detail\":\"").append(escapeJson(s.detail)).append("\",")
        sb.append("\"recommendedActionSec\":").append(s.recommendedActionSec).append(',')
        sb.append("\"baselineReady\":").append(s.baselineReady).append(',')
        sb.append("\"baselineRrBrMin\":").append(fmt2(s.baselineRrBrMin)).append(',')
        sb.append("\"baselineHrBpm\":").append(fmt2(s.baselineHrBpm)).append(',')
        sb.append("\"baselineSampleSec\":").append(fmt1(s.baselineSampleSec)).append(',')
        sb.append("\"rollingRrBrMin\":").append(fmt2(s.rollingRrBrMin)).append(',')
        sb.append("\"rrDriftPct\":").append(fmt2(s.rrDriftPct)).append(',')
        sb.append("\"breathIntervalCv\":").append(fmt3(s.breathIntervalCv)).append(',')
        sb.append("\"lastBreathPauseSec\":").append(fmt2(s.lastBreathPauseSec)).append(',')
        sb.append("\"strainScore\":").append(fmt3(s.strainScore)).append(',')
        sb.append("\"subjectPresent\":").append(s.subjectPresent).append(',')
        sb.append("\"awaySec\":").append(fmt1(s.awaySec)).append(',')
        sb.append("\"seatedActiveSec\":").append(fmt1(s.seatedActiveSec)).append(',')
        sb.append("\"snoozeRemainingSec\":").append(fmt1(s.snoozeRemainingSec)).append(',')
        sb.append("\"cooldownRemainingSec\":").append(fmt1(s.cooldownRemainingSec)).append(',')
        sb.append("\"notificationSeq\":").append(s.notificationSeq).append(',')
        sb.append("\"pacer\":{")
        sb.append("\"active\":").append(s.pacer.active).append(',')
        sb.append("\"elapsedSec\":").append(fmt2(s.pacer.elapsedSec)).append(',')
        sb.append("\"totalSec\":").append(fmt1(s.pacer.totalSec)).append(',')
        sb.append("\"targetPhase\":\"").append(s.pacer.targetPhase.name).append("\",")
        sb.append("\"phaseProgress\":").append(fmt3(s.pacer.phaseProgress)).append(',')
        sb.append("\"cycleSec\":").append(fmt1(s.pacer.cycleSec)).append(',')
        sb.append("\"phaseMatched\":").append(s.pacer.phaseMatched).append(',')
        sb.append("\"syncRatio\":").append(fmt3(s.pacer.syncRatio)).append(',')
        sb.append("\"promptText\":\"").append(escapeJson(s.pacer.promptText)).append('"')
        sb.append("}}")
        return sb.toString()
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

    private fun fmt1(v: Double): String = fmtScaled(v, 10L, 1)
    private fun fmt2(v: Double): String = fmtScaled(v, 100L, 2)
    private fun fmt3(v: Double): String = fmtScaled(v, 1000L, 3)

    private fun fmtScaled(v: Double, mult: Long, decimals: Int): String {
        if (!v.isFinite()) return "0"
        val scaled = (v * mult).roundToLong()
        val sign = if (scaled < 0) "-" else ""
        val absVal = if (scaled < 0) -scaled else scaled
        val whole = absVal / mult
        val frac = absVal % mult
        val fracStr = frac.toString().padStart(decimals, '0')
        return "$sign$whole.$fracStr"
    }
}
