# `linux/` — GNOME 48 Top-Bar Respiration Habit Tracker & Daemon

Native Linux taskbar / top-bar habit tracking companion powered by the exact shared `:vitals-core` engine (`BreakAdvisorEngine` + `EulerianRespRateEngine` + `RppgHeartRateEngine`) running locally in Node 20+, an OpenCV background capture daemon (`15 FPS` low-CPU mode, `OMP_NUM_THREADS=3`), local SQLite habit persistence, and a GNOME Shell 48 ESM top-bar extension.

## Architecture

| File | Role |
|---|---|
| [vitals_core_node_runner.mjs](vitals_core_node_runner.mjs) | Persistent Node 20+ stdin/stdout JSON runner importing `../web/vendor/vitals-core/js/vitals-core-js.mjs` directly (same `BreakAdvisorEngine` & DSP code as Android and PWA) |
| [habit_store.py](habit_store.py) | Thread-safe SQLite store (`~/.local/share/camera-vitals/habits.db`) tracking daily calm minutes, strain minutes, away minutes, apnea/drift episodes, completed `60 s` pacer resets, natural `>= 60 s` breaks, breath counts, resting baselines, multi-day streaks (`>= 5m` calm or `>= 1` reset/natural break), and CSV export |
| [vitals_habit_daemon.py](vitals_habit_daemon.py) | Background `/dev/video0` OpenCV tracker (`Haar` + connected-component YCbCr fallback -> Bae et al. 2022 `80x96` upper torso, up to 4 non-overlapping subjects simultaneously) + HTTP/PWA server on `127.0.0.1:8765` (`/api/status` incl. `multiPerson`, `/api/action`, `/api/telemetry`, `/api/habits/export.csv`, static `web/`) |
| [gnome-extension/camera-vitals-habit@1kaiser/](gnome-extension/camera-vitals-habit@1kaiser/extension.js) | GNOME Shell 48 (`46`–`48`) ESM top-bar live pill (`● 14.2 br/m • 42m`, `▲ 18.8 br/m • Break`, `◎ Inhale 42s (91%)`, `○ Away 34s`) + popup habit stats, live `Group (N)` multi-person row when `>= 2` subjects are tracked, pacer/snooze/dismiss, webcam pause/resume (releases `/dev/video0`), and `Open Web Dashboard` |
| [install_linux_habit_tracker.sh](install_linux_habit_tracker.sh) | Installs `~/.config/systemd/user/camera-vitals-habit.service`, `~/.local/share/applications/camera-vitals-habit.desktop`, and symlinks the GNOME extension cleanly with no hardcoded user paths |
| [uninstall_linux_habit_tracker.sh](uninstall_linux_habit_tracker.sh) | Cleanly stops/removes the systemd user unit, desktop entry, and extension symlink while preserving `habits.db` |
| [test_linux_habit_tracker.py](test_linux_habit_tracker.py) | Automated unit + `.y4m` video integration suite testing `HabitStore`, `vitals_core_node_runner.mjs`, `vitals_habit_daemon.py` HTTP endpoints, and GNOME 48 extension metadata/syntax |

## Quick Install & Usage

```bash
# Install systemd user service, GNOME 48 top-bar extension & desktop launcher
./linux/install_linux_habit_tracker.sh --enable

# Run all Linux daemon + SQLite + Node :vitals-core integration tests
python3 linux/test_linux_habit_tracker.py
```

- **GNOME Wayland note**: On Wayland sessions, GNOME Shell discovers newly symlinked user extensions on your next session login/unlock; run `gnome-extensions enable camera-vitals-habit@1kaiser` afterward if it was not already registered in the active compositor.
- **V4L2 webcam handoff**: Clicking **`Open Web Dashboard`** opens `http://127.0.0.1:8765/index.html`, which automatically pauses the daemon's `/dev/video0` handle while the browser dashboard streams and resumes it cleanly on tab close (`pagehide`), forwarding live snapshots into `/api/telemetry` so the top bar and `habits.db` remain continuous.
