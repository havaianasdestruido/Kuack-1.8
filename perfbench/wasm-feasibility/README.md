# WASM feasibility (wave 3, frente 1)

- `inventory_jsbody.py` — categorizes all 190 `@JSBody` in `sources/` and
  writes `docs/perf/wasm-jsbody-inventory.json`.
  Run: `python3 perfbench/wasm-feasibility/inventory_jsbody.py`
- Decision document: `docs/perf/WASM_FEASIBILITY.md`.
- The isolated TeaVM experiments (0.9.2 classic WASM vs JS, 0.17.1 WasmGC)
  were run outside the repo in `~/workspace/kuack-1.8-opt/wasm-exp/`
  (programs `exp.Plain`, `exp.Plain2`, `exp.Jso`, driver `exp.Driver`
  driving `InProcessBuildStrategy` directly, Node runners
  `bench_js.js` / `bench_wasm.js` / `run_gc.mjs`). Commands, exit codes
  and measured numbers are recorded in the decision document; the
  experiment is not committed because it pins downloaded TeaVM jars.
