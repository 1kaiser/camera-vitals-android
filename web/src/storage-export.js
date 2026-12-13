const DB_NAME = 'camera_vitals_db';
const STORE_NAME = 'sessions';
const DB_VERSION = 1;

function openDb() {
  return new Promise((resolve, reject) => {
    if (!('indexedDB' in globalThis)) {
      resolve(null);
      return;
    }
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME, { keyPath: 'id' });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

export async function saveSessionRecord(record) {
  try {
    const db = await openDb();
    if (!db) return;
    await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readwrite');
      tx.objectStore(STORE_NAME).put(record);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch (err) {
    console.warn('IndexedDB save failed:', err);
  }
}

export async function listSessionRecords(limit = 10) {
  try {
    const db = await openDb();
    if (!db) return [];
    const items = await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readonly');
      const req = tx.objectStore(STORE_NAME).getAll();
      req.onsuccess = () => resolve(req.result || []);
      req.onerror = () => reject(req.error);
    });
    return items.sort((a, b) => b.timestampMs - a.timestampMs).slice(0, limit);
  } catch (err) {
    console.warn('IndexedDB load failed:', err);
    return [];
  }
}

export function downloadTextFile(filename, mimeType, content) {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function exportSnapshotCsv(snapshot, traceRows = []) {
  const lines = [
    '# Camera Vitals Export (General Wellness & Research Only)',
    `# mode=${snapshot.mode},elapsedSec=${snapshot.elapsedSec},hr_bpm=${snapshot.heartRate?.bpm ?? ''},hr_sqi=${snapshot.heartRate?.confidenceSqi ?? ''},rr_br_min=${snapshot.respRate?.breathsPerMin ?? ''},rr_sqi=${snapshot.respRate?.confidenceSqi ?? ''}`,
    'timestamp_ms,hr_bpm,hr_sqi,rr_br_min,rr_sqi',
  ];
  for (const r of traceRows) {
    lines.push(`${r.t},${r.hr ?? ''},${r.hrSqi ?? ''},${r.rr ?? ''},${r.rrSqi ?? ''}`);
  }
  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  downloadTextFile(`camera_vitals_${stamp}.csv`, 'text/csv;charset=utf-8', lines.join('\n'));
}
