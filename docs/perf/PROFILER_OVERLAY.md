# Profiler overlay: desenho e pontos de integração

Estado atual: já existe profiler opt-in de console (`?profiler=1`,
`window.kuackProfiler.enable()/disable()`, relatório a cada 120 frames) —
`perfbench/FRAME_DIAGNOSTICS.md` e
`sources/main/java/net/lax1dude/eaglercraft/v1_8/FramePerformanceDebug.java`
(215 linhas; `beginFrame:58`, `beginSection:92`, `endSection:105`,
`endFrame:128`). Gaps registrados lá: sem snapshot/top/reset, sem contadores
GL, sem GPU timer, sem overlay visual. Este documento especifica o overlay
por cima disso; **nada fora de `perfbench/`/`docs/perf/` foi editado nesta
frente** — a integração é para quem tem posse de `sources/`.

Núcleo de coleta entregue e testado: `perfbench/js/frametime_collector.js`
(`RingBuffer` capacidade fixa O(1), `summarize` média/mediana/p95/p99
nearest-rank, `SectionAccumulator` begin/end aninhado, `DrawCallCounter`),
testes em `perfbench/js/test_frametime_collector.js` (Node). O overlay Java
deve espelhar essas estruturas: `float[]`/`long[]` pré-alocados + head/count,
zero alocação por frame com o profiler ligado, custo ~zero desligado
(um `if (enabled)` por seção, como hoje).

## Breakdown pedido e onde ligar (arquivo:método exatos)

| Painel | Seções | Ponto de ligação |
|---|---|---|
| Frame | frametime (ring 600), média/p95/p99, FPS = 1000/média | `Minecraft.runGameLoop` (`Minecraft.java:886`), em volta de `FramePerformanceDebug.beginFrame()` (`:887`) e do fim do loop; intervalo entre frames no adapter JS (rAF), custo de CPU no Java |
| Tick | `tick.total`, ticks/frame, pior tick | `Minecraft.runTick` (`Minecraft.java:1552`); já existe seção `frame.simulation_ticks` no loop — falta separar por tick quando `elapsedTicks > 1` |
| Meshing | `mesh.rebuild` (chamadas, ms/chamada, pior), fila de chunks sujos | `RenderChunk.rebuildChunk` (`chunk/RenderChunk.java:133`), chamado por `ChunkRenderWorker.java:69`; upload GL separado do rebuild de CPU |
| Render | `render.world` por passe, `render.entities`, `render.blockLayer.<layer>` | `EntityRenderer.renderWorldPass` (`EntityRenderer.java:1264`, passes 0/1/2 em `:1219-1248`), `RenderGlobal.renderEntities` (`RenderGlobal.java:497`), `RenderGlobal.renderBlockLayer` (`RenderGlobal.java:1101`) |
| GUI/HUD | `gui.overlay`, `gui.screen` | `GuiIngame.renderGameOverlay` (`GuiIngame.java:130`), chamado em `EntityRenderer.java:1037`; tela aberta (`currentScreen.drawScreen`) no mesmo ponto |
| Draw calls | contadores por tipo + vértices/índices por frame | 4 pontos únicos: `PlatformOpenGL._wglDrawArrays:387`, `_wglDrawArraysInstanced:392`, `_wglDrawElements:397`, `_wglDrawElementsInstanced:402` (`sources/teavm/java/.../internal/PlatformOpenGL.java`) — incrementar contador estático, zerar em `beginFrame`, ler em `endFrame`. Atenção: camada LWJGL desktop tem os equivalentes próprios; contador deve viver na camada comum ou ser duplicado nas duas |

Regras: seções são inclusivas e aninham (não somar); escopo que não rodou
num frame conta zero naquele frame (como o relatório atual); no máximo
~512 escopos; overlay desenha com o próprio HUD (texto 2D), atualiza a cada
30 frames (não a cada frame — desenhar o overlay não pode virar o hotspot),
e mostra: frametime médio/p95, tick, meshing, render, GUI, draw calls/frame
e as 5 seções mais lentas. Toggle: mesma chave do profiler atual
(`?profiler=1` / `window.kuackProfiler`), overlay como nível 2
(`?profiler=2`) para não mudar o comportamento de quem já usa o console.

Exportação: `window.kuackProfiler.snapshot()` devolvendo o mesmo JSON do
coletor (`results[].samples` + seções + draw calls), para
`perfbench/ab_harness.py` e `perfbench/make_perf_charts.py` consumirem sem
conversão. GPU continua fora: timers de CPU medem submissão, não execução
WebGL (ver limites em `perfbench/FRAME_DIAGNOSTICS.md`).
