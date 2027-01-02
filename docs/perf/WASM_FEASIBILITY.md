# Viabilidade WASM do jogo inteiro (onda 3, frente 1)

Pedido: "full webassembly + webgpu port of the game, so it becomes faster,
make benchmarks too". Este documento é a prova de viabilidade, com
experimento rodado, não opinião. Medido em 2027-01-01 nesta máquina
(Node v24.22.1 / V8 13.6, Temurin 17.0.21.1). Experimento isolado fora do
repo: `~/workspace/kuack-1.8-opt/wasm-exp/`. Nenhuma build TeaVM completa
do jogo foi rodada nesta frente; a versão pinada no repo não foi tocada.

## Decisão em uma frase

**Com o TeaVM pinado (0.9.2) o port inteiro é inviável** — o target WASM
clássico existe mas rejeita `@JSBody`/JSO, que é exatamente a camada de
plataforma do jogo (190 `@JSBody`, 39 arquivos). **Com upgrade do TeaVM
para 0.17.1 (WasmGC) o port é viável e o JSO continua funcionando** —
provado em programa mínimo compilado e executado. O upgrade é a escolha
que precisa do Pato; os números estão abaixo. WebGPU entra de graça nesse
upgrade: o `teavm-jso-apis` 0.17.1 traz 101 classes em
`org.teavm.jso.webgpu` (API adicionada no TeaVM 0.16).

## 1. O que os jars reais dizem

### TeaVM 0.9.2 (pinado, jars em `~/workspace/kuack-1.8-opt/maven/`)

`javap org.teavm.tooling.TeaVMTargetType` no `teavm-tooling-0.9.2.jar`:

```
JAVASCRIPT, WEBASSEMBLY, WEBASSEMBLY_WASI, C
```

- `BuildStrategy.setTargetType(...)` expõe o target; a bridge do projeto
  fixa `JAVASCRIPT` (`TeaVMBridgeImpl.java:89`) e o mapa de opções não tem
  como mudar isso.
- `teavm-core-0.9.2.jar` tem 391 classes em `org/teavm/backend/wasm/`
  (WASM clássico, memória linear, GC próprio) e **zero** classes WasmGC.
  `WasmBinaryVersion` só tem `V_0x1`.
- `teavm-cli-0.9.2.jar` não tem `Main-Class` no manifest
  (`java -jar` → "no main manifest attribute"); quem dirige é a bridge
  via `InProcessBuildStrategy`.

### TeaVM 0.17.1 (baixado via curl do Maven Central, só no experimento)

`TeaVMTargetType` virou `JAVASCRIPT, WEBASSEMBLY_GC, C` — o WASM clássico
**foi removido**. Mudanças de API que quebram a bridge atual, medidas
compilando `TeaVMBridgeImpl.java` contra os jars 0.17.1: **1 erro**
(`BuildResult.getProblems()` agora retorna `List<RenderedProblem>`, não
`ProblemProvider`). Além disso, em runtime o target JS novo exige
`setJsModuleType(...)` (sem isso: NPE em `JSModuleType.ordinal()`,
reproduzido) e há artefatos novos obrigatórios no classpath
(`teavm-extension-spi` etc. — sem eles: `NoClassDefFoundError:
ResourceTransformerEnvironment`, reproduzido). Os 78 imports
`org.teavm.*` usados em `sources/` **todos existem** nos jars 0.17.1
(conferido por `jar tf` + `comm`; única "ausência" é o wildcard
`org.teavm.jso.webaudio.*`).

## 2. Experimento mínimo (prova, com exit codes)

Driver próprio dirigindo `InProcessBuildStrategy` (mesma API da bridge),
`ADVANCED`, obfuscado. Três programas: `Plain` (loop com `long`+`double`),
`Plain2` (loop `float[]`+`Math.sqrt`, mais parecido com o jogo) e `Jso`
(`@JSBody` chamando `Math.sqrt(x) + window.innerWidth` + `Window.current()`).

### 0.9.2

| Build | Exit | Resultado |
|---|---|---|
| `WEBASSEMBLY exp.Plain` | 0 | `plain.wasm` 151.294 B + runtime JS 8.317 B |
| `JAVASCRIPT exp.Plain` | 0 | `plain.js` 78.573 B |
| `WEBASSEMBLY exp.Jso` | **2** | 2× `ERROR Method {{m0}} is native but has no {{c1}} annotation on it` |
| `JAVASCRIPT exp.Jso` | 0 | `jso.js` 81.554 B |

O artefato `jso.wasm` até é emitido (150.052 B) mas **não instancia** no
Node: `TypeError: WebAssembly.instantiate(): Import #0 "": module is not
an object or function` (exit 1). Ou seja: no 0.9.2, `@JSBody` no target
WASM não é ignorado silenciosamente — é erro de build e módulo quebrado.
É a parede: os 190 `@JSBody` do jogo não passam.

`Plain` WASM roda correto no Node via runtime gerado
(`TeaVM.wasm.load`): saída idêntica à do JS
(`acc=4738348212126306304 d=1.215812978288369E8`), load+instantiate
≈4,4 ms.

### 0.17.1 (WasmGC)

| Build | Exit | Resultado |
|---|---|---|
| `WEBASSEMBLY_GC exp.Jso` | 0 | `jso-gc.wasm` 25.051 B (gzip-9 16.613) |
| `WEBASSEMBLY_GC exp.Plain2` | 0 | `plain2-gc.wasm` 28.324 B (gzip-9 18.459) |
| `JAVASCRIPT exp.*` sem `setJsModuleType` | 3 | NPE reproduzido (ver §1) |

`Jso` WasmGC **executa** no Node com o runtime oficial
(`wasm-gc-module-runtime.js` extraído do jar): `JSO v=1292.0 w=true`
(= √144 + innerWidth 1280 do shim). `@JSBody` e JSO funcionam no WasmGC.
`Plain2` WasmGC saída idêntica à do WASM clássico
(`acc=7705 d=2.6008078022350037E8`); o JS difere no último dígito
(`acc=7874`, semântica float sem `fround`, já conhecida).

### Tamanhos e tempo (mesmo programa, Node, 5 warmup + 20 runs)

| Programa | Artefato | Bytes | gzip-9 | main min | main mediana |
|---|---|---:|---:|---:|---:|
| Plain (long) | JS 0.9.2 | 78.573 | 26.210 | 23,4 ms | 87,1 ms |
| Plain (long) | WASM clássico 0.9.2 | 151.294 + 8.317 rt | 38.574 + 2.290 | **2,7 ms** | 2,9 ms |
| Plain2 (float) | JS 0.9.2 | 82.909 | 27.905 | 22,7 ms | 72,9 ms |
| Plain2 (float) | WASM clássico 0.9.2 | 167.202 + 8.317 rt | 41.872 + 2.291 | 21,3 ms | 71,3 ms |
| Plain2 (float) | **WasmGC 0.17.1** | **28.324** + runtime 36.732 | **18.459** | 21,9 ms | **23,1 ms** |

Leitura honesta:

- **Loop float/int: paridade** entre JS, WASM clássico e WasmGC no mínimo
  (~22 ms). WASM não é mágica pra esse perfil; o V8 já JITa bem.
- **`long` é o caso dramático**: no JS do TeaVM 0.9.2 é emulado
  (min 23,4 ms vs 2,7 ms do WASM, ~8,7×). O jogo usa `long` em tempo,
  seeds, hashing, posições empacotadas — quanto isso pesa no frame real
  é **não provado** (exige o jogo compilado).
- **Mediana do JS e do WASM clássico sofre pausas** (72–87 ms vs min
  ~23 ms; GC/alocação por run). O WasmGC ficou estável (mediana 23,1 ms,
  p90 28,5 ms) — GC do engine em vez de GC emulado. É um sinal, não uma
  promessa pro jogo.
- **Tamanho**: o WasmGC 0.17.1 é ~6× menor que o WASM clássico e menor
  que o JS no mesmo programa (novo codegen da 0.17, segundo as release
  notes). Extrapolar pro jogo (hoje `classes.js` 15.359.517 B, gzip
  2.487.900) seria chute: programa mínimo é dominado por classlib.
  **Tamanho do jogo em WasmGC: não provado** — é a primeira medição da
  fase 1 do plano.
- Máquina compartilhada com outras frentes (load ~1,6): mínimos são o
  número confiável; medianas têm ruído de contenção além das pausas.

## 3. Inventário dos 190 @JSBody

Script reproduzível: `perfbench/wasm-feasibility/inventory_jsbody.py` →
`docs/perf/wasm-jsbody-inventory.json`. Confirmado: **190 `@JSBody` em 24
arquivos**, **39 arquivos importam `org.teavm.jso`**, 37.893 chars de JS
embutido, 17 interfaces `extends JSObject`, 15 `@JSFunctor`. Zero
`@JSBody` em `sources/main` — a camada de plataforma é o único lugar.

| Categoria | N | Quebra no WasmGC 0.17.1? | Esforço |
|---|---:|---|---|
| dom-window-document | 35 | Não — JSO DOM igual | validar |
| opts-config-glue | 34 | Não — mas lê globais da página; loader novo muda o bootstrap | médio (bootstrap) |
| webrtc-voice | 32 | Não em tese — callbacks/`JSFunctor` precisam teste real | alto (teste) |
| input-pointer-keyboard-touch | 27 | Não em tese | médio (teste) |
| timers-raf-worker | 15 | Worker do singleplayer é o risco: módulo WasmGC dentro de Web Worker + `postMessage` | alto |
| webgl-canvas | 11 | Não — e WebGPU JSO existe na 0.17.1 | médio |
| file-blob-download-upload | 11 | Não em tese | baixo |
| storage-indexeddb | 11 | Não em tese; buffers NIO↔typed array mudaram na 0.12 (`@JSByRef optional`) | médio |
| network-websocket-http | 5 | Não em tese | baixo |
| teavm-js-runtime-internals | 4 | **Sim, quase certo**: `$rt_createByteArray` etc. são internos do runtime JS 0.9.2 (`TeaVMUtils.wrap*Array0`) | médio (reescrever com API nova) |
| media-recording | 3 | Não em tese | baixo |
| analytics-telemetry | 2 | Não | baixo |

Além dos `@JSBody`, a superfície JSO por pacote (imports): dom.events 30,
JSObject 25, dom.html 20, typedarrays 19+, webgl 17, browser 13,
webaudio 12+, indexeddb 12, websocket 3, ajax 3, workers 1.
`PlatformOpenGL.java` (608 linhas) e `PlatformAudio.java` (373) usam
interfaces JSO, não `@JSBody` — portam junto com o JSO, mas são os
caminhos quentes de verdade (draw calls, buffers): o custo de cruzar a
fronteira WasmGC↔JS por chamada é o risco de performance central e está
**não provado** sem compilar o jogo. A release 0.12 do TeaVM diz que
buffers diretos NIO passam pra JS sem cópia via memória WASM — relevante
pra upload de vértices, mas é afirmação do upstream, não medição nossa.

Top arquivos: `ClientMain.java` 39, `JSEaglercraftXOptsRoot.java` 25,
`PlatformWebRTC.java` 21, `PlatformInput.java` 20, `PlatformRuntime.java`
16. Os 5 primeiros são 121/190 (64%).

## 4. Rotas comparadas

| Rota | O que é | Prova nossa | Custo/licença | Risco principal |
|---|---|---|---|---|
| **A. Ficar no JS 0.9.2 + kernels WASM** (frente 2) | Jogo em JS, hotspots isolados em WASM de fronteira grossa | PoC gamma anterior + paridade float medida aqui | Zero | Ganho limitado aos kernels; `long` continua emulado |
| **B. Upgrade TeaVM 0.17.1 → WasmGC** | Mesmo código, target novo, JSO mantido, WebGPU JSO disponível | JSO+`@JSBody` compila e roda; bridge quebra em 1 erro + `setJsModuleType` + artefatos novos | Open source (Apache-2.0), sem custo | Classlib 8 versões à frente: regressões semânticas no jogo inteiro; fronteira GL/áudio; Worker singleplayer; Safari ≥18.2 |
| **C. WASM clássico 0.9.2** | Target que já existe no pinado | **Inviável provado**: `@JSBody` = erro + módulo não instancia | — | Exigiria reescrever os 190 `@JSBody` + 39 arquivos JSO como imports manuais |
| **D. CheerpJ** | JVM OpenJDK inteira em WASM, JIT pra JS, roda jar sem recompilar | Nenhuma (não testado aqui) | Proprietário: Community grátis com atribuição e **só via CDN deles** (self-host = licença comercial); Small Business £100/dev/mês (página de preços, acessada 2027-01-01) | O jogo web é TeaVM/JSO, não um jar desktop pronto; exigiria ressuscitar o caminho LWJGL desktop; download de um JDK inteiro; performance **não provada** por fonte independente |

Fontes (acessadas 2027-01-01): release notes TeaVM 0.12 (WasmGC em
paridade com JS, exceto threading; buffers NIO sem cópia), 0.16 (WebGPU
JSO), 0.17 (novo codegen WasmGC menor/mais rápido; async opt-in) —
teavm.org; getting-started 0.17.1 — teavm.org; preços/licença CheerpJ —
cheerpj.com/licensing; CheerpJ 4.3 (JVM WASM, JIT→JS, Browsercraft como
stress test) — labs.leaningtech.com. Suporte WasmGC: Chrome 119,
Firefox 120, Safari 18.2 (dez/2024) — baseline atual, mas Safari/iOS
antigo fica de fora, então JS continua como fallback.

## 5. Plano em fases (se o Pato aprovar a rota B)

1. **Spike de medição (sem trocar o pinado no repo)**: compilar o jogo
   com TeaVM 0.17.1 nos dois targets (JS primeiro, como controle de
   regressão da classlib; depois WasmGC) em worktree isolado. Medir:
   tamanho/gzip do artefato, tempo de build, se instancia, erros de
   link. Esforço: dias. Risco: médio (classlib nova pode quebrar
   semântica em silêncio — por isso o controle JS primeiro).
2. **Bootstrap + plataforma**: loader novo (`TeaVM.wasmGC.load`), opts
   glue (34), `$rt_create*` (4), Worker do singleplayer (15 timers/worker).
   Esforço: 1–2 semanas. Risco: alto no Worker.
3. **Validação funcional**: WebGL, áudio, WebRTC/voz, IndexedDB, input —
   na ordem das categorias. Esforço: 1–3 semanas de teste/correção.
   Risco: alto em WebRTC (callbacks) e áudio (latência de fronteira).
4. **Benchmark de frame real** JS 0.9.2 vs JS 0.17.1 vs WasmGC 0.17.1
   (mesma cena, frametime p50/p95) e só então decidir o default, mantendo
   JS como fallback pra Safari <18.2. WebGPU é fase separada depois
   disso (a API JSO já vem no upgrade).

Sem a fase 1, qualquer número de "o jogo fica X% mais rápido / Y MB
menor" é invenção. O que está provado hoje: a parede do 0.9.2, a
viabilidade do JSO no WasmGC 0.17.1, paridade em loop float, ~8,7× em
loop `long`, artefato mínimo menor e mediana mais estável.

## 6. Escolha que precisa do Pato

Aprovar ou não o **upgrade do TeaVM 0.9.2 → 0.17.1** como spike isolado
(fase 1), sabendo que: é o único caminho pra WASM do jogo inteiro (rota C
morta, provado), traz WebGPU JSO junto, custa dias de spike antes de
qualquer promessa, e o ganho de frame é **não provado** — pode ser
paridade com JS melhorando só startup/tamanho/`long`/pausas de GC. A
alternativa sem upgrade é a rota A (kernels), já em execução na frente 2.
