import fs from 'node:fs';
import path from 'node:path';
import readline from 'node:readline';
import { fileURLToPath, pathToFileURL } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const coreJsPath = path.resolve(__dirname, '../web/vendor/vitals-core/js/vitals-core-js.mjs');

if (!fs.existsSync(coreJsPath)) {
  console.error(JSON.stringify({ ok: false, error: `Missing compiled core at ${coreJsPath}` }));
  process.exit(1);
}

const api = await import(pathToFileURL(coreJsPath).href);

let lastBreakEvalMs = -1;
let lastBreakCoach = JSON.parse(api.getBreakAdvisorJson());
let latestSnapshot = null;
let latestMultiPerson = null;
let hadMultiPerson = false;

function parseBreak(jsonStr) {
  if (!jsonStr) return lastBreakCoach;
  lastBreakCoach = JSON.parse(jsonStr);
  return lastBreakCoach;
}

function updateBreakFromSnapshot(snap, msg) {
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
  return parseBreak(jsonStr);
}

function handleCommand(cmd) {
  const id = cmd.id ?? null;
  switch (cmd.type) {
    case 'init': {
      api.initVitalsSession(
        cmd.mode || 'dual_rppg',
        cmd.targetDurationSec ?? 30.0,
        cmd.torsoWidth ?? 80,
        cmd.torsoHeight ?? 96
      );
      if (typeof api.initMultiPersonSession === 'function') {
        api.initMultiPersonSession(
          cmd.mode || 'dual_rppg',
          cmd.targetDurationSec ?? 30.0,
          cmd.torsoWidth ?? 80,
          cmd.torsoHeight ?? 96,
          4
        );
      }
      latestSnapshot = null;
      latestMultiPerson = null;
      hadMultiPerson = false;
      if (cmd.seedBaselineRr !== undefined || cmd.resetAdvisor) {
        lastBreakEvalMs = -1;
        parseBreak(api.resetBreakAdvisor(cmd.seedBaselineRr ?? 0.0, cmd.seedBaselineHr ?? 0.0));
      }
      return { id, ok: true, snapshot: latestSnapshot, multiPerson: latestMultiPerson, breakCoach: lastBreakCoach };
    }
    case 'reset': {
      api.resetVitalsSession();
      if (typeof api.resetMultiPersonSession === 'function') {
        api.resetMultiPersonSession();
      }
      latestSnapshot = null;
      latestMultiPerson = null;
      hadMultiPerson = false;
      return { id, ok: true, snapshot: null, multiPerson: null, breakCoach: lastBreakCoach };
    }
    case 'dual_frame':
    case 'resp_frame': {
      const ts = cmd.timestampMs;
      if (Array.isArray(cmd.faceRgb) && cmd.faceRgb.length >= 3) {
        api.pushFaceRgb(ts, cmd.faceRgb[0], cmd.faceRgb[1], cmd.faceRgb[2]);
      }
      if (typeof cmd.torsoLumaB64 === 'string' && cmd.torsoLumaB64.length > 0) {
        const lumaBuf = Buffer.from(cmd.torsoLumaB64, 'base64');
        api.pushTorsoLumaLatin1WithShift(
          ts,
          lumaBuf.toString('latin1'),
          cmd.boxDyPatchPx ?? 0.0,
          Boolean(cmd.motionGated)
        );
      }
      if (
        Array.isArray(cmd.multiPeople) &&
        cmd.multiPeople.length >= 2 &&
        typeof api.matchOrCreatePersonTrack === 'function'
      ) {
        const usedIds = [];
        for (const p of cmd.multiPeople) {
          const fb = p.faceBox;
          const tb = p.torsoBox;
          const tid = api.matchOrCreatePersonTrack(
            ts,
            fb.x, fb.y, fb.w, fb.h,
            tb.x, tb.y, tb.w, tb.h,
            usedIds.join(',')
          );
          if (tid > 0) {
            usedIds.push(tid);
            const lumaStr = (typeof p.torsoLumaB64 === 'string' && p.torsoLumaB64.length > 0)
              ? Buffer.from(p.torsoLumaB64, 'base64').toString('latin1')
              : '';
            const rgb = p.faceRgb;
            api.pushMultiPersonFrameLatin1(
              tid,
              ts,
              fb.x, fb.y, fb.w, fb.h,
              tb.x, tb.y, tb.w, tb.h,
              Boolean(rgb && rgb.length >= 3),
              rgb?.[0] || 0.0,
              rgb?.[1] || 0.0,
              rgb?.[2] || 0.0,
              lumaStr,
              Boolean(cmd.motionGated)
            );
          }
        }
        api.pruneMultiPersonTracks(ts);
        latestMultiPerson = JSON.parse(api.getMultiPersonSnapshotJson(Boolean(cmd.forceRecompute)));
        hadMultiPerson = true;
      } else {
        if (hadMultiPerson && typeof api.pruneMultiPersonTracks === 'function') {
          api.pruneMultiPersonTracks(ts + 5000.0);
        }
        hadMultiPerson = false;
        latestMultiPerson = null;
      }
      const snap = JSON.parse(api.getVitalsSnapshotJson(Boolean(cmd.forceRecompute)));
      latestSnapshot = snap;
      const breakCoach = updateBreakFromSnapshot(snap, cmd);
      return { id, ok: true, snapshot: snap, multiPerson: latestMultiPerson, breakCoach };
    }
    case 'break_reset': {
      lastBreakEvalMs = -1;
      parseBreak(api.resetBreakAdvisor(cmd.seedBaselineRr ?? 0.0, cmd.seedBaselineHr ?? 0.0));
      return { id, ok: true, breakCoach: lastBreakCoach };
    }
    case 'break_tick': {
      parseBreak(
        api.updateBreakAdvisorJson(
          cmd.timestampMs,
          cmd.subjectPresent !== false,
          cmd.rrBrMin ?? 0.0,
          cmd.rrSqi ?? 0.0,
          cmd.breathCount ?? 0,
          cmd.breathPhase || 'IDLE',
          cmd.lastBreathIntervalSec ?? 0.0,
          Boolean(cmd.motionGated),
          cmd.hrBpm ?? 0.0,
          cmd.hrSqi ?? 0.0,
          cmd.thermalSwingC ?? Number.NaN
        )
      );
      return { id, ok: true, breakCoach: lastBreakCoach };
    }
    case 'break_snooze': {
      parseBreak(api.snoozeBreakAdvisorJson(cmd.durationSec ?? 600.0));
      return { id, ok: true, breakCoach: lastBreakCoach };
    }
    case 'break_dismiss': {
      parseBreak(api.dismissBreakAdvisorJson(cmd.cooldownSec ?? 300.0));
      return { id, ok: true, breakCoach: lastBreakCoach };
    }
    case 'break_pacer_start': {
      parseBreak(api.startBreakPacerJson(cmd.durationSec ?? 60.0));
      return { id, ok: true, breakCoach: lastBreakCoach };
    }
    case 'break_pacer_stop': {
      parseBreak(api.stopBreakPacerJson());
      return { id, ok: true, breakCoach: lastBreakCoach };
    }
    case 'status': {
      parseBreak(api.getBreakAdvisorJson());
      return { id, ok: true, snapshot: latestSnapshot, multiPerson: latestMultiPerson, breakCoach: lastBreakCoach };
    }
    default:
      return { id, ok: false, error: `Unknown command: ${cmd.type}` };
  }
}

const rl = readline.createInterface({ input: process.stdin, crlfDelay: Infinity });
rl.on('line', (line) => {
  const trimmed = line.trim();
  if (!trimmed) return;
  try {
    const cmd = JSON.parse(trimmed);
    const resp = handleCommand(cmd);
    process.stdout.write(JSON.stringify(resp) + '\n');
  } catch (err) {
    process.stdout.write(JSON.stringify({ ok: false, error: err?.message || String(err) }) + '\n');
  }
});

rl.on('close', () => {
  process.exit(0);
});
