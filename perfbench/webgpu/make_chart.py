#!/usr/bin/env python3
"""Chart from docs/perf/webgpu.json (mock CPU encode only -- labeled as such).
Style per dataviz-matplotlib skill: horizontal bars, zero baseline, direct
labels, muted context + one accent, takeaway title, source note."""
import json
import pathlib

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

root = pathlib.Path(__file__).resolve().parents[2]
data = json.loads((root / "docs/perf/webgpu.json").read_text())
rows = [r for r in data["mockEncode"] if not r["dynamicReuploadOneSection"]]
labels = [f'{r["sections"]} sections' for r in rows][::-1]
wg = [r["webgpuMockEncodeMsPerFrame"] for r in rows][::-1]
wl = [r["webglMockEncodeMsPerFrame"] for r in rows][::-1]

fig, ax = plt.subplots(figsize=(8.5, 4.6), layout="constrained")
y = range(len(labels))
h = 0.36
ax.barh([i + h / 2 for i in y], wg, height=h, color="#335c67", label="WebGPU (mock)")
ax.barh([i - h / 2 for i in y], wl, height=h, color="#c9c9c9", label="WebGL2 (mock)")
for i, (a, b) in enumerate(zip(wg, wl)):
    ax.text(a + 0.008, i + h / 2, f"{a:.3f}", va="center", fontsize=9)
    ax.text(b + 0.008, i - h / 2, f"{b:.3f}", va="center", fontsize=9)
ax.set_yticks(list(y), labels)
ax.set_xlabel("CPU encode, ms/frame (median, Node mocks — NO GPU measured)\n"
              "Source: docs/perf/webgpu.json (bench_mock.js); static buffers, no dynamic re-upload", fontsize=9)
ax.set_xlim(0, max(wg) * 1.22)
ax.spines[["top", "right"]].set_visible(False)
ax.tick_params(length=0, pad=8)
ax.set_axisbelow(True)
ax.grid(axis="x", color="#dddddd", linewidth=0.6)
ax.legend(frameon=False, loc="lower right", bbox_to_anchor=(1.0, 1.0), ncol=2)
ax.set_title("Mock encode cost only: WebGPU path copies more uniform bytes",
             fontsize=13, fontweight="bold", loc="left", pad=28)
out = root / "docs/perf/webgpu.png"
fig.savefig(out, dpi=160, facecolor=fig.get_facecolor())
print("wrote", out)
