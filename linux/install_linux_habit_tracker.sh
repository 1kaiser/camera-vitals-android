#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
EXT_UUID="camera-vitals-habit@1kaiser"
SERVICE_NAME="camera-vitals-habit.service"

ENABLE_NOW=1
START_PAUSED=0
for arg in "$@"; do
  case "$arg" in
    --enable) ENABLE_NOW=1 ;;
    --no-enable) ENABLE_NOW=0 ;;
    --start-paused) START_PAUSED=1 ;;
    *)
      echo "Usage: $0 [--enable|--no-enable] [--start-paused]" >&2
      exit 1
      ;;
  esac
done

PYTHON_BIN=""
for cand in \
  "$HOME/.miniforge/envs/num_python/bin/python" \
  "$HOME/.conda/envs/num_python/bin/python" \
  "$(command -v python3 || true)"
do
  if [[ -n "$cand" && -x "$cand" ]] && "$cand" -c "import cv2, numpy, sqlite3" >/dev/null 2>&1; then
    PYTHON_BIN="$cand"
    break
  fi
done

if [[ -z "$PYTHON_BIN" ]]; then
  echo "ERROR: Could not find a Python interpreter with cv2 + numpy + sqlite3." >&2
  exit 1
fi

NODE_BIN="$(command -v node || true)"
if [[ -z "$NODE_BIN" || ! -x "$NODE_BIN" ]]; then
  echo "ERROR: Node.js binary not found in PATH." >&2
  exit 1
fi
NODE_DIR="$(dirname "$NODE_BIN")"

SYSTEMD_DIR="$HOME/.config/systemd/user"
APPS_DIR="$HOME/.local/share/applications"
EXT_PARENT="$HOME/.local/share/gnome-shell/extensions"
EXT_LINK="$EXT_PARENT/$EXT_UUID"
EXT_SRC="$SCRIPT_DIR/gnome-extension/$EXT_UUID"

mkdir -p "$SYSTEMD_DIR" "$APPS_DIR" "$EXT_PARENT" "$HOME/.local/share/camera-vitals"

PAUSED_FLAG=""
if [[ "$START_PAUSED" -eq 1 ]]; then
  PAUSED_FLAG="--start-paused"
fi

cat > "$SYSTEMD_DIR/$SERVICE_NAME" <<EOF
[Unit]
Description=Camera Vitals Linux Respiration Habit Tracker Daemon
After=graphical-session.target

[Service]
Type=simple
WorkingDirectory=$REPO_DIR
Environment=OMP_NUM_THREADS=3
Environment=OPENBLAS_NUM_THREADS=3
Environment=MKL_NUM_THREADS=3
Environment=PATH=$NODE_DIR:/usr/local/bin:/usr/bin:/bin
ExecStart=$PYTHON_BIN $SCRIPT_DIR/vitals_habit_daemon.py --host 127.0.0.1 --port 8765 --fps 15 $PAUSED_FLAG
Restart=on-failure
RestartSec=3

[Install]
WantedBy=default.target
EOF

cat > "$APPS_DIR/camera-vitals-habit.desktop" <<EOF
[Desktop Entry]
Type=Application
Name=Camera Vitals Habit Dashboard
Comment=Local respiration habit tracker, guided 60s breathing pacer, and HR/RR monitor
Exec=xdg-open http://127.0.0.1:8765/index.html
Icon=$REPO_DIR/web/icons/icon-192.png
Terminal=false
Categories=Utility;Health;
StartupNotify=false
EOF

ln -sfn "$EXT_SRC" "$EXT_LINK"

echo "Installed:"
echo "  Python:    $PYTHON_BIN"
echo "  Node:      $NODE_BIN"
echo "  Service:   $SYSTEMD_DIR/$SERVICE_NAME"
echo "  Desktop:   $APPS_DIR/camera-vitals-habit.desktop"
echo "  Extension: $EXT_LINK -> $EXT_SRC"

if [[ "$ENABLE_NOW" -eq 1 ]]; then
  if command -v systemctl >/dev/null 2>&1; then
    systemctl --user daemon-reload
    systemctl --user enable --now "$SERVICE_NAME"
    systemctl --user restart "$SERVICE_NAME"
    echo "systemd user service state: $(systemctl --user is-active "$SERVICE_NAME" || true)"
  fi
  if command -v gnome-extensions >/dev/null 2>&1; then
    if gnome-extensions enable "$EXT_UUID" >/dev/null 2>&1; then
      echo "GNOME Shell extension enabled: $EXT_UUID"
    else
      echo "NOTE: GNOME Shell on Wayland registers newly added user extensions after your next login/unlock (then run: gnome-extensions enable $EXT_UUID)."
    fi
  fi
fi
