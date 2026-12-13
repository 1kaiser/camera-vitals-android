import {
  WebcamController,
  TORSO_PATCH_W,
  TORSO_PATCH_H,
  THERMAL_CAPTURE_W,
  THERMAL_CAPTURE_H,
} from './webcam-controller.js';
import {
  DEFAULT_PROFILE,
  ensureDefaultProfile,
  listProfiles,
  saveProfile,
  updateProfileBaseline,
  deleteProfile,
  saveSessionRecord,
  listSessionRecords,
  downloadTextFile,
  exportSnapshotCsv,
  exportProfileHistoryCsv,
  exportThermalFramesBundle,
} from './storage-export.js';

const TARGET_DURATION_SEC = 30.0;
const MAX_THERMAL_FRAMES = 900;

const els = {
  fullScreenBtn: document.getElementById('fullScreenBtn'),
  exitFullScreenBtn: document.getElementById('exitFullScreenBtn'),
  fsProfilePill: document.getElementById('fsProfilePill'),
  fsThermalPill: document.getElementById('fsThermalPill'),
  fsFacingPill: document.getElementById('fsFacingPill'),
  overlayHrTile: document.getElementById('overlayHrTile'),
  overlayHrVal: document.getElementById('overlayHrVal'),
  overlayHrMeta: document.getElementById('overlayHrMeta'),
  overlayRrTile: document.getElementById('overlayRrTile'),
  overlayRrVal: document.getElementById('overlayRrVal'),
  overlayRrMeta: document.getElementById('overlayRrMeta'),
  overlayThermalTile: document.getElementById('overlayThermalTile'),
  overlayThermalVal: document.getElementById('overlayThermalVal'),
  overlayThermalMeta: document.getElementById('overlayThermalMeta'),
  overlaySparkline: document.getElementById('overlaySparkline'),
  cardStyleToggleBtn: document.getElementById('cardStyleToggleBtn'),
  lowCpuDeskBtn: document.getElementById('lowCpuDeskBtn'),
  fsBreakPill: document.getElementById('fsBreakPill'),
  fsBreakBanner: document.getElementById('fsBreakBanner'),
  fsBreakTitle: document.getElementById('fsBreakTitle'),
  fsBreakSub: document.getElementById('fsBreakSub'),
  fsBreakPacerBtn: document.getElementById('fsBreakPacerBtn'),
  fsBreakSnoozeBtn: document.getElementById('fsBreakSnoozeBtn'),
  fsBreakDismissBtn: document.getElementById('fsBreakDismissBtn'),
  breakCoachCard: document.getElementById('breakCoachCard'),
  breakStatusBadge: document.getElementById('breakStatusBadge'),
  breakNotifyBtn: document.getElementById('breakNotifyBtn'),
  breakHeadline: document.getElementById('breakHeadline'),
  breakDetail: document.getElementById('breakDetail'),
  breakBaselinePill: document.getElementById('breakBaselinePill'),
  breakDriftPill: document.getElementById('breakDriftPill'),
  breakApneaPill: document.getElementById('breakApneaPill'),
  breakPresencePill: document.getElementById('breakPresencePill'),
  breakPacerBtn: document.getElementById('breakPacerBtn'),
  breakSnoozeBtn: document.getElementById('breakSnoozeBtn'),
  breakDismissBtn: document.getElementById('breakDismissBtn'),
  breakPacerPanel: document.getElementById('breakPacerPanel'),
  pacerRing: document.getElementById('pacerRing'),
  pacerCountdown: document.getElementById('pacerCountdown'),
  pacerPhaseLabel: document.getElementById('pacerPhaseLabel'),
  pacerSyncBadge: document.getElementById('pacerSyncBadge'),
  pacerStopBtn: document.getElementById('pacerStopBtn'),
  backendBadge: document.getElementById('backendBadge'),
  swBadge: document.getElementById('swBadge'),
  installBtn: document.getElementById('installBtn'),
  heroStageCard: document.getElementById('heroStageCard'),
  heroCardTitle: document.getElementById('heroCardTitle'),
  heroDots: Array.from(document.querySelectorAll('.hero-dot')),
  profileAvatar: document.getElementById('profileAvatar'),
  profileSelect: document.getElementById('profileSelect'),
  profileMatchBadge: document.getElementById('profileMatchBadge'),
  profileNameInput: document.getElementById('profileNameInput'),
  enrollLiveBtn: document.getElementById('enrollLiveBtn'),
  enrollPhotoBtn: document.getElementById('enrollPhotoBtn'),
  enrollPhotoInput: document.getElementById('enrollPhotoInput'),
  deleteProfileBtn: document.getElementById('deleteProfileBtn'),
  modeTabs: Array.from(document.querySelectorAll('.tab-btn')),
  cameraSelect: document.getElementById('cameraSelect'),
  mirrorBtn: document.getElementById('mirrorBtn'),
  thermalSelect: document.getElementById('thermalSelect'),
  secondaryRoleSelect: document.getElementById('secondaryRoleSelect'),
  thermalConnectBtn: document.getElementById('thermalConnectBtn'),
  thermalRecBtn: document.getElementById('thermalRecBtn'),
  thermalExportBtn: document.getElementById('thermalExportBtn'),
  stageGrid: document.getElementById('stageGrid'),
  thermalStageFrame: document.getElementById('thermalStageFrame'),
  thermalVideo: document.getElementById('thermalVideo'),
  thermalOverlay: document.getElementById('thermalOverlay'),
  thermalPill: document.getElementById('thermalPill'),
  video: document.getElementById('cameraVideo'),
  overlay: document.getElementById('roiOverlay'),
  fpsPill: document.getElementById('fpsPill'),
  startStopBtn: document.getElementById('startStopBtn'),
  autoRoiBtn: document.getElementById('autoRoiBtn'),
  torchBtn: document.getElementById('torchBtn'),
  continuousToggle: document.getElementById('continuousToggle'),
  progressFill: document.getElementById('progressFill'),
  statusLine: document.getElementById('statusLine'),
  hrValue: document.getElementById('hrValue'),
  hrQualityBadge: document.getElementById('hrQualityBadge'),
  hrMeta: document.getElementById('hrMeta'),
  rrValue: document.getElementById('rrValue'),
  rrQualityBadge: document.getElementById('rrQualityBadge'),
  rrMeta: document.getElementById('rrMeta'),
  thermalKpiRow: document.getElementById('thermalKpiRow'),
  thermalValue: document.getElementById('thermalValue'),
  thermalQualityBadge: document.getElementById('thermalQualityBadge'),
  thermalMeta: document.getElementById('thermalMeta'),
  deltaValue: document.getElementById('deltaValue'),
  deltaQualityBadge: document.getElementById('deltaQualityBadge'),
  deltaMeta: document.getElementById('deltaMeta'),
  waveformCanvas: document.getElementById('waveformCanvas'),
  spectrumCanvas: document.getElementById('spectrumCanvas'),
  computeMeta: document.getElementById('computeMeta'),
  fsGroupStrip: document.getElementById('fsGroupStrip'),
  multiPersonCard: document.getElementById('multiPersonCard'),
  multiCountBadge: document.getElementById('multiCountBadge'),
  multiPersonGrid: document.getElementById('multiPersonGrid'),
  historyTitle: document.getElementById('historyTitle'),
  filterAllToggle: document.getElementById('filterAllToggle'),
  exportPersonCsvBtn: document.getElementById('exportPersonCsvBtn'),
  exportCsvBtn: document.getElementById('exportCsvBtn'),
  exportJsonBtn: document.getElementById('exportJsonBtn'),
  historyList: document.getElementById('historyList'),
};

let currentMode = 'dual_rppg';
let isMeasuring = false;
let userManuallyStopped = false;
let isFullScreenCapture = false;
let enteredBrowserFullscreen = false;
let workerReady = false;
let workerBackend = 'booting';
let workerBusy = false;
let lastSnapshot = null;
let lastMultiPerson = null;
let traceRows = [];
let deferredInstallPrompt = null;
let savedCurrentRun = false;
let nextContinuousLogSec = 30.0;

let profiles = [DEFAULT_PROFILE];
let activeProfile = DEFAULT_PROFILE;
let profileSelectionLocked = false;
let lastMatchScore = null;
let workerReqSeq = 0;

let lastBreakCoach = null;
let lowCpuDeskMode = false;
let desktopAlertsEnabled = false;
let lastNotifiedSeq = 0;
let lastBaselineSaveWallMs = 0;
let lastDaemonPushWallMs = 0;
const pendingBreakResolvers = new Map();

let thermalStream = null;
let thermalTimer = null;
let thermalRecording = false;
let recordedThermalFrames = [];
let secondaryThermalRoi = { x: 0.36, y: 0.34, w: 0.28, h: 0.24 };

const worker = new Worker('./src/vitals-worker.js', { type: 'module' });

function buildCandidatesPipe() {
  return profiles
    .filter((p) => p.descriptorCsv && p.descriptorCsv.length > 10)
    .map((p) => `${p.id}=${p.descriptorCsv}`)
    .join('|');
}

const MULTI_PERSON_COLORS = ['#0284c7', '#10b981', '#f59e0b', '#ec4899'];

function findTrackIdForBox(faceBox, slotIndex) {
  const people = lastMultiPerson?.people;
  if (!Array.isArray(people) || people.length === 0) return 0;
  if (faceBox) {
    const cx = faceBox.x + faceBox.w * 0.5;
    const cy = faceBox.y + faceBox.h * 0.5;
    let bestId = 0;
    let bestD2 = 0.25 * 0.25;
    for (const p of people) {
      if (!p?.faceBox) continue;
      const px = p.faceBox.x + p.faceBox.w * 0.5;
      const py = p.faceBox.y + p.faceBox.h * 0.5;
      const d2 = (px - cx) * (px - cx) + (py - cy) * (py - cy);
      if (d2 < bestD2) {
        bestD2 = d2;
        bestId = p.trackId;
      }
    }
    if (bestId > 0) return bestId;
  }
  return people[slotIndex]?.trackId || 0;
}

const cam = new WebcamController({
  videoEl: els.video,
  overlayCanvas: els.overlay,
  onFrameData: (payload) => {
    if (payload.rawThermalFrame) {
      maybeStoreThermalFrame(payload.timestampMs, payload.rawThermalFrame);
      delete payload.rawThermalFrame;
    }
    if (!isMeasuring || !workerReady || workerBusy) return;
    workerBusy = true;
    const transfers = [];
    if (payload.torsoLuma) transfers.push(payload.torsoLuma);
    if (Array.isArray(payload.multiPeople)) {
      for (const mp of payload.multiPeople) {
        if (mp?.torsoLuma && mp.torsoLuma !== payload.torsoLuma) {
          transfers.push(mp.torsoLuma);
        }
      }
    }
    if (transfers.length > 0) {
      worker.postMessage(payload, transfers);
    } else {
      worker.postMessage(payload);
    }
  },
  onFacePatch: (patchSample) => {
    if (!workerReady || profileSelectionLocked) return;
    const candidatesPipe = buildCandidatesPipe();
    if (!candidatesPipe) return;
    worker.postMessage({
      type: 'extract_and_match',
      requestId: ++workerReqSeq,
      purpose: 'match',
      rgb32Latin1: patchSample.rgb32Latin1,
      candidatesPipe,
    });
  },
  onMultiFacePatches: (patches) => {
    if (!workerReady || !Array.isArray(patches)) return;
    const candidatesPipe = buildCandidatesPipe();
    if (!candidatesPipe) return;
    for (const patch of patches) {
      const trackId = findTrackIdForBox(patch.faceBox, patch.slotIndex);
      if (trackId <= 0) continue;
      worker.postMessage({
        type: 'extract_and_match',
        requestId: ++workerReqSeq,
        purpose: 'match',
        slotIndex: patch.slotIndex,
        trackId,
        rgb32Latin1: patch.rgb32Latin1,
        candidatesPipe,
      });
    }
  },
  onCapabilities: (caps) => {
    els.torchBtn.classList.toggle('hidden', !caps.hasTorch);
    els.torchBtn.textContent = cam.torchEnabled ? 'Torch: On' : 'Torch: Off';
  },
  onError: (err) => {
    els.statusLine.textContent = `Camera error: ${err.message || err}`;
  },
});

window.__VITALS_DEBUG__ = {
  getState: () => ({
    workerReady,
    workerBackend,
    currentMode,
    isMeasuring,
    fullScreenCapture: isFullScreenCapture,
    lowCpuDeskMode,
    desktopAlertsEnabled,
    lastSnapshot,
    multiPerson: lastMultiPerson,
    breakCoach: lastBreakCoach,
    traceCount: traceRows.length,
    thermalConnected: Boolean(thermalStream),
    recordedThermalCount: recordedThermalFrames.length,
    autoTrackEnabled: cam.autoTrackEnabled,
    activeProfile: { id: activeProfile.id, name: activeProfile.name, slug: activeProfile.slug, baselineRrBrMin: activeProfile.baselineRrBrMin ?? null },
    profileCount: profiles.length,
    lastMatchScore,
    capabilities: cam.capabilities,
  }),
  setFullScreenCapture: (enable) => setFullScreenCapture(Boolean(enable)),
  setLowCpuDeskMode: (enable) => applyLowCpuDeskMode(Boolean(enable)),
  injectBreakAdvisorTick: (payload) => sendBreakCommand('break_tick', payload),
  resetBreakAdvisorDebug: (seedBaselineRr = 0, seedBaselineHr = 0) => sendBreakCommand('break_reset', { seedBaselineRr, seedBaselineHr }),
  startBreakPacer: (durationSec = 60) => sendBreakCommand('break_pacer_start', { durationSec }),
  snoozeBreak: (durationSec = 600) => sendBreakCommand('break_snooze', { durationSec }),
  dismissBreak: (cooldownSec = 300) => sendBreakCommand('break_dismiss', { cooldownSec }),
  enrollTestProfile: (name, rgb32Latin1) => new Promise((resolve) => {
    const reqId = ++workerReqSeq;
    const prevHandler = window.__VITALS_DEBUG__._pendingEnrollResolve;
    window.__VITALS_DEBUG__._pendingEnrollResolve = { reqId, resolve, prevHandler };
    worker.postMessage({
      type: 'extract_and_match',
      requestId: reqId,
      purpose: 'enroll',
      name,
      rgb32Latin1,
      avatarDataUrl: '',
      candidatesPipe: '',
    });
  }),
  saveSyntheticSessionForActiveProfile: async () => {
    if (!lastSnapshot) return false;
    await persistSnapshotToDb(lastSnapshot);
    await renderHistory();
    return true;
  },
  setHeroStyle: (style) => applyHeroStyle(style),
};

const HERO_MODE_TITLES = {
  dual_rppg: 'Dual Webcam (HR + RR)',
  resp_only: 'Torso Respiratory Rate',
  finger_ppg: 'Contact Finger PPG',
  thermal_only: 'Thermal Airflow RR',
  dual_cam_ppg_rr: 'Dual-Cam (Back PPG + Front RR)',
};

function applyHeroStyle(style) {
  const resolved = style === 'framed' ? 'framed' : 'overlay';
  document.body.dataset.heroStyle = resolved;
  if (els.cardStyleToggleBtn) {
    els.cardStyleToggleBtn.textContent = resolved === 'framed' ? 'Card: Framed' : 'Card: Overlay';
  }
  try {
    localStorage.setItem('camera_vitals_hero_style', resolved);
  } catch (_) {}
}

function syncHeroChrome() {
  if (els.heroCardTitle) {
    els.heroCardTitle.textContent = HERO_MODE_TITLES[currentMode] || 'Camera Vitals';
  }
  els.heroDots.forEach((d) => {
    d.classList.toggle('active', d.dataset.dotMode === currentMode);
  });
  if (els.heroStageCard) {
    const isThermalRole = (els.secondaryRoleSelect?.value || 'thermal') === 'thermal';
    const thermalWarm = currentMode === 'thermal_only' || (Boolean(thermalStream) && isThermalRole);
    els.heroStageCard.classList.toggle('hero-thermal-tone', thermalWarm);
  }
  if (els.fsProfilePill) {
    const lockTag = profileSelectionLocked ? 'Locked' : (lastMatchScore !== null ? `${Math.round(lastMatchScore * 100)}%` : 'Auto');
    els.fsProfilePill.textContent = `${activeProfile?.name || 'Guest'} • ${lockTag}`;
  }
  if (els.fsThermalPill) {
    const isThermalRole = (els.secondaryRoleSelect?.value || 'thermal') === 'thermal';
    els.fsThermalPill.textContent = thermalStream ? (isThermalRole ? 'Thermal: On' : '2nd PPG: On') : 'Thermal';
  }
  if (els.fsFacingPill) {
    els.fsFacingPill.textContent = cam.mirror ? 'Flip -> Back' : 'Flip -> Front';
  }
  if (els.overlayHrTile) {
    els.overlayHrTile.classList.toggle('hidden', currentMode === 'resp_only' || currentMode === 'thermal_only');
  }
  if (els.overlayRrTile) {
    els.overlayRrTile.classList.toggle('hidden', currentMode === 'finger_ppg' || currentMode === 'thermal_only');
  }
  if (els.overlayThermalTile) {
    const isThermalRole = (els.secondaryRoleSelect?.value || 'thermal') === 'thermal';
    els.overlayThermalTile.classList.toggle('hidden', currentMode !== 'thermal_only' && !(Boolean(thermalStream) && isThermalRole));
  }
}

async function setFullScreenCapture(enable) {
  isFullScreenCapture = Boolean(enable);
  document.body.classList.toggle('fullscreen-capture', isFullScreenCapture);
  if (els.fullScreenBtn) {
    els.fullScreenBtn.textContent = isFullScreenCapture ? 'Exit Full' : 'Full Screen';
  }
  try {
    if (isFullScreenCapture && !document.fullscreenElement && document.documentElement.requestFullscreen) {
      await document.documentElement.requestFullscreen();
      enteredBrowserFullscreen = true;
    } else if (!isFullScreenCapture && document.fullscreenElement && document.exitFullscreen) {
      await document.exitFullscreen();
      enteredBrowserFullscreen = false;
    }
  } catch (_) {
    enteredBrowserFullscreen = false;
  }
  requestAnimationFrame(() => {
    cam._syncOverlaySize();
    cam.drawOverlay(lastSnapshot);
  });
}

els.fullScreenBtn?.addEventListener('click', () => setFullScreenCapture(!isFullScreenCapture));
els.exitFullScreenBtn?.addEventListener('click', () => setFullScreenCapture(false));
els.fsThermalPill?.addEventListener('click', connectSecondaryThermal);
els.fsFacingPill?.addEventListener('click', () => els.mirrorBtn.click());

document.addEventListener('fullscreenchange', () => {
  if (!document.fullscreenElement && enteredBrowserFullscreen && isFullScreenCapture) {
    enteredBrowserFullscreen = false;
    isFullScreenCapture = false;
    document.body.classList.remove('fullscreen-capture');
    if (els.fullScreenBtn) els.fullScreenBtn.textContent = 'Full Screen';
    cam._syncOverlaySize();
    cam.drawOverlay(lastSnapshot);
  }
});

els.cardStyleToggleBtn?.addEventListener('click', () => {
  const cur = document.body.dataset.heroStyle === 'framed' ? 'framed' : 'overlay';
  applyHeroStyle(cur === 'overlay' ? 'framed' : 'overlay');
});

let lastSeededProfileId = null;

function applyLowCpuDeskMode(enable) {
  lowCpuDeskMode = Boolean(enable);
  cam.setLowCpuDeskMode(lowCpuDeskMode);
  if (els.lowCpuDeskBtn) {
    els.lowCpuDeskBtn.textContent = lowCpuDeskMode ? 'Desk Low-CPU: On' : 'Desk Low-CPU: Off';
    els.lowCpuDeskBtn.classList.toggle('active-low-cpu', lowCpuDeskMode);
  }
  try {
    localStorage.setItem('camera_vitals_low_cpu', lowCpuDeskMode ? '1' : '0');
  } catch (_) {}
  if (!lowCpuDeskMode && !document.hidden && lastSnapshot) {
    cam.drawOverlay(lastSnapshot);
    drawWaveforms(lastSnapshot.heartRate?.waveform || [], lastSnapshot.respRate?.waveform || [], lastSnapshot.thermalRespRate?.waveform || []);
    drawOverlaySparkline(lastSnapshot.heartRate?.waveform || [], lastSnapshot.respRate?.waveform || [], lastSnapshot.thermalRespRate?.waveform || []);
    drawSpectra(lastSnapshot.heartRate, lastSnapshot.respRate, lastSnapshot.thermalRespRate);
  }
}

function sendBreakCommand(type, payload = {}) {
  const reqId = ++workerReqSeq;
  return new Promise((resolve) => {
    if (!workerReady) {
      resolve(lastBreakCoach);
      return;
    }
    pendingBreakResolvers.set(reqId, resolve);
    worker.postMessage({ type, requestId: reqId, ...payload });
    setTimeout(() => {
      if (pendingBreakResolvers.has(reqId)) {
        pendingBreakResolvers.delete(reqId);
        resolve(lastBreakCoach);
      }
    }, 1500);
  });
}

function seedBreakAdvisorForActiveProfile(force = false) {
  if (!workerReady || !activeProfile) return;
  if (!force && lastSeededProfileId === activeProfile.id) return;
  lastSeededProfileId = activeProfile.id;
  lastNotifiedSeq = 0;
  sendBreakCommand('break_reset', {
    seedBaselineRr: activeProfile.baselineRrBrMin || 0.0,
    seedBaselineHr: activeProfile.baselineHrBpm || 0.0,
  });
}

function syncDesktopNotifyUi() {
  if (!els.breakNotifyBtn) return;
  const granted = typeof globalThis.Notification === 'function' && globalThis.Notification.permission === 'granted';
  const active = desktopAlertsEnabled && granted;
  els.breakNotifyBtn.textContent = active ? 'OS Alerts: On' : 'OS Alerts: Off';
  els.breakNotifyBtn.classList.toggle('active-notify', active);
}

function maybeFireDesktopNotification(bc) {
  if (!desktopAlertsEnabled || typeof globalThis.Notification !== 'function') return;
  if (globalThis.Notification.permission !== 'granted') return;
  if (!bc || bc.status !== 'SUGGESTED' || !bc.notificationSeq || bc.notificationSeq <= lastNotifiedSeq) return;
  lastNotifiedSeq = bc.notificationSeq;
  try {
    const note = new globalThis.Notification(bc.headline || 'Respiration Break Suggested', {
      body: bc.detail || 'Take a brief breathing recovery break.',
      icon: './icons/icon-192.png',
      tag: 'camera-vitals-break-coach',
      renotify: true,
    });
    note.onclick = () => {
      try { window.focus(); } catch (_) {}
      note.close();
    };
  } catch (_) {}
}

function renderBreakCoach(bc) {
  if (!bc) return;
  lastBreakCoach = bc;
  const st = bc.status || 'CALIBRATING';
  if (els.breakCoachCard) {
    els.breakCoachCard.classList.toggle('break-suggested', st === 'SUGGESTED');
    els.breakCoachCard.classList.toggle('break-pacing', st === 'PACING');
  }
  if (els.breakStatusBadge) {
    els.breakStatusBadge.textContent = st;
    els.breakStatusBadge.className = st === 'SUGGESTED'
      ? 'badge badge-fair'
      : st === 'PACING'
      ? 'badge badge-info'
      : st === 'MONITORING' || st === 'COOLDOWN'
      ? 'badge badge-good'
      : 'badge badge-muted';
  }
  if (els.breakHeadline) els.breakHeadline.textContent = bc.headline || 'Monitoring Breathing';
  if (els.breakDetail) els.breakDetail.textContent = bc.detail || '';
  if (els.breakBaselinePill) {
    els.breakBaselinePill.textContent = bc.baselineReady
      ? `Base: ${bc.baselineRrBrMin.toFixed(1)} br/m`
      : `Calibrating: ${Math.round(bc.baselineSampleSec || 0)}/90s`;
  }
  if (els.breakDriftPill) {
    const sign = bc.rrDriftPct >= 0 ? '+' : '';
    const rollStr = bc.rollingRrBrMin > 0 ? bc.rollingRrBrMin.toFixed(1) : '--';
    els.breakDriftPill.textContent = `Drift: ${sign}${bc.rrDriftPct.toFixed(0)}% (${rollStr})`;
  }
  if (els.breakApneaPill) {
    els.breakApneaPill.textContent = `Pause: ${(bc.lastBreathPauseSec || 0).toFixed(1)}s • CV ${(bc.breathIntervalCv || 0).toFixed(2)}`;
  }
  if (els.breakPresencePill) {
    els.breakPresencePill.textContent = bc.subjectPresent
      ? `Desk: Present (0s away)`
      : `Desk: Away (${Math.round(bc.awaySec || 0)}s / 60s reset)`;
  }

  const pacer = bc.pacer || {};
  const isPacing = Boolean(pacer.active);
  if (els.breakPacerBtn) {
    els.breakPacerBtn.textContent = isPacing ? 'Pacing Active' : 'Start 60s Pacer';
    els.breakPacerBtn.disabled = isPacing;
  }
  if (els.breakSnoozeBtn) els.breakSnoozeBtn.disabled = isPacing;
  if (els.breakDismissBtn) els.breakDismissBtn.disabled = isPacing;

  if (els.breakPacerPanel) {
    els.breakPacerPanel.classList.toggle('hidden', !isPacing);
  }
  if (isPacing) {
    const remSec = Math.max(0, Math.ceil((pacer.totalSec || 60) - (pacer.elapsedSec || 0)));
    const prog = Math.max(0, Math.min(1, pacer.phaseProgress || 0));
    const scale = pacer.targetPhase === 'EXHALE' ? (1.04 - 0.36 * prog) : (0.68 + 0.36 * prog);
    if (els.pacerRing) {
      els.pacerRing.style.transform = `scale(${scale.toFixed(3)})`;
      els.pacerRing.classList.toggle('matched', Boolean(pacer.phaseMatched));
    }
    if (els.pacerCountdown) els.pacerCountdown.textContent = `${remSec}s`;
    if (els.pacerPhaseLabel) els.pacerPhaseLabel.textContent = pacer.promptText || '';
    if (els.pacerSyncBadge) {
      const livePhase = lastSnapshot?.thermalRespRate?.breathPhase || lastSnapshot?.respRate?.breathPhase || 'IDLE';
      els.pacerSyncBadge.textContent = `Sync ${Math.round((pacer.syncRatio || 0) * 100)}% • Live: ${livePhase}`;
      els.pacerSyncBadge.className = pacer.phaseMatched ? 'badge badge-good' : 'badge badge-info';
    }
  }

  if (els.fsBreakPill) {
    els.fsBreakPill.textContent = st === 'SUGGESTED'
      ? `Break: ${bc.reason}`
      : st === 'PACING'
      ? `Pacer: ${Math.max(0, Math.ceil((pacer.totalSec || 60) - (pacer.elapsedSec || 0)))}s`
      : st === 'AWAY'
      ? `Away: ${Math.round(bc.awaySec || 0)}s`
      : `Coach: ${st.charAt(0)}${st.slice(1).toLowerCase()}`;
  }

  if (els.fsBreakBanner) {
    const showBanner = st === 'SUGGESTED' || st === 'PACING';
    els.fsBreakBanner.classList.toggle('hidden', !showBanner);
    if (showBanner) {
      if (els.fsBreakTitle) els.fsBreakTitle.textContent = bc.headline || 'Break Coach';
      if (els.fsBreakSub) els.fsBreakSub.textContent = bc.detail || '';
      if (els.fsBreakPacerBtn) els.fsBreakPacerBtn.textContent = isPacing ? 'End Pacer' : '60s Pacer';
    }
  }

  maybeFireDesktopNotification(bc);

  const nowWall = Date.now();
  if (bc.baselineReady && activeProfile?.id && nowWall - lastBaselineSaveWallMs >= 60000) {
    lastBaselineSaveWallMs = nowWall;
    activeProfile.baselineRrBrMin = bc.baselineRrBrMin;
    if (bc.baselineHrBpm > 40) activeProfile.baselineHrBpm = bc.baselineHrBpm;
    updateProfileBaseline(activeProfile.id, bc.baselineRrBrMin, bc.baselineHrBpm);
  }
  if (
    globalThis.location?.hostname === '127.0.0.1' &&
    globalThis.location?.port === '8765' &&
    nowWall - lastDaemonPushWallMs >= 2500
  ) {
    lastDaemonPushWallMs = nowWall;
    fetch('./api/telemetry', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        profileId: activeProfile?.id || 'guest',
        snapshot: lastSnapshot,
        multiPerson: lastMultiPerson,
        breakCoach: bc,
      }),
    }).catch(() => {});
  }
}

els.lowCpuDeskBtn?.addEventListener('click', () => applyLowCpuDeskMode(!lowCpuDeskMode));
els.breakNotifyBtn?.addEventListener('click', async () => {
  if (typeof globalThis.Notification !== 'function') {
    els.statusLine.textContent = 'Desktop notifications are not supported by this browser context.';
    return;
  }
  if (!desktopAlertsEnabled && globalThis.Notification.permission !== 'granted') {
    const perm = await globalThis.Notification.requestPermission();
    desktopAlertsEnabled = perm === 'granted';
  } else {
    desktopAlertsEnabled = !desktopAlertsEnabled && globalThis.Notification.permission === 'granted';
  }
  try { localStorage.setItem('camera_vitals_os_alerts', desktopAlertsEnabled ? '1' : '0'); } catch (_) {}
  syncDesktopNotifyUi();
});
els.breakPacerBtn?.addEventListener('click', () => sendBreakCommand('break_pacer_start', { durationSec: 60 }));
els.breakSnoozeBtn?.addEventListener('click', () => sendBreakCommand('break_snooze', { durationSec: 600 }));
els.breakDismissBtn?.addEventListener('click', () => sendBreakCommand('break_dismiss', { cooldownSec: 300 }));
els.pacerStopBtn?.addEventListener('click', () => sendBreakCommand('break_pacer_stop'));
els.fsBreakPacerBtn?.addEventListener('click', () => {
  if (lastBreakCoach?.pacer?.active) sendBreakCommand('break_pacer_stop');
  else sendBreakCommand('break_pacer_start', { durationSec: 60 });
});
els.fsBreakSnoozeBtn?.addEventListener('click', () => sendBreakCommand('break_snooze', { durationSec: 600 }));
els.fsBreakDismissBtn?.addEventListener('click', () => sendBreakCommand('break_dismiss', { cooldownSec: 300 }));
els.fsBreakPill?.addEventListener('click', () => {
  if (lastBreakCoach?.pacer?.active) sendBreakCommand('break_pacer_stop');
  else if (lastBreakCoach?.status === 'SUGGESTED') sendBreakCommand('break_pacer_start', { durationSec: 60 });
  else els.breakCoachCard?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
});

document.addEventListener('visibilitychange', () => {
  if (!document.hidden && !lowCpuDeskMode && lastSnapshot) {
    cam.drawOverlay(lastSnapshot);
    drawWaveforms(lastSnapshot.heartRate?.waveform || [], lastSnapshot.respRate?.waveform || [], lastSnapshot.thermalRespRate?.waveform || []);
    drawOverlaySparkline(lastSnapshot.heartRate?.waveform || [], lastSnapshot.respRate?.waveform || [], lastSnapshot.thermalRespRate?.waveform || []);
    drawSpectra(lastSnapshot.heartRate, lastSnapshot.respRate, lastSnapshot.thermalRespRate);
  }
});

worker.onmessage = async (ev) => {
  const msg = ev.data;
  if (msg.type === 'ready') {
    workerReady = true;
    workerBackend = msg.backend;
    els.backendBadge.textContent = `Worker: ${msg.backend}`;
    els.backendBadge.className = 'badge badge-good';
    if (msg.breakCoach) renderBreakCoach(msg.breakCoach);
    seedBreakAdvisorForActiveProfile();
    if (!isMeasuring && !userManuallyStopped) {
      startMeasurement();
    }
    return;
  }
  if (msg.type === 'break_state') {
    if (msg.breakCoach) renderBreakCoach(msg.breakCoach);
    const res = pendingBreakResolvers.get(msg.requestId);
    if (res) {
      pendingBreakResolvers.delete(msg.requestId);
      res(msg.breakCoach);
    }
    return;
  }
  if (msg.type === 'profile_descriptor') {
    if (msg.purpose === 'enroll') {
      const created = await saveProfile({
        name: msg.name,
        avatarDataUrl: msg.avatarDataUrl || '',
        descriptorCsv: msg.descriptorCsv,
      });
      await reloadProfiles(created.id);
      lastMatchScore = 1.0;
      profileSelectionLocked = true;
      updateProfileUi();
      seedBreakAdvisorForActiveProfile(true);
      els.statusLine.textContent = `Enrolled profile "${created.name}" (${created.slug}) into local IndexedDB.`;
      const pending = window.__VITALS_DEBUG__._pendingEnrollResolve;
      if (pending && pending.reqId === msg.requestId) {
        window.__VITALS_DEBUG__._pendingEnrollResolve = null;
        pending.resolve(created);
      }
    } else if (msg.purpose === 'match' && msg.match) {
      if (msg.trackId > 0) {
        const matched = profiles.find((p) => p.id === msg.match.profileId);
        if (matched) {
          worker.postMessage({
            type: 'assign_person_profile',
            trackId: msg.trackId,
            profileId: matched.id,
            profileName: matched.name,
            matchConfidence: msg.match.score ?? 0.0,
          });
        }
      } else if (!profileSelectionLocked) {
        const matched = profiles.find((p) => p.id === msg.match.profileId);
        if (matched) {
          const switched = matched.id !== activeProfile.id;
          activeProfile = matched;
          lastMatchScore = msg.match.score;
          els.profileSelect.value = matched.id;
          updateProfileUi();
          if (switched) seedBreakAdvisorForActiveProfile(true);
          await renderHistory();
        }
      }
    }
    return;
  }
  if (msg.type === 'snapshot') {
    workerBusy = false;
    lastSnapshot = msg.snapshot;
    lastMultiPerson = msg.multiPerson || null;
    els.computeMeta.textContent = `Worker (${msg.backend}): ${msg.computeMs.toFixed(1)} ms/frame`;
    updateDashboard(msg.snapshot, lastMultiPerson);
    if (msg.breakCoach) renderBreakCoach(msg.breakCoach);
    return;
  }
  if (msg.type === 'error') {
    workerBusy = false;
    els.statusLine.textContent = `DSP Worker error: ${msg.message}`;
  }
};

worker.postMessage({
  type: 'boot',
  mode: currentMode,
  targetDurationSec: TARGET_DURATION_SEC,
  torsoWidth: TORSO_PATCH_W,
  torsoHeight: TORSO_PATCH_H,
});

if ('serviceWorker' in navigator) {
  navigator.serviceWorker
    .register('./sw.js', { scope: './' })
    .then(() => {
      els.swBadge.textContent = 'Offline PWA: ready';
      els.swBadge.className = 'badge badge-good';
    })
    .catch((err) => {
      els.swBadge.textContent = 'Offline PWA: unavailable';
      console.warn('SW registration failed:', err);
    });
}

window.addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault();
  deferredInstallPrompt = e;
  els.installBtn.classList.remove('hidden');
});

els.installBtn.addEventListener('click', async () => {
  if (!deferredInstallPrompt) return;
  deferredInstallPrompt.prompt();
  await deferredInstallPrompt.userChoice;
  deferredInstallPrompt = null;
  els.installBtn.classList.add('hidden');
});

async function reloadProfiles(selectId = null) {
  profiles = await ensureDefaultProfile();
  profiles = await listProfiles();
  els.profileSelect.innerHTML = '';
  for (const p of profiles) {
    const opt = document.createElement('option');
    opt.value = p.id;
    opt.textContent = p.name;
    els.profileSelect.appendChild(opt);
  }
  const target = (selectId && profiles.find((p) => p.id === selectId))
    || profiles.find((p) => p.id === activeProfile.id)
    || profiles[0]
    || DEFAULT_PROFILE;
  activeProfile = target;
  els.profileSelect.value = target.id;
  updateProfileUi();
  seedBreakAdvisorForActiveProfile();
  await renderHistory();
}

function updateProfileUi() {
  els.profileAvatar.src = activeProfile.avatarDataUrl || './icons/icon-192.png';
  els.deleteProfileBtn.disabled = activeProfile.id === 'guest' || Boolean(activeProfile.isDefault);
  if (lastMatchScore !== null && !profileSelectionLocked) {
    els.profileMatchBadge.textContent = `Auto ${(lastMatchScore * 100).toFixed(0)}%`;
    els.profileMatchBadge.className = 'badge badge-good';
  } else {
    els.profileMatchBadge.textContent = profileSelectionLocked ? 'Locked' : 'Manual';
    els.profileMatchBadge.className = 'badge badge-muted';
  }
  els.historyTitle.textContent = els.filterAllToggle.checked
    ? 'History DB (All People)'
    : `History DB: ${activeProfile.name}`;
  syncHeroChrome();
}

els.profileSelect.addEventListener('change', async () => {
  const chosen = profiles.find((p) => p.id === els.profileSelect.value) || profiles[0];
  activeProfile = chosen;
  profileSelectionLocked = chosen.id !== 'guest';
  lastMatchScore = null;
  updateProfileUi();
  seedBreakAdvisorForActiveProfile(true);
  await renderHistory();
});

els.filterAllToggle.addEventListener('change', () => {
  updateProfileUi();
  renderHistory();
});

els.enrollLiveBtn.addEventListener('click', async () => {
  if (!workerReady) return;
  await ensureCameraStarted();
  cam.autoFrameFromCurrentVideo();
  const sample = cam.extractFaceSampleFromElement(els.video, cam.faceRoi);
  if (!sample) {
    els.statusLine.textContent = 'Camera frame not ready for live face enrollment.';
    return;
  }
  const name = els.profileNameInput.value.trim() || `Person ${profiles.length}`;
  worker.postMessage({
    type: 'extract_and_match',
    requestId: ++workerReqSeq,
    purpose: 'enroll',
    name,
    rgb32Latin1: sample.rgb32Latin1,
    avatarDataUrl: sample.avatarDataUrl,
    candidatesPipe: '',
  });
});

els.enrollPhotoBtn.addEventListener('click', () => {
  els.enrollPhotoInput.value = '';
  els.enrollPhotoInput.click();
});

els.enrollPhotoInput.addEventListener('change', async () => {
  const file = els.enrollPhotoInput.files?.[0];
  if (!file || !workerReady) return;
  const imgUrl = URL.createObjectURL(file);
  try {
    const img = new Image();
    img.src = imgUrl;
    await img.decode();
    const sample = await cam.extractFaceSampleFromUploadedImage(img);
    if (!sample) {
      els.statusLine.textContent = 'Could not read uploaded photo.';
      return;
    }
    const baseName = file.name.replace(/\.[^.]+$/, '');
    const name = els.profileNameInput.value.trim() || baseName || `Person ${profiles.length}`;
    worker.postMessage({
      type: 'extract_and_match',
      requestId: ++workerReqSeq,
      purpose: 'enroll',
      name,
      rgb32Latin1: sample.rgb32Latin1,
      avatarDataUrl: sample.avatarDataUrl,
      candidatesPipe: '',
    });
  } finally {
    URL.revokeObjectURL(imgUrl);
  }
});

els.deleteProfileBtn.addEventListener('click', async () => {
  if (activeProfile.id === 'guest') return;
  await deleteProfile(activeProfile.id);
  profileSelectionLocked = false;
  lastMatchScore = null;
  await reloadProfiles('guest');
});

els.exportPersonCsvBtn.addEventListener('click', async () => {
  const rows = await listSessionRecords(200, activeProfile.id);
  exportProfileHistoryCsv(activeProfile, rows);
});

async function refreshCameraList() {
  try {
    const devs = await cam.listCameras();
    for (const sel of [els.cameraSelect, els.thermalSelect]) {
      const prev = sel.value;
      sel.innerHTML = '';
      if (devs.length === 0) {
        const opt = document.createElement('option');
        opt.value = '';
        opt.textContent = sel === els.thermalSelect ? 'No Thermal Cam' : 'Default Camera';
        sel.appendChild(opt);
        continue;
      }
      devs.forEach((d, idx) => {
        const opt = document.createElement('option');
        opt.value = d.deviceId;
        opt.textContent = d.label || `Camera ${idx + 1}`;
        sel.appendChild(opt);
      });
      if (prev) sel.value = prev;
      else if (sel === els.thermalSelect && devs.length > 1) sel.selectedIndex = 1;
    }
  } catch (err) {
    console.warn('enumerateDevices failed:', err);
  }
}

let pausedDaemonForWeb = false;

async function ensureCameraStarted() {
  if (cam.stream && cam.stream.active) return;
  if (globalThis.location?.hostname === '127.0.0.1' && globalThis.location?.port === '8765' && !pausedDaemonForWeb) {
    try {
      await fetch('./api/action', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ action: 'pause' }),
      });
      pausedDaemonForWeb = true;
      await new Promise((r) => setTimeout(r, 400));
    } catch (_) {}
  }
  await cam.startCamera(els.cameraSelect.value);
  await refreshCameraList();
  if (cam.capabilities.deviceId) {
    els.cameraSelect.value = cam.capabilities.deviceId;
  }
}

window.addEventListener('pagehide', () => {
  if (pausedDaemonForWeb && navigator.sendBeacon) {
    try {
      navigator.sendBeacon(
        './api/action',
        new Blob([JSON.stringify({ action: 'resume' })], { type: 'application/json' })
      );
    } catch (_) {}
  }
});

function maybeStoreThermalFrame(timestampMs, sample) {
  if (!thermalRecording || recordedThermalFrames.length >= MAX_THERMAL_FRAMES) return;
  recordedThermalFrames.push({
    timestampMs,
    luma: sample.luma,
    roiMeanTempC: sample.roiMeanTempC,
    refMeanTempC: sample.refMeanTempC,
    minTempC: sample.minTempC,
    maxTempC: sample.maxTempC,
  });
  els.thermalRecBtn.textContent = `Stop Rec (${recordedThermalFrames.length})`;
  els.thermalExportBtn.disabled = recordedThermalFrames.length === 0;
}

const secondaryPpgCanvas = document.createElement('canvas');
secondaryPpgCanvas.width = 64;
secondaryPpgCanvas.height = 48;
const secondaryPpgCtx = secondaryPpgCanvas.getContext('2d', { willReadFrequently: true });

async function connectSecondaryThermal() {
  if (thermalStream) {
    stopSecondaryThermal();
    return;
  }
  const deviceId = els.thermalSelect.value;
  const role = els.secondaryRoleSelect?.value || 'thermal';
  try {
    const videoConstraint = role === 'finger_ppg'
      ? (deviceId
          ? { deviceId: { exact: deviceId }, width: { ideal: 640 }, height: { ideal: 480 }, frameRate: { ideal: 60 } }
          : { width: { ideal: 640 }, height: { ideal: 480 }, frameRate: { ideal: 60 } })
      : (deviceId
          ? { deviceId: { exact: deviceId }, width: { ideal: 256 }, height: { ideal: 192 } }
          : { width: { ideal: 256 }, height: { ideal: 192 } });
    thermalStream = await navigator.mediaDevices.getUserMedia({ audio: false, video: videoConstraint });
    els.thermalVideo.srcObject = thermalStream;
    await els.thermalVideo.play();
    els.thermalStageFrame.classList.remove('hidden');
    els.stageGrid.classList.add('dual-stage');
    if (role === 'finger_ppg') {
      currentMode = 'dual_cam_ppg_rr';
      cam.setMode('resp_only');
      els.thermalKpiRow.classList.add('hidden');
      els.thermalConnectBtn.textContent = 'Disconnect 2nd Cam';
      if (workerReady) {
        worker.postMessage({
          type: 'init',
          mode: currentMode,
          targetDurationSec: TARGET_DURATION_SEC,
          torsoWidth: TORSO_PATCH_W,
          torsoHeight: TORSO_PATCH_H,
        });
      }
    } else {
      els.thermalKpiRow.classList.remove('hidden');
      els.thermalConnectBtn.textContent = 'Disconnect Thermal';
    }
    syncHeroChrome();
    startSecondaryThermalLoop();
  } catch (err) {
    els.statusLine.textContent = `Secondary camera error: ${err.message || err}`;
  }
}

function stopSecondaryThermal() {
  if (thermalTimer) {
    clearInterval(thermalTimer);
    thermalTimer = null;
  }
  if (thermalStream) {
    for (const t of thermalStream.getTracks()) {
      try { t.stop(); } catch (_) {}
    }
    thermalStream = null;
  }
  els.thermalVideo.srcObject = null;
  els.thermalStageFrame.classList.add('hidden');
  els.stageGrid.classList.remove('dual-stage');
  els.thermalConnectBtn.textContent = (els.secondaryRoleSelect?.value || 'thermal') === 'finger_ppg'
    ? 'Connect 2nd Cam'
    : 'Connect Thermal';
  if (currentMode === 'dual_cam_ppg_rr') {
    currentMode = 'dual_rppg';
    cam.setMode('dual_rppg');
    if (workerReady) {
      worker.postMessage({
        type: 'init',
        mode: currentMode,
        targetDurationSec: TARGET_DURATION_SEC,
        torsoWidth: TORSO_PATCH_W,
        torsoHeight: TORSO_PATCH_H,
      });
    }
  }
  if (currentMode !== 'thermal_only') {
    els.thermalKpiRow.classList.add('hidden');
  }
  syncHeroChrome();
}

function drawSecondaryThermalOverlay() {
  const c = els.thermalOverlay;
  const role = els.secondaryRoleSelect?.value || 'thermal';
  const vw = els.thermalVideo.videoWidth || (role === 'finger_ppg' ? 320 : 256);
  const vh = els.thermalVideo.videoHeight || (role === 'finger_ppg' ? 240 : 192);
  if (c.width !== vw || c.height !== vh) {
    c.width = vw;
    c.height = vh;
  }
  const ctx = c.getContext('2d');
  ctx.clearRect(0, 0, vw, vh);
  if (role === 'finger_ppg') {
    ctx.strokeStyle = 'rgba(244, 63, 94, 0.85)';
    ctx.lineWidth = 2.5;
    ctx.setLineDash([6, 4]);
    ctx.beginPath();
    ctx.arc(vw * 0.5, vh * 0.5, Math.min(vw, vh) * 0.28, 0, Math.PI * 2);
    ctx.stroke();
    ctx.setLineDash([]);
    return;
  }
  ctx.strokeStyle = '#d97706';
  ctx.lineWidth = 2;
  ctx.strokeRect(
    secondaryThermalRoi.x * vw,
    secondaryThermalRoi.y * vh,
    secondaryThermalRoi.w * vw,
    secondaryThermalRoi.h * vh
  );
}

function startSecondaryThermalLoop() {
  if (thermalTimer) clearInterval(thermalTimer);
  thermalTimer = setInterval(() => {
    if (!thermalStream) return;
    if (!lowCpuDeskMode && !document.hidden) {
      drawSecondaryThermalOverlay();
    }
    const role = els.secondaryRoleSelect?.value || 'thermal';
    const ts = performance.now();
    if (role === 'finger_ppg') {
      if (els.thermalVideo.readyState < 2) return;
      secondaryPpgCtx.drawImage(els.thermalVideo, 0, 0, 64, 48);
      const data = secondaryPpgCtx.getImageData(0, 0, 64, 48).data;
      const rois15 = cam._computeFiveFingerRois(data, 64, 48);
      els.thermalPill.textContent = '2nd Cam: Finger PPG (HR)';
      if (isMeasuring && workerReady) {
        worker.postMessage({ type: 'finger_ppg', timestampMs: ts, wallTimestampMs: ts, subjectPresent: true, rois15 });
      }
      return;
    }
    const sample = cam.sampleThermalFromVideo(els.thermalVideo, secondaryThermalRoi);
    if (!sample) return;
    els.thermalPill.textContent = `Thermal ROI: ${sample.roiMeanTempC.toFixed(1)}°C`;
    maybeStoreThermalFrame(ts, sample);
    if (isMeasuring && workerReady) {
      const present = cam.running ? (cam.subjectPresent || Boolean(sample.locked)) : Boolean(sample.locked);
      worker.postMessage({
        type: 'thermal_sample',
        timestampMs: ts,
        wallTimestampMs: ts,
        subjectPresent: present,
        roiMeanTempC: sample.roiMeanTempC,
        refMeanTempC: sample.refMeanTempC,
        minTempC: sample.minTempC,
        maxTempC: sample.maxTempC,
        motionGated: false,
      });
    }
  }, 33);
}

els.secondaryRoleSelect?.addEventListener('change', () => {
  if (!thermalStream) {
    els.thermalConnectBtn.textContent = els.secondaryRoleSelect.value === 'finger_ppg'
      ? 'Connect 2nd Cam'
      : 'Connect Thermal';
  }
  syncHeroChrome();
});

els.mirrorBtn.addEventListener('click', () => {
  const nextMirror = !cam.mirror;
  cam.setMirror(nextMirror);
  els.mirrorBtn.textContent = nextMirror ? 'Facing: Front' : 'Facing: Back';
});

els.thermalConnectBtn.addEventListener('click', connectSecondaryThermal);

els.thermalRecBtn.addEventListener('click', () => {
  thermalRecording = !thermalRecording;
  if (thermalRecording) {
    recordedThermalFrames = [];
    els.thermalRecBtn.classList.add('active-rec');
    els.thermalRecBtn.textContent = 'Stop Rec (0)';
    els.thermalExportBtn.disabled = true;
  } else {
    els.thermalRecBtn.classList.remove('active-rec');
    els.thermalRecBtn.textContent = `Record Thermal (${recordedThermalFrames.length})`;
    els.thermalExportBtn.disabled = recordedThermalFrames.length === 0;
  }
});

els.thermalExportBtn.addEventListener('click', () => {
  exportThermalFramesBundle(recordedThermalFrames, THERMAL_CAPTURE_W, THERMAL_CAPTURE_H, {
    mode: currentMode,
    facing: cam.mirror ? 'front' : 'back',
    profileSlug: activeProfile.slug,
    profileName: activeProfile.name,
  });
});

els.modeTabs.forEach((btn) => {
  btn.addEventListener('click', async () => {
    const nextMode = btn.dataset.mode;
    if (!nextMode || nextMode === currentMode) return;
    currentMode = nextMode;
    els.modeTabs.forEach((b) => b.classList.toggle('active', b === btn));
    cam.setMode(currentMode);
    els.mirrorBtn.textContent = cam.mirror ? 'Facing: Front' : 'Facing: Back';
    els.thermalKpiRow.classList.toggle('hidden', currentMode !== 'thermal_only' && !thermalStream);
    if (isMeasuring) stopMeasurement();
    if (cam.stream) await cam.startCamera(els.cameraSelect.value);
    worker.postMessage({
      type: 'init',
      mode: currentMode,
      targetDurationSec: TARGET_DURATION_SEC,
      torsoWidth: TORSO_PATCH_W,
      torsoHeight: TORSO_PATCH_H,
    });
    updateModePlaceholders();
    syncHeroChrome();
    if (!userManuallyStopped && workerReady) {
      await startMeasurement();
    }
  });
});

els.cameraSelect.addEventListener('change', async () => {
  if (cam.stream || isMeasuring) {
    await cam.startCamera(els.cameraSelect.value);
    if (isMeasuring) cam.startCaptureLoop();
  }
});

els.autoRoiBtn.addEventListener('click', async () => {
  const nextAuto = !cam.autoTrackEnabled;
  cam.setAutoTrack(nextAuto);
  els.autoRoiBtn.textContent = nextAuto ? 'Auto-Track: On' : 'Auto-Track: Off';
  els.autoRoiBtn.classList.toggle('active-track', nextAuto);
  if (nextAuto) {
    await ensureCameraStarted();
    cam.autoFrameFromCurrentVideo();
    cam.drawOverlay(lastSnapshot);
  }
});

els.torchBtn.addEventListener('click', async () => {
  const ok = await cam.setTorch(!cam.torchEnabled);
  if (ok) els.torchBtn.textContent = cam.torchEnabled ? 'Torch: On' : 'Torch: Off';
});

els.startStopBtn.addEventListener('click', async () => {
  if (isMeasuring) {
    userManuallyStopped = true;
    stopMeasurement();
  } else {
    userManuallyStopped = false;
    await startMeasurement();
  }
});

els.exportCsvBtn.addEventListener('click', () => {
  if (lastSnapshot) exportSnapshotCsv(lastSnapshot, traceRows, activeProfile);
});

els.exportJsonBtn.addEventListener('click', () => {
  if (!lastSnapshot) return;
  const payload = JSON.stringify({ profile: activeProfile, snapshot: lastSnapshot, trace: traceRows }, null, 2);
  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  downloadTextFile(`camera_vitals_${activeProfile.slug}_${stamp}.json`, 'application/json', payload);
});

async function startMeasurement() {
  try {
    await ensureCameraStarted();
    traceRows = [];
    savedCurrentRun = false;
    nextContinuousLogSec = 30.0;
    lastSnapshot = null;
    workerBusy = false;

    worker.postMessage({
      type: 'init',
      mode: currentMode,
      targetDurationSec: TARGET_DURATION_SEC,
      torsoWidth: TORSO_PATCH_W,
      torsoHeight: TORSO_PATCH_H,
    });

    isMeasuring = true;
    els.startStopBtn.textContent = 'Stop Measurement';
    els.startStopBtn.classList.add('stop');
    els.statusLine.textContent =
      currentMode === 'finger_ppg'
        ? `Measuring fingertip PPG for ${activeProfile.name}...`
        : currentMode === 'thermal_only'
        ? `Tracking nasal thermal airflow + breaths for ${activeProfile.name}...`
        : `Auto-tracking Face & Chest HR/RR + breath count for ${activeProfile.name}...`;
    cam.startCaptureLoop();
  } catch (err) {
    els.statusLine.textContent = `Could not access camera: ${err.message || err}`;
  }
}

async function persistSnapshotToDb(snap) {
  const hr = snap.heartRate;
  const rr = snap.respRate;
  const trr = snap.thermalRespRate;
  await saveSessionRecord({
    id: Date.now(),
    timestampMs: Date.now(),
    profileId: activeProfile.id,
    profileName: activeProfile.name,
    mode: snap.mode,
    facing: cam.mirror ? 'front' : 'back',
    hrBpm: hr?.bpm > 0 ? hr.bpm : null,
    rrBrMin: rr?.breathsPerMin > 0 ? rr.breathsPerMin : null,
    rgbBreathCount: rr ? (rr.breathCount ?? 0) : null,
    thermalRrBrMin: trr?.breathsPerMin > 0 ? trr.breathsPerMin : null,
    thermalBreathCount: trr ? (trr.breathCount ?? 0) : null,
    rrDelta: snap.rrAgreementDeltaBrMin ?? null,
    hrSqi: hr?.confidenceSqi || 0,
    rrSqi: rr?.confidenceSqi || (trr?.confidenceSqi || 0),
    matchScore: lastMatchScore,
  });
}

async function persistMultiPersonToDb(multiSnap, baseSnap) {
  if (!multiSnap || !Array.isArray(multiSnap.people) || multiSnap.people.length === 0) return;
  const baseTs = Date.now();
  for (let i = 0; i < multiSnap.people.length; i++) {
    const p = multiSnap.people[i];
    const hr = p.heartRate;
    const rr = p.respRate;
    const resolvedName = (p.profileName && p.profileName.trim()) ? p.profileName.trim() : `Person ${p.trackId || (i + 1)}`;
    const resolvedId = (p.profileId && p.profileId !== 'guest') ? p.profileId : `track-${p.trackId || (i + 1)}`;
    await saveSessionRecord({
      id: baseTs + i,
      timestampMs: baseTs,
      profileId: resolvedId,
      profileName: resolvedName,
      mode: baseSnap.mode,
      facing: cam.mirror ? 'front' : 'back',
      hrBpm: hr?.bpm > 0 ? hr.bpm : null,
      rrBrMin: rr?.breathsPerMin > 0 ? rr.breathsPerMin : null,
      rgbBreathCount: rr ? (rr.breathCount ?? 0) : null,
      thermalRrBrMin: null,
      thermalBreathCount: null,
      rrDelta: null,
      hrSqi: hr?.confidenceSqi || 0,
      rrSqi: rr?.confidenceSqi || 0,
      matchScore: p.matchConfidence ?? null,
    });
  }
}

function stopMeasurement() {
  if (isMeasuring && !savedCurrentRun && lastSnapshot && lastSnapshot.elapsedSec >= 8.0) {
    savedCurrentRun = true;
    const persistPromise = (lastMultiPerson && lastMultiPerson.count >= 2)
      ? persistMultiPersonToDb(lastMultiPerson, lastSnapshot)
      : persistSnapshotToDb(lastSnapshot);
    persistPromise.then(renderHistory);
  }
  isMeasuring = false;
  lastMultiPerson = null;
  if (els.multiPersonCard) els.multiPersonCard.classList.add('hidden');
  if (els.fsGroupStrip) els.fsGroupStrip.classList.add('hidden');
  cam.stopCaptureLoop();
  els.startStopBtn.textContent = 'Start 30s Measurement';
  els.startStopBtn.classList.remove('stop');
}

function applyQualityBadge(badgeEl, metricObj, emptyText = 'WAITING') {
  if (!metricObj) {
    badgeEl.textContent = emptyText;
    badgeEl.className = 'badge badge-muted';
    return;
  }
  const lvl = metricObj.qualityLevel;
  badgeEl.textContent = metricObj.status === 'COMPLETE' ? `DONE • ${lvl}` : `${metricObj.status} • ${lvl}`;
  if (lvl === 'GOOD') badgeEl.className = 'badge badge-good';
  else if (lvl === 'FAIR') badgeEl.className = 'badge badge-fair';
  else badgeEl.className = 'badge badge-poor';
}

function updateModePlaceholders() {
  els.hrValue.textContent = '--';
  els.rrValue.textContent = '--';
  els.thermalValue.textContent = '--';
  els.deltaValue.textContent = '--';
  els.hrMeta.textContent = currentMode === 'resp_only' || currentMode === 'thermal_only' ? 'Disabled in this mode' : 'SQI: -- • SNR: -- dB';
  els.rrMeta.textContent = currentMode === 'finger_ppg' || currentMode === 'thermal_only' ? 'Disabled in this mode' : '0 breaths • IDLE • SQI: --';
  els.thermalMeta.textContent = '0 breaths • IDLE • Swing: -- °C';
  applyQualityBadge(els.hrQualityBadge, null, currentMode === 'resp_only' || currentMode === 'thermal_only' ? 'OFF' : 'WAITING');
  applyQualityBadge(els.rrQualityBadge, null, currentMode === 'finger_ppg' || currentMode === 'thermal_only' ? 'OFF' : 'WAITING');
  applyQualityBadge(els.thermalQualityBadge, null, 'WAITING');
}

function renderMultiPerson(multi) {
  const people = Array.isArray(multi?.people) ? multi.people : [];
  const active = people.length >= 2;
  if (els.multiPersonCard) els.multiPersonCard.classList.toggle('hidden', !active);
  if (els.fsGroupStrip) els.fsGroupStrip.classList.toggle('hidden', !active);
  if (!active) return;

  if (els.multiCountBadge) {
    els.multiCountBadge.textContent = `${people.length} people`;
  }
  if (els.multiPersonGrid) {
    els.multiPersonGrid.innerHTML = '';
    people.forEach((p, idx) => {
      const color = MULTI_PERSON_COLORS[idx % MULTI_PERSON_COLORS.length];
      const name = (p.profileName && p.profileName.trim()) ? p.profileName.trim() : `Person ${p.trackId || (idx + 1)}`;
      const hr = p.heartRate;
      const rr = p.respRate;
      const hrStr = hr?.bpm > 0 ? `${hr.bpm.toFixed(1)} BPM` : '-- BPM';
      const rrStr = rr?.breathsPerMin > 0 ? `${rr.breathsPerMin.toFixed(1)} br/m` : '-- br/m';
      const bCount = rr?.breathCount ?? 0;
      const sqi = Math.round(((rr?.confidenceSqi ?? hr?.confidenceSqi ?? 0) * 100));
      const card = document.createElement('div');
      card.className = 'multi-person-item';
      const head = document.createElement('div');
      head.className = 'mp-head';
      const title = document.createElement('span');
      title.className = 'mp-title';
      const dot = document.createElement('span');
      dot.className = 'mp-dot';
      dot.style.background = color;
      title.appendChild(dot);
      title.appendChild(document.createTextNode(name));
      const badge = document.createElement('span');
      badge.className = `badge ${sqi >= 55 ? 'badge-good' : (sqi >= 30 ? 'badge-fair' : 'badge-muted')}`;
      badge.textContent = `${sqi}% SQI`;
      head.appendChild(title);
      head.appendChild(badge);
      const metrics = document.createElement('div');
      metrics.className = 'mp-metrics';
      const hrSpan = document.createElement('span');
      hrSpan.className = 'mp-metric-val';
      hrSpan.textContent = hrStr;
      const rrSpan = document.createElement('span');
      rrSpan.className = 'mp-metric-val';
      rrSpan.textContent = rrStr;
      metrics.appendChild(hrSpan);
      metrics.appendChild(rrSpan);
      const sub = document.createElement('div');
      sub.className = 'mp-sub';
      sub.textContent = `Track #${p.trackId || (idx + 1)} • ${bCount} breaths`;
      card.appendChild(head);
      card.appendChild(metrics);
      card.appendChild(sub);
      els.multiPersonGrid.appendChild(card);
    });
  }
  if (els.fsGroupStrip) {
    els.fsGroupStrip.innerHTML = '';
    people.forEach((p, idx) => {
      const color = MULTI_PERSON_COLORS[idx % MULTI_PERSON_COLORS.length];
      const name = (p.profileName && p.profileName.trim()) ? p.profileName.trim() : `P${p.trackId || (idx + 1)}`;
      const hrStr = p.heartRate?.bpm > 0 ? p.heartRate.bpm.toFixed(0) : '--';
      const rrStr = p.respRate?.breathsPerMin > 0 ? p.respRate.breathsPerMin.toFixed(1) : '--';
      const chip = document.createElement('span');
      chip.className = 'fs-group-chip';
      const dot = document.createElement('span');
      dot.className = 'mp-dot';
      dot.style.background = color;
      chip.appendChild(dot);
      chip.appendChild(document.createTextNode(`${name}: ${hrStr} BPM · ${rrStr} br/m`));
      els.fsGroupStrip.appendChild(chip);
    });
  }
}

function updateDashboard(snap, multi = null) {
  const hr = snap.heartRate;
  const rr = snap.respRate;
  const trr = snap.thermalRespRate;
  const fps = Math.max(hr?.effectiveFps || 0, rr?.effectiveFps || 0, trr?.effectiveFps || 0);

  els.fpsPill.textContent = `FPS: ${fps.toFixed(1)} | ${snap.elapsedSec.toFixed(1)} / ${snap.targetDurationSec.toFixed(0)}s`;
  els.progressFill.style.width = `${(snap.progress * 100).toFixed(1)}%`;

  if (hr) {
    els.hrValue.textContent = hr.bpm > 0 ? hr.bpm.toFixed(1) : '--';
    els.hrMeta.textContent = `SQI: ${(hr.confidenceSqi * 100).toFixed(0)}% • SNR: ${hr.snrDb.toFixed(1)} dB • Contact: ${hr.contactOk ? 'OK' : 'Wait'}`;
    applyQualityBadge(els.hrQualityBadge, hr);
    if (els.overlayHrVal) els.overlayHrVal.textContent = hr.bpm > 0 ? hr.bpm.toFixed(1) : '--';
    if (els.overlayHrMeta) els.overlayHrMeta.textContent = `SQI ${(hr.confidenceSqi * 100).toFixed(0)}% • ${hr.snrDb.toFixed(1)} dB`;
  } else {
    els.hrValue.textContent = '--';
    applyQualityBadge(els.hrQualityBadge, null, 'OFF');
    if (els.overlayHrVal) els.overlayHrVal.textContent = '--';
    if (els.overlayHrMeta) els.overlayHrMeta.textContent = 'Auto-measuring...';
  }

  if (rr) {
    els.rrValue.textContent = rr.breathsPerMin > 0 ? rr.breathsPerMin.toFixed(1) : '--';
    const bCount = rr.breathCount ?? 0;
    const bPhase = rr.breathPhase || 'IDLE';
    const zcTag = rr.usedZeroCrossingFallback ? ' • ZC' : '';
    const motTag = rr.rigidMotionFlag ? ' • Motion!' : '';
    els.rrMeta.textContent = `${bCount} breaths • ${bPhase} • SQI ${(rr.confidenceSqi * 100).toFixed(0)}%${zcTag}${motTag}`;
    applyQualityBadge(els.rrQualityBadge, rr);
    if (els.overlayRrVal) els.overlayRrVal.textContent = rr.breathsPerMin > 0 ? rr.breathsPerMin.toFixed(1) : '--';
    if (els.overlayRrMeta) els.overlayRrMeta.textContent = `${bCount}b • ${bPhase} • ${(rr.confidenceSqi * 100).toFixed(0)}%`;
  } else {
    els.rrValue.textContent = '--';
    applyQualityBadge(els.rrQualityBadge, null, 'OFF');
    if (els.overlayRrVal) els.overlayRrVal.textContent = '--';
    if (els.overlayRrMeta) els.overlayRrMeta.textContent = '0b • IDLE';
  }

  if (trr) {
    els.thermalKpiRow.classList.remove('hidden');
    els.thermalValue.textContent = trr.breathsPerMin > 0 ? trr.breathsPerMin.toFixed(1) : '--';
    const tbCount = trr.breathCount ?? 0;
    const tbPhase = trr.breathPhase || 'IDLE';
    els.thermalMeta.textContent = `${tbCount} breaths • ${tbPhase} • Swing ${trr.roiSwingTempC.toFixed(2)} °C`;
    applyQualityBadge(els.thermalQualityBadge, trr);
    if (els.overlayThermalTile) els.overlayThermalTile.classList.remove('hidden');
    if (els.overlayThermalVal) els.overlayThermalVal.textContent = trr.breathsPerMin > 0 ? trr.breathsPerMin.toFixed(1) : '--';
    if (els.overlayThermalMeta) els.overlayThermalMeta.textContent = `${tbCount}b • ${tbPhase} • ${trr.roiMeanTempC.toFixed(1)}°C`;
    if (snap.rrAgreementDeltaBrMin !== null && snap.rrAgreementDeltaBrMin !== undefined) {
      els.deltaValue.textContent = snap.rrAgreementDeltaBrMin.toFixed(1);
      els.deltaMeta.textContent = `ROI ${trr.roiMeanTempC.toFixed(1)} °C`;
      if (els.overlayThermalMeta) {
        els.overlayThermalMeta.textContent = `${tbCount}b • ${tbPhase} • Δ${snap.rrAgreementDeltaBrMin.toFixed(1)}`;
      }
    }
  }

  traceRows.push({
    t: Math.round(snap.elapsedSec * 1000),
    hr: hr?.bpm > 0 ? hr.bpm : null,
    hrSqi: hr?.confidenceSqi ?? null,
    rr: rr?.breathsPerMin > 0 ? rr.breathsPerMin : null,
    rrSqi: rr?.confidenceSqi ?? null,
    rgbBreaths: rr?.breathCount ?? null,
    thermalRr: trr?.breathsPerMin > 0 ? trr.breathsPerMin : null,
    thermalSqi: trr?.confidenceSqi ?? null,
    thermalBreaths: trr?.breathCount ?? null,
  });

  if (!lowCpuDeskMode && !document.hidden) {
    cam.drawOverlay(snap, multi);
    drawWaveforms(hr?.waveform || [], rr?.waveform || [], trr?.waveform || []);
    drawOverlaySparkline(hr?.waveform || [], rr?.waveform || [], trr?.waveform || []);
    drawSpectra(hr, rr, trr);
  }
  renderMultiPerson(multi);

  if (snap.progress >= 1.0) {
    if (!els.continuousToggle.checked) {
      if (!savedCurrentRun) {
        savedCurrentRun = true;
        const persistPromise = (multi && multi.count >= 2)
          ? persistMultiPersonToDb(multi, snap)
          : persistSnapshotToDb(snap);
        persistPromise.then(renderHistory);
      }
      els.statusLine.textContent = (multi && multi.count >= 2)
        ? `30-second group measurement complete (${multi.count} people). Logged to IndexedDB.`
        : `30-second measurement complete for ${activeProfile.name}. Logged to IndexedDB.`;
      stopMeasurement();
    } else if (snap.elapsedSec >= nextContinuousLogSec) {
      nextContinuousLogSec = snap.elapsedSec + 30.0;
      const persistPromise = (multi && multi.count >= 2)
        ? persistMultiPersonToDb(multi, snap)
        : persistSnapshotToDb(snap);
      persistPromise.then(renderHistory);
    }
  }
}

function drawOverlaySparkline(hrWave, rrWave, thermalWave) {
  const c = els.overlaySparkline;
  if (!c) return;
  const ctx = c.getContext('2d');
  const w = c.width;
  const h = c.height;
  ctx.clearRect(0, 0, w, h);

  ctx.strokeStyle = 'rgba(255, 255, 255, 0.18)';
  ctx.lineWidth = 1;
  ctx.beginPath();
  ctx.moveTo(0, h * 0.5);
  ctx.lineTo(w, h * 0.5);
  ctx.stroke();

  const plotCurve = (arr, color, yCenter, ampScale) => {
    if (!arr || arr.length < 2) return;
    ctx.strokeStyle = color;
    ctx.lineWidth = 2.0;
    ctx.beginPath();
    for (let i = 0; i < arr.length; i++) {
      const x = (i / (arr.length - 1)) * w;
      const clamped = Math.max(-3.0, Math.min(3.0, arr[i]));
      const y = yCenter - clamped * ampScale;
      if (i === 0) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    }
    ctx.stroke();
  };

  const curves = [];
  if (hrWave.length > 1) curves.push([hrWave, '#fda4af']);
  if (rrWave.length > 1) curves.push([rrWave, '#6ee7b7']);
  if (thermalWave.length > 1) curves.push([thermalWave, '#fcd34d']);
  if (curves.length === 1) {
    plotCurve(curves[0][0], curves[0][1], h * 0.50, h * 0.14);
  } else if (curves.length === 2) {
    plotCurve(curves[0][0], curves[0][1], h * 0.34, h * 0.10);
    plotCurve(curves[1][0], curves[1][1], h * 0.70, h * 0.10);
  } else if (curves.length >= 3) {
    plotCurve(curves[0][0], curves[0][1], h * 0.24, h * 0.08);
    plotCurve(curves[1][0], curves[1][1], h * 0.52, h * 0.08);
    plotCurve(curves[2][0], curves[2][1], h * 0.78, h * 0.08);
  }
}

function drawWaveforms(hrWave, rrWave, thermalWave) {
  const c = els.waveformCanvas;
  const ctx = c.getContext('2d');
  const w = c.width;
  const h = c.height;
  ctx.clearRect(0, 0, w, h);

  ctx.strokeStyle = 'rgba(100, 116, 139, 0.22)';
  ctx.lineWidth = 1;
  ctx.beginPath();
  ctx.moveTo(0, h * 0.5);
  ctx.lineTo(w, h * 0.5);
  ctx.stroke();

  const plotLine = (arr, color, yCenter, ampScale) => {
    if (!arr || arr.length < 2) return;
    ctx.strokeStyle = color;
    ctx.lineWidth = 2.4;
    ctx.beginPath();
    for (let i = 0; i < arr.length; i++) {
      const x = (i / (arr.length - 1)) * w;
      const clamped = Math.max(-3.0, Math.min(3.0, arr[i]));
      const y = yCenter - clamped * ampScale;
      if (i === 0) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    }
    ctx.stroke();
  };

  const active = [];
  if (hrWave.length > 1) active.push([hrWave, '#e11d48']);
  if (rrWave.length > 1) active.push([rrWave, '#059669']);
  if (thermalWave.length > 1) active.push([thermalWave, '#d97706']);

  if (active.length === 1) {
    plotLine(active[0][0], active[0][1], h * 0.50, h * 0.14);
  } else if (active.length === 2) {
    plotLine(active[0][0], active[0][1], h * 0.30, h * 0.085);
    plotLine(active[1][0], active[1][1], h * 0.74, h * 0.085);
  } else if (active.length === 3) {
    plotLine(active[0][0], active[0][1], h * 0.20, h * 0.06);
    plotLine(active[1][0], active[1][1], h * 0.50, h * 0.06);
    plotLine(active[2][0], active[2][1], h * 0.80, h * 0.06);
  }
}

function drawSpectra(hr, rr, trr) {
  const c = els.spectrumCanvas;
  const ctx = c.getContext('2d');
  const w = c.width;
  const h = c.height;
  ctx.clearRect(0, 0, w, h);

  const drawCurve = (hzArr, pwrArr, color, minHz, maxHz) => {
    if (!hzArr || hzArr.length < 2) return;
    ctx.strokeStyle = color;
    ctx.lineWidth = 2;
    ctx.beginPath();
    for (let i = 0; i < hzArr.length; i++) {
      const x = ((hzArr[i] - minHz) / Math.max(0.01, maxHz - minHz)) * w;
      const y = h - 18 - pwrArr[i] * (h - 30);
      if (i === 0) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    }
    ctx.stroke();
  };

  ctx.strokeStyle = 'rgba(100, 116, 139, 0.25)';
  ctx.lineWidth = 1;
  ctx.beginPath();
  ctx.moveTo(0, h - 18);
  ctx.lineTo(w, h - 18);
  ctx.stroke();

  if (hr?.spectrumHz?.length) drawCurve(hr.spectrumHz, hr.spectrumPower, '#e11d48', 0.667, 3.5);
  if (rr?.spectrumHz?.length) drawCurve(rr.spectrumHz, rr.spectrumPower, '#059669', 0.1, 1.0);
  if (trr?.spectrumHz?.length) drawCurve(trr.spectrumHz, trr.spectrumPower, '#d97706', 0.1, 1.0);

  ctx.fillStyle = '#64748b';
  ctx.font = '11px system-ui, sans-serif';
  ctx.fillText('Normalized FFT Power (HR 40–210 BPM / RR 6–60 br/min)', 10, h - 5);
}

async function renderHistory() {
  const filterId = els.filterAllToggle.checked ? null : activeProfile.id;
  const rows = await listSessionRecords(12, filterId);
  els.historyList.innerHTML = '';
  if (rows.length === 0) {
    els.historyList.innerHTML = `<li class="history-empty">No saved readings for ${els.filterAllToggle.checked ? 'any person' : activeProfile.name} yet.</li>`;
    return;
  }
  for (const r of rows) {
    const li = document.createElement('li');
    const dt = new Date(r.timestampMs).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
    const parts = [];
    if (r.hrBpm) parts.push(`HR ${r.hrBpm.toFixed(1)}`);
    if (r.rrBrMin) parts.push(`RGB ${r.rrBrMin.toFixed(1)} (${r.rgbBreathCount ?? 0}b)`);
    if (r.thermalRrBrMin) parts.push(`Thm ${r.thermalRrBrMin.toFixed(1)} (${r.thermalBreathCount ?? 0}b)`);
    const left = els.filterAllToggle.checked ? `${r.profileName || 'Guest'} • ${dt}` : `${dt} (${r.mode})`;
    li.innerHTML = `<span>${left}</span><strong>${parts.join(' • ')}</strong>`;
    els.historyList.appendChild(li);
  }
}

applyHeroStyle((() => {
  try { return localStorage.getItem('camera_vitals_hero_style') || 'overlay'; } catch (_) { return 'overlay'; }
})());
try {
  if (localStorage.getItem('camera_vitals_low_cpu') === '1') applyLowCpuDeskMode(true);
  desktopAlertsEnabled = localStorage.getItem('camera_vitals_os_alerts') === '1' &&
    typeof globalThis.Notification === 'function' &&
    globalThis.Notification.permission === 'granted';
} catch (_) {}
syncDesktopNotifyUi();
syncHeroChrome();
updateModePlaceholders();
reloadProfiles();
refreshCameraList();
