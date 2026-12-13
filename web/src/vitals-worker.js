let api = null;
let backendName = 'uninitialized';

async function loadCoreBackend() {
  if (api) return backendName;
  try {
    const wasmMod = await import('../vendor/vitals-core/wasm/vitals-core-wasm.mjs');
    if (typeof wasmMod.initVitalsSession === 'function') {
      api = wasmMod;
      backendName = 'wasmJs';
      return backendName;
    }
  } catch (err) {
    console.warn('wasmJs backend unavailable, falling back to js(IR):', err);
  }

  const jsMod = await import('../vendor/vitals-core/js/vitals-core-js.mjs');
  api = jsMod;
  backendName = 'js';
  return backendName;
}

function uint8ToLatin1(u8) {
  const CHUNK = 1024;
  let out = '';
  for (let i = 0; i < u8.length; i += CHUNK) {
    out += String.fromCharCode.apply(null, u8.subarray(i, Math.min(i + CHUNK, u8.length)));
  }
  return out;
}

self.onmessage = async (ev) => {
  const msg = ev.data;
  try {
    if (msg.type === 'boot') {
      const backend = await loadCoreBackend();
      api.initVitalsSession(
        msg.mode || 'dual_rppg',
        msg.targetDurationSec ?? 30,
        msg.torsoWidth ?? 80,
        msg.torsoHeight ?? 96
      );
      self.postMessage({ type: 'ready', backend });
      return;
    }

    if (!api) {
      await loadCoreBackend();
      api.initVitalsSession(
        msg.mode || 'dual_rppg',
        msg.targetDurationSec ?? 30,
        msg.torsoWidth ?? 80,
        msg.torsoHeight ?? 96
      );
    }

    if (msg.type === 'init') {
      api.initVitalsSession(
        msg.mode || 'dual_rppg',
        msg.targetDurationSec ?? 30,
        msg.torsoWidth ?? 80,
        msg.torsoHeight ?? 96
      );
      self.postMessage({ type: 'initialized', backend: backendName });
      return;
    }

    if (msg.type === 'reset') {
      api.resetVitalsSession();
      self.postMessage({ type: 'reset_done' });
      return;
    }

    const t0 = performance.now();
    if (msg.type === 'finger_frame') {
      const rois = msg.rois;
      api.pushFingerPpgRois(
        msg.timestampMs,
        rois[0], rois[1], rois[2],
        rois[3], rois[4], rois[5],
        rois[6], rois[7], rois[8],
        rois[9], rois[10], rois[11],
        rois[12], rois[13], rois[14]
      );
    } else if (msg.type === 'dual_frame' || msg.type === 'resp_frame') {
      if (msg.faceRgb) {
        api.pushFaceRgb(msg.timestampMs, msg.faceRgb[0], msg.faceRgb[1], msg.faceRgb[2]);
      }
      if (msg.torsoLuma) {
        const u8 = new Uint8Array(msg.torsoLuma);
        api.pushTorsoLumaLatin1(msg.timestampMs, uint8ToLatin1(u8));
      }
    } else if (msg.type === 'thermal_sample') {
      api.pushThermalTempSample(
        msg.timestampMs,
        msg.roiMeanTempC,
        msg.refMeanTempC ?? Number.NaN,
        msg.minTempC ?? msg.roiMeanTempC,
        msg.maxTempC ?? msg.roiMeanTempC
      );
    }

    const jsonStr = api.getVitalsSnapshotJson(Boolean(msg.forceRecompute));
    const computeMs = performance.now() - t0;
    self.postMessage({
      type: 'snapshot',
      backend: backendName,
      computeMs,
      snapshot: JSON.parse(jsonStr),
    });
  } catch (err) {
    self.postMessage({
      type: 'error',
      message: err?.message || String(err),
    });
  }
};
