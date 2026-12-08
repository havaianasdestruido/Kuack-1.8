# my personal goal with this fork

everything that is **bold** is a prority.


- [x] **add [SodiumMC](https://github.com/CaffeineMC/sodium) baked-in with the game**
- [x] **add [Distant Horizons](https://gitlab.com/distant-horizons-team/distant-horizons) baked-in with the game** (native renderer port with the mod's config menus, submenus and presets; see README "Distant Horizons port"; the config screen also has an "About..." page explaining how the renderer works, translated into every shipped language)
- [ ] port those mods:
- - [ ] **[ItemZoom](https://github.com/mezz/ItemZoom)**
- - [ ] **[Mandala's GUI](https://www.curseforge.com/minecraft/texture-packs/mandalas-gui-dark-mode)** (_MUST be toggleable, on by default_)
- - [ ] **[Sophisticated Item Actions](https://www.curseforge.com/minecraft/mc-mods/sophisticated-item-actions)**
- - [ ] **[Mouse Tweaks](https://github.com/YaLTeR/MouseTweaks)**
- - [ ] **[AppleSkin](https://github.com/squeek502/AppleSkin)**
- - [ ] **[Jade](https://github.com/Snownee/Jade)**
- - [ ] **[Clumps](https://github.com/jaredlll08/Clumps)**
- - [ ] **[LagAssist](https://github.com/luneflu/LagAssist)**
- - [ ] **[Chunky](https://github.com/pop4959/Chunky)**
- - [ ] **[ChunkSpawnerLimiter](https://github.com/sarhatabaot/ChunkSpawnerLimiter)**
- - [ ] **[FerriteCore](https://github.com/malte0811/FerriteCore)**
- - [x] **Entity Culling** — oclusão nativa de entidades e blocos especiais totalmente escondidos atrás de blocos, com orçamento de CPU, consultas apenas em chunks carregados, opções persistentes e tela em Configurações de Vídeo (veja README, “Entity Culling port”).
- - [ ] **ImmediatelyFast** — reduzir custo de renderização de coisas como HUD, partículas e elementos da interface. Combina bem com os limites de CPU e WebGL do navegador.
- - [ ] **FerriteCore** — diminuir o uso de memória, especialmente com muitos blocos, entidades e dados de chunks. A ideia é mais útil que um port literal, porque o cliente tem uma arquitetura própria.
- - [ ] **More Culling** — ampliar o culling para folhas, blocos e elementos visuais que não precisam ser desenhados. Pode complementar o trabalho do Sodium.
- - [ ] **Lithium** — otimizar lógica de jogo, como ticks de entidades e blocos. Tem valor, mas eu deixaria depois das otimizações de renderização, porque é mais fácil introduzir diferenças de comportamento.
- - [x] **Xaero’s Minimap** — port nativo integrado ao cliente com mapa de superfície e cavernas, radar de entidades com predefinições (somente jogadores, jogadores + mobs hostis e todas as entidades), waypoints (persistência TSV, compartilhamento no chat, fair-play de servidor), telas de configuração e página "About..." traduzidas em português (pt_BR) e em todos os 74 idiomas do jogo (veja README "Xaero's Minimap port").
- - [ ] **ReplayMod** — interessante, porém provavelmente o mais trabalhoso: gravação/reprodução de pacotes, câmera e armazenamento.
- [ ] compile to WASM instead of JS, since it's way faster and TeaVM supports it natively.
- [ ] **add [in-game music](https://bafybeiayojww5jfyzvlmtuk7l5ufkt7nlfto7mhwmzf2vs4bvsjd5ouiuq.ipfs.nftstorage.link/?filename=Music_For_Eaglercraft.zip)**
- [x] **add new config "performance presets" where the user can change between presets made for ultra low-end devices up to high-end devices**
- - [x] Toaster preset mode
  - [x] Arduino Uno R3 preset mode
  - [x] Abacus preset mode
  - [x] Bacteria preset mode 
- [x] (better) mobile support
- - [x] Joysticks, better fullscreen support, etc.
    - [x] full gamepad support with Legacy Console / Xbox / PlayStation / Nintendo Switch presets and look/deadzone toggles (browser runtime; see README "Gamepad Support")
    - [x] "Ignore D-Pad" toggle so the d-pad can be left unused without remapping the presets (browser runtime; see README "Gamepad Support")
    - [x] better fullscreen support
- [x] performance optimizations
  - [x] fixing some hotloops and removed barely used code
    - [x] math/LUT sweep: `Matrix4f.rotate` now uses the engine's sine table (2.42x per rotation) and the mipmap gamma filter uses a 256-entry decode table (4.6x) — see `perfbench/FINDINGS.md` #10/#11
    - [x] built-in PBR shader hot loops: `pow(x,5)` removed from every Fresnel term, point-light and per-light-loop culls moved before `normalize()`/the falloff divide, dead work dropped — pow/SFU pairs per invocation 3.41 → 0 in the forward light loop, 0 of 14.66 M point-lit fragments change an 8-bit output — see `perfbench/FINDINGS.md` #14 and `perfbench/shader/`
    - [x] mesher scratch reuse: `BlockModelRenderer` no longer allocates per rendered block (−85% allocation, 1.05–1.07× on the AO path) — see `perfbench/FINDINGS.md` #21
  - [ ] particle physics: `EntityFX` runs the full entity collision path (`World.getCollidingBoundingBoxes`, 79-95 ns/call, ~0.76 ms/tick at 4,000 particles) — needs allocation reuse in collision code, tracked at the top of `perfbench/HOTSPOTS.md`
  - [ ] the AO property lookups in the mesher (`perfbench/HOTSPOTS.md` — a block-property LUT there was measured and rejected; the per-block allocations are now fixed)
- [x] toggle between reporting or not that the client is cracked (the protocol has no cracked-status flag; brand spoofing does not provide account authentication)
  - [x] _official client brand spoofing_ (optional self-reported Eagler and vanilla brands; see README for limitations and risks)
- [x] auto-detect the system/browser language and use it as the default language instead of always `en_US` (an explicit or saved `lang:` option still overrides it, and unsupported languages fall back to `en_US`)

## stuff i may add later

- [x] include the full game source code + assets + whatever needed to make a build of it and apply our patches on it, so the repo is not just a bunch of "patch" gibberish and actually turns into real patched Java code
- [ ] rewrite some stuff into Kotlin (only important logic or stuff that needs some kind of revamp)
