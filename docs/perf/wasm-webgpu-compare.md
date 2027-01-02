# Comparativo WASM + WebGPU (gerado por compare.py)

Status das fontes: baseline=medido, inventory_F1=medido, kernels_F2=medido, webgpu_F3=mock/fixture

## Artefatos (baseline)

| Artefato | Bytes | gzip-9 | brotli-11 | Status |
|---|---:|---:|---:|---|
| EaglercraftX_1.8_Offline_International.html | 32,464,315 | 15,383,965 | 15,021,288 | medido |
| EaglercraftX_1.8_Offline_en_US.html | 29,441,000 | 13,094,304 | 12,751,591 | medido |
| assets.epk | 10,556,690 | 10,551,552 | 10,556,726 | medido |
| classes.js | 15,359,517 | 2,436,362 | 1,816,405 | medido |
| favicon.png | 736 | 759 | 740 | medido |
| index.html | 3,500 | 1,474 | 1,086 | medido |
| lang/ (todos) | 8,482,601 | — | — | medido |

## Inventário JSBody/JSO (F1)

| Métrica | Valor | Status |
|---|---|---|
| total_jsbody | 190 | medido |
| files_with_jsbody | 24 | medido |
| files_importing_org_teavm_jso | 39 | medido |
| script_chars_total | 37893 | medido |

## Kernels JS vs WASM (F2)

| Kernel | Tamanho | JS | WASM | Speedup WASM | Status |
|---|---:|---:|---:|---:|---|
| ao | 256 | 0.012 | 0.005 | 2.258 | medido |
| ao | 4,096 | 0.189 | 0.082 | 2.299 | medido |
| ao | 65,536 | 4.126 | 1.768 | 2.333 | medido |
| ao-teavmjs | 4,096 | 0.118 | 0.082 | 1.442 | medido |
| ao-teavmjs | 65,536 | 3.115 | 1.757 | 1.773 | medido |
| aabb | 100 | 0.005 | 0.003 | 1.684 | medido |
| aabb | 4,000 | 1.462 | 1.318 | 1.109 | medido |
| aabb | 65,536 | 24.995 | 23.301 | 1.073 | medido |
| gamma-naive | 1,024 | 0.027 | 0.017 | 1.534 | medido |
| gamma-naive | 65,536 | 6.842 | 4.905 | 1.395 | medido |
| gamma-naive | 1,048,576 | 110.093 | 79.191 | 1.390 | medido |
| gamma | 1,024 | 0.027 | 0.017 | 1.590 | medido |
| gamma | 65,536 | 6.738 | 4.854 | 1.388 | medido |
| gamma | 1,048,576 | 107.723 | 78.510 | 1.372 | medido |
| gamma-teavmjs | 65,536 | 5.859 | 4.853 | 1.207 | medido |
| gamma-teavmjs | 1,048,576 | 94.735 | 79.074 | 1.198 | medido |

## Submit WebGL vs WebGPU (F3)

| Cena | WebGL ms | WebGPU ms | Speedup WebGPU | Status |
|---|---:|---:|---:|---|
| 16 sections | 0.001 | 0.003 | 0.276 | mock/fixture |
| 16 sections +reupload | 0.002 | 0.003 | 0.469 | mock/fixture |
| 64 sections | 0.004 | 0.021 | 0.210 | mock/fixture |
| 64 sections +reupload | 0.006 | 0.022 | 0.287 | mock/fixture |
| 256 sections | 0.021 | 0.060 | 0.357 | mock/fixture |
| 256 sections +reupload | 0.027 | 0.057 | 0.467 | mock/fixture |
| 1024 sections | 0.118 | 0.265 | 0.446 | mock/fixture |
| 1024 sections +reupload | 0.122 | 0.388 | 0.315 | mock/fixture |
