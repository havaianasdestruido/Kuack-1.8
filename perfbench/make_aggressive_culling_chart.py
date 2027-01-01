"""Chart for Bare Metal aggressive culling dispatch counts.

Reads docs/perf/aggressive-culling.json (produced by
perfbench/js/bench_aggressive_culling.js) and writes
docs/perf/aggressive-culling.png. Bars are indexed to OFF = 100 because
the three dispatch counts differ by an order of magnitude; every bar is
directly labelled with its raw count. Synthetic-scene dispatch counts
only -- no FPS claim (see the JSON proxyLimits).

Run: python3 perfbench/make_aggressive_culling_chart.py
"""
import json
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

ROOT = Path(__file__).resolve().parents[1]
DATA = json.loads((ROOT / "docs/perf/aggressive-culling.json").read_text())
# R=12, tile-entity preset scale 1.0 scenario.
scenario = next(s for s in DATA["scenarios"]
                if s["renderDistanceChunks"] == 12
                and s["tileEntityPresetScale"] == 1.0)
rows = [
    ("Tile entities dispatched", scenario["tileEntities"]),
    ("Entities dispatched", scenario["entities"]),
    ("Chunk sections in renderInfos", scenario["chunkSections"]),
]

BG = "#fffff8"
INK = "#111111"
MUTED = "#666666"
OFF_COLOR = "#b8b8b0"
ON_COLOR = "#335c67"

plt.rcParams["font.family"] = "serif"
plt.rcParams["font.serif"] = ["ET Book", "Palatino Linotype", "Palatino",
                              "Book Antiqua", "Georgia", "DejaVu Serif"]

fig, ax = plt.subplots(figsize=(9, 5.4), layout=None)
fig.patch.set_facecolor(BG)
ax.set_facecolor(BG)
fig.subplots_adjust(left=0.06, right=0.97, top=0.80, bottom=0.15)

y = [i * 1.45 for i in range(len(rows))][::-1]
for yi, (label, counts) in zip(y, rows):
    off, on = counts["off"], counts["on"]
    pct_on = 100.0 * on / off
    cut = 100.0 - pct_on
    ax.barh(yi + 0.19, 100, height=0.34, color=OFF_COLOR)
    ax.barh(yi - 0.19, pct_on, height=0.34, color=ON_COLOR)
    ax.text(101.5, yi + 0.19, f"OFF  {off:,}", va="center", ha="left",
            fontsize=10, color=MUTED)
    ax.text(pct_on + 1.5, yi - 0.19, f"ON  {on:,}  (−{cut:.1f}%)",
            va="center", ha="left", fontsize=10, color=ON_COLOR,
            fontweight="bold")
    ax.text(0, yi + 0.44, label, va="bottom", ha="left", fontsize=11,
            color=INK)

ax.set_xlim(0, 138)
ax.set_ylim(-0.75, y[0] + 0.85)
ax.set_yticks([])
ax.set_xticks([0, 25, 50, 75, 100])
ax.set_xticklabels(["0", "25", "50", "75", "100  (= OFF)"], fontsize=9,
                   color=MUTED)
ax.tick_params(length=0, pad=6)
for side in ("top", "right", "left"):
    ax.spines[side].set_visible(False)
ax.spines["bottom"].set_color("#cccccc")
ax.set_axisbelow(True)
ax.grid(axis="x", color="#dddddd", linewidth=0.6)
ax.set_xlabel("Dispatched per frame, indexed to OFF = 100", fontsize=10,
              color=MUTED)

fig.text(0.06, 0.95,
         "Aggressive culling cuts tile-entity dispatch 83% and entities "
         "64%;\nchunk sections only 3.5%",
         fontsize=15, fontweight="bold", color=INK, va="top", ha="left")
fig.text(0.06, 0.845,
         "Bare Metal aggressive culling, synthetic scene (4,000 entities, "
         "3,000 tile entities, render distance 12 chunks)",
         fontsize=10.5, color=MUTED, va="top", ha="left")
fig.text(0.06, 0.015,
         "Source: perfbench/js/bench_aggressive_culling.js → "
         "docs/perf/aggressive-culling.json.\nDispatch counts in a "
         "deterministic synthetic scene; no FPS measured.",
         fontsize=8.5, color=MUTED, va="bottom", ha="left")

out = ROOT / "docs/perf/aggressive-culling.png"
fig.savefig(out, dpi=200, facecolor=fig.get_facecolor())
print("wrote", out)
