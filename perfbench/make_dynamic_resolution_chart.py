#!/usr/bin/env python3
"""Chart for Bare Metal dynamic resolution from docs/perf/dynamic-resolution.json.

Regenerate: node perfbench/js/bench_dynamic_resolution.js
            PYTHONPATH=<pylibs> python3 perfbench/make_dynamic_resolution_chart.py

Model + simulation only (see the JSON "method"); no browser FPS is claimed.
"""
import json
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt

ROOT = Path(__file__).resolve().parents[1]
DATA = json.loads((ROOT / "docs/perf/dynamic-resolution.json").read_text())
OUT = ROOT / "docs/perf/dynamic-resolution.png"

BG = "#fffff8"
INK = "#111111"
GRAY = "#666666"
ACCENT = "#e41a1c"
plt.rcParams.update({
    "font.family": "serif",
    "font.serif": ["ET Book", "Palatino Linotype", "Palatino", "Georgia", "DejaVu Serif"],
    "text.color": INK,
    "axes.edgecolor": "#cccccc",
    "axes.labelcolor": INK,
    "xtick.color": GRAY,
    "ytick.color": GRAY,
    "figure.facecolor": BG,
    "axes.facecolor": BG,
    "savefig.facecolor": BG,
})

scales = DATA["constants"]["stepScales"]
heavy = DATA["simulations"]["heavy"]
row75 = next(r for r in DATA["pixelModel"]
             if r["display"] == "1920x1080" and r["scale"] == heavy["finalScale"])

fig, (ax1, ax2) = plt.subplots(2, 1, figsize=(10, 6.7), layout="constrained")
fig.suptitle(
    f"Heavy load settles at {heavy['finalScale']}x in {heavy['settleFrame']} frames "
    f"and stays — {row75['pixelsSavedPercent']:.0f}% fewer world pixels at 1080p",
    fontsize=15, fontweight="bold", x=0.02, ha="left",
)

# Panel A: world pixels per frame by scale (model), direct labels, zero baseline.
for display, color, width in (("3840x2160", "#bbbbbb", 1.5), ("1920x1080", GRAY, 2.0)):
    rows = [r for r in DATA["pixelModel"] if r["display"] == display]
    xs = [r["scale"] for r in rows]
    ys = [r["worldPixels"] / 1e6 for r in rows]
    ax1.plot(xs, ys, color=color, linewidth=width, marker="o", markersize=3.5)
    ax1.annotate(f"{display}  {ys[0]:.2f} Mpx", (xs[0], ys[0]),
                 textcoords="offset points", xytext=(6, 4), fontsize=10, color=color)
ax1.scatter([heavy["finalScale"]], [row75["worldPixels"] / 1e6],
            color=ACCENT, s=55, zorder=5)
ax1.annotate(f"settled step {heavy['finalScale']}x: {row75['worldPixels'] / 1e6:.2f} Mpx",
             (heavy["finalScale"], row75["worldPixels"] / 1e6),
             textcoords="offset points", xytext=(-8, 12), fontsize=10.5, color=ACCENT)
ax1.set_xlim(1.04, 0.44)  # native on the left, cheaper to the right
ax1.set_ylim(0, 9.2)
ax1.set_xticks(scales)
ax1.set_xticklabels([f"{s}x" for s in scales])
ax1.set_ylabel("world pixels / frame (millions, modelled)")
ax1.set_title("Pixel cost by internal scale (HUD stays native; blit touches native pixels once)",
              fontsize=11, loc="left", color=GRAY)

# Panel B: simulated step trace, heavy then light (recovery), direct labels.
trace = DATA["traces"]["recoverySteps"]
frames = range(len(trace))
ax2.step(frames, [scales[s] for s in trace], where="post", color=GRAY, linewidth=1.8)
ax2.axvline(600, color="#dddddd", linewidth=1)
ax2.annotate("load drops\n(frame 600)", (600, 0.98), fontsize=10, color=GRAY,
             ha="left", va="top", xytext=(6, 0), textcoords="offset points")
ax2.annotate(f"settles {heavy['finalScale']}x, no oscillation",
             (300, heavy["finalScale"]), fontsize=10.5, color=ACCENT,
             xytext=(0, -16), textcoords="offset points", ha="center")
ax2.scatter([heavy["settleFrame"]], [heavy["finalScale"]], color=ACCENT, s=45, zorder=5)
ax2.annotate("probes back to 1.0x", (1500, 1.0), fontsize=10.5, color=GRAY,
             xytext=(0, 8), textcoords="offset points", ha="center")
ax2.set_xlim(0, len(trace))
ax2.set_ylim(0.68, 1.06)
ax2.set_yticks(scales)
ax2.set_yticklabels([f"{s}x" for s in scales])
ax2.set_xlabel("frame (simulated: 26 ms @1.0x heavy, then 10 ms @1.0x light, +/-8% noise)")
ax2.set_ylabel("internal scale")
ax2.set_title("Controller trace: two downscales, hold, slow probe back up",
              fontsize=11, loc="left", color=GRAY)

for ax in (ax1, ax2):
    ax.spines[["top", "right"]].set_visible(False)
    ax.tick_params(length=0, pad=6)
    ax.set_axisbelow(True)
    ax.grid(axis="y", color="#eeeeee", linewidth=0.7)

fig.text(0.02, -0.01,
         "Source: perfbench/js/bench_dynamic_resolution.js -> docs/perf/dynamic-resolution.json. "
         "Pixels modelled, trace simulated, decision cost measured "
         f"({DATA['decisionCostNsPerOp']} ns/op, Node replica). Browser FPS not measured.",
         fontsize=8.5, color=GRAY, ha="left")
fig.savefig(OUT, dpi=160, bbox_inches="tight")
print(f"wrote {OUT.relative_to(ROOT)}")
