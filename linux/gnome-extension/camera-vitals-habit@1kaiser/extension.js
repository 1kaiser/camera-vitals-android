import Clutter from 'gi://Clutter';
import GLib from 'gi://GLib';
import Gio from 'gi://Gio';
import Soup from 'gi://Soup?version=3.0';
import St from 'gi://St';

import {Extension} from 'resource:///org/gnome/shell/extensions/extension.js';
import * as Main from 'resource:///org/gnome/shell/ui/main.js';
import * as PanelMenu from 'resource:///org/gnome/shell/ui/panelMenu.js';
import * as PopupMenu from 'resource:///org/gnome/shell/ui/popupMenu.js';

const BASE_URL = 'http://127.0.0.1:8765';
const STATE_CLASSES = ['cv-calm', 'cv-suggested', 'cv-pacing', 'cv-away', 'cv-offline'];

export default class CameraVitalsHabitExtension extends Extension {
    enable() {
        this._active = true;
        this._tick = 0;
        this._isPacing = false;
        this._isPaused = false;
        this._session = new Soup.Session({timeout: 2});

        this._indicator = new PanelMenu.Button(0.0, this.metadata.name, false);
        this._pillLabel = new St.Label({
            text: '◌ Vitals...',
            y_align: Clutter.ActorAlign.CENTER,
            style_class: 'cv-habit-pill cv-offline',
        });
        this._indicator.add_child(this._pillLabel);

        this._buildMenu();
        Main.panel.addToStatusArea(this.uuid, this._indicator, 1, 'right');

        this._fetchStatus();
        this._timerId = GLib.timeout_add_seconds(GLib.PRIORITY_DEFAULT, 1, () => {
            if (!this._active)
                return GLib.SOURCE_REMOVE;
            this._tick += 1;
            if (this._isPacing || (this._tick % 2 === 0))
                this._fetchStatus();
            return GLib.SOURCE_CONTINUE;
        });
    }

    disable() {
        this._active = false;
        if (this._timerId) {
            GLib.source_remove(this._timerId);
            this._timerId = null;
        }
        if (this._session) {
            this._session.abort();
            this._session = null;
        }
        if (this._indicator) {
            this._indicator.destroy();
            this._indicator = null;
        }
        this._pillLabel = null;
    }

    _buildMenu() {
        const menu = this._indicator.menu;

        this._headlineItem = new PopupMenu.PopupMenuItem('Connecting to Vitals Daemon...', {reactive: false});
        this._headlineItem.label.add_style_class_name('cv-menu-headline');
        menu.addMenuItem(this._headlineItem);

        this._detailItem = new PopupMenu.PopupMenuItem('Starting local respiration tracking', {reactive: false});
        this._detailItem.label.add_style_class_name('cv-menu-sub');
        menu.addMenuItem(this._detailItem);

        this._metricsItem = new PopupMenu.PopupMenuItem('RR: --  •  Base: --  •  HR: --', {reactive: false});
        menu.addMenuItem(this._metricsItem);

        this._groupItem = new PopupMenu.PopupMenuItem('', {reactive: false});
        this._groupItem.label.add_style_class_name('cv-menu-sub');
        this._groupItem.visible = false;
        menu.addMenuItem(this._groupItem);

        this._habitItem = new PopupMenu.PopupMenuItem('Streak: 0d  •  Calm: 0.0m  •  Strain: 0.0m', {reactive: false});
        menu.addMenuItem(this._habitItem);

        this._countsItem = new PopupMenu.PopupMenuItem('Resets: 0  •  Breaks: 0  •  Apnea/Drift: 0/0', {reactive: false});
        this._countsItem.label.add_style_class_name('cv-menu-sub');
        menu.addMenuItem(this._countsItem);

        menu.addMenuItem(new PopupMenu.PopupSeparatorMenuItem());

        this._pacerItem = new PopupMenu.PopupMenuItem('Start 60s Breathing Pacer');
        this._pacerItem.connect('activate', () => {
            this._sendAction(this._isPacing ? 'stop_pacer' : 'start_pacer');
        });
        menu.addMenuItem(this._pacerItem);

        this._snoozeItem = new PopupMenu.PopupMenuItem('Snooze Alerts (10m)');
        this._snoozeItem.connect('activate', () => this._sendAction('snooze', {durationSec: 600}));
        menu.addMenuItem(this._snoozeItem);

        this._dismissItem = new PopupMenu.PopupMenuItem('Dismiss Alert');
        this._dismissItem.connect('activate', () => this._sendAction('dismiss', {cooldownSec: 300}));
        menu.addMenuItem(this._dismissItem);

        this._pauseItem = new PopupMenu.PopupMenuItem('Pause Webcam');
        this._pauseItem.connect('activate', () => {
            this._sendAction(this._isPaused ? 'resume' : 'pause');
        });
        menu.addMenuItem(this._pauseItem);

        this._resetBaseItem = new PopupMenu.PopupMenuItem('Recalibrate Resting Baseline');
        this._resetBaseItem.connect('activate', () => this._sendAction('reset_baseline'));
        menu.addMenuItem(this._resetBaseItem);

        menu.addMenuItem(new PopupMenu.PopupSeparatorMenuItem());

        this._dashboardItem = new PopupMenu.PopupMenuItem('Open Web Dashboard');
        this._dashboardItem.connect('activate', () => {
            try {
                Gio.AppInfo.launch_default_for_uri(`${BASE_URL}/index.html`, null);
            } catch (e) {
                console.error(`[camera-vitals-habit] Launch failed: ${e.message}`);
            }
        });
        menu.addMenuItem(this._dashboardItem);
    }

    _setPillStyle(activeClass) {
        if (!this._pillLabel)
            return;
        for (const cls of STATE_CLASSES)
            this._pillLabel.remove_style_class_name(cls);
        this._pillLabel.add_style_class_name(activeClass);
    }

    _fetchStatus() {
        if (!this._session || !this._active)
            return;
        const msg = Soup.Message.new('GET', `${BASE_URL}/api/status`);
        this._session.send_and_read_async(msg, GLib.PRIORITY_DEFAULT, null, (session, res) => {
            if (!this._active)
                return;
            try {
                const bytes = session.send_and_read_finish(res);
                if (msg.get_status() !== Soup.Status.OK) {
                    this._renderOffline();
                    return;
                }
                const txt = new TextDecoder().decode(bytes.get_data());
                const data = JSON.parse(txt);
                this._renderStatus(data);
            } catch (_e) {
                this._renderOffline();
            }
        });
    }

    _sendAction(action, extra = {}) {
        if (!this._session || !this._active)
            return;
        const msg = Soup.Message.new('POST', `${BASE_URL}/api/action`);
        const raw = new TextEncoder().encode(JSON.stringify({action, ...extra}));
        msg.set_request_body_from_bytes('application/json', GLib.Bytes.new(raw));
        this._session.send_and_read_async(msg, GLib.PRIORITY_DEFAULT, null, (session, res) => {
            if (!this._active)
                return;
            try {
                const bytes = session.send_and_read_finish(res);
                if (msg.get_status() === Soup.Status.OK) {
                    const txt = new TextDecoder().decode(bytes.get_data());
                    this._renderStatus(JSON.parse(txt));
                }
            } catch (_e) {
                this._renderOffline();
            }
        });
    }

    _renderOffline() {
        this._isPacing = false;
        this._pillLabel?.set_text('○ Vitals Off');
        this._setPillStyle('cv-offline');
        this._headlineItem?.label.set_text('Vitals Habit Daemon Offline');
        this._detailItem?.label.set_text('Start camera-vitals-habit.service to resume monitoring');
        this._metricsItem?.label.set_text('RR: --  •  Base: --  •  HR: --');
        if (this._groupItem)
            this._groupItem.visible = false;
    }

    _renderStatus(data) {
        const paused = Boolean(data.paused);
        this._isPaused = paused;
        const snap = data.snapshot || {};
        const bc = data.breakCoach || {};
        const hab = data.habitSummary || {};
        const pacer = bc.pacer || {};
        const status = bc.status || 'CALIBRATING';

        const rrObj = snap.thermalRespRate || snap.respRate || null;
        const hrObj = snap.heartRate || null;
        const rrVal = rrObj && rrObj.breathsPerMin > 0 ? rrObj.breathsPerMin : (bc.rollingRrBrMin > 0 ? bc.rollingRrBrMin : 0);
        const rrTxt = rrVal > 0 ? `${rrVal.toFixed(1)}` : '--';
        const baseTxt = bc.baselineReady && bc.baselineRrBrMin > 0 ? `${bc.baselineRrBrMin.toFixed(1)}` : '--';
        const hrTxt = hrObj && hrObj.bpm > 0 ? `${hrObj.bpm.toFixed(0)}` : '--';

        const calmMin = Number(hab.calmMin ?? 0).toFixed(0);
        const calmDec = Number(hab.calmMin ?? 0).toFixed(1);
        const strainDec = Number(hab.strainMin ?? 0).toFixed(1);
        const streak = hab.streakDays ?? 0;

        this._isPacing = Boolean(pacer.active);

        if (paused && !snap.elapsedSec) {
            this._pillLabel?.set_text(`○ Paused • ${calmMin}m`);
            this._setPillStyle('cv-away');
        } else if (status === 'PACING' && pacer.active) {
            const rem = Math.max(0, Math.ceil((pacer.totalSec || 60) - (pacer.elapsedSec || 0)));
            const phaseWord = pacer.targetPhase === 'EXHALE' ? 'Exhale' : 'Inhale';
            const syncPct = Math.round((pacer.syncRatio || 0) * 100);
            this._pillLabel?.set_text(`◎ ${phaseWord} ${rem}s (${syncPct}%)`);
            this._setPillStyle('cv-pacing');
        } else if (status === 'SUGGESTED') {
            this._pillLabel?.set_text(`▲ ${rrTxt} br/m • Break`);
            this._setPillStyle('cv-suggested');
        } else if (status === 'AWAY') {
            const awaySec = Math.round(bc.awaySec || 0);
            this._pillLabel?.set_text(`○ Away ${awaySec}s`);
            this._setPillStyle('cv-away');
        } else if (status === 'SNOOZED') {
            const remMin = Math.max(1, Math.ceil((bc.snoozeRemainingSec || 0) / 60));
            this._pillLabel?.set_text(`◐ Snoozed ${remMin}m • ${rrTxt}`);
            this._setPillStyle('cv-calm');
        } else if (status === 'CALIBRATING') {
            const pct = Math.min(100, Math.round(((bc.baselineSampleSec || 0) / 90.0) * 100));
            this._pillLabel?.set_text(`◌ Cal ${pct}% • ${rrTxt}`);
            this._setPillStyle('cv-calm');
        } else {
            this._pillLabel?.set_text(`● ${rrTxt} br/m • ${calmMin}m`);
            this._setPillStyle('cv-calm');
        }

        this._headlineItem?.label.set_text(paused ? 'Webcam Paused (Privacy / External Use)' : (bc.headline || 'Monitoring Breathing'));
        this._detailItem?.label.set_text(bc.detail || 'Strict physiological tracking (no fixed desk timer)');
        this._metricsItem?.label.set_text(`RR: ${rrTxt} br/m  •  Base: ${baseTxt}  •  HR: ${hrTxt} BPM`);
        const mp = data.multiPerson;
        if (this._groupItem) {
            if (mp && Array.isArray(mp.people) && mp.people.length >= 2) {
                const summary = mp.people.map((p, idx) => {
                    const name = (p.profileName && p.profileName.trim()) ? p.profileName.trim() : `P${p.trackId || (idx + 1)}`;
                    const phr = p.heartRate?.bpm > 0 ? p.heartRate.bpm.toFixed(0) : '--';
                    const prr = p.respRate?.breathsPerMin > 0 ? p.respRate.breathsPerMin.toFixed(1) : '--';
                    return `${name}: ${phr}/${prr}`;
                }).join(' | ');
                this._groupItem.label.set_text(`Group (${mp.people.length}): ${summary}`);
                this._groupItem.visible = true;
            } else {
                this._groupItem.visible = false;
            }
        }
        this._habitItem?.label.set_text(`Streak: ${streak}d  •  Calm: ${calmDec}m  •  Strain: ${strainDec}m`);
        this._countsItem?.label.set_text(
            `Resets: ${hab.resetsCompleted ?? 0}  •  Breaks: ${hab.naturalBreaks ?? 0}  •  Apnea/Drift: ${hab.apneaEpisodes ?? 0}/${hab.driftEpisodes ?? 0}`
        );

        this._pacerItem?.label.set_text(this._isPacing ? 'End 60s Breathing Pacer' : 'Start 60s Breathing Pacer');
        this._pauseItem?.label.set_text(this._isPaused ? 'Resume Webcam Monitoring' : 'Pause Webcam (Release Cam)');
    }
}
