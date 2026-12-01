#!/usr/bin/env python3
"""Reduce the raw `?profiler=1` capture in ./raw into the tables used by REPORT.md.

The raw files were produced by driving the real client in Chromium (see REFERENCE.md).
Each *-prof.json file is the array of `[KUACK-PROF]` console reports the in-client profiler
printed (one per 120 frames). Each *-cpu.json file is a Chrome DevTools CPU profile reduced
to self/inclusive milliseconds per Java method. Each *-heap*.json file is the DevTools
sampling-heap profile / Runtime.getHeapUsage snapshot for the same window.

Usage:  python3 analyse.py            (run from this directory)
"""
import json
import os
import re
import statistics as st

HERE = os.path.dirname(os.path.abspath(__file__))
RAW = os.path.join(HERE, 'raw')

SCOPE_RE = re.compile(r'^  ([\w.() /]+): ([\d.]+) / ([\d.]+) / ([\d.]+)$')
FRAME_RE = re.compile(
    r'Frame window: .*frame work ([\d.]+) / ([\d.]+) / ([\d.]+); '
    r'callback interval ([\d.]+) / ([\d.]+) / ([\d.]+)')


def load(name):
    with open(os.path.join(RAW, name)) as f:
        return json.load(f)


def parse_report(report):
    frame, scopes = None, {}
    for line in report.split('\n'):
        m = FRAME_RE.match(line)
        if m:
            frame = [float(x) for x in m.groups()]
        m = SCOPE_RE.match(line)
        if m:
            scopes[m.group(1)] = [float(x) for x in m.groups()[1:]]
    return {'frame': frame, 'scopes': scopes}


def windows(tag, last):
    """Average each scope's mean-ms-per-frame over the last `last` profiler windows."""
    prof = load(f'{tag}-prof.json')
    reps = [parse_report(r['report']) for r in prof['reports']]
    reps = [r for r in reps if r['frame']][-last:]
    keys = set()
    for r in reps:
        keys.update(r['scopes'])
    avg = {k: st.mean([r['scopes'][k][0] for r in reps if k in r['scopes']]) for k in keys}
    frame = st.mean([r['frame'][0] for r in reps])
    p95 = st.mean([r['frame'][1] for r in reps])
    return frame, p95, avg


def frame_partition(tag, last=6):
    """Top-level, non-overlapping split of one frame (sections directly under `root`)."""
    frame, p95, avg = windows(tag, last)
    depth1 = {k.split('.', 2)[2]: v for k, v in avg.items()
              if k.startswith('profiler.root.') and k.count('.') == 2}
    named = sum(depth1.values())
    out = {
        'frame_ms': frame,
        'p95_ms': p95,
        'sections': dict(sorted(depth1.items(), key=lambda kv: -kv[1])),
        'unattributed_ms': frame - named,
    }
    return out


def tick_render_split(tag, last=6):
    frame, _p95, avg = windows(tag, last)
    out = {'frame_ms': frame, 'tick': {}, 'render': {}}
    for base, dest in (('profiler.root.tick', 'tick'), ('profiler.root.gameRenderer', 'render')):
        total = avg.get(base, 0.0)
        sub = {k[len(base) + 1:]: v for k, v in avg.items()
               if k.startswith(base + '.') and k.count('.') == base.count('.') + 1}
        out[dest] = {'total_ms': total,
                     'parts': dict(sorted(sub.items(), key=lambda kv: -kv[1])),
                     'overhead_ms': total - sum(sub.values())}
    return out


def scaled_split(tag, base, last=6):
    """Split `base` into its children, normalised so the parts add up to the parent total.

    Children are only recorded when their section actually starts, so child means computed over
    all windows can exceed the parent mean (the parent is present in more windows). Scaling by
    parent/subsum keeps the split internally consistent - the parts always sum to the parent.
    """
    _frame, _p95, avg = windows(tag, last)
    total = avg.get(base, 0.0)
    sub = {k[len(base) + 1:]: v for k, v in avg.items()
           if k.startswith(base + '.') and k.count('.') == base.count('.') + 1}
    subsum = sum(sub.values())
    if subsum > total and subsum > 0:
        f = total / subsum
        sub = {k: v * f for k, v in sub.items()}
    return total, dict(sorted(sub.items(), key=lambda kv: -kv[1]))


def cpu_summary(tag):
    d = load(f'{tag}-cpu.json')
    tot = d['totalSampledMs']
    return {
        'sampled_ms': tot,
        'self': [{'fn': r['fn'], 'pct': 100 * r['selfMs'] / tot, 'ms': r['selfMs']}
                 for r in d['top']],
        'inclusive': [{'fn': r['key'], 'pct': 100 * r['inclMs'] / tot, 'ms': r['inclMs']}
                      for r in d.get('inclusiveTop', [])],
    }


def heap_summary(tag):
    d = load(f'{tag}-heap.json')
    tot = d['totalMiB']
    return {'total_sampled_mib': tot,
            'sites': [{'fn': r['fn'], 'pct': 100 * r['selfMiB'] / tot, 'mib': r['selfMiB']}
                      for r in d['top']]}


def blank_page():
    return load('blank-page.json')['total_mib']


def heap_usage(name):
    d = load(name)
    h = d.get('heapStart') or d.get('heapEnd') or d
    return {'js_heap_mib': h.get('usedSize', 0) / 1048576,
            'backing_mib': h.get('backingStorageSize', 0) / 1048576,
            'heap_total_mib': h.get('totalSize', 0) / 1048576}


def main():
    result = {
        'static': {
            'partition': frame_partition('m-static'),
            'split': tick_render_split('m-static'),
            'tick_scaled': scaled_split('m-static', 'profiler.root.tick')[1],
            'render_scaled': scaled_split('m-static', 'profiler.root.gameRenderer')[1],
            'cpu': cpu_summary('m-static'),
            'heap': heap_summary('m-static'),
            'heap_usage': heap_usage('m-static-hu.json'),
        },
        'stream': {
            'partition': frame_partition('stream'),
            'split': tick_render_split('stream'),
            'tick_scaled': scaled_split('stream', 'profiler.root.tick')[1],
            'render_scaled': scaled_split('stream', 'profiler.root.gameRenderer')[1],
            'cpu': cpu_summary('stream'),
            'heap': heap_summary('stream'),
            'heap_usage': heap_usage('stream-heapusage.json'),
        },
        'named': {
            'cpu': cpu_summary('named'),
            'heap': heap_summary('named'),
        },
        'process': load('procmem.json'),
        'blank_page_mib': blank_page(),
    }
    with open(os.path.join(HERE, 'summary.json'), 'w') as f:
        json.dump(result, f, indent=1)

    for tag in ('static', 'stream'):
        p = result[tag]['partition']
        print(f'=== {tag}: frame {p["frame_ms"]:.1f} ms (p95 {p["p95_ms"]:.1f})')
        for k, v in p['sections'].items():
            print(f'   {v:8.2f} {100 * v / p["frame_ms"]:5.1f}%  {k}')
        print(f'   {p["unattributed_ms"]:8.2f} '
              f'{100 * p["unattributed_ms"] / p["frame_ms"]:5.1f}%  (unattributed)')
        s = result[tag]['split']
        for part in ('tick', 'render'):
            d = s[part]
            print(f'   {part}: {d["total_ms"]:.1f} ms  '
                  + ', '.join(f'{k}={v:.1f}' for k, v in list(d['parts'].items())[:6]))
        hu = result[tag]['heap_usage']
        print(f'   heap: js {hu["js_heap_mib"]:.1f} MiB + typed-array backing '
              f'{hu["backing_mib"]:.1f} MiB')
    print('process total RSS: %.1f MiB' % result['process']['total']['Rss'])


if __name__ == '__main__':
    main()
