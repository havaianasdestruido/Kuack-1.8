# Comparativo de targets TeaVM (gerado por compare_targets.py)

Gerado em 2027-01-02T15:56:07.868949+00:00 · schema `teavm-upgrade-compare/1` · Node v24.22.1 · loadavg [0.611328125, 0.6982421875, 0.453125] → [1.2919921875, 0.9208984375, 0.5615234375] (VM compartilhada: tempos são ordem de grandeza, comparáveis só na mesma máquina/sessão).

Ausente é **não medido**, nunca zero. Parse/compile/instantiate em Node **não é boot** do jogo; startup segue não medido até o navegador.

## Resumo por target (totais dos artefatos principais)

| Target | Status | Bruto (B) | gzip-9 (B) | brotli-11 (B) | Build (s) | Parse/compile mediano (ms) | p95 (ms) | Startup |
|---|---|---:|---:|---:|---:|---:|---:|---|
| 0.9.2-js | medido | 15.363.017 | 2.437.836 | 1.817.491 | 95,0 | 418,8 | 645,4 | não medido |
| 0.17.1-js | medido | 13.371.366 | 2.342.968 | 1.756.142 | 76,0 | 373,4 | 424,4 | não medido |
| 0.17.1-wasmgc | medido | 11.987.496 | 4.030.269 | 2.745.140 | 71,0 | 64,5 | 82,1 | não medido |

## 0.9.2-js — medido

Build: 95,0 s (declarado em entrada; fonte: STATUS.md do spike (baseline do coordenador: build 95s); citado, não remedido pela F4).

| Artefato | Principal | Bytes | gzip-9 | brotli-11 |
|---|---|---:|---:|---:|
| EaglercraftX_1.8_Offline_International.html | não | 32.464.315 | não medido | não medido |
| EaglercraftX_1.8_Offline_en_US.html | não | 29.441.000 | não medido | não medido |
| assets.epk | não | 10.556.690 | não medido | não medido |
| classes.js | sim | 15.359.517 | 2.436.362 | 1.816.405 |
| favicon.png | não | 736 | não medido | não medido |
| index.html | sim | 3.500 | 1.474 | 1.086 |
- `classes.js` vm.Script parse-only (compila, não executa; não é boot): mediana 418,8 ms, p95 645,4 ms, min 373,3, max 711,5, n=21 (processo Node novo por repetição).

## 0.17.1-js — medido

Build: 76,0 s (lido de log; fonte: teavm017-exp/logs/build-js017.log (BUILD_SECONDS=)).

| Artefato | Principal | Bytes | gzip-9 | brotli-11 |
|---|---|---:|---:|---:|
| EaglercraftX_1.8_Offline_International.html | não | 30.472.664 | não medido | não medido |
| EaglercraftX_1.8_Offline_en_US.html | não | 27.449.349 | não medido | não medido |
| assets.epk | não | 10.556.690 | não medido | não medido |
| classes.js | sim | 13.367.866 | 2.341.494 | 1.755.056 |
| favicon.png | não | 736 | não medido | não medido |
| index.html | sim | 3.500 | 1.474 | 1.086 |
- `classes.js` vm.Script parse-only (compila, não executa; não é boot): mediana 373,4 ms, p95 424,4 ms, min 362,6, max 495,3, n=21 (processo Node novo por repetição).

## 0.17.1-wasmgc — medido

Build: 71,0 s (lido de log; fonte: teavm017-exp/logs/build-wasmgc.log (BUILD_SECONDS=)).

| Artefato | Principal | Bytes | gzip-9 | brotli-11 |
|---|---|---:|---:|---:|
| assets.epk | não | 10.556.690 | não medido | não medido |
| classes.wasm | sim | 11.983.996 | 4.028.795 | 2.744.054 |
| favicon.png | não | 736 | não medido | não medido |
| index.html | sim | 3.500 | 1.474 | 1.086 |
- `classes.wasm` WebAssembly.compile (não executa; não é boot): mediana 64,5 ms, p95 82,1 ms, min 59,2, max 108,4, n=21 (processo Node novo por repetição).
  - instantiate: falhou com os stubs declarados (WebAssembly.instantiate(): Import #0 "env" "memory": memory import has 1 pages which is smaller than the declared initial of 40).

## Método (resumo; detalhe no docstring do script)

- Principal = `*.js`/`*.wasm`/`index*.html` de topo; resto é inventário (bytes+sha256), salvo `--compress-all`.
- gzip-9 com mtime=0; brotli qualidade 11; sha256 por artefato no JSON.
- JS: `vm.Script` compila sem executar. Wasm: `WebAssembly.compile` + `instantiate` com imports stubados e declarados. Nada disso é boot.
- Build lido de entrada declarada (`--build-info`/`--build-log`); sem entrada, não medido. Startup: não medido (navegador).
