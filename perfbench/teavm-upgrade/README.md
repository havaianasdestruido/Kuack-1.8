# Harness comparativo de targets TeaVM (spike 0.9.2 → 0.17.1)

`compare_targets.py` mede diretórios de artefatos rotulados e emite JSON +
tabela Markdown + gráfico PNG. Ausente sai como **não medido** (null), nunca
zero. Parse/compile/instantiate em Node **não é boot** do jogo.

## Rodar (integração, depois dos builds serializados)

```sh
python3 perfbench/teavm-upgrade/compare_targets.py \
  --target 0.9.2-js=dist \
  --target 0.17.1-js=<dir-do-build-js> \
  --target 0.17.1-wasmgc=<dir-do-build-wasmgc> \
  --build-info 0.9.2-js=<build-092.json> \
  --build-log 0.17.1-js=<build-js.log> \
  --build-log 0.17.1-wasmgc=<build-wasmgc.log> \
  --reps 21 --warmup 3 \
  --out-json docs/perf/teavm-upgrade-compare.json \
  --out-md docs/perf/teavm-upgrade-compare.md \
  --out-png docs/perf/teavm-upgrade-compare.png
python3 perfbench/teavm-upgrade/test_compare_targets.py   # fixtures sintéticas; exit != 0 em falha
```

## O que mede

- **Artefatos principais** (`*.js`, `*.wasm`, `index*.html` de topo, ou
  `--artifact NOME` repetido): bytes, gzip-9 (mtime=0), brotli-11, sha256,
  e totais do conjunto. O resto (offline HTML, `assets.epk`) é inventário
  bytes+sha256; `--compress-all` comprime também.
- **Build**: nunca medido aqui. Lido de `--build-info LABEL=arquivo.json`
  (`{"build_seconds": n, "source": "..."}`) ou `--build-log LABEL=arquivo.log`
  (`BUILD_SECONDS=n`, `build Ns`, `real 1m35s`, `elapsed Ns`). Sem entrada:
  não medido. Grave `BUILD_SECONDS=<parede>` no log de cada build serializado.
- **Node, processo novo por repetição** (`--reps`, padrão 15; `--warmup`
  sintético descartado por processo, padrão 3; leitura do arquivo fora do
  cronômetro):
  - JS: `vm.Script` compila sem executar (parse-only), sufixo único anti
    code-cache; módulo ES cai para `vm.SourceTextModule` e declara.
  - Wasm: `WebAssembly.compile` cronometrado; `instantiate` cronometrado à
    parte com imports **stubados e declarados** no JSON (função → 0,
    memory/table/global mínimos). Falha com stub é registrada, tempo null.
  - Estatística: runs crus, mediana, p95 (nearest-rank), min/max, n.
- **Startup/boot**: não medido (exige navegador). Campo explícito no JSON.
- **Ambiente**: versões + loadavg inicial/final. VM compartilhada: tempo é
  ordem de grandeza, comparável só na mesma máquina/sessão — rode os três
  targets na mesma invocação, sem build concorrente se possível.

Baseline já medido: `docs/perf/teavm-upgrade-baseline.json` + `.png`
(0.9.2-js sobre `dist/` real; 0.17.1-* como não medido até existirem).
Doc do spike: `docs/perf/TEAVM_UPGRADE_SPIKE.md`.
