#!/usr/bin/env python3
"""Chart for the profiler-overlay overhead benchmark.

Reads docs/perf/profiler-overlay-bench.json (written by
perfbench.ProfilerOverlayBench bench) and writes
docs/perf/profiler-overlay-bench.png.

Style follows the dataviz skills the project adopted: takeaway title,
direct labels instead of a legend, gray bars with one accent, off-white
#fffff8 background, serif type, no top/right spines, zero baseline on the
linear panel and an explicitly labelled log scale on the kernel panel.
"""
import json
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "docs/perf/profiler-overlay-bench.json"
OUT = ROOT / "docs/perf/profiler-overlay-bench.png"
BG = "#fffff8"
GRAY = "#7a7a7a"
ACCENT = "#b03a2e"
INK = "#111111"
MUTED = "#666666"


def main():
    data = json.loads(DATA.read_text(encoding="utf-8"))
    results = {r["label"]: r["nsPerOp"] for r in data["results"]}

    off = results["frame overhead OFF (level 0)"] / 1000.0
    level1 = results["frame overhead level 1 (console)"] / 1000.0
    level2 = results["frame overhead level 2 (overlay)"] / 1000.0
    delta = level2 - level1

    kernel_labels = [
        "draw hook branch OFF",
        "draw hook count ON",
        "bucketFor miss (generic profiler path)",
        "ring push (600 cap)",
        "text refresh amortized /frame (every 30)",
        "summarize 600 (mean/median/p95/p99)",
        "text refresh (15 lines)",
        "snapshot JSON (600 samples)",
    ]
    kernel_values = [results[label] for label in kernel_labels]
    kernel_short = [
        "draw branch OFF",
        "draw count ON",
        "bucket lookup (miss)",
        "ring push",
        "text refresh /frame (amort.)",
        "summarize 600 samples",
        "text refresh (every 30f)",
        "snapshot JSON (on demand)",
    ]

    plt.rcParams["font.family"] = "serif"
    plt.rcParams["font.serif"] = ["DejaVu Serif", "Georgia", "serif"]
    fig, (ax_frame, ax_kernel) = plt.subplots(
        1, 2, figsize=(10.5, 4.6), layout=None,
        gridspec_kw={"width_ratios": [1.0, 1.35], "wspace": 0.42},
    )
    fig.patch.set_facecolor(BG)
    fig.subplots_adjust(left=0.07, right=0.97, top=0.78, bottom=0.16)

    fig.text(
        0.07, 0.94,
        "Overlay adds %.1f µs/frame over the console profiler; OFF costs ~%.0f ns" % (delta, off * 1000),
        fontsize=14.5, fontweight="bold", color=INK, ha="left", va="top",
    )
    fig.text(
        0.07, 0.885,
        "Synthetic frame on Temurin 17 JVM (9 bucketed + 20 generic sections, 500 draw calls, no game work).\n"
        "Level 2 total is %.2f%% of a 16.7 ms frame." % (level2 / 16700.0 * 100),
        fontsize=9.5, color=MUTED, ha="left", va="top",
    )

    # Left: whole-frame overhead by level, linear, zero baseline.
    labels = ["OFF\n(level 0)", "console\n(level 1)", "overlay\n(level 2)"]
    values = [off, level1, level2]
    colors = [GRAY, GRAY, ACCENT]
    bars = ax_frame.bar(labels, values, color=colors, width=0.62)
    ax_frame.set_facecolor(BG)
    ax_frame.set_title("Frame overhead, µs/frame", fontsize=11, color=INK, loc="left")
    ax_frame.set_ylim(0, max(values) * 1.22)
    for bar, value in zip(bars, values):
        ax_frame.text(
            bar.get_x() + bar.get_width() / 2, value + max(values) * 0.03,
            "%.2f" % value if value < 1 else "%.1f" % value,
            ha="center", va="bottom", fontsize=10, color=INK,
        )
    ax_frame.tick_params(length=0, labelsize=9.5, colors=MUTED)
    ax_frame.grid(axis="y", color="#000000", alpha=0.08, linewidth=0.6)
    ax_frame.set_axisbelow(True)
    for spine in ("top", "right", "left"):
        ax_frame.spines[spine].set_visible(False)
    ax_frame.spines["bottom"].set_color("#cccccc")
    ax_frame.set_yticks([])

    # Right: kernel operations, log scale (labelled), sorted ascending.
    order = sorted(range(len(kernel_values)), key=lambda i: kernel_values[i])
    sorted_labels = [kernel_short[i] for i in order]
    sorted_values = [kernel_values[i] for i in order]
    y = range(len(sorted_values))
    ax_kernel.barh(list(y), sorted_values, color=GRAY, height=0.58)
    ax_kernel.set_facecolor(BG)
    ax_kernel.set_title("Kernel operations, ns/op (log scale)", fontsize=11, color=INK, loc="left")
    ax_kernel.set_xscale("log")
    ax_kernel.set_xlim(0.05, max(sorted_values) * 6)
    ax_kernel.set_yticks(list(y))
    ax_kernel.set_yticklabels(sorted_labels, fontsize=9.5, color=INK)
    for yi, value in zip(y, sorted_values):
        label = "%.2f" % value if value < 10 else ("%.0f" % value if value < 1000 else "%.1fk" % (value / 1000.0))
        ax_kernel.text(value * 1.25, yi, label, va="center", ha="left", fontsize=9.5, color=INK)
    ax_kernel.tick_params(length=0, labelsize=9, colors=MUTED)
    ax_kernel.grid(axis="x", color="#000000", alpha=0.08, linewidth=0.6)
    ax_kernel.set_axisbelow(True)
    for spine in ("top", "right", "left"):
        ax_kernel.spines[spine].set_visible(False)
    ax_kernel.spines["bottom"].set_color("#cccccc")

    fig.text(
        0.07, 0.035,
        "Source: docs/perf/profiler-overlay-bench.json · perfbench.ProfilerOverlayBench (median of 7 trials). "
        "Browser/TeaVM costs differ; GPU time is not measured.",
        fontsize=8.5, color=MUTED, ha="left", va="bottom",
    )
    fig.savefig(OUT, dpi=200, facecolor=fig.get_facecolor())
    print("wrote", OUT)


if __name__ == "__main__":
    main()
