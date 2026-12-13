export const TORSO_PATCH_W = 80;
export const TORSO_PATCH_H = 96;
export const THERMAL_CAPTURE_W = 160;
export const THERMAL_CAPTURE_H = 120;
const PROFILE_PATCH_SZ = 32;

function bytesToLatin1(u8) {
  const CHUNK = 1024;
  let out = '';
  for (let i = 0; i < u8.length; i += CHUNK) {
    out += String.fromCharCode.apply(null, u8.subarray(i, Math.min(i + CHUNK, u8.length)));
  }
  return out;
}

export class WebcamController {
  constructor({ videoEl, overlayCanvas, onFrameData, onCapabilities, onError, onFacePatch, onMultiFacePatches }) {
    this.video = videoEl;
    this.overlay = overlayCanvas;
    this.overlayCtx = overlayCanvas.getContext('2d');

    this.onFrameData = onFrameData;
    this.onCapabilities = onCapabilities;
    this.onError = onError;
    this.onFacePatch = onFacePatch;
    this.onMultiFacePatches = onMultiFacePatches;

    this.sampleCanvas = document.createElement('canvas');
    this.sampleCanvas.width = 160;
    this.sampleCanvas.height = 120;
    this.sampleCtx = this.sampleCanvas.getContext('2d', { willReadFrequently: true });

    this.torsoCanvas = document.createElement('canvas');
    this.torsoCanvas.width = TORSO_PATCH_W;
    this.torsoCanvas.height = TORSO_PATCH_H;
    this.torsoCtx = this.torsoCanvas.getContext('2d', { willReadFrequently: true });

    this.facePatchCanvas = document.createElement('canvas');
    this.facePatchCanvas.width = PROFILE_PATCH_SZ;
    this.facePatchCanvas.height = PROFILE_PATCH_SZ;
    this.facePatchCtx = this.facePatchCanvas.getContext('2d', { willReadFrequently: true });

    this.avatarCanvas = document.createElement('canvas');
    this.avatarCanvas.width = 128;
    this.avatarCanvas.height = 128;
    this.avatarCtx = this.avatarCanvas.getContext('2d');

    this.stream = null;
    this.videoTrack = null;
    this.capabilities = { hasTorch: false, hasExposureLock: false, label: '' };
    this.torchEnabled = false;
    this.mirror = true;
    this.mode = 'dual_rppg';
    this.running = false;
    this.rvfcHandle = null;
    this.rafHandle = null;

    this.faceRoi = { x: 0.38, y: 0.12, w: 0.24, h: 0.24 };
    this.torsoRoi = { x: 0.16, y: 0.42, w: 0.68, h: 0.50 };
    this.thermalRoi = { x: 0.36, y: 0.34, w: 0.28, h: 0.24 };
    this.detectedPeople = [];
    this.autoTrackEnabled = true;
    this.roiLocked = false;
    this.dragTarget = null;
    this.dragOffset = { dx: 0, dy: 0 };

    this._frameSeq = 0;
    this._prevTorsoCyPx = null;
    this._prevTrackTsMs = null;
    this.lastFaceSeenMs = 0;
    this.subjectPresent = true;
    this.lowCpuDeskMode = false;
    this._bgIntervalId = null;
    this._lastProcessedMs = 0;
    this._loopStartWallMs = 0;
    this._lastFrameWallMs = 0;
    this._lastEmittedTsMs = 0;
    this._faceDetector = typeof globalThis.FaceDetector === 'function'
      ? new globalThis.FaceDetector({ fastMode: true, maxDetectedFaces: 4 })
      : null;
    this._detectorBusy = false;

    this._bindPointerEvents();
  }

  async listCameras() {
    if (!navigator.mediaDevices?.enumerateDevices) return [];
    const devices = await navigator.mediaDevices.enumerateDevices();
    return devices.filter((d) => d.kind === 'videoinput');
  }

  async startCamera(deviceId = '') {
    this.stopCamera();
    if (!navigator.mediaDevices?.getUserMedia) {
      throw new Error('navigator.mediaDevices.getUserMedia is not supported in this browser.');
    }

    const videoConstraints = {
      width: { ideal: 640 },
      height: { ideal: 480 },
      frameRate: { ideal: 60 },
    };
    if (deviceId) {
      videoConstraints.deviceId = { exact: deviceId };
    } else if (this.mode === 'finger_ppg' || !this.mirror) {
      videoConstraints.facingMode = { ideal: 'environment' };
    } else {
      videoConstraints.facingMode = { ideal: 'user' };
    }

    this.stream = await navigator.mediaDevices.getUserMedia({
      audio: false,
      video: videoConstraints,
    });

    this.video.srcObject = this.stream;
    await this.video.play();

    this.videoTrack = this.stream.getVideoTracks()[0] || null;
    const caps = typeof this.videoTrack?.getCapabilities === 'function'
      ? this.videoTrack.getCapabilities()
      : {};
    if (caps.frameRate?.max && caps.frameRate.max > 30) {
      try {
        await this.videoTrack.applyConstraints({ frameRate: { ideal: caps.frameRate.max } });
      } catch (_) {}
    }
    const settings = typeof this.videoTrack?.getSettings === 'function'
      ? this.videoTrack.getSettings()
      : {};

    this.capabilities = {
      hasTorch: Boolean(caps.torch),
      hasExposureLock: Array.isArray(caps.exposureMode) && caps.exposureMode.includes('manual'),
      label: this.videoTrack?.label || 'Camera',
      deviceId: settings.deviceId || deviceId || '',
      width: this.video.videoWidth || settings.width || 640,
      height: this.video.videoHeight || settings.height || 480,
    };

    if (this.mode === 'finger_ppg' && this.capabilities.hasTorch) {
      await this.setTorch(true);
    }

    this.video.classList.toggle('mirrored', this.mirror && this.mode !== 'finger_ppg');
    this._syncOverlaySize();
    this.onCapabilities?.(this.capabilities);
  }

  stopCamera() {
    this.stopCaptureLoop();
    if (this.stream) {
      for (const t of this.stream.getTracks()) {
        try { t.stop(); } catch (_) {}
      }
      this.stream = null;
    }
    this.videoTrack = null;
    this.torchEnabled = false;
    this.video.srcObject = null;
  }

  async setTorch(on) {
    if (!this.videoTrack || !this.capabilities.hasTorch) return false;
    try {
      await this.videoTrack.applyConstraints({ advanced: [{ torch: Boolean(on) }] });
      this.torchEnabled = Boolean(on);
      return true;
    } catch (err) {
      console.warn('Torch toggle failed:', err);
      return false;
    }
  }

  setMode(mode) {
    this.mode = mode;
    if (mode === 'finger_ppg') {
      this.mirror = false;
    }
    this._prevTorsoCyPx = null;
    this._prevTrackTsMs = null;
    this.video.classList.toggle('mirrored', this.mirror && mode !== 'finger_ppg');
  }

  setMirror(mirrored) {
    this.mirror = Boolean(mirrored);
    this.video.classList.toggle('mirrored', this.mirror && this.mode !== 'finger_ppg');
    this.drawOverlay(null);
  }

  setAutoTrack(enabled) {
    this.autoTrackEnabled = Boolean(enabled);
    if (this.autoTrackEnabled) {
      this.roiLocked = false;
    }
    this.drawOverlay(null);
  }

  setLowCpuDeskMode(enabled) {
    this.lowCpuDeskMode = Boolean(enabled);
    if (!this.lowCpuDeskMode && this.running && !(typeof document !== 'undefined' && document.hidden)) {
      this.drawOverlay(null);
    }
  }

  _applyDetectedFaceBox(detected, smooth = true) {
    const alpha = smooth ? 0.22 : 1.0;
    const targetFw = Math.min(0.45, Math.max(0.16, detected.w));
    const targetFh = Math.min(0.42, Math.max(0.16, detected.h));
    const targetFx = Math.min(0.96 - targetFw, Math.max(0.04, detected.x));
    const targetFy = Math.min(0.62 - targetFh, Math.max(0.02, detected.y));

    if (smooth) {
      this.faceRoi = {
        x: this.faceRoi.x + alpha * (targetFx - this.faceRoi.x),
        y: this.faceRoi.y + alpha * (targetFy - this.faceRoi.y),
        w: this.faceRoi.w + alpha * (targetFw - this.faceRoi.w),
        h: this.faceRoi.h + alpha * (targetFh - this.faceRoi.h),
      };
    } else {
      this.faceRoi = { x: targetFx, y: targetFy, w: targetFw, h: targetFh };
    }

    const f = this.faceRoi;
    const tw = Math.min(0.88, Math.max(0.40, 2.5 * f.w));
    const th = Math.min(0.58, Math.max(0.30, 1.4 * f.h));
    const tx = Math.min(0.96 - tw, Math.max(0.04, f.x + f.w * 0.5 - tw * 0.5));
    const ty = Math.min(0.97 - th, Math.max(f.y + f.h * 0.92, f.y + f.h + 0.03));
    this.torsoRoi = { x: tx, y: ty, w: tw, h: th };
  }

  _detectMultipleSkinFaceBoxesFromSample(data, sw, sh, maxFaces = 4) {
    const gw = 40;
    const gh = 28;
    const maxScanY = Math.floor(sh * 0.68);
    const hits = new Uint16Array(gw * gh);
    const xScale = gw / sw;
    const yScale = gh / Math.max(1, maxScanY);

    for (let y = 2; y < maxScanY; y++) {
      const gy = Math.min(gh - 1, Math.floor(y * yScale));
      const rowOff = gy * gw;
      for (let x = 4; x < sw - 4; x++) {
        const idx = (y * sw + x) * 4;
        const r = data[idx];
        const g = data[idx + 1];
        const b = data[idx + 2];
        const yLuma = 0.299 * r + 0.587 * g + 0.114 * b;
        const cb = 128 - 0.168736 * r - 0.331264 * g + 0.5 * b;
        const cr = 128 + 0.5 * r - 0.418688 * g - 0.081312 * b;
        if (yLuma > 45 && r > g && cb >= 75 && cb <= 132 && cr >= 131 && cr <= 176) {
          const gx = Math.min(gw - 1, Math.floor(x * xScale));
          hits[rowOff + gx]++;
        }
      }
    }

    const mask = new Uint8Array(gw * gh);
    let totalActive = 0;
    for (let i = 0; i < hits.length; i++) {
      if (hits[i] >= 3) {
        mask[i] = 1;
        totalActive++;
      }
    }
    if (totalActive < 10) return [];

    const visited = new Uint8Array(gw * gh);
    const queue = new Int16Array(gw * gh);
    const blobs = [];
    for (let i = 0; i < gw * gh; i++) {
      if (!mask[i] || visited[i]) continue;
      let qh = 0;
      let qt = 0;
      queue[qt++] = i;
      visited[i] = 1;
      let minGx = gw, maxGx = 0, minGy = gh, maxGy = 0, area = 0;
      while (qh < qt) {
        const cur = queue[qh++];
        const cx = cur % gw;
        const cy = (cur / gw) | 0;
        area++;
        if (cx < minGx) minGx = cx;
        if (cx > maxGx) maxGx = cx;
        if (cy < minGy) minGy = cy;
        if (cy > maxGy) maxGy = cy;
        const neighbors = [
          cx > 0 ? cur - 1 : -1,
          cx + 1 < gw ? cur + 1 : -1,
          cy > 0 ? cur - gw : -1,
          cy + 1 < gh ? cur + gw : -1,
        ];
        for (const nb of neighbors) {
          if (nb >= 0 && mask[nb] && !visited[nb]) {
            visited[nb] = 1;
            queue[qt++] = nb;
          }
        }
      }
      if (area >= 12) {
        const rawW = (maxGx - minGx + 1) / gw;
        const rawH = ((maxGy - minGy + 1) / gh) * 0.68;
        const aspect = rawW / Math.max(0.01, rawH);
        if (aspect >= 0.35 && aspect <= 2.6) {
          const fw = Math.min(0.42, Math.max(0.11, rawW));
          const fh = Math.min(0.38, Math.max(0.13, rawH));
          const x0 = Math.min(0.96 - fw, Math.max(0.03, (minGx + maxGx + 1) * 0.5 / gw - fw * 0.5));
          const y0 = Math.min(0.56 - fh, Math.max(0.02, (minGy / gh) * 0.68));
          blobs.push({ x: x0, y: y0, w: fw, h: fh, area });
        }
      }
    }

    if (blobs.length <= 1) {
      const single = this._detectSkinFaceBoxFromSample(data, sw, sh);
      return single ? [single] : [];
    }

    blobs.sort((a, b) => (a.x + a.w * 0.5) - (b.x + b.w * 0.5));
    return blobs.slice(0, maxFaces).map(({ x, y, w, h }) => ({ x, y, w, h }));
  }

  _computeNonOverlappingPeople(faceBoxes) {
    if (!faceBoxes || faceBoxes.length === 0) return [];
    const sorted = [...faceBoxes]
      .map((f) => ({
        x: Math.min(0.96 - f.w, Math.max(0.02, f.x)),
        y: Math.min(0.66 - f.h, Math.max(0.02, f.y)),
        w: Math.min(0.45, Math.max(0.10, f.w)),
        h: Math.min(0.42, Math.max(0.12, f.h)),
      }))
      .sort((a, b) => (a.x + a.w * 0.5) - (b.x + b.w * 0.5))
      .slice(0, 4);

    if (sorted.length === 1) {
      return [{ faceBox: sorted[0], torsoBox: this.torsoRoi }];
    }

    const torsos = sorted.map((f) => {
      const tw = Math.min(0.65, Math.max(0.18, 2.2 * f.w));
      const th = Math.min(0.56, Math.max(0.28, 1.4 * f.h));
      const tx = Math.min(0.96 - tw, Math.max(0.02, f.x + f.w * 0.5 - tw * 0.5));
      const ty = Math.min(0.97 - th, Math.max(f.y + f.h * 0.92, f.y + f.h + 0.03));
      return { x: tx, y: ty, w: tw, h: th };
    });

    for (let i = 0; i < sorted.length - 1; i++) {
      const cxL = sorted[i].x + sorted[i].w * 0.5;
      const cxR = sorted[i + 1].x + sorted[i + 1].w * 0.5;
      const midX = Math.min(0.85, Math.max(0.15, 0.5 * (cxL + cxR)));

      const maxRight = Math.min(0.96, Math.max(0.14, midX - 0.01));
      let lx0 = Math.min(maxRight - 0.12, Math.max(0.02, torsos[i].x));
      let lx1 = Math.min(torsos[i].x + torsos[i].w, maxRight);
      if (lx1 - lx0 < 0.12) {
        lx0 = Math.max(0.02, lx1 - 0.12);
        lx1 = Math.min(0.98, Math.max(lx1, lx0 + 0.12));
      }
      torsos[i] = { x: lx0, y: torsos[i].y, w: Math.max(0.10, lx1 - lx0), h: torsos[i].h };

      const minLeft = Math.min(0.86, Math.max(0.04, midX + 0.01));
      const rx1Orig = Math.min(0.98, Math.max(0.14, torsos[i + 1].x + torsos[i + 1].w));
      let rx0 = Math.min(0.86, Math.max(torsos[i + 1].x, minLeft));
      let rx1 = rx1Orig;
      if (rx1 - rx0 < 0.12) {
        rx1 = Math.min(0.98, rx0 + 0.12);
        rx0 = Math.min(rx0, rx1 - 0.12);
      }
      torsos[i + 1] = { x: rx0, y: torsos[i + 1].y, w: Math.max(0.10, rx1 - rx0), h: torsos[i + 1].h };
    }

    return sorted.map((faceBox, idx) => ({ faceBox, torsoBox: torsos[idx] }));
  }

  _updateDetectedPeople(rawFaceBoxes) {
    if (!rawFaceBoxes || rawFaceBoxes.length === 0) return;
    if (rawFaceBoxes.length === 1) {
      if (this.autoTrackEnabled && !this.roiLocked) {
        this._applyDetectedFaceBox(rawFaceBoxes[0], true);
      }
      this.detectedPeople = [{ faceBox: { ...this.faceRoi }, torsoBox: { ...this.torsoRoi } }];
      return;
    }
    const sorted = [...rawFaceBoxes].sort((a, b) => (a.x + a.w * 0.5) - (b.x + b.w * 0.5)).slice(0, 4);
    const prev = this.detectedPeople;
    const smoothedFaces = sorted.map((fb, idx) => {
      const p = prev.length === sorted.length ? prev[idx]?.faceBox : null;
      if (p && Math.abs((p.x + p.w * 0.5) - (fb.x + fb.w * 0.5)) < 0.18) {
        return {
          x: p.x + 0.28 * (fb.x - p.x),
          y: p.y + 0.28 * (fb.y - p.y),
          w: p.w + 0.28 * (fb.w - p.w),
          h: p.h + 0.28 * (fb.h - p.h),
        };
      }
      return fb;
    });
    const geoms = this._computeNonOverlappingPeople(smoothedFaces);
    this.detectedPeople = geoms;
    if (geoms.length > 0 && this.autoTrackEnabled && !this.roiLocked) {
      this.faceRoi = { ...geoms[0].faceBox };
      this.torsoRoi = { ...geoms[0].torsoBox };
    }
  }

  _detectSkinFaceBoxFromSample(data, sw, sh) {
    const xs = [];
    const ys = [];
    const maxScanY = Math.floor(sh * 0.68);
    for (let y = 2; y < maxScanY; y++) {
      for (let x = 4; x < sw - 4; x++) {
        const idx = (y * sw + x) * 4;
        const r = data[idx];
        const g = data[idx + 1];
        const b = data[idx + 2];
        const yLuma = 0.299 * r + 0.587 * g + 0.114 * b;
        const cb = 128 - 0.168736 * r - 0.331264 * g + 0.5 * b;
        const cr = 128 + 0.5 * r - 0.418688 * g - 0.081312 * b;
        if (yLuma > 45 && r > g && cb >= 75 && cb <= 132 && cr >= 131 && cr <= 176) {
          xs.push(x / sw);
          ys.push(y / sh);
        }
      }
    }
    if (xs.length < sw * sh * 0.022) return null;
    xs.sort((a, b) => a - b);
    ys.sort((a, b) => a - b);
    const x10 = xs[Math.floor(xs.length * 0.12)];
    const x90 = xs[Math.floor(xs.length * 0.88)];
    const y10 = ys[Math.floor(ys.length * 0.10)];
    const y90 = ys[Math.floor(ys.length * 0.90)];
    const fw = Math.min(0.42, Math.max(0.16, x90 - x10));
    const fh = Math.min(0.38, Math.max(0.16, y90 - y10));
    return {
      x: Math.min(0.96 - fw, Math.max(0.04, 0.5 * (x10 + x90) - fw * 0.5)),
      y: Math.min(0.55 - fh, Math.max(0.03, y10)),
      w: fw,
      h: fh,
    };
  }

  autoFrameFromCurrentVideo() {
    if (!this.video.videoWidth || !this.video.videoHeight) return false;
    const sw = this.sampleCanvas.width;
    const sh = this.sampleCanvas.height;
    this.sampleCtx.drawImage(this.video, 0, 0, sw, sh);
    const data = this.sampleCtx.getImageData(0, 0, sw, sh).data;
    const box = this._detectSkinFaceBoxFromSample(data, sw, sh);
    if (!box) return false;
    this._applyDetectedFaceBox(box, false);
    this.roiLocked = false;
    return true;
  }

  extractFaceSampleFromElement(sourceEl, faceBox = null) {
    const sw = sourceEl.videoWidth || sourceEl.naturalWidth || sourceEl.width;
    const sh = sourceEl.videoHeight || sourceEl.naturalHeight || sourceEl.height;
    if (!sw || !sh) return null;

    const r = faceBox || { x: 0.20, y: 0.10, w: 0.60, h: 0.72 };
    const sx = Math.max(0, Math.floor(r.x * sw));
    const sy = Math.max(0, Math.floor(r.y * sh));
    const cropW = Math.max(8, Math.min(sw - sx, Math.floor(r.w * sw)));
    const cropH = Math.max(8, Math.min(sh - sy, Math.floor(r.h * sh)));

    this.facePatchCtx.drawImage(sourceEl, sx, sy, cropW, cropH, 0, 0, PROFILE_PATCH_SZ, PROFILE_PATCH_SZ);
    const rgba = this.facePatchCtx.getImageData(0, 0, PROFILE_PATCH_SZ, PROFILE_PATCH_SZ).data;
    const rgb = new Uint8Array(PROFILE_PATCH_SZ * PROFILE_PATCH_SZ * 3);
    for (let i = 0, p = 0, q = 0; i < PROFILE_PATCH_SZ * PROFILE_PATCH_SZ; i++, p += 4, q += 3) {
      rgb[q] = rgba[p];
      rgb[q + 1] = rgba[p + 1];
      rgb[q + 2] = rgba[p + 2];
    }

    this.avatarCtx.drawImage(sourceEl, sx, sy, cropW, cropH, 0, 0, 128, 128);
    const avatarDataUrl = this.avatarCanvas.toDataURL('image/jpeg', 0.85);
    return { rgb32Latin1: bytesToLatin1(rgb), avatarDataUrl };
  }

  async extractFaceSampleFromUploadedImage(imgEl) {
    const w = imgEl.naturalWidth || imgEl.width;
    const h = imgEl.naturalHeight || imgEl.height;
    if (!w || !h) return null;
    let box = null;
    if (this._faceDetector) {
      try {
        const faces = await this._faceDetector.detect(imgEl);
        if (faces && faces.length > 0) {
          const bb = faces[0].boundingBox;
          box = { x: bb.x / w, y: bb.y / h, w: bb.width / w, h: bb.height / h };
        }
      } catch (_) {}
    }
    if (!box) {
      this.sampleCtx.drawImage(imgEl, 0, 0, this.sampleCanvas.width, this.sampleCanvas.height);
      const data = this.sampleCtx.getImageData(0, 0, this.sampleCanvas.width, this.sampleCanvas.height).data;
      box = this._detectSkinFaceBoxFromSample(data, this.sampleCanvas.width, this.sampleCanvas.height);
    }
    return this.extractFaceSampleFromElement(imgEl, box);
  }

  startCaptureLoop() {
    this.stopCaptureLoop();
    this.running = true;
    this._syncOverlaySize();
    this._prevTorsoCyPx = null;
    this._prevTrackTsMs = null;
    const nowInit = performance.now();
    this._loopStartWallMs = nowInit;
    this.lastFaceSeenMs = nowInit;
    this.subjectPresent = true;
    this._lastProcessedMs = 0;
    this._lastFrameWallMs = nowInit;
    this._lastEmittedTsMs = 0;

    if ((this.mode === 'dual_rppg' || this.mode === 'resp_only') && !this.roiLocked) {
      this.autoFrameFromCurrentVideo();
    }

    const useRvfc = typeof this.video.requestVideoFrameCallback === 'function';
    const step = (nowMs, metadata) => {
      if (!this.running) return;
      const nowWall = performance.now();
      let timestampMs =
        metadata && Number.isFinite(metadata.mediaTime) && metadata.mediaTime > 0
          ? metadata.mediaTime * 1000.0
          : nowWall;
      if (this._lastEmittedTsMs > 0 && timestampMs <= this._lastEmittedTsMs) {
        timestampMs = this._lastEmittedTsMs + Math.max(1.0, nowWall - this._lastFrameWallMs);
      }
      this._lastFrameWallMs = nowWall;
      this._processVideoFrame(timestampMs, nowWall);

      if (useRvfc) {
        this.rvfcHandle = this.video.requestVideoFrameCallback(step);
      } else {
        this.rafHandle = requestAnimationFrame((ts) => step(ts, null));
      }
    };

    if (useRvfc) {
      this.rvfcHandle = this.video.requestVideoFrameCallback(step);
    } else {
      this.rafHandle = requestAnimationFrame((ts) => step(ts, null));
    }

    // Background fallback ticker (~8-10 FPS) so continuous respiration & away detection persist when tab is unfocused
    this._bgIntervalId = setInterval(() => {
      if (!this.running) return;
      const nowWall = performance.now();
      if (nowWall - this._lastFrameWallMs < 180) return;
      const dt = nowWall - this._lastFrameWallMs;
      const nextTs = (this._lastEmittedTsMs || 0) + dt;
      this._lastFrameWallMs = nowWall;
      this._processVideoFrame(nextTs, nowWall);
    }, 125);
  }

  stopCaptureLoop() {
    this.running = false;
    if (this._bgIntervalId !== null) {
      clearInterval(this._bgIntervalId);
      this._bgIntervalId = null;
    }
    if (this.rvfcHandle !== null && typeof this.video.cancelVideoFrameCallback === 'function') {
      try { this.video.cancelVideoFrameCallback(this.rvfcHandle); } catch (_) {}
      this.rvfcHandle = null;
    }
    if (this.rafHandle !== null) {
      cancelAnimationFrame(this.rafHandle);
      this.rafHandle = null;
    }
    this.drawOverlay(null);
  }

  _syncOverlaySize() {
    const rect = this.overlay.getBoundingClientRect();
    const cssW = Math.round(rect.width || 0);
    const cssH = Math.round(rect.height || 0);
    const w = this.video.videoWidth || 640;
    const h = this.video.videoHeight || 480;
    const isFull = typeof document !== 'undefined' && document.body.classList.contains('fullscreen-capture');
    const parent = this.overlay.parentElement;
    if (parent) {
      parent.style.aspectRatio = isFull ? '' : `${w} / ${h}`;
    }
    const targetW = cssW > 16 ? cssW : w;
    const targetH = cssH > 16 ? cssH : h;
    if (this.overlay.width !== targetW || this.overlay.height !== targetH) {
      this.overlay.width = targetW;
      this.overlay.height = targetH;
    }
  }

  _getCoverTransform(viewW, viewH) {
    const vw = this.video.videoWidth || 640;
    const vh = this.video.videoHeight || 480;
    const videoAspect = vw / Math.max(1, vh);
    const viewAspect = viewW / Math.max(1, viewH);
    let dispW;
    let dispH;
    if (videoAspect > viewAspect) {
      dispH = viewH;
      dispW = viewH * videoAspect;
    } else {
      dispW = viewW;
      dispH = viewW / Math.max(0.01, videoAspect);
    }
    return {
      dispW,
      dispH,
      cropX: (dispW - viewW) * 0.5,
      cropY: (dispH - viewH) * 0.5,
    };
  }

  _maybeRunDetector(vw, vh) {
    if (!this._faceDetector || this._detectorBusy) return;
    this._detectorBusy = true;
    this._faceDetector.detect(this.video)
      .then((faces) => {
        if (faces && faces.length > 0) {
          this.lastFaceSeenMs = performance.now();
          const boxes = faces.slice(0, 4).map((f) => {
            const bb = f.boundingBox;
            return { x: bb.x / vw, y: bb.y / vh, w: bb.width / vw, h: bb.height / vh };
          });
          this._updateDetectedPeople(boxes);
        }
      })
      .catch(() => {})
      .finally(() => { this._detectorBusy = false; });
  }

  _processVideoFrame(timestampMs, nowWall = performance.now()) {
    const vw = this.video.videoWidth;
    const vh = this.video.videoHeight;
    if (!vw || !vh || this.video.readyState < 2) return;

    const hiddenTab = typeof document !== 'undefined' && document.hidden;
    const lowCpu = this.lowCpuDeskMode || hiddenTab;
    if (lowCpu && (nowWall - this._lastProcessedMs) < 95) return;
    this._lastProcessedMs = nowWall;
    this._lastEmittedTsMs = timestampMs;

    if (!lowCpu) {
      this._syncOverlaySize();
    }
    this._frameSeq++;

    if (this.mode === 'finger_ppg') {
      this.lastFaceSeenMs = nowWall;
      this.subjectPresent = true;
      const sw = this.sampleCanvas.width;
      const sh = this.sampleCanvas.height;
      this.sampleCtx.drawImage(this.video, 0, 0, sw, sh);
      const data = this.sampleCtx.getImageData(0, 0, sw, sh).data;
      const rois = this._computeFiveFingerRois(data, sw, sh);
      this.onFrameData?.({ type: 'finger_frame', timestampMs, wallTimestampMs: nowWall, subjectPresent: true, rois });
      if (!lowCpu) this.drawOverlay(null);
      return;
    }

    if (this.mode === 'thermal_only') {
      const sample = this.sampleThermalFromVideo(this.video, this.thermalRoi);
      if (sample) {
        if (sample.locked) this.lastFaceSeenMs = nowWall;
        this.subjectPresent = (nowWall - this._loopStartWallMs) < 3000 || (nowWall - this.lastFaceSeenMs) <= 3000;
        this.onFrameData?.({
          type: 'thermal_sample',
          timestampMs,
          wallTimestampMs: nowWall,
          subjectPresent: this.subjectPresent,
          roiMeanTempC: sample.roiMeanTempC,
          refMeanTempC: sample.refMeanTempC,
          minTempC: sample.minTempC,
          maxTempC: sample.maxTempC,
          motionGated: false,
          rawThermalFrame: sample,
        });
      }
      if (!lowCpu) this.drawOverlay(null);
      return;
    }

    const sw = this.sampleCanvas.width;
    const sh = this.sampleCanvas.height;
    this.sampleCtx.drawImage(this.video, 0, 0, sw, sh);
    const sampleData = this.sampleCtx.getImageData(0, 0, sw, sh).data;

    if (this._frameSeq % 2 === 0) {
      if (this._faceDetector) {
        this._maybeRunDetector(vw, vh);
      } else {
        const boxes = this._detectMultipleSkinFaceBoxesFromSample(sampleData, sw, sh, 4);
        if (boxes.length > 0) {
          this.lastFaceSeenMs = nowWall;
          this._updateDetectedPeople(boxes);
        } else if ((nowWall - this.lastFaceSeenMs) > 2500) {
          this.detectedPeople = [];
        }
      }
    }
    this.subjectPresent = (nowWall - this._loopStartWallMs) < 3000 || (nowWall - this.lastFaceSeenMs) <= 3000;

    // Track chest ROI velocity to compensate Eulerian optical flow and gate rapid relocation
    const torsoCyPx = (this.torsoRoi.y + 0.5 * this.torsoRoi.h) * vh;
    const torsoHPx = Math.max(24, this.torsoRoi.h * vh);
    let boxDyPatchPx = 0.0;
    let motionGated = false;
    if (this._prevTorsoCyPx !== null && this._prevTrackTsMs !== null && timestampMs > this._prevTrackTsMs + 1.0) {
      const dyPx = torsoCyPx - this._prevTorsoCyPx;
      boxDyPatchPx = dyPx * (TORSO_PATCH_H / torsoHPx);
      const speedPxPerSec = Math.abs(dyPx) / ((timestampMs - this._prevTrackTsMs) / 1000.0);
      motionGated = speedPxPerSec > 45.0;
    }
    this._prevTorsoCyPx = torsoCyPx;
    this._prevTrackTsMs = timestampMs;

    if (this._frameSeq % 25 === 5) {
      if (this.detectedPeople.length >= 2 && this.onMultiFacePatches) {
        const patches = [];
        for (let i = 0; i < this.detectedPeople.length; i++) {
          const ps = this.extractFaceSampleFromElement(this.video, this.detectedPeople[i].faceBox);
          if (ps) {
            patches.push({ slotIndex: i, faceBox: this.detectedPeople[i].faceBox, rgb32Latin1: ps.rgb32Latin1 });
          }
        }
        if (patches.length > 0) this.onMultiFacePatches(patches);
      } else if (this.onFacePatch) {
        const patchSample = this.extractFaceSampleFromElement(this.video, this.faceRoi);
        if (patchSample) this.onFacePatch(patchSample);
      }
    }

    const extractLumaForBox = (tb) => {
      const sx = Math.max(0, Math.floor(tb.x * vw));
      const sy = Math.max(0, Math.floor(tb.y * vh));
      const swCrop = Math.max(8, Math.min(vw - sx, Math.floor(tb.w * vw)));
      const shCrop = Math.max(8, Math.min(vh - sy, Math.floor(tb.h * vh)));
      this.torsoCtx.drawImage(this.video, sx, sy, swCrop, shCrop, 0, 0, TORSO_PATCH_W, TORSO_PATCH_H);
      const torsoRgba = this.torsoCtx.getImageData(0, 0, TORSO_PATCH_W, TORSO_PATCH_H).data;
      const buf = new Uint8Array(TORSO_PATCH_W * TORSO_PATCH_H);
      for (let i = 0, p = 0; i < buf.length; i++, p += 4) {
        buf[i] = (77 * torsoRgba[p] + 150 * torsoRgba[p + 1] + 29 * torsoRgba[p + 2]) >> 8;
      }
      return buf;
    };

    let faceRgb = null;
    if (this.mode === 'dual_rppg') {
      faceRgb = this._sampleFaceRgb(sampleData, sw, sh, this.faceRoi);
    }
    const luma = extractLumaForBox(this.torsoRoi);

    let multiPeople = null;
    if (this.detectedPeople.length >= 2) {
      multiPeople = this.detectedPeople.map((person) => {
        const pRgb = this.mode === 'dual_rppg' ? this._sampleFaceRgb(sampleData, sw, sh, person.faceBox) : null;
        const pLuma = extractLumaForBox(person.torsoBox);
        return {
          faceBox: person.faceBox,
          torsoBox: person.torsoBox,
          faceRgb: pRgb,
          torsoLuma: pLuma.buffer,
        };
      });
    }

    this.onFrameData?.({
      type: this.mode === 'dual_rppg' ? 'dual_frame' : 'resp_frame',
      timestampMs,
      wallTimestampMs: nowWall,
      subjectPresent: this.subjectPresent,
      faceRgb,
      torsoLuma: luma.buffer,
      multiPeople,
      boxDyPatchPx,
      motionGated,
    });
  }

  sampleThermalFromVideo(videoEl, roi) {
    if (!videoEl.videoWidth || !videoEl.videoHeight || videoEl.readyState < 2) return null;
    const w = THERMAL_CAPTURE_W;
    const h = THERMAL_CAPTURE_H;
    this.sampleCtx.drawImage(videoEl, 0, 0, w, h);
    const rgba = this.sampleCtx.getImageData(0, 0, w, h).data;
    const luma = new Uint8Array(w * h);

    // Map grayscale intensity 0..255 linearly onto relative 20..40 °C span for UVC thermal webcams
    const scaleC = 20.0 / 255.0;
    let minY = 255, maxY = 0;
    for (let i = 0, p = 0; i < w * h; i++, p += 4) {
      const yVal = (77 * rgba[p] + 150 * rgba[p + 1] + 29 * rgba[p + 2]) >> 8;
      luma[i] = yVal;
      if (yVal < minY) minY = yVal;
      if (yVal > maxY) maxY = yVal;
    }

    let activeRoi = roi;
    let thermalLocked = false;
    if (maxY - minY > 25) {
      const thr = minY + 0.62 * (maxY - minY);
      let sx = 0, sy = 0, cnt = 0;
      const scanMaxY = Math.floor(h * 0.60);
      for (let y = 0; y < scanMaxY; y++) {
        for (let x = 0; x < w; x++) {
          if (luma[y * w + x] >= thr) {
            sx += x / w; sy += y / h; cnt++;
          }
        }
      }
      if (cnt > w * h * 0.02) {
        thermalLocked = true;
        if (this.autoTrackEnabled && !this.roiLocked) {
          const cx = sx / cnt;
          const cy = sy / cnt;
          roi.x = roi.x + 0.22 * (Math.min(0.95 - roi.w, Math.max(0.05, cx - roi.w * 0.5)) - roi.x);
          roi.y = roi.y + 0.22 * (Math.min(0.95 - roi.h, Math.max(0.03, cy - roi.h * 0.45)) - roi.y);
        }
      }
    }

    let roiSum = 0, roiCnt = 0;
    let refSum = 0, refCnt = 0;
    const bgThrY = minY + 0.30 * (maxY - minY);

    const x0 = Math.floor(activeRoi.x * w);
    const y0 = Math.floor(activeRoi.y * h);
    const x1 = Math.ceil((activeRoi.x + activeRoi.w) * w);
    const y1 = Math.ceil((activeRoi.y + activeRoi.h) * h);

    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        const yVal = luma[y * w + x];
        const tempC = 20.0 + yVal * scaleC;
        if (x >= x0 && x <= x1 && y >= y0 && y <= y1) {
          roiSum += tempC;
          roiCnt++;
        } else if (yVal <= bgThrY) {
          refSum += tempC;
          refCnt++;
        }
      }
    }

    return {
      luma,
      locked: thermalLocked,
      roiMeanTempC: roiCnt > 0 ? roiSum / roiCnt : 28.0,
      refMeanTempC: refCnt > 0 ? refSum / refCnt : Number.NaN,
      minTempC: 20.0 + minY * scaleC,
      maxTempC: 20.0 + maxY * scaleC,
    };
  }

  _computeFiveFingerRois(data, w, h) {
    const sumR = new Float64Array(5);
    const sumG = new Float64Array(5);
    const sumB = new Float64Array(5);
    const cnt = new Int32Array(5);
    const halfW = w >> 1;
    const halfH = h >> 1;

    for (let y = 0; y < h; y++) {
      const top = y < halfH;
      for (let x = 0; x < w; x++) {
        const idx = (y * w + x) * 4;
        const r = data[idx];
        const g = data[idx + 1];
        const b = data[idx + 2];
        sumR[0] += r; sumG[0] += g; sumB[0] += b; cnt[0]++;
        const lr = x < halfW ? 1 : 2;
        sumR[lr] += r; sumG[lr] += g; sumB[lr] += b; cnt[lr]++;
        const tb = top ? 3 : 4;
        sumR[tb] += r; sumG[tb] += g; sumB[tb] += b; cnt[tb]++;
      }
    }
    const out = new Array(15);
    for (let i = 0; i < 5; i++) {
      const c = Math.max(1, cnt[i]);
      out[i * 3] = sumR[i] / c;
      out[i * 3 + 1] = sumG[i] / c;
      out[i * 3 + 2] = sumB[i] / c;
    }
    return out;
  }

  _sampleFaceRgb(data, w, h, roi) {
    const x0 = Math.max(0, Math.floor(roi.x * w));
    const y0 = Math.max(0, Math.floor(roi.y * h));
    const x1 = Math.min(w, Math.ceil((roi.x + roi.w) * w));
    const y1 = Math.min(h, Math.ceil((roi.y + roi.h) * h));

    let skinR = 0, skinG = 0, skinB = 0, skinCnt = 0;
    let allR = 0, allG = 0, allB = 0, allCnt = 0;

    for (let y = y0; y < y1; y++) {
      for (let x = x0; x < x1; x++) {
        const idx = (y * w + x) * 4;
        const r = data[idx];
        const g = data[idx + 1];
        const b = data[idx + 2];
        allR += r; allG += g; allB += b; allCnt++;

        const cb = 128 - 0.168736 * r - 0.331264 * g + 0.5 * b;
        const cr = 128 + 0.5 * r - 0.418688 * g - 0.081312 * b;
        if (r > 35 && r > g && cb >= 75 && cb <= 135 && cr >= 129 && cr <= 178) {
          skinR += r; skinG += g; skinB += b; skinCnt++;
        }
      }
    }
    if (skinCnt >= Math.max(12, allCnt * 0.2)) {
      return [skinR / skinCnt, skinG / skinCnt, skinB / skinCnt];
    }
    const c = Math.max(1, allCnt);
    return [allR / c, allG / c, allB / c];
  }

  drawOverlay(snapshot, multiPersonSnapshot = null) {
    this._syncOverlaySize();
    const ctx = this.overlayCtx;
    const w = this.overlay.width;
    const h = this.overlay.height;
    ctx.clearRect(0, 0, w, h);

    if (this.mode === 'finger_ppg') {
      const selRoi = snapshot?.heartRate?.selectedRoiIndex ?? -1;
      const cx = w * 0.5;
      const cy = h * 0.5;
      ctx.strokeStyle = 'rgba(244, 63, 94, 0.72)';
      ctx.lineWidth = 2;
      ctx.setLineDash([8, 6]);
      ctx.beginPath();
      ctx.arc(cx, cy, Math.min(w, h) * 0.24, 0, Math.PI * 2);
      ctx.stroke();
      ctx.setLineDash([]);
      ctx.fillStyle = 'rgba(11, 18, 32, 0.75)';
      ctx.fillRect(14, 14, Math.min(290, Math.max(180, w - 28)), 32);
      ctx.fillStyle = '#f8fafc';
      ctx.font = '600 13px system-ui, sans-serif';
      const roiLabel = ['Full', 'Left', 'Right', 'Top', 'Bottom'][selRoi] || 'Auto';
      ctx.fillText(`Place fingertip gently over camera • ROI: ${roiLabel}`, 24, 34);
      return;
    }

    const useMirror = this.mirror && this.mode !== 'finger_ppg';
    const cover = this._getCoverTransform(w, h);
    const toDisplayRect = (roi) => {
      const rx = useMirror ? (1 - roi.x - roi.w) : roi.x;
      return {
        x: rx * cover.dispW - cover.cropX,
        y: roi.y * cover.dispH - cover.cropY,
        w: roi.w * cover.dispW,
        h: roi.h * cover.dispH,
      };
    };

    if (this.mode === 'thermal_only') {
      const nr = toDisplayRect(this.thermalRoi);
      ctx.strokeStyle = '#fbbf24';
      ctx.lineWidth = 2.5;
      ctx.strokeRect(nr.x, nr.y, nr.w, nr.h);
      const lx = Math.max(8, Math.min(w - 170, nr.x));
      ctx.fillStyle = 'rgba(11, 18, 32, 0.78)';
      ctx.fillRect(lx, Math.max(2, nr.y - 22), 165, 20);
      ctx.fillStyle = '#fbbf24';
      ctx.font = '600 12px system-ui, sans-serif';
      ctx.fillText(this.autoTrackEnabled && !this.roiLocked ? 'Thermal Nostril (Track)' : 'Thermal Nostril ROI', lx + 6, Math.max(16, nr.y - 8));
      return;
    }

    const groupList = (multiPersonSnapshot?.people?.length >= 2)
      ? multiPersonSnapshot.people
      : (this.detectedPeople.length >= 2
          ? this.detectedPeople.map((d, idx) => ({
              slotIndex: idx,
              profileName: `Person ${idx + 1}`,
              faceBox: d.faceBox,
              torsoBox: d.torsoBox,
              heartRate: null,
              respRate: null,
            }))
          : null);

    if (groupList && (this.mode === 'dual_rppg' || this.mode === 'resp_only')) {
      const palette = ['#38bdf8', '#fbbf24', '#c084fc', '#fb7185'];
      groupList.forEach((p, idx) => {
        const col = palette[idx % palette.length];
        if (this.mode === 'dual_rppg' && p.faceBox) {
          const fr = toDisplayRect(p.faceBox);
          ctx.strokeStyle = col;
          ctx.lineWidth = 2.5;
          ctx.strokeRect(fr.x, fr.y, fr.w, fr.h);
          const hrStr = p.heartRate?.bpm > 0 ? `${p.heartRate.bpm.toFixed(0)} BPM` : '-- BPM';
          const rrStr = p.respRate?.breathsPerMin > 0 ? `${p.respRate.breathsPerMin.toFixed(1)} br/m` : '-- br/m';
          const bStr = p.respRate ? ` (${p.respRate.breathCount || 0}b)` : '';
          const tag = `${p.profileName || `P${idx + 1}`} • ${hrStr} • ${rrStr}${bStr}`;
          const twPx = Math.min(w - 16, Math.max(150, tag.length * 6.8 + 14));
          const lx = Math.max(8, Math.min(w - twPx - 4, fr.x));
          const ly = Math.max(2, fr.y - 22);
          ctx.fillStyle = 'rgba(11, 18, 32, 0.84)';
          ctx.fillRect(lx, ly, twPx, 20);
          ctx.fillStyle = col;
          ctx.font = '600 11.5px system-ui, sans-serif';
          ctx.fillText(tag, lx + 6, ly + 14);
        }
        if (p.torsoBox) {
          const tr = toDisplayRect(p.torsoBox);
          ctx.strokeStyle = col;
          ctx.lineWidth = 2.0;
          ctx.setLineDash([6, 4]);
          ctx.strokeRect(tr.x, tr.y, tr.w, tr.h);
          ctx.setLineDash([]);
        }
      });
      return;
    }

    if (this.mode === 'dual_rppg') {
      const fr = toDisplayRect(this.faceRoi);
      ctx.strokeStyle = '#38bdf8';
      ctx.lineWidth = 2.5;
      ctx.strokeRect(fr.x, fr.y, fr.w, fr.h);
      const fx = Math.max(8, Math.min(w - 138, fr.x));
      ctx.fillStyle = 'rgba(11, 18, 32, 0.78)';
      ctx.fillRect(fx, Math.max(2, fr.y - 22), 132, 20);
      ctx.fillStyle = '#38bdf8';
      ctx.font = '600 12px system-ui, sans-serif';
      ctx.fillText(this.autoTrackEnabled && !this.roiLocked ? 'Face (Auto-Track)' : 'Face rPPG ROI', fx + 6, Math.max(16, fr.y - 8));
    }

    const tr = toDisplayRect(this.torsoRoi);
    ctx.strokeStyle = '#34d399';
    ctx.lineWidth = 2.5;
    ctx.strokeRect(tr.x, tr.y, tr.w, tr.h);

    ctx.strokeStyle = 'rgba(52, 211, 153, 0.45)';
    ctx.lineWidth = 1.25;
    ctx.setLineDash([6, 4]);
    ctx.beginPath();
    ctx.moveTo(tr.x + tr.w * 0.5, tr.y);
    ctx.lineTo(tr.x + tr.w * 0.5, tr.y + tr.h);
    ctx.moveTo(tr.x, tr.y + tr.h * 0.5);
    ctx.lineTo(tr.x + tr.w, tr.y + tr.h * 0.5);
    ctx.stroke();
    ctx.setLineDash([]);

    const tx = Math.max(8, Math.min(w - 170, tr.x));
    ctx.fillStyle = 'rgba(11, 18, 32, 0.78)';
    ctx.fillRect(tx, Math.max(2, tr.y - 22), 165, 20);
    ctx.fillStyle = '#34d399';
    ctx.font = '600 12px system-ui, sans-serif';
    ctx.fillText('Upper-Torso 5-ROI (RR)', tx + 6, Math.max(16, tr.y - 8));
  }

  _bindPointerEvents() {
    const toRawNorm = (ev) => {
      const rect = this.overlay.getBoundingClientRect();
      const vw = Math.max(1, rect.width);
      const vh = Math.max(1, rect.height);
      const cover = this._getCoverTransform(vw, vh);
      const vx = ev.clientX - rect.left;
      const vy = ev.clientY - rect.top;
      let nx = (vx + cover.cropX) / Math.max(1, cover.dispW);
      const ny = (vy + cover.cropY) / Math.max(1, cover.dispH);
      if (this.mirror && this.mode !== 'finger_ppg') nx = 1 - nx;
      return { x: Math.min(1, Math.max(0, nx)), y: Math.min(1, Math.max(0, ny)) };
    };

    const inRect = (pt, r) => pt.x >= r.x && pt.x <= r.x + r.w && pt.y >= r.y && pt.y <= r.y + r.h;

    this.overlay.addEventListener('pointerdown', (ev) => {
      if (this.mode === 'finger_ppg') return;
      const pt = toRawNorm(ev);
      if (this.mode === 'thermal_only' && inRect(pt, this.thermalRoi)) {
        this.dragTarget = 'thermal';
        this.dragOffset = { dx: pt.x - this.thermalRoi.x, dy: pt.y - this.thermalRoi.y };
      } else if (this.mode === 'dual_rppg' && inRect(pt, this.faceRoi)) {
        this.dragTarget = 'face';
        this.dragOffset = { dx: pt.x - this.faceRoi.x, dy: pt.y - this.faceRoi.y };
      } else if (inRect(pt, this.torsoRoi)) {
        this.dragTarget = 'torso';
        this.dragOffset = { dx: pt.x - this.torsoRoi.x, dy: pt.y - this.torsoRoi.y };
      }
      if (this.dragTarget) {
        this.roiLocked = true;
        this.overlay.setPointerCapture?.(ev.pointerId);
      }
    });

    this.overlay.addEventListener('pointermove', (ev) => {
      if (!this.dragTarget) return;
      const pt = toRawNorm(ev);
      const target =
        this.dragTarget === 'face'
          ? this.faceRoi
          : this.dragTarget === 'thermal'
          ? this.thermalRoi
          : this.torsoRoi;
      target.x = Math.min(0.98 - target.w, Math.max(0.02, pt.x - this.dragOffset.dx));
      target.y = Math.min(0.98 - target.h, Math.max(0.02, pt.y - this.dragOffset.dy));
      this.drawOverlay(null);
    });

    const endDrag = () => { this.dragTarget = null; };
    this.overlay.addEventListener('pointerup', endDrag);
    this.overlay.addEventListener('pointercancel', endDrag);
  }
}
