#!/usr/bin/env python3
"""Baseline reproduzível WASM+WebGPU (onda 3, F4).

Mede, sem executar o jogo e sem build TeaVM:
- bytes/gzip-9/brotli dos artefatos em --dist (brotli q11 até 16 MiB, q5 acima,
  qualidade declarada por artefato);
- parse-only do classes.js em Node via vm.Script (compila, NÃO roda) + node --check;
- parse-only do coletor perfbench/js/frametime_collector.js (custo de startup
  do profiler/coletor que dá pra medir sem navegador);
- probes de ambiente: Node WebAssembly (módulo mínimo), navigator.gpu em Node,
  clang --target=wasm32 compilando e instanciando um add().
Saída: docs/perf/wasm-webgpu-baseline.json + .png (barras horizontais,
baseline zero, fundo #fffff8, rótulo direto — skills dataviz-matplotlib/Tufte).
"""
import argparse, gzip, hashlib, json, os, platform, shutil, statistics
import subprocess, sys, tempfile, time

def compress_sizes(path):
    b = open(path, "rb").read()
    out = {"bytes": len(b), "sha256": hashlib.sha256(b).hexdigest(),
           "gzip9": len(gzip.compress(b, 9, mtime=0))}
    try:
        import brotli
        q = 11 if len(b) <= 16 * 1024 * 1024 else 5
        out["brotli"] = len(brotli.compress(b, quality=q))
        out["brotli_quality"] = q
    except ImportError:
        out["brotli"] = None
    return out

NODE_PROBE = r"""
const fs=require('fs'),vm=require('vm');
function parseOnly(p,runs){const src=fs.readFileSync(p,'utf8');const ms=[];
 for(let i=0;i<runs;i++){const t=process.hrtime.bigint();
  // sufixo unico por run derrota o code cache do V8 (repetir a mesma string da ~0ms)
  new vm.Script(src+'\n//parse-run-'+i+'-'+Date.now(),{filename:p});
  ms.push(Number(process.hrtime.bigint()-t)/1e6);}
 return ms;}
const out={node:process.version,classes_parse_ms:parseOnly(process.argv[1],5),
 collector_parse_ms:process.argv[2]?parseOnly(process.argv[2],20):null,
 navigator_gpu:typeof navigator!=='undefined'?String(navigator.gpu):'no-navigator'};
const bytes=Buffer.from([0,97,115,109,1,0,0,0,1,7,1,96,2,127,127,1,127,3,2,1,0,7,7,1,3,97,100,100,0,0,10,9,1,7,0,32,0,32,1,106,11]);
WebAssembly.instantiate(bytes).then(r=>{out.wasm_minimal_add_2_3=r.instance.exports.add(2,3);
 console.log(JSON.stringify(out));});
"""

def env_probes(classes_js, collector):
    r = subprocess.run(["node", "-e", NODE_PROBE, classes_js, collector or ""],
                       capture_output=True, text=True, timeout=300)
    probe = json.loads(r.stdout.strip().splitlines()[-1]) if r.returncode == 0 \
        else {"error": r.stderr[-500:]}
    t = time.perf_counter()
    chk = subprocess.run(["node", "--check", classes_js], capture_output=True)
    probe["node_check_classes"] = {"exit": chk.returncode,
        "wall_s_incl_node_startup": round(time.perf_counter() - t, 3)}
    clang = shutil.which("clang")
    probe["clang"] = None
    if clang:
        ver = subprocess.run([clang, "--version"], capture_output=True, text=True)
        with tempfile.TemporaryDirectory() as td:
            src, wasm = os.path.join(td, "add.c"), os.path.join(td, "add.wasm")
            open(src, "w").write("int add(int a,int b){return a+b;}\n")
            c = subprocess.run([clang, "--target=wasm32", "-O2", "-nostdlib",
                                "-Wl,--no-entry", "-Wl,--export=add",
                                "-o", wasm, src], capture_output=True, text=True)
            entry = {"version": ver.stdout.splitlines()[0], "wasm32_exit": c.returncode}
            if c.returncode == 0:
                entry["wasm_bytes"] = os.path.getsize(wasm)
                n = subprocess.run(["node", "-e",
                    "const fs=require('fs');WebAssembly.instantiate("
                    "fs.readFileSync(process.argv[1])).then(r=>"
                    "console.log(r.instance.exports.add(40,2)))", wasm],
                    capture_output=True, text=True)
                entry["instantiated_add_40_2"] = n.stdout.strip()
            else:
                entry["stderr"] = c.stderr[-500:]
            probe["clang"] = entry
    probe["chromium"] = next((shutil.which(x) for x in
        ("chromium", "chromium-browser", "google-chrome", "chrome")
        if shutil.which(x)), None)
    return probe

def chart(artifacts, out_png):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    names = ["EaglercraftX_1.8_Offline_International.html",
             "EaglercraftX_1.8_Offline_en_US.html", "classes.js",
             "assets.epk"]  # index.html (3.500 B) omitido: invisível nesta escala
    names = [n for n in names if n in artifacts][::-1]
    raw = [artifacts[n]["bytes"] / 1e6 for n in names]
    gz = [artifacts[n]["gzip9"] / 1e6 for n in names]
    fig, ax = plt.subplots(figsize=(9, 4.6), layout="constrained")
    fig.patch.set_facecolor("#fffff8"); ax.set_facecolor("#fffff8")
    y = range(len(names))
    ax.barh([i + 0.2 for i in y], raw, height=0.38, color="#7a7a7a", label="bruto")
    ax.barh([i - 0.2 for i in y], gz, height=0.38, color="#335c67", label="gzip-9")
    for i, (r, g) in enumerate(zip(raw, gz)):
        ax.text(r + 0.4, i + 0.2, f"{r:.1f} MB", va="center", fontsize=9)
        ax.text(g + 0.4, i - 0.2, f"{g:.1f} MB", va="center", fontsize=9, color="#335c67")
    ax.set_yticks(list(y), [n.replace("EaglercraftX_1.8_", "offline ") for n in names],
                  fontsize=9)
    ax.set_xlim(0, max(raw) * 1.18)
    ax.set_xlabel("MB (10⁶ bytes) — baseline zero", fontsize=9)
    ax.spines[["top", "right", "left"]].set_visible(False)
    ax.tick_params(length=0)
    ax.grid(axis="x", color="#dddddd", linewidth=0.6); ax.set_axisbelow(True)
    ratio = artifacts["classes.js"]["bytes"] / artifacts["classes.js"]["gzip9"]
    ax.set_title(f"Offline HTML domina o download; classes.js comprime {ratio:.1f}× em gzip-9\n"
                 "Baseline onda 3 WASM+WebGPU · dist/ real · cinza=bruto, azul=gzip-9",
                 loc="left", fontsize=12, family="serif", pad=10)
    fig.savefig(out_png, dpi=160, facecolor=fig.get_facecolor())
    plt.close(fig)

def main():
    root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
    p = argparse.ArgumentParser()
    p.add_argument("--dist", default=os.path.join(root, "..", "dist"))
    p.add_argument("--out-json", default=os.path.join(root, "docs/perf/wasm-webgpu-baseline.json"))
    p.add_argument("--out-png", default=os.path.join(root, "docs/perf/wasm-webgpu-baseline.png"))
    a = p.parse_args()
    dist = os.path.abspath(a.dist)
    prev = {}
    if os.path.isfile(a.out_json):
        try: prev = json.load(open(a.out_json)).get("artifacts", {})
        except Exception: prev = {}
    artifacts = {}
    for f in sorted(os.listdir(dist)):
        fp = os.path.join(dist, f)
        if os.path.isfile(fp):
            sha = hashlib.sha256(open(fp, "rb").read()).hexdigest()
            if prev.get(f, {}).get("sha256") == sha and "gzip9" in prev[f]:
                artifacts[f] = prev[f]  # mesmo conteudo: reusa compressao medida
            else:
                artifacts[f] = compress_sizes(fp)
            print(f, artifacts[f]["bytes"])
    lang = os.path.join(dist, "lang")
    if os.path.isdir(lang):
        files = [os.path.join(lang, f) for f in os.listdir(lang)]
        artifacts["lang/ (todos)"] = {"bytes": sum(os.path.getsize(f) for f in files),
                                      "files": len(files)}
    collector = os.path.join(root, "perfbench/js/frametime_collector.js")
    probe = env_probes(os.path.join(dist, "classes.js"),
                       collector if os.path.isfile(collector) else None)
    def stats(ms):
        return None if not ms else {"runs_ms": [round(x, 1) for x in ms],
            "median_ms": round(statistics.median(ms), 1), "min_ms": round(min(ms), 1)}
    data = {
        "kind": "wasm-webgpu-baseline", "measured": True,
        "method": "bytes/gzip-9 (mtime=0)/brotli (q11 <=16MiB, q5 acima) sobre dist/; "
                  "parse-only via Node vm.Script sem executar; node --check; "
                  "probes WASM/clang/navigator.gpu. Nenhum build TeaVM rodado.",
        "machine": {"platform": platform.platform(), "cpu_count": os.cpu_count(),
                    "python": platform.python_version(), "node": probe.get("node")},
        "dist_dir": dist, "artifacts": artifacts,
        "classes_js_parse_only": stats(probe.pop("classes_parse_ms", None)),
        "collector_parse_only": stats(probe.pop("collector_parse_ms", None)),
        "environment": probe,
        "not_measured": ["tempo de build (não rodado nesta frente)",
                         "startup/frame time no navegador (só o navegador do Pato prova)",
                         "WebGPU real (navigator.gpu ausente em Node; sem Chromium headless aqui)"],
    }
    os.makedirs(os.path.dirname(a.out_json), exist_ok=True)
    json.dump(data, open(a.out_json, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
    chart(artifacts, a.out_png)
    print("OK", a.out_json, a.out_png)
    return 0

if __name__ == "__main__":
    sys.exit(main())
