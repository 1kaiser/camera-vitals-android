#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WASM_SRC="$ROOT_DIR/vitals-core/build/dist/wasmJs/productionLibrary"
JS_SRC="$ROOT_DIR/vitals-core/build/dist/js/productionLibrary"
WASM_DST="$ROOT_DIR/web/vendor/vitals-core/wasm"
JS_DST="$ROOT_DIR/web/vendor/vitals-core/js"

# Clean stale wasmJs optimized wrapper cache (Kotlin 2.3.x Binaryen optimize task leaves old .mjs if directory exists)
rm -rf "$ROOT_DIR/vitals-core/build/compileSync/wasmJs/main/productionLibrary/optimized" "$WASM_SRC"

echo "Building :vitals-core browser distributions..."
"$ROOT_DIR/gradlew" -p "$ROOT_DIR" --max-workers=3 \
  :vitals-core:wasmJsBrowserProductionLibraryDistribution \
  :vitals-core:jsBrowserProductionLibraryDistribution

rm -rf "$WASM_DST" "$JS_DST"
mkdir -p "$WASM_DST" "$JS_DST"

cp "$WASM_SRC"/*.mjs "$WASM_SRC"/*.wasm "$WASM_DST"/
cp "$JS_SRC"/*.mjs "$JS_DST"/

grep -q "pushThermalTempSample" "$WASM_DST/vitals-core-wasm.mjs" || {
  echo "ERROR: pushThermalTempSample missing from vitals-core-wasm.mjs!"
  exit 1
}
grep -q "extractFaceDescriptorCsv" "$WASM_DST/vitals-core-wasm.mjs" || {
  echo "ERROR: extractFaceDescriptorCsv missing from vitals-core-wasm.mjs!"
  exit 1
}
grep -q "evalHeadPoseFromMatrixJson" "$WASM_DST/vitals-core-wasm.mjs" || {
  echo "ERROR: evalHeadPoseFromMatrixJson missing from vitals-core-wasm.mjs!"
  exit 1
}
grep -q "pushThermalTempSample" "$JS_DST/vitals-core-js.mjs" || {
  echo "ERROR: pushThermalTempSample missing from vitals-core-js.mjs!"
  exit 1
}
grep -q "extractFaceDescriptorCsv" "$JS_DST/vitals-core-js.mjs" || {
  echo "ERROR: extractFaceDescriptorCsv missing from vitals-core-js.mjs!"
  exit 1
}
grep -q "evalHeadPoseFromMatrixJson" "$JS_DST/vitals-core-js.mjs" || {
  echo "ERROR: evalHeadPoseFromMatrixJson missing from vitals-core-js.mjs!"
  exit 1
}

echo "Synced vitals-core web bundles:"
ls -lh "$WASM_DST" "$JS_DST"
