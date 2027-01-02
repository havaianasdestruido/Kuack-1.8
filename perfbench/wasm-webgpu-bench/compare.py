#!/usr/bin/env python3
"""Comparativo WASM+WebGPU (onda 3, F4): agrega baseline + JSONs F1/F2/F3.

Nunca inventa numero: entrada ausente/invalida vira linha 'ausente' sem valor;
entrada marcada mock/fixture/synthetic e rotulada como tal na tabela e no JSON.
Contratos aceitos (tolerante a schema, pois F1-F3 rodam em paralelo):
  baseline: {"artifacts": {nome: {"bytes":n,"gzip9":n,"brotli11":n}}, ...}
  F1 inventory: qualquer JSON; extrai contagens de chaves conhecidas se houver.
  F2 kernels: {"kernels"|"results"|"benchmarks": [{name|kernel, size|n,
              js_ms|js_ns|js, wasm_ms|wasm_ns|wasm}]} ou lista no topo.
  F3 webgpu:  {"submit"|"results"|"benchmarks": [{name|scene,
              webgl_ms|webgl, webgpu_ms|webgpu}]} ou lista no topo.
Uso: compare.py [--baseline P] [--inventory P] [--kernels P] [--webgpu P]
                [--out-md P] [--out-json P]
"""
import argparse, json, os, sys

def load(path):
    if not path or not os.path.isfile(path):
        return None, "ausente"
    try:
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
    except Exception as e:  # JSON invalido: relata, nao inventa
        return None, f"invalido ({e.__class__.__name__})"
    blob = json.dumps(data)[:4000].lower()
    mock = any(k in blob for k in ('"mock": true', '"fixture": true',
                                   '"synthetic": true', '"mock":true',
                                   '"fixture":true', '"synthetic":true',
                                   'mockencode', 'mock webgpu'))
    return data, ("mock/fixture" if mock else "medido")

def rows_of(data, keys):
    if isinstance(data, list):
        return data
    if isinstance(data, dict):
        for k in keys:
            if isinstance(data.get(k), list):
                return data[k]
    return []

def pick(d, names):
    for n in names:
        if isinstance(d, dict) and isinstance(d.get(n), (int, float)):
            return d[n]
    return None

def fmt(v):
    return "—" if v is None else (f"{v:,.3f}" if isinstance(v, float) else f"{v:,}")

def ratio(a, b):  # speedup de b sobre a; None se falta algum
    return round(a / b, 3) if a and b else None

def build(baseline, inventory, kernels, webgpu):
    out = {"sources": {}, "artifacts": [], "inventory": [], "kernels": [], "submit": []}
    for name, (data, status) in [("baseline", baseline), ("inventory_F1", inventory),
                                 ("kernels_F2", kernels), ("webgpu_F3", webgpu)]:
        out["sources"][name] = status
    data, status = baseline
    if data:
        for name, a in sorted((data.get("artifacts") or {}).items()):
            if isinstance(a, dict):
                out["artifacts"].append({"artifact": name, "status": status,
                    "bytes": pick(a, ["bytes"]), "gzip9": pick(a, ["gzip9", "gzip"]),
                    "brotli11": pick(a, ["brotli11", "brotli"])})
    data, status = inventory
    if data and isinstance(data, dict):
        for k in ("total_jsbody", "jsbody_count", "jsbody", "files_with_jsbody",
                  "files_importing_org_teavm_jso", "script_chars_total",
                  "jso_files", "total_files", "blocking_count"):
            v = pick(data, [k]) or pick(data.get("summary") or {}, [k])
            if v is not None:
                out["inventory"].append({"metric": k, "value": v, "status": status})
        if not out["inventory"]:
            out["inventory"].append({"metric": "top_level_keys",
                "value": ",".join(sorted(data.keys())), "status": status})
    data, status = kernels
    for r in rows_of(data, ["kernels", "results", "benchmarks"]):
        if not isinstance(r, dict):
            continue
        js = pick(r, ["js_ms", "jsMedianMs", "js_ns", "js"])
        wa = pick(r, ["wasm_ms", "wasmMedianMs", "wasm_ns", "wasm"])
        out["kernels"].append({"kernel": r.get("name") or r.get("kernel") or "?",
            "size": pick(r, ["size", "batchSize", "n", "elements"]), "js": js, "wasm": wa,
            "speedup_wasm_vs_js": ratio(js, wa), "status": status})
    data, status = webgpu
    for r in rows_of(data, ["submit", "mockEncode", "results", "benchmarks", "scenes"]):
        if not isinstance(r, dict):
            continue
        gl = pick(r, ["webgl_ms", "webglMockEncodeMsPerFrame", "webgl"])
        gpu = pick(r, ["webgpu_ms", "webgpuMockEncodeMsPerFrame", "webgpu"])
        scene = r.get("name") or r.get("scene")
        if scene is None and isinstance(r.get("sections"), (int, float)):
            scene = f"{int(r['sections'])} sections" + \
                (" +reupload" if r.get("dynamicReuploadOneSection") else "")
        out["submit"].append({"scene": scene or "?",
            "webgl_ms": gl, "webgpu_ms": gpu,
            "speedup_webgpu_vs_webgl": ratio(gl, gpu), "status": status})
    return out

def to_md(c):
    L = ["# Comparativo WASM + WebGPU (gerado por compare.py)", "",
         "Status das fontes: " + ", ".join(f"{k}={v}" for k, v in c["sources"].items()),
         "", "## Artefatos (baseline)", "",
         "| Artefato | Bytes | gzip-9 | brotli-11 | Status |", "|---|---:|---:|---:|---|"]
    L += [f"| {a['artifact']} | {fmt(a['bytes'])} | {fmt(a['gzip9'])} | {fmt(a['brotli11'])} | {a['status']} |"
          for a in c["artifacts"]] or ["| (sem baseline) | — | — | — | ausente |"]
    L += ["", "## Inventário JSBody/JSO (F1)", "", "| Métrica | Valor | Status |", "|---|---|---|"]
    L += [f"| {i['metric']} | {i['value']} | {i['status']} |" for i in c["inventory"]] \
        or ["| inventário F1 | — | ausente/não-medido |"]
    L += ["", "## Kernels JS vs WASM (F2)", "",
          "| Kernel | Tamanho | JS | WASM | Speedup WASM | Status |", "|---|---:|---:|---:|---:|---|"]
    L += [f"| {k['kernel']} | {fmt(k['size'])} | {fmt(k['js'])} | {fmt(k['wasm'])} | "
          f"{fmt(k['speedup_wasm_vs_js'])} | {k['status']} |" for k in c["kernels"]] \
        or ["| kernels F2 | — | — | — | — | ausente/não-medido |"]
    L += ["", "## Submit WebGL vs WebGPU (F3)", "",
          "| Cena | WebGL ms | WebGPU ms | Speedup WebGPU | Status |", "|---|---:|---:|---:|---|"]
    L += [f"| {s['scene']} | {fmt(s['webgl_ms'])} | {fmt(s['webgpu_ms'])} | "
          f"{fmt(s['speedup_webgpu_vs_webgl'])} | {s['status']} |" for s in c["submit"]] \
        or ["| submit F3 | — | — | — | ausente/não-medido |"]
    return "\n".join(L) + "\n"

def main(argv=None):
    root = os.path.join(os.path.dirname(__file__), "..", "..")
    p = argparse.ArgumentParser()
    p.add_argument("--baseline", default=os.path.join(root, "docs/perf/wasm-webgpu-baseline.json"))
    p.add_argument("--inventory", default=os.path.join(root, "docs/perf/wasm-jsbody-inventory.json"))
    p.add_argument("--kernels", default=os.path.join(root, "docs/perf/wasm-kernels.json"))
    p.add_argument("--webgpu", default=os.path.join(root, "docs/perf/webgpu.json"))
    p.add_argument("--out-md"); p.add_argument("--out-json")
    a = p.parse_args(argv)
    c = build(load(a.baseline), load(a.inventory), load(a.kernels), load(a.webgpu))
    md = to_md(c)
    if a.out_md:
        open(a.out_md, "w", encoding="utf-8").write(md)
    else:
        sys.stdout.write(md)
    if a.out_json:
        json.dump(c, open(a.out_json, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
    return 0

if __name__ == "__main__":
    sys.exit(main())
