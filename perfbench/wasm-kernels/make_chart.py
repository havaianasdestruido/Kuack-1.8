#!/usr/bin/env python3
"""Chart for docs/perf/wasm-kernels.json -> docs/perf/wasm-kernels.png.

Style per the original skills read for this task:
  ~/workspace/skills-sources/holtzy-dataviz-skills/matplotlib/SKILL.md
  ~/workspace/skills-sources/caylent-tufte-data-viz/SKILL.md (+ rules/matplotlib.md)
  ~/workspace/skills-sources/holtzy-dataviz-skills/roast-my-chart/SKILL.md
Takeaway title, zero baseline for bars, direct labels instead of a legend,
#fffff8 background, serif type, gray context with one accent, reference line
at speedup 1.0 (parity), losses (if any in the data) drawn in muted red so a
defeat cannot hide. Run after harness.js:
  python3 perfbench/wasm-kernels/make_chart.py
"""
import json
import os

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
JSON_IN = os.path.join(ROOT, "docs", "perf", "wasm-kernels.json")
PNG_OUT = os.path.join(ROOT, "docs", "perf", "wasm-kernels.png")

BG = "#fffff8"
TEXT = "#111111"
MUTED = "#666666"
ACCENT = "#4e79a7"   # steel blue: WASM speedup
LOSS = "#e15759"     # muted red: WASM slower than JS
PARITY = "#999999"

plt.rcParams.update({
    "font.family": "serif",
    "font.serif": ["Palatino", "Palatino Linotype", "Georgia", "DejaVu Serif"],
    "font.size": 11,
    "figure.facecolor": BG,
    "axes.facecolor": BG,
    "axes.edgecolor": "#cccccc",
    "axes.linewidth": 0.5,
    "axes.labelcolor": MUTED,
    "xtick.color": "#999999",
    "ytick.color": "#999999",
    "xtick.labelsize": 10,
    "ytick.labelsize": 10,
    "savefig.facecolor": BG,
})

PANELS = [
    ("ao", "AO face math\n(faces/batch)"),
    ("aabb", "AABB sweep, 8 colliders\n(sweeps/batch)"),
    ("gamma", "Gamma blend, tables resident\n(texels/batch)"),
]


def fmt_size(n):
    if n >= 1024 * 1024:
        return f"{n // (1024 * 1024)}M"
    if n in (1024, 4096, 65536):
        return f"{n // 1024}k"
    if n >= 1000:
        return f"{round(n / 1000)}k"
    return str(n)


def main():
    with open(JSON_IN) as fh:
        data = json.load(fh)
    rows = {(r["kernel"], r["batchSize"]): r for r in data["benchmarks"]}

    fig, axes = plt.subplots(1, 3, figsize=(10.5, 5.4), sharex=True,
                             layout=None)
    fig.subplots_adjust(left=0.07, right=0.97, top=0.72, bottom=0.20,
                        wspace=0.32)

    xmax = 0.0
    for ax, (kernel, title) in zip(axes, PANELS):
        sizes = sorted(n for (k, n) in rows if k == kernel)
        speedups = [rows[(kernel, n)]["speedupMedian"] for n in sizes]
        xmax = max(xmax, max(speedups))
        y = range(len(sizes))
        colors = [ACCENT if s >= 1.0 else LOSS for s in speedups]
        ax.barh(list(y), speedups, height=0.55, color=colors)
        ax.axvline(1.0, color=PARITY, linewidth=0.9, linestyle=(0, (4, 3)),
                   zorder=0)
        for yi, s in zip(y, speedups):
            ax.text(s + 0.05, yi, f"{s:.2f}x", va="center", ha="left",
                    fontsize=10.5, color=TEXT)
        ax.set_yticks(list(y))
        ax.set_yticklabels([fmt_size(n) for n in sizes])
        ax.invert_yaxis()
        ax.set_title(title, fontsize=11.5, color=TEXT, loc="left", pad=10)
        for spine in ("top", "right", "left"):
            ax.spines[spine].set_visible(False)
        ax.tick_params(length=0, pad=6)
        ax.set_axisbelow(True)
        ax.grid(axis="x", color="#eeeeee", linewidth=0.6)
    for ax in axes:
        ax.set_xlim(0, xmax * 1.22)
    fig.text(0.52, 0.125,
             "median speedup, JS time / WASM time, marshalling included (dashed = parity)",
             fontsize=10.5, color=MUTED, ha="center", va="top")

    fig.text(0.07, 0.97,
             "WASM beats the JS twin at every batch size — narrowly for AABB",
             fontsize=16.5, color=TEXT, ha="left", va="top")
    fig.text(0.07, 0.915,
             "Median of 21 interleaved samples per point, Node harness; "
             "WASM time includes copying typed arrays in and out.",
             fontsize=11, color=MUTED, ha="left", va="top")
    fig.text(0.07, 0.02,
             "Source: docs/perf/wasm-kernels.json (perfbench/wasm-kernels/harness.js).\n"
             "JS baseline is the bit-exact twin (Math.fround per float32 op); "
             "TeaVM-style double JS is closer — see README.",
             fontsize=8.8, color=MUTED, ha="left", va="bottom", wrap=True)

    fig.savefig(PNG_OUT, dpi=180)
    print("wrote", os.path.relpath(PNG_OUT, ROOT))


if __name__ == "__main__":
    main()
