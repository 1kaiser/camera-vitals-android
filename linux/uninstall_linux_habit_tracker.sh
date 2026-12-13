#!/usr/bin/env bash
set -euo pipefail

EXT_UUID="camera-vitals-habit@1kaiser"
SERVICE_NAME="camera-vitals-habit.service"

if command -v gnome-extensions >/dev/null 2>&1; then
  gnome-extensions disable "$EXT_UUID" >/dev/null 2>&1 || true
fi

if command -v systemctl >/dev/null 2>&1; then
  systemctl --user disable --now "$SERVICE_NAME" >/dev/null 2>&1 || true
  systemctl --user daemon-reload >/dev/null 2>&1 || true
fi

rm -f "$HOME/.config/systemd/user/$SERVICE_NAME"
rm -f "$HOME/.local/share/applications/camera-vitals-habit.desktop"
rm -f "$HOME/.local/share/gnome-shell/extensions/$EXT_UUID"

echo "Uninstalled $EXT_UUID, $SERVICE_NAME, and desktop launcher (habit SQLite DB in ~/.local/share/camera-vitals/ preserved)."
