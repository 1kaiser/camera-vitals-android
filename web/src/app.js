import { WebcamController, TORSO_PATCH_W, TORSO_PATCH_H } from './webcam-controller.js';
import {
  saveSessionRecord,
  listSessionRecords,
  downloadTextFile,
  exportSnapshotCsv,
} from './storage-export.js';

const TARGET_DURATION_SEC = 30.0;

const els = {
  backendBadge: document.getElementById('backendBadge'),
  swBadge: document.getElementById('swBadge'),
  installBtn: document.getElementById('installBtn'),
  modeTabs: Array.from(document.querySelectorAll('.tab-btn')),
  cameraSelect: document.getElementById('cameraSelect'),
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
  waveformCanvas: document.getElementById('waveformCanvas'),
  spectrumCanvas: document.getElementById('spectrumCanvas'),
  computeMeta: document.getElementById('computeMeta'),
  exportCsvBtn: document.getElementById('exportCsvBtn'),
  exportJsonBtn: document.getElementById('exportJsonBtn'),
  historyList: document.getElementById('historyList'),
};

let currentMode = 'dual_rppg';
let isMeasuring = false;
let workerReady = false;
let workerBackend = 'booting';
let workerBusy = false;
let lastSnapshot = null;
let traceRows = [];
let deferredInstallPrompt = null;
let savedCurrentRun = false;

const worker = new Worker('./src/vitals-worker.js', { type: 'module' });

const cam = new WebcamController({
  videoEl: els.video,
  overlayCanvas: els.overlay,
  onFrameData: (payload) => {
    if (!isMeasuring || !workerReady || workerBusy) return;
    workerBusy = true;
    if (payload.torsoLuma) {
      worker.postMessage(payload, [payload.torsoLuma]);
    } else {
      worker.postMessage(payload);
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
    lastSnapshot,
    traceCount: traceRows.length,
    capabilities: cam.capabilities,
  }),
};

worker.onmessage = (ev) => {
  const msg = ev.data;
  if (msg.type === 'ready') {
    workerReady = true;
    workerBackend = msg.backend;
    els.backendBadge.textContent = `Worker: ${msg.backend}`;
    els.backendBadge.className = 'badge badge-good';
    return;
  }
  if (msg.type === 'snapshot') {
    workerBusy = false;
    lastSnapshot = msg.snapshot;
    els.computeMeta.textContent = `Worker (${msg.backend}): ${msg.computeMs.toFixed(1)} ms/frame`;
    updateDashboard(msg.snapshot);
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

// Service Worker registration + Install PWA prompt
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

async function refreshCameraList() {
  try {
    const devs = await cam.listCameras();
    const prev = els.cameraSelect.value;
    els.cameraSelect.innerHTML = '';
    if (devs.length === 0) {
      const opt = document.createElement('option');
      opt.value = '';
      opt.textContent = 'Default Camera';
      els.cameraSelect.appendChild(opt);
      return;
    }
    devs.forEach((d, idx) => {
      const opt = document.createElement('option');
      opt.value = d.deviceId;
      opt.textContent = d.label || `Camera ${idx + 1}`;
      els.cameraSelect.appendChild(opt);
    });
    if (prev) els.cameraSelect.value = prev;
  } catch (err) {
    console.warn('enumerateDevices failed:', err);
  }
}

async function ensureCameraStarted() {
  if (cam.stream && cam.stream.active) return;
  await cam.startCamera(els.cameraSelect.value);
  await refreshCameraList();
  if (cam.capabilities.deviceId) {
    els.cameraSelect.value = cam.capabilities.deviceId;
  }
}

els.modeTabs.forEach((btn) => {
  btn.addEventListener('click', async () => {
    const nextMode = btn.dataset.mode;
    if (!nextMode || nextMode === currentMode) return;
    currentMode = nextMode;
    els.modeTabs.forEach((b) => b.classList.toggle('active', b === btn));
    cam.setMode(currentMode);
    if (isMeasuring) {
      stopMeasurement();
    }
    if (cam.stream) {
      await cam.startCamera(els.cameraSelect.value);
    }
    worker.postMessage({
      type: 'init',
      mode: currentMode,
      targetDurationSec: TARGET_DURATION_SEC,
      torsoWidth: TORSO_PATCH_W,
      torsoHeight: TORSO_PATCH_H,
    });
    updateModePlaceholders();
  });
});

els.cameraSelect.addEventListener('change', async () => {
  if (cam.stream || isMeasuring) {
    await cam.startCamera(els.cameraSelect.value);
    if (isMeasuring) cam.startCaptureLoop();
  }
});

els.autoRoiBtn.addEventListener('click', async () => {
  await ensureCameraStarted();
  const found = cam.autoFrameFromCurrentVideo();
  cam.drawOverlay(lastSnapshot);
  els.statusLine.textContent = found
    ? 'Auto-framed face & upper torso ROI. Drag any box to adjust manually.'
    : 'No clear face skin cluster found; drag the Cyan (Face) & Green (Torso) boxes manually.';
});

els.torchBtn.addEventListener('click', async () => {
  const ok = await cam.setTorch(!cam.torchEnabled);
  if (ok) {
    els.torchBtn.textContent = cam.torchEnabled ? 'Torch: On' : 'Torch: Off';
  }
});

els.startStopBtn.addEventListener('click', async () => {
  if (isMeasuring) {
    stopMeasurement();
  } else {
    await startMeasurement();
  }
});

els.exportCsvBtn.addEventListener('click', () => {
  if (!lastSnapshot) return;
  exportSnapshotCsv(lastSnapshot, traceRows);
});

els.exportJsonBtn.addEventListener('click', () => {
  if (!lastSnapshot) return;
  const payload = JSON.stringify({ snapshot: lastSnapshot, trace: traceRows }, null, 2);
  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  downloadTextFile(`camera_vitals_${stamp}.json`, 'application/json', payload);
});

async function startMeasurement() {
  try {
    await ensureCameraStarted();
    traceRows = [];
    savedCurrentRun = false;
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
        ? 'Hold fingertip gently over rear camera and LED flash without pressing hard...'
        : 'Sit comfortably and breathe normally facing the camera...';
    cam.startCaptureLoop();
  } catch (err) {
    els.statusLine.textContent = `Could not access camera: ${err.message || err}`;
  }
}

function stopMeasurement() {
  isMeasuring = false;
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
  els.hrMeta.textContent = currentMode === 'resp_only' ? 'Disabled in Torso RR mode' : 'SQI: -- • SNR: -- dB';
  els.rrMeta.textContent = currentMode === 'finger_ppg' ? 'Disabled in Finger PPG mode' : 'SQI: -- • SNR: -- dB';
  applyQualityBadge(els.hrQualityBadge, null, currentMode === 'resp_only' ? 'OFF' : 'WAITING');
  applyQualityBadge(els.rrQualityBadge, null, currentMode === 'finger_ppg' ? 'OFF' : 'WAITING');
}

function updateDashboard(snap) {
  const hr = snap.heartRate;
  const rr = snap.respRate;
  const fps = hr?.effectiveFps || rr?.effectiveFps || 0;

  els.fpsPill.textContent = `FPS: ${fps.toFixed(1)} | Timer: ${snap.elapsedSec.toFixed(1)} / ${snap.targetDurationSec.toFixed(0)}s`;
  els.progressFill.style.width = `${(snap.progress * 100).toFixed(1)}%`;

  if (hr) {
    els.hrValue.textContent = hr.bpm > 0 ? hr.bpm.toFixed(1) : '--';
    els.hrMeta.textContent = `SQI: ${(hr.confidenceSqi * 100).toFixed(0)}% • SNR: ${hr.snrDb.toFixed(1)} dB • Contact: ${hr.contactOk ? 'OK' : 'Wait'}`;
    applyQualityBadge(els.hrQualityBadge, hr);
  } else {
    els.hrValue.textContent = '--';
    applyQualityBadge(els.hrQualityBadge, null, 'OFF');
  }

  if (rr) {
    els.rrValue.textContent = rr.breathsPerMin > 0 ? rr.breathsPerMin.toFixed(1) : '--';
    const zcTag = rr.usedZeroCrossingFallback ? ' • ZC' : '';
    const motTag = rr.rigidMotionFlag ? ' • Motion!' : '';
    els.rrMeta.textContent = `SQI: ${(rr.confidenceSqi * 100).toFixed(0)}% • SNR: ${rr.snrDb.toFixed(1)} dB${zcTag}${motTag}`;
    applyQualityBadge(els.rrQualityBadge, rr);
  } else {
    els.rrValue.textContent = '--';
    applyQualityBadge(els.rrQualityBadge, null, 'OFF');
  }

  traceRows.push({
    t: Math.round(snap.elapsedSec * 1000),
    hr: hr?.bpm > 0 ? hr.bpm : null,
    hrSqi: hr?.confidenceSqi ?? null,
    rr: rr?.breathsPerMin > 0 ? rr.breathsPerMin : null,
    rrSqi: rr?.confidenceSqi ?? null,
  });

  cam.drawOverlay(snap);
  drawWaveforms(hr?.waveform || [], rr?.waveform || []);
  drawSpectra(hr, rr);

  if (snap.progress >= 1.0 && !savedCurrentRun) {
    savedCurrentRun = true;
    saveSessionRecord({
      id: Date.now(),
      timestampMs: Date.now(),
      mode: snap.mode,
      hrBpm: hr?.bpm || null,
      rrBrMin: rr?.breathsPerMin || null,
      hrSqi: hr?.confidenceSqi || 0,
      rrSqi: rr?.confidenceSqi || 0,
    }).then(renderHistory);

    if (!els.continuousToggle.checked) {
      els.statusLine.textContent = '30-second measurement complete. You can export CSV/JSON or start a new run.';
      stopMeasurement();
    }
  }
}

function drawWaveforms(hrWave, rrWave) {
  const c = els.waveformCanvas;
  const ctx = c.getContext('2d');
  const w = c.width;
  const h = c.height;
  ctx.clearRect(0, 0, w, h);

  // Subtle horizontal midline
  ctx.strokeStyle = 'rgba(148, 163, 184, 0.16)';
  ctx.lineWidth = 1;
  ctx.beginPath();
  ctx.moveTo(0, h * 0.5);
  ctx.lineTo(w, h * 0.5);
  ctx.stroke();

  const plotLine = (arr, color, yCenter, ampScale) => {
    if (!arr || arr.length < 2) return;
    ctx.strokeStyle = color;
    ctx.lineWidth = 2;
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

  if (hrWave.length > 1 && rrWave.length > 1) {
    plotLine(hrWave, '#fb7185', h * 0.30, h * 0.085);
    plotLine(rrWave, '#34d399', h * 0.74, h * 0.085);
  } else if (hrWave.length > 1) {
    plotLine(hrWave, '#fb7185', h * 0.50, h * 0.14);
  } else if (rrWave.length > 1) {
    plotLine(rrWave, '#34d399', h * 0.50, h * 0.14);
  }
}

function drawSpectra(hr, rr) {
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

  // Axis baseline
  ctx.strokeStyle = 'rgba(148, 163, 184, 0.25)';
  ctx.lineWidth = 1;
  ctx.beginPath();
  ctx.moveTo(0, h - 18);
  ctx.lineTo(w, h - 18);
  ctx.stroke();

  if (hr?.spectrumHz?.length) {
    drawCurve(hr.spectrumHz, hr.spectrumPower, '#fb7185', 0.667, 3.5);
  }
  if (rr?.spectrumHz?.length) {
    drawCurve(rr.spectrumHz, rr.spectrumPower, '#34d399', 0.1, 1.0);
  }

  ctx.fillStyle = '#94a3b8';
  ctx.font = '11px system-ui, sans-serif';
  ctx.fillText('Normalized FFT Power (HR 40–210 BPM / RR 6–60 br/min)', 10, h - 5);
}

async function renderHistory() {
  const rows = await listSessionRecords(8);
  els.historyList.innerHTML = '';
  if (rows.length === 0) {
    els.historyList.innerHTML = '<li class="history-empty">No saved readings yet.</li>';
    return;
  }
  for (const r of rows) {
    const li = document.createElement('li');
    const dt = new Date(r.timestampMs).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    const hrTxt = r.hrBpm ? `HR ${r.hrBpm.toFixed(1)} BPM` : '';
    const rrTxt = r.rrBrMin ? `RR ${r.rrBrMin.toFixed(1)} br/min` : '';
    const sep = hrTxt && rrTxt ? ' • ' : '';
    li.innerHTML = `<span>${dt} (${r.mode})</span><strong>${hrTxt}${sep}${rrTxt}</strong>`;
    els.historyList.appendChild(li);
  }
}

updateModePlaceholders();
renderHistory();
refreshCameraList();
