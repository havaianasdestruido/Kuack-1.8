#!/usr/bin/env python3
"""Testes do ab_harness. Rodar: python3 -m pytest perfbench/test_ab_harness.py
ou sem pytest: python3 perfbench/test_ab_harness.py"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ab_harness as ab  # noqa: E402


def test_percentile_nearest_rank():
    s = list(range(1, 101))  # 1..100
    assert ab.percentile(s, 0.50) == 50
    assert ab.percentile(s, 0.95) == 95
    assert ab.percentile(s, 0.99) == 99
    assert ab.percentile([7.0], 0.99) == 7.0


def test_stats():
    st = ab.stats([float(i) for i in range(1, 101)])
    assert st["n"] == 100 and st["mean"] == 50.5 and st["median"] == 50
    assert st["p95"] == 95 and st["p99"] == 99 and st["min"] == 1 and st["max"] == 100


def test_normalize_collector_format():
    data = {"label": "antes", "frametimes_ms": [16.7, 16.6, 33.3]}
    [r] = ab.normalize(data)
    assert r["unit"] == "ms" and r["samples"] == [16.7, 16.6, 33.3]


def test_parse_bench_text():
    text = ("=== ParticleCollisionBench ===\n"
            "  particle-sized AABB (0.2^3)            141.6 ns/call\n"
            "  item-sized AABB (0.25^3 x gravity)     123.7 ns/call\n")
    rows = ab.parse_bench_text(text)
    assert [r["samples"][0] for r in rows] == [141.6, 123.7]
    assert rows[0]["unit"] == "ns/call"


def test_compare_delta_and_speedup():
    before = [{"label": "x", "unit": "ms", "samples": [10.0] * 20}]
    after = [{"label": "x", "unit": "ms", "samples": [8.0] * 20}]
    row = ab.compare(before, after)["x"]
    assert abs(row["delta_pct_median"] - (-20.0)) < 1e-9
    assert abs(row["speedup_median"] - 1.25) < 1e-9


def test_compare_missing_and_unit_mismatch():
    rows = ab.compare([{"label": "a", "unit": "ms", "samples": [1.0]}],
                      [{"label": "b", "unit": "ms", "samples": [1.0]}])
    assert "error" in rows["a"] and "error" in rows["b"]
    rows = ab.compare([{"label": "a", "unit": "ms", "samples": [1.0]}],
                      [{"label": "a", "unit": "ns/call", "samples": [1.0]}])
    assert "error" in rows["a"]


if __name__ == "__main__":
    for name, fn in sorted(globals().items()):
        if name.startswith("test_"):
            fn()
            print(f"ok {name}")
    print("test_ab_harness: OK")
