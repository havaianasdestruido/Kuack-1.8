# Auditoria build/bundle/WASM (Frente 4)

Snapshot medido com `python3 perfbench/audit_bundle.py --out docs/perf/bundle-audit.json`
(somente leitura; outras frentes editando ao mesmo tempo podem mover os números
em poucos KB — o JSON é a fonte, este texto é a leitura dele). Nenhum build
TeaVM completo foi rodado nesta frente.

## WASM: dá pra compilar o jogo inteiro hoje? Não, sem trabalho novo

Evidência concreta no repo:

| Fato | Onde |
|---|---|
| TeaVM pinado em **0.9.2** (core/cli/tooling/platform/classlib/interop/jso/…) | `buildtools/src/main/java/net/lax1dude/eaglercraft/v1_8/buildtools/gui/TeaVMBinaries.java:45-70`; `buildtools/teavm-bridge/build.gradle` (`teavm-cli:0.9.2`, `teavm-tooling:0.9.2`) |
| Target **fixo em JAVASCRIPT**, sem opção no mapa de opções | `buildtools/teavm-bridge/.../TeaVMBridgeImpl.java`: `buildStrategy.setTargetType(TeaVMTargetType.JAVASCRIPT);` |
| Headless só expõe `minifying`/`optimizationLevel`/`assertionsRemoved` | `CompileLatestClientHeadless.java:127-128,198-206` |
| Jars do TeaVM **não estão no repo** (baixados do Maven na hora do build); `/tmp/teavm-jars` ausente nesta máquina | `TeaVMBinaries.java` (download), `perfbench/teavm/fetch_teavm_jars.py` |
| A plataforma web depende de JSO: **39 arquivos** importam `org.teavm.jso`, **188 `@JSBody` em 24 arquivos** | `grep -r '@JSBody' sources/teavm/java \| wc -l` |
| PoC WASM isolado existe e é só um kernel (gamma), não o jogo | `perfbench/wasm/` (`math.wat` gerado, `run_wasm.js`); conclusão prévia em `perfbench/CROSS_RUNTIME.md:100,135-142` |

O que **não** dá pra afirmar daqui: se o enum `TeaVMTargetType` do jar 0.9.2
tem um valor `WEBASSEMBLY` utilizável — o jar não está no repo nem na máquina,
então a API não é inspecionável sem baixar. O que falta, em ordem:

1. Baixar os jars 0.9.2 e inspecionar `TeaVMTargetType`/`BuildStrategy`
   (o WASM clássico do TeaVM dessa geração não tem o interop JSO que os
   188 `@JSBody` usam — `CROSS_RUNTIME.md:100` já registrou isso).
2. Se for WASM-GC (TeaVM mais novo): upgrade de TeaVM + reescrever a camada
   `sources/teavm/java` (39 arquivos) para o novo interop + validar
   WebGL/WebRTC/áudio. É projeto, não flag.
3. Alternativa viável hoje, já provada no PoC: kernels isolados em WASM com
   fronteira grossa (batch), como `perfbench/wasm/run_wasm.js` mede.

## Build atual

- `optimizationLevel=ADVANCED` (default, configurável) + `minifying=true`:
  `CompileLatestClientGUI.java:297-298`, `CompileLatestClientHeadless.java:127-128`.
- Source map gerado: GUI força `generateSourceMaps=true`
  (`CompileLatestClientGUI.java:300`); headless tem flag própria
  (`CompileLatestClientHeadless.java:441`). **Não publicar `classes.js.map`
  junto do cliente** se o objetivo é bundle menor/privado — conferir o que o
  deploy atual serve (não verificável daqui, sem `classes.js` no repo).
- `assertionsRemoved` existe e é opt-in (default `false`): ligar remove
  `assert` e os caminhos de `AssertionError` do JS gerado. Ganho não medido
  nesta frente (exige build completo, serializado pelo coordenador).

## Tamanhos (snapshot, bytes)

| Árvore | Bytes | Arquivos | Observação |
|---|---:|---:|---|
| `sources/main` | 17.799.821 | 2.463 | fonte Java do jogo |
| `sources/teavm` | 409.586 | 43 | camada web/JSO |
| `sources/lwjgl` | 311.318 | 38 | camada desktop |
| `sources/resources` | 9.020.759 | 3.901 | assets (detalhe abaixo) |
| `sources/setup` | 87.634.816 | 155 | template de workspace; `.so` 36,3 MB + `.dll` 34,8 MB (WebRTC/GLES desktop) — não vai pro cliente web |
| `buildtools` | 12.314.410 | 77 | 11,9 MB são jars; maior: `eclipse-formatter.jar` 9.341.451 B |
| `perfbench` | ~16,7 MB | ~4.540 | dev-only, inclui build/ gerado |
| `gateway` | 2.060.341 | 174 | servidor |

Assets (`sources/resources`, 9.020.759 B): `.ogg` 3.796.485 B (537 arquivos,
42%), `.png` 1.696.234 B (1.105), `.zip` 1.254.365 B (4), `.json` 1.040.189 B
(1.938), `.bmp` 452.289 B (8). Por pasta: `minecraft/sounds` 3.796.485 B,
`minecraft/textures` 1.576.455 B, `eagler/glsl` 801.900 B,
`minecraft/models` 748.078 B, `eagler/resourcepacks` 730.468 B
(`Nitro 8x [v1.01] by Fryne.zip` 723.569 B + `Xray_1.8.zip` ~6,8 KB),
`minecraft/blockstates` 253.584 B, `minecraft/lang` ~209,5 KB (só `en_US`).

## Compressão de amostras (gzip-9 / brotli-11, comando reproduzível)

`python3 perfbench/audit_bundle.py` (brotli via módulo Python; sem binário
`brotli` na máquina). Amostras determinísticas, bytes → gzip / brotli:

| Amostra | Bytes | gzip-9 | brotli-11 |
|---|---:|---:|---:|
| `en_US.lang` | 209.505 | 51.785 | 43.875 |
| `Nitro 8x….zip` (resource pack) | 723.569 | 571.092 | 553.786 |
| `eagler_moon.bmp` | 349.570 | 206.053 | 157.563 |
| `relay_download.zip` | 267.938 | 267.669 | 267.943 |
| `plugin_download.zip` | 255.959 | 255.999 | 255.964 |
| `Minecraft.java` (referência de texto) | 96.728 | 22.104 | 18.887 |
| `sounds.json` (maior JSON) | 37.731 | 3.790 | 3.222 |
| `drought.png` (maior PNG) | 26.385 | 26.413 | 26.389 |
| `end.ogg` (maior OGG) | 57.333 | 56.255 | 55.864 |

Leitura: texto/JSON comprime 4–12× (servir `classes.js`/EPK com brotli no
HTTP vale muito; o ganho exato no `classes.js` real não foi medido — não há
artefato no repo). PNG/OGG/ZIP já comprimidos: gzip/brotli por cima não ganha
nada (até perde). BMP é o desperdício claro: 452.289 B em 8 arquivos.

## Duplicados e candidatos a dead asset (listar, não deletar)

- **Duplicados exatos (sha256, ≥1 KiB) em `sources/resources`: 0 grupos.**
- Javadoc de dependência de build em `buildtools/deps/` (build não precisa
  em runtime): `commons-io-2.11.0-javadoc.jar` 1.268.433 B,
  `java-diff-utils-4.11-javadoc.jar` 223.503 B, `json-20220320-javadoc.jar`
  ~172 KB, `commons-csv-1.9.0-javadoc.jar` ~105 KB → ~1,77 MB de repo.
- 8 BMPs em `assets/eagler/glsl/**` somando 452.289 B (converter pra PNG ou
  deixar o EPK comprimir; confirmar quem carrega `.bmp` antes).
- `Xray_1.8.zip` (~6,8 KB) embarcado nos resource packs do cliente:
  confirmar se é intencional.
- `sources/setup` (87,6 MB) é template desktop, não bundle web — peso de
  clone, não de download do jogador. Separar em repo/release própria é
  decisão do Pato, não otimização de runtime.
