#!/usr/bin/env python3
"""Automated unit + integration test suite for the Linux Taskbar Respiration Habit Tracker."""

from __future__ import annotations

import base64
import json
import math
import os
import subprocess
import sys
import tempfile
import threading
import time
import urllib.request
from pathlib import Path

import numpy as np

os.environ.setdefault("OMP_NUM_THREADS", "3")
os.environ.setdefault("OPENBLAS_NUM_THREADS", "3")
os.environ.setdefault("MKL_NUM_THREADS", "3")

THIS_DIR = Path(__file__).resolve().parent
REPO_ROOT = THIS_DIR.parent
sys.path.insert(0, str(THIS_DIR))

from habit_store import HabitStore  # noqa: E402
from vitals_habit_daemon import (  # noqa: E402
    DEFAULT_WEB_DIR,
    NodeCoreClient,
    VitalsHabitService,
    create_http_server,
)


NO_PROXY_OPENER = urllib.request.build_opener(urllib.request.ProxyHandler({}))


def write_synthetic_y4m(out_path: Path, width: int = 640, height: int = 480, fps: int = 30, duration_s: int = 16) -> None:
    n_frames = fps * duration_s
    yy, xx = np.mgrid[0:height, 0:width].astype(np.float32)
    face_mask = (xx >= 240) & (xx <= 400) & (yy >= 55) & (yy <= 175)
    torso_mask = (xx >= 110) & (xx <= 530) & (yy >= 205) & (yy <= 455)

    base_y = np.full((height, width), 36.0, dtype=np.float32)
    base_u = np.full((height, width), 128.0, dtype=np.float32)
    base_v = np.full((height, width), 128.0, dtype=np.float32)
    base_y[face_mask] = 160.0
    base_u[face_mask] = 109.0
    base_v[face_mask] = 149.0

    tx = xx[torso_mask]
    ty = yy[torso_mask]
    hr_hz = 72.0 / 60.0
    rr_hz = 16.0 / 60.0

    with open(out_path, "wb") as f:
        f.write(f"YUV4MPEG2 W{width} H{height} F{fps}:1 Ip A1:1 C420jpeg\n".encode("ascii"))
        for i in range(n_frames):
            t = i / float(fps)
            y_plane = base_y.copy()
            u_plane = base_u.copy()
            v_plane = base_v.copy()

            pulse = math.sin(2.0 * math.pi * hr_hz * t)
            y_plane[face_mask] += 1.85 * pulse
            u_plane[face_mask] -= 0.68 * pulse
            v_plane[face_mask] -= 0.74 * pulse

            dy = 1.8 * math.sin(2.0 * math.pi * rr_hz * t)
            ys = ty - dy
            shirt = (
                130.0
                + 42.0 * np.sin(2.0 * math.pi * ys / 22.0)
                + 28.0 * np.cos(2.0 * math.pi * ys / 37.0)
                + 22.0 * np.cos(2.0 * math.pi * tx / 28.0) * np.sin(2.0 * math.pi * ys / 19.0)
            )
            y_plane[torso_mask] = np.clip(shirt, 16.0, 235.0)
            u_plane[torso_mask] = 142.0
            v_plane[torso_mask] = 114.0

            y_u8 = np.clip(np.rint(y_plane), 0, 255).astype(np.uint8)
            u_sub = np.clip(np.rint(u_plane.reshape(height // 2, 2, width // 2, 2).mean(axis=(1, 3))), 0, 255).astype(np.uint8)
            v_sub = np.clip(np.rint(v_plane.reshape(height // 2, 2, width // 2, 2).mean(axis=(1, 3))), 0, 255).astype(np.uint8)
            f.write(b"FRAME\n")
            f.write(y_u8.tobytes())
            f.write(u_sub.tobytes())
            f.write(v_sub.tobytes())


def write_two_person_y4m(out_path: Path, width: int = 640, height: int = 480, fps: int = 30, duration_s: int = 16) -> None:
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

            p_l = math.sin(2.0 * math.pi * (72.0 / 60.0) * t)
            y_plane[l_face] += 1.85 * p_l
            u_plane[l_face] -= 0.68 * p_l
            v_plane[l_face] -= 0.74 * p_l

            p_r = math.sin(2.0 * math.pi * (60.0 / 60.0) * t)
            y_plane[r_face] += 1.85 * p_r
            u_plane[r_face] -= 0.68 * p_r
            v_plane[r_face] -= 0.74 * p_r

            dy_l = 1.8 * math.sin(2.0 * math.pi * (16.0 / 60.0) * t)
            ys_l = l_ty - dy_l
            y_plane[l_torso] = np.clip(130.0 + 42.0 * np.sin(2.0 * np.pi * ys_l / 22.0) + 28.0 * np.cos(2.0 * np.pi * l_tx / 28.0), 16.0, 235.0)
            u_plane[l_torso] = 142.0
            v_plane[l_torso] = 114.0

            dy_r = 1.8 * math.sin(2.0 * math.pi * (12.0 / 60.0) * t)
            ys_r = r_ty - dy_r
            y_plane[r_torso] = np.clip(130.0 + 42.0 * np.sin(2.0 * np.pi * ys_r / 22.0) + 28.0 * np.cos(2.0 * np.pi * r_tx / 28.0), 16.0, 235.0)
            u_plane[r_torso] = 142.0
            v_plane[r_torso] = 114.0

            y_u8 = np.clip(np.rint(y_plane), 0, 255).astype(np.uint8)
            u_sub = np.clip(np.rint(u_plane.reshape(height // 2, 2, width // 2, 2).mean(axis=(1, 3))), 0, 255).astype(np.uint8)
            v_sub = np.clip(np.rint(v_plane.reshape(height // 2, 2, width // 2, 2).mean(axis=(1, 3))), 0, 255).astype(np.uint8)
            f.write(b"FRAME\n")
            f.write(y_u8.tobytes())
            f.write(u_sub.tobytes())
            f.write(v_sub.tobytes())


def test_habit_store(tmp_dir: Path) -> None:
    store = HabitStore(tmp_dir / "habits.db")
    try:
        # Day -1: 6 calm minutes (qualifies for streak)
        day_yest = "2026-12-12"
        day_today = "2026-12-13"
        for i in range(73):
            t_ms = 1_000_000.0 + i * 5000.0
            store.record_tick(
                t_ms,
                {"respRate": {"breathsPerMin": 14.0, "confidenceSqi": 0.85, "breathCount": i}},
                {"status": "MONITORING", "reason": "NONE", "subjectPresent": True, "awaySec": 0.0, "notificationSeq": 0, "baselineReady": True, "baselineRrBrMin": 14.0, "baselineHrBpm": 68.0},
                profile_id="guest",
                date_iso=day_yest,
            )

        # Day 0: calibration, apnea + drift alerts, completed pacer reset, and >=60s natural break
        t_ms = 2_000_000.0
        store.record_tick(
            t_ms,
            {"respRate": {"breathsPerMin": 14.2, "confidenceSqi": 0.88, "breathCount": 100}, "heartRate": {"bpm": 68.0, "confidenceSqi": 0.86}},
            {"status": "MONITORING", "reason": "NONE", "subjectPresent": True, "awaySec": 0.0, "notificationSeq": 0, "baselineReady": True, "baselineRrBrMin": 14.0, "baselineHrBpm": 68.0},
            profile_id="guest",
            date_iso=day_today,
        )
        t_ms += 4000.0
        store.record_tick(
            t_ms,
            {"respRate": {"breathsPerMin": 14.2, "confidenceSqi": 0.80, "breathCount": 100}},
            {"status": "SUGGESTED", "reason": "SCREEN_APNEA", "detail": "Pause 11s", "subjectPresent": True, "awaySec": 0.0, "notificationSeq": 1, "baselineReady": True, "baselineRrBrMin": 14.0, "baselineHrBpm": 68.0},
            profile_id="guest",
            date_iso=day_today,
        )
        t_ms += 4000.0
        store.record_tick(
            t_ms,
            {"respRate": {"breathsPerMin": 6.5, "confidenceSqi": 0.85, "breathCount": 101}},
            {"status": "PACING", "reason": "SCREEN_APNEA", "subjectPresent": True, "awaySec": 0.0, "notificationSeq": 1, "baselineReady": True, "baselineRrBrMin": 14.0, "baselineHrBpm": 68.0, "pacer": {"active": True, "syncRatio": 0.92}},
            profile_id="guest",
            date_iso=day_today,
        )
        t_ms += 4000.0
        store.record_tick(
            t_ms,
            {"respRate": {"breathsPerMin": 13.8, "confidenceSqi": 0.88, "breathCount": 106}},
            {"status": "COOLDOWN", "reason": "NONE", "subjectPresent": True, "awaySec": 0.0, "notificationSeq": 1, "cooldownRemainingSec": 300.0, "baselineReady": True, "baselineRrBrMin": 14.0, "baselineHrBpm": 68.0, "pacer": {"active": False, "syncRatio": 0.92}},
            profile_id="guest",
            date_iso=day_today,
        )
        t_ms += 4000.0
        store.record_tick(
            t_ms,
            None,
            {"status": "AWAY", "reason": "NONE", "subjectPresent": False, "awaySec": 62.0, "notificationSeq": 1, "baselineReady": True, "baselineRrBrMin": 14.0, "baselineHrBpm": 68.0},
            profile_id="guest",
            date_iso=day_today,
        )

        summary = store.get_summary("guest", today_iso=day_today)
        assert summary["streakDays"] == 2, f"Expected streak 2, got {summary}"
        assert summary["apneaEpisodes"] == 1, f"Expected 1 apnea episode, got {summary}"
        assert summary["resetsCompleted"] == 1, f"Expected 1 completed reset, got {summary}"
        assert summary["naturalBreaks"] == 1, f"Expected 1 natural break, got {summary}"
        assert abs((summary["baselineRrBrMin"] or 0.0) - 14.0) < 0.05
        assert store.get_baseline("guest")[0] == summary["baselineRrBrMin"]
        csv_txt = store.export_csv("guest")
        assert "date_iso,profile_id,calm_min" in csv_txt and day_today in csv_txt
        print("1. HabitStore SQLite unit test PASSED (streak=2, apnea=1, reset=1, naturalBreak=1)")
    finally:
        store.close()


def test_node_core_runner() -> None:
    client = NodeCoreClient(THIS_DIR / "vitals_core_node_runner.mjs")
    try:
        client.call({"type": "init", "mode": "dual_rppg", "targetDurationSec": 18.0, "torsoWidth": 24, "torsoHeight": 24, "seedBaselineRr": 14.0, "seedBaselineHr": 68.0})
        y_idx = np.arange(24, dtype=np.float32)[:, None]
        for i in range(540):
            t_ms = i * (1000.0 / 30.0)
            t_s = t_ms / 1000.0
            pulse = math.sin(2.0 * math.pi * (72.0 / 60.0) * t_s)
            dy = 1.4 * math.sin(2.0 * math.pi * (16.0 / 60.0) * t_s)
            patch = np.clip((0.5 + 0.28 * np.sin(2.0 * math.pi * (y_idx - dy) / 8.0)) * 255.0, 0, 255).astype(np.uint8)
            patch2d = np.repeat(patch, 24, axis=1)
            resp = client.call(
                {
                    "type": "dual_frame",
                    "timestampMs": t_ms,
                    "wallTimestampMs": t_ms,
                    "subjectPresent": True,
                    "faceRgb": [175.0 + 0.25 * pulse, 132.0 + 0.85 * pulse, 112.0 + 0.18 * pulse],
                    "torsoLumaB64": base64.b64encode(patch2d.tobytes()).decode("ascii"),
                    "boxDyPatchPx": 0.0,
                    "motionGated": False,
                    "forceRecompute": i == 539,
                }
            )
        snap = resp["snapshot"]
        assert abs(snap["heartRate"]["bpm"] - 72.0) <= 1.5, f"Node rPPG HR mismatch: {snap['heartRate']}"
        assert abs(snap["respRate"]["breathsPerMin"] - 16.0) <= 0.8, f"Node RR mismatch: {snap['respRate']}"

        # Also test BreakAdvisor triggers & away reset over Node runner
        client.call({"type": "break_reset", "seedBaselineRr": 14.0, "seedBaselineHr": 68.0})
        t_ms = 1000.0
        breaths = 1
        client.call({"type": "break_tick", "timestampMs": t_ms, "subjectPresent": True, "rrBrMin": 14.0, "rrSqi": 0.85, "breathCount": breaths, "breathPhase": "INHALE", "lastBreathIntervalSec": 4.2, "motionGated": False, "hrBpm": 68.0, "hrSqi": 0.8})
        for k in range(1, 96):
            t_ms += 1000.0
            if k % 3 == 0:
                breaths += 1
            bc = client.call({"type": "break_tick", "timestampMs": t_ms, "subjectPresent": True, "rrBrMin": 18.8, "rrSqi": 0.85, "breathCount": breaths, "breathPhase": "EXHALE", "lastBreathIntervalSec": 3.2, "motionGated": False, "hrBpm": 78.0, "hrSqi": 0.8})["breakCoach"]
        assert bc["status"] == "SUGGESTED" and bc["reason"] == "ELEVATED_RR_DRIFT", f"Expected drift trigger, got {bc}"
        for k in range(1, 66):
            t_ms += 1000.0
            bc = client.call({"type": "break_tick", "timestampMs": t_ms, "subjectPresent": False, "rrBrMin": 0.0, "rrSqi": 0.0, "breathCount": breaths, "breathPhase": "IDLE", "lastBreathIntervalSec": 0.0, "motionGated": False, "hrBpm": 0.0, "hrSqi": 0.0})["breakCoach"]
        assert bc["status"] == "AWAY" and bc["reason"] == "NONE" and bc["strainScore"] == 0.0
        print(f"2. Node :vitals-core runner test PASSED (HR={snap['heartRate']['bpm']:.2f}, RR={snap['respRate']['breathsPerMin']:.2f}, away reset OK)")
    finally:
        client.close()


def test_daemon_video_and_http(tmp_dir: Path) -> None:
    y4m_path = tmp_dir / "synthetic_linux_test.y4m"
    write_synthetic_y4m(y4m_path, duration_s=16)
    db_path = tmp_dir / "daemon_test.db"
    status_file = tmp_dir / "live_status.json"

    service = VitalsHabitService(
        db_path=db_path,
        video_file=y4m_path,
        profile_id="guest",
        status_path=status_file,
    )
    server = create_http_server("127.0.0.1", 0, service, DEFAULT_WEB_DIR)
    port = server.server_address[1]
    srv_thread = threading.Thread(target=server.serve_forever, daemon=True)
    srv_thread.start()
    service.start()

    try:
        # Poll until the synthetic video yields HR ~72 and RR ~16 through OpenCV -> Node -> HabitStore
        status = None
        for _ in range(80):
            with NO_PROXY_OPENER.open(f"http://127.0.0.1:{port}/api/status", timeout=2.0) as r:
                status = json.loads(r.read().decode("utf-8"))
            snap = status.get("snapshot") or {}
            hr = (snap.get("heartRate") or {}).get("bpm", 0.0)
            rr = (snap.get("respRate") or {}).get("breathsPerMin", 0.0)
            if snap.get("elapsedSec", 0.0) >= 14.0 and hr > 0 and rr > 0:
                break
            time.sleep(0.25)

        assert status is not None and status.get("snapshot"), f"No snapshot from daemon: {status}"
        hr_val = status["snapshot"]["heartRate"]["bpm"]
        rr_val = status["snapshot"]["respRate"]["breathsPerMin"]
        assert abs(hr_val - 72.0) <= 2.5, f"Daemon video HR mismatch: {hr_val}"
        assert abs(rr_val - 16.0) <= 1.2, f"Daemon video RR mismatch: {rr_val}"

        # Test POST /api/action -> start_pacer, pause, resume
        for payload, check in [
            ({"action": "start_pacer", "durationSec": 60}, lambda d: d["breakCoach"]["status"] == "PACING"),
            ({"action": "stop_pacer"}, lambda d: not d["breakCoach"]["pacer"]["active"]),
            ({"action": "pause"}, lambda d: d["paused"] is True),
            ({"action": "resume"}, lambda d: d["paused"] is False),
        ]:
            req = urllib.request.Request(
                f"http://127.0.0.1:{port}/api/action",
                data=json.dumps(payload).encode("utf-8"),
                headers={"Content-Type": "application/json"},
                method="POST",
            )
            with NO_PROXY_OPENER.open(req, timeout=2.0) as r:
                res = json.loads(r.read().decode("utf-8"))
            assert check(res), f"Action {payload} check failed: {res}"

        # Test POST /api/telemetry (PWA -> Daemon sync)
        tel_req = urllib.request.Request(
            f"http://127.0.0.1:{port}/api/telemetry",
            data=json.dumps(
                {
                    "profileId": "guest",
                    "snapshot": {"elapsedSec": 25.0, "heartRate": {"bpm": 70.0, "confidenceSqi": 0.9}, "respRate": {"breathsPerMin": 15.0, "confidenceSqi": 0.85, "breathCount": 6}},
                    "breakCoach": {"status": "MONITORING", "reason": "NONE", "subjectPresent": True, "awaySec": 0.0, "notificationSeq": 0, "baselineReady": True, "baselineRrBrMin": 15.0, "baselineHrBpm": 70.0},
                }
            ).encode("utf-8"),
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with NO_PROXY_OPENER.open(tel_req, timeout=2.0) as r:
            tel_res = json.loads(r.read().decode("utf-8"))
        assert tel_res["habitSummary"]["baselineRrBrMin"] == 15.0

        # Test GET /api/habits/export.csv & GET /index.html
        with NO_PROXY_OPENER.open(f"http://127.0.0.1:{port}/api/habits/export.csv", timeout=2.0) as r:
            csv_txt = r.read().decode("utf-8")
        assert "date_iso,profile_id,calm_min" in csv_txt

        with NO_PROXY_OPENER.open(f"http://127.0.0.1:{port}/index.html", timeout=2.0) as r:
            html_txt = r.read().decode("utf-8")
        assert "Camera Vitals + Thermal" in html_txt

        print(f"3. Daemon OpenCV->Node->SQLite->HTTP test PASSED (HR={hr_val:.2f}, RR={rr_val:.2f}, API + CSV + PWA OK)")
    finally:
        service.stop()
        server.shutdown()
        server.server_close()


def test_two_person_daemon_video(tmp_dir: Path) -> None:
    y4m_path = tmp_dir / "synthetic_linux_two_people.y4m"
    write_two_person_y4m(y4m_path, duration_s=16)
    db_path = tmp_dir / "daemon_2p_test.db"
    status_file = tmp_dir / "live_status_2p.json"

    service = VitalsHabitService(
        db_path=db_path,
        video_file=y4m_path,
        profile_id="guest",
        status_path=status_file,
    )
    server = create_http_server("127.0.0.1", 0, service, DEFAULT_WEB_DIR)
    port = server.server_address[1]
    srv_thread = threading.Thread(target=server.serve_forever, daemon=True)
    srv_thread.start()
    service.start()

    try:
        status = None
        for _ in range(90):
            with NO_PROXY_OPENER.open(f"http://127.0.0.1:{port}/api/status", timeout=2.0) as r:
                status = json.loads(r.read().decode("utf-8"))
            mp = status.get("multiPerson") or {}
            people = mp.get("people") or []
            if len(people) == 2 and all(
                p.get("elapsedSec", 0.0) >= 13.5
                and (p.get("heartRate") or {}).get("bpm", 0.0) > 0
                and (p.get("respRate") or {}).get("breathsPerMin", 0.0) > 0
                for p in people
            ):
                break
            time.sleep(0.25)

        assert status is not None and status.get("multiPerson"), f"Missing multiPerson in /api/status: {status}"
        people = status["multiPerson"]["people"]
        assert len(people) == 2, f"Expected 2 people in Linux daemon, got {status['multiPerson']}"
        l_hr = people[0]["heartRate"]["bpm"]
        l_rr = people[0]["respRate"]["breathsPerMin"]
        r_hr = people[1]["heartRate"]["bpm"]
        r_rr = people[1]["respRate"]["breathsPerMin"]
        assert abs(l_hr - 72.0) <= 3.0, f"Daemon 2P left HR mismatch: {l_hr}"
        assert abs(l_rr - 16.0) <= 1.5, f"Daemon 2P left RR mismatch: {l_rr}"
        assert abs(r_hr - 60.0) <= 3.0, f"Daemon 2P right HR mismatch: {r_hr}"
        assert abs(r_rr - 12.0) <= 1.5, f"Daemon 2P right RR mismatch: {r_rr}"
        print(
            f"4. Linux 2-Person Daemon test PASSED (Left HR={l_hr:.1f} RR={l_rr:.1f}, "
            f"Right HR={r_hr:.1f} RR={r_rr:.1f})"
        )
    finally:
        service.stop()
        server.shutdown()
        server.server_close()


def test_gnome_extension_files() -> None:
    ext_dir = THIS_DIR / "gnome-extension" / "camera-vitals-habit@1kaiser"
    meta = json.loads((ext_dir / "metadata.json").read_text())
    assert "48" in meta["shell-version"] and meta["uuid"] == "camera-vitals-habit@1kaiser"
    ext_js = (ext_dir / "extension.js").read_text()
    assert "Main.notify" not in ext_js, "Desktop notifications must remain disabled per user preference"
    assert "Soup.Session" in ext_js and "127.0.0.1:8765" in ext_js
    res = subprocess.run(["node", "--check", str(ext_dir / "extension.js")], capture_output=True, text=True)
    assert res.returncode == 0, f"extension.js syntax error: {res.stderr}"
    res2 = subprocess.run(["node", "--check", str(THIS_DIR / "vitals_core_node_runner.mjs")], capture_output=True, text=True)
    assert res2.returncode == 0, f"runner syntax error: {res2.stderr}"
    print("4. GNOME 48 extension metadata & syntax check PASSED (no Main.notify popups)")


def main() -> int:
    with tempfile.TemporaryDirectory(prefix="cv_linux_test_") as td:
        tmp_dir = Path(td)
        test_habit_store(tmp_dir)
        test_node_core_runner()
        test_daemon_video_and_http(tmp_dir)
        test_two_person_daemon_video(tmp_dir)
        test_gnome_extension_files()
    print("PASS! All Linux Taskbar Habit Tracker unit & integration tests succeeded.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
