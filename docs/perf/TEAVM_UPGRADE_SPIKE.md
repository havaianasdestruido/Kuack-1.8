# Spike de upgrade TeaVM 0.9.2 → 0.17.1 — relatório

Decisão do Pato (02/01/2027): rodar o spike de upgrade primeiro, push de tudo
junto depois. Este documento registra o resultado medido do jogo inteiro nos
três targets. **Nenhum número inventado**: célula sem medição é "não medido",
nunca zero nem estimativa; modelo derivado é rotulado como modelo.

Contexto: `docs/perf/WASM_WEBGPU.md` e `docs/perf/WASM_FEASIBILITY.md`
(onda 3) provaram que o TeaVM 0.9.2 não compila o jogo para WASM clássico
(`@JSBody`/JSO falha) e que a 0.17.1 compila e roda JSO em WasmGC num
experimento isolado. Este spike compilou **o jogo inteiro** nos dois targets
0.17.1 (mesmo fonte + correção dos internos), com o JS novo como controle, e
mediu os três artefatos na mesma sessão.

**Resumo em uma frase:** o JS 0.17.1 é menor no fio e builda mais rápido que
o baseline; o WasmGC é o menor bruto e compila em ~64 ms no Node, mas baixa
65% mais gzip que o baseline — e boot/FPS em navegador seguem não medidos,
então WasmGC como padrão automático ainda não tem prova.

![Comparativo dos três targets](teavm-upgrade-compare.png)

## 1. Como foi medido

Builds serializados do jogo inteiro (exit 0 nos dois targets 0.17.1,
`minifying=true`, `optimizationLevel=ADVANCED`, `assertionsRemoved=false`,
`writeSourceMap=false`; JS em UMD). Tempos de build são **uma amostra cada**
em VM compartilhada com swap — ordem de grandeza, não benchmark de build. O
build do baseline (95 s) é citado do coordenador, não remedido neste spike.

Harness comparativo oficial, **uma invocação só** com os três targets
(02/01/2027, Node v24.22.1, loadavg 0,61→1,29 durante a rodada; outra frente
rodava smoke Node em paralelo — ruído declarado, nenhum run descartado):

```sh
python3 perfbench/teavm-upgrade/compare_targets.py \
  --target 0.9.2-js=dist \
  --target 0.17.1-js=teavm017-exp/dist-js017 \
  --target 0.17.1-wasmgc=teavm017-exp/dist-wasmgc \
  --build-info 0.9.2-js=spike-f4/build-info-0.9.2-js.json \
  --build-log 0.17.1-js=teavm017-exp/logs/build-js017.log \
  --build-log 0.17.1-wasmgc=teavm017-exp/logs/build-wasmgc.log \
  --reps 21 --warmup 3 \
  --out-json docs/perf/teavm-upgrade-compare.json \
  --out-md docs/perf/teavm-upgrade-compare.md \
  --out-png docs/perf/teavm-upgrade-compare-harness.png
python3 perfbench/teavm-upgrade/make_compare_chart.py \
  docs/perf/teavm-upgrade-compare.json docs/perf/teavm-upgrade-compare.png
```

Método (detalhe em `perfbench/teavm-upgrade/README.md`): artefatos principais
(`classes.js`/`classes.wasm` + `index.html`) com bytes/gzip-9 (mtime=0)/
brotli-11/sha256; o resto é inventário bytes+sha256. Parse/compile em Node
com **processo novo por repetição** (n=21, warmup sintético ×3 descartado,
leitura do arquivo fora do cronômetro): JS = `vm.Script` parse-only (compila,
não executa); Wasm = `WebAssembly.compile`. **Parse/compile não é boot**:
instantiate com imports reais, startup e FPS só o navegador prova (§4).

Limitação registrada do harness: o instantiate WasmGC com stubs **falhou**
nesta rodada — `WebAssembly.instantiate(): Import #0 "env" "memory": memory
import has 1 pages which is smaller than the declared initial of 40` — ou
seja, tempo de instantiate é **não medido** aqui. Um smoke separado (R1)
instanciou o mesmo módulo com stubs adequados (memória de 256 páginas, 84
imports) em ~0,1 s numa amostra única; isso prova que instancia, não é
benchmark. Correção futura do harness: stub de memória com `initial` ≥ 40.

Ruído: os runs do baseline são bimodais de novo (maioria 373–467 ms, com
558/629/645/711 ms sob carga concorrente); mediana 418,8 ms bate com os
411,7 ms da rodada da F4. p95 nesta VM mede carga das outras frentes, não o
artefato. Runs crus estão no JSON; nada foi remedido pra "melhorar" número.

## 2. Tabela comparativa

Totais dos artefatos principais (`classes.*` + `index.html` de 3.500 B,
idêntico nos três). Deltas contra o baseline 0.9.2-js.

| Métrica | 0.9.2-js (baseline) | 0.17.1-js | 0.17.1-wasmgc |
|---|---|---|---|
| Artefato principal | `classes.js` | `classes.js` (UMD) | `classes.wasm` |
| Bruto total (B) | 15.363.017 | 13.371.366 (−13,0%) | 11.987.496 (−22,0%) |
| gzip-9 total (B) | 2.437.836 | 2.342.968 (−3,9%) | 4.030.269 (**+65,3%**) |
| brotli-11 total (B) | 1.817.491 | 1.756.142 (−3,4%) | 2.745.140 (**+51,0%**) |
| `classes.*` bruto (B) | 15.359.517 | 13.367.866 | 11.983.996 |
| Build parede (s) + fonte | 95 (citado, não remedido) | 76 (`BUILD_SECONDS=76`, log) | 71 (`BUILD_SECONDS=71`, log) |
| Parse JS / compile Wasm, mediana (ms, n=21) | 418,8 | 373,4 (−10,8%) | 64,5 (compile, não parse) |
| Parse/compile p95 (ms) | 645,4 (ruído) | 424,4 | 82,1 |
| Parse/compile min–max (ms) | 373,3–711,5 | 362,6–495,3 | 59,2–108,4 |
| Instantiate WasmGC | não se aplica | não se aplica | **não medido** (stub do harness falhou; smoke R1 instanciou) |
| Startup/boot no navegador | não medido | não medido | não medido |
| FPS / frame time no navegador | não medido | não medido | não medido |
| Checklist funcional (§4) | não medido | não medido | não medido |
| Navegadores (WasmGC) | — | — | Chrome 119+ / Firefox 120+ / Safari 18.2+ (citado onda 3/F3, não medido aqui) + fallback JS |

Leitura honesta:

- **JS 0.17.1 ganha do baseline em tudo que foi medido**: −13,0% bruto,
  −3,9% gzip-9, −3,4% brotli-11, build 76 s vs 95 s citados (uma amostra
  cada), parse mediano −10,8% (distribuições se sobrepõem; ganho modesto,
  não milagre). É o menor download dos três.
- **WasmGC troca download por compile**: bruto −22,0%, mas gzip-9 +65,3% e
  brotli-11 +51,0% contra o baseline (+72,1%/+56,4% contra o JS 0.17.1).
  Wasm comprime muito pior que JS minificado. Compile mediano de 64,5 ms é
  ~5,8× abaixo do parse do JS 0.17.1 — mas são operações diferentes:
  instantiate, runtime JS (`wasm-gc-runtime.js`, 36.732 B) e boot não estão
  nessa conta.
- **Modelo de break-even (derivado, não medido):** contra o JS 0.17.1, o
  WasmGC baixa 1.687.301 B a mais em gzip-9 e economiza ~309 ms de
  parse→compile (medianas). Se download e compile fossem sequenciais, a
  economia só paga acima de ~5,5 MB/s (~44 Mbit/s) em gzip, ou ~3,2 MB/s
  (~26 Mbit/s) em brotli-11 (988.998 B a mais). Na prática o navegador faz
  streaming compile sobreposto ao download e cache de código muda a conta em
  visitas repetidas — o modelo só mostra que "compila rápido" não apaga
  "baixa 1,7 MB a mais" em conexão lenta. Startup real é o §4 que decide.
- `assets.epk` (10.556.690 B) e `lang/` (8.482.601 B) são compartilhados e
  iguais nos três; não entram na comparação de código, entram no dist (§3.1).

### 2.1 Dist dual, por visitante e offline (números reais)

Componentes medidos: loader dual `kuack-loader.js` 11.107 B (gzip-9 3.952),
runtime `wasm-gc-runtime.js` 36.732 B (gzip-9 8.512), `index.html` 3.500 B,
`assets.epk` 10.556.690 B, `lang/` 8.482.601 B, `favicon.png` 736 B.

| Pacote | Bruto (B) | Observação |
|---|---:|---|
| Dist hospedado **dual** (JS+WasmGC+loader+runtime+epk+lang) | 44.443.228 | disco do host; visitante baixa **um** target só |
| Dist hospedado JS-only 0.17.1 | 32.411.393 | dual custa +12.031.835 B de disco |
| Dist hospedado WasmGC-only (+runtime) | 31.064.255 | **não viável sozinho**: worker singleplayer híbrido relê o `classes.js` |
| Download de código por visitante, JS 0.17.1 (gzip-9) | 2.346.920 | classes+index+loader |
| Download de código por visitante, WasmGC (gzip-9) | 4.042.733 | classes.wasm+index+loader+runtime |
| Offline en_US 0.17.1 (JS-only, gerado) | 27.449.349 | baseline 29.441.000 → −6,8% |
| Offline International 0.17.1 (JS-only, gerado) | 30.472.664 | baseline 32.464.315 → −6,1% |
| Offline dual (modelo: en_US + base64 do `.wasm`) | ~43.428.013 | **não gerado**; base64 = 15.978.664 B; descartado na fase 1 (F3) |

Ressalvas: brotli-11 de loader/runtime não medido (só gzip-9 acima);
singleplayer sob cliente WasmGC baixa também o `classes.js` pro worker
híbrido (+2,34 MB gzip se não estiver em cache) — hoje o worker já re-baixa
o mesmo arquivo, então não é regressão, mas apaga qualquer ilusão de
download menor no WasmGC. Offline segue **JS-only** por desenho: o template
embute `classes.js` como texto e o worker relê o script inline.

## 3. Incompatibilidades encontradas (com erro literal)

| # | Área | Sintoma (erro/log literal) | Causa | Correção / workaround | Status |
|---|---|---|---|---|---|
| 1 | Pin/cli buildtools | `teavm-cli-0.17.1` não existe (404 no Maven) | artefato removido na linha nova | pins 0.9.2→0.17.1, `teavmCli` removido, `teavm-extension-spi/spi-util/apis/bridge` adicionados | resolvido (patch R1) |
| 2 | Bridge `RenderedProblem` | `BuildResult.getProblems()` não é mais `ProblemProvider` | API da bridge mudou | `List<RenderedProblem>`, falha só com `severity == ERROR` (WARNING reporta e não falha — mudança de comportamento declarada) | resolvido (patch R1) |
| 3 | `teavm-core` no runtime classpath | 106 erros `Class org.teavm.runtime.* / org.teavm.classlib.PlatformDetector / ... was not found` (tentativa 1, exit 255) | classes de runtime migraram pra dentro do `teavm-core`, que só estava no classpath do compilador | `teavmCore` adicionado ao fim de `getTeaVMRuntimeClasspath()` (overlap de classes medido = 0) | resolvido (patch R1) |
| 4 | Internos `$rt_*` / `.data` | WasmGC nem instancia: `CompileError: WebAssembly.compileStreaming(): Compiling function #123 failed: call[0] expected type externref, found local.get of type (ref null 50)` | `$rt_createByteArray/Int/Float/ShortArray` + `TeaVMArrayObject.getData()` (4 sites + 12 unwraps, só em `TeaVMUtils.java`) são internos do runtime JS; no JS 0.17.1 o código antigo ainda roda | reescrito com `@JSByRef(optional=true)`: JS = alias zero-copy idêntico ao antigo; WasmGC = **cópia snapshot** (provado em Node) | resolvido (patch F2) |
| 5 | `@JSByRef` puro | 12 erros `Parameter 1 of method ... is marked with @JSByRef, which is not supported in Wasm GC` (exit 2) | só a variante `optional=true` serve no WasmGC; até `Int8Array.fromJavaArray/toJavaArray` da API nova não serve | usar `optional=true` / variantes `copy*` | resolvido (patch F2) |
| 6 | Dual-compat 0.9.2+0.17.1 | javac contra 0.9.2: `cannot find symbol: method optional() location: @interface JSByRef` | elemento `optional` só existe no 0.17.1; sem ele o WasmGC não builda (linha 5) | **impossível** fonte única pros três alvos; patch é 0.17.1-only — upgrade é caminho sem volta no fonte | decisão registrada |
| 7 | `@Async` opt-in | sem erro: risco silencioso | 0.17.1 tem `setAsyncEnabled` (default novo); `@Async` era sempre ligado no 0.9.2 (18 usos em 11 arquivos) | bridge fixa `asyncEnabled=true` por default | resolvido no build; **semântica em runtime não provada** (§4) |
| 8 | `addScripts` âncora do loader | sem crash: scripts extras somem **em silêncio**; 2 testes vermelhos (`test_classes_js_script_tag_is_present`, `test_classes_js_tag_is_still_injected_when_scripts_are_added`) | `CompileLatestClientHeadless.java:544` ancora em `src.equals("classes.js")`, mas o template novo carrega `kuack-loader.js` | trocar âncora e `line.replace` pra `kuack-loader.js` + atualizar o espelho nos testes | **conserto obrigatório na integração** (achado R2) |
| 9 | Worker singleplayer | no WasmGC não há texto de `classes.js` nem `main` global pro blob do worker | bootstrap atual re-baixa o texto do script e anexa `main(["_worker_process_"]);` | fase 1 híbrida: cliente WasmGC + **worker JS** (loader seta `eaglercraftXClientScriptURL`); worker WasmGC é fase 2, não provado | desenhado (F3), **não provado em navegador** |
| 10 | Packaging WasmGC | `dist-wasmgc/index.html` ainda aponta pra `classes.js`; runtime não é emitido no dist | build não copia loader/runtime nem gera index dual | passo de cópia `kuack-loader.js` + `wasm-gc-runtime.js` pra raiz do dist; servir `.wasm` como `application/wasm` | integração (F3) |
| 11 | Offline download | template embute `classes.js` como texto; não existe `classes.js` no target WasmGC | offline é JS por construção | offline desativado com aviso no build WasmGC; offline publicado segue JS-only | resolvido (patch R1/F3) |
| 12 | Suporte de navegador | WasmGC exige Chrome 119+ / Firefox 120+ / Safari 18.2+ (citado onda 3/F3) | feature nova da plataforma | detector síncrono de 15 B (`WebAssembly.validate` de módulo struct) + fallback JS automático com motivo visível; `?target=js\|wasmgc\|auto` | provado em Node 14/14; **engine sem WasmGC real não provada** |
| 13 | API JSO removida/alterada | sem erro de fonte: javac da plataforma contra 0.17.1 = 0 erros (3811 classes) | `on*` retornando `Registration`, `create(ArrayBufferView)` removido, defaults de DOM removidos — nenhum chamador afetado | nenhuma; só quebra binária, irrelevante (recompila tudo) | resolvido por auditoria (F2) |
| 14 | Threads/`synchronized` | sem erro de build | 44 ocorrências na plataforma; WasmGC sem threading segundo release notes citadas | nenhuma ainda | **não provado em runtime** (§4) |

### 3.1 Custo das cópias snapshot: NÃO medido

A correção da linha 4 muda semântica no WasmGC: cada wrap/unwrap de
`byte[]/int[]/float[]/short[]` vira uma cópia do tamanho do array, onde no
JS é alias zero-copy. Auditoria de chamadores (F2): todos consomem/produzem
na hora — rede (`PlatformNetworking`), WebRTC (`PlatformWebRTC`, 5 sites de
envio + 5 de leitura), IPC do worker, IndexedDB/assets, imagem, áudio,
download/blob — então snapshot é **correto** nesses fluxos; o custo é uma
cópia a mais por pacote/asset no WasmGC. **Esse custo não foi medido por
ninguém** (nem microbenchmark de wrap/unwrap por tamanho, nem profile do
caminho de pacotes no navegador). Não estimar: medir antes de declarar
WasmGC padrão, principalmente pacote grande de chunk via DataChannel e
leitura de asset. Risco latente registrado: `castPrimitive*Array`/
`castNative*Buffer` só têm chamadores snapshot-safe hoje (`VFile2`); chamador
futuro que escreva depois do cast esperando alias quebra em silêncio no
WasmGC.

## 4. Checklist de navegador (resumo — detalhe é da frente R3)

Nada abaixo foi executado em navegador neste spike (sem Chromium/GPU nesta
máquina). Rodar o mesmo roteiro nos targets JS 0.17.1 (controle primeiro) e
WasmGC, anotando navegador/versão, GPU, resolução e render distance; frame
time com coletor `kuackBench` + `?profiler=2`, cenário fixo, warmup de 300
frames, coleta de 60–120 s, aba em primeiro plano. O roteiro detalhado
(Worker/WebRTC/IndexedDB por código-fonte) é da frente R3; aqui o resumo que
gateia a decisão:

- [ ] Boot até o menu nos dois targets, console limpo, tempo até o menu
      anotado (é o startup que o Node não mede)
- [ ] Singleplayer: criar mundo, jogar, salvar, fechar e reabrir (worker
      híbrido JS sob cliente WasmGC; IndexedDB persistindo)
- [ ] WebGL/áudio/input: terreno/entidades/GUI sem textura quebrada, som sem
      estalo, WASD/mouse/pointer lock/hotbar
- [ ] Multiplayer/WebSocket e WebRTC/voz (LAN DataChannel + chamada de voz,
      mute, reconexão) — callbacks `@JSFunctor` cruzando a fronteira WasmGC
- [ ] Fallback: navegador sem WasmGC (Safari < 18.2 ou feature desligada)
      cai pro JS com motivo visível; `?target=` e badge conferidos; MIME
      `application/wasm` no host real
- [ ] Frame time coletado JS 0.17.1 × WasmGC no mesmo cenário (JSONs), e
      console sem erros novos contra o baseline 0.9.2

## 5. Critérios de decisão e recomendação

A decisão é do Pato. Recomendação fundamentada nos números acima:

**Upgrade do compilador pra 0.17.1 com JS como target padrão: sim, após o
checklist do JS passar.** O JS novo é menor no fio (−3,9% gzip), builda mais
rápido na amostra (76 s vs 95 s citados), parse mediano menor e offline
−6,8%/−6,1%. O custo é trocar o compilador do jogo inteiro (classlib 8
versões à frente, `@Async` e threads com semântica não provada em runtime) e
aceitar que dual-compat com 0.9.2 é impossível (linha 6): depois do patch
F2, voltar é revert, não flag. Por isso o gate é o checklist §4 no JS
primeiro — regressão semântica não aparece como erro de build.

**WasmGC como padrão automático (`auto`): ainda não.** A favor: compila em
~64 ms no Node, bruto menor, loader+fallback prontos e testados em Node,
suporte Chrome 119+/Firefox 120+/Safari 18.2+ com fallback JS cobrindo o
resto. Contra: +65% de gzip no fio (break-even ~44 Mbit/s no modelo
sequencial), instantiate/boot/FPS não medidos, custo snapshot não medido,
worker singleplayer híbrido (baixa o `classes.js` de qualquer jeito) e
`@Async`/threads não provados em runtime. Caminho: publicar WasmGC como
opt-in (`?target=wasmgc`) junto do upgrade, rodar o checklist + frame time,
e só virar `auto` se, medido no navegador: (a) checklist inteiro passa sem
regressão, (b) tempo até o menu e frame time não são piores que o JS 0.17.1
no mesmo cenário, e (c) fallback em engine sem WasmGC é provado de verdade.

**Esperar (ficar no 0.9.2): só se o checklist reprovar.** Sem reprovação,
esperar mantém download maior, build mais lento e continua bloqueando
WasmGC (que só existe no compilador novo). Se Worker/WebRTC quebrarem sem
workaround limpo, esperar é a decisão certa e os patches ficam guardados
(apply limpo provado).

**Só kernels WASM (sem upgrade): plano B que já existe.** O piloto da onda 3
mediu AO 2,26–2,33× bit-exato atrás de `?wasm=1`, independente do TeaVM.
Se o upgrade travar no checklist, ligar AO nos caminhos quentes com medição
in-game é o ganho barato que não depende desta decisão. Brotli-11 no
hospedado atual também é ganho de download sem trocar nada (decisão de
hospedagem).

## 6. O que este spike não prova

- Boot, startup, FPS/frame time e comportamento em Safari/Firefox/celular
  reais: só o navegador (§4). Node não é boot.
- Instantiate WasmGC cronometrado (stub do harness falhou; smoke provou que
  instancia, sem benchmark) e custo das cópias snapshot (§3.1).
- Semântica de `@Async`, threads/`synchronized` e classlib nova em runtime;
  regressões raras fora do roteiro do checklist.
- Worker WasmGC (fase 2), WebGPU (piloto separado da onda 3, sem GPU aqui) e
  tempo de build como benchmark (uma amostra por target, VM compartilhada).

## 6. Smoke/startup headless e bloqueantes novos (integração, 2027-01-02)

Mesmo harness/stubs pros três targets, `main([])` de verdade em Node,
janela de 25 s, input sintético declarado (não é FPS nem render real):

- **JS 0.17.1 boota até o loop de render do menu**, mesmo estágio do
  baseline 0.9.2: assets.epk descomprimido (3.901 resources),
  `Platform initialization complete`, atlas 512×512, 532 iterações rAF /
  134.061 chamadas GL stub (baseline: 514 / 129.373). Require mediana
  983 ms (n=11), ~1,9× o require do 0.9.2 (511 ms) apesar do arquivo
  menor — parse é mais rápido, execução do módulo é mais lenta; tempo
  até o menu em navegador segue não medido.
- **Bloqueante corrigido — `Context is not defined`:** o
  `AudioContext.create()` do jso-apis 0.17.1 emite `return new Context();`
  sem definir `Context` (0.9.2 definia); quebra em navegador também.
  Correção integrada: `PlatformAudio.createAudioContext()` com `@JSBody`
  próprio, usado também pelo `PlatformVoiceClient`. Builds JS e WasmGC
  revalidados exit 0 após a correção.
- **Bloqueante aberto — WasmGC e `@Async`:** o WasmGC morre síncrono na
  primeira suspensão `@Async` (`asyncRequestAnimationFrame` em
  `PlatformInput.initHooks`, antes de WebGL/assets) com
  `RangeError: Maximum call stack size exceeded` (recursão infinita;
  reproduz com rAF assíncrono e síncrono; mesmo código suspende/retoma
  normal nos dois JS). Causa raiz não provada — confirmar no navegador:
  se passar lá, era Node/stub. Enquanto isso o loader mantém `auto` em
  JS e WasmGC só via `?target=wasmgc` (opt-in experimental).
- **Worker:** simulação 13/13 (resolução de fonte híbrida, blob
  bootstrap, IPC snapshot) e o worker JS 0.17.1 sobe o servidor
  integrado headless (start packet, IndexedDB stub, 6 pacotes IPC).
  WebRTC/voz: sem evidência headless; checklist completo no relatório
  da frente de smoke, JS controle primeiro.
