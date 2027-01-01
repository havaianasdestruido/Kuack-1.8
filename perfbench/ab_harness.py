#!/usr/bin/env python3
"""Harness A/B versionado: estatísticas + comparação antes/depois em JSON.

Entradas aceitas (arquivo ou stdin com "-"):
  1. JSON {"results": [{"label": str, "unit": str, "samples": [float, ...]}]}
     (também aceita uma lista pura de resultados, ou {"label":..., "samples":...}).
     É o formato que perfbench/js/frametime_collector.js exporta (campo
     "frametimes_ms" também é aceito como samples, unit="ms").
  2. Texto de bench existente, linhas "  <label>   123.4 ns/call" ou
     "  <label> median 1.234 ms" (formato BenchUtil/ParticleCollisionBench).
     Cada linha vira um resultado com uma amostra (a mediana reportada).

Percentil: nearest-rank, índice ceil(q*n)-1 sobre amostras ordenadas.
Mesma definição em perfbench/js/frametime_collector.js — não mudar um sem o outro.

Uso:
    python3 perfbench/ab_harness.py antes.json depois.json          # comparação
    python3 perfbench/ab_harness.py resultado.json                  # só estatísticas
    ./perfbench/run_bench.sh perfbench.ParticleCollisionBench | \
        python3 perfbench/ab_harness.py - --label-prefix particle   # (coordenador roda)
    python3 perfbench/ab_harness.py antes.json depois.json --out docs/perf/ab.json

Saída: JSON no stdout (ou --out). delta_pct negativo = depois mais rápido
(tempo menor). speedup = mediana_antes / mediana_depois.
"""
from __future__ import annotations

import argparse
import json
import math
import re
import statistics
import sys

BENCH_LINE = re.compile(
    r"^\s{2,}(?P<label>.+?)\s+(?:median\s+)?(?P<value>[\d,]+\.\d+)\s+"
    r"(?P<unit>ns/call|ns/op|ms|us|µs)\b")


def percentile(sorted_samples: list[float], q: float) -> float:
    if not sorted_samples:
        raise ValueError("percentil de lista vazia")
    idx = max(0, math.ceil(q * len(sorted_samples)) - 1)
    return sorted_samples[min(idx, len(sorted_samples) - 1)]


def stats(samples: list[float]) -> dict:
    if not samples:
        raise ValueError("resultado sem amostras")
    s = sorted(float(x) for x in samples)
    return {
        "n": len(s), "mean": statistics.fmean(s), "median": percentile(s, 0.50),
        "p95": percentile(s, 0.95), "p99": percentile(s, 0.99),
        "min": s[0], "max": s[-1],
        "stdev": statistics.pstdev(s) if len(s) > 1 else 0.0,
    }


def normalize(data) -> list[dict]:
    if isinstance(data, dict) and "results" in data:
        items = data["results"]
    elif isinstance(data, list):
        items = data
    elif isinstance(data, dict):
        items = [data]
    else:
        raise ValueError("JSON de entrada não reconhecido")
    out = []
    for item in items:
        samples = item.get("samples", item.get("frametimes_ms"))
        if samples is None and "value" in item:
            samples = [item["value"]]
        if samples is None:
            raise ValueError(f"resultado sem samples/frametimes_ms/value: {item!r:.120}")
        out.append({"label": str(item.get("label", "sem-label")),
                    "unit": str(item.get("unit", "ms" if "frametimes_ms" in item else "")),
                    "samples": [float(x) for x in samples]})
    return out


def parse_bench_text(text: str) -> list[dict]:
    out = []
    for line in text.splitlines():
        m = BENCH_LINE.match(line)
        if m:
            out.append({"label": m.group("label").strip(), "unit": m.group("unit"),
                        "samples": [float(m.group("value").replace(",", ""))]})
    if not out:
        raise ValueError("nenhuma linha de bench reconhecida "
                         "(esperado: '  label   123.4 ns/call')")
    return out


def load(path: str) -> list[dict]:
    text = sys.stdin.read() if path == "-" else open(path, encoding="utf-8").read()
    text = text.strip()
    if text.startswith("{") or text.startswith("["):
        return normalize(json.loads(text))
    return parse_bench_text(text)


def summarize(results: list[dict]) -> dict:
    return {r["label"]: {"unit": r["unit"], **stats(r["samples"])} for r in results}


def compare(before: list[dict], after: list[dict]) -> dict:
    b, a = summarize(before), summarize(after)
    rows = {}
    for label in sorted(set(b) | set(a)):
        if label not in b or label not in a:
            rows[label] = {"error": "label só existe de um lado",
                           "in_before": label in b, "in_after": label in a}
            continue
        if b[label]["unit"] != a[label]["unit"]:
            rows[label] = {"error": f"unidades diferentes: {b[label]['unit']} vs {a[label]['unit']}"}
            continue
        med_b, med_a = b[label]["median"], a[label]["median"]
        rows[label] = {
            "unit": b[label]["unit"], "before": b[label], "after": a[label],
            "delta_pct_median": (med_a - med_b) / med_b * 100.0 if med_b else None,
            "delta_pct_p95": (a[label]["p95"] - b[label]["p95"]) / b[label]["p95"] * 100.0
                             if b[label]["p95"] else None,
            "speedup_median": med_b / med_a if med_a else None,
        }
    return rows


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__,
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("inputs", nargs="+", help="1 arquivo = estatísticas; 2 = antes depois")
    ap.add_argument("--out", help="grava o JSON neste caminho em vez do stdout")
    args = ap.parse_args()
    if len(args.inputs) > 2:
        ap.error("no máximo 2 entradas (antes, depois)")
    loaded = [load(p) for p in args.inputs]
    result = ({"comparison": compare(loaded[0], loaded[1])} if len(loaded) == 2
              else {"results": summarize(loaded[0])})
    text = json.dumps(result, indent=2, ensure_ascii=False) + "\n"
    if args.out:
        with open(args.out, "w", encoding="utf-8") as fh:
            fh.write(text)
        print(f"JSON: {args.out}", file=sys.stderr)
    else:
        sys.stdout.write(text)
    return 0


if __name__ == "__main__":
    sys.exit(main())
