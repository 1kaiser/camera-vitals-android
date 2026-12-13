#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WASM_SRC="$ROOT_DIR/vitals-core/build/dist/wasmJs/productionLibrary"
JS_SRC="$ROOT_DIR/vitals-core/build/dist/js/productionLibrary"
WASM_DST="$ROOT_DIR/web/vendor/vitals-core/wasm"
JS_DST="$ROOT_DIR/web/vendor/vitals-core/js"

if [ ! -d "$WASM_SRC" ] || [ ! -d "$JS_SRC" ]; then
  echo "Building :vitals-core browser distributions..."
  "$ROOT_DIR/gradlew" -p "$ROOT_DIR" --max-workers=3 \
    :vitals-core:wasmJsBrowserProductionLibraryDistribution \
    :vitals-core:jsBrowserProductionLibraryDistribution
fi

rm -rf "$WASM_DST" "$JS_DST"
mkdir -p "$WASM_DST" "$JS_DST"

cp "$WASM_SRC"/*.mjs "$WASM_SRC"/*.wasm "$WASM_DST"/
cp "$JS_SRC"/*.mjs "$JS_DST"/

echo "Synced vitals-core web bundles:"
ls -lh "$WASM_DST" "$JS_DST"
