# Dual-target packaging: JS + WasmGC no mesmo dist (spike TeaVM 0.17.1, F3)

Desenho e protótipo do packaging dual. Loader: `buildtools/kuack-loader.js`
(copiar pra raiz do `dist/` junto do `index.html`; idem o runtime e o wasm).
Contexto: `docs/perf/WASM_FEASIBILITY.md` §5. Nenhum FPS é afirmado aqui.

## Layout do dist

```
index.html            (opts + KuackLoader.launch())
kuack-loader.js       loader clássico, sem build (11.107 B, gzip-9 3.952 B)
classes.js            target JAVASCRIPT (fallback: Safari < 18.2)
classes.wasm          target WEBASSEMBLY_GC (tamanho: medir na integração)
wasm-gc-runtime.js    runtime TeaVM 0.17.1, módulo ES, exporta load()
                      (36.732 B / gzip-9 8.512 B no experimento wasm-exp)
assets.epk, lang/, favicon.png   inalterados, compartilhados
```

O visitante baixa **um** target só: a decisão é síncrona (probe de 15 B)
antes de qualquer fetch do jogo. Não usar `<link rel=preload>` pros dois.

## Fluxo

```
index.html
  window.eaglercraftXOpts = {...}        (inalterado)
  KuackLoader.launch()
    requested = ?target=js|wasmgc|auto   (query > localStorage kuack.target)
                (?wasm=1 já é o toggle dos kernels, não reutilizar)
    gc = WebAssembly.validate(probe struct)   // wasm-feature-detect
    |
    +-- js -----> <script src=classes.js> -> main()
    |             window.eaglercraftXClientScriptElement = <script>
    |
    +-- wasmgc -> import(wasm-gc-runtime.js).load(classes.wasm)
                  -> exports.main([])
                  window.eaglercraftXClientScriptURL = <abs classes.js>
                  falha antes do main -> fallback JS automático
    |
    window.__KUACK_TARGET__ = {target, reason, requested, wasmGC}
    + console.info + badge visível no canto (target + motivo)
```

Motivos (`reason`): `auto-wasmgc`, `auto-no-wasmgc`, `override-js`,
`override-wasmgc`, `override-wasmgc-unsupported-fallback` (forçado sem
suporte: cai pra JS, nunca tela morta), `wasm-load-failed-fallback`
(com `detail`). Se `main()` lança, **não** há fallback: o jogo já começou
e o guard `__isEaglerX188Running` bloquearia um segundo start.

Streaming: `load(url)` usa `compileStreaming`, que exige
`Content-Type: application/wasm`. Se falhar (MIME errado), o loader tenta
uma vez com bytes (`fetch` + `load(arrayBuffer)`, caminho suportado pelo
runtime) antes de cair pro JS. Conferir o MIME do host na integração.

## Opts glue (34 @JSBody)

Sem mudança. A página continua setando `window.eaglercraftXOpts` antes do
launch; no JS o glue lê a global direto, no WasmGC o runtime resolve
globais preguiçosamente via `new Function("return " + name)`, então o
mesmo objeto chega nos dois targets. Provado em Node com o artefato real
do experimento (`jso-gc.wasm` lendo `window.innerWidth` pelo loader);
o objeto de opts em si só o navegador + jogo compilado provam.

## Worker do singleplayer: híbrido

Hoje (`ClientPlatformSingleplayer.java`): o servidor integrado re-baixa o
**texto** do `classes.js`, monta `Blob([texto, main(["_worker_process_"])])`
e cria um worker clássico. Não existe texto equivalente no WasmGC.

- **Fase 1 (este patch): híbrido.** Cliente WasmGC + worker JS. O loader
  seta `window.eaglercraftXClientScriptURL` pra URL absoluta do
  `classes.js` (primeira fonte que `loadIntegratedServerSource()` tenta),
  então zero mudança Java. IPC é `postMessage({ch, dat: ArrayBuffer})`,
  agnóstico de target. Custo: ao abrir singleplayer, o worker baixa o
  `classes.js` (15,4 MB crus; cache HTTP ajuda) — hoje ele já re-baixa o
  mesmo arquivo, então não é regressão, é o comportamento atual.
  No modo JS o loader seta `eaglercraftXClientScriptElement` pro elemento
  `<script>` injetado; sem isso o `tryResolveClassesSource()` resolveria
  a stack pra `kuack-loader.js` e quebraria o worker.
- **Fase 2 (fora deste patch, F2): worker WasmGC.** Exige worker de módulo
  (`new Worker(url, {type:"module"})` com blob que importa o runtime e
  chama `exports.main(["_worker_process_"])`), mudança no
  `ClientPlatformSingleplayer`/`Worker.create`, e provar: import dinâmico
  de URL https a partir de blob worker, registro tardio do `onmessage`
  do `WorkerMain.getStartArgs()` (@Async) e IndexedDB/IPC no WasmGC.

## Offline single-file: só JS

Inalterado, por desenho. Números com base declarada (baseline medido:
`classes.js` 15.359.517 B, offline en_US 29.441.000 B, runtime 36.732 B;
tamanho do `classes.wasm` do jogo ainda não medido — cenários):

| Cenário wasm | dual offline (JS+wasm b64) | wasm-only offline |
|---|---:|---:|
| 0,50× classes.js | ~39,7 MB | ~24,4 MB |
| 0,75× classes.js | ~44,8 MB | ~29,5 MB |
| 1,00× classes.js | ~50,0 MB | ~34,6 MB |

Dual offline infla 35–70% pra servir um target que metade dos navegadores
não roda; wasm-only quebra Safari < 18.2 e o worker (que relê o texto do
script inline). Tecnicamente o runtime aceita bytes
(`load(arrayBuffer)`), então base64 é possível — mas a recomendação é
offline só-JS e dual só no dist hospedado.

## Integração (coordenador/F1)

1. Build gera os dois targets + copia `kuack-loader.js` e
   `wasm-gc-runtime.js` pra raiz do dist (passo de cópia no buildtools/CI;
   este patch não toca a bridge Java).
2. Se o target JS 0.17.1 sair como módulo ES (decisão da F1,
   `setJsModuleType`), o caminho JS do loader troca `<script>`+`window.main`
   por `import()` — único ponto de adaptação.
3. Servir `.wasm` como `application/wasm`; conferir com `curl -I`.
4. Cache: `classes.js`/`classes.wasm` com hash ou `immutable` só com nome
   versionado; o worker híbrido re-baixa o `classes.js`.


## Update (integration, 2027-01-02)

`auto` currently resolves to **JS** (`auto-js-wasmgc-optin`): the WasmGC
build compiles and instantiates, but headless boot dies on the first
`@Async` suspension (`RangeError: Maximum call stack size exceeded`,
see TEAVM_UPGRADE_SPIKE.md). WasmGC stays opt-in via `?target=wasmgc`
until that blocker and the browser checklist pass. The headless compiler
copies `kuack-loader.js` + `wasm-gc-runtime.js` (vendored from
teavm-core 0.17.1) into the output directory and anchors `addScripts`
injection on the loader tag as well as `classes.js`.
