# Profiler overlay: ligado (nível 2 do profiler)

Estado atual: **overlay visual ligado no cliente**, por cima do profiler de
console existente. Default OFF, toggle próprio de ferramenta — **não** está
atrás do Bare Metal nem muda o comportamento de quem usa `?profiler=1`.

## Como ligar/desligar

- URL: `?profiler=2` (overlay + console) ou `?profiler=1` (só console, como
  antes). Legado `?perfDebug=1|2` também funciona.
- Console do navegador, a qualquer momento (vale no próximo frame):
  - `window.kuackProfiler.setLevel(2)` — overlay + console
  - `window.kuackProfiler.setLevel(1)` — só console
  - `window.kuackProfiler.setLevel(0)` / `.disable()` — desliga
  - `window.kuackProfiler.overlay()` / `.overlay(false)` — atalho 2/1
  - `window.kuackProfiler.enable()` — nível 1 (compatível com o uso antigo)
  - `window.kuackProfiler.getLevel()`
- Persistente: `localStorage.setItem('kuack.perfDebug', '2')` + reload
  (`'1'` = console; remover a chave desliga).
- Snapshot JSON: `window.kuackProfiler.snapshot()` devolve o último snapshot
  publicado (um por janela de relatório, 120 frames por padrão) e pede um
  fresco, publicado no frame seguinte — chame de novo para pegar o novo.
  Formato consumível direto por `perfbench/ab_harness.py`
  (`results[].samples` = intervalo entre frames em ms) mais
  `frameIntervalMs`/`frameWorkMs`/`sections`/`drawCalls`/`topSections`.
  No nível 1 o snapshot traz só os anéis de frame e top seções; buckets e
  draw calls ficam zerados (só são coletados no nível 2).

O desenho do próprio painel entra nas contagens de `gui` e de draw calls
(custo dele visível nele mesmo). O painel desenha no canto superior esquerdo do HUD (abaixo das colunas do
F3 quando o debug está aberto), só dentro do mundo e com o HUD visível —
nos menus não aparece. Texto reconstruído a cada 30 frames.

## O que o painel mostra

```
Kuack profiler  frame 16.67/21.30 ms  60 fps   <- intervalo média/p95 (anel 600), FPS = 1000/média
work avg/p95   8.10/11.02 ms                   <- trabalho síncrono do loop
tick     2.00/3.10 ms                          <- média/p95 por frame, anel 240
meshing  0.80/2.40 ms
terrain  1.20/1.90 ms
entities 0.60/0.90 ms
gui      0.40/0.70 ms
render   3.10/4.20 ms
draws 812/frame  verts 412300
top sections avg ms/frame:
  render.entity_renderer_and_hud 3.10
  ...
```

Seções são inclusivas e aninham (`render` contém terrain/entities/gui) —
**não somar**. Bucket que não rodou num frame conta zero naquele frame,
como o relatório de console. Top seções = média da janela de relatório
corrente. Tempos são de CPU/submissão; execução GPU do WebGL é assíncrona
e **não** é medida (limites em `perfbench/FRAME_DIAGNOSTICS.md`).

## Onde está ligado

| Peça | Arquivo |
|---|---|
| Núcleo puro de estatísticas (ring pré-alocado, média/mediana/p95/p99 nearest-rank — mesma definição do coletor JS e do `ab_harness.py`) | `sources/main/java/net/lax1dude/eaglercraft/v1_8/FrameStats.java` |
| Estado do overlay: buckets, anéis 600/240, texto a cada 30 frames, contadores de draw call, snapshot JSON | `.../v1_8/ProfilerOverlay.java` |
| Nível 0/1/2, alimentação dos buckets, top-5, publicação do snapshot | `.../v1_8/FramePerformanceDebug.java` |
| Parse `?profiler=2`, API `window.kuackProfiler`, snapshot sob demanda (+4 no poll de nível) | `sources/teavm/.../internal/PlatformRuntime.java` (LWJGL: nível sempre 0, como antes) |
| Desenho do painel (hook por frame fora do framebuffer cacheado do HUD) | `GuiIngame.renderGameOverlayCrosshairs` |
| Contagem de draw calls nos 4 pontos únicos, nas duas camadas | `PlatformOpenGL._wglDrawArrays/_wglDrawElements(+Instanced)` em `sources/teavm/` e `sources/lwjgl/`, atrás de um `if (ProfilerOverlay.countingDraws)` |

Buckets reaproveitam as seções já ligadas — nenhum span novo em
`Minecraft.java`/`EntityRenderer.java`: tick =
`frame.simulation_ticks`, meshing = `world.chunk_mesh_rebuild_and_upload`,
terrain = camadas opaca/cutout + translúcida, entities =
`world.entity_and_tile_entity_rendering`, gui = caminho do Profiler
vanilla `profiler.root.render.gameRenderer.gui`, render =
`render.entity_renderer_and_hud`.

O núcleo JS testado continua em `perfbench/js/frametime_collector.js`
(coletor standalone via rAF); o Java espelha a semântica dele.

## Custo medido

Harness: `perfbench/src/perfbench/ProfilerOverlayBench.java`
(`verify` = checagens exatas do núcleo; `bench` = overhead). Dados em
`docs/perf/profiler-overlay-bench.json`, gráfico em
`docs/perf/profiler-overlay-bench.png`
(`perfbench/make_profiler_overlay_chart.py`).

Método: Temurin 17 JVM, mediana de 7 trials após warmup; frame sintético
com 9 seções bucketizadas + 20 seções genéricas do Profiler + 500 draw
calls, sem trabalho de jogo — os números são overhead do profiler, não FPS.
Nível 1/2 incluem a montagem do relatório de console a cada 60 frames
(intervalo do stub; no cliente são 120). O poll de nível no navegador é
uma chamada `@JSBody` por frame, a mesma que o nível 1 já fazia.

Resultados (run registrado no JSON; repetições variaram ~±20% nesta
máquina compartilhada):

- OFF: ~27 ns/frame no frame sintético. Estruturalmente: um `if` por
  seção (já existia), um `if` booleano por draw call e um check de
  visibilidade no HUD — sem alocação no caminho OFF.
- Nível 1 (console): ~8,7 µs/frame. Nível 2 (overlay): ~10,4 µs/frame —
  o overlay adiciona ~1,7 µs/frame sobre o console nesse frame sintético
  (0,06% de um frame de 16,7 ms), dominado pelos pares
  `System.nanoTime()` das seções, que o nível 1 já pagava.
- Refresh de texto: ~5,0 µs a cada 30 frames (~165 ns/frame amortizado);
  snapshot JSON (~29 µs com 600 amostras) só é montado sob demanda ou uma
  vez por janela de relatório.
- Kernel: ring push ~5 ns, summarize de 600 amostras ~1,4 µs, lookup de
  bucket (miss) ~5 ns, branch de draw call OFF ~0,15 ns, contagem ON
  ~0,8 ns por draw call.

Custos no navegador/TeaVM vão diferir (long emulado, `performance.now`);
a ordem de grandeza e o custo ~zero OFF são o que o harness prova. FPS de
navegador não foi medido nesta frente.

## Fora do spec / limites conhecidos

- **GPU timer**: fora, como já estava — timers de CPU medem submissão.
- **Tick por tick individual** (pior tick quando `elapsedTicks > 1`): o
  bucket `tick` é o total de ticks do frame (`frame.simulation_ticks`);
  separar por tick exigiria span novo em `Minecraft.runTick`, arquivo de
  outra frente nesta onda.
- **Fila de chunks sujos / ms por chamada de meshing**: o bucket mostra
  média/p95 por frame do rebuild+upload; contagem de chamadas e tamanho
  da fila não são expostos.
- **Tecla de toggle**: não há; o toggle é URL/console/localStorage, no
  padrão existente do profiler.
- Overlay não aparece em menus nem com HUD escondido (F1) — desenha com o
  HUD, como especificado.
