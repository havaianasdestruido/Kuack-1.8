#!/usr/bin/env python3
"""Render the two donut charts used in REPORT.md from summary.json (produced by analyse.py).

Chart 1: share of CPU/frame-time.
Chart 2: share of RAM attributed to the running client.

Both charts carry their captions inside the figure, so the PNG is self-explanatory.
Run:  ../.venv/bin/python make_charts.py   (needs matplotlib)
"""
import json
import os

import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.abspath(os.path.join(HERE, '..', 'assets'))
os.makedirs(ASSETS, exist_ok=True)

S = json.load(open(os.path.join(HERE, 'summary.json')))

TEXT = '#f2f4f8'
MUTED = '#a9b2c3'
BG = '#151a23'

# --------------------------------------------------------------------------- CPU chart
part = S['static']['partition']
frame = part['frame_ms']
sec = part['sections']

# The 28% "preRenderErrors" section is Minecraft.checkGLError -> glGetError. The CPU profile
# shows what it is: a blocking GPU sync (see REPORT.md, "the wall").
tick = S['static']['tick_scaled']
data = {
    'Blocking glGetError\n(preRenderErrors)': sec['preRenderErrors'],
    'tick - level\n(blocks, light, entities)': tick['level'],
    'tick - animateTick\n(void/ambient particles)': tick['animateTick'],
    'display_update\n(present + input + resize)': sec['display_update'],
    'gameRenderer\n(world + HUD draw)': sec['gameRenderer'],
    'tick - particles/textures/gameMode\n(other 20 Hz work)': sum(
        v for k, v in tick.items() if k not in ('level', 'animateTick')),
    'unattributed\n(loop + render internals)': part['unattributed_ms'],
}
colors = ['#d7263d', '#1b998b', '#f4a259', '#8d6fd1', '#3f88c5', '#5c677d', '#c0c6d4']

fig, ax = plt.subplots(figsize=(11, 8.6), dpi=130)
fig.patch.set_facecolor(BG)
ax.set_facecolor(BG)
vals = list(data.values())
wedges, _ = ax.pie(vals, colors=colors, startangle=90, counterclock=False,
                   wedgeprops=dict(width=0.34, edgecolor=BG, linewidth=2.5))
total = sum(vals)
ax.text(0, 0.13, f'{frame:.0f} ms', ha='center', va='center', color=TEXT,
        fontsize=30, fontweight='bold')
ax.text(0, -0.03, 'CPU-side frame time', ha='center', va='center', color=MUTED, fontsize=12)
ax.text(0, -0.17, f'{1000 / frame:.1f} fps  (static scene)', ha='center', va='center',
        color=MUTED, fontsize=11)

legend_labels = [f'{k}  -  {100 * v / total:.1f}%  ({v:.1f} ms)'
                 for k, v in zip(data.keys(), vals)]
ax.legend(wedges, legend_labels, loc='center left', bbox_to_anchor=(1.0, 0.5),
          frameon=False, labelcolor=TEXT, fontsize=11, handlelength=1.4,
          handleheight=1.4, labelspacing=1.15)

fig.text(0.5, 0.945, 'Kuack 1.8  -  CPU / frame-time breakdown  (?profiler=1, static world)',
         ha='center', va='center', color=TEXT, fontsize=15, fontweight='bold')
fig.text(0.5, 0.045,
         'Source: in-client profiler sections + Chrome DevTools CPU profile, 6 windows x 120 frames.\n'
         'Hardware: 2 vCPU sandbox, no GPU - WebGL runs on SwiftShader (software), which inflates the\n'
         'red slice; on real hardware GPU-bound work moves off the main thread and this slice shrinks.',
         ha='center', va='bottom', color=MUTED, fontsize=9.5, linespacing=1.5)
fig.subplots_adjust(left=0.02, right=0.52, top=0.90, bottom=0.16)
fig.savefig(os.path.join(ASSETS, 'cpu-breakdown.png'), facecolor=BG)
plt.close(fig)

# --------------------------------------------------------------------------- RAM chart
proc = S['process']['total']['Rss']
js = S['static']['heap_usage']['js_heap_mib']
backing = S['static']['heap_usage']['backing_mib']
headless_floor = S['blank_page_mib']   # measured: blank page + empty 720p WebGL canvas
gl_swiftshader = max(0.0, proc - js - backing - headless_floor)
ram = {
    'TeaVM typed-array backing\n(Java heap: blocks, chunks, arrays)': backing,
    'JS heap - live objects\n(entity/chunk/tile-entity graphs)': js,
    'Chromium + SwiftShader\n(WebGL emulation, code, caches)': gl_swiftshader,
    'Empty headless page\n(browser baseline)': headless_floor,
}
colors2 = ['#1b998b', '#3f88c5', '#f4a259', '#5c677d']
fig, ax = plt.subplots(figsize=(11, 8.6), dpi=130)
fig.patch.set_facecolor(BG)
ax.set_facecolor(BG)
vals2 = list(ram.values())
wedges2, _ = ax.pie(vals2, colors=colors2, startangle=90, counterclock=False,
                    wedgeprops=dict(width=0.34, edgecolor=BG, linewidth=2.5))
tot2 = sum(vals2)
ax.text(0, 0.13, f'{proc:.0f} MiB', ha='center', va='center', color=TEXT,
        fontsize=30, fontweight='bold')
ax.text(0, -0.03, 'resident RAM, whole client', ha='center', va='center', color=MUTED, fontsize=12)
ax.text(0, -0.17, 'sum of RSS, one game tab', ha='center', va='center', color=MUTED, fontsize=11)
labels2 = [f'{k}  -  {100 * v / tot2:.1f}%  ({v:.0f} MiB)' for k, v in zip(ram.keys(), vals2)]
ax.legend(wedges2, labels2, loc='center left', bbox_to_anchor=(1.0, 0.5), frameon=False,
          labelcolor=TEXT, fontsize=11, handlelength=1.4, handleheight=1.4, labelspacing=1.15)
fig.text(0.5, 0.945, 'Kuack 1.8  -  RAM breakdown  (same session, static world)',
         ha='center', va='center', color=TEXT, fontsize=15, fontweight='bold')
fig.text(0.5, 0.045,
         'Source: /proc smaps_rollup of the client process, Runtime.getHeapUsage and\n'
         'HeapProfiler sampling. The browser does not expose total process RAM to the page, so the\n'
         f'residual above is measured, not guessed: the blank-page floor was {headless_floor:.0f} MiB.',
         ha='center', va='bottom', color=MUTED, fontsize=9.5, linespacing=1.5)
fig.subplots_adjust(left=0.02, right=0.52, top=0.90, bottom=0.16)
fig.savefig(os.path.join(ASSETS, 'ram-breakdown.png'), facecolor=BG)
plt.close(fig)

print('wrote', os.path.join(ASSETS, 'cpu-breakdown.png'))
print('wrote', os.path.join(ASSETS, 'ram-breakdown.png'))
