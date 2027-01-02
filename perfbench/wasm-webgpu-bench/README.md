# wasm-webgpu-bench (onda 3, F4)

- `measure_baseline.py` — mede `dist/` (bytes/gzip-9/brotli-11), parse-only do
  `classes.js` em Node (`vm.Script`, sem executar o jogo), probes de ambiente
  (Node WASM, `navigator.gpu`, clang wasm32) e gera
  `docs/perf/wasm-webgpu-baseline.json` + `.png`.
- `compare.py` — agrega baseline + JSONs das frentes 1–3
  (`docs/perf/wasm-jsbody-inventory.json`, `wasm-kernels.json`, `webgpu.json`)
  em tabela Markdown + JSON consolidado. Entrada ausente vira linha
  "ausente/não-medido" sem número; entrada mock/fixture é rotulada.
- `test_compare.py` — testes com `fixtures/*.fixture.json` (sintéticos,
  rotulados); exit != 0 em falha.

```sh
python3 perfbench/wasm-webgpu-bench/measure_baseline.py --dist ../dist
python3 perfbench/wasm-webgpu-bench/compare.py --out-md /tmp/cmp.md --out-json /tmp/cmp.json
python3 perfbench/wasm-webgpu-bench/test_compare.py
```
