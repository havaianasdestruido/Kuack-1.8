#!/usr/bin/env python3
"""Comparativo reproduzível de targets TeaVM (spike 0.9.2 -> 0.17.1, F4).

Entrada: diretórios de artefatos rotulados, ex.
  --target 0.9.2-js=dist --target 0.17.1-js=dist-js --target 0.17.1-wasmgc=dist-wasm
Saída: JSON + tabela Markdown + gráfico PNG (--out-json/--out-md/--out-png).

Regra de ouro: número que não foi medido sai como null / "não medido", nunca
zero disfarçado. Target com diretório ausente é reportado como não medido e
não derruba a execução (a integração reroda quando os artefatos existirem).

Métricas por target
-------------------
- Artefatos principais (código/loader que muda com o target): arquivos de topo
  `*.js`, `*.wasm` e `index*.html` (ou os nomes de --artifact). Para cada um:
  bytes brutos, gzip-9 (mtime=0), brotli-11, sha256. Totais do conjunto.
  Demais arquivos de topo (offline HTML, assets.epk, favicon) entram só no
  inventário com bytes+sha256, porque são packaging/contexto e não mudam com
  o target; --compress-all comprime também esses.
- Tempo de build: NUNCA medido aqui (build é serializada pela integração).
  Lido de --build-info LABEL=arquivo.json ({"build_seconds": n, "source": s})
  ou --build-log LABEL=arquivo.log (padrões BUILD_SECONDS=n, "build Ns",
  "real 1m35.0s"). Sem entrada: null / "não medido".
- Parse/compile/instantiate em Node, processo NOVO por repetição:
  * JS: `vm.Script` compila o fonte SEM executar (parse-only; não é boot,
    não roda main, não resolve nada). Sufixo único por repetição derrota o
    code cache do V8. Se o fonte for módulo ES, cai para
    `vm.SourceTextModule` (também só compila) e declara isso.
  * Wasm: `WebAssembly.compile` cronometrado; depois
    `WebAssembly.instantiate` cronometrado à parte (módulo já compilado),
    com imports STUBADOS e declarados no JSON: função -> retorna 0,
    memory -> Memory({initial:1}), table -> Table({initial:1,'anyfunc'}),
    global -> Global({value:'i32',mutable:true},0). Se o instantiate falhar
    com esses stubs, o erro é registrado e o tempo sai null — stub não é
    ambiente real e instantiate com stub não é boot do jogo.
  * Leitura do arquivo fica fora do cronômetro (cache de SO aquecido pelo
    warmup). Warmup = compilar um artefato sintético pequeno, descartado,
    `--warmup` vezes por processo; o artefato real nunca é aquecido.
  * Estatística: n, runs_ms crus, mediana, p95 (nearest-rank), min, max.
  * Startup/boot do jogo: NÃO medido aqui (exige navegador/globals reais);
    campo explícito no JSON e na tabela.
- Ambiente: versões, plataforma, CPUs e loadavg inicial/final — a VM é
  compartilhada e tempo de parse varia com a carga; tratar como ordem de
  grandeza comparável só entre medições na mesma máquina/sessão.

Gráfico (skills dataviz-matplotlib + Tufte): título-afirmação, barras
horizontais com baseline zero, rótulo direto em cada barra (sem legenda),
fundo #fffff8, serif; painel de tempos com mediana + whisker min–max.
Só targets medidos são plotados; ausentes aparecem no texto como não medidos.

Uso típico (integração, depois dos builds serializados):
  python3 perfbench/teavm-upgrade/compare_targets.py \
    --target 0.9.2-js=dist --target 0.17.1-js=<dir> --target 0.17.1-wasmgc=<dir> \
    --build-info 0.9.2-js=build-092.json --build-log 0.17.1-js=build-js.log \
    --out-json docs/perf/teavm-upgrade-compare.json \
    --out-md docs/perf/teavm-upgrade-compare.md \
    --out-png docs/perf/teavm-upgrade-compare.png
"""
import argparse
import datetime
import gzip
import hashlib
import json
import math
import os
import platform
import re
import shutil
import statistics
import subprocess
import sys
import zlib

NAO_MEDIDO = "não medido"
SCHEMA = "teavm-upgrade-compare/1"


# ---------------------------------------------------------------- tamanhos
def compress_sizes(path, want_compression=True):
    """bytes/sha256 sempre; gzip-9/brotli-11 em streaming (memória limitada)."""
    sha = hashlib.sha256()
    gz = zlib.compressobj(9, zlib.DEFLATED, 31)  # wbits=31 => formato gzip
    gz_len = 0
    br = None
    br_len = 0
    br_error = None
    if want_compression:
        try:
            import brotli

            br = brotli.Compressor(quality=11)
        except ImportError:
            br_error = "módulo python 'brotli' ausente"
    total = 0
    with open(path, "rb") as f:
        while True:
            chunk = f.read(1 << 20)
            if not chunk:
                break
            total += len(chunk)
            sha.update(chunk)
            if want_compression:
                gz_len += len(gz.compress(chunk))
                if br is not None:
                    br_len += len(br.process(chunk))
    out = {"bytes": total, "sha256": sha.hexdigest()}
    if want_compression:
        # gzip.compress com mtime=0 é determinístico; o streaming acima usa
        # header com mtime atual, então o tamanho pode diferir em 0 bytes de
        # conteúdo mas o header é do mesmo tamanho. Para reprodutibilidade
        # exata com a onda 3, artefatos <= 64 MiB são recomprimidos de uma vez.
        if total <= 64 * 1024 * 1024:
            data = open(path, "rb").read()
            out["gzip9"] = len(gzip.compress(data, 9, mtime=0))
        else:
            out["gzip9"] = gz_len + len(gz.flush())
        if br is not None:
            out["brotli11"] = br_len + len(br.finish())
        else:
            out["brotli11"] = None
            out["brotli11_error"] = br_error
    return out


def is_principal(name, overrides):
    if overrides:
        return name in overrides
    low = name.lower()
    return low.endswith(".js") or low.endswith(".wasm") or (
        low.startswith("index") and low.endswith(".html")
    )


# ---------------------------------------------------------------- build time
BUILD_LOG_PATTERNS = [
    (re.compile(r"BUILD_SECONDS\s*=\s*([0-9]+(?:\.[0-9]+)?)"), "BUILD_SECONDS="),
    (re.compile(r"\breal\s+(\d+)m([0-9]+(?:\.[0-9]+)?)s\b"), "real XmYs"),
    (re.compile(r"\bbuild(?:\s+time)?\s*[:=]?\s*([0-9]+(?:\.[0-9]+)?)\s*s\b", re.I),
     "build Ns"),
    (re.compile(r"\belapsed\s*[:=]?\s*([0-9]+(?:\.[0-9]+)?)\s*s\b", re.I), "elapsed Ns"),
]


def parse_build_log(text):
    for rx, how in BUILD_LOG_PATTERNS:
        m = rx.search(text)
        if m:
            if how == "real XmYs":
                return int(m.group(1)) * 60 + float(m.group(2)), how
            return float(m.group(1)), how
    return None, None


def build_time(label, infos, logs):
    """Tempo de build só de entrada declarada; ausência => não medido."""
    if label in infos:
        path = infos[label]
        try:
            data = json.load(open(path, encoding="utf-8"))
            secs = None
            for k in ("build_seconds", "build_time_s", "wall_s", "duration_s", "seconds"):
                if isinstance(data.get(k), (int, float)):
                    secs = float(data[k])
                    break
            if secs is None:
                return {"seconds": None, "status": NAO_MEDIDO,
                        "source": f"{path} sem campo de segundos reconhecido"}
            return {"seconds": secs, "status": "declarado em entrada",
                    "source": data.get("source") or path}
        except Exception as e:
            return {"seconds": None, "status": NAO_MEDIDO,
                    "source": f"{path} ilegível ({e.__class__.__name__})"}
    if label in logs:
        path = logs[label]
        try:
            text = open(path, encoding="utf-8", errors="replace").read()
        except OSError as e:
            return {"seconds": None, "status": NAO_MEDIDO, "source": f"{path}: {e}"}
        secs, how = parse_build_log(text)
        if secs is None:
            return {"seconds": None, "status": NAO_MEDIDO,
                    "source": f"{path} sem padrão de tempo reconhecido"}
        return {"seconds": secs, "status": "lido de log", "source": f"{path} ({how})"}
    return {"seconds": None, "status": NAO_MEDIDO,
            "source": "sem --build-info/--build-log para este target"}


# ---------------------------------------------------------------- Node probe
NODE_PROBE = r"""
const fs = require('fs'), vm = require('vm');
const mode = process.argv[1], path = process.argv[2], warmup = +process.argv[3];
const out = {node: process.version, mode};
function now() { return Number(process.hrtime.bigint()) / 1e6; }
if (mode === 'js') {
  const src = fs.readFileSync(path, 'utf8');           // fora do cronômetro
  for (let i = 0; i < warmup; i++)                     // warmup sintético
    new vm.Script('var warmup' + i + ' = ' + i + ';');
  const uniq = '\n//parse-rep-' + process.pid + '-' + Date.now();
  const t = now();
  try {
    new vm.Script(src + uniq, {filename: path});       // compila, NÃO executa
    out.kind = 'vm.Script parse-only (compila, não executa; não é boot)';
  } catch (e) {
    if (e instanceof SyntaxError && /^\s*(import|export)\s/m.test(src)
        && typeof vm.SourceTextModule === 'function') {
      new vm.SourceTextModule(src + uniq, {identifier: path});
      out.kind = 'vm.SourceTextModule parse-only (módulo ES; compila, não executa)';
    } else { out.error = String(e && e.message || e); }
  }
  out.ms = now() - t;
  console.log(JSON.stringify(out));
} else { // wasm
  const bytes = fs.readFileSync(path);                 // fora do cronômetro
  const minimal = Buffer.from([0,97,115,109,1,0,0,0]);
  (async () => {
    for (let i = 0; i < warmup; i++) await WebAssembly.compile(minimal);
    let t = now();
    let mod;
    try { mod = await WebAssembly.compile(bytes); }
    catch (e) { out.compile_error = String(e && e.message || e); }
    out.compile_ms = now() - t;
    if (mod) {
      const imports = WebAssembly.Module.imports(mod);
      out.imports = imports;
      const stubObj = {};
      const stubDesc = [];
      for (const imp of imports) {
        stubObj[imp.module] = stubObj[imp.module] || {};
        if (imp.kind === 'function') {
          stubObj[imp.module][imp.name] = function () { return 0; };
          stubDesc.push(imp.module + '.' + imp.name + ': function -> 0');
        } else if (imp.kind === 'memory') {
          stubObj[imp.module][imp.name] = new WebAssembly.Memory({initial: 1});
          stubDesc.push(imp.module + '.' + imp.name + ': Memory({initial:1})');
        } else if (imp.kind === 'table') {
          stubObj[imp.module][imp.name] =
            new WebAssembly.Table({initial: 1, element: 'anyfunc'});
          stubDesc.push(imp.module + '.' + imp.name + ": Table({initial:1,'anyfunc'})");
        } else if (imp.kind === 'global') {
          stubObj[imp.module][imp.name] =
            new WebAssembly.Global({value: 'i32', mutable: true}, 0);
          stubDesc.push(imp.module + '.' + imp.name + ": Global(i32 mutável, 0)");
        }
      }
      out.stubs = stubDesc;
      t = now();
      try {
        await WebAssembly.instantiate(mod, stubObj);   // com stubs declarados
        out.instantiate_ms = now() - t;
      } catch (e) {
        out.instantiate_ms = null;
        out.instantiate_error = String(e && e.message || e);
      }
    }
    console.log(JSON.stringify(out));
  })().catch(e => { out.error = String(e && e.message || e);
                    console.log(JSON.stringify(out)); });
}
"""


def stats(runs):
    if not runs:
        return None
    s = sorted(runs)
    p95 = s[max(0, math.ceil(0.95 * len(s)) - 1)]  # nearest-rank
    return {
        "n": len(s),
        "runs_ms": [round(x, 2) for x in runs],
        "median_ms": round(statistics.median(s), 2),
        "p95_ms": round(p95, 2),
        "min_ms": round(s[0], 2),
        "max_ms": round(s[-1], 2),
        "mean_ms": round(statistics.fmean(s), 2),
    }


def node_measure(mode, path, reps, warmup, node_bin):
    """Processo Node novo por repetição; devolve dict de tempos ou erro."""
    if not node_bin:
        return {"status": NAO_MEDIDO, "reason": "node não encontrado no PATH"}
    samples, kinds, imports, stubs, errors = [], set(), None, None, []
    inst_samples, inst_errors = [], []
    for _ in range(reps):
        r = subprocess.run(
            [node_bin, "--no-warnings", "--experimental-vm-modules",
             "-e", NODE_PROBE, mode, path, str(warmup)],
            capture_output=True, text=True, timeout=300)
        line = r.stdout.strip().splitlines()[-1] if r.stdout.strip() else ""
        try:
            got = json.loads(line)
        except Exception:
            errors.append((r.stderr or line or "sem saída")[-300:])
            continue
        if got.get("error") or got.get("compile_error"):
            errors.append(got.get("error") or got.get("compile_error"))
            continue
        if mode == "js":
            samples.append(got["ms"])
            kinds.add(got.get("kind", "?"))
        else:
            samples.append(got["compile_ms"])
            kinds.add("WebAssembly.compile (não executa; não é boot)")
            imports = got.get("imports")
            stubs = got.get("stubs")
            if got.get("instantiate_ms") is not None:
                inst_samples.append(got["instantiate_ms"])
            elif got.get("instantiate_error"):
                inst_errors.append(got["instantiate_error"])
    if not samples:
        return {"status": "falhou", "errors": errors[:3],
                "method": "processo Node novo por repetição"}
    out = {
        "status": "medido",
        "operation": sorted(kinds),
        "method": ("processo Node novo por repetição; leitura do arquivo fora do "
                   f"cronômetro; warmup sintético x{warmup} descartado; "
                   "sufixo único anti code-cache (JS)"),
        "reps_requested": reps,
        "warmup_per_process": warmup,
        "timing": stats(samples),
    }
    if errors:
        out["rep_errors"] = errors[:3]
    if mode == "wasm":
        out["imports"] = imports
        out["stubs"] = stubs
        out["instantiate"] = (
            {"status": "medido com stubs declarados",
             "operation": "WebAssembly.instantiate(módulo já compilado, imports stubados); "
                          "não é boot do jogo",
             "timing": stats(inst_samples),
             "compile_plus_instantiate_median_ms": round(
                 out["timing"]["median_ms"] + stats(inst_samples)["median_ms"], 2)}
            if inst_samples else
            {"status": "falhou com os stubs declarados", "timing": None,
             "errors": sorted(set(inst_errors))[:3]})
    return out


# ---------------------------------------------------------------- target
def measure_target(label, directory, args, node_bin):
    base = {"label": label, "dir": directory}
    if not directory or not os.path.isdir(directory):
        base.update({"status": NAO_MEDIDO,
                     "reason": "diretório de artefatos ausente (build ainda não gerado?)",
                     "artifacts": [], "principal_totals": None,
                     "build_time": build_time(label, args.build_info, args.build_log),
                     "startup": {"status": NAO_MEDIDO,
                                 "reason": "boot exige navegador/globals reais"}})
        return base
    artifacts = []
    for name in sorted(os.listdir(directory)):
        path = os.path.join(directory, name)
        if not os.path.isfile(path):
            continue
        principal = is_principal(name, args.artifact)
        entry = {"name": name, "principal": principal}
        entry.update(compress_sizes(path, want_compression=principal or args.compress_all))
        if principal and not args.skip_timing:
            if name.lower().endswith(".js"):
                entry["parse"] = node_measure("js", path, args.reps, args.warmup, node_bin)
            elif name.lower().endswith(".wasm"):
                entry["compile_instantiate"] = node_measure(
                    "wasm", path, args.reps, args.warmup, node_bin)
        artifacts.append(entry)
    principals = [a for a in artifacts if a["principal"]]
    totals = None
    if principals:
        totals = {"files": [a["name"] for a in principals],
                  "bytes": sum(a["bytes"] for a in principals),
                  "gzip9": sum(a["gzip9"] for a in principals),
                  "brotli11": (sum(a["brotli11"] for a in principals)
                               if all(a.get("brotli11") is not None for a in principals)
                               else None)}
    base.update({
        "status": "medido" if principals else NAO_MEDIDO,
        "reason": None if principals else "nenhum artefato principal (*.js/*.wasm/index*.html)",
        "artifacts": artifacts,
        "principal_totals": totals,
        "build_time": build_time(label, args.build_info, args.build_log),
        "startup": {"status": NAO_MEDIDO,
                    "reason": "boot/startup do jogo exige navegador com globals reais; "
                              "parse/compile/instantiate em Node não é boot"},
    })
    return base


def main_timing(target):
    """(rótulo, stats) do artefato principal dominante, p/ tabela/gráfico."""
    best = None
    for a in target.get("artifacts", []):
        for key, op in (("parse", "parse JS"), ("compile_instantiate", "compile Wasm")):
            m = a.get(key) or {}
            if m.get("timing"):
                cand = (a["bytes"], f"{a['name']} · {op}", m["timing"])
                if best is None or cand[0] > best[0]:
                    best = cand
    return (best[1], best[2]) if best else (None, None)


# ---------------------------------------------------------------- markdown
def fmt_int(v):
    return NAO_MEDIDO if v is None else f"{v:,}".replace(",", ".")


def fmt_ms(v):
    return NAO_MEDIDO if v is None else f"{v:,.1f}".replace(",", "X").replace(".", ",").replace("X", ".")


def to_md(data):
    L = ["# Comparativo de targets TeaVM (gerado por compare_targets.py)", "",
         f"Gerado em {data['generated_at']} · schema `{data['schema']}` · "
         f"Node {data['environment'].get('node') or NAO_MEDIDO} · "
         f"loadavg {data['environment'].get('loadavg_start')} → "
         f"{data['environment'].get('loadavg_end')} (VM compartilhada: tempos são "
         "ordem de grandeza, comparáveis só na mesma máquina/sessão).", "",
         "Ausente é **não medido**, nunca zero. Parse/compile/instantiate em Node "
         "**não é boot** do jogo; startup segue não medido até o navegador.", "",
         "## Resumo por target (totais dos artefatos principais)", "",
         "| Target | Status | Bruto (B) | gzip-9 (B) | brotli-11 (B) | Build (s) | "
         "Parse/compile mediano (ms) | p95 (ms) | Startup |",
         "|---|---|---:|---:|---:|---:|---:|---:|---|"]
    for t in data["targets"]:
        tot = t.get("principal_totals") or {}
        _, tm = main_timing(t)
        L.append(
            f"| {t['label']} | {t['status']} | {fmt_int(tot.get('bytes'))} | "
            f"{fmt_int(tot.get('gzip9'))} | {fmt_int(tot.get('brotli11'))} | "
            f"{fmt_ms(t['build_time'].get('seconds'))} | "
            f"{fmt_ms(tm['median_ms']) if tm else NAO_MEDIDO} | "
            f"{fmt_ms(tm['p95_ms']) if tm else NAO_MEDIDO} | {NAO_MEDIDO} |")
    for t in data["targets"]:
        L += ["", f"## {t['label']} — {t['status']}", ""]
        if t.get("reason"):
            L.append(f"Motivo: {t['reason']}.")
        L.append(f"Build: {fmt_ms(t['build_time'].get('seconds'))} s "
                 f"({t['build_time']['status']}; fonte: {t['build_time']['source']}).")
        if t["artifacts"]:
            L += ["", "| Artefato | Principal | Bytes | gzip-9 | brotli-11 |",
                  "|---|---|---:|---:|---:|"]
            for a in t["artifacts"]:
                L.append(f"| {a['name']} | {'sim' if a['principal'] else 'não'} | "
                         f"{fmt_int(a['bytes'])} | {fmt_int(a.get('gzip9'))} | "
                         f"{fmt_int(a.get('brotli11'))} |")
            for a in t["artifacts"]:
                for key in ("parse", "compile_instantiate"):
                    m = a.get(key)
                    if not m:
                        continue
                    if m.get("timing"):
                        tm = m["timing"]
                        L.append(f"- `{a['name']}` {'; '.join(m['operation'])}: "
                                 f"mediana {fmt_ms(tm['median_ms'])} ms, "
                                 f"p95 {fmt_ms(tm['p95_ms'])} ms, "
                                 f"min {fmt_ms(tm['min_ms'])}, max {fmt_ms(tm['max_ms'])}, "
                                 f"n={tm['n']} (processo Node novo por repetição).")
                    else:
                        L.append(f"- `{a['name']}` {key}: {m['status']}"
                                 f"{' — ' + str(m.get('errors') or m.get('reason')) if m.get('errors') or m.get('reason') else ''}.")
                    inst = m.get("instantiate")
                    if inst:
                        if inst.get("timing"):
                            tm = inst["timing"]
                            L.append(f"  - instantiate com stubs declarados "
                                     f"({'; '.join(m.get('stubs') or ['sem imports'])}): "
                                     f"mediana {fmt_ms(tm['median_ms'])} ms, "
                                     f"p95 {fmt_ms(tm['p95_ms'])} ms, n={tm['n']}.")
                        else:
                            L.append(f"  - instantiate: {inst['status']} "
                                     f"({'; '.join(inst.get('errors') or [])}).")
    L += ["", "## Método (resumo; detalhe no docstring do script)", "",
          "- Principal = `*.js`/`*.wasm`/`index*.html` de topo; resto é inventário "
          "(bytes+sha256), salvo `--compress-all`.",
          "- gzip-9 com mtime=0; brotli qualidade 11; sha256 por artefato no JSON.",
          "- JS: `vm.Script` compila sem executar. Wasm: `WebAssembly.compile` + "
          "`instantiate` com imports stubados e declarados. Nada disso é boot.",
          "- Build lido de entrada declarada (`--build-info`/`--build-log`); sem "
          "entrada, não medido. Startup: não medido (navegador).", ""]
    return "\n".join(L)


# ---------------------------------------------------------------- gráfico
def chart(data, out_png):
    """Barras horizontais (baseline zero, rótulo direto) + tempos mediana/min–max."""
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt

    measured = [t for t in data["targets"] if t.get("principal_totals")]
    if not measured:
        return False
    timings = [(t["label"],) + main_timing(t) for t in measured]
    timings = [x for x in timings if x[2]]
    ncols = 2 if timings else 1
    fig, axes = plt.subplots(1, ncols, figsize=(10.5 if ncols == 2 else 7.5, 5.2),
                             gridspec_kw={"width_ratios": [1.35, 1]} if ncols == 2 else None)
    # layout manual: reserva faixa p/ título (topo) e fonte (rodapé) sem
    # sobrepor os rótulos dos eixos (constrained não reserva fig.text)
    fig.subplots_adjust(left=0.16, right=0.97, top=0.84, bottom=0.17,
                        wspace=0.55 if ncols == 2 else 0.2)
    axes = list(axes) if ncols == 2 else [axes]
    fig.patch.set_facecolor("#fffff8")
    for ax in axes:
        ax.set_facecolor("#fffff8")
        ax.spines[["top", "right", "left"]].set_visible(False)
        ax.tick_params(length=0)

    ax = axes[0]
    series = [("bytes", "bruto", "#7a7a7a"), ("gzip9", "gzip-9", "#4e79a7"),
              ("brotli11", "brotli-11", "#335c67")]
    rows, labels, colors, values = [], [], [], []
    y = 0
    for t in reversed(measured):
        for key, name, color in reversed(series):
            v = t["principal_totals"].get(key)
            if v is None:
                continue
            rows.append(y); values.append(v / 1e6); colors.append(color)
            labels.append(f"{t['label']} · {name}")
            y += 1
        y += 0.7  # respiro entre targets
    ax.barh(rows, values, height=0.62, color=colors)
    for r, v in zip(rows, values):
        ax.text(v + max(values) * 0.015, r, f"{v:.2f} MB".replace(".", ","),
                va="center", fontsize=9, family="serif")
    ax.set_yticks(rows, labels, fontsize=9, family="serif")
    ax.set_ylim(min(rows) - 1.1, max(rows) + 1.1)  # respiro: barra não vira bloco
    ax.set_xlim(0, max(values) * 1.22)  # baseline zero, espaço p/ rótulo
    ax.set_xlabel("MB (10⁶ bytes) dos artefatos principais — baseline zero", fontsize=9)
    ax.grid(axis="x", color="#dddddd", linewidth=0.6)
    ax.set_axisbelow(True)

    if timings:
        ax = axes[1]
        ys = list(range(len(timings)))[::-1]
        for yy, (label, op, tm) in zip(ys, timings):
            ax.plot([tm["min_ms"], tm["max_ms"]], [yy, yy], color="#999999", lw=2)
            ax.scatter([tm["median_ms"]], [yy], color="#335c67", zorder=3, s=42)
            ax.text(tm["median_ms"], yy - 0.38,
                    f"mediana {tm['median_ms']:.0f} ms · p95 {tm['p95_ms']:.0f} · n={tm['n']}",
                    va="top", ha="center", fontsize=9, family="serif", color="#335c67")
        ax.set_yticks(ys, [f"{l}\n{o}" for l, o, _ in timings], fontsize=8, family="serif")
        ax.set_ylim(min(ys) - 1.1, max(ys) + 1.1)
        ax.set_xlim(0, max(tm["max_ms"] for _, _, tm in timings) * 1.18)
        ax.set_xlabel("ms em Node — parse JS / compile Wasm (não é boot)", fontsize=9)
        ax.grid(axis="x", color="#dddddd", linewidth=0.6)
        ax.set_axisbelow(True)

    def mb(v):
        return f"{v/1e6:.2f}".replace(".", ",") + " MB"

    first = measured[0]
    tot = first["principal_totals"]
    if len(measured) == 1 and tot.get("brotli11"):
        pct = 100 * tot["brotli11"] / tot["bytes"]
        title = (f"Só o baseline existe: {first['label']} tem "
                 f"{mb(tot['brotli11'])} em brotli-11 "
                 f"({pct:.0f}% do bruto); os demais targets são não medidos")
    else:
        best = min((t for t in measured if t["principal_totals"].get("brotli11")),
                   key=lambda t: t["principal_totals"]["brotli11"], default=first)
        title = (f"Menor download de código: {best['label']} com "
                 f"{mb(best['principal_totals']['brotli11'])} em brotli-11")
    fig.text(0.01, 0.96, title, ha="left", va="top",
             fontsize=12.5, family="serif")
    fig.text(0.01, 0.02,
             "Fonte: compare_targets.py sobre os diretórios rotulados; tempos em VM "
             "compartilhada (ordem de grandeza). Ausente = não medido, fora do gráfico.",
             fontsize=8, color="#666666", family="serif")
    fig.savefig(out_png, dpi=160, facecolor=fig.get_facecolor())
    plt.close(fig)
    return True


# ---------------------------------------------------------------- main
def parse_labelled(items, what):
    out = {}
    for item in items or []:
        if "=" not in item:
            raise SystemExit(f"--{what} espera LABEL=CAMINHO, recebeu: {item!r}")
        label, path = item.split("=", 1)
        out[label] = path
    return out


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    p.add_argument("--target", action="append", required=True,
                   metavar="LABEL=DIR", help="repita por target")
    p.add_argument("--build-info", action="append", metavar="LABEL=JSON")
    p.add_argument("--build-log", action="append", metavar="LABEL=LOG")
    p.add_argument("--artifact", action="append",
                   help="nome de artefato principal (repita; padrão: *.js/*.wasm/index*.html)")
    p.add_argument("--compress-all", action="store_true",
                   help="comprime também artefatos não-principais")
    p.add_argument("--reps", type=int, default=15)
    p.add_argument("--warmup", type=int, default=3)
    p.add_argument("--skip-timing", action="store_true")
    p.add_argument("--out-json")
    p.add_argument("--out-md")
    p.add_argument("--out-png")
    args = p.parse_args(argv)
    args.build_info = parse_labelled(args.build_info, "build-info")
    args.build_log = parse_labelled(args.build_log, "build-log")
    targets_in = []
    for item in args.target:
        if "=" not in item:
            raise SystemExit(f"--target espera LABEL=DIR, recebeu: {item!r}")
        targets_in.append(tuple(item.split("=", 1)))

    node_bin = shutil.which("node")
    load_start = list(os.getloadavg()) if hasattr(os, "getloadavg") else None
    targets = [measure_target(label, d, args, node_bin) for label, d in targets_in]
    node_ver = None
    if node_bin:
        node_ver = subprocess.run([node_bin, "--version"], capture_output=True,
                                  text=True).stdout.strip()
    data = {
        "schema": SCHEMA,
        "generated_at": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "method": ("tamanhos gzip-9/brotli-11 dos artefatos principais; parse/compile/"
                   "instantiate em Node com processo novo por repetição (não é boot); "
                   "build lido de entrada declarada; startup não medido; "
                   "ausente = não medido, nunca zero"),
        "environment": {
            "platform": platform.platform(), "cpu_count": os.cpu_count(),
            "python": platform.python_version(), "node": node_ver,
            "loadavg_start": load_start,
            "loadavg_end": list(os.getloadavg()) if hasattr(os, "getloadavg") else None,
            "note": "VM compartilhada: tempos variam com a carga de outras frentes",
        },
        "targets": targets,
    }
    if args.out_json:
        os.makedirs(os.path.dirname(os.path.abspath(args.out_json)), exist_ok=True)
        with open(args.out_json, "w", encoding="utf-8") as f:
            json.dump(data, f, indent=2, ensure_ascii=False)
            f.write("\n")
    md = to_md(data)
    if args.out_md:
        os.makedirs(os.path.dirname(os.path.abspath(args.out_md)), exist_ok=True)
        open(args.out_md, "w", encoding="utf-8").write(md)
    else:
        sys.stdout.write(md)
    if args.out_png:
        os.makedirs(os.path.dirname(os.path.abspath(args.out_png)), exist_ok=True)
        if not chart(data, args.out_png):
            print("gráfico não gerado: nenhum target medido", file=sys.stderr)
    for t in targets:
        print(f"{t['label']}: {t['status']}", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
