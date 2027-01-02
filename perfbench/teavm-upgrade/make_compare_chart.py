#!/usr/bin/env python3
"""Gráfico comparativo final do spike TeaVM (substitui o de baseline).

Lê o JSON gerado por compare_targets.py (schema teavm-upgrade-compare/1) e
desenha: (esquerda) barras horizontais bruto/gzip-9/brotli-11 dos artefatos
principais, baseline zero, rótulo direto em cada barra, sem legenda;
(direita) todos os runs individuais de parse JS / compile Wasm em Node
(strip plot, n declarado), mediana e p95 marcados. Parse/compile não é boot.

Estilo: fundo #fffff8, serif, sem spines top/right/left, título-afirmação,
grid leve só no eixo quantitativo. Uso:
  python3 make_compare_chart.py <compare.json> <saida.png>
"""
import json
import sys

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402

BG = "#fffff8"
SERIES = [("bytes", "bruto", "#7a7a7a"), ("gzip9", "gzip-9", "#4e79a7"),
          ("brotli11", "brotli-11", "#335c67")]
OP_LABEL = {"0.9.2-js": "parse JS", "0.17.1-js": "parse JS",
            "0.17.1-wasmgc": "compile Wasm"}


def timing_of(target):
    for art in target["artifacts"]:
        for key in ("parse", "compile_instantiate"):
            if key in art and art[key].get("timing"):
                return art[key]["timing"]
    return None


def mb(v):
    return f"{v / 1e6:.2f}".replace(".", ",") + " MB"


def main():
    data = json.load(open(sys.argv[1]))
    out_png = sys.argv[2]
    targets = [t for t in data["targets"] if t.get("principal_totals")]
    base = targets[0]["principal_totals"]
    wasm = targets[-1]["principal_totals"]
    gz_pct = 100 * (wasm["gzip9"] / base["gzip9"] - 1)

    fig, axes = plt.subplots(1, 2, figsize=(12.0, 6.0),
                             gridspec_kw={"width_ratios": [1.45, 1]})
    fig.subplots_adjust(left=0.165, right=0.98, top=0.79, bottom=0.17,
                        wspace=0.48)
    fig.patch.set_facecolor(BG)
    for ax in axes:
        ax.set_facecolor(BG)
        ax.spines[["top", "right", "left"]].set_visible(False)
        ax.spines["bottom"].set_color("#cccccc")
        ax.tick_params(length=0)
        ax.grid(axis="x", color="#dddddd", linewidth=0.6)
        ax.set_axisbelow(True)

    # --- esquerda: tamanhos (ordem de domínio: baseline -> JS novo -> WasmGC)
    ax = axes[0]
    rows, labels, colors, values = [], [], [], []
    y = 0
    for t in reversed(targets):
        for key, name, color in reversed(SERIES):
            v = t["principal_totals"][key]
            rows.append(y); values.append(v / 1e6); colors.append(color)
            labels.append(f"{t['label']} · {name}")
            y += 1
        y += 0.8
    ax.barh(rows, values, height=0.62, color=colors)
    for r, v in zip(rows, values):
        ax.text(v + max(values) * 0.012, r, mb(v * 1e6), va="center",
                fontsize=9.5, family="serif", color="#111111")
    ax.set_yticks(rows, labels, fontsize=9.5, family="serif")
    ax.set_ylim(min(rows) - 1.0, max(rows) + 1.0)
    ax.set_xlim(0, max(values) * 1.24)  # baseline zero + espaço p/ rótulo
    ax.set_xticks([0, 5, 10, 15])
    ax.set_xlabel("MB (10⁶ bytes) — classes + index.html",
                  fontsize=9.5, family="serif", color="#666666")
    ax.set_title("Tamanho: bruto cai, fio WasmGC sobe", loc="left",
                 fontsize=11.5, family="serif", color="#111111")

    # --- direita: runs individuais de parse/compile (distribuição visível)
    ax = axes[1]
    ys = [i * 1.7 for i in range(len(targets))][::-1]
    for yy, t in zip(ys, targets):
        tm = timing_of(t)
        runs = tm["runs_ms"]
        # jitter vertical determinístico (sem aleatório: reproduzível)
        jitter = [((i * 37) % 11 - 5) / 22.0 for i in range(len(runs))]
        ax.scatter(runs, [yy + j for j in jitter], s=22, color="#4e79a7",
                   alpha=0.55, edgecolors="none", zorder=2)
        ax.plot([tm["median_ms"]] * 2, [yy - 0.34, yy + 0.34],
                color="#335c67", lw=2.4, zorder=3)
        ax.plot([tm["p95_ms"]] * 2, [yy - 0.22, yy + 0.22],
                color="#f28e2b", lw=2.0, zorder=3)
        lx = tm["median_ms"] if tm["median_ms"] > 150 else 95
        ax.text(lx, yy + 0.58,
                f"mediana {tm['median_ms']:.0f} ms · p95 {tm['p95_ms']:.0f}"
                f" · n={tm['n']}",
                va="bottom", ha="center", fontsize=9.5, family="serif",
                color="#335c67")
    ax.set_yticks(ys, [f"{t['label']}\n{OP_LABEL.get(t['label'], '')}"
                       for t in targets], fontsize=9.5, family="serif")
    ax.set_ylim(min(ys) - 0.75, max(ys) + 1.05)
    xmax = max(max(timing_of(t)["runs_ms"]) for t in targets)
    ax.set_xlim(0, xmax * 1.12)
    ax.set_xlabel("ms em Node por run — parse/compile, não é boot",
                  fontsize=9.5, family="serif", color="#666666")
    ax.set_title("Tempo Node: Wasm compila rápido", loc="left",
                 fontsize=11.5, family="serif", color="#111111")

    title = (f"WasmGC é o menor bruto, mas o maior no fio: gzip-9 "
             f"{gz_pct:.0f}% acima do baseline 0.9.2")
    fig.text(0.015, 0.965, title, ha="left", va="top", fontsize=15,
             family="serif", color="#111111")
    fig.text(0.015, 0.905,
             "JS 0.17.1 é o menor download (brotli-11 1,76 MB); WasmGC compila "
             "em ~64 ms, mas baixa 4,03 MB em gzip-9. Instantiate/boot: não medidos.",
             ha="left", va="top", fontsize=10.5, family="serif", color="#666666")
    env = data["environment"]
    fig.text(0.015, 0.02,
             f"Fonte: compare_targets.py, mesma invocação, Node {env['node']}, "
             f"loadavg {env['loadavg_start'][0]:.2f}→{env['loadavg_end'][0]:.2f} "
             "(VM compartilhada; tempos = ordem de grandeza).\n"
             "Pontos = runs crus (n=21/target); traço escuro = mediana, "
             "laranja = p95. Baseline zero nos dois painéis.",
             ha="left", va="bottom", fontsize=8.5, family="serif",
             color="#666666")
    fig.savefig(out_png, dpi=160, facecolor=fig.get_facecolor())
    print(f"wrote {out_png}")


if __name__ == "__main__":
    main()
