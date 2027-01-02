# WASM + WebGPU — relatório da onda 3 (F4: benchmarks + docs)

Pedido do Pato: *"try making a full webassembly + webgpu port of the game, so
it becames faster, make benchmarks too"*. Relatório integrado da onda 3
(4 frentes + coordenador, 2027-01-01). **Nenhum número aqui sem fonte**:
JSON medido ao lado, ou citado de documento anterior com caminho. Comparativo
gerado: `docs/perf/wasm-webgpu-compare.md` (via `compare.py`).

## 1. Viabilidade (resumo; detalhe nas frentes)

- Compilar o jogo inteiro para WASM com o TeaVM pinado: **provado inviável**
  (F1, `docs/perf/WASM_FEASIBILITY.md`): 0.9.2 tem target `WEBASSEMBLY`
  clássico, mas programa com `@JSBody`/JSO falha com exit 2
  (`Method is native but has no annotation`) e o `.wasm` emitido nem
  instancia. São 190 `@JSBody` em 24 arquivos, 39 arquivos importando
  `org.teavm.jso` (`docs/perf/wasm-jsbody-inventory.json`, regenerável por
  `perfbench/wasm-feasibility/inventory_jsbody.py`).
- Com **upgrade pra TeaVM 0.17.1 (WasmGC) o JSO funciona**: experimento
  compilado e executado em Node (`JSO v=1292.0`); bridge atual quebra em
  1 erro (`getProblems()`), os 78 imports `org.teavm.*` do jogo existem na
  0.17.1 e `jso-apis` traz 101 classes `org.teavm.jso.webgpu`. Trocar o
  compilador do jogo inteiro é **decisão do Pato** (§9), não fato consumado.
- WebGPU: piloto de terreno atrás de `?renderer=webgpu` com fallback WebGL
  automático (F3, `perfbench/webgpu/ARCHITECTURE.md`); formato de vértice
  BLOCK (28B) mapeia 1:1 em WebGPU, buffer de section sobe sem conversão.

## 2. Baseline medido (F4, reproduzível)

Fonte: `docs/perf/wasm-webgpu-baseline.json`, gerado por
`perfbench/wasm-webgpu-bench/measure_baseline.py` sobre os artefatos reais em
`dist/` (build JS completa anterior; **nenhum build TeaVM rodado nesta
frente**). Máquina: Linux x86_64 (kernel 7.0.0-58), 4 CPUs, Python 3.12.3,
Node v24.22.1 — VM compartilhada, tempos de parse variam com a carga.

| Artefato | Bytes | gzip-9 | brotli | Obs. |
|---|---:|---:|---:|---|
| `EaglercraftX_1.8_Offline_International.html` | 32.464.315 | 15.383.965 | 15.021.288 (q5) | offline completo |
| `EaglercraftX_1.8_Offline_en_US.html` | 29.441.000 | 13.094.304 | 12.751.591 (q5) | offline en_US |
| `classes.js` | 15.359.517 | 2.436.362 | 1.816.405 (q11) | 6,3× em gzip-9; 8,5× em brotli-11 |
| `assets.epk` | 10.556.690 | 10.551.552 | 10.556.726 (q11) | já comprimido: gzip/brotli não ganham |
| `index.html` | 3.500 | 1.474 | 1.086 (q11) | |
| `favicon.png` | 736 | 759 | 740 (q11) | |
| `lang/` (74 arquivos) | 8.482.601 | — | — | soma bruta, sem compressão medida |

Gráfico: `docs/perf/wasm-webgpu-baseline.png` (barras horizontais, baseline
zero, fundo `#fffff8`, rótulo direto).

Parse/instanciação sem executar o jogo (parse-only, Node `vm.Script`,
sufixo único por run para derrotar o code cache do V8):

- `classes.js`: mediana **403 ms** na última medição (runs 342–552 ms);
  medições anteriores na mesma VM chegaram a mediana de 1.085 ms sob carga —
  tratar como ordem de grandeza (centenas de ms), não constante.
  `node --check classes.js`: exit 0, 0,50 s de parede incluindo startup do Node.
- Coletor `perfbench/js/frametime_collector.js`: parse mediano **0,1 ms**
  (20 runs) — custo de startup do coletor é desprezível; o custo em runtime
  do profiler é outro número, medido no navegador (ver §6).
- Tempo de build: **não medido nesta frente** (build serializada pelo
  coordenador). Referência anterior do coordenador: build 95 s (TeaVM 67 s)
  — citado, não remedido aqui.

Leitura honesta do baseline: o download é dominado pelos HTML offline e pelo
`assets.epk` incompressível; o `classes.js` já comprime bem. WASM só ganha
download se o binário + glue ficar abaixo de ~1,8–2,4 MB comprimidos, e só
ganha startup se instanciar mais rápido que os centenas de ms de parse —
o piloto de kernels (F2) mede o lado kernel dessa conta; o tamanho do jogo
inteiro em WasmGC segue **não provado** até o spike da §9.

## 3. Piloto WASM (kernels isolados)

F2, `perfbench/wasm-kernels/` (C → wasm32 clang -O3, sem libc; JS gêmeo
bit-exato com `Math.fround`; marshalling incluído no número WASM;
`docs/perf/wasm-kernels.json` + `wasm-kernels.png`):

| Kernel | Origem | Speedup WASM vs JS gêmeo | vs JS-double estilo TeaVM |
|---|---|---:|---:|
| AO (mesher) | `BlockModelRenderer.AmbientOcclusionFace` | **2,26–2,33×** | 1,44–1,77× |
| AABB sweep | `AxisAlignedBB.calculate*Offset` / `Entity.moveEntity` | 1,07–1,11× batch realista (margem de ruído; já mediu 0,94× sob contenção) | — |
| Gamma/mipmap | `MipmapGammaBlend.blend` | 1,37–1,59× | 1,20× |

Equivalência bit-exata, 0 divergências: AO 250 mil faces, AABB 240 mil
sweeps, gamma 1,2M texels (bordas incl. NaN/denormais/±0). `kernels.wasm`
4.209 B (gzip ~1,9 KB), embutido em base64 (binário não entra no repo;
`build.sh --check` valida). Loader `WasmKernels.java` inerte sem `?wasm=1`,
fallback JS idêntico; **não ligado** nos caminhos quentes ainda — patches de
ligação propostos no README da frente, ordem AO → AABB → gamma, cada um
exigindo medição in-game. Gamma é atlas-load, não FPS; AO (rebuild de
section) é o ganho claro.

## 4. Backend WebGPU

F3, `perfbench/webgpu/` + `docs/perf/webgpu.json`: cena voxel determinística
(68 sections, 24.156 quads, 3,29 MB de buffers), WebGL e WebGPU (WGSL)
renderizando a mesma cena no mesmo formato BLOCK, `?renderer=webgpu|webgl`
(default WebGL), fallback automático com motivo visível. Superfície GL do
terreno mapeada: 68 métodos distintos de 103 do `PlatformOpenGL`, zero
chamadas `_wgl*` diretas no caminho de sections. Java novo
(`internal/webgpu/`) com toggle no padrão `@JSBody`; ligação no jogo é patch
proposto (boot antes de `getContext("webgl2")`, dispatch terreno-only;
entidades/GUI/deferred seguem WebGL — backend único é onda maior).

Números: **mock declarado** de custo CPU de encode em Node (WebGPU mock
mais lento que WebGL mock: 1024 sections 0,265 vs 0,118 ms/frame — copia
256B/section de uniform; otimização anotada: 16B). Isso **não** mede frame
real nem prova ganho; o ganho esperado é driver-side. Nesta máquina **não
há prova de WebGPU**: `navigator.gpu` é `undefined` em Node e não há
Chromium headless (probe em §5). Frame real só no navegador do Pato (§8).

## 5. Ambiente de teste: o que esta máquina prova

Probes executados por `measure_baseline.py` (saídas no JSON, campo
`environment`):

| Probe | Comando (resumo) | Resultado |
|---|---|---|
| Node WebAssembly | `WebAssembly.instantiate(módulo mínimo add)` | `add(2,3)=5` — WASM instancia e executa em Node |
| clang wasm32 | `clang --target=wasm32 -O2 -nostdlib -Wl,--no-entry -Wl,--export=add` (clang 23.1.8) | exit 0, `.wasm` de 337 B, instanciado em Node: `add(40,2)=42` |
| `navigator.gpu` em Node | `String(navigator.gpu)` | `undefined` — sem WebGPU em Node |
| Chromium headless | `which chromium chromium-browser google-chrome chrome` | nenhum encontrado — sem prova de navegador aqui |
| Parse do cliente | `vm.Script(classes.js)` sem rodar; `node --check` | mediana 403 ms (ruidoso, ver §2); `--check` exit 0 |

O que **só o navegador do Pato prova**: WebGPU real (adapter, limites,
submit), frame time/startup reais do cliente, comportamento dos toggles
WASM/WebGPU sob o jogo de verdade, e qualquer ganho percebido.

## 6. Benchmarks comparativos (harness)

`perfbench/wasm-webgpu-bench/compare.py` lê baseline + JSONs das frentes
1–3 por caminho e emite tabela Markdown + JSON consolidado (artefato, build,
kernel JS vs WASM, WebGL vs WebGPU submit). Entrada ausente vira linha
"ausente/não-medido" **sem número inventado**; entrada mock/fixture é
rotulada `mock/fixture`. Estado integrado: baseline=medido, inventory_F1=medido, kernels_F2=medido,
webgpu_F3=mock/fixture (rotulado). Saída em `wasm-webgpu-compare.md`.

```sh
python3 perfbench/wasm-webgpu-bench/measure_baseline.py --dist ../dist
python3 perfbench/wasm-webgpu-bench/compare.py --out-md /tmp/cmp.md --out-json /tmp/cmp.json
python3 perfbench/wasm-webgpu-bench/test_compare.py   # fixtures sintéticas rotuladas; exit !=0 em falha
```

Contratos de entrada aceitos: `docs/perf/wasm-jsbody-inventory.json` (F1),
`docs/perf/wasm-kernels.json` (F2: lista `kernels` com
`name/size/js_ms/wasm_ms`), `docs/perf/webgpu.json` (F3: lista `submit` com
`name/webgl_ms/webgpu_ms`). O harness tolera variantes de chave
(`results`/`benchmarks`, `js_ns`, etc.) — ver docstring de `compare.py`.

## 7. Como reproduzir cada número

- Tamanhos/compressão/parse/probes: comando `measure_baseline.py` acima
  (reusa compressão se o SHA-256 do artefato não mudou; apague o JSON para
  forçar remedição completa).
- Comparativo: `compare.py` acima, depois que F1–F3 entregarem os JSONs.
- Frame time no navegador: `docs/perf/BENCHMARK_HARNESS.md`
  (coletor `kuackBench` + `perfbench/ab_harness.py`).

## 8. Roteiro de validação no navegador do Pato

1. Abrir o cliente compilado com `?profiler=2` (overlay + console;
   `?profiler=1` = só console — `docs/perf/PROFILER_OVERLAY.md`).
2. Cenário fixo (mesma seed/posição/opções do roteiro em
   `BENCHMARK_HARNESS.md`), warmup de 300 frames, coleta de 60–120 s com o
   coletor (`kuackBench.start/stop/download`), aba em primeiro plano.
3. Repetir com cada toggle da onda ligado/desligado, um de cada vez:
   `?wasm=1` (kernels; hoje inerte até a ligação nos caminhos quentes) e
   `?renderer=webgpu` no piloto `perfbench/webgpu/` (servir com
   `python3 -m http.server 8000` e abrir a página; banner indica o backend
   ativo e o motivo de qualquer fallback).
4. Comparar com `python3 perfbench/ab_harness.py antes.json depois.json` e
   conferir no overlay: intervalo média/p95, FPS, e se o caminho novo
   realmente entrou (log do toggle no console).
5. Reportar: navegador/versão, GPU, resolução, render distance e os JSONs
   baixados — sem isso o número não é comparável.

## 9. Decisões pro Pato

- **Upgrade TeaVM 0.9.2 → 0.17.1 (WasmGC)**: provado que JSO compila e roda;
  spike seguinte é compilar o jogo inteiro nos dois targets (JS novo como
  controle) e medir tamanho/startup/FPS. Riscos: bridge (1 erro conhecido),
  Worker do singleplayer, callbacks WebRTC, 4 `@JSBody` de internos do
  runtime JS que quebram, suporte de navegador (Chrome 119/Firefox
  120/Safari 18.2; JS segue fallback). CheerpJ avaliado e descartado por
  licença/custo no doc da F1.
- **Kernels**: AO vale a fronteira (2,3×); AABB é margem de ruído; gamma é
  load-time. Ligar AO atrás de `?wasm=1` com medição in-game é o próximo
  passo barato.
- **WebGPU**: piloto prova arquitetura e formato; manter atrás de toggle e
  validar no navegador real antes de portar entidades/GUI.
- Download: brotli-11 no `classes.js` já corta de 2,44 MB (gzip-9) para
  1,82 MB sem mudar o jogo — decisão de hospedagem, medida na §2.
