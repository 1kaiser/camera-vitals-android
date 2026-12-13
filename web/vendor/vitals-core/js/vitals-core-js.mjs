import {
  Unit_instancev9v8hjid95df as Unit_instance,
  Enum3alwj03lh1n41 as Enum,
  protoOf180f3jzyo7rfj as protoOf,
  initMetadataForClassbxx6q50dy2s7 as initMetadataForClass,
  VOID3gxj6tk5isa35 as VOID,
  initMetadataForCompanion1wyw17z38v6ac as initMetadataForCompanion,
  coerceIn1xblvmyr0tby6 as coerceIn,
  noWhenBranchMatchedException2a6r7ubxgky5j as noWhenBranchMatchedException,
  numberToInt1ygmcfwhs2fkq as numberToInt,
  to2cs3ny02qtbcb as to,
  coerceAtLeastklytehohcpeq as coerceAtLeast,
  StringBuilder_init_$Create$3pdhqn0ol6juo as StringBuilder_init_$Create$,
  _Char___init__impl__6a9atx2gndcvjvc5pke as _Char___init__impl__6a9atx,
  charCodeAt1yspne1d8erbm as charCodeAt,
  Long2qws0ah9gnpki as Long,
  isFinite2t9l5a275mxm6 as isFinite,
  toNumberlmbpvqo27r53 as toNumber,
  roundToLong2s902lrwaad4n as roundToLong,
  compare2uud5j30pw5xc as compare,
  negate12tprdg5pyd5t as negate,
  divide3tol6kxdi8xn6 as divide,
  modulo3mmbfwxzpcw3a as modulo,
  padStart36w1507hs626a as padStart,
  ArrayList_init_$Create$2byt5m5yn22yy as ArrayList_init_$Create$,
  arrayCopytctsywo3h7gj as arrayCopy,
  ensureNotNull1e947j3ixpazm as ensureNotNull,
  Char__toInt_impl_vasixdnyockrdnmht5 as Char__toInt_impl_vasixd,
  fromInt1lka3ktyu79a4 as fromInt,
  isBlank1dvkhjjvox3p0 as isBlank,
  charArrayOf27f4r3dozbrk1 as charArrayOf,
  split3d3yeauc4rm2n as split,
  THROW_CCE2g6jy02ryeudk as THROW_CCE,
  isCharSequence1ju9jr1w86plq as isCharSequence,
  trim11nh7r46at6sx as trim,
  toString1pkumu07cwy4m as toString,
  toDoubleOrNullkxwozihadygj as toDoubleOrNull,
  initMetadataForObject1cxne3s9w65el as initMetadataForObject,
  round2mrvepag8eey0 as round,
  IllegalArgumentException_init_$Create$i4126l9nkbuo as IllegalArgumentException_init_$Create$,
  coerceIn10f36k81le1mm as coerceIn_0,
  sort305ye3gxc8ix as sort,
  last1vo29oleiqj36 as last,
  first58ocm7j58k3q as first,
  firstOrNull1gk7vzkf4h3nq as firstOrNull,
  isFinite1tx0gn65nl9tj as isFinite_0,
  equals2v6cggk171b6e as equals,
  enumEntries20mr21zbe3az4 as enumEntries,
  toString30pk9tzaqopn as toString_0,
  ArrayList_init_$Create$37gc04va6yfo2 as ArrayList_init_$Create$_0,
  indexOf1xbs558u7wr52 as indexOf,
  substringiqarkczpya5m as substring,
  substring3saq8ornu0luv as substring_0,
  replace3le3ie7l9k8aq as replace,
} from './kotlin-kotlin-stdlib.mjs';
//region block: imports
var imul = Math.imul;
var hypot = Math.hypot;
var log10 = Math.log10;
//endregion
//region block: pre-declaration
initMetadataForClass(BreakCoachStatus, 'BreakCoachStatus', VOID, Enum);
initMetadataForClass(BreakTriggerReason, 'BreakTriggerReason', VOID, Enum);
initMetadataForClass(BreakPacerState, 'BreakPacerState', BreakPacerState);
initMetadataForClass(BreakAdvisorSnapshot, 'BreakAdvisorSnapshot');
initMetadataForCompanion(Companion);
initMetadataForClass(BreakAdvisorEngine, 'BreakAdvisorEngine', BreakAdvisorEngine);
initMetadataForClass(BreathCounter, 'BreathCounter', BreathCounter);
initMetadataForClass(EulerianRespRateEngine, 'EulerianRespRateEngine', EulerianRespRateEngine);
initMetadataForClass(ProfileMatchResult, 'ProfileMatchResult');
initMetadataForObject(FaceProfileMatcher, 'FaceProfileMatcher');
initMetadataForClass(HeadPose, 'HeadPose');
initMetadataForObject(HeadPoseMath, 'HeadPoseMath');
initMetadataForClass(PpgHeartRateEngine, 'PpgHeartRateEngine', PpgHeartRateEngine);
initMetadataForClass(RppgHeartRateEngine, 'RppgHeartRateEngine', RppgHeartRateEngine);
initMetadataForClass(Biquad, 'Biquad');
initMetadataForClass(SnrResult, 'SnrResult');
initMetadataForObject(SignalFilters, 'SignalFilters');
initMetadataForClass(ThermalRespRateEngine, 'ThermalRespRateEngine', ThermalRespRateEngine);
initMetadataForClass(Sample, 'Sample');
initMetadataForClass(ResampledResult, 'ResampledResult');
initMetadataForClass(TimeSeriesResampler, 'TimeSeriesResampler');
initMetadataForClass(VitalsSessionCoordinator, 'VitalsSessionCoordinator', VitalsSessionCoordinator);
initMetadataForCompanion(Companion_0);
initMetadataForClass(MeasurementMode, 'MeasurementMode', VOID, Enum);
initMetadataForClass(SignalQualityLevel, 'SignalQualityLevel', VOID, Enum);
initMetadataForClass(VitalStatus, 'VitalStatus', VOID, Enum);
initMetadataForClass(BreathPhase, 'BreathPhase', VOID, Enum);
initMetadataForClass(HeartRateEstimate, 'HeartRateEstimate');
initMetadataForClass(RespRateEstimate, 'RespRateEstimate');
initMetadataForClass(ThermalRespRateEstimate, 'ThermalRespRateEstimate');
initMetadataForClass(DualVitalsSnapshot, 'DualVitalsSnapshot');
//endregion
var BreakCoachStatus_CALIBRATING_instance;
var BreakCoachStatus_MONITORING_instance;
var BreakCoachStatus_SUGGESTED_instance;
var BreakCoachStatus_PACING_instance;
var BreakCoachStatus_SNOOZED_instance;
var BreakCoachStatus_AWAY_instance;
var BreakCoachStatus_COOLDOWN_instance;
var BreakCoachStatus_entriesInitialized;
function BreakCoachStatus_initEntries() {
  if (BreakCoachStatus_entriesInitialized)
    return Unit_instance;
  BreakCoachStatus_entriesInitialized = true;
  BreakCoachStatus_CALIBRATING_instance = new BreakCoachStatus('CALIBRATING', 0);
  BreakCoachStatus_MONITORING_instance = new BreakCoachStatus('MONITORING', 1);
  BreakCoachStatus_SUGGESTED_instance = new BreakCoachStatus('SUGGESTED', 2);
  BreakCoachStatus_PACING_instance = new BreakCoachStatus('PACING', 3);
  BreakCoachStatus_SNOOZED_instance = new BreakCoachStatus('SNOOZED', 4);
  BreakCoachStatus_AWAY_instance = new BreakCoachStatus('AWAY', 5);
  BreakCoachStatus_COOLDOWN_instance = new BreakCoachStatus('COOLDOWN', 6);
}
function BreakCoachStatus(name, ordinal) {
  Enum.call(this, name, ordinal);
}
var BreakTriggerReason_NONE_instance;
var BreakTriggerReason_SCREEN_APNEA_instance;
var BreakTriggerReason_ELEVATED_RR_DRIFT_instance;
var BreakTriggerReason_COMBINED_STRAIN_instance;
var BreakTriggerReason_entriesInitialized;
function BreakTriggerReason_initEntries() {
  if (BreakTriggerReason_entriesInitialized)
    return Unit_instance;
  BreakTriggerReason_entriesInitialized = true;
  BreakTriggerReason_NONE_instance = new BreakTriggerReason('NONE', 0);
  BreakTriggerReason_SCREEN_APNEA_instance = new BreakTriggerReason('SCREEN_APNEA', 1);
  BreakTriggerReason_ELEVATED_RR_DRIFT_instance = new BreakTriggerReason('ELEVATED_RR_DRIFT', 2);
  BreakTriggerReason_COMBINED_STRAIN_instance = new BreakTriggerReason('COMBINED_STRAIN', 3);
}
function BreakTriggerReason(name, ordinal) {
  Enum.call(this, name, ordinal);
}
function BreakPacerState(active, elapsedSec, totalSec, targetPhase, phaseProgress, cycleSec, phaseMatched, syncRatio, promptText) {
  active = active === VOID ? false : active;
  elapsedSec = elapsedSec === VOID ? 0.0 : elapsedSec;
  totalSec = totalSec === VOID ? 60.0 : totalSec;
  targetPhase = targetPhase === VOID ? BreathPhase_IDLE_getInstance() : targetPhase;
  phaseProgress = phaseProgress === VOID ? 0.0 : phaseProgress;
  cycleSec = cycleSec === VOID ? 10.0 : cycleSec;
  phaseMatched = phaseMatched === VOID ? false : phaseMatched;
  syncRatio = syncRatio === VOID ? 0.0 : syncRatio;
  promptText = promptText === VOID ? 'Ready for 60s guided slow breathing' : promptText;
  this.o3_1 = active;
  this.p3_1 = elapsedSec;
  this.q3_1 = totalSec;
  this.r3_1 = targetPhase;
  this.s3_1 = phaseProgress;
  this.t3_1 = cycleSec;
  this.u3_1 = phaseMatched;
  this.v3_1 = syncRatio;
  this.w3_1 = promptText;
}
protoOf(BreakPacerState).toString = function () {
  return 'BreakPacerState(active=' + this.o3_1 + ', elapsedSec=' + this.p3_1 + ', totalSec=' + this.q3_1 + ', targetPhase=' + this.r3_1.toString() + ', phaseProgress=' + this.s3_1 + ', cycleSec=' + this.t3_1 + ', phaseMatched=' + this.u3_1 + ', syncRatio=' + this.v3_1 + ', promptText=' + this.w3_1 + ')';
};
function BreakAdvisorSnapshot(status, reason, headline, detail, recommendedActionSec, baselineReady, baselineRrBrMin, baselineHrBpm, baselineSampleSec, rollingRrBrMin, rrDriftPct, breathIntervalCv, lastBreathPauseSec, strainScore, subjectPresent, awaySec, seatedActiveSec, snoozeRemainingSec, cooldownRemainingSec, notificationSeq, pacer) {
  this.x3_1 = status;
  this.y3_1 = reason;
  this.z3_1 = headline;
  this.a4_1 = detail;
  this.b4_1 = recommendedActionSec;
  this.c4_1 = baselineReady;
  this.d4_1 = baselineRrBrMin;
  this.e4_1 = baselineHrBpm;
  this.f4_1 = baselineSampleSec;
  this.g4_1 = rollingRrBrMin;
  this.h4_1 = rrDriftPct;
  this.i4_1 = breathIntervalCv;
  this.j4_1 = lastBreathPauseSec;
  this.k4_1 = strainScore;
  this.l4_1 = subjectPresent;
  this.m4_1 = awaySec;
  this.n4_1 = seatedActiveSec;
  this.o4_1 = snoozeRemainingSec;
  this.p4_1 = cooldownRemainingSec;
  this.q4_1 = notificationSeq;
  this.r4_1 = pacer;
}
protoOf(BreakAdvisorSnapshot).s4 = function (status, reason, headline, detail, recommendedActionSec, baselineReady, baselineRrBrMin, baselineHrBpm, baselineSampleSec, rollingRrBrMin, rrDriftPct, breathIntervalCv, lastBreathPauseSec, strainScore, subjectPresent, awaySec, seatedActiveSec, snoozeRemainingSec, cooldownRemainingSec, notificationSeq, pacer) {
  return new BreakAdvisorSnapshot(status, reason, headline, detail, recommendedActionSec, baselineReady, baselineRrBrMin, baselineHrBpm, baselineSampleSec, rollingRrBrMin, rrDriftPct, breathIntervalCv, lastBreathPauseSec, strainScore, subjectPresent, awaySec, seatedActiveSec, snoozeRemainingSec, cooldownRemainingSec, notificationSeq, pacer);
};
protoOf(BreakAdvisorSnapshot).t4 = function (status, reason, headline, detail, recommendedActionSec, baselineReady, baselineRrBrMin, baselineHrBpm, baselineSampleSec, rollingRrBrMin, rrDriftPct, breathIntervalCv, lastBreathPauseSec, strainScore, subjectPresent, awaySec, seatedActiveSec, snoozeRemainingSec, cooldownRemainingSec, notificationSeq, pacer, $super) {
  status = status === VOID ? this.x3_1 : status;
  reason = reason === VOID ? this.y3_1 : reason;
  headline = headline === VOID ? this.z3_1 : headline;
  detail = detail === VOID ? this.a4_1 : detail;
  recommendedActionSec = recommendedActionSec === VOID ? this.b4_1 : recommendedActionSec;
  baselineReady = baselineReady === VOID ? this.c4_1 : baselineReady;
  baselineRrBrMin = baselineRrBrMin === VOID ? this.d4_1 : baselineRrBrMin;
  baselineHrBpm = baselineHrBpm === VOID ? this.e4_1 : baselineHrBpm;
  baselineSampleSec = baselineSampleSec === VOID ? this.f4_1 : baselineSampleSec;
  rollingRrBrMin = rollingRrBrMin === VOID ? this.g4_1 : rollingRrBrMin;
  rrDriftPct = rrDriftPct === VOID ? this.h4_1 : rrDriftPct;
  breathIntervalCv = breathIntervalCv === VOID ? this.i4_1 : breathIntervalCv;
  lastBreathPauseSec = lastBreathPauseSec === VOID ? this.j4_1 : lastBreathPauseSec;
  strainScore = strainScore === VOID ? this.k4_1 : strainScore;
  subjectPresent = subjectPresent === VOID ? this.l4_1 : subjectPresent;
  awaySec = awaySec === VOID ? this.m4_1 : awaySec;
  seatedActiveSec = seatedActiveSec === VOID ? this.n4_1 : seatedActiveSec;
  snoozeRemainingSec = snoozeRemainingSec === VOID ? this.o4_1 : snoozeRemainingSec;
  cooldownRemainingSec = cooldownRemainingSec === VOID ? this.p4_1 : cooldownRemainingSec;
  notificationSeq = notificationSeq === VOID ? this.q4_1 : notificationSeq;
  pacer = pacer === VOID ? this.r4_1 : pacer;
  return $super === VOID ? this.s4(status, reason, headline, detail, recommendedActionSec, baselineReady, baselineRrBrMin, baselineHrBpm, baselineSampleSec, rollingRrBrMin, rrDriftPct, breathIntervalCv, lastBreathPauseSec, strainScore, subjectPresent, awaySec, seatedActiveSec, snoozeRemainingSec, cooldownRemainingSec, notificationSeq, pacer) : $super.s4.call(this, status, reason, headline, detail, recommendedActionSec, baselineReady, baselineRrBrMin, baselineHrBpm, baselineSampleSec, rollingRrBrMin, rrDriftPct, breathIntervalCv, lastBreathPauseSec, strainScore, subjectPresent, awaySec, seatedActiveSec, snoozeRemainingSec, cooldownRemainingSec, notificationSeq, pacer);
};
protoOf(BreakAdvisorSnapshot).toString = function () {
  return 'BreakAdvisorSnapshot(status=' + this.x3_1.toString() + ', reason=' + this.y3_1.toString() + ', headline=' + this.z3_1 + ', detail=' + this.a4_1 + ', recommendedActionSec=' + this.b4_1 + ', baselineReady=' + this.c4_1 + ', baselineRrBrMin=' + this.d4_1 + ', baselineHrBpm=' + this.e4_1 + ', baselineSampleSec=' + this.f4_1 + ', rollingRrBrMin=' + this.g4_1 + ', rrDriftPct=' + this.h4_1 + ', breathIntervalCv=' + this.i4_1 + ', lastBreathPauseSec=' + this.j4_1 + ', strainScore=' + this.k4_1 + ', subjectPresent=' + this.l4_1 + ', awaySec=' + this.m4_1 + ', seatedActiveSec=' + this.n4_1 + ', snoozeRemainingSec=' + this.o4_1 + ', cooldownRemainingSec=' + this.p4_1 + ', notificationSeq=' + this.q4_1 + ', pacer=' + this.r4_1.toString() + ')';
};
function Companion() {
  this.u4_1 = 90.0;
  this.v4_1 = 5.0;
  this.w4_1 = 60.0;
  this.x4_1 = 25.0;
  this.y4_1 = 60.0;
  this.z4_1 = 10.0;
  this.a5_1 = 10.0;
  this.b5_1 = 4.0;
  this.c5_1 = 12;
}
var Companion_instance;
function Companion_getInstance() {
  return Companion_instance;
}
function currentPacerPhase($this, elapsed) {
  var inCycle = elapsed % 10.0;
  return inCycle < 4.0 ? BreathPhase_INHALE_getInstance() : BreathPhase_EXHALE_getInstance();
}
function buildSnapshot($this) {
  var reason = $this.z5_1 && $this.r5_1 ? BreakTriggerReason_COMBINED_STRAIN_getInstance() : $this.z5_1 ? BreakTriggerReason_SCREEN_APNEA_getInstance() : $this.r5_1 ? BreakTriggerReason_ELEVATED_RR_DRIFT_getInstance() : BreakTriggerReason_NONE_getInstance();
  var status = $this.h6_1 ? BreakCoachStatus_PACING_getInstance() : !$this.a6_1 && $this.b6_1 >= 5.0 ? BreakCoachStatus_AWAY_getInstance() : $this.f6_1 > 0.0 ? BreakCoachStatus_SNOOZED_getInstance() : $this.g6_1 > 0.0 ? BreakCoachStatus_COOLDOWN_getInstance() : !$this.e5_1 ? BreakCoachStatus_CALIBRATING_getInstance() : !reason.equals(BreakTriggerReason_NONE_getInstance()) ? BreakCoachStatus_SUGGESTED_getInstance() : BreakCoachStatus_MONITORING_getInstance();
  var tmp;
  if ($this.e5_1 && $this.f5_1 > 0.0 && $this.p5_1 > 0.0) {
    tmp = ($this.p5_1 - $this.f5_1) / $this.f5_1 * 100.0;
  } else {
    tmp = 0.0;
  }
  var rrDriftPct = tmp;
  var driftFrac = coerceIn($this.q5_1 / 60.0, 0.0, 1.0);
  var pauseFrac = coerceIn(($this.u5_1 - 5.5) / 4.5, 0.0, 1.0);
  var tmp_0;
  if ($this.z5_1) {
    tmp_0 = 1.0;
  } else {
    // Inline function 'kotlin.math.max' call
    var b = coerceIn($this.y5_1 / 7.5, 0.0, 1.0);
    tmp_0 = Math.max(pauseFrac, b);
  }
  var apneaFrac = tmp_0;
  // Inline function 'kotlin.math.max' call
  var tmp$ret$1 = Math.max(driftFrac, apneaFrac);
  var strainScore = coerceIn(tmp$ret$1, 0.0, 1.0);
  var inCycle = $this.i6_1 % 10.0;
  var targetPhase = $this.h6_1 ? currentPacerPhase($this, $this.i6_1) : BreathPhase_IDLE_getInstance();
  var tmp_1;
  if (!$this.h6_1) {
    tmp_1 = 0.0;
  } else if (inCycle < 4.0) {
    tmp_1 = coerceIn(inCycle / 4.0, 0.0, 1.0);
  } else {
    tmp_1 = coerceIn((inCycle - 4.0) / (10.0 - 4.0), 0.0, 1.0);
  }
  var phaseProgress = tmp_1;
  var syncRatio = $this.l6_1 > 0.0 ? coerceIn($this.k6_1 / $this.l6_1, 0.0, 1.0) : 0.0;
  var pacerPrompt = !$this.h6_1 ? 'Ready for 60s guided slow breathing (6 br/min)' : targetPhase.equals(BreathPhase_INHALE_getInstance()) ? 'Inhale slowly through nose (4s)' : 'Exhale long & relaxed (6s)';
  var pacer = new BreakPacerState($this.h6_1, $this.i6_1, $this.j6_1, targetPhase, phaseProgress, 10.0, $this.m6_1, syncRatio, pacerPrompt);
  var tmp_2;
  switch (reason.o_1) {
    case 3:
    case 2:
      tmp_2 = 120;
      break;
    case 1:
      tmp_2 = 60;
      break;
    case 0:
      tmp_2 = 0;
      break;
    default:
      noWhenBranchMatchedException();
      break;
  }
  var recommendedActionSec = tmp_2;
  var tmp0 = $this.u5_1;
  // Inline function 'kotlin.math.max' call
  var b_0 = $this.z5_1 && $this.v5_1 >= 10.0 ? $this.v5_1 : 0.0;
  var lastPauseOut = Math.max(tmp0, b_0);
  var baseStr = $this.e5_1 ? fmt1($this, $this.f5_1) : '--';
  var rollStr = $this.p5_1 > 0.0 ? fmt1($this, $this.p5_1) : '--';
  var tmp_3;
  switch (status.o_1) {
    case 3:
      // Inline function 'kotlin.math.max' call

      var b_1 = $this.j6_1 - $this.i6_1;
      var tmp$ret$3 = Math.max(0.0, b_1);
      var rem = numberToInt(tmp$ret$3);
      tmp_3 = to('Guided Pacer (' + rem + 's left)', pacerPrompt + ' \u2022 Breath sync ' + numberToInt(syncRatio * 100.0) + '%');
      break;
    case 5:
      var tmp_4;
      if ($this.d6_1) {
        tmp_4 = to('Away (' + numberToInt($this.b6_1) + 's) \u2014 Reset', 'Natural break detected (>=60s away) \u2014 physiological strain reset.');
      } else {
        tmp_4 = to('Away from Desk (' + numberToInt($this.b6_1) + 's)', 'Auto-resets physiological strain after 60s away.');
      }

      tmp_3 = tmp_4;
      break;
    case 4:
      tmp_3 = to('Break Alerts Snoozed (' + numberToInt($this.f6_1 / 60.0) + 'm left)', 'Monitoring breathing passively against ' + baseStr + ' br/min baseline.');
      break;
    case 6:
      var tmp_5;
      if ($this.e6_1) {
        tmp_5 = to('Natural Break Reset', 'Natural break detected (>=60s away) \u2014 strain reset. Monitoring resumed.');
      } else {
        tmp_5 = to('Recovery Cooldown (' + numberToInt($this.g6_1) + 's)', 'Resting RR ' + rollStr + ' br/min vs baseline ' + baseStr + ' br/min.');
      }

      tmp_3 = tmp_5;
      break;
    case 0:
      var pct = numberToInt(coerceIn($this.i5_1 / 90.0 * 100.0, 0.0, 100.0));
      tmp_3 = to('Calibrating Resting Baseline (' + pct + '%)', 'Strict physiological mode: learning resting RR (' + numberToInt($this.i5_1) + '/' + numberToInt(90.0) + 's) with no fixed time limit.');
      break;
    case 2:
      var tmp_6;
      switch (reason.o_1) {
        case 1:
          tmp_6 = to('Screen Apnea / Shallow Breathing', 'Pause ' + fmt1($this, lastPauseOut) + 's (CV ' + fmt2($this, $this.x5_1) + '). Take a 60s guided breathing reset.');
          break;
        case 2:
          tmp_6 = to('Elevated Breathing Drift (+' + fmt1($this, rrDriftPct) + '%)', 'Sustained RR ' + rollStr + ' vs ' + baseStr + ' br/min baseline. Take a 2m slow-breathing break.');
          break;
        case 3:
          tmp_6 = to('Respiratory Strain & Apnea Alert', 'RR ' + rollStr + ' br/min (+' + fmt1($this, rrDriftPct) + '%) + irregular pauses (' + fmt1($this, lastPauseOut) + 's). Pause for 2m recovery.');
          break;
        case 0:
          tmp_6 = to('Monitoring Breathing', 'Breathing near baseline (' + rollStr + ' vs ' + baseStr + ' br/min).');
          break;
        default:
          noWhenBranchMatchedException();
          break;
      }

      tmp_3 = tmp_6;
      break;
    case 1:
      var tmp_7;
      if ($this.e6_1) {
        tmp_7 = to('Calm Focus (Reset Done)', 'Natural break detected (>=60s away) \u2014 strain reset. RR ' + rollStr + ' br/min.');
      } else {
        tmp_7 = to('Calm Breathing Near Baseline', 'Rolling ' + rollStr + ' br/min vs ' + baseStr + ' br/min baseline \u2022 No fixed desk timer.');
      }

      tmp_3 = tmp_7;
      break;
    default:
      noWhenBranchMatchedException();
      break;
  }
  var _destruct__k2r9zo = tmp_3;
  var headline = _destruct__k2r9zo.m3();
  var detail = _destruct__k2r9zo.n3();
  return new BreakAdvisorSnapshot(status, reason, headline, detail, recommendedActionSec, $this.e5_1, $this.f5_1, $this.j5_1, $this.i5_1, $this.p5_1, rrDriftPct, $this.x5_1, lastPauseOut, strainScore, $this.a6_1, $this.b6_1, $this.c6_1, $this.f6_1, $this.g6_1, $this.o6_1, pacer);
}
function computeCv($this, values) {
  if (values.m() < 6)
    return 0.0;
  var sum = 0.0;
  var _iterator__ex2g4s = values.e();
  while (_iterator__ex2g4s.f()) {
    var v = _iterator__ex2g4s.g();
    sum = sum + v;
  }
  var mean = sum / values.m();
  if (mean <= 0.1)
    return 0.0;
  var sq = 0.0;
  var _iterator__ex2g4s_0 = values.e();
  while (_iterator__ex2g4s_0.f()) {
    var v_0 = _iterator__ex2g4s_0.g();
    var d = v_0 - mean;
    sq = sq + d * d;
  }
  // Inline function 'kotlin.math.sqrt' call
  var x = sq / values.m();
  var std = Math.sqrt(x);
  return coerceAtLeast(std / mean, 0.0);
}
function serializeSnapshotJson($this, s) {
  var sb = StringBuilder_init_$Create$(1024);
  sb.x1(_Char___init__impl__6a9atx(123));
  sb.a2('"status":"').a2(s.x3_1.n_1).a2('",');
  sb.a2('"reason":"').a2(s.y3_1.n_1).a2('",');
  sb.a2('"headline":"').a2(escapeJson($this, s.z3_1)).a2('",');
  sb.a2('"detail":"').a2(escapeJson($this, s.a4_1)).a2('",');
  sb.a2('"recommendedActionSec":').z1(s.b4_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"baselineReady":').y1(s.c4_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"baselineRrBrMin":').a2(fmt2($this, s.d4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"baselineHrBpm":').a2(fmt2($this, s.e4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"baselineSampleSec":').a2(fmt1($this, s.f4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"rollingRrBrMin":').a2(fmt2($this, s.g4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"rrDriftPct":').a2(fmt2($this, s.h4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"breathIntervalCv":').a2(fmt3($this, s.i4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"lastBreathPauseSec":').a2(fmt2($this, s.j4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"strainScore":').a2(fmt3($this, s.k4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"subjectPresent":').y1(s.l4_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"awaySec":').a2(fmt1($this, s.m4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"seatedActiveSec":').a2(fmt1($this, s.n4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"snoozeRemainingSec":').a2(fmt1($this, s.o4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"cooldownRemainingSec":').a2(fmt1($this, s.p4_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"notificationSeq":').z1(s.q4_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"pacer":{');
  sb.a2('"active":').y1(s.r4_1.o3_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"elapsedSec":').a2(fmt2($this, s.r4_1.p3_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"totalSec":').a2(fmt1($this, s.r4_1.q3_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"targetPhase":"').a2(s.r4_1.r3_1.n_1).a2('",');
  sb.a2('"phaseProgress":').a2(fmt3($this, s.r4_1.s3_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"cycleSec":').a2(fmt1($this, s.r4_1.t3_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"phaseMatched":').y1(s.r4_1.u3_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"syncRatio":').a2(fmt3($this, s.r4_1.v3_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"promptText":"').a2(escapeJson($this, s.r4_1.w3_1)).x1(_Char___init__impl__6a9atx(34));
  sb.a2('}}');
  return sb.toString();
}
function escapeJson($this, text) {
  var out = StringBuilder_init_$Create$(text.length + 8 | 0);
  var inductionVariable = 0;
  var last = text.length;
  while (inductionVariable < last) {
    var ch = charCodeAt(text, inductionVariable);
    inductionVariable = inductionVariable + 1 | 0;
    if (ch === _Char___init__impl__6a9atx(92))
      out.a2('\\\\');
    else if (ch === _Char___init__impl__6a9atx(34))
      out.a2('\\"');
    else if (ch === _Char___init__impl__6a9atx(10))
      out.a2('\\n');
    else if (ch === _Char___init__impl__6a9atx(13))
      out.a2('\\r');
    else if (ch === _Char___init__impl__6a9atx(9))
      out.a2('\\t');
    else
      out.x1(ch);
  }
  return out.toString();
}
function fmt1($this, v) {
  return fmtScaled($this, v, new Long(10, 0), 1);
}
function fmt2($this, v) {
  return fmtScaled($this, v, new Long(100, 0), 2);
}
function fmt3($this, v) {
  return fmtScaled($this, v, new Long(1000, 0), 3);
}
function fmtScaled($this, v, mult, decimals) {
  if (!isFinite(v))
    return '0';
  var scaled = roundToLong(v * toNumber(mult));
  var sign = compare(scaled, new Long(0, 0)) < 0 ? '-' : '';
  var absVal = compare(scaled, new Long(0, 0)) < 0 ? negate(scaled) : scaled;
  var whole = divide(absVal, mult);
  var frac = modulo(absVal, mult);
  var fracStr = padStart(frac.toString(), decimals, _Char___init__impl__6a9atx(48));
  return sign + whole.toString() + '.' + fracStr;
}
function BreakAdvisorEngine() {
  this.d5_1 = NaN;
  this.e5_1 = false;
  this.f5_1 = 0.0;
  this.g5_1 = 0.0;
  this.h5_1 = 0.0;
  this.i5_1 = 0.0;
  this.j5_1 = 0.0;
  this.k5_1 = 0.0;
  this.l5_1 = 0.0;
  this.m5_1 = 0.0;
  this.n5_1 = 0.0;
  this.o5_1 = 0.0;
  this.p5_1 = 0.0;
  this.q5_1 = 0.0;
  this.r5_1 = false;
  this.s5_1 = -1;
  this.t5_1 = 0;
  this.u5_1 = 0.0;
  this.v5_1 = 0.0;
  this.w5_1 = ArrayList_init_$Create$(12);
  this.x5_1 = 0.0;
  this.y5_1 = 0.0;
  this.z5_1 = false;
  this.a6_1 = true;
  this.b6_1 = 0.0;
  this.c6_1 = 0.0;
  this.d6_1 = false;
  this.e6_1 = false;
  this.f6_1 = 0.0;
  this.g6_1 = 0.0;
  this.h6_1 = false;
  this.i6_1 = 0.0;
  this.j6_1 = 60.0;
  this.k6_1 = 0.0;
  this.l6_1 = 0.0;
  this.m6_1 = false;
  this.n6_1 = BreakCoachStatus_CALIBRATING_getInstance();
  this.o6_1 = 0;
  this.p6_1 = buildSnapshot(this);
}
protoOf(BreakAdvisorEngine).q6 = function (seedBaselineRr, seedBaselineHr) {
  this.d5_1 = NaN;
  this.w5_1.o1();
  this.s5_1 = -1;
  this.t5_1 = 0;
  this.u5_1 = 0.0;
  this.v5_1 = 0.0;
  this.x5_1 = 0.0;
  this.y5_1 = 0.0;
  this.z5_1 = false;
  this.p5_1 = 0.0;
  this.q5_1 = 0.0;
  this.r5_1 = false;
  this.a6_1 = true;
  this.b6_1 = 0.0;
  this.c6_1 = 0.0;
  this.d6_1 = false;
  this.e6_1 = false;
  this.f6_1 = 0.0;
  this.g6_1 = 0.0;
  this.h6_1 = false;
  this.i6_1 = 0.0;
  this.j6_1 = 60.0;
  this.k6_1 = 0.0;
  this.l6_1 = 0.0;
  this.m6_1 = false;
  this.m5_1 = 0.0;
  this.n5_1 = 0.0;
  this.o5_1 = 0.0;
  if (isFinite(seedBaselineRr) && (6.0 <= seedBaselineRr ? seedBaselineRr <= 30.0 : false)) {
    this.f5_1 = seedBaselineRr;
    this.h5_1 = 90.0;
    this.g5_1 = seedBaselineRr * 90.0;
    this.i5_1 = 90.0;
    this.e5_1 = true;
    this.p5_1 = seedBaselineRr;
  } else {
    this.f5_1 = 0.0;
    this.h5_1 = 0.0;
    this.g5_1 = 0.0;
    this.i5_1 = 0.0;
    this.e5_1 = false;
  }
  if (isFinite(seedBaselineHr) && (40.0 <= seedBaselineHr ? seedBaselineHr <= 140.0 : false)) {
    this.j5_1 = seedBaselineHr;
    this.l5_1 = 90.0;
    this.k5_1 = seedBaselineHr * 90.0;
  } else {
    this.j5_1 = 0.0;
    this.l5_1 = 0.0;
    this.k5_1 = 0.0;
  }
  this.o6_1 = 0;
  this.n6_1 = this.e5_1 ? BreakCoachStatus_MONITORING_getInstance() : BreakCoachStatus_CALIBRATING_getInstance();
  this.p6_1 = buildSnapshot(this);
};
protoOf(BreakAdvisorEngine).r6 = function (timestampMs, subjectPresent, rrBrMin, rrSqi, breathCount, breathPhase, lastBreathIntervalSec, motionGated, hrBpm, hrSqi, thermalSwingC) {
  var tmp;
  if (isFinite(this.d5_1) && timestampMs > this.d5_1) {
    tmp = coerceIn((timestampMs - this.d5_1) / 1000.0, 0.0, 5.0);
  } else {
    tmp = 0.0;
  }
  var dtSec = tmp;
  this.d5_1 = timestampMs;
  if (this.f6_1 > 0.0) {
    var tmp_0 = this;
    // Inline function 'kotlin.math.max' call
    var b = this.f6_1 - dtSec;
    tmp_0.f6_1 = Math.max(0.0, b);
  }
  if (this.g6_1 > 0.0) {
    var tmp_1 = this;
    // Inline function 'kotlin.math.max' call
    var b_0 = this.g6_1 - dtSec;
    tmp_1.g6_1 = Math.max(0.0, b_0);
  }
  this.a6_1 = subjectPresent;
  if (!subjectPresent) {
    this.b6_1 = this.b6_1 + dtSec;
    if (this.b6_1 >= 60.0 && !this.d6_1) {
      this.d6_1 = true;
      this.e6_1 = true;
      this.c6_1 = 0.0;
      this.q5_1 = 0.0;
      this.r5_1 = false;
      this.y5_1 = 0.0;
      this.z5_1 = false;
      this.u5_1 = 0.0;
      this.v5_1 = 0.0;
      this.w5_1.o1();
      this.x5_1 = 0.0;
      this.f6_1 = 0.0;
      this.g6_1 = 0.0;
      if (this.h6_1) {
        this.h6_1 = false;
        this.i6_1 = 0.0;
        this.k6_1 = 0.0;
        this.l6_1 = 0.0;
      }
    }
  } else {
    if (this.d6_1 || this.b6_1 >= 60.0) {
      var tmp_2 = this;
      // Inline function 'kotlin.math.max' call
      var a = this.g6_1;
      tmp_2.g6_1 = Math.max(a, 60.0);
    }
    this.b6_1 = 0.0;
    this.d6_1 = false;
    this.c6_1 = this.c6_1 + dtSec;
    if (this.e6_1 && this.c6_1 >= 15.0) {
      this.e6_1 = false;
    }
  }
  var validRr = subjectPresent && !motionGated && rrSqi >= 0.35 && isFinite(rrBrMin) && (6.0 <= rrBrMin ? rrBrMin <= 45.0 : false);
  var calRrOk = validRr && rrBrMin <= 35.0;
  if (!this.e5_1 && calRrOk) {
    if (dtSec > 0.0) {
      this.i5_1 = this.i5_1 + dtSec;
      this.h5_1 = this.h5_1 + dtSec;
      this.g5_1 = this.g5_1 + rrBrMin * dtSec;
      this.f5_1 = this.g5_1 / this.h5_1;
    } else if (this.f5_1 <= 0.0) {
      this.f5_1 = rrBrMin;
    }
    if (this.i5_1 >= 90.0) {
      this.e5_1 = true;
    }
  }
  if (validRr) {
    if (this.p5_1 <= 0.0) {
      this.p5_1 = rrBrMin;
    } else if (dtSec > 0.0) {
      var alphaRoll = coerceIn(dtSec / 25.0, 0.0, 0.5);
      this.p5_1 = this.p5_1 + alphaRoll * (rrBrMin - this.p5_1);
    }
  }
  var tmp0 = this.f5_1 * 1.2;
  // Inline function 'kotlin.math.max' call
  var b_1 = this.f5_1 + 3.0;
  var elevatedThresh = Math.max(tmp0, b_1);
  var isRrElevatedNow = this.e5_1 && validRr && this.p5_1 >= elevatedThresh;
  if (subjectPresent && !motionGated && rrSqi >= 0.35) {
    if (isRrElevatedNow) {
      this.e6_1 = false;
      var hrElevated = this.j5_1 > 40.0 && hrSqi >= 0.35 && isFinite(hrBpm) && hrBpm >= this.j5_1 + 8.0;
      var hrBoost = hrElevated ? 1.35 : 1.0;
      this.q5_1 = this.q5_1 + dtSec * hrBoost;
      if (this.q5_1 >= 60.0) {
        this.r5_1 = true;
      }
    } else if (validRr) {
      var tmp_3 = this;
      // Inline function 'kotlin.math.max' call
      var b_2 = this.q5_1 - 0.5 * dtSec;
      tmp_3.q5_1 = Math.max(0.0, b_2);
      if (this.q5_1 <= 20.0) {
        this.r5_1 = false;
      }
    }
  }
  if (this.s5_1 < 0) {
    this.s5_1 = breathCount;
  } else if (breathCount > this.s5_1) {
    var deltaB = breathCount - this.s5_1 | 0;
    this.s5_1 = breathCount;
    if (subjectPresent && !motionGated) {
      this.u5_1 = 0.0;
      this.t5_1 = this.t5_1 + deltaB | 0;
      if (isFinite(lastBreathIntervalSec) && (0.95 <= lastBreathIntervalSec ? lastBreathIntervalSec <= 18.0 : false)) {
        this.v5_1 = lastBreathIntervalSec;
        if (this.w5_1.m() >= 12) {
          this.w5_1.n1(0);
        }
        this.w5_1.a1(lastBreathIntervalSec);
      }
    }
  } else if (breathCount < this.s5_1) {
    this.s5_1 = breathCount;
    this.u5_1 = 0.0;
  }
  if (subjectPresent && !motionGated && rrSqi >= 0.3) {
    if (this.t5_1 >= 2) {
      this.u5_1 = this.u5_1 + dtSec;
    }
  }
  this.x5_1 = computeCv(this, this.w5_1);
  var longPauseNow = this.e5_1 && subjectPresent && !motionGated && rrSqi >= 0.3 && (this.t5_1 >= 2 && this.u5_1 >= 10.0 || (isFinite(lastBreathIntervalSec) && lastBreathIntervalSec >= 10.0 && this.u5_1 >= 1.5));
  var shallowThermal = isFinite(thermalSwingC) && this.m5_1 > 0.1 && thermalSwingC < 0.55 * this.m5_1;
  var irregularShallowNow = this.e5_1 && subjectPresent && !motionGated && rrSqi >= 0.3 && this.w5_1.m() >= 6 && (this.x5_1 >= 0.45 || (this.x5_1 >= 0.38 && shallowThermal));
  if (subjectPresent && !motionGated && rrSqi >= 0.3) {
    if (longPauseNow) {
      this.e6_1 = false;
      this.y5_1 = this.y5_1 + dtSec;
      if (this.y5_1 >= 1.5)
        this.z5_1 = true;
    } else if (irregularShallowNow) {
      this.e6_1 = false;
      this.y5_1 = this.y5_1 + dtSec * 0.25;
      if (this.y5_1 >= 7.5)
        this.z5_1 = true;
    } else {
      var tmp_4 = this;
      // Inline function 'kotlin.math.max' call
      var b_3 = this.y5_1 - dtSec;
      tmp_4.y5_1 = Math.max(0.0, b_3);
      if (this.y5_1 <= 0.2)
        this.z5_1 = false;
    }
  }
  if (this.e5_1 && !isRrElevatedNow && !longPauseNow && !irregularShallowNow && !this.z5_1) {
    if (rrSqi >= 0.45 && !motionGated && isFinite(rrBrMin) && (6.0 <= rrBrMin ? rrBrMin <= 35.0 : false) && dtSec > 0.0) {
      var aBase = coerceIn(dtSec / 1800.0, 0.0, 0.05);
      this.f5_1 = this.f5_1 + aBase * (rrBrMin - this.f5_1);
    }
  }
  if (subjectPresent && !motionGated && hrSqi >= 0.4 && isFinite(hrBpm) && (40.0 <= hrBpm ? hrBpm <= 150.0 : false)) {
    if (this.j5_1 <= 0.0) {
      this.j5_1 = hrBpm;
    } else if (dtSec > 0.0) {
      if (this.l5_1 < 90.0) {
        this.l5_1 = this.l5_1 + dtSec;
        this.k5_1 = this.k5_1 + hrBpm * dtSec;
        this.j5_1 = this.k5_1 / this.l5_1;
      } else if (!isRrElevatedNow && !this.z5_1) {
        var aHr = coerceIn(dtSec / 1800.0, 0.0, 0.05);
        this.j5_1 = this.j5_1 + aHr * (hrBpm - this.j5_1);
      }
    }
  }
  if (subjectPresent && !motionGated && isFinite(thermalSwingC) && thermalSwingC > 0.05 && !this.z5_1) {
    if (this.m5_1 <= 0.0) {
      this.m5_1 = thermalSwingC;
    } else if (dtSec > 0.0) {
      if (this.o5_1 < 90.0) {
        this.o5_1 = this.o5_1 + dtSec;
        this.n5_1 = this.n5_1 + thermalSwingC * dtSec;
        this.m5_1 = this.n5_1 / this.o5_1;
      } else {
        var aTh = coerceIn(dtSec / 1800.0, 0.0, 0.05);
        this.m5_1 = this.m5_1 + aTh * (thermalSwingC - this.m5_1);
      }
    }
  }
  if (this.h6_1) {
    this.i6_1 = this.i6_1 + dtSec;
    if (this.i6_1 >= this.j6_1) {
      this.h6_1 = false;
      this.i6_1 = 0.0;
      this.q5_1 = 0.0;
      this.r5_1 = false;
      this.y5_1 = 0.0;
      this.z5_1 = false;
      this.u5_1 = 0.0;
      this.g6_1 = 300.0;
      this.m6_1 = false;
    } else {
      var targetPhase = currentPacerPhase(this, this.i6_1);
      var matched = breathPhase.equals(targetPhase);
      this.m6_1 = matched;
      if (dtSec > 0.0 && !breathPhase.equals(BreathPhase_IDLE_getInstance())) {
        this.l6_1 = this.l6_1 + dtSec;
        if (matched)
          this.k6_1 = this.k6_1 + dtSec;
      }
    }
  } else {
    this.m6_1 = false;
  }
  var snap = buildSnapshot(this);
  if (snap.x3_1.equals(BreakCoachStatus_SUGGESTED_getInstance()) && !this.n6_1.equals(BreakCoachStatus_SUGGESTED_getInstance())) {
    this.o6_1 = this.o6_1 + 1 | 0;
  }
  this.n6_1 = snap.x3_1;
  var finalized = snap.q4_1 === this.o6_1 ? snap : snap.t4(VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, VOID, this.o6_1);
  this.p6_1 = finalized;
  return finalized;
};
protoOf(BreakAdvisorEngine).s6 = function (durationSec) {
  this.f6_1 = coerceIn(durationSec, 60.0, 3600.0);
  var snap = buildSnapshot(this);
  this.n6_1 = snap.x3_1;
  this.p6_1 = snap;
  return snap;
};
protoOf(BreakAdvisorEngine).t6 = function (cooldownSec) {
  this.g6_1 = coerceIn(cooldownSec, 30.0, 3600.0);
  this.q5_1 = 0.0;
  this.r5_1 = false;
  this.y5_1 = 0.0;
  this.z5_1 = false;
  this.u5_1 = 0.0;
  var snap = buildSnapshot(this);
  this.n6_1 = snap.x3_1;
  this.p6_1 = snap;
  return snap;
};
protoOf(BreakAdvisorEngine).u6 = function (durationSec) {
  this.h6_1 = true;
  this.i6_1 = 0.0;
  this.j6_1 = coerceIn(durationSec, 10.0, 300.0);
  this.k6_1 = 0.0;
  this.l6_1 = 0.0;
  this.m6_1 = false;
  this.f6_1 = 0.0;
  this.e6_1 = false;
  var snap = buildSnapshot(this);
  this.n6_1 = snap.x3_1;
  this.p6_1 = snap;
  return snap;
};
protoOf(BreakAdvisorEngine).v6 = function () {
  this.h6_1 = false;
  this.i6_1 = 0.0;
  this.m6_1 = false;
  var tmp = this;
  // Inline function 'kotlin.math.max' call
  var a = this.g6_1;
  tmp.g6_1 = Math.max(a, 60.0);
  var snap = buildSnapshot(this);
  this.n6_1 = snap.x3_1;
  this.p6_1 = snap;
  return snap;
};
protoOf(BreakAdvisorEngine).w6 = function () {
  return serializeSnapshotJson(this, this.p6_1);
};
function BreakCoachStatus_CALIBRATING_getInstance() {
  BreakCoachStatus_initEntries();
  return BreakCoachStatus_CALIBRATING_instance;
}
function BreakCoachStatus_MONITORING_getInstance() {
  BreakCoachStatus_initEntries();
  return BreakCoachStatus_MONITORING_instance;
}
function BreakCoachStatus_SUGGESTED_getInstance() {
  BreakCoachStatus_initEntries();
  return BreakCoachStatus_SUGGESTED_instance;
}
function BreakCoachStatus_PACING_getInstance() {
  BreakCoachStatus_initEntries();
  return BreakCoachStatus_PACING_instance;
}
function BreakCoachStatus_SNOOZED_getInstance() {
  BreakCoachStatus_initEntries();
  return BreakCoachStatus_SNOOZED_instance;
}
function BreakCoachStatus_AWAY_getInstance() {
  BreakCoachStatus_initEntries();
  return BreakCoachStatus_AWAY_instance;
}
function BreakCoachStatus_COOLDOWN_getInstance() {
  BreakCoachStatus_initEntries();
  return BreakCoachStatus_COOLDOWN_instance;
}
function BreakTriggerReason_NONE_getInstance() {
  BreakTriggerReason_initEntries();
  return BreakTriggerReason_NONE_instance;
}
function BreakTriggerReason_SCREEN_APNEA_getInstance() {
  BreakTriggerReason_initEntries();
  return BreakTriggerReason_SCREEN_APNEA_instance;
}
function BreakTriggerReason_ELEVATED_RR_DRIFT_getInstance() {
  BreakTriggerReason_initEntries();
  return BreakTriggerReason_ELEVATED_RR_DRIFT_instance;
}
function BreakTriggerReason_COMBINED_STRAIN_getInstance() {
  BreakTriggerReason_initEntries();
  return BreakTriggerReason_COMBINED_STRAIN_instance;
}
function BreathCounter(invertThermalPolarity, minRefractoryMs) {
  invertThermalPolarity = invertThermalPolarity === VOID ? false : invertThermalPolarity;
  minRefractoryMs = minRefractoryMs === VOID ? 950.0 : minRefractoryMs;
  this.x6_1 = invertThermalPolarity;
  this.y6_1 = minRefractoryMs;
  this.z6_1 = 0;
  this.a7_1 = BreathPhase_IDLE_getInstance();
  this.b7_1 = 0.0;
  this.c7_1 = -Infinity;
  this.d7_1 = -Infinity;
}
protoOf(BreathCounter).e7 = function () {
  this.z6_1 = 0;
  this.a7_1 = BreathPhase_IDLE_getInstance();
  this.b7_1 = 0.0;
  this.c7_1 = -Infinity;
  this.d7_1 = -Infinity;
};
protoOf(BreathCounter).f7 = function (windowStartMs, fs, filtered, minAbsAmp, motionGated) {
  var n = filtered.length;
  if (n < 30 || fs <= 1.0) {
    this.a7_1 = BreathPhase_IDLE_getInstance();
    return Unit_instance;
  }
  var sigStd = SignalFilters_instance.g7(filtered);
  if (!isFinite(sigStd) || sigStd < minAbsAmp || motionGated) {
    this.a7_1 = BreathPhase_IDLE_getInstance();
    return Unit_instance;
  }
  var dtMs = 1000.0 / fs;
  // Inline function 'kotlin.math.min' call
  var b = n / 6 | 0;
  var margin = Math.min(10, b);
  // Inline function 'kotlin.math.max' call
  var scanStart = Math.max(1, margin);
  var tmp0 = scanStart + 1 | 0;
  // Inline function 'kotlin.math.max' call
  var b_0 = n - margin | 0;
  var scanEnd = Math.max(tmp0, b_0);
  var tmp0_0 = minAbsAmp * 0.6;
  // Inline function 'kotlin.math.max' call
  var b_1 = 0.25 * sigStd;
  var thresh = Math.max(tmp0_0, b_1);
  var armed = filtered[scanStart - 1 | 0] < -thresh;
  var inductionVariable = scanStart;
  if (inductionVariable < scanEnd)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var v = filtered[i];
      if (!armed && v < -thresh) {
        armed = true;
      } else if (armed && v > thresh) {
        var crossMs = windowStartMs + i * dtMs;
        if (crossMs > this.c7_1 + this.y6_1) {
          if (isFinite(this.d7_1) && crossMs > this.d7_1 + this.y6_1) {
            var intervalS = (crossMs - this.d7_1) / 1000.0;
            if (0.95 <= intervalS ? intervalS <= 12.0 : false) {
              this.b7_1 = intervalS;
            }
          }
          this.z6_1 = this.z6_1 + 1 | 0;
          this.d7_1 = crossMs;
          this.c7_1 = crossMs;
        }
        armed = false;
      }
    }
     while (inductionVariable < scanEnd);
  // Inline function 'kotlin.math.max' call
  var b_2 = n - 4 | 0;
  var tailEnd = Math.max(1, b_2);
  // Inline function 'kotlin.math.max' call
  var b_3 = tailEnd - 6 | 0;
  var tailStart = Math.max(0, b_3);
  var tailVal = filtered[tailEnd];
  var slope = tailVal - filtered[tailStart];
  var tmp;
  // Inline function 'kotlin.math.abs' call
  if (Math.abs(slope) > 0.03 * sigStd) {
    tmp = slope > 0.0;
  } else {
    tmp = tailVal >= 0.0;
  }
  var rising = tmp;
  var tmp_0 = this;
  var tmp_1;
  if (this.x6_1) {
    tmp_1 = rising ? BreathPhase_EXHALE_getInstance() : BreathPhase_INHALE_getInstance();
  } else {
    tmp_1 = rising ? BreathPhase_INHALE_getInstance() : BreathPhase_EXHALE_getInstance();
  }
  tmp_0.a7_1 = tmp_1;
};
function buildPyramidAndRiesz($this) {
  var inductionVariable = 0;
  var last = $this.k7_1;
  if (inductionVariable < last)
    do {
      var l = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var lw = $this.m7_1[l];
      var lh = $this.n7_1[l];
      var src = $this.o7_1[l];
      var blur = $this.p7_1[l];
      gaussianBlur5x5($this, src, blur, lw, lh);
      var bp = $this.q7_1[l];
      var inductionVariable_0 = 0;
      var last_0 = src.length - 1 | 0;
      if (inductionVariable_0 <= last_0)
        do {
          var i = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          bp[i] = src[i] - blur[i];
        }
         while (inductionVariable_0 <= last_0);
      verticalRiesz5Tap($this, bp, $this.s7_1[l], lw, lh);
      if ((l + 1 | 0) < $this.k7_1) {
        downsample2x($this, blur, $this.o7_1[l + 1 | 0], lw, lh, $this.m7_1[l + 1 | 0], $this.n7_1[l + 1 | 0]);
      }
    }
     while (inductionVariable < last);
}
function swapCurrentToPrev($this) {
  var inductionVariable = 0;
  var last = $this.k7_1;
  if (inductionVariable < last)
    do {
      var l = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var tmp0 = $this.q7_1[l];
      // Inline function 'kotlin.collections.copyInto' call
      var destination = $this.r7_1[l];
      var endIndex = tmp0.length;
      // Inline function 'kotlin.js.unsafeCast' call
      // Inline function 'kotlin.js.asDynamic' call
      var tmp = tmp0;
      // Inline function 'kotlin.js.unsafeCast' call
      // Inline function 'kotlin.js.asDynamic' call
      arrayCopy(tmp, destination, 0, 0, endIndex);
      var tmp0_0 = $this.s7_1[l];
      // Inline function 'kotlin.collections.copyInto' call
      var destination_0 = $this.t7_1[l];
      var endIndex_0 = tmp0_0.length;
      // Inline function 'kotlin.js.unsafeCast' call
      // Inline function 'kotlin.js.asDynamic' call
      var tmp_0 = tmp0_0;
      // Inline function 'kotlin.js.unsafeCast' call
      // Inline function 'kotlin.js.asDynamic' call
      arrayCopy(tmp_0, destination_0, 0, 0, endIndex_0);
    }
     while (inductionVariable < last);
}
function gaussianBlur5x5($this, src, dst, w, h) {
  var tmp = new Float32Array(imul(w, h));
  var inductionVariable = 0;
  if (inductionVariable < h)
    do {
      var y = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var off = imul(y, w);
      var inductionVariable_0 = 0;
      if (inductionVariable_0 < w)
        do {
          var x = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          // Inline function 'kotlin.math.max' call
          var b = x - 2 | 0;
          var xm2 = Math.max(0, b);
          // Inline function 'kotlin.math.max' call
          var b_0 = x - 1 | 0;
          var xm1 = Math.max(0, b_0);
          var tmp0 = w - 1 | 0;
          // Inline function 'kotlin.math.min' call
          var b_1 = x + 1 | 0;
          var xp1 = Math.min(tmp0, b_1);
          var tmp0_0 = w - 1 | 0;
          // Inline function 'kotlin.math.min' call
          var b_2 = x + 2 | 0;
          var xp2 = Math.min(tmp0_0, b_2);
          tmp[off + x | 0] = (src[off + xm2 | 0] + 4.0 * src[off + xm1 | 0] + 6.0 * src[off + x | 0] + 4.0 * src[off + xp1 | 0] + src[off + xp2 | 0]) * 0.0625;
        }
         while (inductionVariable_0 < w);
    }
     while (inductionVariable < h);
  var inductionVariable_1 = 0;
  if (inductionVariable_1 < h)
    do {
      var y_0 = inductionVariable_1;
      inductionVariable_1 = inductionVariable_1 + 1 | 0;
      // Inline function 'kotlin.math.max' call
      var b_3 = y_0 - 2 | 0;
      var tmp$ret$4 = Math.max(0, b_3);
      var ym2 = imul(tmp$ret$4, w);
      // Inline function 'kotlin.math.max' call
      var b_4 = y_0 - 1 | 0;
      var tmp$ret$5 = Math.max(0, b_4);
      var ym1 = imul(tmp$ret$5, w);
      var y0 = imul(y_0, w);
      var tmp0_1 = h - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_5 = y_0 + 1 | 0;
      var tmp$ret$6 = Math.min(tmp0_1, b_5);
      var yp1 = imul(tmp$ret$6, w);
      var tmp0_2 = h - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_6 = y_0 + 2 | 0;
      var tmp$ret$7 = Math.min(tmp0_2, b_6);
      var yp2 = imul(tmp$ret$7, w);
      var inductionVariable_2 = 0;
      if (inductionVariable_2 < w)
        do {
          var x_0 = inductionVariable_2;
          inductionVariable_2 = inductionVariable_2 + 1 | 0;
          dst[y0 + x_0 | 0] = (tmp[ym2 + x_0 | 0] + 4.0 * tmp[ym1 + x_0 | 0] + 6.0 * tmp[y0 + x_0 | 0] + 4.0 * tmp[yp1 + x_0 | 0] + tmp[yp2 + x_0 | 0]) * 0.0625;
        }
         while (inductionVariable_2 < w);
    }
     while (inductionVariable_1 < h);
}
function verticalRiesz5Tap($this, bp, dstR2, w, h) {
  var inductionVariable = 0;
  if (inductionVariable < h)
    do {
      var y = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      // Inline function 'kotlin.math.max' call
      var b = y - 2 | 0;
      var tmp$ret$0 = Math.max(0, b);
      var ym2 = imul(tmp$ret$0, w);
      // Inline function 'kotlin.math.max' call
      var b_0 = y - 1 | 0;
      var tmp$ret$1 = Math.max(0, b_0);
      var ym1 = imul(tmp$ret$1, w);
      var y0 = imul(y, w);
      var tmp0 = h - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_1 = y + 1 | 0;
      var tmp$ret$2 = Math.min(tmp0, b_1);
      var yp1 = imul(tmp$ret$2, w);
      var tmp0_0 = h - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_2 = y + 2 | 0;
      var tmp$ret$3 = Math.min(tmp0_0, b_2);
      var yp2 = imul(tmp$ret$3, w);
      var inductionVariable_0 = 0;
      if (inductionVariable_0 < w)
        do {
          var x = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          var d1 = bp[yp1 + x | 0] - bp[ym1 + x | 0];
          var d2 = bp[yp2 + x | 0] - bp[ym2 + x | 0];
          dstR2[y0 + x | 0] = 0.5 * d1 + 0.14 * d2;
        }
         while (inductionVariable_0 < w);
    }
     while (inductionVariable < h);
}
function downsample2x($this, src, dst, sw, sh, dw, dh) {
  var inductionVariable = 0;
  if (inductionVariable < dh)
    do {
      var y = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var tmp0 = sh - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b = imul(y, 2);
      var tmp$ret$0 = Math.min(tmp0, b);
      var sy = imul(tmp$ret$0, sw);
      var dy = imul(y, dw);
      var inductionVariable_0 = 0;
      if (inductionVariable_0 < dw)
        do {
          var x = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          var tmp0_0 = sw - 1 | 0;
          // Inline function 'kotlin.math.min' call
          var b_0 = imul(x, 2);
          var sx = Math.min(tmp0_0, b_0);
          dst[dy + x | 0] = src[sy + sx | 0];
        }
         while (inductionVariable_0 < dw);
    }
     while (inductionVariable < dh);
}
function estimateZeroCrossingRr($this, x, fs) {
  if (x.length < 30)
    return null;
  var threshold = 0.12 * SignalFilters_instance.g7(x);
  var lastUpIdx = -1;
  var firstUpIdx = -1;
  var crossings = 0;
  var armed = x[0] < -threshold;
  var inductionVariable = 1;
  var last = x.length;
  if (inductionVariable < last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (!armed && x[i] < -threshold) {
        armed = true;
      } else if (armed && x[i] > threshold) {
        if (firstUpIdx < 0)
          firstUpIdx = i;
        lastUpIdx = i;
        crossings = crossings + 1 | 0;
        armed = false;
      }
    }
     while (inductionVariable < last);
  if (crossings < 2 || lastUpIdx <= firstUpIdx)
    return null;
  var spanSec = (lastUpIdx - firstUpIdx | 0) / fs;
  return 60.0 * (crossings - 1 | 0) / spanSec;
}
function EulerianRespRateEngine(width, height) {
  width = width === VOID ? 80 : width;
  height = height === VOID ? 96 : height;
  this.h7_1 = width;
  this.i7_1 = height;
  this.j7_1 = new TimeSeriesResampler(5, 45.0);
  this.k7_1 = 3;
  this.l7_1 = false;
  this.m7_1 = new Int32Array(this.k7_1);
  this.n7_1 = new Int32Array(this.k7_1);
  this.u7_1 = 0;
  this.v7_1 = 0;
  this.w7_1 = false;
  this.x7_1 = false;
  this.y7_1 = new BreathCounter(false);
  var w = this.h7_1;
  var h = this.i7_1;
  var inductionVariable = 0;
  var last = this.k7_1;
  if (inductionVariable < last)
    do {
      var l = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      // Inline function 'kotlin.math.max' call
      var b = w;
      var tmp$ret$0 = Math.max(4, b);
      this.m7_1[l] = tmp$ret$0;
      // Inline function 'kotlin.math.max' call
      var b_0 = h;
      var tmp$ret$1 = Math.max(4, b_0);
      this.n7_1[l] = tmp$ret$1;
      // Inline function 'kotlin.math.max' call
      var b_1 = w / 2 | 0;
      w = Math.max(4, b_1);
      // Inline function 'kotlin.math.max' call
      var b_2 = h / 2 | 0;
      h = Math.max(4, b_2);
    }
     while (inductionVariable < last);
  var tmp = this;
  var tmp_0 = 0;
  var tmp_1 = this.k7_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_2 = Array(tmp_1);
  while (tmp_0 < tmp_1) {
    var tmp_3 = tmp_0;
    tmp_2[tmp_3] = new Float32Array(imul(this.m7_1[tmp_3], this.n7_1[tmp_3]));
    tmp_0 = tmp_0 + 1 | 0;
  }
  tmp.o7_1 = tmp_2;
  var tmp_4 = this;
  var tmp_5 = 0;
  var tmp_6 = this.k7_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_7 = Array(tmp_6);
  while (tmp_5 < tmp_6) {
    var tmp_8 = tmp_5;
    tmp_7[tmp_8] = new Float32Array(imul(this.m7_1[tmp_8], this.n7_1[tmp_8]));
    tmp_5 = tmp_5 + 1 | 0;
  }
  tmp_4.p7_1 = tmp_7;
  var tmp_9 = this;
  var tmp_10 = 0;
  var tmp_11 = this.k7_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_12 = Array(tmp_11);
  while (tmp_10 < tmp_11) {
    var tmp_13 = tmp_10;
    tmp_12[tmp_13] = new Float32Array(imul(this.m7_1[tmp_13], this.n7_1[tmp_13]));
    tmp_10 = tmp_10 + 1 | 0;
  }
  tmp_9.q7_1 = tmp_12;
  var tmp_14 = this;
  var tmp_15 = 0;
  var tmp_16 = this.k7_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_17 = Array(tmp_16);
  while (tmp_15 < tmp_16) {
    var tmp_18 = tmp_15;
    tmp_17[tmp_18] = new Float32Array(imul(this.m7_1[tmp_18], this.n7_1[tmp_18]));
    tmp_15 = tmp_15 + 1 | 0;
  }
  tmp_14.r7_1 = tmp_17;
  var tmp_19 = this;
  var tmp_20 = 0;
  var tmp_21 = this.k7_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_22 = Array(tmp_21);
  while (tmp_20 < tmp_21) {
    var tmp_23 = tmp_20;
    tmp_22[tmp_23] = new Float32Array(imul(this.m7_1[tmp_23], this.n7_1[tmp_23]));
    tmp_20 = tmp_20 + 1 | 0;
  }
  tmp_19.s7_1 = tmp_22;
  var tmp_24 = this;
  var tmp_25 = 0;
  var tmp_26 = this.k7_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_27 = Array(tmp_26);
  while (tmp_25 < tmp_26) {
    var tmp_28 = tmp_25;
    tmp_27[tmp_28] = new Float32Array(imul(this.m7_1[tmp_28], this.n7_1[tmp_28]));
    tmp_25 = tmp_25 + 1 | 0;
  }
  tmp_24.t7_1 = tmp_27;
}
protoOf(EulerianRespRateEngine).e7 = function () {
  this.j7_1.o1();
  this.l7_1 = false;
  this.u7_1 = 0;
  this.v7_1 = 0;
  this.w7_1 = false;
  this.x7_1 = false;
  this.y7_1.e7();
};
protoOf(EulerianRespRateEngine).e8 = function () {
  return this.j7_1.e8();
};
protoOf(EulerianRespRateEngine).f8 = function (timestampMs, luma, boxDyPatchPx, motionGated) {
  var expected = imul(this.h7_1, this.i7_1);
  if (!(luma.length === expected))
    return false;
  // Inline function 'kotlin.collections.copyInto' call
  var destination = this.o7_1[0];
  var endIndex = luma.length;
  // Inline function 'kotlin.js.unsafeCast' call
  // Inline function 'kotlin.js.asDynamic' call
  var tmp = luma;
  // Inline function 'kotlin.js.unsafeCast' call
  // Inline function 'kotlin.js.asDynamic' call
  arrayCopy(tmp, destination, 0, 0, endIndex);
  buildPyramidAndRiesz(this);
  this.x7_1 = motionGated;
  if (!this.l7_1) {
    swapCurrentToPrev(this);
    this.l7_1 = true;
    return this.j7_1.g8(timestampMs, new Float64Array(5));
  }
  if (motionGated) {
    swapCurrentToPrev(this);
    this.u7_1 = this.u7_1 + 1 | 0;
    this.v7_1 = this.v7_1 + 1 | 0;
    this.w7_1 = true;
    return this.j7_1.g8(timestampMs, new Float64Array(5));
  }
  var regionFlowSum = new Float64Array(5);
  var regionWeightSum = new Float64Array(5);
  var inductionVariable = 0;
  var last = this.k7_1;
  if (inductionVariable < last)
    do {
      var l = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var lw = this.m7_1[l];
      var lh = this.n7_1[l];
      var halfW = lw / 2 | 0;
      var halfH = lh / 2 | 0;
      var scaleFactor = 1 << l;
      var cBp = this.q7_1[l];
      var pBp = this.r7_1[l];
      var cR2 = this.s7_1[l];
      var pR2 = this.t7_1[l];
      var inductionVariable_0 = 2;
      var last_0 = lh - 2 | 0;
      if (inductionVariable_0 < last_0)
        do {
          var y = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          var isBottom = y >= halfH;
          var rowOff = imul(y, lw);
          var inductionVariable_1 = 2;
          var last_1 = lw - 2 | 0;
          if (inductionVariable_1 < last_1)
            $l$loop: do {
              var x = inductionVariable_1;
              inductionVariable_1 = inductionVariable_1 + 1 | 0;
              var idx = rowOff + x | 0;
              var i0 = pBp[idx];
              var r0 = pR2[idx];
              var i1 = cBp[idx];
              var r1 = cR2[idx];
              var ampSq = i0 * i0 + r0 * r0;
              if (ampSq < 1.0E-5)
                continue $l$loop;
              var cross = i0 * r1 - r0 * i1;
              var dot = i0 * i1 + r0 * r1;
              // Inline function 'kotlin.math.atan2' call
              var dPhase = Math.atan2(cross, dot);
              var flow = -scaleFactor * dPhase;
              var weight = ampSq;
              regionFlowSum[0] = regionFlowSum[0] + weight * flow;
              regionWeightSum[0] = regionWeightSum[0] + weight;
              var qIdx = x < halfW && !isBottom ? 1 : x >= halfW && !isBottom ? 2 : x < halfW && isBottom ? 3 : 4;
              regionFlowSum[qIdx] = regionFlowSum[qIdx] + weight * flow;
              regionWeightSum[qIdx] = regionWeightSum[qIdx] + weight;
            }
             while (inductionVariable_1 < last_1);
        }
         while (inductionVariable_0 < last_0);
    }
     while (inductionVariable < last);
  var flows = new Float64Array(5);
  var boxComp = boxDyPatchPx * 0.55;
  var inductionVariable_2 = 0;
  if (inductionVariable_2 < 5)
    do {
      var r = inductionVariable_2;
      inductionVariable_2 = inductionVariable_2 + 1 | 0;
      var tmp_0;
      if (regionWeightSum[r] > 1.0E-7) {
        tmp_0 = regionFlowSum[r] / regionWeightSum[r] + boxComp;
      } else {
        tmp_0 = 0.0;
      }
      flows[r] = tmp_0;
    }
     while (inductionVariable_2 < 5);
  var tmp_1 = this;
  // Inline function 'kotlin.math.abs' call
  var x_0 = flows[0];
  tmp_1.w7_1 = Math.abs(x_0) > 1.8;
  if (this.w7_1) {
    this.v7_1 = this.v7_1 + 1 | 0;
    var inductionVariable_3 = 0;
    if (inductionVariable_3 < 5)
      do {
        var r_0 = inductionVariable_3;
        inductionVariable_3 = inductionVariable_3 + 1 | 0;
        flows[r_0] = coerceIn(flows[r_0], -0.4, 0.4);
      }
       while (inductionVariable_3 < 5);
  }
  swapCurrentToPrev(this);
  this.u7_1 = this.u7_1 + 1 | 0;
  return this.j7_1.g8(timestampMs, flows);
};
protoOf(EulerianRespRateEngine).h8 = function (targetDurationSec) {
  var elapsed = this.j7_1.e8();
  var fps = this.j7_1.i8();
  var tmp0_elvis_lhs = this.j7_1.j8(30.0, targetDurationSec);
  var tmp;
  if (tmp0_elvis_lhs == null) {
    var tmp_0 = -20.0;
    var tmp_1 = SignalQualityLevel_POOR_getInstance();
    var tmp_2 = this.w7_1;
    var tmp_3 = VitalStatus_STABILIZING_getInstance();
    var tmp_4 = new Float32Array(0);
    var tmp_5 = new Float32Array(0);
    var tmp_6 = 0;
    // Inline function 'kotlin.arrayOfNulls' call
    var tmp_7 = Array(5);
    while (tmp_6 < 5) {
      tmp_7[tmp_6] = new Float32Array(0);
      tmp_6 = tmp_6 + 1 | 0;
    }
    return new RespRateEstimate(0.0, tmp_0, 0.0, tmp_1, fps, tmp_2, false, tmp_3, tmp_4, tmp_5, tmp_7);
  } else {
    tmp = tmp0_elvis_lhs;
  }
  var resampled = tmp;
  var fs = 30.0;
  var n = resampled.l8_1;
  var minSamples = numberToInt(8.0 * fs);
  if (n < minSamples) {
    var tmp_8 = 0;
    // Inline function 'kotlin.arrayOfNulls' call
    var tmp_9 = Array(5);
    while (tmp_8 < 5) {
      var tmp_10 = tmp_8;
      tmp_9[tmp_10] = SignalFilters_instance.q8(SignalFilters_instance.p8(resampled.k8_1[tmp_10]));
      tmp_8 = tmp_8 + 1 | 0;
    }
    var previewWaves = tmp_9;
    return new RespRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.n8_1, this.w7_1, false, VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), previewWaves);
  }
  var tmp_11 = 0;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_12 = Array(5);
  while (tmp_11 < 5) {
    tmp_12[tmp_11] = new Float64Array(n);
    tmp_11 = tmp_11 + 1 | 0;
  }
  var filteredRegions = tmp_12;
  var ensembledPower = null;
  var df = 1.0;
  var inductionVariable = 0;
  if (inductionVariable < 5)
    do {
      var r = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var detrended = SignalFilters_instance.p8(resampled.k8_1[r]);
      var clamped = SignalFilters_instance.r8(detrended, 3.0, 15);
      var filtered = SignalFilters_instance.s8(clamped, fs, 0.1, 1.0);
      filteredRegions[r] = filtered;
      var p = SignalFilters_instance.t8(filtered, 4096);
      var existing = ensembledPower;
      if (existing == null) {
        // Inline function 'kotlin.collections.copyOf' call
        // Inline function 'kotlin.js.asDynamic' call
        ensembledPower = p.slice();
        var fftSize = imul(p.length - 1 | 0, 2);
        df = fs / fftSize;
      } else {
        var inductionVariable_0 = 0;
        var last = p.length - 1 | 0;
        if (inductionVariable_0 <= last)
          do {
            var k = inductionVariable_0;
            inductionVariable_0 = inductionVariable_0 + 1 | 0;
            existing[k] = existing[k] + p[k];
          }
           while (inductionVariable_0 <= last);
      }
    }
     while (inductionVariable < 5);
  var ensPwr = ensureNotNull(ensembledPower);
  var fullStd = SignalFilters_instance.g7(filteredRegions[0]);
  var tmp_13 = 0;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_14 = Array(5);
  while (tmp_13 < 5) {
    var tmp_15 = tmp_13;
    tmp_14[tmp_15] = SignalFilters_instance.q8(filteredRegions[tmp_15]);
    tmp_13 = tmp_13 + 1 | 0;
  }
  var previewWaves_0 = tmp_14;
  if (fullStd < 1.0E-5) {
    return new RespRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.n8_1, this.w7_1, false, VitalStatus_LOW_QUALITY_getInstance(), new Float32Array(0), new Float32Array(0), previewWaves_0, this.y7_1.z6_1, BreathPhase_IDLE_getInstance(), this.y7_1.b7_1);
  }
  this.y7_1.f7(resampled.o8_1, fs, filteredRegions[0], 0.008, this.x7_1);
  // Inline function 'kotlin.math.max' call
  var b = numberToInt(0.1 / df);
  var kMin = Math.max(1, b);
  var tmp0 = ensPwr.length - 1 | 0;
  // Inline function 'kotlin.math.min' call
  var b_0 = numberToInt(1.0 / df);
  var kMax = Math.min(tmp0, b_0);
  var bestBin = kMin;
  var bestVal = -1.0;
  var inductionVariable_1 = kMin;
  if (inductionVariable_1 <= kMax)
    do {
      var k_0 = inductionVariable_1;
      inductionVariable_1 = inductionVariable_1 + 1 | 0;
      if (ensPwr[k_0] > bestVal) {
        bestVal = ensPwr[k_0];
        bestBin = k_0;
      }
    }
     while (!(k_0 === kMax));
  var peakHz = coerceIn(SignalFilters_instance.u8(ensPwr, bestBin, df), 0.1, 1.0);
  var fftBrPerMin = peakHz * 60.0;
  var snrRes = SignalFilters_instance.v8(ensPwr, df, peakHz, 0.1, 1.0, 0.06, false);
  var finalRr = fftBrPerMin;
  var usedZc = false;
  if (snrRes.w8_1 < -4.0) {
    var zcRr = estimateZeroCrossingRr(this, filteredRegions[0], fs);
    var tmp_16;
    if (!(zcRr == null)) {
      tmp_16 = 6.0 <= zcRr ? zcRr <= 60.0 : false;
    } else {
      tmp_16 = false;
    }
    if (tmp_16) {
      finalRr = zcRr;
      usedZc = true;
    }
  }
  var _destruct__k2r9zo = SignalFilters_instance.y8(ensPwr, df, 0.1, 1.0);
  var specHz = _destruct__k2r9zo.m3();
  var specPwr = _destruct__k2r9zo.n3();
  var tmp_17;
  var tmp_18 = this.v7_1;
  // Inline function 'kotlin.math.max' call
  var b_1 = this.u7_1 / 8 | 0;
  if (tmp_18 > Math.max(3, b_1)) {
    tmp_17 = 0.75;
  } else {
    tmp_17 = 1.0;
  }
  var rigidPenalty = tmp_17;
  var sqi = coerceIn(snrRes.x8_1 * rigidPenalty, 0.0, 1.0);
  var status = sqi < 0.25 && elapsed >= 12.0 ? VitalStatus_LOW_QUALITY_getInstance() : elapsed >= targetDurationSec ? VitalStatus_COMPLETE_getInstance() : VitalStatus_MEASURING_getInstance();
  return new RespRateEstimate(finalRr, snrRes.w8_1, sqi, qualityFromSqi(sqi), resampled.n8_1, this.w7_1, usedZc, status, specHz, specPwr, previewWaves_0, this.y7_1.z6_1, this.y7_1.a7_1, this.y7_1.b7_1);
};
function ProfileMatchResult(profileId, score, margin) {
  this.z8_1 = profileId;
  this.a9_1 = score;
  this.b9_1 = margin;
}
protoOf(ProfileMatchResult).toString = function () {
  return 'ProfileMatchResult(profileId=' + this.z8_1 + ', score=' + this.a9_1 + ', margin=' + this.b9_1 + ')';
};
function FaceProfileMatcher() {
  this.c9_1 = 32;
  this.d9_1 = 4;
  this.e9_1 = 6;
  this.f9_1 = 96;
}
protoOf(FaceProfileMatcher).g9 = function (rgb32x32) {
  var pxCount = 1024;
  var out = new Float32Array(96);
  if (rgb32x32.length < imul(pxCount, 3))
    return out;
  var yArr = new Float64Array(pxCount);
  var cbArr = new Float64Array(pxCount);
  var crArr = new Float64Array(pxCount);
  var ySum = 0.0;
  var cbSum = 0.0;
  var crSum = 0.0;
  var inductionVariable = 0;
  if (inductionVariable < pxCount)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var base = imul(i, 3);
      var r = coerceIn(rgb32x32[base], 0.0, 255.0);
      var g = coerceIn(rgb32x32[base + 1 | 0], 0.0, 255.0);
      var b = coerceIn(rgb32x32[base + 2 | 0], 0.0, 255.0);
      var y = 0.299 * r + 0.587 * g + 0.114 * b;
      var cb = -0.168736 * r - 0.331264 * g + 0.5 * b;
      var cr = 0.5 * r - 0.418688 * g - 0.081312 * b;
      yArr[i] = y;
      cbArr[i] = cb;
      crArr[i] = cr;
      ySum = ySum + y;
      cbSum = cbSum + cb;
      crSum = crSum + cr;
    }
     while (inductionVariable < pxCount);
  var yMean = ySum / pxCount;
  var cbMean = cbSum / pxCount;
  var crMean = crSum / pxCount;
  var yVar = 0.0;
  var cVar = 0.0;
  var inductionVariable_0 = 0;
  if (inductionVariable_0 < pxCount)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      var dy = yArr[i_0] - yMean;
      var dcb = cbArr[i_0] - cbMean;
      var dcr = crArr[i_0] - crMean;
      yVar = yVar + dy * dy;
      cVar = cVar + (dcb * dcb + dcr * dcr);
    }
     while (inductionVariable_0 < pxCount);
  // Inline function 'kotlin.math.sqrt' call
  var x = yVar / pxCount;
  // Inline function 'kotlin.math.max' call
  var b_0 = Math.sqrt(x);
  var yStd = Math.max(6.0, b_0);
  // Inline function 'kotlin.math.sqrt' call
  var x_0 = cVar / (2.0 * pxCount);
  // Inline function 'kotlin.math.max' call
  var b_1 = Math.sqrt(x_0);
  var cStd = Math.max(4.0, b_1);
  var inductionVariable_1 = 0;
  if (inductionVariable_1 < pxCount)
    do {
      var i_1 = inductionVariable_1;
      inductionVariable_1 = inductionVariable_1 + 1 | 0;
      yArr[i_1] = (yArr[i_1] - yMean) / yStd;
      cbArr[i_1] = (cbArr[i_1] - cbMean) / cStd;
      crArr[i_1] = (crArr[i_1] - crMean) / cStd;
    }
     while (inductionVariable_1 < pxCount);
  var cellSz = 8;
  var cellPx = imul(cellSz, cellSz);
  var inductionVariable_2 = 0;
  if (inductionVariable_2 < 4)
    do {
      var cy = inductionVariable_2;
      inductionVariable_2 = inductionVariable_2 + 1 | 0;
      var inductionVariable_3 = 0;
      if (inductionVariable_3 < 4)
        do {
          var cx = inductionVariable_3;
          inductionVariable_3 = inductionVariable_3 + 1 | 0;
          var sY = 0.0;
          var sY2 = 0.0;
          var sCb = 0.0;
          var sCr = 0.0;
          var sGx = 0.0;
          var sGy = 0.0;
          var y0 = imul(cy, cellSz);
          var x0 = imul(cx, cellSz);
          var inductionVariable_4 = 0;
          if (inductionVariable_4 < cellSz)
            do {
              var dy_0 = inductionVariable_4;
              inductionVariable_4 = inductionVariable_4 + 1 | 0;
              var py = y0 + dy_0 | 0;
              // Inline function 'kotlin.math.max' call
              var b_2 = py - 1 | 0;
              var pym = Math.max(0, b_2);
              var pyp = (py + 1 | 0) < 32 ? py + 1 | 0 : 31;
              var inductionVariable_5 = 0;
              if (inductionVariable_5 < cellSz)
                do {
                  var dx = inductionVariable_5;
                  inductionVariable_5 = inductionVariable_5 + 1 | 0;
                  var px = x0 + dx | 0;
                  // Inline function 'kotlin.math.max' call
                  var b_3 = px - 1 | 0;
                  var pxm = Math.max(0, b_3);
                  var pxp = (px + 1 | 0) < 32 ? px + 1 | 0 : 31;
                  var idx = imul(py, 32) + px | 0;
                  var yv = yArr[idx];
                  sY = sY + yv;
                  sY2 = sY2 + yv * yv;
                  sCb = sCb + cbArr[idx];
                  sCr = sCr + crArr[idx];
                  var tmp = sGx;
                  // Inline function 'kotlin.math.abs' call
                  var x_1 = yArr[imul(py, 32) + pxp | 0] - yArr[imul(py, 32) + pxm | 0];
                  sGx = tmp + Math.abs(x_1) * 0.5;
                  var tmp_0 = sGy;
                  // Inline function 'kotlin.math.abs' call
                  var x_2 = yArr[imul(pyp, 32) + px | 0] - yArr[imul(pym, 32) + px | 0];
                  sGy = tmp_0 + Math.abs(x_2) * 0.5;
                }
                 while (inductionVariable_5 < cellSz);
            }
             while (inductionVariable_4 < cellSz);
          var mY = sY / cellPx;
          // Inline function 'kotlin.math.max' call
          var b_4 = sY2 / cellPx - mY * mY;
          var vY = Math.max(0.0, b_4);
          var outIdx = imul(imul(cy, 4) + cx | 0, 6);
          out[outIdx] = mY;
          var tmp_1 = outIdx + 1 | 0;
          // Inline function 'kotlin.math.sqrt' call
          out[tmp_1] = Math.sqrt(vY);
          out[outIdx + 2 | 0] = sCb / cellPx;
          out[outIdx + 3 | 0] = sCr / cellPx;
          out[outIdx + 4 | 0] = sGx / cellPx;
          out[outIdx + 5 | 0] = sGy / cellPx;
        }
         while (inductionVariable_3 < 4);
    }
     while (inductionVariable_2 < 4);
  var norm2 = 0.0;
  var inductionVariable_6 = 0;
  var last = out.length;
  while (inductionVariable_6 < last) {
    var v = out[inductionVariable_6];
    inductionVariable_6 = inductionVariable_6 + 1 | 0;
    norm2 = norm2 + v * v;
  }
  var tmp_2;
  if (norm2 > 1.0E-12) {
    // Inline function 'kotlin.math.sqrt' call
    var x_3 = norm2;
    tmp_2 = 1.0 / Math.sqrt(x_3);
  } else {
    tmp_2 = 0.0;
  }
  var invNorm = tmp_2;
  if (invNorm > 0.0) {
    var inductionVariable_7 = 0;
    var last_0 = out.length - 1 | 0;
    if (inductionVariable_7 <= last_0)
      do {
        var i_2 = inductionVariable_7;
        inductionVariable_7 = inductionVariable_7 + 1 | 0;
        out[i_2] = out[i_2] * invNorm;
      }
       while (inductionVariable_7 <= last_0);
  }
  return out;
};
protoOf(FaceProfileMatcher).h9 = function (rgb32Latin1) {
  var expected = 3072;
  var floats = new Float32Array(expected);
  var limit = rgb32Latin1.length < expected ? rgb32Latin1.length : expected;
  var inductionVariable = 0;
  if (inductionVariable < limit)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      // Inline function 'kotlin.code' call
      var this_0 = charCodeAt(rgb32Latin1, i);
      floats[i] = Char__toInt_impl_vasixd(this_0) & 255;
    }
     while (inductionVariable < limit);
  return this.g9(floats);
};
protoOf(FaceProfileMatcher).i9 = function (a, b) {
  if (!(a.length === 96) || !(b.length === 96))
    return 0.0;
  var dot = 0.0;
  var na = 0.0;
  var nb = 0.0;
  var inductionVariable = 0;
  if (inductionVariable < 96)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var av = a[i];
      var bv = b[i];
      dot = dot + av * bv;
      na = na + av * av;
      nb = nb + bv * bv;
    }
     while (inductionVariable < 96);
  // Inline function 'kotlin.math.sqrt' call
  var x = na * nb;
  var denom = Math.sqrt(x);
  return denom > 1.0E-12 ? coerceIn(dot / denom, -1.0, 1.0) : 0.0;
};
protoOf(FaceProfileMatcher).j9 = function (desc) {
  var sb = StringBuilder_init_$Create$(imul(desc.length, 7));
  var inductionVariable = 0;
  var last = desc.length - 1 | 0;
  if (inductionVariable <= last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (i > 0) {
        sb.x1(_Char___init__impl__6a9atx(44));
      }
      var scaled = roundToLong(desc[i] * 10000.0);
      var neg = compare(scaled, new Long(0, 0)) < 0;
      var a = neg ? negate(scaled) : scaled;
      // Inline function 'kotlin.Long.div' call
      var whole = divide(a, fromInt(10000));
      // Inline function 'kotlin.Long.rem' call
      var frac = modulo(a, fromInt(10000));
      if (neg) {
        sb.x1(_Char___init__impl__6a9atx(45));
      }
      sb.b2(whole).x1(_Char___init__impl__6a9atx(46));
      if (compare(frac, new Long(10, 0)) < 0) {
        sb.a2('000');
      } else if (compare(frac, new Long(100, 0)) < 0) {
        sb.a2('00');
      } else if (compare(frac, new Long(1000, 0)) < 0) {
        sb.x1(_Char___init__impl__6a9atx(48));
      }
      sb.b2(frac);
    }
     while (inductionVariable <= last);
  return sb.toString();
};
protoOf(FaceProfileMatcher).k9 = function (csv) {
  if (isBlank(csv))
    return new Float32Array(0);
  var parts = split(csv, charArrayOf([_Char___init__impl__6a9atx(44)]));
  if (!(parts.m() === 96))
    return new Float32Array(0);
  var out = new Float32Array(96);
  var inductionVariable = 0;
  var last = parts.m() - 1 | 0;
  if (inductionVariable <= last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      // Inline function 'kotlin.text.trim' call
      var this_0 = parts.i(i);
      // Inline function 'kotlin.text.toFloatOrNull' call
      var this_1 = toString(trim(isCharSequence(this_0) ? this_0 : THROW_CCE()));
      // Inline function 'kotlin.js.unsafeCast' call
      // Inline function 'kotlin.js.asDynamic' call
      var tmp0_elvis_lhs = toDoubleOrNull(this_1);
      var tmp;
      if (tmp0_elvis_lhs == null) {
        return new Float32Array(0);
      } else {
        tmp = tmp0_elvis_lhs;
      }
      out[i] = tmp;
    }
     while (inductionVariable <= last);
  return out;
};
protoOf(FaceProfileMatcher).l9 = function (query, candidates, minScore, minMargin) {
  if (!(query.length === 96) || candidates.h())
    return null;
  var bestId = null;
  var bestScore = -1.0;
  var secondScore = -1.0;
  var _iterator__ex2g4s = candidates.e();
  $l$loop: while (_iterator__ex2g4s.f()) {
    var _destruct__k2r9zo = _iterator__ex2g4s.g();
    var id = _destruct__k2r9zo.m3();
    var cand = _destruct__k2r9zo.n3();
    if (!(cand.length === 96))
      continue $l$loop;
    var s = this.i9(query, cand);
    if (s > bestScore) {
      secondScore = bestScore;
      bestScore = s;
      bestId = id;
    } else if (s > secondScore) {
      secondScore = s;
    }
  }
  var tmp0_elvis_lhs = bestId;
  var tmp;
  if (tmp0_elvis_lhs == null) {
    return null;
  } else {
    tmp = tmp0_elvis_lhs;
  }
  var winner = tmp;
  if (secondScore < -0.5) {
    var tmp_0;
    var tmp_1 = bestScore;
    // Inline function 'kotlin.math.max' call
    if (tmp_1 >= Math.max(0.8, minScore)) {
      tmp_0 = new ProfileMatchResult(winner, bestScore, bestScore);
    } else {
      tmp_0 = null;
    }
    return tmp_0;
  }
  var margin = bestScore - secondScore;
  var tmp_2;
  if (bestScore >= minScore && margin >= minMargin) {
    tmp_2 = new ProfileMatchResult(winner, bestScore, margin);
  } else {
    tmp_2 = null;
  }
  return tmp_2;
};
protoOf(FaceProfileMatcher).m9 = function (query, candidates, minScore, minMargin, $super) {
  minScore = minScore === VOID ? 0.78 : minScore;
  minMargin = minMargin === VOID ? 0.04 : minMargin;
  return $super === VOID ? this.l9(query, candidates, minScore, minMargin) : $super.l9.call(this, query, candidates, minScore, minMargin);
};
var FaceProfileMatcher_instance;
function FaceProfileMatcher_getInstance() {
  return FaceProfileMatcher_instance;
}
function HeadPose(yawDeg, pitchDeg, rollDeg, angularSpeedDegPerSec, motionGated, activeCheek, source) {
  angularSpeedDegPerSec = angularSpeedDegPerSec === VOID ? 0.0 : angularSpeedDegPerSec;
  motionGated = motionGated === VOID ? false : motionGated;
  activeCheek = activeCheek === VOID ? 'BOTH' : activeCheek;
  source = source === VOID ? 'mediapipe' : source;
  this.n9_1 = yawDeg;
  this.o9_1 = pitchDeg;
  this.p9_1 = rollDeg;
  this.q9_1 = angularSpeedDegPerSec;
  this.r9_1 = motionGated;
  this.s9_1 = activeCheek;
  this.t9_1 = source;
}
protoOf(HeadPose).toString = function () {
  return 'HeadPose(yawDeg=' + this.n9_1 + ', pitchDeg=' + this.o9_1 + ', rollDeg=' + this.p9_1 + ', angularSpeedDegPerSec=' + this.q9_1 + ', motionGated=' + this.r9_1 + ', activeCheek=' + this.s9_1 + ', source=' + this.t9_1 + ')';
};
function roundTenth($this, v) {
  return round(v * 10.0) / 10.0;
}
function HeadPoseMath() {
  this.u9_1 = 57.29577951308232;
  this.v9_1 = 0.017453292519943295;
  this.w9_1 = 12.0;
  this.x9_1 = 26.0;
  this.y9_1 = 22.0;
  this.z9_1 = 38.0;
  this.aa_1 = 30.0;
  this.ba_1 = 50.0;
}
protoOf(HeadPoseMath).ca = function (m, mirrorHorizontal, rowMajor, source) {
  // Inline function 'kotlin.require' call
  if (!(m.length >= 16)) {
    var message = 'Expected 16-element 4x4 matrix, got ' + m.length;
    throw IllegalArgumentException_init_$Create$(toString(message));
  }
  var tmp;
  if (rowMajor == null) {
    // Inline function 'kotlin.math.abs' call
    var x = m[11];
    var tmp_0 = Math.abs(x);
    // Inline function 'kotlin.math.abs' call
    var x_0 = m[14];
    tmp = tmp_0 > Math.abs(x_0) + 0.5;
  } else {
    tmp = rowMajor;
  }
  var isRowMajor = tmp;
  var r00;
  var r01;
  var r02;
  var r11;
  var r12;
  var r22;
  if (isRowMajor) {
    r00 = m[0];
    r01 = m[1];
    r02 = m[2];
    r11 = m[5];
    r12 = m[6];
    r22 = m[10];
  } else {
    r00 = m[0];
    r01 = m[4];
    r02 = m[8];
    r11 = m[5];
    r12 = m[9];
    r22 = m[10];
  }
  var tmp0 = r02;
  var tmp0_0 = r12;
  // Inline function 'kotlin.math.hypot' call
  var y = r22;
  // Inline function 'kotlin.math.atan2' call
  var x_1 = hypot(tmp0_0, y);
  var rawYaw = Math.atan2(tmp0, x_1) * 57.29577951308232;
  var tmp0_1 = r12;
  var tmp0_2 = r02;
  // Inline function 'kotlin.math.hypot' call
  var y_0 = r22;
  // Inline function 'kotlin.math.atan2' call
  var x_2 = hypot(tmp0_2, y_0);
  var rawPitch = Math.atan2(tmp0_1, x_2) * 57.29577951308232;
  var tmp_1;
  var tmp0_3 = r01;
  // Inline function 'kotlin.math.hypot' call
  var y_1 = r11;
  if (hypot(tmp0_3, y_1) > 1.0E-5) {
    var tmp0_4 = r01;
    // Inline function 'kotlin.math.atan2' call
    var x_3 = r11;
    tmp_1 = Math.atan2(tmp0_4, x_3) * 57.29577951308232;
  } else {
    // Inline function 'kotlin.math.atan2' call
    var y_2 = r00;
    tmp_1 = Math.atan2(y_2, 1.0) * 57.29577951308232;
  }
  var rawRoll = tmp_1;
  var yaw = mirrorHorizontal ? -rawYaw : rawYaw;
  var pitch = rawPitch;
  var roll = mirrorHorizontal ? -rawRoll : rawRoll;
  var tmp_2 = roundTenth(this, yaw);
  var tmp_3 = roundTenth(this, pitch);
  var tmp_4 = roundTenth(this, roll);
  var tmp_5;
  // Inline function 'kotlin.math.abs' call
  if (Math.abs(yaw) > 38.0) {
    tmp_5 = true;
  } else {
    // Inline function 'kotlin.math.abs' call
    tmp_5 = Math.abs(pitch) > 30.0;
  }
  return new HeadPose(tmp_2, tmp_3, tmp_4, 0.0, tmp_5, this.da(yaw), source);
};
protoOf(HeadPoseMath).ea = function (m, mirrorHorizontal, rowMajor, source, $super) {
  mirrorHorizontal = mirrorHorizontal === VOID ? false : mirrorHorizontal;
  rowMajor = rowMajor === VOID ? null : rowMajor;
  source = source === VOID ? 'mediapipe' : source;
  return $super === VOID ? this.ca(m, mirrorHorizontal, rowMajor, source) : $super.ca.call(this, m, mirrorHorizontal, rowMajor, source);
};
protoOf(HeadPoseMath).da = function (yawDeg) {
  return yawDeg > 12.0 ? 'LEFT_CHEEK' : yawDeg < -12.0 ? 'RIGHT_CHEEK' : 'BOTH';
};
protoOf(HeadPoseMath).fa = function (pose) {
  if (pose == null)
    return false;
  var tmp;
  // Inline function 'kotlin.math.abs' call
  var x = pose.n9_1;
  if (Math.abs(x) > 26.0) {
    tmp = true;
  } else {
    // Inline function 'kotlin.math.abs' call
    var x_0 = pose.o9_1;
    tmp = Math.abs(x_0) > 22.0;
  }
  return tmp;
};
var HeadPoseMath_instance;
function HeadPoseMath_getInstance() {
  return HeadPoseMath_instance;
}
function weightedPpgChannel($this, rgb) {
  var r = rgb[0];
  var g = rgb[1];
  var tmp;
  if (r >= 253.0 && g < 245.0) {
    tmp = -(0.2 * r + 0.8 * g);
  } else {
    tmp = -(0.67 * r + 0.33 * g);
  }
  return tmp;
}
function PpgHeartRateEngine() {
  this.ga_1 = new TimeSeriesResampler(8, 45.0);
  this.ha_1 = false;
  this.ia_1 = 0;
  this.ja_1 = 0;
}
protoOf(PpgHeartRateEngine).e7 = function () {
  this.ga_1.o1();
  this.ha_1 = false;
  this.ia_1 = 0;
  this.ja_1 = 0;
};
protoOf(PpgHeartRateEngine).e8 = function () {
  return this.ga_1.e8();
};
protoOf(PpgHeartRateEngine).ka = function (timestampMs, fullRgb, leftRgb, rightRgb, topRgb, bottomRgb) {
  var r = fullRgb[0];
  var g = fullRgb[1];
  var b = fullRgb[2];
  this.ja_1 = this.ja_1 + 1 | 0;
  var notClippedAll = !(r > 253.5 && g > 253.5 && b > 253.5);
  var fingerDominantRed = r > 35.0 && (r > 1.18 * b || r > 1.18 * g) && notClippedAll;
  this.ha_1 = fingerDominantRed;
  if (!fingerDominantRed) {
    return false;
  }
  // Inline function 'kotlin.doubleArrayOf' call
  var vals = new Float64Array([weightedPpgChannel(this, fullRgb), weightedPpgChannel(this, leftRgb), weightedPpgChannel(this, rightRgb), weightedPpgChannel(this, topRgb), weightedPpgChannel(this, bottomRgb), r, g, b]);
  var added = this.ga_1.g8(timestampMs, vals);
  if (added) {
    this.ia_1 = this.ia_1 + 1 | 0;
  }
  return added;
};
protoOf(PpgHeartRateEngine).h8 = function (targetDurationSec) {
  var elapsed = this.ga_1.e8();
  var fps = this.ga_1.i8();
  if (!this.ha_1 && this.ia_1 < 30) {
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), fps, false, 0, VitalStatus_WAITING_CONTACT_getInstance(), new Float32Array(0), new Float32Array(0), new Float32Array(0));
  }
  var tmp0_elvis_lhs = this.ga_1.j8(30.0, targetDurationSec);
  var tmp;
  if (tmp0_elvis_lhs == null) {
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), fps, this.ha_1, 0, VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), new Float32Array(0));
  } else {
    tmp = tmp0_elvis_lhs;
  }
  var resampled = tmp;
  var fs = 30.0;
  var minSamplesForEstimate = numberToInt(6.0 * fs);
  if (resampled.l8_1 < minSamplesForEstimate) {
    var previewWave = SignalFilters_instance.q8(SignalFilters_instance.p8(resampled.k8_1[0]));
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.n8_1, this.ha_1, 0, VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), previewWave);
  }
  var bestRoiIdx = 0;
  var bestSnrDb = -Infinity;
  var bestBpm = 0.0;
  var bestSqi = 0.0;
  var bestFiltered = new Float64Array(0);
  var bestPower = new Float64Array(0);
  var bestDf = 1.0;
  var inductionVariable = 0;
  if (inductionVariable < 5)
    $l$loop: do {
      var roiIdx = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var raw = resampled.k8_1[roiIdx];
      var detrended = SignalFilters_instance.p8(raw);
      var clamped = SignalFilters_instance.r8(detrended, 3.0, 15);
      var filtered = SignalFilters_instance.s8(clamped, fs, 0.5, 6.0);
      if (SignalFilters_instance.g7(filtered) < 1.0E-6)
        continue $l$loop;
      var power = SignalFilters_instance.t8(filtered, 4096);
      var fftSize = imul(power.length - 1 | 0, 2);
      var df = fs / fftSize;
      // Inline function 'kotlin.math.max' call
      var b = numberToInt(0.6666666666666666 / df);
      var kMin = Math.max(1, b);
      var tmp0 = power.length - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_0 = numberToInt(3.5 / df);
      var kMax = Math.min(tmp0, b_0);
      var tmp0_0 = power.length - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_1 = numberToInt(6.0 / df);
      var kBandMax = Math.min(tmp0_0, b_1);
      var maxSingleFundPower = 1.0E-18;
      var inductionVariable_0 = kMin;
      if (inductionVariable_0 <= kMax)
        do {
          var k = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          if (power[k] > maxSingleFundPower)
            maxSingleFundPower = power[k];
        }
         while (!(k === kMax));
      var bestBin = kMin;
      var bestHarmScore = -1.0;
      var inductionVariable_1 = kMin;
      if (inductionVariable_1 <= kMax)
        $l$loop_0: do {
          var k_0 = inductionVariable_1;
          inductionVariable_1 = inductionVariable_1 + 1 | 0;
          if (power[k_0] < 0.3 * maxSingleFundPower)
            continue $l$loop_0;
          var k2 = imul(2, k_0);
          var k3 = imul(3, k_0);
          var h2 = k2 <= kBandMax ? 0.5 * power[k2] : 0.0;
          var h3 = k3 <= kBandMax ? 0.25 * power[k3] : 0.0;
          var score = power[k_0] + h2 + h3;
          if (score > bestHarmScore) {
            bestHarmScore = score;
            bestBin = k_0;
          }
        }
         while (!(k_0 === kMax));
      var peakHz = coerceIn(SignalFilters_instance.u8(power, bestBin, df), 0.6666666666666666, 3.5);
      var snrRes = SignalFilters_instance.v8(power, df, peakHz, 0.5, 6.0, 0.14, true);
      if (snrRes.w8_1 > bestSnrDb) {
        bestSnrDb = snrRes.w8_1;
        bestRoiIdx = roiIdx;
        bestBpm = peakHz * 60.0;
        bestSqi = snrRes.x8_1;
        bestFiltered = filtered;
        bestPower = power;
        bestDf = df;
      }
    }
     while (inductionVariable < 5);
  // Inline function 'kotlin.collections.isEmpty' call
  if (bestPower.length === 0) {
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.n8_1, this.ha_1, 0, VitalStatus_LOW_QUALITY_getInstance(), new Float32Array(0), new Float32Array(0), new Float32Array(0));
  }
  var _destruct__k2r9zo = SignalFilters_instance.y8(bestPower, bestDf, 0.6666666666666666, 3.5);
  var specHz = _destruct__k2r9zo.m3();
  var specPwr = _destruct__k2r9zo.n3();
  var status = !this.ha_1 ? VitalStatus_WAITING_CONTACT_getInstance() : bestSnrDb < 0.0 && elapsed >= 10.0 ? VitalStatus_LOW_QUALITY_getInstance() : elapsed >= targetDurationSec ? VitalStatus_COMPLETE_getInstance() : VitalStatus_MEASURING_getInstance();
  return new HeartRateEstimate(bestBpm, bestSnrDb, bestSqi, qualityFromSqi(bestSqi), resampled.n8_1, this.ha_1, bestRoiIdx, status, specHz, specPwr, SignalFilters_instance.q8(bestFiltered));
};
function computePosSignal($this, r, g, b, windowLen) {
  var n = r.length;
  var h = new Float64Array(n);
  // Inline function 'kotlin.math.min' call
  var wLen = Math.min(windowLen, n);
  if (wLen < 4)
    return new Float64Array(n);
  var rn = new Float64Array(wLen);
  var gn = new Float64Array(wLen);
  var bn = new Float64Array(wLen);
  var s1 = new Float64Array(wLen);
  var s2 = new Float64Array(wLen);
  var inductionVariable = 0;
  var last = n - wLen | 0;
  if (inductionVariable <= last)
    do {
      var t = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var end = t + wLen | 0;
      // Inline function 'kotlin.math.max' call
      var a = SignalFilters_instance.la(r, t, end);
      var mr = Math.max(a, 1.0E-6);
      // Inline function 'kotlin.math.max' call
      var a_0 = SignalFilters_instance.la(g, t, end);
      var mg = Math.max(a_0, 1.0E-6);
      // Inline function 'kotlin.math.max' call
      var a_1 = SignalFilters_instance.la(b, t, end);
      var mb = Math.max(a_1, 1.0E-6);
      var inductionVariable_0 = 0;
      if (inductionVariable_0 < wLen)
        do {
          var i = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          var rVal = r[t + i | 0] / mr;
          var gVal = g[t + i | 0] / mg;
          var bVal = b[t + i | 0] / mb;
          rn[i] = rVal;
          gn[i] = gVal;
          bn[i] = bVal;
          s1[i] = gVal - bVal;
          s2[i] = gVal + bVal - 2.0 * rVal;
        }
         while (inductionVariable_0 < wLen);
      var std1 = SignalFilters_instance.g7(s1);
      // Inline function 'kotlin.math.max' call
      var a_2 = SignalFilters_instance.g7(s2);
      var std2 = Math.max(a_2, 1.0E-6);
      var alpha = std1 / std2;
      var meanP = 0.0;
      var inductionVariable_1 = 0;
      if (inductionVariable_1 < wLen)
        do {
          var i_0 = inductionVariable_1;
          inductionVariable_1 = inductionVariable_1 + 1 | 0;
          meanP = meanP + (s1[i_0] + alpha * s2[i_0]);
        }
         while (inductionVariable_1 < wLen);
      meanP = meanP / wLen;
      var inductionVariable_2 = 0;
      if (inductionVariable_2 < wLen)
        do {
          var i_1 = inductionVariable_2;
          inductionVariable_2 = inductionVariable_2 + 1 | 0;
          var _index_0__fvwizt = t + i_1 | 0;
          h[_index_0__fvwizt] = h[_index_0__fvwizt] + (s1[i_1] + alpha * s2[i_1] - meanP);
        }
         while (inductionVariable_2 < wLen);
    }
     while (!(t === last));
  return h;
}
function computeChromSignal($this, r, g, b, fs) {
  var n = r.length;
  // Inline function 'kotlin.math.max' call
  var a = SignalFilters_instance.ma(r);
  var mr = Math.max(a, 1.0E-6);
  // Inline function 'kotlin.math.max' call
  var a_0 = SignalFilters_instance.ma(g);
  var mg = Math.max(a_0, 1.0E-6);
  // Inline function 'kotlin.math.max' call
  var a_1 = SignalFilters_instance.ma(b);
  var mb = Math.max(a_1, 1.0E-6);
  var xs = new Float64Array(n);
  var ys = new Float64Array(n);
  var inductionVariable = 0;
  if (inductionVariable < n)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var rn = r[i] / mr;
      var gn = g[i] / mg;
      var bn = b[i] / mb;
      xs[i] = 3.0 * rn - 2.0 * gn;
      ys[i] = 1.5 * rn + gn - 1.5 * bn;
    }
     while (inductionVariable < n);
  var xf = SignalFilters_instance.s8(SignalFilters_instance.p8(xs), fs, 0.6666666666666666, 3.5);
  var yf = SignalFilters_instance.s8(SignalFilters_instance.p8(ys), fs, 0.6666666666666666, 3.5);
  var tmp = SignalFilters_instance.g7(xf);
  // Inline function 'kotlin.math.max' call
  var a_2 = SignalFilters_instance.g7(yf);
  var alpha = tmp / Math.max(a_2, 1.0E-6);
  var tmp_0 = 0;
  var tmp_1 = new Float64Array(n);
  while (tmp_0 < n) {
    var tmp_2 = tmp_0;
    tmp_1[tmp_2] = xf[tmp_2] - alpha * yf[tmp_2];
    tmp_0 = tmp_0 + 1 | 0;
  }
  var out = tmp_1;
  return SignalFilters_instance.na(out);
}
function RppgHeartRateEngine() {
  this.oa_1 = new TimeSeriesResampler(3, 45.0);
  this.pa_1 = false;
  this.qa_1 = 0;
}
protoOf(RppgHeartRateEngine).e7 = function () {
  this.oa_1.o1();
  this.pa_1 = false;
  this.qa_1 = 0;
};
protoOf(RppgHeartRateEngine).e8 = function () {
  return this.oa_1.e8();
};
protoOf(RppgHeartRateEngine).ra = function (timestampMs, r, g, b) {
  var skinValid = r > 5.0 && g > 4.0 && b > 2.0 && !(r > 253.0 && g > 253.0 && b > 253.0);
  this.pa_1 = skinValid;
  if (!skinValid)
    return false;
  this.qa_1 = this.qa_1 + 1 | 0;
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp$ret$0 = new Float64Array([r, g, b]);
  return this.oa_1.g8(timestampMs, tmp$ret$0);
};
protoOf(RppgHeartRateEngine).h8 = function (targetDurationSec) {
  var elapsed = this.oa_1.e8();
  var fps = this.oa_1.i8();
  var tmp0_elvis_lhs = this.oa_1.j8(30.0, targetDurationSec);
  var tmp;
  if (tmp0_elvis_lhs == null) {
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), fps, this.pa_1, 0, this.pa_1 ? VitalStatus_STABILIZING_getInstance() : VitalStatus_WAITING_CONTACT_getInstance(), new Float32Array(0), new Float32Array(0), new Float32Array(0));
  } else {
    tmp = tmp0_elvis_lhs;
  }
  var resampled = tmp;
  var fs = 30.0;
  var n = resampled.l8_1;
  if (n < numberToInt(6.0 * fs)) {
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.n8_1, this.pa_1, 0, VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), SignalFilters_instance.q8(SignalFilters_instance.p8(resampled.k8_1[1])));
  }
  var r = resampled.k8_1[0];
  var g = resampled.k8_1[1];
  var b = resampled.k8_1[2];
  var posRaw = computePosSignal(this, r, g, b, 48);
  var posClamped = SignalFilters_instance.r8(SignalFilters_instance.p8(posRaw), 3.0, 15);
  var posFiltered = SignalFilters_instance.s8(posClamped, fs, 0.6666666666666666, 3.5);
  var chromFiltered = computeChromSignal(this, r, g, b, fs);
  var posPower = SignalFilters_instance.t8(posFiltered, 4096);
  var chromPower = SignalFilters_instance.t8(chromFiltered, 4096);
  var fftSize = imul(posPower.length - 1 | 0, 2);
  var df = fs / fftSize;
  // Inline function 'kotlin.math.max' call
  var b_0 = numberToInt(0.6666666666666666 / df);
  var kMin = Math.max(1, b_0);
  var tmp0 = posPower.length - 1 | 0;
  // Inline function 'kotlin.math.min' call
  var b_1 = numberToInt(3.5 / df);
  var kMax = Math.min(tmp0, b_1);
  var posPeakBin = kMin;
  var posMax = -1.0;
  var chromPeakBin = kMin;
  var chromMax = -1.0;
  var inductionVariable = kMin;
  if (inductionVariable <= kMax)
    do {
      var k = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (posPower[k] > posMax) {
        posMax = posPower[k];
        posPeakBin = k;
      }
      if (chromPower[k] > chromMax) {
        chromMax = chromPower[k];
        chromPeakBin = k;
      }
    }
     while (!(k === kMax));
  var posHz = coerceIn(SignalFilters_instance.u8(posPower, posPeakBin, df), 0.6666666666666666, 3.5);
  var chromHz = coerceIn(SignalFilters_instance.u8(chromPower, chromPeakBin, df), 0.6666666666666666, 3.5);
  var posBpm = posHz * 60.0;
  var chromBpm = chromHz * 60.0;
  var snrRes = SignalFilters_instance.v8(posPower, df, posHz, 0.6666666666666666, 3.5, 0.14, true);
  var tmp_0;
  // Inline function 'kotlin.math.abs' call
  var x = posBpm - chromBpm;
  if (Math.abs(x) <= 8.0) {
    tmp_0 = 1.0;
  } else {
    tmp_0 = 0.65;
  }
  var agreementFactor = tmp_0;
  var adjSqi = coerceIn(snrRes.x8_1 * agreementFactor, 0.0, 1.0);
  var _destruct__k2r9zo = SignalFilters_instance.y8(posPower, df, 0.6666666666666666, 3.5);
  var specHz = _destruct__k2r9zo.m3();
  var specPwr = _destruct__k2r9zo.n3();
  var status = !this.pa_1 ? VitalStatus_WAITING_CONTACT_getInstance() : adjSqi < 0.28 && elapsed >= 10.0 ? VitalStatus_LOW_QUALITY_getInstance() : elapsed >= targetDurationSec ? VitalStatus_COMPLETE_getInstance() : VitalStatus_MEASURING_getInstance();
  return new HeartRateEstimate(posBpm, snrRes.w8_1, adjSqi, qualityFromSqi(adjSqi), resampled.n8_1, this.pa_1, 0, status, specHz, specPwr, SignalFilters_instance.q8(posFiltered));
};
function Biquad(b0, b1, b2, a1, a2) {
  this.sa_1 = b0;
  this.ta_1 = b1;
  this.ua_1 = b2;
  this.va_1 = a1;
  this.wa_1 = a2;
}
protoOf(Biquad).xa = function (x) {
  var y = new Float64Array(x.length);
  var z1 = 0.0;
  var z2 = 0.0;
  var inductionVariable = 0;
  var last = x.length - 1 | 0;
  if (inductionVariable <= last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var xi = x[i];
      var yi = this.sa_1 * xi + z1;
      z1 = this.ta_1 * xi - this.va_1 * yi + z2;
      z2 = this.ua_1 * xi - this.wa_1 * yi;
      y[i] = yi;
    }
     while (inductionVariable <= last);
  return y;
};
function designButterworthLowPass($this, fs, cutoffHz) {
  var fc = coerceIn(cutoffHz, 0.01, fs * 0.45);
  // Inline function 'kotlin.math.tan' call
  var x = 3.141592653589793 * fc / fs;
  var k = Math.tan(x);
  // Inline function 'kotlin.math.sqrt' call
  var norm = 1.0 / (1.0 + Math.sqrt(2.0) * k + k * k);
  var b0 = k * k * norm;
  var b1 = 2.0 * b0;
  var b2 = b0;
  var a1 = 2.0 * (k * k - 1.0) * norm;
  // Inline function 'kotlin.math.sqrt' call
  var a2 = (1.0 - Math.sqrt(2.0) * k + k * k) * norm;
  return new Biquad(b0, b1, b2, a1, a2);
}
function designButterworthHighPass($this, fs, cutoffHz) {
  var fc = coerceIn(cutoffHz, 0.005, fs * 0.42);
  // Inline function 'kotlin.math.tan' call
  var x = 3.141592653589793 * fc / fs;
  var k = Math.tan(x);
  // Inline function 'kotlin.math.sqrt' call
  var norm = 1.0 / (1.0 + Math.sqrt(2.0) * k + k * k);
  var b0 = norm;
  var b1 = -2.0 * norm;
  var b2 = norm;
  var a1 = 2.0 * (k * k - 1.0) * norm;
  // Inline function 'kotlin.math.sqrt' call
  var a2 = (1.0 - Math.sqrt(2.0) * k + k * k) * norm;
  return new Biquad(b0, b1, b2, a1, a2);
}
function SnrResult(snrDb, sqi) {
  this.w8_1 = snrDb;
  this.x8_1 = sqi;
}
protoOf(SnrResult).toString = function () {
  return 'SnrResult(snrDb=' + this.w8_1 + ', sqi=' + this.x8_1 + ')';
};
function SignalFilters() {
}
protoOf(SignalFilters).p8 = function (x) {
  var n = x.length;
  var out = new Float64Array(n);
  if (n < 2)
    return out;
  var meanT = (n - 1 | 0) * 0.5;
  var meanX = 0.0;
  var inductionVariable = 0;
  if (inductionVariable < n)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      meanX = meanX + x[i];
    }
     while (inductionVariable < n);
  meanX = meanX / n;
  var num = 0.0;
  var den = 0.0;
  var inductionVariable_0 = 0;
  if (inductionVariable_0 < n)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      var dt = i_0 - meanT;
      num = num + dt * (x[i_0] - meanX);
      den = den + dt * dt;
    }
     while (inductionVariable_0 < n);
  var slope = den > 1.0E-12 ? num / den : 0.0;
  var intercept = meanX - slope * meanT;
  var inductionVariable_1 = 0;
  if (inductionVariable_1 < n)
    do {
      var i_1 = inductionVariable_1;
      inductionVariable_1 = inductionVariable_1 + 1 | 0;
      out[i_1] = x[i_1] - (intercept + slope * i_1);
    }
     while (inductionVariable_1 < n);
  return out;
};
protoOf(SignalFilters).r8 = function (x, multiplier, maWindow) {
  var n = x.length;
  if (n < 4) {
    // Inline function 'kotlin.collections.copyOf' call
    // Inline function 'kotlin.js.asDynamic' call
    return x.slice();
  }
  var diffs = new Float64Array(n);
  var absDiffs = new Float64Array(n);
  var nonZeroSum = 0.0;
  var inductionVariable = 1;
  if (inductionVariable < n)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var d = x[i] - x[i - 1 | 0];
      diffs[i] = d;
      // Inline function 'kotlin.math.abs' call
      var ad = Math.abs(d);
      absDiffs[i] = ad;
      nonZeroSum = nonZeroSum + ad;
    }
     while (inductionVariable < n);
  // Inline function 'kotlin.math.max' call
  var a = nonZeroSum / (n - 1 | 0);
  var globalMeanAbsDiff = Math.max(a, 1.0E-9);
  // Inline function 'kotlin.math.max' call
  var b = maWindow / 2 | 0;
  var halfWin = Math.max(1, b);
  var out = new Float64Array(n);
  out[0] = x[0];
  var inductionVariable_0 = 1;
  if (inductionVariable_0 < n)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      // Inline function 'kotlin.math.max' call
      var b_0 = i_0 - halfWin | 0;
      var lo = Math.max(1, b_0);
      var tmp0 = n - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_1 = i_0 + halfWin | 0;
      var hi = Math.min(tmp0, b_1);
      var sum = 0.0;
      var cnt = 0;
      var inductionVariable_1 = lo;
      if (inductionVariable_1 <= hi)
        do {
          var j = inductionVariable_1;
          inductionVariable_1 = inductionVariable_1 + 1 | 0;
          if (!(j === i_0)) {
            sum = sum + absDiffs[j];
            cnt = cnt + 1 | 0;
          }
        }
         while (!(j === hi));
      var tmp;
      if (cnt > 0) {
        var tmp0_0 = sum / cnt;
        // Inline function 'kotlin.math.max' call
        var b_2 = globalMeanAbsDiff * 0.25;
        tmp = Math.max(tmp0_0, b_2);
      } else {
        tmp = globalMeanAbsDiff;
      }
      var localMa = tmp;
      var maxAllowed = multiplier * localMa;
      var clampedDiff = coerceIn(diffs[i_0], -maxAllowed, maxAllowed);
      out[i_0] = out[i_0 - 1 | 0] + clampedDiff;
    }
     while (inductionVariable_0 < n);
  return this.p8(out);
};
protoOf(SignalFilters).na = function (x, multiplier, maWindow, $super) {
  multiplier = multiplier === VOID ? 3.0 : multiplier;
  maWindow = maWindow === VOID ? 15 : maWindow;
  return $super === VOID ? this.r8(x, multiplier, maWindow) : $super.r8.call(this, x, multiplier, maWindow);
};
protoOf(SignalFilters).s8 = function (x, fs, lowHz, highHz) {
  var n = x.length;
  if (n < 12)
    return this.p8(x);
  var lpf = designButterworthLowPass(this, fs, highHz);
  var hpf = designButterworthHighPass(this, fs, lowHz);
  var tmp0 = n - 1 | 0;
  var tmp = 2.5 * fs;
  // Inline function 'kotlin.math.max' call
  var tmp$ret$0 = Math.max(lowHz, 0.05);
  // Inline function 'kotlin.math.min' call
  var b = coerceIn_0(numberToInt(tmp / tmp$ret$0), 12, 90);
  var padLen = Math.min(tmp0, b);
  var paddedLen = n + imul(2, padLen) | 0;
  var padded = new Float64Array(paddedLen);
  var xFirst = x[0];
  var xLast = x[n - 1 | 0];
  var inductionVariable = 0;
  if (inductionVariable < padLen)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      padded[i] = 2.0 * xFirst - x[padLen - i | 0];
    }
     while (inductionVariable < padLen);
  var inductionVariable_0 = 0;
  if (inductionVariable_0 < n)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      padded[padLen + i_0 | 0] = x[i_0];
    }
     while (inductionVariable_0 < n);
  var inductionVariable_1 = 0;
  if (inductionVariable_1 < padLen)
    do {
      var i_1 = inductionVariable_1;
      inductionVariable_1 = inductionVariable_1 + 1 | 0;
      padded[(padLen + n | 0) + i_1 | 0] = 2.0 * xLast - x[(n - 2 | 0) - i_1 | 0];
    }
     while (inductionVariable_1 < padLen);
  var fwd = lpf.xa(hpf.xa(padded));
  var tmp_0 = 0;
  var tmp_1 = new Float64Array(paddedLen);
  while (tmp_0 < paddedLen) {
    var tmp_2 = tmp_0;
    tmp_1[tmp_2] = fwd[(paddedLen - 1 | 0) - tmp_2 | 0];
    tmp_0 = tmp_0 + 1 | 0;
  }
  var revIn = tmp_1;
  var revOut = lpf.xa(hpf.xa(revIn));
  var out = new Float64Array(n);
  var inductionVariable_2 = 0;
  if (inductionVariable_2 < n)
    do {
      var i_2 = inductionVariable_2;
      inductionVariable_2 = inductionVariable_2 + 1 | 0;
      out[i_2] = revOut[(paddedLen - 1 | 0) - (padLen + i_2 | 0) | 0];
    }
     while (inductionVariable_2 < n);
  return out;
};
protoOf(SignalFilters).ya = function (n) {
  var p = 1;
  while (p < n)
    p = p << 1;
  return p;
};
protoOf(SignalFilters).t8 = function (x, minFftSize) {
  var n = x.length;
  // Inline function 'kotlin.math.max' call
  var b = this.ya(n);
  var fftSize = Math.max(minFftSize, b);
  var re = new Float64Array(fftSize);
  var im = new Float64Array(fftSize);
  if (n > 1) {
    var denom = n - 1 | 0;
    var inductionVariable = 0;
    if (inductionVariable < n)
      do {
        var i = inductionVariable;
        inductionVariable = inductionVariable + 1 | 0;
        // Inline function 'kotlin.math.cos' call
        var x_0 = 2.0 * 3.141592653589793 * i / denom;
        var w = 0.5 * (1.0 - Math.cos(x_0));
        re[i] = x[i] * w;
      }
       while (inductionVariable < n);
  } else if (n === 1) {
    re[0] = x[0];
  }
  this.za(re, im);
  var half = fftSize / 2 | 0;
  var power = new Float64Array(half + 1 | 0);
  // Inline function 'kotlin.math.max' call
  var scale = 1.0 / Math.max(1, n);
  var inductionVariable_0 = 0;
  if (inductionVariable_0 <= half)
    do {
      var k = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      var mag2 = (re[k] * re[k] + im[k] * im[k]) * scale * scale;
      power[k] = k === 0 || k === half ? mag2 : 2.0 * mag2;
    }
     while (!(k === half));
  return power;
};
protoOf(SignalFilters).za = function (re, im) {
  var n = re.length;
  var j = 0;
  var inductionVariable = 1;
  if (inductionVariable < n)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var bit = n >> 1;
      while (!((j & bit) === 0)) {
        j = j ^ bit;
        bit = bit >> 1;
      }
      j = j ^ bit;
      if (i < j) {
        var tr = re[i];
        re[i] = re[j];
        re[j] = tr;
        var ti = im[i];
        im[i] = im[j];
        im[j] = ti;
      }
    }
     while (inductionVariable < n);
  var len = 2;
  while (len <= n) {
    var halfLen = len >> 1;
    var ang = -2.0 * 3.141592653589793 / len;
    // Inline function 'kotlin.math.cos' call
    var wLenRe = Math.cos(ang);
    // Inline function 'kotlin.math.sin' call
    var wLenIm = Math.sin(ang);
    var i_0 = 0;
    while (i_0 < n) {
      var wRe = 1.0;
      var wIm = 0.0;
      var inductionVariable_0 = 0;
      if (inductionVariable_0 < halfLen)
        do {
          var k = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          var uRe = re[i_0 + k | 0];
          var uIm = im[i_0 + k | 0];
          var vRe = re[(i_0 + k | 0) + halfLen | 0] * wRe - im[(i_0 + k | 0) + halfLen | 0] * wIm;
          var vIm = re[(i_0 + k | 0) + halfLen | 0] * wIm + im[(i_0 + k | 0) + halfLen | 0] * wRe;
          re[i_0 + k | 0] = uRe + vRe;
          im[i_0 + k | 0] = uIm + vIm;
          re[(i_0 + k | 0) + halfLen | 0] = uRe - vRe;
          im[(i_0 + k | 0) + halfLen | 0] = uIm - vIm;
          var nextRe = wRe * wLenRe - wIm * wLenIm;
          wIm = wRe * wLenIm + wIm * wLenRe;
          wRe = nextRe;
        }
         while (inductionVariable_0 < halfLen);
      i_0 = i_0 + len | 0;
    }
    len = len << 1;
  }
};
protoOf(SignalFilters).u8 = function (power, binIdx, df) {
  if (binIdx <= 0 || binIdx >= (power.length - 1 | 0))
    return binIdx * df;
  // Inline function 'kotlin.math.max' call
  var a = power[binIdx - 1 | 0];
  // Inline function 'kotlin.math.ln' call
  var x = Math.max(a, 1.0E-18);
  var a_0 = Math.log(x);
  // Inline function 'kotlin.math.max' call
  var a_1 = power[binIdx];
  // Inline function 'kotlin.math.ln' call
  var x_0 = Math.max(a_1, 1.0E-18);
  var b = Math.log(x_0);
  // Inline function 'kotlin.math.max' call
  var a_2 = power[binIdx + 1 | 0];
  // Inline function 'kotlin.math.ln' call
  var x_1 = Math.max(a_2, 1.0E-18);
  var c = Math.log(x_1);
  var denom = a_0 - 2.0 * b + c;
  var tmp;
  // Inline function 'kotlin.math.abs' call
  if (Math.abs(denom) > 1.0E-12) {
    tmp = coerceIn(0.5 * (a_0 - c) / denom, -0.5, 0.5);
  } else {
    tmp = 0.0;
  }
  var delta = tmp;
  return (binIdx + delta) * df;
};
protoOf(SignalFilters).v8 = function (power, df, peakHz, bandMinHz, bandMaxHz, halfWidthHz, includeHarmonic2) {
  var sigPower = 0.0;
  var noisePower = 0.0;
  // Inline function 'kotlin.math.max' call
  var b = numberToInt(bandMinHz / df);
  var kMin = Math.max(1, b);
  var tmp0 = power.length - 1 | 0;
  // Inline function 'kotlin.math.min' call
  var b_0 = numberToInt(bandMaxHz / df);
  var kMax = Math.min(tmp0, b_0);
  var inductionVariable = kMin;
  if (inductionVariable <= kMax)
    do {
      var k = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var f = k * df;
      // Inline function 'kotlin.math.abs' call
      var x = f - peakHz;
      var inFund = Math.abs(x) <= halfWidthHz;
      var tmp;
      if (includeHarmonic2) {
        // Inline function 'kotlin.math.abs' call
        var x_0 = f - 2.0 * peakHz;
        tmp = Math.abs(x_0) <= halfWidthHz;
      } else {
        tmp = false;
      }
      var inHarm2 = tmp;
      if (inFund || inHarm2) {
        sigPower = sigPower + power[k];
      } else {
        noisePower = noisePower + power[k];
      }
    }
     while (!(k === kMax));
  // Inline function 'kotlin.math.max' call
  var a = sigPower;
  var tmp_0 = Math.max(a, 1.0E-15);
  // Inline function 'kotlin.math.max' call
  var a_0 = noisePower;
  // Inline function 'kotlin.math.log10' call
  var x_1 = tmp_0 / Math.max(a_0, 1.0E-15);
  var snrDb = 10.0 * log10(x_1);
  var sqi = coerceIn((snrDb + 6.0) / 16.0, 0.0, 1.0);
  return new SnrResult(snrDb, sqi);
};
protoOf(SignalFilters).ab = function (power, df, minHz, maxHz, maxBins) {
  // Inline function 'kotlin.math.max' call
  var b = numberToInt(minHz / df);
  var kStart = Math.max(0, b);
  var tmp0 = power.length - 1 | 0;
  // Inline function 'kotlin.math.min' call
  var b_0 = numberToInt(maxHz / df);
  var kEnd = Math.min(tmp0, b_0);
  // Inline function 'kotlin.math.max' call
  var b_1 = (kEnd - kStart | 0) + 1 | 0;
  var span = Math.max(1, b_1);
  // Inline function 'kotlin.math.min' call
  var outCount = Math.min(span, maxBins);
  var hz = new Float32Array(outCount);
  var pwr = new Float32Array(outCount);
  var maxVal = 1.0E-15;
  var inductionVariable = 0;
  if (inductionVariable < outCount)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var tmp = i;
      // Inline function 'kotlin.math.max' call
      var b_2 = outCount - 1 | 0;
      var tmp$ret$4 = Math.max(1, b_2);
      var bin = kStart + numberToInt(tmp / tmp$ret$4 * (span - 1 | 0)) | 0;
      hz[i] = bin * df;
      var v = power[bin];
      pwr[i] = v;
      if (v > maxVal)
        maxVal = v;
    }
     while (inductionVariable < outCount);
  var invMax = 1.0 / maxVal;
  var inductionVariable_0 = 0;
  if (inductionVariable_0 < outCount)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      pwr[i_0] = pwr[i_0] * invMax;
    }
     while (inductionVariable_0 < outCount);
  return to(hz, pwr);
};
protoOf(SignalFilters).y8 = function (power, df, minHz, maxHz, maxBins, $super) {
  maxBins = maxBins === VOID ? 96 : maxBins;
  return $super === VOID ? this.ab(power, df, minHz, maxHz, maxBins) : $super.ab.call(this, power, df, minHz, maxHz, maxBins);
};
protoOf(SignalFilters).bb = function (x, maxSamples) {
  // Inline function 'kotlin.collections.isEmpty' call
  if (x.length === 0)
    return new Float32Array(0);
  // Inline function 'kotlin.math.max' call
  var b = x.length - maxSamples | 0;
  var start = Math.max(0, b);
  var count = x.length - start | 0;
  var mean = {_v: 0.0};
  var inductionVariable = start;
  var last = x.length;
  if (inductionVariable < last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      mean._v = mean._v + x[i];
    }
     while (inductionVariable < last);
  mean._v = mean._v / count;
  var varSum = 0.0;
  var inductionVariable_0 = start;
  var last_0 = x.length;
  if (inductionVariable_0 < last_0)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      var d = x[i_0] - mean._v;
      varSum = varSum + d * d;
    }
     while (inductionVariable_0 < last_0);
  // Inline function 'kotlin.math.sqrt' call
  var x_0 = varSum / count;
  // Inline function 'kotlin.math.max' call
  var a = Math.sqrt(x_0);
  var std = Math.max(a, 1.0E-9);
  var tmp = 0;
  var tmp_0 = new Float32Array(count);
  while (tmp < count) {
    var tmp_1 = tmp;
    tmp_0[tmp_1] = (x[start + tmp_1 | 0] - mean._v) / std;
    tmp = tmp + 1 | 0;
  }
  return tmp_0;
};
protoOf(SignalFilters).q8 = function (x, maxSamples, $super) {
  maxSamples = maxSamples === VOID ? 240 : maxSamples;
  return $super === VOID ? this.bb(x, maxSamples) : $super.bb.call(this, x, maxSamples);
};
protoOf(SignalFilters).la = function (x, from, to) {
  // Inline function 'kotlin.math.max' call
  var b = to - from | 0;
  var count = Math.max(1, b);
  var s = 0.0;
  var inductionVariable = from;
  if (inductionVariable < to)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      s = s + x[i];
    }
     while (inductionVariable < to);
  return s / count;
};
protoOf(SignalFilters).ma = function (x, from, to, $super) {
  from = from === VOID ? 0 : from;
  to = to === VOID ? x.length : to;
  return $super === VOID ? this.la(x, from, to) : $super.la.call(this, x, from, to);
};
protoOf(SignalFilters).cb = function (x, from, to) {
  // Inline function 'kotlin.math.max' call
  var b = to - from | 0;
  var count = Math.max(1, b);
  var m = this.la(x, from, to);
  var s = 0.0;
  var inductionVariable = from;
  if (inductionVariable < to)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var d = x[i] - m;
      s = s + d * d;
    }
     while (inductionVariable < to);
  // Inline function 'kotlin.math.sqrt' call
  var x_0 = s / count;
  return Math.sqrt(x_0);
};
protoOf(SignalFilters).g7 = function (x, from, to, $super) {
  from = from === VOID ? 0 : from;
  to = to === VOID ? x.length : to;
  return $super === VOID ? this.cb(x, from, to) : $super.cb.call(this, x, from, to);
};
var SignalFilters_instance;
function SignalFilters_getInstance() {
  return SignalFilters_instance;
}
function computePeakToPeakSwing($this, x) {
  if (x.length < 4)
    return 0.0;
  // Inline function 'kotlin.collections.copyOf' call
  // Inline function 'kotlin.js.asDynamic' call
  var sorted = x.slice();
  sort(sorted);
  var lo = sorted[coerceIn_0(numberToInt(sorted.length * 0.05), 0, sorted.length - 1 | 0)];
  var hi = sorted[coerceIn_0(numberToInt(sorted.length * 0.95), 0, sorted.length - 1 | 0)];
  // Inline function 'kotlin.math.max' call
  var b = hi - lo;
  return Math.max(0.0, b);
}
function estimateZeroCrossingRr_0($this, x, fs) {
  if (x.length < 30)
    return null;
  var threshold = 0.12 * SignalFilters_instance.g7(x);
  var lastUpIdx = -1;
  var firstUpIdx = -1;
  var crossings = 0;
  var armed = x[0] < -threshold;
  var inductionVariable = 1;
  var last = x.length;
  if (inductionVariable < last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (!armed && x[i] < -threshold) {
        armed = true;
      } else if (armed && x[i] > threshold) {
        if (firstUpIdx < 0)
          firstUpIdx = i;
        lastUpIdx = i;
        crossings = crossings + 1 | 0;
        armed = false;
      }
    }
     while (inductionVariable < last);
  if (crossings < 2 || lastUpIdx <= firstUpIdx)
    return null;
  var spanSec = (lastUpIdx - firstUpIdx | 0) / fs;
  return 60.0 * (crossings - 1 | 0) / spanSec;
}
function ThermalRespRateEngine() {
  this.db_1 = new TimeSeriesResampler(2, 45.0);
  this.eb_1 = 0.0;
  this.fb_1 = 0.0;
  this.gb_1 = 0.0;
  this.hb_1 = NaN;
  this.ib_1 = false;
  this.jb_1 = 0.0;
  this.kb_1 = false;
  this.lb_1 = false;
  this.mb_1 = new BreathCounter(true);
}
protoOf(ThermalRespRateEngine).e7 = function () {
  this.db_1.o1();
  this.eb_1 = 0.0;
  this.fb_1 = 0.0;
  this.gb_1 = 0.0;
  this.hb_1 = NaN;
  this.ib_1 = false;
  this.jb_1 = 0.0;
  this.kb_1 = false;
  this.lb_1 = false;
  this.mb_1.e7();
};
protoOf(ThermalRespRateEngine).e8 = function () {
  return this.db_1.e8();
};
protoOf(ThermalRespRateEngine).nb = function () {
  return this.db_1.ob() > 0;
};
protoOf(ThermalRespRateEngine).pb = function (timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC, motionGated) {
  if (!isFinite(roiMeanTempC))
    return false;
  this.lb_1 = motionGated;
  var rawDiff = isFinite(refMeanTempC) ? roiMeanTempC - refMeanTempC : roiMeanTempC;
  var tmp;
  if (motionGated && this.kb_1) {
    tmp = this.jb_1;
  } else {
    this.jb_1 = rawDiff;
    this.kb_1 = true;
    tmp = rawDiff;
  }
  var diffTemp = tmp;
  if (!motionGated) {
    var tmp_0;
    if (isFinite(this.hb_1)) {
      // Inline function 'kotlin.math.abs' call
      var x = roiMeanTempC - this.hb_1;
      tmp_0 = Math.abs(x) > 1.5;
    } else {
      tmp_0 = false;
    }
    if (tmp_0) {
      this.ib_1 = true;
    }
    this.hb_1 = roiMeanTempC;
  }
  this.eb_1 = roiMeanTempC;
  if (isFinite(minTempC))
    this.fb_1 = minTempC;
  if (isFinite(maxTempC))
    this.gb_1 = maxTempC;
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp$ret$1 = new Float64Array([diffTemp, roiMeanTempC]);
  return this.db_1.g8(timestampMs, tmp$ret$1);
};
protoOf(ThermalRespRateEngine).h8 = function (targetDurationSec) {
  var elapsed = this.db_1.e8();
  var fps = this.db_1.i8();
  var tmp0_elvis_lhs = this.db_1.j8(30.0, targetDurationSec);
  var tmp;
  if (tmp0_elvis_lhs == null) {
    return new ThermalRespRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), fps, this.eb_1, 0.0, this.fb_1, this.gb_1, this.ib_1, false, this.db_1.ob() === 0 ? VitalStatus_WAITING_CONTACT_getInstance() : VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), new Float32Array(0));
  } else {
    tmp = tmp0_elvis_lhs;
  }
  var resampled = tmp;
  var fs = 30.0;
  var n = resampled.l8_1;
  var minSamples = numberToInt(8.0 * fs);
  if (n < minSamples) {
    return new ThermalRespRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.n8_1, this.eb_1, 0.0, this.fb_1, this.gb_1, this.ib_1, false, VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), SignalFilters_instance.q8(SignalFilters_instance.p8(resampled.k8_1[0])));
  }
  var detrended = SignalFilters_instance.p8(resampled.k8_1[0]);
  var clamped = SignalFilters_instance.r8(detrended, 3.0, 15);
  var filtered = SignalFilters_instance.s8(clamped, fs, 0.1, 1.0);
  var stdC = SignalFilters_instance.g7(filtered);
  var swingC = computePeakToPeakSwing(this, filtered);
  var previewWave = SignalFilters_instance.q8(filtered);
  if (stdC < 0.015) {
    return new ThermalRespRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.n8_1, this.eb_1, swingC, this.fb_1, this.gb_1, this.ib_1, false, VitalStatus_LOW_QUALITY_getInstance(), new Float32Array(0), new Float32Array(0), previewWave, this.mb_1.z6_1, BreathPhase_IDLE_getInstance(), this.mb_1.b7_1);
  }
  this.mb_1.f7(resampled.o8_1, fs, filtered, 0.015, this.lb_1);
  var power = SignalFilters_instance.t8(filtered, 4096);
  var fftSize = imul(power.length - 1 | 0, 2);
  var df = fs / fftSize;
  // Inline function 'kotlin.math.max' call
  var b = numberToInt(0.1 / df);
  var kMin = Math.max(1, b);
  var tmp0 = power.length - 1 | 0;
  // Inline function 'kotlin.math.min' call
  var b_0 = numberToInt(1.0 / df);
  var kMax = Math.min(tmp0, b_0);
  var bestBin = kMin;
  var bestVal = -1.0;
  var inductionVariable = kMin;
  if (inductionVariable <= kMax)
    do {
      var k = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (power[k] > bestVal) {
        bestVal = power[k];
        bestBin = k;
      }
    }
     while (!(k === kMax));
  var peakHz = coerceIn(SignalFilters_instance.u8(power, bestBin, df), 0.1, 1.0);
  var fftRr = peakHz * 60.0;
  var snrRes = SignalFilters_instance.v8(power, df, peakHz, 0.1, 1.0, 0.06, false);
  var finalRr = fftRr;
  var usedZc = false;
  if (snrRes.w8_1 < -4.0) {
    var zcRr = estimateZeroCrossingRr_0(this, filtered, fs);
    var tmp_0;
    if (!(zcRr == null)) {
      tmp_0 = 6.0 <= zcRr ? zcRr <= 60.0 : false;
    } else {
      tmp_0 = false;
    }
    if (tmp_0) {
      finalRr = zcRr;
      usedZc = true;
    }
  }
  var _destruct__k2r9zo = SignalFilters_instance.y8(power, df, 0.1, 1.0);
  var specHz = _destruct__k2r9zo.m3();
  var specPwr = _destruct__k2r9zo.n3();
  var status = snrRes.x8_1 < 0.25 && elapsed >= 12.0 ? VitalStatus_LOW_QUALITY_getInstance() : elapsed >= targetDurationSec ? VitalStatus_COMPLETE_getInstance() : VitalStatus_MEASURING_getInstance();
  return new ThermalRespRateEstimate(finalRr, snrRes.w8_1, snrRes.x8_1, qualityFromSqi(snrRes.x8_1), resampled.n8_1, this.eb_1, swingC, this.fb_1, this.gb_1, this.ib_1, usedZc, status, specHz, specPwr, previewWave, this.mb_1.z6_1, this.mb_1.a7_1, this.mb_1.b7_1);
};
function Sample(timestampMs, values) {
  this.qb_1 = timestampMs;
  this.rb_1 = values;
}
function ResampledResult(channels, uniformCount, durationSec, effectiveFps, windowStartMs) {
  windowStartMs = windowStartMs === VOID ? 0.0 : windowStartMs;
  this.k8_1 = channels;
  this.l8_1 = uniformCount;
  this.m8_1 = durationSec;
  this.n8_1 = effectiveFps;
  this.o8_1 = windowStartMs;
}
protoOf(ResampledResult).toString = function () {
  return 'ResampledResult(channels=' + toString(this.k8_1) + ', uniformCount=' + this.l8_1 + ', durationSec=' + this.m8_1 + ', effectiveFps=' + this.n8_1 + ', windowStartMs=' + this.o8_1 + ')';
};
function TimeSeriesResampler(channelCount, maxBufferSec) {
  maxBufferSec = maxBufferSec === VOID ? 45.0 : maxBufferSec;
  this.z7_1 = channelCount;
  this.a8_1 = maxBufferSec;
  this.b8_1 = ArrayList_init_$Create$(1400);
  this.c8_1 = -Infinity;
  this.d8_1 = 0.0;
}
protoOf(TimeSeriesResampler).o1 = function () {
  this.b8_1.o1();
  this.c8_1 = -Infinity;
  this.d8_1 = 0.0;
};
protoOf(TimeSeriesResampler).ob = function () {
  return this.b8_1.m();
};
protoOf(TimeSeriesResampler).e8 = function () {
  if (this.b8_1.m() < 2)
    return 0.0;
  return (last(this.b8_1).qb_1 - first(this.b8_1).qb_1) / 1000.0;
};
protoOf(TimeSeriesResampler).i8 = function () {
  var elapsed = this.e8();
  if (this.b8_1.m() < 2 || elapsed <= 1.0E-6)
    return 0.0;
  return (this.b8_1.m() - 1 | 0) / elapsed;
};
protoOf(TimeSeriesResampler).g8 = function (timestampMs, values) {
  if (!(values.length === this.z7_1) || !isFinite(timestampMs))
    return false;
  var inductionVariable = 0;
  var last = values.length;
  while (inductionVariable < last) {
    var v = values[inductionVariable];
    inductionVariable = inductionVariable + 1 | 0;
    if (!isFinite(v))
      return false;
  }
  // Inline function 'kotlin.collections.isNotEmpty' call
  if (!this.b8_1.h()) {
    var dt = timestampMs - this.c8_1;
    if (dt <= 0.001) {
      return false;
    }
    if (this.b8_1.m() >= 2 && dt > this.d8_1) {
      this.d8_1 = dt;
    }
  }
  this.c8_1 = timestampMs;
  // Inline function 'kotlin.collections.copyOf' call
  // Inline function 'kotlin.js.asDynamic' call
  var tmp$ret$1 = values.slice();
  this.b8_1.a1(new Sample(timestampMs, tmp$ret$1));
  var cutoffMs = timestampMs - this.a8_1 * 1000.0;
  while (this.b8_1.m() > 2 && first(this.b8_1).qb_1 < cutoffMs) {
    this.b8_1.n1(0);
  }
  return true;
};
protoOf(TimeSeriesResampler).j8 = function (targetRateHz, windowSec) {
  if (this.b8_1.m() < 4)
    return null;
  var tEnd = last(this.b8_1).qb_1;
  var tEarliest = first(this.b8_1).qb_1;
  // Inline function 'kotlin.math.max' call
  var b = tEnd - windowSec * 1000.0;
  var tStart = Math.max(tEarliest, b);
  var durationSec = (tEnd - tStart) / 1000.0;
  if (durationSec <= 0.1)
    return null;
  var dtMs = 1000.0 / targetRateHz;
  var count = numberToInt((tEnd - tStart) / dtMs) + 1 | 0;
  if (count < 8)
    return null;
  var rawInWindow = 0;
  var firstRawInWindow = tEnd;
  var srcIdx = 0;
  while (srcIdx < this.b8_1.m() && this.b8_1.i(srcIdx).qb_1 < tStart) {
    srcIdx = srcIdx + 1 | 0;
  }
  if (srcIdx > 0) {
    srcIdx = srcIdx - 1 | 0;
  }
  var inductionVariable = srcIdx;
  var last_0 = this.b8_1.m();
  if (inductionVariable < last_0)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (this.b8_1.i(i).qb_1 >= tStart) {
        if (rawInWindow === 0)
          firstRawInWindow = this.b8_1.i(i).qb_1;
        rawInWindow = rawInWindow + 1 | 0;
      }
    }
     while (inductionVariable < last_0);
  var rawSpanSec = (tEnd - firstRawInWindow) / 1000.0;
  var tmp;
  if (rawInWindow >= 2 && rawSpanSec > 1.0E-4) {
    tmp = (rawInWindow - 1 | 0) / rawSpanSec;
  } else {
    tmp = this.i8();
  }
  var fps = tmp;
  var tmp_0 = 0;
  var tmp_1 = this.z7_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_2 = Array(tmp_1);
  while (tmp_0 < tmp_1) {
    tmp_2[tmp_0] = new Float64Array(count);
    tmp_0 = tmp_0 + 1 | 0;
  }
  var out = tmp_2;
  var idx = srcIdx;
  var inductionVariable_0 = 0;
  if (inductionVariable_0 < count)
    do {
      var k = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      var t = tStart + k * dtMs;
      while ((idx + 1 | 0) < this.b8_1.m() && this.b8_1.i(idx + 1 | 0).qb_1 < t) {
        idx = idx + 1 | 0;
      }
      var s0 = this.b8_1.i(idx);
      var s1 = (idx + 1 | 0) < this.b8_1.m() ? this.b8_1.i(idx + 1 | 0) : s0;
      var denom = s1.qb_1 - s0.qb_1;
      var alpha = denom > 1.0E-6 ? coerceIn((t - s0.qb_1) / denom, 0.0, 1.0) : 0.0;
      var inductionVariable_1 = 0;
      var last_1 = this.z7_1;
      if (inductionVariable_1 < last_1)
        do {
          var c = inductionVariable_1;
          inductionVariable_1 = inductionVariable_1 + 1 | 0;
          out[c][k] = s0.rb_1[c] + alpha * (s1.rb_1[c] - s0.rb_1[c]);
        }
         while (inductionVariable_1 < last_1);
    }
     while (inductionVariable_0 < count);
  return new ResampledResult(out, count, durationSec, fps, tStart);
};
function shouldRecomputeHr($this, timestampMs) {
  return $this.yb_1 == null || timestampMs - $this.dc_1 >= 250.0 || timestampMs < $this.dc_1;
}
function shouldRecomputeRr($this, timestampMs) {
  return $this.zb_1 == null || timestampMs - $this.ec_1 >= 250.0 || timestampMs < $this.ec_1;
}
function appendHrJson($this, sb, hr) {
  if (hr == null) {
    sb.a2('null');
    return Unit_instance;
  }
  sb.x1(_Char___init__impl__6a9atx(123));
  sb.a2('"bpm":').a2(fmt2_0($this, hr.fc_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"snrDb":').a2(fmt2_0($this, hr.gc_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"confidenceSqi":').a2(fmt3_0($this, hr.hc_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"qualityLevel":"').a2(hr.ic_1.n_1).a2('",');
  sb.a2('"effectiveFps":').a2(fmt2_0($this, hr.jc_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"contactOk":').y1(hr.kc_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"selectedRoiIndex":').z1(hr.lc_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"status":"').a2(hr.mc_1.n_1).a2('",');
  sb.a2('"spectrumHz":');
  appendFloatArray($this, sb, hr.nc_1);
  sb.x1(_Char___init__impl__6a9atx(44));
  sb.a2('"spectrumPower":');
  appendFloatArray($this, sb, hr.oc_1);
  sb.x1(_Char___init__impl__6a9atx(44));
  sb.a2('"waveform":');
  appendFloatArray($this, sb, hr.pc_1);
  sb.x1(_Char___init__impl__6a9atx(125));
}
function appendRrJson($this, sb, rr) {
  if (rr == null) {
    sb.a2('null');
    return Unit_instance;
  }
  sb.x1(_Char___init__impl__6a9atx(123));
  sb.a2('"breathsPerMin":').a2(fmt2_0($this, rr.qc_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"snrDb":').a2(fmt2_0($this, rr.rc_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"confidenceSqi":').a2(fmt3_0($this, rr.sc_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"qualityLevel":"').a2(rr.tc_1.n_1).a2('",');
  sb.a2('"effectiveFps":').a2(fmt2_0($this, rr.uc_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"rigidMotionFlag":').y1(rr.vc_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"usedZeroCrossingFallback":').y1(rr.wc_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"breathCount":').z1(rr.bd_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"breathPhase":"').a2(rr.cd_1.n_1).a2('",');
  sb.a2('"lastBreathIntervalSec":').a2(fmt2_0($this, rr.dd_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"status":"').a2(rr.xc_1.n_1).a2('",');
  sb.a2('"spectrumHz":');
  appendFloatArray($this, sb, rr.yc_1);
  sb.x1(_Char___init__impl__6a9atx(44));
  sb.a2('"spectrumPower":');
  appendFloatArray($this, sb, rr.zc_1);
  sb.x1(_Char___init__impl__6a9atx(44));
  sb.a2('"waveform":');
  var tmp0_elvis_lhs = firstOrNull(rr.ad_1);
  appendFloatArray($this, sb, tmp0_elvis_lhs == null ? new Float32Array(0) : tmp0_elvis_lhs);
  sb.x1(_Char___init__impl__6a9atx(125));
}
function appendThermalRrJson($this, sb, trr) {
  if (trr == null) {
    sb.a2('null');
    return Unit_instance;
  }
  sb.x1(_Char___init__impl__6a9atx(123));
  sb.a2('"breathsPerMin":').a2(fmt2_0($this, trr.ed_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"snrDb":').a2(fmt2_0($this, trr.fd_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"confidenceSqi":').a2(fmt3_0($this, trr.gd_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"qualityLevel":"').a2(trr.hd_1.n_1).a2('",');
  sb.a2('"effectiveFps":').a2(fmt2_0($this, trr.id_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"roiMeanTempC":').a2(fmt2_0($this, trr.jd_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"roiSwingTempC":').a2(fmt3_0($this, trr.kd_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"minTempC":').a2(fmt2_0($this, trr.ld_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"maxTempC":').a2(fmt2_0($this, trr.md_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"nucStepClamped":').y1(trr.nd_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"usedZeroCrossingFallback":').y1(trr.od_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"breathCount":').z1(trr.td_1).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"breathPhase":"').a2(trr.ud_1.n_1).a2('",');
  sb.a2('"lastBreathIntervalSec":').a2(fmt2_0($this, trr.vd_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"status":"').a2(trr.pd_1.n_1).a2('",');
  sb.a2('"spectrumHz":');
  appendFloatArray($this, sb, trr.qd_1);
  sb.x1(_Char___init__impl__6a9atx(44));
  sb.a2('"spectrumPower":');
  appendFloatArray($this, sb, trr.rd_1);
  sb.x1(_Char___init__impl__6a9atx(44));
  sb.a2('"waveform":');
  appendFloatArray($this, sb, trr.sd_1);
  sb.x1(_Char___init__impl__6a9atx(125));
}
function appendFloatArray($this, sb, arr) {
  sb.x1(_Char___init__impl__6a9atx(91));
  var inductionVariable = 0;
  var last = arr.length - 1 | 0;
  if (inductionVariable <= last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (i > 0) {
        sb.x1(_Char___init__impl__6a9atx(44));
      }
      var v = arr[i];
      if (isFinite_0(v))
        sb.a2(fmt3_0($this, v));
      else
        sb.a2('0');
    }
     while (inductionVariable <= last);
  sb.x1(_Char___init__impl__6a9atx(93));
}
function fmt2_0($this, v) {
  if (!isFinite(v))
    return '0';
  var scaled = roundToLong(v * 100.0);
  var sign = compare(scaled, new Long(0, 0)) < 0 ? '-' : '';
  var absVal = compare(scaled, new Long(0, 0)) < 0 ? negate(scaled) : scaled;
  // Inline function 'kotlin.Long.div' call
  var whole = divide(absVal, fromInt(100));
  // Inline function 'kotlin.Long.rem' call
  var frac = modulo(absVal, fromInt(100));
  var fracStr = compare(frac, new Long(10, 0)) < 0 ? '0' + frac.toString() : frac.toString();
  return sign + whole.toString() + '.' + fracStr;
}
function fmt3_0($this, v) {
  if (!isFinite(v))
    return '0';
  var scaled = roundToLong(v * 1000.0);
  var sign = compare(scaled, new Long(0, 0)) < 0 ? '-' : '';
  var absVal = compare(scaled, new Long(0, 0)) < 0 ? negate(scaled) : scaled;
  // Inline function 'kotlin.Long.div' call
  var whole = divide(absVal, fromInt(1000));
  // Inline function 'kotlin.Long.rem' call
  var frac = modulo(absVal, fromInt(1000));
  var fracStr = compare(frac, new Long(10, 0)) < 0 ? '00' + frac.toString() : compare(frac, new Long(100, 0)) < 0 ? '0' + frac.toString() : frac.toString();
  return sign + whole.toString() + '.' + fracStr;
}
function VitalsSessionCoordinator(mode, targetDurationSec, torsoWidth, torsoHeight) {
  mode = mode === VOID ? MeasurementMode_DUAL_WEBCAM_RPPG_RR_getInstance() : mode;
  targetDurationSec = targetDurationSec === VOID ? 30.0 : targetDurationSec;
  torsoWidth = torsoWidth === VOID ? 80 : torsoWidth;
  torsoHeight = torsoHeight === VOID ? 96 : torsoHeight;
  this.sb_1 = targetDurationSec;
  this.tb_1 = mode;
  this.ub_1 = new PpgHeartRateEngine();
  this.vb_1 = new RppgHeartRateEngine();
  this.wb_1 = new EulerianRespRateEngine(torsoWidth, torsoHeight);
  this.xb_1 = new ThermalRespRateEngine();
  this.yb_1 = null;
  this.zb_1 = null;
  this.ac_1 = null;
  this.bc_1 = 0;
  this.cc_1 = 0;
  this.dc_1 = -Infinity;
  this.ec_1 = -Infinity;
}
protoOf(VitalsSessionCoordinator).e7 = function () {
  this.ub_1.e7();
  this.vb_1.e7();
  this.wb_1.e7();
  this.xb_1.e7();
  this.yb_1 = null;
  this.zb_1 = null;
  this.ac_1 = null;
  this.bc_1 = 0;
  this.cc_1 = 0;
  this.dc_1 = -Infinity;
  this.ec_1 = -Infinity;
};
protoOf(VitalsSessionCoordinator).wd = function (timestampMs, fullRgb, leftRgb, rightRgb, topRgb, bottomRgb) {
  this.ub_1.ka(timestampMs, fullRgb, leftRgb, rightRgb, topRgb, bottomRgb);
  this.bc_1 = this.bc_1 + 1 | 0;
  if (shouldRecomputeHr(this, timestampMs)) {
    this.yb_1 = this.ub_1.h8(this.sb_1);
    this.dc_1 = timestampMs;
  }
};
protoOf(VitalsSessionCoordinator).xd = function (timestampMs, r, g, b) {
  this.vb_1.ra(timestampMs, r, g, b);
  if (shouldRecomputeHr(this, timestampMs)) {
    this.yb_1 = this.vb_1.h8(this.sb_1);
    this.dc_1 = timestampMs;
  }
};
protoOf(VitalsSessionCoordinator).yd = function (timestampMs, luma, boxDyPatchPx, motionGated) {
  this.wb_1.f8(timestampMs, luma, boxDyPatchPx, motionGated);
  this.bc_1 = this.bc_1 + 1 | 0;
  if (shouldRecomputeRr(this, timestampMs)) {
    this.zb_1 = this.wb_1.h8(this.sb_1);
    this.ec_1 = timestampMs;
  }
};
protoOf(VitalsSessionCoordinator).zd = function (timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC, motionGated) {
  this.xb_1.pb(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC, motionGated);
  this.cc_1 = this.cc_1 + 1 | 0;
  if ((this.cc_1 % 5 | 0) === 0 || this.xb_1.e8() < 1.0) {
    this.ac_1 = this.xb_1.h8(this.sb_1);
  }
};
protoOf(VitalsSessionCoordinator).ae = function (forceRecompute) {
  var tmp;
  switch (this.tb_1.o_1) {
    case 0:
    case 4:
      var tmp_0;
      if (forceRecompute || this.yb_1 == null) {
        // Inline function 'kotlin.also' call
        var this_0 = this.ub_1.h8(this.sb_1);
        this.yb_1 = this_0;
        tmp_0 = this_0;
      } else {
        tmp_0 = this.yb_1;
      }

      tmp = tmp_0;
      break;
    case 1:
      var tmp_1;
      if (forceRecompute || this.yb_1 == null) {
        // Inline function 'kotlin.also' call
        var this_1 = this.vb_1.h8(this.sb_1);
        this.yb_1 = this_1;
        tmp_1 = this_1;
      } else {
        tmp_1 = this.yb_1;
      }

      tmp = tmp_1;
      break;
    case 2:
    case 3:
      tmp = null;
      break;
    default:
      noWhenBranchMatchedException();
      break;
  }
  var hr = tmp;
  var tmp_2;
  switch (this.tb_1.o_1) {
    case 0:
    case 3:
      tmp_2 = null;
      break;
    case 1:
    case 2:
    case 4:
      var tmp_3;
      if (forceRecompute || this.zb_1 == null) {
        // Inline function 'kotlin.also' call
        var this_2 = this.wb_1.h8(this.sb_1);
        this.zb_1 = this_2;
        tmp_3 = this_2;
      } else {
        tmp_3 = this.zb_1;
      }

      tmp_2 = tmp_3;
      break;
    default:
      noWhenBranchMatchedException();
      break;
  }
  var rr = tmp_2;
  var tmp_4;
  if (this.tb_1.equals(MeasurementMode_THERMAL_ONLY_getInstance()) || this.xb_1.nb()) {
    var tmp_5;
    if (forceRecompute || this.ac_1 == null) {
      // Inline function 'kotlin.also' call
      var this_3 = this.xb_1.h8(this.sb_1);
      this.ac_1 = this_3;
      tmp_5 = this_3;
    } else {
      tmp_5 = this.ac_1;
    }
    tmp_4 = tmp_5;
  } else {
    tmp_4 = null;
  }
  var thermalRr = tmp_4;
  var tmp_6;
  if (!(rr == null) && !(thermalRr == null) && rr.qc_1 > 0.0 && thermalRr.ed_1 > 0.0) {
    // Inline function 'kotlin.math.abs' call
    var x = rr.qc_1 - thermalRr.ed_1;
    tmp_6 = Math.abs(x);
  } else {
    tmp_6 = null;
  }
  var agreementDelta = tmp_6;
  var tmp_7;
  switch (this.tb_1.o_1) {
    case 0:
      var tmp0 = this.ub_1.e8();
      // Inline function 'kotlin.math.max' call

      var b = this.xb_1.e8();
      tmp_7 = Math.max(tmp0, b);
      break;
    case 1:
      var tmp0_0 = this.vb_1.e8();
      // Inline function 'kotlin.math.max' call

      var b_0 = this.wb_1.e8();
      var tmp0_1 = Math.max(tmp0_0, b_0);
      // Inline function 'kotlin.math.max' call

      var b_1 = this.xb_1.e8();
      tmp_7 = Math.max(tmp0_1, b_1);
      break;
    case 2:
      var tmp0_2 = this.wb_1.e8();
      // Inline function 'kotlin.math.max' call

      var b_2 = this.xb_1.e8();
      tmp_7 = Math.max(tmp0_2, b_2);
      break;
    case 4:
      var tmp0_3 = this.ub_1.e8();
      // Inline function 'kotlin.math.max' call

      var b_3 = this.wb_1.e8();
      var tmp0_4 = Math.max(tmp0_3, b_3);
      // Inline function 'kotlin.math.max' call

      var b_4 = this.xb_1.e8();
      tmp_7 = Math.max(tmp0_4, b_4);
      break;
    case 3:
      tmp_7 = this.xb_1.e8();
      break;
    default:
      noWhenBranchMatchedException();
      break;
  }
  var elapsed = tmp_7;
  // Inline function 'kotlin.math.max' call
  var b_5 = this.sb_1;
  var dur = Math.max(1.0, b_5);
  var progress = coerceIn(elapsed / dur, 0.0, 1.0);
  return new DualVitalsSnapshot(this.tb_1, elapsed, this.sb_1, progress, hr, rr, thermalRr, agreementDelta);
};
protoOf(VitalsSessionCoordinator).be = function (forceRecompute) {
  var snap = this.ae(forceRecompute);
  var sb = StringBuilder_init_$Create$(4096);
  sb.x1(_Char___init__impl__6a9atx(123));
  sb.a2('"mode":"').a2(snap.fe_1.ee_1).a2('",');
  sb.a2('"elapsedSec":').a2(fmt2_0(this, snap.ge_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"targetDurationSec":').a2(fmt2_0(this, snap.he_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"progress":').a2(fmt3_0(this, snap.ie_1)).x1(_Char___init__impl__6a9atx(44));
  sb.a2('"heartRate":');
  appendHrJson(this, sb, snap.je_1);
  sb.a2(',"respRate":');
  appendRrJson(this, sb, snap.ke_1);
  sb.a2(',"thermalRespRate":');
  appendThermalRrJson(this, sb, snap.le_1);
  sb.a2(',"rrAgreementDeltaBrMin":');
  var delta = snap.me_1;
  if (delta == null)
    sb.a2('null');
  else
    sb.a2(fmt2_0(this, delta));
  sb.x1(_Char___init__impl__6a9atx(125));
  return sb.toString();
};
var MeasurementMode_FINGER_PPG_instance;
var MeasurementMode_DUAL_WEBCAM_RPPG_RR_instance;
var MeasurementMode_RESPIRATORY_ONLY_instance;
var MeasurementMode_THERMAL_ONLY_instance;
var MeasurementMode_CONCURRENT_BACK_PPG_FRONT_RR_instance;
function Companion_0() {
}
protoOf(Companion_0).ne = function (id) {
  var tmp0 = get_entries();
  var tmp$ret$0;
  $l$block: {
    // Inline function 'kotlin.collections.firstOrNull' call
    var _iterator__ex2g4s = tmp0.e();
    while (_iterator__ex2g4s.f()) {
      var element = _iterator__ex2g4s.g();
      // Inline function 'kotlin.text.trim' call
      var tmp$ret$2 = toString(trim(isCharSequence(id) ? id : THROW_CCE()));
      if (equals(element.ee_1, tmp$ret$2, true)) {
        tmp$ret$0 = element;
        break $l$block;
      }
    }
    tmp$ret$0 = null;
  }
  var tmp0_elvis_lhs = tmp$ret$0;
  return tmp0_elvis_lhs == null ? MeasurementMode_DUAL_WEBCAM_RPPG_RR_getInstance() : tmp0_elvis_lhs;
};
var Companion_instance_0;
function Companion_getInstance_0() {
  return Companion_instance_0;
}
function values() {
  return [MeasurementMode_FINGER_PPG_getInstance(), MeasurementMode_DUAL_WEBCAM_RPPG_RR_getInstance(), MeasurementMode_RESPIRATORY_ONLY_getInstance(), MeasurementMode_THERMAL_ONLY_getInstance(), MeasurementMode_CONCURRENT_BACK_PPG_FRONT_RR_getInstance()];
}
function get_entries() {
  if ($ENTRIES == null)
    $ENTRIES = enumEntries(values());
  return $ENTRIES;
}
var MeasurementMode_entriesInitialized;
function MeasurementMode_initEntries() {
  if (MeasurementMode_entriesInitialized)
    return Unit_instance;
  MeasurementMode_entriesInitialized = true;
  MeasurementMode_FINGER_PPG_instance = new MeasurementMode('FINGER_PPG', 0, 'finger_ppg');
  MeasurementMode_DUAL_WEBCAM_RPPG_RR_instance = new MeasurementMode('DUAL_WEBCAM_RPPG_RR', 1, 'dual_rppg');
  MeasurementMode_RESPIRATORY_ONLY_instance = new MeasurementMode('RESPIRATORY_ONLY', 2, 'resp_only');
  MeasurementMode_THERMAL_ONLY_instance = new MeasurementMode('THERMAL_ONLY', 3, 'thermal_only');
  MeasurementMode_CONCURRENT_BACK_PPG_FRONT_RR_instance = new MeasurementMode('CONCURRENT_BACK_PPG_FRONT_RR', 4, 'dual_cam_ppg_rr');
}
var $ENTRIES;
function MeasurementMode(name, ordinal, id) {
  Enum.call(this, name, ordinal);
  this.ee_1 = id;
}
var SignalQualityLevel_POOR_instance;
var SignalQualityLevel_FAIR_instance;
var SignalQualityLevel_GOOD_instance;
var SignalQualityLevel_entriesInitialized;
function SignalQualityLevel_initEntries() {
  if (SignalQualityLevel_entriesInitialized)
    return Unit_instance;
  SignalQualityLevel_entriesInitialized = true;
  SignalQualityLevel_POOR_instance = new SignalQualityLevel('POOR', 0);
  SignalQualityLevel_FAIR_instance = new SignalQualityLevel('FAIR', 1);
  SignalQualityLevel_GOOD_instance = new SignalQualityLevel('GOOD', 2);
}
function SignalQualityLevel(name, ordinal) {
  Enum.call(this, name, ordinal);
}
var VitalStatus_WAITING_CONTACT_instance;
var VitalStatus_STABILIZING_instance;
var VitalStatus_MEASURING_instance;
var VitalStatus_COMPLETE_instance;
var VitalStatus_LOW_QUALITY_instance;
var VitalStatus_entriesInitialized;
function VitalStatus_initEntries() {
  if (VitalStatus_entriesInitialized)
    return Unit_instance;
  VitalStatus_entriesInitialized = true;
  VitalStatus_WAITING_CONTACT_instance = new VitalStatus('WAITING_CONTACT', 0);
  VitalStatus_STABILIZING_instance = new VitalStatus('STABILIZING', 1);
  VitalStatus_MEASURING_instance = new VitalStatus('MEASURING', 2);
  VitalStatus_COMPLETE_instance = new VitalStatus('COMPLETE', 3);
  VitalStatus_LOW_QUALITY_instance = new VitalStatus('LOW_QUALITY', 4);
}
function VitalStatus(name, ordinal) {
  Enum.call(this, name, ordinal);
}
var BreathPhase_IDLE_instance;
var BreathPhase_INHALE_instance;
var BreathPhase_EXHALE_instance;
var BreathPhase_entriesInitialized;
function BreathPhase_initEntries() {
  if (BreathPhase_entriesInitialized)
    return Unit_instance;
  BreathPhase_entriesInitialized = true;
  BreathPhase_IDLE_instance = new BreathPhase('IDLE', 0);
  BreathPhase_INHALE_instance = new BreathPhase('INHALE', 1);
  BreathPhase_EXHALE_instance = new BreathPhase('EXHALE', 2);
}
function BreathPhase(name, ordinal) {
  Enum.call(this, name, ordinal);
}
function HeartRateEstimate(bpm, snrDb, confidenceSqi, qualityLevel, effectiveFps, contactOk, selectedRoiIndex, status, spectrumHz, spectrumPower, waveform) {
  this.fc_1 = bpm;
  this.gc_1 = snrDb;
  this.hc_1 = confidenceSqi;
  this.ic_1 = qualityLevel;
  this.jc_1 = effectiveFps;
  this.kc_1 = contactOk;
  this.lc_1 = selectedRoiIndex;
  this.mc_1 = status;
  this.nc_1 = spectrumHz;
  this.oc_1 = spectrumPower;
  this.pc_1 = waveform;
}
protoOf(HeartRateEstimate).toString = function () {
  return 'HeartRateEstimate(bpm=' + this.fc_1 + ', snrDb=' + this.gc_1 + ', confidenceSqi=' + this.hc_1 + ', qualityLevel=' + this.ic_1.toString() + ', effectiveFps=' + this.jc_1 + ', contactOk=' + this.kc_1 + ', selectedRoiIndex=' + this.lc_1 + ', status=' + this.mc_1.toString() + ', spectrumHz=' + toString(this.nc_1) + ', spectrumPower=' + toString(this.oc_1) + ', waveform=' + toString(this.pc_1) + ')';
};
function RespRateEstimate(breathsPerMin, snrDb, confidenceSqi, qualityLevel, effectiveFps, rigidMotionFlag, usedZeroCrossingFallback, status, spectrumHz, spectrumPower, regionWaveforms, breathCount, breathPhase, lastBreathIntervalSec) {
  breathCount = breathCount === VOID ? 0 : breathCount;
  breathPhase = breathPhase === VOID ? BreathPhase_IDLE_getInstance() : breathPhase;
  lastBreathIntervalSec = lastBreathIntervalSec === VOID ? 0.0 : lastBreathIntervalSec;
  this.qc_1 = breathsPerMin;
  this.rc_1 = snrDb;
  this.sc_1 = confidenceSqi;
  this.tc_1 = qualityLevel;
  this.uc_1 = effectiveFps;
  this.vc_1 = rigidMotionFlag;
  this.wc_1 = usedZeroCrossingFallback;
  this.xc_1 = status;
  this.yc_1 = spectrumHz;
  this.zc_1 = spectrumPower;
  this.ad_1 = regionWaveforms;
  this.bd_1 = breathCount;
  this.cd_1 = breathPhase;
  this.dd_1 = lastBreathIntervalSec;
}
protoOf(RespRateEstimate).toString = function () {
  return 'RespRateEstimate(breathsPerMin=' + this.qc_1 + ', snrDb=' + this.rc_1 + ', confidenceSqi=' + this.sc_1 + ', qualityLevel=' + this.tc_1.toString() + ', effectiveFps=' + this.uc_1 + ', rigidMotionFlag=' + this.vc_1 + ', usedZeroCrossingFallback=' + this.wc_1 + ', status=' + this.xc_1.toString() + ', spectrumHz=' + toString(this.yc_1) + ', spectrumPower=' + toString(this.zc_1) + ', regionWaveforms=' + toString(this.ad_1) + ', breathCount=' + this.bd_1 + ', breathPhase=' + this.cd_1.toString() + ', lastBreathIntervalSec=' + this.dd_1 + ')';
};
function ThermalRespRateEstimate(breathsPerMin, snrDb, confidenceSqi, qualityLevel, effectiveFps, roiMeanTempC, roiSwingTempC, minTempC, maxTempC, nucStepClamped, usedZeroCrossingFallback, status, spectrumHz, spectrumPower, waveform, breathCount, breathPhase, lastBreathIntervalSec) {
  breathCount = breathCount === VOID ? 0 : breathCount;
  breathPhase = breathPhase === VOID ? BreathPhase_IDLE_getInstance() : breathPhase;
  lastBreathIntervalSec = lastBreathIntervalSec === VOID ? 0.0 : lastBreathIntervalSec;
  this.ed_1 = breathsPerMin;
  this.fd_1 = snrDb;
  this.gd_1 = confidenceSqi;
  this.hd_1 = qualityLevel;
  this.id_1 = effectiveFps;
  this.jd_1 = roiMeanTempC;
  this.kd_1 = roiSwingTempC;
  this.ld_1 = minTempC;
  this.md_1 = maxTempC;
  this.nd_1 = nucStepClamped;
  this.od_1 = usedZeroCrossingFallback;
  this.pd_1 = status;
  this.qd_1 = spectrumHz;
  this.rd_1 = spectrumPower;
  this.sd_1 = waveform;
  this.td_1 = breathCount;
  this.ud_1 = breathPhase;
  this.vd_1 = lastBreathIntervalSec;
}
protoOf(ThermalRespRateEstimate).toString = function () {
  return 'ThermalRespRateEstimate(breathsPerMin=' + this.ed_1 + ', snrDb=' + this.fd_1 + ', confidenceSqi=' + this.gd_1 + ', qualityLevel=' + this.hd_1.toString() + ', effectiveFps=' + this.id_1 + ', roiMeanTempC=' + this.jd_1 + ', roiSwingTempC=' + this.kd_1 + ', minTempC=' + this.ld_1 + ', maxTempC=' + this.md_1 + ', nucStepClamped=' + this.nd_1 + ', usedZeroCrossingFallback=' + this.od_1 + ', status=' + this.pd_1.toString() + ', spectrumHz=' + toString(this.qd_1) + ', spectrumPower=' + toString(this.rd_1) + ', waveform=' + toString(this.sd_1) + ', breathCount=' + this.td_1 + ', breathPhase=' + this.ud_1.toString() + ', lastBreathIntervalSec=' + this.vd_1 + ')';
};
function DualVitalsSnapshot(mode, elapsedSec, targetDurationSec, progress, heartRate, respRate, thermalRespRate, rrAgreementDeltaBrMin) {
  thermalRespRate = thermalRespRate === VOID ? null : thermalRespRate;
  rrAgreementDeltaBrMin = rrAgreementDeltaBrMin === VOID ? null : rrAgreementDeltaBrMin;
  this.fe_1 = mode;
  this.ge_1 = elapsedSec;
  this.he_1 = targetDurationSec;
  this.ie_1 = progress;
  this.je_1 = heartRate;
  this.ke_1 = respRate;
  this.le_1 = thermalRespRate;
  this.me_1 = rrAgreementDeltaBrMin;
}
protoOf(DualVitalsSnapshot).toString = function () {
  return 'DualVitalsSnapshot(mode=' + this.fe_1.toString() + ', elapsedSec=' + this.ge_1 + ', targetDurationSec=' + this.he_1 + ', progress=' + this.ie_1 + ', heartRate=' + toString_0(this.je_1) + ', respRate=' + toString_0(this.ke_1) + ', thermalRespRate=' + toString_0(this.le_1) + ', rrAgreementDeltaBrMin=' + this.me_1 + ')';
};
function qualityFromSqi(sqi) {
  return sqi >= 0.65 ? SignalQualityLevel_GOOD_getInstance() : sqi >= 0.35 ? SignalQualityLevel_FAIR_getInstance() : SignalQualityLevel_POOR_getInstance();
}
function MeasurementMode_FINGER_PPG_getInstance() {
  MeasurementMode_initEntries();
  return MeasurementMode_FINGER_PPG_instance;
}
function MeasurementMode_DUAL_WEBCAM_RPPG_RR_getInstance() {
  MeasurementMode_initEntries();
  return MeasurementMode_DUAL_WEBCAM_RPPG_RR_instance;
}
function MeasurementMode_RESPIRATORY_ONLY_getInstance() {
  MeasurementMode_initEntries();
  return MeasurementMode_RESPIRATORY_ONLY_instance;
}
function MeasurementMode_THERMAL_ONLY_getInstance() {
  MeasurementMode_initEntries();
  return MeasurementMode_THERMAL_ONLY_instance;
}
function MeasurementMode_CONCURRENT_BACK_PPG_FRONT_RR_getInstance() {
  MeasurementMode_initEntries();
  return MeasurementMode_CONCURRENT_BACK_PPG_FRONT_RR_instance;
}
function SignalQualityLevel_POOR_getInstance() {
  SignalQualityLevel_initEntries();
  return SignalQualityLevel_POOR_instance;
}
function SignalQualityLevel_FAIR_getInstance() {
  SignalQualityLevel_initEntries();
  return SignalQualityLevel_FAIR_instance;
}
function SignalQualityLevel_GOOD_getInstance() {
  SignalQualityLevel_initEntries();
  return SignalQualityLevel_GOOD_instance;
}
function VitalStatus_WAITING_CONTACT_getInstance() {
  VitalStatus_initEntries();
  return VitalStatus_WAITING_CONTACT_instance;
}
function VitalStatus_STABILIZING_getInstance() {
  VitalStatus_initEntries();
  return VitalStatus_STABILIZING_instance;
}
function VitalStatus_MEASURING_getInstance() {
  VitalStatus_initEntries();
  return VitalStatus_MEASURING_instance;
}
function VitalStatus_COMPLETE_getInstance() {
  VitalStatus_initEntries();
  return VitalStatus_COMPLETE_instance;
}
function VitalStatus_LOW_QUALITY_getInstance() {
  VitalStatus_initEntries();
  return VitalStatus_LOW_QUALITY_instance;
}
function BreathPhase_IDLE_getInstance() {
  BreathPhase_initEntries();
  return BreathPhase_IDLE_instance;
}
function BreathPhase_INHALE_getInstance() {
  BreathPhase_initEntries();
  return BreathPhase_INHALE_instance;
}
function BreathPhase_EXHALE_getInstance() {
  BreathPhase_initEntries();
  return BreathPhase_EXHALE_instance;
}
function set_activeWebSession(_set____db54di) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  activeWebSession = _set____db54di;
}
function get_activeWebSession() {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  return activeWebSession;
}
var activeWebSession;
function get_activeBreakAdvisor() {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  return activeBreakAdvisor;
}
var activeBreakAdvisor;
function initVitalsSession(modeId, targetDurationSec, torsoWidth, torsoHeight) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  set_activeWebSession(new VitalsSessionCoordinator(Companion_instance_0.ne(modeId), targetDurationSec, torsoWidth, torsoHeight));
}
function resetVitalsSession() {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeWebSession().e7();
}
function pushFingerPpgRois(timestampMs, rFull, gFull, bFull, rLeft, gLeft, bLeft, rRight, gRight, bRight, rTop, gTop, bTop, rBot, gBot, bBot) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  var tmp = get_activeWebSession();
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp_0 = new Float64Array([rFull, gFull, bFull]);
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp_1 = new Float64Array([rLeft, gLeft, bLeft]);
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp_2 = new Float64Array([rRight, gRight, bRight]);
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp_3 = new Float64Array([rTop, gTop, bTop]);
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp$ret$4 = new Float64Array([rBot, gBot, bBot]);
  tmp.wd(timestampMs, tmp_0, tmp_1, tmp_2, tmp_3, tmp$ret$4);
}
function pushFaceRgb(timestampMs, r, g, b) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeWebSession().xd(timestampMs, r, g, b);
}
function pushTorsoLumaLatin1(timestampMs, lumaCodeUnits) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  pushTorsoLumaLatin1WithShift(timestampMs, lumaCodeUnits, 0.0, false);
}
function pushTorsoLumaLatin1WithShift(timestampMs, lumaCodeUnits, boxDyPatchPx, motionGated) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  var len = lumaCodeUnits.length;
  var floats = new Float32Array(len);
  var inv255 = 1.0 / 255.0;
  var inductionVariable = 0;
  if (inductionVariable < len)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      // Inline function 'kotlin.code' call
      var this_0 = charCodeAt(lumaCodeUnits, i);
      floats[i] = (Char__toInt_impl_vasixd(this_0) & 255) * inv255;
    }
     while (inductionVariable < len);
  get_activeWebSession().yd(timestampMs, floats, boxDyPatchPx, motionGated);
}
function pushThermalTempSample(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeWebSession().zd(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC, false);
}
function pushThermalTempSampleGated(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC, motionGated) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeWebSession().zd(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC, motionGated);
}
function extractFaceDescriptorCsv(rgb32Latin1) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  var desc = FaceProfileMatcher_instance.h9(rgb32Latin1);
  return FaceProfileMatcher_instance.j9(desc);
}
function matchFaceDescriptorJson(queryCsv, candidatesPipeDelimited) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  var q = FaceProfileMatcher_instance.k9(queryCsv);
  if (!(q.length === 96) || isBlank(candidatesPipeDelimited))
    return 'null';
  var cands = ArrayList_init_$Create$_0();
  var _iterator__ex2g4s = split(candidatesPipeDelimited, charArrayOf([_Char___init__impl__6a9atx(124)])).e();
  $l$loop: while (_iterator__ex2g4s.f()) {
    var entry = _iterator__ex2g4s.g();
    var eq = indexOf(entry, _Char___init__impl__6a9atx(61));
    if (eq <= 0)
      continue $l$loop;
    var id = substring(entry, 0, eq);
    var vec = FaceProfileMatcher_instance.k9(substring_0(entry, eq + 1 | 0));
    if (vec.length === 96) {
      cands.a1(to(id, vec));
    }
  }
  var tmp0_elvis_lhs = FaceProfileMatcher_instance.m9(q, cands);
  var tmp;
  if (tmp0_elvis_lhs == null) {
    return 'null';
  } else {
    tmp = tmp0_elvis_lhs;
  }
  var m = tmp;
  var escId = replace(m.z8_1, '"', '\\"');
  var scoreScaled = round(m.a9_1 * 1000.0) / 1000.0;
  var marginScaled = round(m.b9_1 * 1000.0) / 1000.0;
  return '{"profileId":"' + escId + '","score":' + scoreScaled + ',"margin":' + marginScaled + '}';
}
function evalHeadPoseFromMatrixJson(matrixCsv, mirrorHorizontal) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  var parts = split(matrixCsv, charArrayOf([_Char___init__impl__6a9atx(44)]));
  if (parts.m() < 16)
    return 'null';
  var floats = new Float32Array(16);
  var inductionVariable = 0;
  if (inductionVariable < 16)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      // Inline function 'kotlin.text.trim' call
      var this_0 = parts.i(i);
      var tmp$ret$0 = toString(trim(isCharSequence(this_0) ? this_0 : THROW_CCE()));
      var tmp0_elvis_lhs = toDoubleOrNull(tmp$ret$0);
      var tmp;
      if (tmp0_elvis_lhs == null) {
        return 'null';
      } else {
        tmp = tmp0_elvis_lhs;
      }
      var parsed = tmp;
      floats[i] = parsed;
    }
     while (inductionVariable < 16);
  var pose = HeadPoseMath_instance.ea(floats, mirrorHorizontal);
  return '{"yawDeg":' + pose.n9_1 + ',"pitchDeg":' + pose.o9_1 + ',"rollDeg":' + pose.p9_1 + ',' + ('"activeCheek":"' + pose.s9_1 + '","motionGated":' + pose.r9_1 + ',') + ('"freezeProfile":' + HeadPoseMath_instance.fa(pose) + '}');
}
function getVitalsSnapshotJson(forceRecompute) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  return get_activeWebSession().be(forceRecompute);
}
function resetBreakAdvisor(seedBaselineRr, seedBaselineHr) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeBreakAdvisor().q6(seedBaselineRr, seedBaselineHr);
  return get_activeBreakAdvisor().w6();
}
function updateBreakAdvisorJson(timestampMs, subjectPresent, rrBrMin, rrSqi, breathCount, breathPhaseName, lastBreathIntervalSec, motionGated, hrBpm, hrSqi, thermalSwingC) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  // Inline function 'kotlin.text.trim' call
  // Inline function 'kotlin.text.uppercase' call
  // Inline function 'kotlin.js.asDynamic' call
  var phase;
  switch (toString(trim(isCharSequence(breathPhaseName) ? breathPhaseName : THROW_CCE())).toUpperCase()) {
    case 'INHALE':
      phase = BreathPhase_INHALE_getInstance();
      break;
    case 'EXHALE':
      phase = BreathPhase_EXHALE_getInstance();
      break;
    default:
      phase = BreathPhase_IDLE_getInstance();
      break;
  }
  get_activeBreakAdvisor().r6(timestampMs, subjectPresent, rrBrMin, rrSqi, breathCount, phase, lastBreathIntervalSec, motionGated, hrBpm, hrSqi, thermalSwingC);
  return get_activeBreakAdvisor().w6();
}
function snoozeBreakAdvisorJson(durationSec) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeBreakAdvisor().s6(durationSec);
  return get_activeBreakAdvisor().w6();
}
function dismissBreakAdvisorJson(cooldownSec) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeBreakAdvisor().t6(cooldownSec);
  return get_activeBreakAdvisor().w6();
}
function startBreakPacerJson(durationSec) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeBreakAdvisor().u6(durationSec);
  return get_activeBreakAdvisor().w6();
}
function stopBreakPacerJson() {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeBreakAdvisor().v6();
  return get_activeBreakAdvisor().w6();
}
function getBreakAdvisorJson() {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  return get_activeBreakAdvisor().w6();
}
var properties_initialized_JsVitalsBridge_kt_ioxyl7;
function _init_properties_JsVitalsBridge_kt__4kjhg9() {
  if (!properties_initialized_JsVitalsBridge_kt_ioxyl7) {
    properties_initialized_JsVitalsBridge_kt_ioxyl7 = true;
    activeWebSession = new VitalsSessionCoordinator();
    activeBreakAdvisor = new BreakAdvisorEngine();
  }
}
//region block: init
Companion_instance = new Companion();
FaceProfileMatcher_instance = new FaceProfileMatcher();
HeadPoseMath_instance = new HeadPoseMath();
SignalFilters_instance = new SignalFilters();
Companion_instance_0 = new Companion_0();
//endregion
//region block: exports
export {
  initVitalsSession as initVitalsSession,
  resetVitalsSession as resetVitalsSession,
  pushFingerPpgRois as pushFingerPpgRois,
  pushFaceRgb as pushFaceRgb,
  pushTorsoLumaLatin1 as pushTorsoLumaLatin1,
  pushTorsoLumaLatin1WithShift as pushTorsoLumaLatin1WithShift,
  pushThermalTempSample as pushThermalTempSample,
  pushThermalTempSampleGated as pushThermalTempSampleGated,
  extractFaceDescriptorCsv as extractFaceDescriptorCsv,
  matchFaceDescriptorJson as matchFaceDescriptorJson,
  evalHeadPoseFromMatrixJson as evalHeadPoseFromMatrixJson,
  getVitalsSnapshotJson as getVitalsSnapshotJson,
  resetBreakAdvisor as resetBreakAdvisor,
  updateBreakAdvisorJson as updateBreakAdvisorJson,
  snoozeBreakAdvisorJson as snoozeBreakAdvisorJson,
  dismissBreakAdvisorJson as dismissBreakAdvisorJson,
  startBreakPacerJson as startBreakPacerJson,
  stopBreakPacerJson as stopBreakPacerJson,
  getBreakAdvisorJson as getBreakAdvisorJson,
};
//endregion

//# sourceMappingURL=vitals-core-js.mjs.map
