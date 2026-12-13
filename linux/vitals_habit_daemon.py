#!/usr/bin/env python3
"""Standalone Linux respiration habit-tracking daemon + local HTTP/PWA server."""

from __future__ import annotations

import argparse
import base64
import functools
import http.server
import json
import mimetypes
import os
import shutil
import signal
import socketserver
import subprocess
import sys
import threading
import time
from pathlib import Path
from typing import Any, Dict, Optional, Tuple

os.environ.setdefault("OMP_NUM_THREADS", "3")
os.environ.setdefault("OPENBLAS_NUM_THREADS", "3")
os.environ.setdefault("MKL_NUM_THREADS", "3")

THIS_DIR = Path(__file__).resolve().parent
REPO_ROOT = THIS_DIR.parent
DEFAULT_WEB_DIR = REPO_ROOT / "web"
DEFAULT_RUNNER_JS = THIS_DIR / "vitals_core_node_runner.mjs"
DEFAULT_STATUS_PATH = Path.home() / ".local" / "share" / "camera-vitals" / "live_status.json"

sys.path.insert(0, str(THIS_DIR))
from habit_store import DEFAULT_HABIT_DB_PATH, HabitStore  # noqa: E402

mimetypes.add_type("application/javascript", ".mjs")
mimetypes.add_type("application/wasm", ".wasm")
mimetypes.add_type("application/manifest+json", ".webmanifest")


class NodeCoreClient:
    """Thread-safe persistent JSON-line bridge to :vitals-core running in Node."""

    def __init__(self, runner_path: Path, node_bin: str = "node") -> None:
        self.runner_path = Path(runner_path)
        self.node_bin = node_bin
        self._lock = threading.Lock()
        self._seq = 0
        self._proc = subprocess.Popen(
            [self.node_bin, str(self.runner_path)],
            stdin=subprocess.PIPE,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            bufsize=1,
        )

    def call(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        with self._lock:
            if self._proc.poll() is not None:
                err_txt = self._proc.stderr.read() if self._proc.stderr else ""
                raise RuntimeError(f"Node runner exited unexpectedly: {err_txt[:300]}")
            self._seq += 1
            msg = dict(payload)
            msg["id"] = self._seq
            assert self._proc.stdin is not None and self._proc.stdout is not None
            self._proc.stdin.write(json.dumps(msg, separators=(",", ":")) + "\n")
            self._proc.stdin.flush()
            line = self._proc.stdout.readline()
            if not line:
                err_txt = self._proc.stderr.read() if self._proc.stderr else ""
                raise RuntimeError(f"Empty response from Node runner: {err_txt[:300]}")
            resp = json.loads(line)
            if not resp.get("ok"):
                raise RuntimeError(f"Node runner error: {resp.get('error')}")
            return resp

    def close(self) -> None:
        with self._lock:
            if self._proc.poll() is None:
                try:
                    if self._proc.stdin:
                        self._proc.stdin.close()
                    self._proc.wait(timeout=3.0)
                except Exception:
                    self._proc.kill()


class FaceTorsoTracker:
    """Lightweight face -> Bae et al. (2022) upper-torso tracker using OpenCV + YCbCr fallback."""

    TORSO_W = 80
    TORSO_H = 96

    def __init__(self, cv2_mod: Any, np_mod: Any) -> None:
        self.cv2 = cv2_mod
        self.np = np_mod
        self.face_roi = (0.38, 0.12, 0.24, 0.24)
        self.torso_roi = (0.16, 0.42, 0.68, 0.50)
        self._frame_idx = 0
        self._loop_start_s = time.monotonic()
        self._last_face_seen_s = self._loop_start_s
        self._last_multi_seen_s = 0.0
        self._detected_people: list[Dict[str, Tuple[float, float, float, float]]] = []
        self._prev_torso_cy_px: Optional[float] = None
        self._prev_track_ts_ms: Optional[float] = None

        cascade = None
        try:
            haar_dir = getattr(cv2_mod, "data", None)
            if haar_dir and hasattr(haar_dir, "haarcascades"):
                cand = Path(haar_dir.haarcascades) / "haarcascade_frontalface_default.xml"
                if cand.exists():
                    clf = cv2_mod.CascadeClassifier(str(cand))
                    if not clf.empty():
                        cascade = clf
        except Exception:
            cascade = None
        self._cascade = cascade

    def _apply_face_box(self, x: float, y: float, w: float, h: float) -> None:
        alpha = 0.22
        tw = min(0.45, max(0.16, w))
        th = min(0.42, max(0.16, h))
        tx = min(0.96 - tw, max(0.04, x))
        ty = min(0.62 - th, max(0.02, y))
        fx, fy, fw, fh = self.face_roi
        fx = fx + alpha * (tx - fx)
        fy = fy + alpha * (ty - fy)
        fw = fw + alpha * (tw - fw)
        fh = fh + alpha * (th - fh)
        self.face_roi = (fx, fy, fw, fh)

        torso_w = min(0.88, max(0.40, 2.5 * fw))
        torso_h = min(0.58, max(0.30, 1.4 * fh))
        torso_x = min(0.96 - torso_w, max(0.04, fx + fw * 0.5 - torso_w * 0.5))
        torso_y = min(0.97 - torso_h, max(fy + fh * 0.92, fy + fh + 0.03))
        self.torso_roi = (torso_x, torso_y, torso_w, torso_h)

    def _detect_skin_face(self, small_bgr: Any) -> Optional[Tuple[float, float, float, float]]:
        np = self.np
        sh, sw = small_bgr.shape[:2]
        max_y = int(sh * 0.68)
        sub = small_bgr[2:max_y, 4 : sw - 4].astype(np.float32)
        b = sub[:, :, 0]
        g = sub[:, :, 1]
        r = sub[:, :, 2]
        y_luma = 0.299 * r + 0.587 * g + 0.114 * b
        cb = 128.0 - 0.168736 * r - 0.331264 * g + 0.5 * b
        cr = 128.0 + 0.5 * r - 0.418688 * g - 0.081312 * b
        mask = (y_luma > 45.0) & (r > g) & (cb >= 75.0) & (cb <= 132.0) & (cr >= 131.0) & (cr <= 176.0)
        ys, xs = np.nonzero(mask)
        if xs.size < int(sw * sh * 0.022):
            return None
        xs_n = (xs + 4.0) / float(sw)
        ys_n = (ys + 2.0) / float(sh)
        x10, x90 = np.percentile(xs_n, [12, 88])
        y10, y90 = np.percentile(ys_n, [10, 90])
        fw = min(0.42, max(0.16, float(x90 - x10)))
        fh = min(0.38, max(0.16, float(y90 - y10)))
        return (
            min(0.96 - fw, max(0.04, 0.5 * float(x10 + x90) - fw * 0.5)),
            min(0.55 - fh, max(0.03, float(y10))),
            fw,
            fh,
        )

    def _detect_multi_skin_faces(
        self, small_bgr: Any, max_people: int = 4
    ) -> list[Tuple[float, float, float, float]]:
        cv2 = self.cv2
        np = self.np
        sh, sw = small_bgr.shape[:2]
        max_y = int(sh * 0.68)
        sub = small_bgr[2:max_y, 4 : sw - 4].astype(np.float32)
        b = sub[:, :, 0]
        g = sub[:, :, 1]
        r = sub[:, :, 2]
        y_luma = 0.299 * r + 0.587 * g + 0.114 * b
        cb = 128.0 - 0.168736 * r - 0.331264 * g + 0.5 * b
        cr = 128.0 + 0.5 * r - 0.418688 * g - 0.081312 * b
        mask = (
            (y_luma > 45.0)
            & (r > g)
            & (cb >= 75.0)
            & (cb <= 132.0)
            & (cr >= 131.0)
            & (cr <= 176.0)
        ).astype(np.uint8)
        num_labels, _labels, stats, _centroids = cv2.connectedComponentsWithStats(mask, connectivity=8)
        min_area = max(14, int(sw * sh * 0.012))
        comps: list[Tuple[int, Tuple[float, float, float, float]]] = []
        for lbl in range(1, num_labels):
            x, y, w, h, area = [int(v) for v in stats[lbl]]
            if area < min_area or w < 8 or h < 8:
                continue
            fw = min(0.42, max(0.14, w / float(sw)))
            fh = min(0.38, max(0.14, h / float(sh)))
            fx = min(0.96 - fw, max(0.04, (x + 4.0) / float(sw)))
            fy = min(0.55 - fh, max(0.03, (y + 2.0) / float(sh)))
            comps.append((area, (fx, fy, fw, fh)))
        comps.sort(key=lambda item: item[0], reverse=True)
        chosen = [item[1] for item in comps[:max_people]]
        chosen.sort(key=lambda box: box[0] + box[2] * 0.5)
        return chosen

    def _compute_non_overlapping_people(
        self, faces: list[Tuple[float, float, float, float]]
    ) -> list[Dict[str, Tuple[float, float, float, float]]]:
        sorted_faces = sorted(faces, key=lambda b: b[0] + b[2] * 0.5)[:4]
        torsos: list[Tuple[float, float, float, float]] = []
        for fx, fy, fw, fh in sorted_faces:
            tw = min(0.88, max(0.36, 2.5 * fw))
            th = min(0.58, max(0.30, 1.4 * fh))
            tx = min(0.96 - tw, max(0.04, fx + fw * 0.5 - tw * 0.5))
            ty = min(0.97 - th, max(fy + fh * 0.92, fy + fh + 0.03))
            torsos.append((tx, ty, tw, th))

        for i in range(len(sorted_faces) - 1):
            fx_l, _, fw_l, _ = sorted_faces[i]
            fx_r, _, fw_r, _ = sorted_faces[i + 1]
            cx_l = fx_l + fw_l * 0.5
            cx_r = fx_r + fw_r * 0.5
            mid_x = min(0.85, max(0.15, 0.5 * (cx_l + cx_r)))

            tl_x, tl_y, tl_w, tl_h = torsos[i]
            max_right_l = min(0.96, max(0.14, mid_x - 0.01))
            lx0 = min(max_right_l - 0.12, max(0.02, tl_x))
            lx1 = min(tl_x + tl_w, max_right_l)
            if lx1 - lx0 < 0.12:
                lx0 = max(0.02, lx1 - 0.12)
                lx1 = min(0.98, max(lx1, lx0 + 0.12))
            torsos[i] = (lx0, tl_y, max(0.10, lx1 - lx0), tl_h)

            tr_x, tr_y, tr_w, tr_h = torsos[i + 1]
            min_left_r = min(0.86, max(0.04, mid_x + 0.01))
            rx1_orig = min(0.98, max(0.14, tr_x + tr_w))
            rx0 = min(0.86, max(0.02, max(tr_x, min_left_r)))
            rx1 = rx1_orig
            if rx1 - rx0 < 0.12:
                rx1 = min(0.98, rx0 + 0.12)
                rx0 = min(rx0, rx1 - 0.12)
            torsos[i + 1] = (rx0, tr_y, max(0.10, rx1 - rx0), tr_h)

        return [{"faceBox": sorted_faces[i], "torsoBox": torsos[i]} for i in range(len(sorted_faces))]

    def process_frame(
        self,
        bgr: Any,
        timestamp_ms: float,
        wall_now_s: Optional[float] = None,
    ) -> Dict[str, Any]:
        cv2 = self.cv2
        np = self.np
        now_s = time.monotonic() if wall_now_s is None else wall_now_s
        vh, vw = bgr.shape[:2]
        self._frame_idx += 1

        small = cv2.resize(bgr, (160, 120), interpolation=cv2.INTER_AREA)
        if self._frame_idx % 2 == 1:
            detected = None
            all_detected: list[Tuple[float, float, float, float]] = []
            if self._cascade is not None:
                gray_small = cv2.cvtColor(small, cv2.COLOR_BGR2GRAY)
                faces = self._cascade.detectMultiScale(gray_small, scaleFactor=1.15, minNeighbors=3, minSize=(22, 22))
                if len(faces) > 0:
                    all_detected = sorted(
                        [(fx / 160.0, fy / 120.0, fw / 160.0, fh / 120.0) for (fx, fy, fw, fh) in faces],
                        key=lambda b: b[2] * b[3],
                        reverse=True,
                    )[:4]
                    detected = all_detected[0]
            if not all_detected:
                skin_multi = self._detect_multi_skin_faces(small, max_people=4)
                if len(skin_multi) >= 2:
                    all_detected = skin_multi
                    detected = max(skin_multi, key=lambda b: b[2] * b[3])
                else:
                    detected = self._detect_skin_face(small)
                    if detected is not None:
                        all_detected = [detected]
            if detected is not None:
                self._last_face_seen_s = now_s
                self._apply_face_box(*detected)
            if len(all_detected) >= 2:
                self._last_multi_seen_s = now_s
                self._detected_people = self._compute_non_overlapping_people(all_detected)
            elif len(all_detected) == 1 or (now_s - self._last_multi_seen_s > 1.5):
                self._detected_people = []
        elif now_s - self._last_multi_seen_s > 1.5:
            self._detected_people = []

        subject_present = (now_s - self._loop_start_s < 3.5) or ((now_s - self._last_face_seen_s) <= 3.5)

        fx, fy, fw, fh = self.face_roi
        fx0 = max(0, int(fx * 160))
        fy0 = max(0, int(fy * 120))
        fx1 = min(160, max(fx0 + 1, int((fx + fw) * 160)))
        fy1 = min(120, max(fy0 + 1, int((fy + fh) * 120)))
        f_patch = small[fy0:fy1, fx0:fx1]
        mean_bgr = f_patch.mean(axis=(0, 1)) if f_patch.size > 0 else np.array([120.0, 140.0, 180.0])
        face_rgb = [float(mean_bgr[2]), float(mean_bgr[1]), float(mean_bgr[0])]

        tx, ty, tw, th = self.torso_roi
        torso_cy_px = (ty + 0.5 * th) * vh
        torso_h_px = max(24.0, th * vh)
        box_dy_patch_px = 0.0
        motion_gated = False
        if self._prev_torso_cy_px is not None and self._prev_track_ts_ms is not None and timestamp_ms > self._prev_track_ts_ms + 1.0:
            dy_px = torso_cy_px - self._prev_torso_cy_px
            box_dy_patch_px = dy_px * (self.TORSO_H / torso_h_px)
            speed_px_s = abs(dy_px) / ((timestamp_ms - self._prev_track_ts_ms) / 1000.0)
            motion_gated = speed_px_s > 45.0
        self._prev_torso_cy_px = torso_cy_px
        self._prev_track_ts_ms = timestamp_ms

        sx0 = max(0, int(tx * vw))
        sy0 = max(0, int(ty * vh))
        sx1 = min(vw, max(sx0 + 8, int((tx + tw) * vw)))
        sy1 = min(vh, max(sy0 + 8, int((ty + th) * vh)))
        torso_crop = bgr[sy0:sy1, sx0:sx1]
        torso_resized = cv2.resize(torso_crop, (self.TORSO_W, self.TORSO_H), interpolation=cv2.INTER_AREA)
        torso_gray = cv2.cvtColor(torso_resized, cv2.COLOR_BGR2GRAY)

        multi_people_payload = None
        if len(self._detected_people) >= 2:
            multi_people_payload = []
            for p in self._detected_people:
                pfx, pfy, pfw, pfh = p["faceBox"]
                ptx, pty, ptw, pth = p["torsoBox"]
                pfx0 = max(0, int(pfx * 160))
                pfy0 = max(0, int(pfy * 120))
                pfx1 = min(160, max(pfx0 + 1, int((pfx + pfw) * 160)))
                pfy1 = min(120, max(pfy0 + 1, int((pfy + pfh) * 120)))
                pf_patch = small[pfy0:pfy1, pfx0:pfx1]
                pmean_bgr = pf_patch.mean(axis=(0, 1)) if pf_patch.size > 0 else np.array([120.0, 140.0, 180.0])

                psx0 = max(0, int(ptx * vw))
                psy0 = max(0, int(pty * vh))
                psx1 = min(vw, max(psx0 + 8, int((ptx + ptw) * vw)))
                psy1 = min(vh, max(psy0 + 8, int((pty + pth) * vh)))
                ptorso_crop = bgr[psy0:psy1, psx0:psx1]
                ptorso_resized = cv2.resize(ptorso_crop, (self.TORSO_W, self.TORSO_H), interpolation=cv2.INTER_AREA)
                ptorso_gray = cv2.cvtColor(ptorso_resized, cv2.COLOR_BGR2GRAY)

                multi_people_payload.append(
                    {
                        "faceBox": {"x": pfx, "y": pfy, "w": pfw, "h": pfh},
                        "torsoBox": {"x": ptx, "y": pty, "w": ptw, "h": pth},
                        "faceRgb": [float(pmean_bgr[2]), float(pmean_bgr[1]), float(pmean_bgr[0])],
                        "torsoLumaB64": base64.b64encode(ptorso_gray.tobytes()).decode("ascii"),
                    }
                )

        return {
            "faceRgb": face_rgb,
            "torsoLumaB64": base64.b64encode(torso_gray.tobytes()).decode("ascii"),
            "boxDyPatchPx": box_dy_patch_px,
            "motionGated": motion_gated,
            "subjectPresent": subject_present,
            "multiPeople": multi_people_payload,
        }


class VitalsHabitService:
    """Orchestrates background webcam DSP, habit storage, actions, and status snapshots."""

    def __init__(
        self,
        *,
        db_path: Path,
        runner_js: Path = DEFAULT_RUNNER_JS,
        node_bin: str = "node",
        camera_index: int = 0,
        fps: float = 15.0,
        no_camera: bool = False,
        video_file: Optional[Path] = None,
        profile_id: str = "guest",
        start_paused: bool = False,
        status_path: Optional[Path] = DEFAULT_STATUS_PATH,
    ) -> None:
        self.store = HabitStore(db_path)
        self.node = NodeCoreClient(runner_js, node_bin=node_bin)
        self.camera_index = camera_index
        self.fps = max(5.0, min(60.0, float(fps)))
        self.no_camera = no_camera
        self.video_file = Path(video_file) if video_file else None
        self.profile_id = profile_id
        self.paused = start_paused
        self.status_path = Path(status_path) if status_path else None

        self._state_lock = threading.Lock()
        self._stop_event = threading.Event()
        self._thread: Optional[threading.Thread] = None

        self.camera_active = False
        self.source_label = "no_camera" if no_camera else (str(self.video_file) if self.video_file else f"/dev/video{camera_index}")
        self.latest_snapshot: Optional[Dict[str, Any]] = None
        self.latest_multi_person: Optional[Dict[str, Any]] = None
        self.latest_break_coach: Optional[Dict[str, Any]] = None
        self.latest_timestamp_ms: int = int(time.time() * 1000)
        self._last_external_wall_s: float = 0.0
        self._last_status_write_s: float = 0.0

        base_rr, base_hr = self.store.get_baseline(self.profile_id)
        init_resp = self.node.call(
            {
                "type": "init",
                "mode": "dual_rppg",
                "targetDurationSec": 30.0,
                "torsoWidth": FaceTorsoTracker.TORSO_W,
                "torsoHeight": FaceTorsoTracker.TORSO_H,
                "seedBaselineRr": float(base_rr or 0.0),
                "seedBaselineHr": float(base_hr or 0.0),
            }
        )
        self.latest_break_coach = init_resp.get("breakCoach")

    def start(self) -> None:
        if not self.no_camera:
            self._thread = threading.Thread(target=self._capture_loop, name="vitals-capture", daemon=True)
            self._thread.start()

    def stop(self) -> None:
        self._stop_event.set()
        if self._thread is not None and self._thread.is_alive():
            self._thread.join(timeout=3.0)
        self.camera_active = False
        self.node.close()
        self.store.close()

    def _capture_loop(self) -> None:
        import cv2
        import numpy as np

        cv2.setNumThreads(2)
        tracker = FaceTorsoTracker(cv2, np)
        cap = None
        video_frame_idx = 0
        period_s = 1.0 / self.fps
        boot_wall_s = time.monotonic()

        try:
            while not self._stop_event.is_set():
                if self.paused:
                    if cap is not None:
                        cap.release()
                        cap = None
                    with self._state_lock:
                        self.camera_active = False
                    self._stop_event.wait(0.25)
                    continue

                if cap is None:
                    src: Any = str(self.video_file) if self.video_file else self.camera_index
                    cap = cv2.VideoCapture(src)
                    if not cap.isOpened():
                        cap.release()
                        cap = None
                        with self._state_lock:
                            self.camera_active = False
                        self._stop_event.wait(2.0)
                        continue
                    with self._state_lock:
                        self.camera_active = True

                t_frame_start = time.monotonic()
                ok, frame = cap.read()
                if not ok or frame is None:
                    cap.release()
                    cap = None
                    with self._state_lock:
                        self.camera_active = False
                    if self.video_file:
                        # Finished test video cleanly
                        break
                    self._stop_event.wait(1.0)
                    continue

                if self.video_file:
                    file_fps = cap.get(cv2.CAP_PROP_FPS)
                    use_fps = file_fps if (file_fps and file_fps > 1.0) else 30.0
                    dsp_ts_ms = video_frame_idx * (1000.0 / use_fps)
                    video_frame_idx += 1
                    wall_now_s = boot_wall_s + dsp_ts_ms / 1000.0
                    features = tracker.process_frame(frame, dsp_ts_ms, wall_now_s=wall_now_s)
                    wall_ts_ms = dsp_ts_ms
                else:
                    dsp_ts_ms = (time.monotonic() - boot_wall_s) * 1000.0
                    wall_ts_ms = dsp_ts_ms
                    features = tracker.process_frame(frame, dsp_ts_ms)

                resp = self.node.call(
                    {
                        "type": "dual_frame",
                        "timestampMs": dsp_ts_ms,
                        "wallTimestampMs": wall_ts_ms,
                        "subjectPresent": features["subjectPresent"],
                        "faceRgb": features["faceRgb"],
                        "torsoLumaB64": features["torsoLumaB64"],
                        "boxDyPatchPx": features["boxDyPatchPx"],
                        "motionGated": features["motionGated"],
                        "multiPeople": features.get("multiPeople"),
                    }
                )
                snap = resp.get("snapshot")
                mp = resp.get("multiPerson")
                bc = resp.get("breakCoach")
                now_epoch_ms = time.time() * 1000.0
                self.store.record_tick(now_epoch_ms, snap, bc, profile_id=self.profile_id)

                with self._state_lock:
                    if time.monotonic() - self._last_external_wall_s > 8.0:
                        self.latest_snapshot = snap
                        self.latest_multi_person = mp
                        self.latest_break_coach = bc
                        self.latest_timestamp_ms = int(now_epoch_ms)
                    self._maybe_write_status_file_locked()

                if not self.video_file:
                    spent = time.monotonic() - t_frame_start
                    rem = period_s - spent
                    if rem > 0.002:
                        self._stop_event.wait(rem)
        finally:
            if cap is not None:
                cap.release()
            with self._state_lock:
                self.camera_active = False

    def _maybe_write_status_file_locked(self) -> None:
        if self.status_path is None:
            return
        now = time.monotonic()
        if now - self._last_status_write_s < 2.0:
            return
        self._last_status_write_s = now
        try:
            self.status_path.parent.mkdir(parents=True, exist_ok=True)
            tmp = self.status_path.with_suffix(".tmp")
            payload = self._build_status_payload_locked()
            tmp.write_text(json.dumps(payload, separators=(",", ":")))
            tmp.replace(self.status_path)
        except Exception:
            pass

    def _build_status_payload_locked(self) -> Dict[str, Any]:
        return {
            "running": not self._stop_event.is_set(),
            "paused": self.paused,
            "cameraActive": self.camera_active,
            "source": self.source_label,
            "timestampMs": self.latest_timestamp_ms,
            "profileId": self.profile_id,
            "snapshot": self.latest_snapshot,
            "multiPerson": self.latest_multi_person,
            "breakCoach": self.latest_break_coach,
            "habitSummary": self.store.get_summary(self.profile_id),
        }

    def get_status(self) -> Dict[str, Any]:
        with self._state_lock:
            return self._build_status_payload_locked()

    def apply_action(self, body: Dict[str, Any]) -> Dict[str, Any]:
        action = str(body.get("action") or "").strip().lower()
        if action == "start_pacer":
            resp = self.node.call({"type": "break_pacer_start", "durationSec": float(body.get("durationSec") or 60.0)})
            with self._state_lock:
                self.latest_break_coach = resp.get("breakCoach")
        elif action == "stop_pacer":
            resp = self.node.call({"type": "break_pacer_stop"})
            with self._state_lock:
                self.latest_break_coach = resp.get("breakCoach")
        elif action == "snooze":
            resp = self.node.call({"type": "break_snooze", "durationSec": float(body.get("durationSec") or 600.0)})
            with self._state_lock:
                self.latest_break_coach = resp.get("breakCoach")
        elif action == "dismiss":
            resp = self.node.call({"type": "break_dismiss", "cooldownSec": float(body.get("cooldownSec") or 300.0)})
            with self._state_lock:
                self.latest_break_coach = resp.get("breakCoach")
        elif action == "pause":
            with self._state_lock:
                self.paused = True
        elif action == "resume":
            with self._state_lock:
                self.paused = False
        elif action == "reset_baseline":
            self.store.clear_baseline(self.profile_id)
            resp = self.node.call({"type": "break_reset", "seedBaselineRr": 0.0, "seedBaselineHr": 0.0})
            with self._state_lock:
                self.latest_break_coach = resp.get("breakCoach")
        else:
            raise ValueError(f"Unsupported action: {action}")

        with self._state_lock:
            self.latest_timestamp_ms = int(time.time() * 1000)
            self._last_status_write_s = 0.0
            self._maybe_write_status_file_locked()
            return self._build_status_payload_locked()

    def ingest_telemetry(self, body: Dict[str, Any]) -> Dict[str, Any]:
        profile_id = str(body.get("profileId") or self.profile_id or "guest")
        snap = body.get("snapshot")
        mp = body.get("multiPerson")
        bc = body.get("breakCoach")
        now_ms = float(body.get("timestampMs") or (time.time() * 1000.0))
        self.store.record_tick(now_ms, snap, bc, profile_id=profile_id)
        with self._state_lock:
            self.profile_id = profile_id
            if snap is not None:
                self.latest_snapshot = snap
            if "multiPerson" in body:
                self.latest_multi_person = mp
            if bc is not None:
                self.latest_break_coach = bc
            self.latest_timestamp_ms = int(now_ms)
            self._last_external_wall_s = time.monotonic()
            self._last_status_write_s = 0.0
            self._maybe_write_status_file_locked()
            return self._build_status_payload_locked()


class DaemonHttpHandler(http.server.BaseHTTPRequestHandler):
    """Serves API endpoints and static web/ PWA assets for the Linux companion."""

    server_version = "CameraVitalsHabitDaemon/1.0"

    def log_message(self, format: str, *args: Any) -> None:
        return

    @property
    def service(self) -> VitalsHabitService:
        return self.server.vitals_service  # type: ignore[attr-defined]

    @property
    def web_dir(self) -> Path:
        return self.server.web_dir  # type: ignore[attr-defined]

    def _send_json(self, code: int, payload: Dict[str, Any]) -> None:
        raw = json.dumps(payload, separators=(",", ":")).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(raw)

    def _read_json_body(self) -> Dict[str, Any]:
        length = int(self.headers.get("Content-Length") or "0")
        if length <= 0:
            return {}
        raw = self.rfile.read(min(length, 2_000_000))
        return json.loads(raw.decode("utf-8"))

    def do_GET(self) -> None:
        path_only = self.path.split("?", 1)[0]
        if path_only == "/api/status":
            self._send_json(200, self.service.get_status())
            return
        if path_only == "/api/habits/export.csv":
            csv_txt = self.service.store.export_csv(self.service.profile_id).encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "text/csv; charset=utf-8")
            self.send_header("Content-Disposition", 'attachment; filename="camera_vitals_habits.csv"')
            self.send_header("Content-Length", str(len(csv_txt)))
            self.end_headers()
            self.wfile.write(csv_txt)
            return

        rel = path_only.lstrip("/")
        if not rel or rel.endswith("/"):
            rel = rel + "index.html"
        target = (self.web_dir / rel).resolve()
        try:
            target.relative_to(self.web_dir.resolve())
        except ValueError:
            self.send_error(403, "Forbidden")
            return
        if not target.is_file():
            self.send_error(404, "Not found")
            return

        ctype, _ = mimetypes.guess_type(str(target))
        if target.suffix == ".mjs":
            ctype = "application/javascript; charset=utf-8"
        elif target.suffix == ".wasm":
            ctype = "application/wasm"
        elif not ctype:
            ctype = "application/octet-stream"
        data = target.read_bytes()
        self.send_response(200)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_POST(self) -> None:
        path_only = self.path.split("?", 1)[0]
        try:
            body = self._read_json_body()
            if path_only == "/api/action":
                self._send_json(200, self.service.apply_action(body))
                return
            if path_only == "/api/telemetry":
                self._send_json(200, self.service.ingest_telemetry(body))
                return
            self._send_json(404, {"error": f"Unknown endpoint {path_only}"})
        except Exception as err:
            self._send_json(400, {"error": str(err)})


class ReusableThreadingHttpServer(socketserver.ThreadingMixIn, http.server.HTTPServer):
    allow_reuse_address = True
    daemon_threads = True


def create_http_server(host: str, port: int, service: VitalsHabitService, web_dir: Path) -> ReusableThreadingHttpServer:
    srv = ReusableThreadingHttpServer((host, port), DaemonHttpHandler)
    srv.vitals_service = service  # type: ignore[attr-defined]
    srv.web_dir = Path(web_dir)  # type: ignore[attr-defined]
    return srv


def main() -> int:
    parser = argparse.ArgumentParser(description="Camera Vitals Linux Taskbar Habit Daemon")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=8765)
    parser.add_argument("--camera", type=int, default=0)
    parser.add_argument("--fps", type=float, default=15.0)
    parser.add_argument("--no-camera", action="store_true")
    parser.add_argument("--video-file", type=Path, default=None)
    parser.add_argument("--db-path", type=Path, default=DEFAULT_HABIT_DB_PATH)
    parser.add_argument("--web-dir", type=Path, default=DEFAULT_WEB_DIR)
    parser.add_argument("--node-bin", default=shutil.which("node") or "node")
    parser.add_argument("--profile", default="guest")
    parser.add_argument("--start-paused", action="store_true")
    args = parser.parse_args()

    service = VitalsHabitService(
        db_path=args.db_path,
        node_bin=args.node_bin,
        camera_index=args.camera,
        fps=args.fps,
        no_camera=args.no_camera,
        video_file=args.video_file,
        profile_id=args.profile,
        start_paused=args.start_paused,
    )
    server = create_http_server(args.host, args.port, service, args.web_dir)

    stop_requested = threading.Event()

    def _handle_sig(_signum: int, _frame: Any) -> None:
        stop_requested.set()
        threading.Thread(target=server.shutdown, daemon=True).start()

    signal.signal(signal.SIGINT, _handle_sig)
    signal.signal(signal.SIGTERM, _handle_sig)

    service.start()
    print(
        f"Camera Vitals Linux Habit Daemon listening on http://{args.host}:{args.port} "
        f"(source={service.source_label}, paused={service.paused})",
        flush=True,
    )
    try:
        server.serve_forever()
    finally:
        service.stop()
        server.server_close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
