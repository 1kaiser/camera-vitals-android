"""SQLite persistence layer for Linux desktop respiration habit tracking."""

from __future__ import annotations

import csv
import datetime as _dt
import io
import sqlite3
import threading
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple


DEFAULT_HABIT_DB_PATH = Path.home() / ".local" / "share" / "camera-vitals" / "habits.db"


class HabitStore:
    """Thread-safe local SQLite store tracking daily breathing habits, events, and resting baselines."""

    def __init__(self, db_path: Optional[Path | str] = None) -> None:
        self.db_path = Path(db_path) if db_path is not None else DEFAULT_HABIT_DB_PATH
        self.db_path.parent.mkdir(parents=True, exist_ok=True)
        self._lock = threading.Lock()
        self._conn = sqlite3.connect(str(self.db_path), check_same_thread=False)
        self._conn.row_factory = sqlite3.Row
        self._init_schema()

        self._last_ts_ms: Dict[str, float] = {}
        self._last_seq: Dict[str, int] = {}
        self._last_status: Dict[str, str] = {}
        self._last_breaths: Dict[str, int] = {}
        self._away_recorded: Dict[str, bool] = {}

    def _init_schema(self) -> None:
        with self._lock:
            cur = self._conn.cursor()
            cur.execute(
                """
                CREATE TABLE IF NOT EXISTS daily_habits (
                    date_iso TEXT NOT NULL,
                    profile_id TEXT NOT NULL,
                    calm_sec REAL NOT NULL DEFAULT 0.0,
                    strain_sec REAL NOT NULL DEFAULT 0.0,
                    away_sec REAL NOT NULL DEFAULT 0.0,
                    apnea_episodes INTEGER NOT NULL DEFAULT 0,
                    drift_episodes INTEGER NOT NULL DEFAULT 0,
                    resets_completed INTEGER NOT NULL DEFAULT 0,
                    natural_breaks INTEGER NOT NULL DEFAULT 0,
                    breaths_logged INTEGER NOT NULL DEFAULT 0,
                    rr_sum REAL NOT NULL DEFAULT 0.0,
                    rr_samples INTEGER NOT NULL DEFAULT 0,
                    hr_sum REAL NOT NULL DEFAULT 0.0,
                    hr_samples INTEGER NOT NULL DEFAULT 0,
                    baseline_rr REAL,
                    baseline_hr REAL,
                    updated_at_ms INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY (date_iso, profile_id)
                )
                """
            )
            cur.execute(
                """
                CREATE TABLE IF NOT EXISTS habit_events (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    timestamp_ms INTEGER NOT NULL,
                    date_iso TEXT NOT NULL,
                    profile_id TEXT NOT NULL,
                    event_type TEXT NOT NULL,
                    detail TEXT NOT NULL DEFAULT '',
                    rr_br_min REAL,
                    hr_bpm REAL
                )
                """
            )
            cur.execute(
                "CREATE INDEX IF NOT EXISTS idx_habit_events_profile_ts ON habit_events(profile_id, timestamp_ms DESC)"
            )
            cur.execute(
                """
                CREATE TABLE IF NOT EXISTS profile_baselines (
                    profile_id TEXT PRIMARY KEY,
                    baseline_rr REAL,
                    baseline_hr REAL,
                    updated_at_ms INTEGER NOT NULL DEFAULT 0
                )
                """
            )
            self._conn.commit()

    def close(self) -> None:
        with self._lock:
            self._conn.close()

    def get_baseline(self, profile_id: str = "guest") -> Tuple[Optional[float], Optional[float]]:
        with self._lock:
            row = self._conn.execute(
                "SELECT baseline_rr, baseline_hr FROM profile_baselines WHERE profile_id = ?",
                (profile_id,),
            ).fetchone()
            if not row:
                return None, None
            return row["baseline_rr"], row["baseline_hr"]

    def clear_baseline(self, profile_id: str = "guest") -> None:
        with self._lock:
            self._conn.execute("DELETE FROM profile_baselines WHERE profile_id = ?", (profile_id,))
            self._conn.commit()

    def record_tick(
        self,
        now_ms: float,
        snapshot: Optional[Dict[str, Any]],
        break_coach: Optional[Dict[str, Any]],
        profile_id: str = "guest",
        date_iso: Optional[str] = None,
    ) -> None:
        if not break_coach:
            return

        now_int = int(now_ms)
        if date_iso is None:
            date_iso = _dt.datetime.fromtimestamp(now_int / 1000.0).date().isoformat()

        prev_ts = self._last_ts_ms.get(profile_id)
        dt_sec = 0.0 if prev_ts is None else max(0.0, min(5.0, (now_ms - prev_ts) / 1000.0))
        self._last_ts_ms[profile_id] = now_ms

        status = str(break_coach.get("status") or "CALIBRATING")
        reason = str(break_coach.get("reason") or "NONE")
        subject_present = bool(break_coach.get("subjectPresent", True))
        away_val = float(break_coach.get("awaySec") or 0.0)
        seq = int(break_coach.get("notificationSeq") or 0)
        cooldown_rem = float(break_coach.get("cooldownRemainingSec") or 0.0)
        baseline_ready = bool(break_coach.get("baselineReady", False))
        base_rr = float(break_coach.get("baselineRrBrMin") or 0.0)
        base_hr = float(break_coach.get("baselineHrBpm") or 0.0)

        calm_add = 0.0
        strain_add = 0.0
        away_add = 0.0
        if status == "AWAY" or not subject_present:
            away_add = dt_sec
        elif status == "SUGGESTED":
            strain_add = dt_sec
        elif status in ("MONITORING", "COOLDOWN", "CALIBRATING", "PACING", "SNOOZED"):
            calm_add = dt_sec

        apnea_add = 0
        drift_add = 0
        resets_add = 0
        breaks_add = 0
        events: List[Tuple[str, str]] = []

        prev_seq = self._last_seq.get(profile_id, seq)
        if seq > prev_seq:
            if reason == "SCREEN_APNEA":
                apnea_add = 1
                events.append(("SCREEN_APNEA", str(break_coach.get("detail") or "")))
            elif reason == "ELEVATED_RR_DRIFT":
                drift_add = 1
                events.append(("ELEVATED_RR_DRIFT", str(break_coach.get("detail") or "")))
            elif reason == "COMBINED_STRAIN":
                apnea_add = 1
                drift_add = 1
                events.append(("COMBINED_STRAIN", str(break_coach.get("detail") or "")))
        self._last_seq[profile_id] = seq

        prev_status = self._last_status.get(profile_id)
        if prev_status == "PACING" and status == "COOLDOWN" and cooldown_rem >= 120.0:
            resets_add = 1
            sync_pct = int(round(float((break_coach.get("pacer") or {}).get("syncRatio") or 0.0) * 100.0))
            events.append(("RESET_COMPLETE", f"Completed 60s guided breathing reset (sync {sync_pct}%)"))
        self._last_status[profile_id] = status

        if away_val >= 60.0 and not self._away_recorded.get(profile_id, False):
            self._away_recorded[profile_id] = True
            breaks_add = 1
            events.append(("NATURAL_BREAK", "Away from desk >= 60s; physiological strain reset"))
        elif away_val < 5.0:
            self._away_recorded[profile_id] = False

        rr_val = None
        rr_sqi = 0.0
        breath_count = None
        hr_val = None
        hr_sqi = 0.0
        if snapshot:
            thm = snapshot.get("thermalRespRate")
            rr = snapshot.get("respRate")
            rr_src = thm if (thm and (float(thm.get("confidenceSqi") or 0.0) >= 0.35 or not rr)) else rr
            if rr_src:
                v = float(rr_src.get("breathsPerMin") or 0.0)
                sqi = float(rr_src.get("confidenceSqi") or 0.0)
                if v > 0.0 and sqi >= 0.35:
                    rr_val = v
                    rr_sqi = sqi
                bc_raw = rr_src.get("breathCount")
                if bc_raw is not None:
                    breath_count = int(bc_raw)
            hr = snapshot.get("heartRate")
            if hr:
                hv = float(hr.get("bpm") or 0.0)
                hsqi = float(hr.get("confidenceSqi") or 0.0)
                if hv > 0.0 and hsqi >= 0.35:
                    hr_val = hv
                    hr_sqi = hsqi

        breaths_add = 0
        if breath_count is not None:
            prev_b = self._last_breaths.get(profile_id)
            if prev_b is not None and breath_count > prev_b:
                breaths_add = breath_count - prev_b
            self._last_breaths[profile_id] = breath_count

        with self._lock:
            self._conn.execute(
                """
                INSERT INTO daily_habits (
                    date_iso, profile_id, calm_sec, strain_sec, away_sec,
                    apnea_episodes, drift_episodes, resets_completed, natural_breaks, breaths_logged,
                    rr_sum, rr_samples, hr_sum, hr_samples, baseline_rr, baseline_hr, updated_at_ms
                ) VALUES (?, ?, 0.0, 0.0, 0.0, 0, 0, 0, 0, 0, 0.0, 0, 0.0, 0, NULL, NULL, ?)
                ON CONFLICT(date_iso, profile_id) DO NOTHING
                """,
                (date_iso, profile_id, now_int),
            )
            self._conn.execute(
                """
                UPDATE daily_habits SET
                    calm_sec = calm_sec + ?,
                    strain_sec = strain_sec + ?,
                    away_sec = away_sec + ?,
                    apnea_episodes = apnea_episodes + ?,
                    drift_episodes = drift_episodes + ?,
                    resets_completed = resets_completed + ?,
                    natural_breaks = natural_breaks + ?,
                    breaths_logged = breaths_logged + ?,
                    rr_sum = rr_sum + ?,
                    rr_samples = rr_samples + ?,
                    hr_sum = hr_sum + ?,
                    hr_samples = hr_samples + ?,
                    baseline_rr = COALESCE(?, baseline_rr),
                    baseline_hr = COALESCE(?, baseline_hr),
                    updated_at_ms = ?
                WHERE date_iso = ? AND profile_id = ?
                """,
                (
                    calm_add,
                    strain_add,
                    away_add,
                    apnea_add,
                    drift_add,
                    resets_add,
                    breaks_add,
                    breaths_add,
                    rr_val if (rr_val is not None and rr_sqi >= 0.35) else 0.0,
                    1 if (rr_val is not None and rr_sqi >= 0.35) else 0,
                    hr_val if (hr_val is not None and hr_sqi >= 0.35) else 0.0,
                    1 if (hr_val is not None and hr_sqi >= 0.35) else 0,
                    base_rr if (baseline_ready and base_rr > 0.0) else None,
                    base_hr if (baseline_ready and base_hr > 40.0) else None,
                    now_int,
                    date_iso,
                    profile_id,
                ),
            )

            for ev_type, ev_detail in events:
                self._conn.execute(
                    """
                    INSERT INTO habit_events (
                        timestamp_ms, date_iso, profile_id, event_type, detail, rr_br_min, hr_bpm
                    ) VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    (now_int, date_iso, profile_id, ev_type, ev_detail, rr_val, hr_val),
                )

            if baseline_ready and base_rr > 0.0:
                self._conn.execute(
                    """
                    INSERT INTO profile_baselines (profile_id, baseline_rr, baseline_hr, updated_at_ms)
                    VALUES (?, ?, ?, ?)
                    ON CONFLICT(profile_id) DO UPDATE SET
                        baseline_rr = excluded.baseline_rr,
                        baseline_hr = COALESCE(excluded.baseline_hr, profile_baselines.baseline_hr),
                        updated_at_ms = excluded.updated_at_ms
                    """,
                    (profile_id, base_rr, base_hr if base_hr > 40.0 else None, now_int),
                )
            self._conn.commit()

    def get_summary(self, profile_id: str = "guest", today_iso: Optional[str] = None) -> Dict[str, Any]:
        if today_iso is None:
            today_iso = _dt.date.today().isoformat()
        with self._lock:
            today_row = self._conn.execute(
                "SELECT * FROM daily_habits WHERE date_iso = ? AND profile_id = ?",
                (today_iso, profile_id),
            ).fetchone()
            all_rows = self._conn.execute(
                "SELECT * FROM daily_habits WHERE profile_id = ? ORDER BY date_iso DESC LIMIT 60",
                (profile_id,),
            ).fetchall()
            ev_rows = self._conn.execute(
                "SELECT timestamp_ms, date_iso, event_type, detail, rr_br_min, hr_bpm "
                "FROM habit_events WHERE profile_id = ? ORDER BY timestamp_ms DESC LIMIT 12",
                (profile_id,),
            ).fetchall()
            base_row = self._conn.execute(
                "SELECT baseline_rr, baseline_hr FROM profile_baselines WHERE profile_id = ?",
                (profile_id,),
            ).fetchone()

        qualifying_dates = {
            r["date_iso"]
            for r in all_rows
            if (r["calm_sec"] >= 300.0 or r["resets_completed"] >= 1 or r["natural_breaks"] >= 1)
        }
        streak_days = 0
        cursor_date = _dt.date.fromisoformat(today_iso)
        if cursor_date.isoformat() not in qualifying_dates:
            cursor_date = cursor_date - _dt.timedelta(days=1)
        while cursor_date.isoformat() in qualifying_dates:
            streak_days += 1
            cursor_date = cursor_date - _dt.timedelta(days=1)

        if today_row:
            calm_sec = float(today_row["calm_sec"])
            strain_sec = float(today_row["strain_sec"])
            away_sec = float(today_row["away_sec"])
            rr_samples = int(today_row["rr_samples"])
            hr_samples = int(today_row["hr_samples"])
            avg_rr = round(today_row["rr_sum"] / rr_samples, 2) if rr_samples > 0 else None
            avg_hr = round(today_row["hr_sum"] / hr_samples, 2) if hr_samples > 0 else None
            apnea_ep = int(today_row["apnea_episodes"])
            drift_ep = int(today_row["drift_episodes"])
            resets = int(today_row["resets_completed"])
            nat_breaks = int(today_row["natural_breaks"])
            breaths = int(today_row["breaths_logged"])
        else:
            calm_sec = strain_sec = away_sec = 0.0
            avg_rr = avg_hr = None
            apnea_ep = drift_ep = resets = nat_breaks = breaths = 0

        return {
            "profileId": profile_id,
            "dateIso": today_iso,
            "calmMin": round(calm_sec / 60.0, 1),
            "strainMin": round(strain_sec / 60.0, 1),
            "awayMin": round(away_sec / 60.0, 1),
            "calmSec": round(calm_sec, 1),
            "strainSec": round(strain_sec, 1),
            "awaySec": round(away_sec, 1),
            "apneaEpisodes": apnea_ep,
            "driftEpisodes": drift_ep,
            "resetsCompleted": resets,
            "naturalBreaks": nat_breaks,
            "breathsLogged": breaths,
            "avgRrBrMin": avg_rr,
            "avgHrBpm": avg_hr,
            "baselineRrBrMin": base_row["baseline_rr"] if base_row else None,
            "baselineHrBpm": base_row["baseline_hr"] if base_row else None,
            "streakDays": streak_days,
            "recent7Days": [
                {
                    "dateIso": r["date_iso"],
                    "calmMin": round(r["calm_sec"] / 60.0, 1),
                    "strainMin": round(r["strain_sec"] / 60.0, 1),
                    "resetsCompleted": int(r["resets_completed"]),
                    "naturalBreaks": int(r["natural_breaks"]),
                    "apneaEpisodes": int(r["apnea_episodes"]),
                    "driftEpisodes": int(r["drift_episodes"]),
                }
                for r in all_rows[:7]
            ],
            "recentEvents": [
                {
                    "timestampMs": int(e["timestamp_ms"]),
                    "dateIso": e["date_iso"],
                    "eventType": e["event_type"],
                    "detail": e["detail"],
                    "rrBrMin": e["rr_br_min"],
                    "hrBpm": e["hr_bpm"],
                }
                for e in ev_rows
            ],
        }

    def export_csv(self, profile_id: str = "guest") -> str:
        with self._lock:
            rows = self._conn.execute(
                "SELECT * FROM daily_habits WHERE profile_id = ? ORDER BY date_iso DESC",
                (profile_id,),
            ).fetchall()

        buf = io.StringIO()
        writer = csv.writer(buf)
        writer.writerow(
            [
                "date_iso",
                "profile_id",
                "calm_min",
                "strain_min",
                "away_min",
                "apnea_episodes",
                "drift_episodes",
                "resets_completed",
                "natural_breaks",
                "breaths_logged",
                "avg_rr_br_min",
                "avg_hr_bpm",
                "baseline_rr_br_min",
                "baseline_hr_bpm",
            ]
        )
        for r in rows:
            avg_rr = f"{r['rr_sum'] / r['rr_samples']:.2f}" if r["rr_samples"] > 0 else ""
            avg_hr = f"{r['hr_sum'] / r['hr_samples']:.2f}" if r["hr_samples"] > 0 else ""
            writer.writerow(
                [
                    r["date_iso"],
                    r["profile_id"],
                    f"{r['calm_sec'] / 60.0:.2f}",
                    f"{r['strain_sec'] / 60.0:.2f}",
                    f"{r['away_sec'] / 60.0:.2f}",
                    r["apnea_episodes"],
                    r["drift_episodes"],
                    r["resets_completed"],
                    r["natural_breaks"],
                    r["breaths_logged"],
                    avg_rr,
                    avg_hr,
                    f"{r['baseline_rr']:.2f}" if r["baseline_rr"] is not None else "",
                    f"{r['baseline_hr']:.2f}" if r["baseline_hr"] is not None else "",
                ]
            )
        return buf.getvalue()
