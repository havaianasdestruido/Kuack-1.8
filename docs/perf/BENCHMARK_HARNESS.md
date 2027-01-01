# Harness de benchmark A/B + modo benchmark determinístico

Peças (todas novas, dev-only):

- `perfbench/ab_harness.py` — estatísticas (média/mediana/p95/p99/min/max/
  desvio) e comparação antes/depois com `delta_pct_median`, `delta_pct_p95`
  e `speedup_median`, saída JSON. Percentil nearest-rank
  (`ceil(q*n)-1`), mesma definição no JS.
- `perfbench/js/frametime_collector.js` — coletor standalone de frametimes
  via `requestAnimationFrame` (ring buffer, warmup descartado, exporta JSON
  que o harness lê direto) + núcleo testável do profiler.
- `perfbench/make_perf_charts.py` — PNGs a partir do JSON (ver
  `baseline-median.png`, `frametime-dist.png` nesta pasta; o segundo é
  EXEMPLO sintético, marcado no título e no JSON).
- Testes: `python3 perfbench/test_ab_harness.py` e
  `node perfbench/js/test_frametime_collector.js`.

## Uso exato (navegador, pelo Pato)

1. Abra o cliente compilado (antes da mudança), abra o console do navegador.
2. Cole o conteúdo inteiro de `perfbench/js/frametime_collector.js`.
3. Rode o cenário determinístico (abaixo) e:
   ```js
   kuackBench.start({ label: "antes", warmupFrames: 300 });
   // ... cenário, sem tocar em nada além do roteiro ...
   kuackBench.stop();
   kuackBench.download();   // baixa kuack-bench-antes.json
   ```
4. Repita com o cliente depois da mudança, `label: "depois"`, mesmo cenário,
   mesma janela/monitor, aba em primeiro plano, sem DevTools aberto durante
   a coleta (cole, feche o console, rode).
5. Compare e grafique:
   ```sh
   python3 perfbench/ab_harness.py kuack-bench-antes.json kuack-bench-depois.json --out docs/perf/ab.json
   python3 perfbench/make_perf_charts.py --ab docs/perf/ab.json --outdir docs/perf
   python3 perfbench/make_perf_charts.py --frametimes kuack-bench-depois.json --outdir docs/perf
   ```

Benches JVM existentes também entram, sem mudar o formato deles:
```sh
./perfbench/run_bench.sh perfbench.ParticleCollisionBench > /tmp/antes.txt
python3 perfbench/ab_harness.py /tmp/antes.txt /tmp/depois.txt
```
(linhas `label  123.4 ns/call` e `label median 1.234 ms` são reconhecidas;
cada uma vira uma amostra — a mediana que o bench já reporta.)

## Modo benchmark determinístico: desenho viável no cliente

Hoje não existe modo benchmark no cliente (só o profiler opt-in
`?profiler=1`, ver `perfbench/FRAME_DIAGNOSTICS.md`). O desenho mínimo
viável, em ordem de custo:

**Nível 0 — sem tocar no cliente (entregue aqui).** Coletor rAF externo +
roteiro manual fixo: mundo com seed fixa criada uma vez e reutilizada,
posição/olhar iniciais anotados (F3), render distance e opções fixas,
warmup de 300 frames descartado, 60–120 s de roteiro (ex.: ficar parado
olhando a vila / voar em linha reta com tecla segurada / girar 360°).
Determinismo é do roteiro, não do relógio: frametime varia, o cenário não.
Limite honesto: rAF mede intervalo entre callbacks (inclui vsync e espera),
não o custo de CPU do frame — para custo, usar `?profiler=1` junto.

**Nível 1 — flag no cliente (especificado, fora da posse desta frente).**
`?benchmark=1&seed=<n>&scenario=<nome>` que: cria/abre mundo com a seed,
trava opções (render distance, partículas, vsync off se possível), teleporta
pra posição fixa, executa câmera em caminho pré-gravado (posição+olhar por
tick, sem input), descarta warmup, coleta N frames no ring buffer do
profiler e expõe `window.kuackBenchResult` em JSON (mesmo formato do
coletor). Pontos de ligação: parsing de query onde `?profiler=1` já é lido
(adapter de `FramePerformanceDebug`), câmera em
`EntityRenderer.renderWorldPass` (`EntityRenderer.java:1264`) ou no tick
(`Minecraft.runTick`, `Minecraft.java:1552`), coleta em
`FramePerformanceDebug.beginFrame/endFrame`
(`FramePerformanceDebug.java:58,128`).

**Nível 2 — CI headless.** Só com navegador real (Chromium + GPU ou
SwiftShader declarado): rodar nível 1 via automação e guardar o JSON por
commit. Sem GPU, número é de software rendering — rotular, nunca comparar
com número de GPU.

Regras de leitura: comparar mediana **e** p95/p99 (mediana igual com p99
pior é regressão de stutter); delta menor que ~2% em frametime de navegador
é ruído até repetir 3×; nunca reportar FPS derivado de um único frame —
FPS médio = 1000/média do frametime, e só com o n ao lado.
