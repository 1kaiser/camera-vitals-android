#!/usr/bin/env python3
"""End-to-end headless Chrome verification for the Camera Vitals PWA."""

import base64
import functools
import hashlib
import http.server
import json
import os
import shutil
import socket
import socketserver
import struct
import subprocess
import sys
import tempfile
import threading
import time
import urllib.request
from pathlib import Path
import numpy as np

ROOT = Path(__file__).resolve().parent.parent
WEB_DIR = ROOT / "web"
OUT_DIR = ROOT / "docs" / "images"
CHROME_BIN = "/usr/bin/google-chrome"
CDP_PORT = 9229


def generate_synthetic_y4m(out_path: Path, width: int = 640, height: int = 480, fps: int = 30, duration_s: int = 18):
    """Generates a deterministic YUV420p .y4m video with 72.0 BPM facial rPPG + 16.0 br/min torso motion."""
    n_frames = fps * duration_s
    yy, xx = np.mgrid[0:height, 0:width].astype(np.float32)

    # Face ROI region: x in [240..400], y in [55..175]
    face_mask = (xx >= 240) & (xx <= 400) & (yy >= 55) & (yy <= 175)
    # Torso ROI region: x in [110..530], y in [205..455]
    torso_mask = (xx >= 110) & (xx <= 530) & (yy >= 205) & (yy <= 455)

    # Background base frame (dark studio wall)
    base_y = np.full((height, width), 36.0, dtype=np.float32)
    base_u = np.full((height, width), 128.0, dtype=np.float32)
    base_v = np.full((height, width), 128.0, dtype=np.float32)

    # Realistic YCbCr skin tone inside face box (R~198, G~149, B~126)
    base_y[face_mask] = 160.0
    base_u[face_mask] = 109.0
    base_v[face_mask] = 149.0

    # Precompute torso coordinates
    tx = xx[torso_mask]
    ty = yy[torso_mask]

    hr_hz = 72.0 / 60.0        # 1.20 Hz -> 72.0 BPM
    rr_hz = 16.0 / 60.0        # 0.26667 Hz -> 16.0 br/min

    with open(out_path, "wb") as f:
        header = f"YUV4MPEG2 W{width} H{height} F{fps}:1 Ip A1:1 C420jpeg\n".encode("ascii")
        f.write(header)

        for i in range(n_frames):
            t = i / float(fps)
            y_plane = base_y.copy()
            u_plane = base_u.copy()
            v_plane = base_v.copy()

            # Facial rPPG modulation (strongest in G -> shifts Y & Cb/Cr cleanly without altering skin detection)
            pulse = np.sin(2.0 * np.pi * hr_hz * t)
            # In YCbCr: dR=0.8*p, dG=2.6*p, dB=0.6*p -> dY ≈ +1.85*p, dCb ≈ -0.68*p, dCr ≈ -0.74*p
            y_plane[face_mask] += 1.85 * pulse
            u_plane[face_mask] -= 0.68 * pulse
            v_plane[face_mask] -= 0.74 * pulse

            # Vertical respiratory translation of textured plaid shirt (+-1.8 px)
            dy = 1.8 * np.sin(2.0 * np.pi * rr_hz * t)
            ys = ty - dy
            shirt_luma = (
                130.0
                + 42.0 * np.sin(2.0 * np.pi * ys / 22.0)
                + 28.0 * np.cos(2.0 * np.pi * ys / 37.0)
                + 22.0 * np.cos(2.0 * np.pi * tx / 28.0) * np.sin(2.0 * np.pi * ys / 19.0)
            )
            y_plane[torso_mask] = np.clip(shirt_luma, 16.0, 235.0)
            u_plane[torso_mask] = 142.0
            v_plane[torso_mask] = 114.0

            y_u8 = np.clip(np.rint(y_plane), 0, 255).astype(np.uint8)
            u_sub = np.clip(
                np.rint(u_plane.reshape(height // 2, 2, width // 2, 2).mean(axis=(1, 3))), 0, 255
            ).astype(np.uint8)
            v_sub = np.clip(
                np.rint(v_plane.reshape(height // 2, 2, width // 2, 2).mean(axis=(1, 3))), 0, 255
            ).astype(np.uint8)

            f.write(b"FRAME\n")
            f.write(y_u8.tobytes())
            f.write(u_sub.tobytes())
            f.write(v_sub.tobytes())


def generate_two_person_y4m(out_path: Path, width: int = 640, height: int = 480, fps: int = 30, duration_s: int = 16):
    """Generates a deterministic 2-person YUV420p .y4m video (left 72 BPM / 16 br/min, right 60 BPM / 12 br/min)."""
    n_frames = fps * duration_s
    yy, xx = np.mgrid[0:height, 0:width].astype(np.float32)

    l_face = (xx >= 90) & (xx <= 210) & (yy >= 55) & (yy <= 175)
    r_face = (xx >= 430) & (xx <= 550) & (yy >= 55) & (yy <= 175)
    l_torso = (xx >= 50) & (xx <= 290) & (yy >= 205) & (yy <= 455)
    r_torso = (xx >= 350) & (xx <= 590) & (yy >= 205) & (yy <= 455)

    base_y = np.full((height, width), 32.0, dtype=np.float32)
    base_u = np.full((height, width), 128.0, dtype=np.float32)
    base_v = np.full((height, width), 128.0, dtype=np.float32)
    for fmask in (l_face, r_face):
        base_y[fmask] = 162.0
        base_u[fmask] = 109.0
        base_v[fmask] = 149.0

    l_tx, l_ty = xx[l_torso], yy[l_torso]
    r_tx, r_ty = xx[r_torso], yy[r_torso]

    with open(out_path, "wb") as f:
        f.write(f"YUV4MPEG2 W{width} H{height} F{fps}:1 Ip A1:1 C420jpeg\n".encode("ascii"))
        for i in range(n_frames):
            t = i / float(fps)
            y_plane = base_y.copy()
            u_plane = base_u.copy()
            v_plane = base_v.copy()

            p_l = np.sin(2.0 * np.pi * (72.0 / 60.0) * t)
            y_plane[l_face] += 1.85 * p_l
            u_plane[l_face] -= 0.68 * p_l
            v_plane[l_face] -= 0.74 * p_l

            p_r = np.sin(2.0 * np.pi * (60.0 / 60.0) * t)
            y_plane[r_face] += 1.85 * p_r
            u_plane[r_face] -= 0.68 * p_r
            v_plane[r_face] -= 0.74 * p_r

            dy_l = 1.8 * np.sin(2.0 * np.pi * (16.0 / 60.0) * t)
            ys_l = l_ty - dy_l
            y_plane[l_torso] = np.clip(
                130.0 + 42.0 * np.sin(2.0 * np.pi * ys_l / 22.0) + 28.0 * np.cos(2.0 * np.pi * l_tx / 28.0),
                16.0, 235.0
            )
            u_plane[l_torso] = 142.0
            v_plane[l_torso] = 114.0

            dy_r = 1.8 * np.sin(2.0 * np.pi * (12.0 / 60.0) * t)
            ys_r = r_ty - dy_r
            y_plane[r_torso] = np.clip(
                130.0 + 42.0 * np.sin(2.0 * np.pi * ys_r / 22.0) + 28.0 * np.cos(2.0 * np.pi * r_tx / 28.0),
                16.0, 235.0
            )
            u_plane[r_torso] = 142.0
            v_plane[r_torso] = 114.0

            y_u8 = np.clip(np.rint(y_plane), 0, 255).astype(np.uint8)
            u_sub = np.clip(np.rint(u_plane.reshape(height // 2, 2, width // 2, 2).mean(axis=(1, 3))), 0, 255).astype(np.uint8)
            v_sub = np.clip(np.rint(v_plane.reshape(height // 2, 2, width // 2, 2).mean(axis=(1, 3))), 0, 255).astype(np.uint8)
            f.write(b"FRAME\n")
            f.write(y_u8.tobytes())
            f.write(u_sub.tobytes())
            f.write(v_sub.tobytes())


class SimpleCdpClient:
    """Minimal RFC 6455 WebSocket client for headless Chrome CDP."""

    def __init__(self, ws_url: str):
        assert ws_url.startswith("ws://")
        rest = ws_url[5:]
        host_port, path = rest.split("/", 1)
        host, port_str = host_port.split(":")
        self.sock = socket.create_connection((host, int(port_str)), timeout=15.0)
        key = base64.b64encode(os.urandom(16)).decode("ascii")
        req = (
            f"GET /{path} HTTP/1.1\r\n"
            f"Host: {host_port}\r\n"
            f"Upgrade: websocket\r\n"
            f"Connection: Upgrade\r\n"
            f"Sec-WebSocket-Key: {key}\r\n"
            f"Sec-WebSocket-Version: 13\r\n\r\n"
        )
        self.sock.sendall(req.encode("ascii"))
        buf = b""
        while b"\r\n\r\n" not in buf:
            buf += self.sock.recv(4096)
        assert b"HTTP/1.1 101 " in buf, f"WebSocket handshake failed: {buf!r}"
        self.msg_id = 0
        self.events = []

    def _send_frame(self, payload: bytes):
        mask = os.urandom(4)
        header = bytearray([0x81])
        length = len(payload)
        if length < 126:
            header.append(0x80 | length)
        elif length < 65536:
            header.append(0x80 | 126)
            header.extend(struct.pack("!H", length))
        else:
            header.append(0x80 | 127)
            header.extend(struct.pack("!Q", length))
        header.extend(mask)
        masked = bytes(payload[i] ^ mask[i % 4] for i in range(length))
        self.sock.sendall(bytes(header) + masked)

    def _recv_exact(self, n: int) -> bytes:
        chunks = []
        rem = n
        while rem > 0:
            c = self.sock.recv(rem)
            if not c:
                raise EOFError("WebSocket closed")
            chunks.append(c)
            rem -= len(c)
        return b"".join(chunks)

    def _recv_frame(self) -> str:
        while True:
            b1, b2 = self._recv_exact(2)
            opcode = b1 & 0x0F
            masked = (b2 & 0x80) != 0
            length = b2 & 0x7F
            if length == 126:
                length = struct.unpack("!H", self._recv_exact(2))[0]
            elif length == 127:
                length = struct.unpack("!Q", self._recv_exact(8))[0]
            mask_key = self._recv_exact(4) if masked else None
            payload = self._recv_exact(length)
            if mask_key:
                payload = bytes(payload[i] ^ mask_key[i % 4] for i in range(length))
            if opcode == 0x8:
                raise EOFError("WebSocket close frame")
            if opcode == 0x9:
                # Pong
                continue
            if opcode in (0x1, 0x0):
                return payload.decode("utf-8", errors="replace")

    def call(self, method: str, params: dict = None) -> dict:
        self.msg_id += 1
        cid = self.msg_id
        self._send_frame(json.dumps({"id": cid, "method": method, "params": params or {}}).encode("utf-8"))
        while True:
            raw = self._recv_frame()
            msg = json.loads(raw)
            if msg.get("id") == cid:
                if "error" in msg:
                    raise RuntimeError(f"CDP {method} error: {msg['error']}")
                return msg.get("result", {})
            else:
                self.events.append(msg)

    def eval_js(self, expr: str):
        res = self.call("Runtime.evaluate", {"expression": expr, "returnByValue": True, "awaitPromise": True})
        if "exceptionDetails" in res:
            raise RuntimeError(f"JS exception: {res['exceptionDetails']}")
        return res.get("result", {}).get("value")

    def close(self):
        try:
            self.sock.close()
        except Exception:
            pass


class QuietHandler(http.server.SimpleHTTPRequestHandler):
    def log_message(self, format, *args):
        pass


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    y4m_path = Path("/tmp/synthetic_vitals_webcam.y4m")
    chrome_profile = Path("/tmp/camera_vitals_pwa_verify")
    if chrome_profile.exists():
        shutil.rmtree(chrome_profile, ignore_errors=True)
    chrome_profile.mkdir(parents=True, exist_ok=True)

    print("1. Generating synthetic 640x480 @ 30 FPS .y4m webcam stream (HR=72.0 BPM, RR=16.0 br/min)...")
    generate_synthetic_y4m(y4m_path, duration_s=18)

    handler = functools.partial(QuietHandler, directory=str(WEB_DIR))
    httpd = socketserver.TCPServer(("127.0.0.1", 0), handler)
    port = httpd.server_address[1]
    srv_thread = threading.Thread(target=httpd.serve_forever, daemon=True)
    srv_thread.start()
    url = f"http://127.0.0.1:{port}/index.html"
    print(f"2. Serving {WEB_DIR} on {url}")

    chrome_proc = None
    cdp = None
    try:
        chrome_cmd = [
            CHROME_BIN,
            "--headless=new",
            f"--user-data-dir={chrome_profile}",
            f"--remote-debugging-port={CDP_PORT}",
            "--no-sandbox",
            "--disable-gpu",
            "--disable-dev-shm-usage",
            "--disable-extensions",
            "--disable-component-update",
            "--disable-background-networking",
            "--disable-sync",
            "--no-proxy-server",
            "--window-size=1280,800",
            "--use-fake-ui-for-media-stream",
            "--use-fake-device-for-media-stream",
            f"--use-file-for-fake-video-capture={y4m_path}",
            "--autoplay-policy=no-user-gesture-required",
            url,
        ]
        chrome_proc = subprocess.Popen(chrome_cmd, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)

        opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
        ws_url = None
        for _ in range(40):
            try:
                with opener.open(f"http://127.0.0.1:{CDP_PORT}/json/list", timeout=1.0) as r:
                    pages = json.loads(r.read().decode("utf-8"))
                for p in pages:
                    if p.get("type") == "page" and "webSocketDebuggerUrl" in p:
                        ws_url = p["webSocketDebuggerUrl"]
                        break
                if ws_url:
                    break
            except Exception:
                time.sleep(0.25)
        if not ws_url:
            err_msg = chrome_proc.stderr.read().decode("utf-8", errors="replace") if chrome_proc.stderr else ""
            raise AssertionError(f"Failed to obtain CDP WebSocket URL; stderr={err_msg[:800]}")

        cdp = SimpleCdpClient(ws_url)
        cdp.call("Runtime.enable")
        cdp.call("Page.enable")
        cdp.call("Emulation.setDeviceMetricsOverride", {"width": 1280, "height": 800, "deviceScaleFactor": 1, "mobile": False})

        # Wait for worker ready
        ready_state = None
        for _ in range(40):
            ready_state = cdp.eval_js("window.__VITALS_DEBUG__ && window.__VITALS_DEBUG__.getState()")
            if ready_state and ready_state.get("workerReady"):
                break
            time.sleep(0.25)
        assert ready_state and ready_state.get("workerReady"), f"Worker did not boot: {ready_state}"
        print(f"3. Worker booted cleanly with backend={ready_state['workerBackend']}")
        assert ready_state["workerBackend"] == "wasmJs", f"Expected wasmJs backend, got {ready_state['workerBackend']}"

        # Wait briefly for SW badge update
        time.sleep(1.0)
        sw_text = cdp.eval_js("document.getElementById('swBadge').textContent")
        print(f"   SW status: {sw_text}")

        # Verify auto-start launched capture automatically on worker ready
        auto_state = None
        for _ in range(25):
            auto_state = cdp.eval_js("window.__VITALS_DEBUG__.getState()")
            if auto_state and auto_state.get("isMeasuring"):
                break
            time.sleep(0.2)
        assert auto_state and auto_state.get("isMeasuring"), f"Expected auto-start isMeasuring=True on ready, got {auto_state}"
        print("4. Auto-started Dual Webcam HR+RR measurement automatically on launch (no manual click needed)!")

        # Poll for ~14 seconds until elapsed >= 12s and valid HR + RR converge
        state = None
        for sec in range(1, 20):
            time.sleep(1.0)
            state = cdp.eval_js("window.__VITALS_DEBUG__.getState()")
            snap = state.get("lastSnapshot") or {}
            hr = snap.get("heartRate") or {}
            rr = snap.get("respRate") or {}
            elapsed = snap.get("elapsedSec", 0.0)
            print(
                f"   t={elapsed:4.1f}s | HR={hr.get('bpm', 0):5.1f} BPM (sqi={hr.get('confidenceSqi', 0):.2f}) | "
                f"RR={rr.get('breathsPerMin', 0):4.1f} br/min (sqi={rr.get('confidenceSqi', 0):.2f}) | fps={hr.get('effectiveFps', 0):.1f}"
            )
            if elapsed >= 15.0 and hr.get("bpm", 0) > 0 and rr.get("breathsPerMin", 0) > 0:
                break

        snap = state["lastSnapshot"]
        hr_bpm = snap["heartRate"]["bpm"]
        hr_sqi = snap["heartRate"]["confidenceSqi"]
        rr_val = snap["respRate"]["breathsPerMin"]
        rr_sqi = snap["respRate"]["confidenceSqi"]
        breath_count = snap["respRate"].get("breathCount", 0)
        breath_phase = snap["respRate"].get("breathPhase", "IDLE")
        print(f"   Breath counter: count={breath_count}, phase={breath_phase}")

        # Test Enroll Live profile + IndexedDB persistence
        cdp.eval_js("document.getElementById('profileNameInput').value = 'Demo Subject'; document.getElementById('enrollLiveBtn').click();")
        time.sleep(0.8)
        saved_ok = cdp.eval_js("window.__VITALS_DEBUG__.saveSyntheticSessionForActiveProfile()")
        time.sleep(0.4)
        state_after = cdp.eval_js("window.__VITALS_DEBUG__.getState()")
        hist_text = cdp.eval_js("document.getElementById('historyList').innerText")
        print(f"   Profile DB: count={state_after.get('profileCount')}, active={state_after.get('activeProfile')}, saved={saved_ok}")

        # Verify Card Style Switcher (Overlay <-> Framed White)
        initial_style = cdp.eval_js("document.body.dataset.heroStyle")
        assert initial_style == "overlay", f"Expected default heroStyle='overlay', got {initial_style}"
        cdp.eval_js("document.getElementById('cardStyleToggleBtn').click()")
        time.sleep(0.35)
        framed_style = cdp.eval_js("document.body.dataset.heroStyle")
        assert framed_style == "framed", f"Expected toggled heroStyle='framed', got {framed_style}"
        shot_framed = cdp.call("Page.captureScreenshot", {"format": "png"})
        out_framed = OUT_DIR / "pwa_desktop_framed_verify.png"
        out_framed.write_bytes(base64.b64decode(shot_framed["data"]))
        print(f"5. Saved Framed White variant screenshot: {out_framed} (1280x800)")
        cdp.eval_js("document.getElementById('cardStyleToggleBtn').click()")
        time.sleep(0.35)
        restored_style = cdp.eval_js("document.body.dataset.heroStyle")
        assert restored_style == "overlay", f"Expected restored heroStyle='overlay', got {restored_style}"

        # Verify Option A Full-Screen Capture Mode + Overlaid KPIs & Sparkline on Mobile Portrait
        cdp.call("Emulation.setDeviceMetricsOverride", {"width": 390, "height": 844, "deviceScaleFactor": 1, "mobile": True})
        cdp.eval_js("document.getElementById('fullScreenBtn').click()")
        time.sleep(0.5)
        fs_state = cdp.eval_js("window.__VITALS_DEBUG__.getState()")
        assert fs_state.get("fullScreenCapture"), f"Expected fullScreenCapture=True, got {fs_state}"
        overlay_hr = cdp.eval_js("document.getElementById('overlayHrVal').textContent")
        overlay_rr = cdp.eval_js("document.getElementById('overlayRrVal').textContent")
        assert overlay_hr not in (None, "", "--"), f"Expected live overlaid HR value, got {overlay_hr}"
        assert overlay_rr not in (None, "", "--"), f"Expected live overlaid RR value, got {overlay_rr}"
        shot_fs = cdp.call("Page.captureScreenshot", {"format": "png"})
        out_fs = OUT_DIR / "pwa_fullscreen_verify.png"
        out_fs.write_bytes(base64.b64decode(shot_fs["data"]))
        print(f"5. Saved Option A Full-Screen overlay screenshot: {out_fs} (390x844, HR={overlay_hr}, RR={overlay_rr})")
        cdp.eval_js("document.getElementById('exitFullScreenBtn').click()")
        time.sleep(0.35)
        fs_exit_state = cdp.eval_js("window.__VITALS_DEBUG__.getState()")
        assert not fs_exit_state.get("fullScreenCapture"), f"Expected fullScreenCapture=False after exit, got {fs_exit_state}"

        # Capture dashboard screenshots at Desktop (1280x800), Tablet (1024x768), and Phone (390x844) while active
        for name, w, h, mobile in [
            ("pwa_desktop_verify.png", 1280, 800, False),
            ("pwa_tablet_verify.png", 1024, 768, False),
            ("pwa_phone_verify.png", 390, 844, True),
        ]:
            cdp.call("Emulation.setDeviceMetricsOverride", {"width": w, "height": h, "deviceScaleFactor": 1, "mobile": mobile})
            time.sleep(0.4)
            shot = cdp.call("Page.captureScreenshot", {"format": "png"})
            out_img = OUT_DIR / name
            out_img.write_bytes(base64.b64decode(shot["data"]))
            print(f"5. Saved viewport screenshot: {out_img} ({w}x{h})")

        # Verify Strict-Physiological Respiration Break Coach + Guided Pacer + Low-CPU + >=60s Away Reset
        cdp.call("Emulation.setDeviceMetricsOverride", {"width": 1280, "height": 800, "deviceScaleFactor": 1, "mobile": False})
        assert cdp.eval_js("Boolean(document.getElementById('breakCoachCard'))"), "Missing #breakCoachCard"
        assert cdp.eval_js("Boolean(window.__VITALS_DEBUG__.getState().breakCoach)"), "Missing breakCoach state"
        live_cal_sec = cdp.eval_js("window.__VITALS_DEBUG__.getState().breakCoach?.baselineSampleSec || 0")
        assert live_cal_sec > 2.0, f"Expected live calibration progress during stream, got {live_cal_sec}"

        # Toggle Low-CPU Desk Mode on -> off cleanly
        cdp.eval_js("document.getElementById('lowCpuDeskBtn').click()")
        time.sleep(0.15)
        assert cdp.eval_js("window.__VITALS_DEBUG__.getState().lowCpuDeskMode") is True
        cdp.eval_js("document.getElementById('lowCpuDeskBtn').click()")
        time.sleep(0.15)
        assert cdp.eval_js("window.__VITALS_DEBUG__.getState().lowCpuDeskMode") is False

        # Stop live camera capture before feeding deterministic synthetic break-coach timestamps
        cdp.eval_js("document.getElementById('startStopBtn').click()")
        time.sleep(0.35)
        assert cdp.eval_js("window.__VITALS_DEBUG__.getState().isMeasuring") is False

        bc_res = cdp.eval_js(
            """
            (async () => {
              const d = window.__VITALS_DEBUG__;
              await d.resetBreakAdvisorDebug(14.0, 68.0);
              let t = 1000.0;
              let breaths = 1;
              await d.injectBreakAdvisorTick({ timestampMs: t, subjectPresent: true, rrBrMin: 14.0, rrSqi: 0.85, breathCount: breaths, breathPhase: 'INHALE', lastBreathIntervalSec: 4.2, motionGated: false, hrBpm: 68.0, hrSqi: 0.8 });
              for (let k = 1; k <= 95; k++) {
                t += 1000.0;
                if (k % 3 === 0) breaths++;
                await d.injectBreakAdvisorTick({ timestampMs: t, subjectPresent: true, rrBrMin: 18.8, rrSqi: 0.85, breathCount: breaths, breathPhase: 'EXHALE', lastBreathIntervalSec: 3.2, motionGated: false, hrBpm: 78.0, hrSqi: 0.8 });
              }
              const suggested = d.getState().breakCoach;
              const headlineSuggest = document.getElementById('breakHeadline').textContent;
              const hasSuggestClass = document.getElementById('breakCoachCard').classList.contains('break-suggested');

              document.getElementById('breakPacerBtn').click();
              await new Promise(r => setTimeout(r, 150));
              for (let k = 1; k <= 10; k++) {
                t += 1000.0;
                const phase = (k % 10) < 4 ? 'INHALE' : 'EXHALE';
                await d.injectBreakAdvisorTick({ timestampMs: t, subjectPresent: true, rrBrMin: 6.5, rrSqi: 0.85, breathCount: breaths + (k === 10 ? 1 : 0), breathPhase: phase, lastBreathIntervalSec: 9.2, motionGated: false, hrBpm: 64.0, hrSqi: 0.8 });
              }
              const pacingState = d.getState().breakCoach;
              const pacerVisible = !document.getElementById('breakPacerPanel').classList.contains('hidden');
              document.getElementById('pacerStopBtn').click();
              await new Promise(r => setTimeout(r, 150));
              const pacerHidden = document.getElementById('breakPacerPanel').classList.contains('hidden');

              document.getElementById('breakSnoozeBtn').click();
              await new Promise(r => setTimeout(r, 150));
              const snoozedState = d.getState().breakCoach;

              await d.resetBreakAdvisorDebug(14.0, 68.0);
              t = 1000.0; breaths = 1;
              await d.injectBreakAdvisorTick({ timestampMs: t, subjectPresent: true, rrBrMin: 14.0, rrSqi: 0.85, breathCount: breaths, breathPhase: 'INHALE', lastBreathIntervalSec: 4.2, motionGated: false, hrBpm: 68.0, hrSqi: 0.8 });
              for (let k = 1; k <= 95; k++) {
                t += 1000.0;
                if (k % 3 === 0) breaths++;
                await d.injectBreakAdvisorTick({ timestampMs: t, subjectPresent: true, rrBrMin: 19.0, rrSqi: 0.85, breathCount: breaths, breathPhase: 'EXHALE', lastBreathIntervalSec: 3.1, motionGated: false, hrBpm: 79.0, hrSqi: 0.8 });
              }
              for (let k = 1; k <= 65; k++) {
                t += 1000.0;
                await d.injectBreakAdvisorTick({ timestampMs: t, subjectPresent: false, rrBrMin: 0.0, rrSqi: 0.0, breathCount: breaths, breathPhase: 'IDLE', lastBreathIntervalSec: 0.0, motionGated: false, hrBpm: 0.0, hrSqi: 0.0 });
              }
              const awayResetState = d.getState().breakCoach;
              return { suggested, headlineSuggest, hasSuggestClass, pacingState, pacerVisible, pacerHidden, snoozedState, awayResetState };
            })()
            """
        )
        assert bc_res["suggested"]["status"] == "SUGGESTED", f"Expected SUGGESTED, got {bc_res['suggested']}"
        assert bc_res["suggested"]["reason"] == "ELEVATED_RR_DRIFT", f"Expected ELEVATED_RR_DRIFT, got {bc_res['suggested']}"
        assert bc_res["hasSuggestClass"] and "Drift" in bc_res["headlineSuggest"], f"Break banner UI mismatch: {bc_res}"
        assert bc_res["pacerVisible"] and bc_res["pacerHidden"], "Guided pacer visibility toggle failed"
        assert bc_res["pacingState"]["pacer"]["syncRatio"] >= 0.85, f"Expected pacer sync >= 0.85, got {bc_res['pacingState']}"
        assert bc_res["snoozedState"]["status"] == "SNOOZED", f"Expected SNOOZED, got {bc_res['snoozedState']}"
        assert bc_res["awayResetState"]["status"] == "AWAY", f"Expected AWAY, got {bc_res['awayResetState']}"
        assert bc_res["awayResetState"]["reason"] == "NONE" and bc_res["awayResetState"]["strainScore"] == 0.0, f"Away reset failed: {bc_res['awayResetState']}"
        print("6. Break Coach verified E2E: live cal -> ELEVATED_RR_DRIFT -> 60s Pacer (sync>=0.85) -> SNOOZED -> >=60s AWAY auto-reset!")

        # Check JS console / uncaught exceptions
        errors = [
            e for e in cdp.events
            if e.get("method") == "Runtime.exceptionThrown"
            or (e.get("method") == "Runtime.consoleAPICalled" and e.get("params", {}).get("type") == "error")
        ]
        assert len(errors) == 0, f"Console/Runtime errors detected: {errors}"
        assert abs(hr_bpm - 72.0) <= 2.0, f"HR mismatch: expected 72.0+-2.0 BPM, got {hr_bpm}"
        assert hr_sqi >= 0.40, f"HR SQI too low: {hr_sqi}"
        assert abs(rr_val - 16.0) <= 1.0, f"RR mismatch: expected 16.0+-1.0 br/min, got {rr_val}"
        assert rr_sqi >= 0.40, f"RR SQI too low: {rr_sqi}"
        assert breath_count >= 3, f"Expected breathCount >= 3 at 16 br/min over 13+s, got {breath_count}"
        assert state_after.get("profileCount", 0) >= 2, f"Expected >=2 profiles after enrollment, got {state_after}"
        assert "16." in hist_text or "b)" in hist_text, f"Expected persisted breath count in history list, got: {hist_text}"

        print(
            f"PASS! Verified Desktop/Tablet/Phone PWA end-to-end: HR={hr_bpm:.2f} BPM, "
            f"RR={rr_val:.2f} br/min, Breaths={breath_count} ({breath_phase}), Profiles={state_after.get('profileCount')}, zero JS errors."
        )
    finally:
        if cdp:
            cdp.close()
        if chrome_proc:
            chrome_proc.terminate()
            try:
                chrome_proc.wait(timeout=5)
            except subprocess.TimeoutExpired:
                chrome_proc.kill()
        verify_two_person_chrome(url)
        httpd.shutdown()
        httpd.server_close()
        shutil.rmtree(chrome_profile, ignore_errors=True)
        if y4m_path.exists():
            y4m_path.unlink()


def verify_two_person_chrome(url: str):
    two_y4m = Path("/tmp/synthetic_two_people.y4m")
    two_profile = Path("/tmp/camera_vitals_pwa_verify_2p")
    shutil.rmtree(two_profile, ignore_errors=True)
    two_profile.mkdir(parents=True, exist_ok=True)
    generate_two_person_y4m(two_y4m, duration_s=17)

    chrome_proc2 = None
    cdp2 = None
    try:
        cdp_port2 = CDP_PORT + 1
        cmd2 = [
            CHROME_BIN,
            "--headless=new",
            f"--user-data-dir={two_profile}",
            f"--remote-debugging-port={cdp_port2}",
            "--no-sandbox",
            "--disable-gpu",
            "--disable-dev-shm-usage",
            "--disable-extensions",
            "--disable-component-update",
            "--disable-background-networking",
            "--disable-sync",
            "--no-proxy-server",
            "--window-size=1280,800",
            "--use-fake-ui-for-media-stream",
            "--use-fake-device-for-media-stream",
            f"--use-file-for-fake-video-capture={two_y4m}",
            "--autoplay-policy=no-user-gesture-required",
            url,
        ]
        chrome_proc2 = subprocess.Popen(cmd2, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)
        opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
        ws_url = None
        for _ in range(40):
            try:
                with opener.open(f"http://127.0.0.1:{cdp_port2}/json/list", timeout=1.0) as r:
                    pages = json.loads(r.read().decode("utf-8"))
                for p in pages:
                    if p.get("type") == "page" and "webSocketDebuggerUrl" in p:
                        ws_url = p["webSocketDebuggerUrl"]
                        break
                if ws_url:
                    break
            except Exception:
                time.sleep(0.25)
        assert ws_url, "Failed to obtain CDP WebSocket URL for 2-person verification"

        cdp2 = SimpleCdpClient(ws_url)
        cdp2.call("Runtime.enable")
        cdp2.call("Page.enable")
        cdp2.call("Emulation.setDeviceMetricsOverride", {"width": 1280, "height": 800, "deviceScaleFactor": 1, "mobile": False})

        st2 = None
        for _ in range(25):
            time.sleep(1.0)
            st2 = cdp2.eval_js("window.__VITALS_DEBUG__ && window.__VITALS_DEBUG__.getState()")
            mp = (st2 or {}).get("multiPerson") or {}
            people = mp.get("people") or []
            if len(people) == 2 and all(
                (p.get("elapsedSec", 0) >= 13.5 and (p.get("heartRate") or {}).get("bpm", 0) > 0 and (p.get("respRate") or {}).get("breathsPerMin", 0) > 0)
                for p in people
            ):
                break

        mp = (st2 or {}).get("multiPerson") or {}
        people = mp.get("people") or []
        assert len(people) == 2, f"Expected 2 simultaneous people in PWA, got {mp}"
        p_left, p_right = people[0], people[1]
        l_hr = p_left["heartRate"]["bpm"]
        l_rr = p_left["respRate"]["breathsPerMin"]
        r_hr = p_right["heartRate"]["bpm"]
        r_rr = p_right["respRate"]["breathsPerMin"]
        assert abs(l_hr - 72.0) <= 3.0, f"Left person HR mismatch: {l_hr}"
        assert abs(l_rr - 16.0) <= 1.5, f"Left person RR mismatch: {l_rr}"
        assert abs(r_hr - 60.0) <= 3.0, f"Right person HR mismatch: {r_hr}"
        assert abs(r_rr - 12.0) <= 1.5, f"Right person RR mismatch: {r_rr}"

        card_info = cdp2.eval_js(
            "({ visible: !document.getElementById('multiPersonCard').classList.contains('hidden'), count: document.querySelectorAll('#multiPersonGrid .multi-person-item').length })"
        )
        assert card_info["visible"] and card_info["count"] == 2, f"Expected #multiPersonCard visible with 2 items, got {card_info}"
        print(
            f"7. Multi-Person PWA E2E verified: Left=(HR={l_hr:.1f} BPM, RR={l_rr:.1f} br/min), "
            f"Right=(HR={r_hr:.1f} BPM, RR={r_rr:.1f} br/min), #multiPersonCard items={card_info['count']}"
        )
    finally:
        if cdp2:
            cdp2.close()
        if chrome_proc2:
            chrome_proc2.terminate()
            try:
                chrome_proc2.wait(timeout=5)
            except subprocess.TimeoutExpired:
                chrome_proc2.kill()
        shutil.rmtree(two_profile, ignore_errors=True)
        if two_y4m.exists():
            two_y4m.unlink()


if __name__ == "__main__":
    main()
