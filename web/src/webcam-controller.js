export const TORSO_PATCH_W = 80;
export const TORSO_PATCH_H = 96;

export class WebcamController {
  constructor({ videoEl, overlayCanvas, onFrameData, onCapabilities, onError }) {
    this.video = videoEl;
    this.overlay = overlayCanvas;
    this.overlayCtx = overlayCanvas.getContext('2d');

    this.onFrameData = onFrameData;
    this.onCapabilities = onCapabilities;
    this.onError = onError;

    // Offscreen work canvases (never added to DOM)
    this.sampleCanvas = document.createElement('canvas');
    this.sampleCanvas.width = 160;
    this.sampleCanvas.height = 120;
    this.sampleCtx = this.sampleCanvas.getContext('2d', { willReadFrequently: true });

    this.torsoCanvas = document.createElement('canvas');
    this.torsoCanvas.width = TORSO_PATCH_W;
    this.torsoCanvas.height = TORSO_PATCH_H;
    this.torsoCtx = this.torsoCanvas.getContext('2d', { willReadFrequently: true });

    this.stream = null;
    this.videoTrack = null;
    this.capabilities = { hasTorch: false, hasExposureLock: false, label: '' };
    this.torchEnabled = false;
    this.mirror = true;
    this.mode = 'dual_rppg';
    this.running = false;
    this.rvfcHandle = null;
    this.rafHandle = null;

    // Normalized [0..1] ROI boxes in raw (unmirrored) frame coordinates
    this.faceRoi = { x: 0.38, y: 0.12, w: 0.24, h: 0.24 };
    this.torsoRoi = { x: 0.16, y: 0.42, w: 0.68, h: 0.50 };
    this.roiLocked = false;
    this.dragTarget = null;
    this.dragOffset = { dx: 0, dy: 0 };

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
      frameRate: { ideal: 30, max: 60 },
    };
    if (deviceId) {
      videoConstraints.deviceId = { exact: deviceId };
    } else if (this.mode === 'finger_ppg') {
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

    this.mirror = this.mode !== 'finger_ppg';
    this.video.classList.toggle('mirrored', this.mirror);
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
    this.mirror = mode !== 'finger_ppg';
    this.video.classList.toggle('mirrored', this.mirror);
  }

  resetDefaultRois() {
    this.faceRoi = { x: 0.38, y: 0.12, w: 0.24, h: 0.24 };
    this.torsoRoi = { x: 0.16, y: 0.42, w: 0.68, h: 0.50 };
    this.roiLocked = false;
  }

  autoFrameFromCurrentVideo() {
    if (!this.video.videoWidth || !this.video.videoHeight) return false;
    const sw = this.sampleCanvas.width;
    const sh = this.sampleCanvas.height;
    this.sampleCtx.drawImage(this.video, 0, 0, sw, sh);
    const data = this.sampleCtx.getImageData(0, 0, sw, sh).data;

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

    if (xs.length < sw * sh * 0.025) {
      return false;
    }

    xs.sort((a, b) => a - b);
    ys.sort((a, b) => a - b);
    const x10 = xs[Math.floor(xs.length * 0.12)];
    const x90 = xs[Math.floor(xs.length * 0.88)];
    const y10 = ys[Math.floor(ys.length * 0.10)];
    const y90 = ys[Math.floor(ys.length * 0.90)];

    const fw = Math.min(0.42, Math.max(0.16, x90 - x10));
    const fh = Math.min(0.38, Math.max(0.16, y90 - y10));
    const fx = Math.min(0.96 - fw, Math.max(0.04, 0.5 * (x10 + x90) - fw * 0.5));
    const fy = Math.min(0.55 - fh, Math.max(0.03, y10));

    this.faceRoi = { x: fx, y: fy, w: fw, h: fh };

    // Bae et al. (2022) torso proportions: width = 2.5x face_w, height = 1.4x face_h below face
    const tw = Math.min(0.88, Math.max(0.40, 2.5 * fw));
    const th = Math.min(0.58, Math.max(0.32, 1.4 * fh));
    const tx = Math.min(0.96 - tw, Math.max(0.04, fx + fw * 0.5 - tw * 0.5));
    const ty = Math.min(0.97 - th, Math.max(fy + fh * 0.95, fy + fh + 0.03));

    this.torsoRoi = { x: tx, y: ty, w: tw, h: th };
    this.roiLocked = true;
    return true;
  }

  startCaptureLoop() {
    this.stopCaptureLoop();
    this.running = true;
    this._syncOverlaySize();

    // Auto-calibrate ROI once when starting a webcam session if user hasn't dragged manually
    if (this.mode !== 'finger_ppg' && !this.roiLocked) {
      this.autoFrameFromCurrentVideo();
    }

    const useRvfc = typeof this.video.requestVideoFrameCallback === 'function';
    const step = (nowMs, metadata) => {
      if (!this.running) return;
      const timestampMs =
        metadata && Number.isFinite(metadata.mediaTime) && metadata.mediaTime > 0
          ? metadata.mediaTime * 1000.0
          : performance.now();

      this._processVideoFrame(timestampMs);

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
  }

  stopCaptureLoop() {
    this.running = false;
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
    const w = this.video.videoWidth || 640;
    const h = this.video.videoHeight || 480;
    if (this.overlay.width !== w || this.overlay.height !== h) {
      this.overlay.width = w;
      this.overlay.height = h;
    }
    const parent = this.overlay.parentElement;
    if (parent) {
      parent.style.aspectRatio = `${w} / ${h}`;
    }
  }

  _processVideoFrame(timestampMs) {
    const vw = this.video.videoWidth;
    const vh = this.video.videoHeight;
    if (!vw || !vh || this.video.readyState < 2) return;
    this._syncOverlaySize();

    if (this.mode === 'finger_ppg') {
      const sw = this.sampleCanvas.width;
      const sh = this.sampleCanvas.height;
      this.sampleCtx.drawImage(this.video, 0, 0, sw, sh);
      const data = this.sampleCtx.getImageData(0, 0, sw, sh).data;
      const rois = this._computeFiveFingerRois(data, sw, sh);
      this.onFrameData?.({ type: 'finger_frame', timestampMs, rois });
      this.drawOverlay(null);
      return;
    }

    let faceRgb = null;
    if (this.mode === 'dual_rppg') {
      const sw = this.sampleCanvas.width;
      const sh = this.sampleCanvas.height;
      this.sampleCtx.drawImage(this.video, 0, 0, sw, sh);
      const data = this.sampleCtx.getImageData(0, 0, sw, sh).data;
      faceRgb = this._sampleFaceRgb(data, sw, sh, this.faceRoi);
    }

    // Extract cropped Upper-Torso ROI directly into 80x96 offscreen canvas
    const sx = Math.floor(this.torsoRoi.x * vw);
    const sy = Math.floor(this.torsoRoi.y * vh);
    const swCrop = Math.max(8, Math.floor(this.torsoRoi.w * vw));
    const shCrop = Math.max(8, Math.floor(this.torsoRoi.h * vh));
    this.torsoCtx.drawImage(this.video, sx, sy, swCrop, shCrop, 0, 0, TORSO_PATCH_W, TORSO_PATCH_H);
    const torsoRgba = this.torsoCtx.getImageData(0, 0, TORSO_PATCH_W, TORSO_PATCH_H).data;

    const luma = new Uint8Array(TORSO_PATCH_W * TORSO_PATCH_H);
    for (let i = 0, p = 0; i < luma.length; i++, p += 4) {
      luma[i] = (77 * torsoRgba[p] + 150 * torsoRgba[p + 1] + 29 * torsoRgba[p + 2]) >> 8;
    }

    this.onFrameData?.({
      type: this.mode === 'dual_rppg' ? 'dual_frame' : 'resp_frame',
      timestampMs,
      faceRgb,
      torsoLuma: luma.buffer,
    });
  }

  _computeFiveFingerRois(data, w, h) {
    // 5 ROIs per Bae et al. (2022): Full, Left, Right, Top, Bottom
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

  drawOverlay(snapshot) {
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
      ctx.fillRect(14, 14, 290, 32);
      ctx.fillStyle = '#f8fafc';
      ctx.font = '600 13px system-ui, sans-serif';
      const roiLabel = ['Full', 'Left', 'Right', 'Top', 'Bottom'][selRoi] || 'Auto';
      ctx.fillText(`Place fingertip gently over camera • ROI: ${roiLabel}`, 24, 34);
      return;
    }

    const toDisplayRect = (roi) => {
      const rx = this.mirror ? (1 - roi.x - roi.w) : roi.x;
      return { x: rx * w, y: roi.y * h, w: roi.w * w, h: roi.h * h };
    };

    if (this.mode === 'dual_rppg') {
      const fr = toDisplayRect(this.faceRoi);
      ctx.strokeStyle = '#38bdf8';
      ctx.lineWidth = 2.5;
      ctx.strokeRect(fr.x, fr.y, fr.w, fr.h);
      ctx.fillStyle = 'rgba(11, 18, 32, 0.78)';
      ctx.fillRect(fr.x, Math.max(2, fr.y - 22), 118, 20);
      ctx.fillStyle = '#38bdf8';
      ctx.font = '600 12px system-ui, sans-serif';
      ctx.fillText('Face rPPG ROI', fr.x + 6, Math.max(16, fr.y - 8));
    }

    // Chest ROI + 4 quadrants (5-region Bae et al. ensemble)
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

    ctx.fillStyle = 'rgba(11, 18, 32, 0.78)';
    ctx.fillRect(tr.x, Math.max(2, tr.y - 22), 165, 20);
    ctx.fillStyle = '#34d399';
    ctx.font = '600 12px system-ui, sans-serif';
    ctx.fillText('Upper-Torso 5-ROI (RR)', tr.x + 6, Math.max(16, tr.y - 8));
  }

  _bindPointerEvents() {
    const toRawNorm = (ev) => {
      const rect = this.overlay.getBoundingClientRect();
      let nx = (ev.clientX - rect.left) / Math.max(1, rect.width);
      const ny = (ev.clientY - rect.top) / Math.max(1, rect.height);
      if (this.mirror) nx = 1 - nx;
      return { x: Math.min(1, Math.max(0, nx)), y: Math.min(1, Math.max(0, ny)) };
    };

    const inRect = (pt, r) => pt.x >= r.x && pt.x <= r.x + r.w && pt.y >= r.y && pt.y <= r.y + r.h;

    this.overlay.addEventListener('pointerdown', (ev) => {
      if (this.mode === 'finger_ppg') return;
      const pt = toRawNorm(ev);
      if (this.mode === 'dual_rppg' && inRect(pt, this.faceRoi)) {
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
      const target = this.dragTarget === 'face' ? this.faceRoi : this.torsoRoi;
      target.x = Math.min(0.98 - target.w, Math.max(0.02, pt.x - this.dragOffset.dx));
      target.y = Math.min(0.98 - target.h, Math.max(0.02, pt.y - this.dragOffset.dy));
      this.drawOverlay(null);
    });

    const endDrag = () => { this.dragTarget = null; };
    this.overlay.addEventListener('pointerup', endDrag);
    this.overlay.addEventListener('pointercancel', endDrag);
  }
}
