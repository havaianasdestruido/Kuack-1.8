#!/usr/bin/env python3
"""Chart for Bare Metal reduced far tick, from docs/perf/reduced-far-tick.json.

Style follows the dataviz skills (matplotlib + Tufte, originals in the
skills clones) and perfbench/make_perf_charts.py: assertion title, direct
labels instead of a legend, gray + one accent, #fffff8 background, serif,
no top/right spines, zero baseline for bars. Only plots numbers present
in the JSON; the JSON comes from perfbench.ReducedFarTickBench.

Usage:
    PYTHONPATH=~/workspace/kuack-1.8-opt/pylibs python3 \
        perfbench/make_reduced_far_tick_chart.py
"""
import json
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

ROOT = Path(__file__).resolve().parents[1]
DATA = json.loads((ROOT / "docs/perf/reduced-far-tick.json").read_text())
OUT = ROOT / "docs/perf/reduced-far-tick.png"

BG, TEXT, MUTED, GRID = "#fffff8", "#111111", "#666666", "#dddddd"
GRAY, ACCENT = "#7a7a7a", "#4e79a7"  # OFF = gray, ON = accent (as make_perf_charts)

plt.rcParams.update({
    "font.family": "serif",
    "font.serif": ["Palatino", "Palatino Linotype", "Georgia", "DejaVu Serif"],
    "figure.facecolor": BG, "axes.facecolor": BG, "savefig.facecolor": BG,
    "axes.edgecolor": "#cccccc", "text.color": TEXT,
    "axes.labelcolor": MUTED, "xtick.color": MUTED, "ytick.color": TEXT,
})

w = DATA["workload"]
off, on = DATA["entity_ticks_off"], DATA["entity_ticks_on"]
phases = DATA["phase_counts_sequential_ids"]
per_tick = DATA["per_tick_on"]

fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(10, 4.6), layout=None,
                               gridspec_kw={"width_ratios": [1.15, 1],
                                            "wspace": 0.22})
fig.subplots_adjust(left=0.07, right=0.98, top=0.78, bottom=0.18)

fig.suptitle(
    "Reduced far tick cuts entity ticks by %.1f%%, flat every tick"
    % DATA["entity_tick_reduction_pct"],
    fontsize=15, fontweight="bold", x=0.02, y=0.97, ha="left", va="top")
fig.text(0.02, 0.905,
         "%s synthetic entities (%s near, %s far-critical, %s far) x %s ticks, "
         "decision cost %.2f ns/op ON"
         % (f"{w['entities']:,}", f"{w['near_le_32_blocks']:,}",
            w["far_critical"], f"{w['far_33_to_128_blocks']:,}", w["ticks"],
            DATA["decision_ns_per_op"]["on"]),
         fontsize=10, color=MUTED, ha="left", va="top")

# Panel 1: total entity ticks OFF vs ON (horizontal bars, direct labels)
bars = ax1.barh(["ON", "OFF"], [on, off], color=[ACCENT, GRAY], height=0.45)
ax1.set_xlim(0, off * 1.28)
ax1.set_xlabel("entity ticks executed over %s ticks" % w["ticks"], fontsize=10)
ax1.xaxis.set_major_formatter(lambda v, _: f"{v/1e6:.1f}M" if v else "0")
for bar, value in zip(bars, [on, off]):
    ax1.text(value + off * 0.02, bar.get_y() + bar.get_height() / 2,
             f"{value:,}", va="center", fontsize=11)
ax1.annotate("-%s%%" % DATA["entity_tick_reduction_pct"],
             xy=(on, 0), xytext=(on * 0.45, 0.45), fontsize=12,
             color=ACCENT, fontweight="bold")

# Panel 2: far entities per phase -- the no-spike evidence
bars2 = ax2.bar([str(i) for i in range(len(phases))], phases,
                color=ACCENT, width=0.6)
ax2.set_ylim(0, max(phases) * 1.25)
ax2.set_xlabel("phase (entity-id hash mod %s)" % w["interval"], fontsize=10)
ax2.set_ylabel("far entities ticking", fontsize=10)
for bar, value in zip(bars2, phases):
    ax2.text(bar.get_x() + bar.get_width() / 2, value + max(phases) * 0.03,
             f"{value:,}", ha="center", fontsize=11)
ax2.text(0.5, 0.93,
         "per tick ON: min = mean = max = %s\n(no synchronised spike tick)"
         % f"{per_tick['max']:,}",
         transform=ax2.transAxes, ha="center", fontsize=10, color=MUTED)

for ax in (ax1, ax2):
    ax.spines[["top", "right"]].set_visible(False)
    ax.tick_params(length=0, pad=6)
    ax.set_axisbelow(True)
ax1.grid(axis="x", color=GRID, linewidth=0.6)
ax2.grid(axis="y", color=GRID, linewidth=0.6)

fig.text(0.02, 0.02,
         "Source: perfbench.ReducedFarTickBench (production decision class, "
         "standalone JVM) -> docs/perf/reduced-far-tick.json. "
         "Ticks avoided, not browser FPS.",
         fontsize=8, color=MUTED, ha="left")

fig.savefig(OUT, dpi=200, facecolor=fig.get_facecolor())
print("wrote", OUT)
