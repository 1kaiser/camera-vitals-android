let api = null;
let backendName = 'uninitialized';
let lastBreakEvalMs = -1;
let lastBreakCoach = null;
let hadMultiPerson = false;

function parseBreakJson(jsonStr) {
  if (!jsonStr) return lastBreakCoach;
  lastBreakCoach = JSON.parse(jsonStr);
  return lastBreakCoach;
}

function updateBreakFromSnapshot(snap, msg) {
  if (typeof api?.updateBreakAdvisorJson !== 'function') return lastBreakCoach;
  const wallMs = Number.isFinite(msg.wallTimestampMs) ? msg.wallTimestampMs : msg.timestampMs;
  if (!Number.isFinite(wallMs)) return lastBreakCoach;

  const evalInterval = lastBreakCoach?.pacer?.active ? 180 : 450;
  if (lastBreakEvalMs >= 0 && Math.abs(wallMs - lastBreakEvalMs) < evalInterval) {
    return lastBreakCoach;
  }
  lastBreakEvalMs = wallMs;

  const rr = snap.respRate;
  const thm = snap.thermalRespRate;
  const useThermal = thm && (thm.confidenceSqi >= 0.35 || !rr || rr.breathsPerMin <= 0);
  const rrSrc = useThermal ? thm : rr;
  const hr = snap.heartRate;

  const jsonStr = api.updateBreakAdvisorJson(
    wallMs,
    msg.subjectPresent !== false,
    rrSrc?.breathsPerMin || 0.0,
    rrSrc?.confidenceSqi || 0.0,
    rrSrc?.breathCount || 0,
    rrSrc?.breathPhase || 'IDLE',
    rrSrc?.lastBreathIntervalSec || 0.0,
    Boolean(msg.motionGated || rr?.rigidMotionFlag),
    hr?.bpm || 0.0,
    hr?.confidenceSqi || 0.0,
    thm?.roiSwingTempC ?? Number.NaN
  );
  return parseBreakJson(jsonStr);
}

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
      if (typeof api.resetBreakAdvisor === 'function') {
        lastBreakEvalMs = -1;
        parseBreakJson(api.resetBreakAdvisor(msg.seedBaselineRr ?? 0.0, msg.seedBaselineHr ?? 0.0));
      }
      if (typeof api.initMultiPersonSession === 'function') {
        api.initMultiPersonSession(
          msg.mode || 'dual_rppg',
          msg.targetDurationSec ?? 30,
          msg.torsoWidth ?? 80,
          msg.torsoHeight ?? 96,
          4
        );
      }
      self.postMessage({ type: 'ready', backend, breakCoach: lastBreakCoach });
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
      if (typeof api.resetBreakAdvisor === 'function') {
        lastBreakEvalMs = -1;
        parseBreakJson(api.resetBreakAdvisor(msg.seedBaselineRr ?? 0.0, msg.seedBaselineHr ?? 0.0));
      }
      if (typeof api.initMultiPersonSession === 'function') {
        api.initMultiPersonSession(
          msg.mode || 'dual_rppg',
          msg.targetDurationSec ?? 30,
          msg.torsoWidth ?? 80,
          msg.torsoHeight ?? 96,
          4
        );
      }
    }

    if (msg.type === 'init') {
      api.initVitalsSession(
        msg.mode || 'dual_rppg',
        msg.targetDurationSec ?? 30,
        msg.torsoWidth ?? 80,
        msg.torsoHeight ?? 96
      );
      if (typeof api.initMultiPersonSession === 'function') {
        api.initMultiPersonSession(
          msg.mode || 'dual_rppg',
          msg.targetDurationSec ?? 30,
          msg.torsoWidth ?? 80,
          msg.torsoHeight ?? 96,
          4
        );
      }
      hadMultiPerson = false;
      self.postMessage({ type: 'initialized', backend: backendName });
      return;
    }

    if (msg.type === 'reset') {
      api.resetVitalsSession();
      if (typeof api.resetMultiPersonSession === 'function') {
        api.resetMultiPersonSession();
      }
      hadMultiPerson = false;
      self.postMessage({ type: 'reset_done' });
      return;
    }

    if (msg.type === 'assign_person_profile') {
      if (typeof api.assignMultiPersonProfile === 'function' && msg.trackId > 0) {
        api.assignMultiPersonProfile(msg.trackId, msg.profileId || 'guest', msg.profileName || '', msg.matchConfidence ?? 0.0);
      }
      return;
    }

    if (msg.type === 'break_reset') {
      lastBreakEvalMs = -1;
      if (typeof api.resetBreakAdvisor === 'function') {
        parseBreakJson(api.resetBreakAdvisor(msg.seedBaselineRr ?? 0.0, msg.seedBaselineHr ?? 0.0));
      }
      self.postMessage({ type: 'break_state', requestId: msg.requestId || 0, breakCoach: lastBreakCoach });
      return;
    }

    if (msg.type === 'break_tick') {
      if (typeof api.updateBreakAdvisorJson === 'function') {
        parseBreakJson(api.updateBreakAdvisorJson(
          msg.timestampMs,
          msg.subjectPresent !== false,
          msg.rrBrMin ?? 0.0,
          msg.rrSqi ?? 0.0,
          msg.breathCount ?? 0,
          msg.breathPhase || 'IDLE',
          msg.lastBreathIntervalSec ?? 0.0,
          Boolean(msg.motionGated),
          msg.hrBpm ?? 0.0,
          msg.hrSqi ?? 0.0,
          msg.thermalSwingC ?? Number.NaN
        ));
      }
      self.postMessage({ type: 'break_state', requestId: msg.requestId || 0, breakCoach: lastBreakCoach });
      return;
    }

    if (msg.type === 'break_snooze') {
      if (typeof api.snoozeBreakAdvisorJson === 'function') {
        parseBreakJson(api.snoozeBreakAdvisorJson(msg.durationSec ?? 600.0));
      }
      self.postMessage({ type: 'break_state', requestId: msg.requestId || 0, breakCoach: lastBreakCoach });
      return;
    }

    if (msg.type === 'break_dismiss') {
      if (typeof api.dismissBreakAdvisorJson === 'function') {
        parseBreakJson(api.dismissBreakAdvisorJson(msg.cooldownSec ?? 300.0));
      }
      self.postMessage({ type: 'break_state', requestId: msg.requestId || 0, breakCoach: lastBreakCoach });
      return;
    }

    if (msg.type === 'break_pacer_start') {
      if (typeof api.startBreakPacerJson === 'function') {
        parseBreakJson(api.startBreakPacerJson(msg.durationSec ?? 60.0));
      }
      self.postMessage({ type: 'break_state', requestId: msg.requestId || 0, breakCoach: lastBreakCoach });
      return;
    }

    if (msg.type === 'break_pacer_stop') {
      if (typeof api.stopBreakPacerJson === 'function') {
        parseBreakJson(api.stopBreakPacerJson());
      }
      self.postMessage({ type: 'break_state', requestId: msg.requestId || 0, breakCoach: lastBreakCoach });
      return;
    }

    if (msg.type === 'extract_and_match') {
      const descriptorCsv = api.extractFaceDescriptorCsv(msg.rgb32Latin1);
      let match = null;
      if (msg.candidatesPipe && typeof api.matchFaceDescriptorJson === 'function') {
        const matchStr = api.matchFaceDescriptorJson(descriptorCsv, msg.candidatesPipe);
        if (matchStr && matchStr !== 'null') {
          match = JSON.parse(matchStr);
        }
      }
      self.postMessage({
        type: 'profile_descriptor',
        requestId: msg.requestId || 0,
        purpose: msg.purpose || 'match',
        slotIndex: msg.slotIndex ?? -1,
        trackId: msg.trackId ?? -1,
        name: msg.name || '',
        avatarDataUrl: msg.avatarDataUrl || '',
        descriptorCsv,
        match,
      });
      return;
    }

    const t0 = performance.now();
    if (msg.type === 'finger_frame' || msg.type === 'finger_ppg') {
      const rois = msg.rois15 || msg.rois;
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
        if (typeof api.pushTorsoLumaLatin1WithShift === 'function') {
          api.pushTorsoLumaLatin1WithShift(
            msg.timestampMs,
            uint8ToLatin1(u8),
            msg.boxDyPatchPx ?? 0.0,
            Boolean(msg.motionGated)
          );
        } else {
          api.pushTorsoLumaLatin1(msg.timestampMs, uint8ToLatin1(u8));
        }
      }
    } else if (msg.type === 'thermal_sample') {
      if (typeof api.pushThermalTempSampleGated === 'function') {
        api.pushThermalTempSampleGated(
          msg.timestampMs,
          msg.roiMeanTempC,
          msg.refMeanTempC ?? Number.NaN,
          msg.minTempC ?? msg.roiMeanTempC,
          msg.maxTempC ?? msg.roiMeanTempC,
          Boolean(msg.motionGated)
        );
      } else {
        api.pushThermalTempSample(
          msg.timestampMs,
          msg.roiMeanTempC,
          msg.refMeanTempC ?? Number.NaN,
          msg.minTempC ?? msg.roiMeanTempC,
          msg.maxTempC ?? msg.roiMeanTempC
        );
      }
    }

    let multiPerson = null;
    if (
      (msg.type === 'dual_frame' || msg.type === 'resp_frame') &&
      Array.isArray(msg.multiPeople) &&
      msg.multiPeople.length >= 2 &&
      typeof api.matchOrCreatePersonTrack === 'function'
    ) {
      const usedIds = [];
      for (const p of msg.multiPeople) {
        const fb = p.faceBox;
        const tb = p.torsoBox;
        const tid = api.matchOrCreatePersonTrack(
          msg.timestampMs,
          fb.x, fb.y, fb.w, fb.h,
          tb.x, tb.y, tb.w, tb.h,
          usedIds.join(',')
        );
        if (tid > 0) {
          usedIds.push(tid);
          const lumaStr = p.torsoLuma ? uint8ToLatin1(new Uint8Array(p.torsoLuma)) : '';
          const rgb = p.faceRgb;
          api.pushMultiPersonFrameLatin1(
            tid,
            msg.timestampMs,
            fb.x, fb.y, fb.w, fb.h,
            tb.x, tb.y, tb.w, tb.h,
            Boolean(rgb && rgb.length >= 3),
            rgb?.[0] || 0.0,
            rgb?.[1] || 0.0,
            rgb?.[2] || 0.0,
            lumaStr,
            Boolean(msg.motionGated)
          );
        }
      }
      api.pruneMultiPersonTracks(msg.timestampMs);
      multiPerson = JSON.parse(api.getMultiPersonSnapshotJson(Boolean(msg.forceRecompute)));
      hadMultiPerson = true;
    } else if (hadMultiPerson && (msg.type === 'dual_frame' || msg.type === 'resp_frame')) {
      if (typeof api.pruneMultiPersonTracks === 'function') {
        api.pruneMultiPersonTracks(msg.timestampMs + 5000.0);
      }
      hadMultiPerson = false;
    }

    const jsonStr = api.getVitalsSnapshotJson(Boolean(msg.forceRecompute));
    const snap = JSON.parse(jsonStr);
    const breakCoach = updateBreakFromSnapshot(snap, msg);
    const computeMs = performance.now() - t0;
    self.postMessage({
      type: 'snapshot',
      backend: backendName,
      computeMs,
      snapshot: snap,
      multiPerson,
      breakCoach,
    });
  } catch (err) {
    self.postMessage({
      type: 'error',
      message: err?.message || String(err),
    });
  }
};
