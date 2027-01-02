# Spike de upgrade TeaVM 0.9.2 → 0.17.1 — relatório

Decisão do Pato (02/01/2027): rodar o spike de upgrade primeiro, push de tudo
junto depois. Este documento é o esqueleto que a integração preenche com os
artefatos reais dos três targets. **Nenhum número de target que ainda não
existe**: célula sem medição é "não medido", nunca zero nem estimativa.

Contexto: `docs/perf/WASM_WEBGPU.md` (onda 3) e `docs/perf/WASM_FEASIBILITY.md`
provaram que o TeaVM 0.9.2 não compila o jogo para WASM clássico (`@JSBody`/JSO
falha) e que a 0.17.1 compila e roda JSO em WasmGC num experimento isolado.
O que falta provar é o jogo inteiro nos dois targets novos, com o JS novo como
controle — é isso que este spike mede.

## 1. Como medir (harness da F4)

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
python3 perfbench/teavm-upgrade/test_compare_targets.py
```

Método (detalhe em `perfbench/teavm-upgrade/README.md` e no docstring):
artefatos principais (`*.js`/`*.wasm`/`index*.html`) com bytes/gzip-9/
brotli-11/sha256; build lido de entrada declarada, nunca inventado;
parse/compile/instantiate em Node com processo novo por repetição, warmup
sintético descartado, mediana/p95/min/max e runs crus no JSON. Parse de JS e
instantiate de WasmGC com imports stubados **não são boot** — startup só o
navegador prova (§4). Tempos nesta VM compartilhada são ordem de grandeza;
comparar só medições da mesma máquina/sessão, idealmente sem build concorrente.

Baseline já medido pela F4: `docs/perf/teavm-upgrade-baseline.json` +
`teavm-upgrade-baseline.png` (0.9.2-js sobre o `dist/` real; os targets
0.17.1 entram como não medido até os builds existirem).

## 2. Tabela comparativa (integração preenche)

| Métrica | 0.9.2-js (baseline) | 0.17.1-js | 0.17.1-wasmgc |
|---|---|---|---|
| Artefatos principais (arquivos) | classes.js, index.html | não medido | não medido |
| Tamanho bruto total (B) | 15.363.017 | não medido | não medido |
| gzip-9 total (B) | 2.437.836 | não medido | não medido |
| brotli-11 total (B) | 1.817.491 | não medido | não medido |
| `classes.js`/`.wasm` bruto (B) | 15.359.517 | não medido | não medido |
| Tempo de build (s) + fonte | 95 (citado do coordenador, não remedido) | não medido | não medido |
| Parse JS / compile Wasm, mediana (ms, n) | 411,7 (n=21) | não medido | não medido |
| Parse/compile p95 (ms) | 832,5 (ruído bimodal, ver JSON) | não medido | não medido |
| Instantiate WasmGC c/ stubs, mediana (ms) | não se aplica | não se aplica | não medido |
| Startup/boot no navegador | não medido | não medido | não medido |
| FPS / frame time no navegador | não medido | não medido | não medido |
| Checklist funcional (§4) | não medido | não medido | não medido |
| Navegadores suportados | não medido | não medido | não medido |

Gráfico comparativo: `docs/perf/teavm-upgrade-compare.png` (gerado pelo
harness quando os três targets existirem; hoje só existe o do baseline).

Leitura que a integração deve fazer, sem adiantar conclusão: WasmGC só ganha
download se `.wasm` + glue ficar abaixo dos ~1,82 MB brotli-11 do baseline, e
só ganha startup se compile+instantiate (+ boot real no navegador) ficar
abaixo dos centenas de ms de parse do JS. O 0.17.1-js é o controle que separa
"efeito do upgrade de compilador/classlib" de "efeito do target WasmGC".

## 3. Incompatibilidades encontradas (integração preenche)

| # | Área | Sintoma (erro/log) | Causa | Correção / workaround | Status |
|---|---|---|---|---|---|
| 1 | bridge/buildtools | `getProblems()` quebra na 0.17.1 (conhecido da onda 3) | API da bridge mudou | não medido | aberto |
| 2 | `@JSBody` internos JS | 4 usos de `$rt_create*` (internos do runtime JS) | não existem no target WasmGC | não medido | aberto |
| 3 | Worker singleplayer | módulo WasmGC dentro de Web Worker + postMessage | risco alto (F1 onda 3) | não medido | aberto |
| 4 | Suporte de navegador | WasmGC exige Chrome 119 / Firefox 120 / Safari 18.2 (citado onda 3) | feature-detection + fallback JS | não medido | aberto |
| 5 | _preencher_ | | | | |

Regra: cada linha nova entra com o erro literal ou o log que a prova; item
resolvido marca o commit/patch que resolveu. Regressão semântica de classlib
(8 versões de distância) não aparece como erro de build — só o checklist da
§4 pega.

## 4. Checklist de validação no navegador (Pato)

Rodar o mesmo roteiro nos três targets quando existirem, anotando navegador/
versão, GPU, resolução e render distance. Sem isso o número não é comparável.
Frame time: coletor `kuackBench` + `?profiler=2` (ver
`docs/perf/BENCHMARK_HARNESS.md` e `docs/perf/PROFILER_OVERLAY.md`), cenário
fixo, warmup de 300 frames, coleta de 60–120 s, aba em primeiro plano.

- [ ] Boot: menu principal abre, sem erro no console; tempo até o menu anotado
- [ ] Mundo singleplayer novo: cria, gera terreno, entra e joga 2 min
- [ ] **Worker singleplayer**: salvar, fechar, reabrir o mundo salvo (o Worker
      do servidor integrado sobe e responde; sem travamento no "loading")
- [ ] **IndexedDB**: mundo/config persistem após recarregar a página e após
      fechar e reabrir o navegador
- [ ] **WebGL**: terreno, entidades, GUI e partículas renderizam; sem textura
      preta/rosa; troca de render distance sem crash
- [ ] **Input**: teclado (WASD, inventário, chat), mouse + pointer lock,
      scroll da hotbar, clique nos menus; ESC libera o cursor
- [ ] **Áudio**: música/efeitos tocam, volume responde, sem estalo/atraso
      perceptível ao quebrar bloco
- [ ] Multiplayer/WebSocket: conecta num servidor, entra, chat funciona
- [ ] **WebRTC/voz**: entra em chamada de voz com outra pessoa, ouve e é
      ouvido, mute funciona, sair da chamada não trava o jogo
- [ ] Fallback: navegador sem WasmGC (ou feature desligada) cai para o JS
      automaticamente, com o motivo visível no console/banner
- [ ] Frame time coletado nos três targets no mesmo cenário (JSONs baixados)
- [ ] Console limpo de erros novos em relação ao baseline 0.9.2-js

## 5. Critérios de decisão

A decisão é do Pato; estes são os critérios que os números acima alimentam.

**Upgrade agora (0.17.1, JS + WasmGC com fallback)** se, medido:
- os dois targets compilam o jogo inteiro e passam o checklist da §4 inteiro
  (Worker, WebRTC/voz, áudio, IndexedDB, input, WebGL) sem regressão nova;
- WasmGC entrega ganho real em pelo menos um eixo que importa — download
  brotli-11 abaixo do baseline, ou startup/frame time no navegador melhor —
  sem piorar os outros de forma relevante;
- o fallback JS cobre navegador sem WasmGC e o tempo de build continua
  aceitável para o fluxo de release.

**Esperar (ficar no 0.9.2, revisitar depois)** se:
- algum item do checklist quebra sem workaround limpo (principalmente Worker
  singleplayer ou WebRTC/voz), ou
- o ganho medido é margem de ruído (download/startup/FPS iguais dentro do
  ruído da medição) e o custo é trocar o compilador do jogo inteiro, ou
- o build fica lento/instável a ponto de atrapalhar o fluxo.

**Só kernels WASM (sem upgrade)** se o upgrade travar mas o ganho de kernel
seguir valendo: o piloto da onda 3 mediu AO 2,26–2,33× bit-exato atrás de
`?wasm=1` (`docs/perf/WASM_WEBGPU.md` §3); ligar AO nos caminhos quentes com
medição in-game é o passo barato que não depende do TeaVM novo. Brotli-11 no
`classes.js` atual (2,44 MB → 1,82 MB) também é ganho de download sem trocar
nada do jogo, decisão de hospedagem.

## 6. O que este spike não prova

- FPS/startup reais: só o navegador do Pato (§4); Node não é boot.
- Comportamento em Safari/Firefox reais e em celular fraco.
- Regressões semânticas raras de classlib fora do roteiro do checklist.
- Ganho de WebGPU: piloto separado da onda 3, atrás de toggle, sem GPU aqui.
