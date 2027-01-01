#!/usr/bin/env python3
"""Gráficos de performance (matplotlib) a partir de JSON de resultados.

Estilo: skills dataviz-matplotlib + tufte-data-viz (originais nos clones):
barras horizontais ordenadas, rótulo direto no fim da barra (sem legenda),
cinza + um acento, fundo #fffff8, serifada, sem spines topo/direita,
grid só no eixo quantitativo e atrás das marcas. Barras sempre com
baseline zero (magnitude) — range-frame do Tufte vale para linha/ponto,
não para comprimento de barra.

Entradas:
  --ab antes-depois.json   saída de ab_harness.py com "comparison"
                           (ou dois arquivos de resultado via --before/--after)
  --baseline baseline.json {"results":[{"label","unit","samples"|"value"}]}
  --frametimes run.json    JSON do coletor JS (frametimes_ms) ou results[].samples
  --example                marca EXEMPLO no título (dados sintéticos de demo)

Uso:
    python3 perfbench/make_perf_charts.py --baseline docs/perf/baseline-particle-collision.json
    python3 perfbench/make_perf_charts.py --ab docs/perf/ab.json --outdir docs/perf
    python3 perfbench/make_perf_charts.py --frametimes run.json --example

Nunca inventa número: só plota o que está no JSON de entrada. Título afirma
achado só quando há comparação antes/depois; baseline sozinho ganha título
descritivo + fonte no subtítulo.
"""
from __future__ import annotations

import argparse
import json
import os
import sys
import textwrap

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ab_harness import compare, load, stats  # noqa: E402

BG, TEXT, MUTED, GRID = "#fffff8", "#111111", "#666666", "#dddddd"
GRAY, ACCENT = "#7a7a7a", "#4e79a7"  # antes = cinza, depois = acento (fixo entre figuras)

plt.rcParams.update({
    "font.family": "serif",
    "font.serif": ["Palatino", "Palatino Linotype", "Georgia", "DejaVu Serif"],
    "figure.facecolor": BG, "axes.facecolor": BG, "savefig.facecolor": BG,
    "axes.edgecolor": "#cccccc", "text.color": TEXT,
    "axes.labelcolor": MUTED, "xtick.color": MUTED, "ytick.color": TEXT,
})


def _clean(ax, grid_axis="x"):
    for side in ("top", "right", "left"):
        ax.spines[side].set_visible(False)
    ax.spines["bottom"].set_color("#cccccc")
    ax.tick_params(length=0, pad=6)
    ax.set_axisbelow(True)
    ax.grid(axis=grid_axis, color=GRID, linewidth=0.6)


def _header(fig, ax, title, subtitle):
    # suptitle + título do eixo: o layout constrained reserva o espaço,
    # fig.text solto sobrepunha o plot (visto na inspeção visual).
    fig.suptitle(title, fontsize=15, x=0.02, ha="left", color=TEXT)
    ax.set_title(textwrap.fill(subtitle, 96), fontsize=10.5, loc="left", color=MUTED, pad=8)


def chart_ab(comp: dict, out: str, example: bool) -> str:
    rows = [(label, r) for label, r in comp.items() if "error" not in r]
    if not rows:
        raise ValueError("comparação sem linhas válidas")
    rows.sort(key=lambda kv: kv[1]["before"]["median"], reverse=True)
    unit = rows[0][1]["unit"]
    fig, ax = plt.subplots(figsize=(9, 1.6 + 0.85 * len(rows)), layout="constrained")
    y = range(len(rows))
    before = [r["before"]["median"] for _l, r in rows]
    after = [r["after"]["median"] for _l, r in rows]
    ax.barh([i + 0.21 for i in y], before, height=0.38, color=GRAY)
    ax.barh([i - 0.21 for i in y], after, height=0.38, color=ACCENT)
    xmax = max(before + after)
    for i, (_label, r) in enumerate(rows):
        ax.text(r["before"]["median"] + xmax * 0.015, i + 0.21,
                f"antes {r['before']['median']:,.1f}", va="center", fontsize=10, color=MUTED)
        ax.text(r["after"]["median"] + xmax * 0.015, i - 0.21,
                f"depois {r['after']['median']:,.1f}  ({r['delta_pct_median']:+.1f}%)",
                va="center", fontsize=10, color=ACCENT)
    ax.set_yticks(list(y), [label for label, _r in rows], fontsize=10.5)
    ax.set_xlim(0, xmax * 1.38)
    ax.invert_yaxis()
    ax.set_xlabel(f"mediana ({unit}) — menor é melhor", fontsize=10.5)
    _clean(ax)
    deltas = [r["delta_pct_median"] for _l, r in rows]
    tag = "EXEMPLO — " if example else ""
    title = (f"{tag}Depois {'mais rápido' if max(deltas) < 0 else 'misto'}: "
             f"mediana {min(deltas):+.1f}% a {max(deltas):+.1f}%")
    _header(fig, ax, title, "antes (cinza) vs depois (azul), mediana por caso; % = variação da mediana")
    fig.savefig(out, dpi=150)
    plt.close(fig)
    return out


def chart_baseline(results: list[dict], out: str, source_note: str, example: bool) -> str:
    rows = sorted(((r["label"], r["unit"], stats(r["samples"])["median"]) for r in results),
                  key=lambda t: t[2], reverse=True)
    unit = rows[0][1]
    fig, ax = plt.subplots(figsize=(9, 1.6 + 0.7 * len(rows)), layout="constrained")
    values = [v for _l, _u, v in rows]
    ax.barh(range(len(rows)), values, height=0.55, color=GRAY)
    for i, v in enumerate(values):
        ax.text(v + max(values) * 0.015, i, f"{v:,.1f} {unit}",
                va="center", fontsize=10.5, color=TEXT)
    ax.set_yticks(range(len(rows)), [label for label, _u, _v in rows], fontsize=10.5)
    ax.set_xlim(0, max(values) * 1.32)
    ax.invert_yaxis()
    ax.set_xlabel(f"mediana ({unit}) — menor é melhor", fontsize=10.5)
    _clean(ax)
    tag = "EXEMPLO — " if example else ""
    _header(fig, ax, f"{tag}Baseline medido (sem comparação ainda)", source_note)
    fig.savefig(out, dpi=150)
    plt.close(fig)
    return out


def chart_frametime(samples: list[float], out: str, label: str, example: bool) -> str:
    st = stats(samples)
    # Bins de 1 ms até o p99 (cauda além disso vira anotação, não eixo infinito).
    hi = max(st["p99"], st["median"] * 1.5)
    bins = [i * 1.0 for i in range(int(hi) + 2)]
    fig, ax = plt.subplots(figsize=(9, 5.2), layout="constrained")
    ax.hist([s for s in samples if s <= hi], bins=bins, color=GRAY, edgecolor=BG, linewidth=0.4)
    ax.set_xlim(max(0.0, int(st["min"]) - 1), hi + 1)
    for (q, color), frac in zip((("median", ACCENT), ("p95", "#e15759"),
                                 ("p99", "#e15759")), (0.97, 0.86, 0.97)):
        ax.axvline(st[q], color=color, linewidth=1.2,
                   linestyle="-" if q == "median" else "--")
        ax.text(st[q], ax.get_ylim()[1] * frac, f" {q} {st[q]:.1f} ms",
                fontsize=10, color=color, va="top")
    for ms, name in ((1000 / 60, "60 fps"), (1000 / 30, "30 fps")):
        if ms < hi:
            ax.axvline(ms, color="#bbbbbb", linewidth=0.8, linestyle=":")
            ax.text(ms, ax.get_ylim()[1] * 0.55, f" {name}", fontsize=9, color=MUTED)
    ax.set_xlabel("frametime (ms), bins de 1 ms — menor é melhor", fontsize=10.5)
    ax.set_ylabel("frames", fontsize=10.5)
    _clean(ax, grid_axis="y")
    tag = "EXEMPLO (dados sintéticos) — " if example else ""
    _header(fig, ax, f"{tag}Distribuição de frametime: {label}",
            f"n={st['n']} frames, média {st['mean']:.1f} ms, máx {st['max']:.1f} ms; "
            "histograma cortado no p99")
    fig.savefig(out, dpi=150)
    plt.close(fig)
    return out


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__,
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--ab", help="JSON do ab_harness com 'comparison'")
    ap.add_argument("--before"), ap.add_argument("--after")
    ap.add_argument("--baseline", help="JSON de resultados (baseline)")
    ap.add_argument("--frametimes", help="JSON do coletor JS")
    ap.add_argument("--outdir", default="docs/perf")
    ap.add_argument("--example", action="store_true", help="marca EXEMPLO nos títulos")
    args = ap.parse_args()
    os.makedirs(args.outdir, exist_ok=True)
    made = []
    if args.ab:
        comp = json.load(open(args.ab, encoding="utf-8"))["comparison"]
        made.append(chart_ab(comp, os.path.join(args.outdir, "ab-median.png"), args.example))
    if args.before and args.after:
        comp = compare(load(args.before), load(args.after))
        made.append(chart_ab(comp, os.path.join(args.outdir, "ab-median.png"), args.example))
    if args.baseline:
        data = json.load(open(args.baseline, encoding="utf-8"))
        note = data.get("source", f"fonte: {args.baseline}")
        made.append(chart_baseline(load(args.baseline),
                                   os.path.join(args.outdir, "baseline-median.png"),
                                   note, args.example))
    if args.frametimes:
        data = json.load(open(args.frametimes, encoding="utf-8"))
        samples = data.get("frametimes_ms") or load(args.frametimes)[0]["samples"]
        made.append(chart_frametime(samples, os.path.join(args.outdir, "frametime-dist.png"),
                                    data.get("label", "run"), args.example))
    if not made:
        ap.error("passe --ab, --before/--after, --baseline ou --frametimes")
    for path in made:
        print(path)
    return 0


if __name__ == "__main__":
    sys.exit(main())
