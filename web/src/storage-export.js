const DB_NAME = 'camera_vitals_db';
const STORE_SESSIONS = 'sessions';
const STORE_PROFILES = 'profiles';
const DB_VERSION = 2;

export const DEFAULT_PROFILE = {
  id: 'guest',
  slug: 'guest',
  name: 'Guest',
  avatarDataUrl: '',
  descriptorCsv: '',
  baselineRrBrMin: null,
  baselineHrBpm: null,
  createdAtMs: 0,
  isDefault: true,
};

function sanitizeSlug(name) {
  const s = String(name || 'person')
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_+|_+$/g, '');
  return s || 'person';
}

function openDb() {
  return new Promise((resolve, reject) => {
    if (!('indexedDB' in globalThis)) {
      resolve(null);
      return;
    }
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_SESSIONS)) {
        const s = db.createObjectStore(STORE_SESSIONS, { keyPath: 'id' });
        s.createIndex('by_profile', 'profileId', { unique: false });
      } else {
        const s = req.transaction.objectStore(STORE_SESSIONS);
        if (!s.indexNames.contains('by_profile')) {
          s.createIndex('by_profile', 'profileId', { unique: false });
        }
      }
      if (!db.objectStoreNames.contains(STORE_PROFILES)) {
        db.createObjectStore(STORE_PROFILES, { keyPath: 'id' });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

async function getAllProfilesRaw(db) {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_PROFILES, 'readonly');
    const req = tx.objectStore(STORE_PROFILES).getAll();
    req.onsuccess = () => resolve(req.result || []);
    req.onerror = () => reject(req.error);
  });
}

export async function ensureDefaultProfile() {
  try {
    const db = await openDb();
    if (!db) return [DEFAULT_PROFILE];
    const raw = await getAllProfilesRaw(db);
    if (raw.length === 0) {
      await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_PROFILES, 'readwrite');
        tx.objectStore(STORE_PROFILES).put({ ...DEFAULT_PROFILE, createdAtMs: Date.now() });
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error);
      });
      return [{ ...DEFAULT_PROFILE }];
    }
    return listProfiles();
  } catch (err) {
    console.warn('ensureDefaultProfile failed:', err);
    return [DEFAULT_PROFILE];
  }
}

export async function listProfiles() {
  try {
    const db = await openDb();
    if (!db) return [DEFAULT_PROFILE];
    const items = await getAllProfilesRaw(db);
    if (items.length === 0) return [DEFAULT_PROFILE];
    return items.sort((a, b) => {
      if (a.id === 'guest') return -1;
      if (b.id === 'guest') return 1;
      return (a.createdAtMs || 0) - (b.createdAtMs || 0);
    });
  } catch (err) {
    console.warn('listProfiles failed:', err);
    return [DEFAULT_PROFILE];
  }
}

export async function saveProfile({ name, avatarDataUrl = '', descriptorCsv = '' }) {
  const cleanName = String(name || '').trim() || 'Person';
  const slug = sanitizeSlug(cleanName);
  const id = `${slug}_${Date.now()}`;
  const rec = {
    id,
    slug,
    name: cleanName,
    avatarDataUrl,
    descriptorCsv,
    createdAtMs: Date.now(),
    isDefault: false,
  };
  const db = await openDb();
  if (!db) return rec;
  await new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_PROFILES, 'readwrite');
    tx.objectStore(STORE_PROFILES).put(rec);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
  return rec;
}

export async function updateProfileBaseline(profileId, baselineRrBrMin, baselineHrBpm) {
  if (!profileId) return null;
  try {
    const db = await openDb();
    if (!db) return null;
    return await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_PROFILES, 'readwrite');
      const store = tx.objectStore(STORE_PROFILES);
      const req = store.get(profileId);
      let updated = null;
      req.onsuccess = () => {
        const rec = req.result || (profileId === 'guest' ? { ...DEFAULT_PROFILE, createdAtMs: Date.now() } : null);
        if (!rec) return;
        updated = {
          ...rec,
          baselineRrBrMin: Number.isFinite(baselineRrBrMin) && baselineRrBrMin > 0 ? baselineRrBrMin : (rec.baselineRrBrMin ?? null),
          baselineHrBpm: Number.isFinite(baselineHrBpm) && baselineHrBpm > 0 ? baselineHrBpm : (rec.baselineHrBpm ?? null),
          updatedAtMs: Date.now(),
        };
        store.put(updated);
      };
      tx.oncomplete = () => resolve(updated);
      tx.onerror = () => reject(tx.error);
    });
  } catch (err) {
    console.warn('updateProfileBaseline failed:', err);
    return null;
  }
}

export async function deleteProfile(profileId) {
  if (!profileId || profileId === 'guest') return;
  const db = await openDb();
  if (!db) return;
  await new Promise((resolve, reject) => {
    const tx = db.transaction([STORE_PROFILES, STORE_SESSIONS], 'readwrite');
    tx.objectStore(STORE_PROFILES).delete(profileId);
    const sStore = tx.objectStore(STORE_SESSIONS);
    const req = sStore.getAll();
    req.onsuccess = () => {
      for (const item of req.result || []) {
        if (item.profileId === profileId) {
          sStore.delete(item.id);
        }
      }
    };
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

export async function saveSessionRecord(record) {
  try {
    const db = await openDb();
    if (!db) return;
    const normalized = {
      profileId: 'guest',
      profileName: 'Guest',
      rgbBreathCount: null,
      thermalBreathCount: null,
      rrDelta: null,
      matchScore: null,
      ...record,
    };
    await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_SESSIONS, 'readwrite');
      tx.objectStore(STORE_SESSIONS).put(normalized);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch (err) {
    console.warn('IndexedDB save failed:', err);
  }
}

export async function listSessionRecords(limit = 20, profileId = null) {
  try {
    const db = await openDb();
    if (!db) return [];
    const items = await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_SESSIONS, 'readonly');
      const req = tx.objectStore(STORE_SESSIONS).getAll();
      req.onsuccess = () => resolve(req.result || []);
      req.onerror = () => reject(req.error);
    });
    const filtered = profileId
      ? items.filter((r) => (r.profileId || 'guest') === profileId)
      : items;
    return filtered.sort((a, b) => b.timestampMs - a.timestampMs).slice(0, limit);
  } catch (err) {
    console.warn('IndexedDB load failed:', err);
    return [];
  }
}

export function downloadBlobFile(filename, mimeType, data) {
  const blob = data instanceof Blob ? data : new Blob([data], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function downloadTextFile(filename, mimeType, content) {
  downloadBlobFile(filename, mimeType, content);
}

export function exportSnapshotCsv(snapshot, traceRows = [], profile = DEFAULT_PROFILE) {
  const lines = [
    '# Camera Vitals Export (General Wellness & Research Only)',
    `# profile=${profile.name} (${profile.slug}),mode=${snapshot.mode},elapsedSec=${snapshot.elapsedSec},hr_bpm=${snapshot.heartRate?.bpm ?? ''},rr_br_min=${snapshot.respRate?.breathsPerMin ?? ''},rgb_breaths=${snapshot.respRate?.breathCount ?? ''},thermal_rr_br_min=${snapshot.thermalRespRate?.breathsPerMin ?? ''},thermal_breaths=${snapshot.thermalRespRate?.breathCount ?? ''},rr_delta=${snapshot.rrAgreementDeltaBrMin ?? ''}`,
    'timestamp_ms,hr_bpm,hr_sqi,rr_br_min,rr_sqi,rgb_breaths,thermal_rr_br_min,thermal_sqi,thermal_breaths',
  ];
  for (const r of traceRows) {
    lines.push(
      `${r.t},${r.hr ?? ''},${r.hrSqi ?? ''},${r.rr ?? ''},${r.rrSqi ?? ''},${r.rgbBreaths ?? ''},${r.thermalRr ?? ''},${r.thermalSqi ?? ''},${r.thermalBreaths ?? ''}`
    );
  }
  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  downloadTextFile(`camera_vitals_${profile.slug}_${stamp}.csv`, 'text/csv;charset=utf-8', lines.join('\n'));
}

export function exportProfileHistoryCsv(profile, sessions = []) {
  const lines = [
    '# Camera Vitals Person History Export (General Wellness & Research Only)',
    `# person=${profile.name},slug=${profile.slug},sessions=${sessions.length}`,
    'id,iso_time,mode,facing,hr_bpm,hr_sqi,rgb_rr_br_min,rgb_breaths,rr_sqi,thermal_rr_br_min,thermal_breaths,rr_delta_br_min,match_score',
  ];
  for (const s of sessions) {
    lines.push(
      [
        s.id,
        new Date(s.timestampMs).toISOString(),
        s.mode || '',
        s.facing || '',
        s.hrBpm ?? '',
        s.hrSqi ?? '',
        s.rrBrMin ?? '',
        s.rgbBreathCount ?? '',
        s.rrSqi ?? '',
        s.thermalRrBrMin ?? '',
        s.thermalBreathCount ?? '',
        s.rrDelta ?? '',
        s.matchScore ?? '',
      ].join(',')
    );
  }
  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  downloadTextFile(`vitals_history_${profile.slug}_${stamp}.csv`, 'text/csv;charset=utf-8', lines.join('\n'));
}

export function exportThermalFramesBundle(frames, width, height, meta = {}) {
  if (!frames || frames.length === 0) return;
  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  const frameSize = width * height;
  const packed = new Uint8Array(frames.length * frameSize);
  const csvLines = ['frame_idx,timestamp_ms,roi_mean_c,ref_mean_c,min_c,max_c'];

  frames.forEach((f, idx) => {
    packed.set(f.luma.subarray(0, frameSize), idx * frameSize);
    csvLines.push(
      `${idx},${Math.round(f.timestampMs)},${f.roiMeanTempC.toFixed(3)},${Number.isFinite(f.refMeanTempC) ? f.refMeanTempC.toFixed(3) : ''},${f.minTempC.toFixed(3)},${f.maxTempC.toFixed(3)}`
    );
  });

  const sessionMeta = JSON.stringify(
    {
      width,
      height,
      dtype: 'uint8',
      frameCount: frames.length,
      byteLength: packed.byteLength,
      ...meta,
    },
    null,
    2
  );

  const prefix = meta.profileSlug ? `${meta.profileSlug}_` : '';
  downloadBlobFile(`${prefix}thermal_frames_${width}x${height}_${frames.length}f_${stamp}.bin`, 'application/octet-stream', packed);
  downloadTextFile(`${prefix}thermal_frames_${stamp}.csv`, 'text/csv;charset=utf-8', csvLines.join('\n'));
  downloadTextFile(`${prefix}thermal_session_meta_${stamp}.json`, 'application/json', sessionMeta);
}
