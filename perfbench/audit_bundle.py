#!/usr/bin/env python3
"""Auditoria reproduzível de build/bundle (somente leitura + medição).

Mede tamanhos por árvore/extensão, gzip-9/brotli-11 de amostras
representativas determinísticas e duplicados exatos (sha256) em
sources/resources. Não apaga nem modifica nada do repo; só escreve o
JSON de saída se --out for passado.

Uso:
    python3 perfbench/audit_bundle.py                 # resumo no stdout
    python3 perfbench/audit_bundle.py --out docs/perf/bundle-audit.json
"""
from __future__ import annotations

import argparse
import gzip
import hashlib
import json
import os
import sys
from collections import defaultdict

try:
    import brotli  # type: ignore
except ImportError:  # brotli é opcional; gzip sempre roda
    brotli = None

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

TREES = [
    "sources/main", "sources/teavm", "sources/lwjgl", "sources/resources",
    "sources/setup", "buildtools", "perfbench", "gateway",
]
# Amostras representativas fixas (existem no repo; se sumirem, são puladas
# e reportadas em "missing_samples", nunca substituídas em silêncio).
SAMPLES = [
    "sources/resources/assets/minecraft/lang/en_US.lang",          # texto grande
    "sources/resources/assets/eagler/resourcepacks/Nitro 8x [v1.01] by Fryne.zip",
    "sources/resources/assets/eagler/glsl/deferred/eagler_moon.bmp",
    "sources/resources/relay_download.zip",
    "sources/resources/plugin_download.zip",
    "sources/main/java/net/minecraft/client/Minecraft.java",      # fonte Java típica
    "buildtools/deps/eclipse-formatter.jar",                      # maior dep de build
]


def tree_stats(rel: str) -> dict:
    base = os.path.join(ROOT, rel)
    total, files = 0, 0
    by_ext: dict[str, list[int]] = defaultdict(lambda: [0, 0])
    largest: list[tuple[int, str]] = []
    for dirpath, _dirs, names in os.walk(base):
        for name in names:
            path = os.path.join(dirpath, name)
            try:
                size = os.path.getsize(path)
            except OSError:
                continue
            total += size
            files += 1
            ext = os.path.splitext(name)[1].lower() or "(sem ext)"
            by_ext[ext][0] += size
            by_ext[ext][1] += 1
            largest.append((size, os.path.relpath(path, ROOT)))
    largest.sort(reverse=True)
    return {
        "bytes": total, "files": files,
        "by_ext": {e: {"bytes": b, "files": n}
                   for e, (b, n) in sorted(by_ext.items(), key=lambda kv: -kv[1][0])},
        "largest": [{"bytes": s, "path": p} for s, p in largest[:10]],
    }


def compress_sample(rel: str) -> dict | None:
    path = os.path.join(ROOT, rel)
    if not os.path.isfile(path):
        return None
    with open(path, "rb") as fh:
        data = fh.read()
    out = {"path": rel, "bytes": len(data),
           "gzip9": len(gzip.compress(data, compresslevel=9, mtime=0))}
    out["brotli11"] = len(brotli.compress(data, quality=11)) if brotli else None
    return out


def duplicates(rel: str, min_bytes: int = 1024) -> list[dict]:
    """Duplicados exatos por sha256 (só arquivos >= min_bytes)."""
    base = os.path.join(ROOT, rel)
    seen: dict[str, list[tuple[int, str]]] = defaultdict(list)
    for dirpath, _dirs, names in os.walk(base):
        for name in names:
            path = os.path.join(dirpath, name)
            size = os.path.getsize(path)
            if size < min_bytes:
                continue
            h = hashlib.sha256()
            with open(path, "rb") as fh:
                for chunk in iter(lambda: fh.read(1 << 20), b""):
                    h.update(chunk)
            seen[h.hexdigest()].append((size, os.path.relpath(path, ROOT)))
    groups = [{"bytes_each": v[0][0], "copies": len(v),
               "wasted_bytes": v[0][0] * (len(v) - 1),
               "paths": sorted(p for _s, p in v)}
              for v in seen.values() if len(v) > 1]
    return sorted(groups, key=lambda g: -g["wasted_bytes"])


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--out", help="grava o relatório completo em JSON neste caminho")
    args = ap.parse_args()

    report = {
        "tool": "perfbench/audit_bundle.py",
        "brotli_available": brotli is not None,
        "trees": {t: tree_stats(t) for t in TREES},
        "samples": [], "missing_samples": [],
        "duplicates_resources": duplicates("sources/resources"),
    }
    for rel in SAMPLES:
        sample = compress_sample(rel)
        (report["samples"] if sample else report["missing_samples"]).append(sample or rel)
    # Maior .json/.png/.ogg de resources, escolhidos deterministicamente
    # (varredura completa, não só o top-10 geral).
    for ext in (".json", ".png", ".ogg"):
        best = None
        for dirpath, _d, names in os.walk(os.path.join(ROOT, "sources/resources")):
            for name in names:
                if name.lower().endswith(ext):
                    p = os.path.join(dirpath, name)
                    size = os.path.getsize(p)
                    if best is None or size > best[0]:
                        best = (size, os.path.relpath(p, ROOT))
        if best:
            report["samples"].append(compress_sample(best[1]))

    # Candidatos a dead asset / peso morto: só lista com tamanho, nunca apaga.
    # "Candidato" = precisa de confirmação humana de que nada referencia.
    javadoc = [os.path.join(ROOT, "buildtools/deps", n)
               for n in os.listdir(os.path.join(ROOT, "buildtools/deps"))
               if n.endswith("-javadoc.jar")]
    report["dead_asset_candidates"] = [
        {"path": os.path.relpath(p, ROOT), "bytes": os.path.getsize(p),
         "why": "javadoc de dependência de build; build não precisa dele em runtime"}
        for p in sorted(javadoc)
    ] + [
        {"path": "sources/resources/assets/eagler/glsl/**/*.bmp (8 arquivos)",
         "bytes": report["trees"]["sources/resources"]["by_ext"][".bmp"]["bytes"],
         "why": "BMP sem compressão; maior arquivo comprime 349.570 -> 157.563 B em brotli-11"},
        {"path": "sources/resources/assets/eagler/resourcepacks/Xray_1.8.zip",
         "bytes": os.path.getsize(os.path.join(
             ROOT, "sources/resources/assets/eagler/resourcepacks/Xray_1.8.zip")),
         "why": "resource pack Xray embarcado no cliente; confirmar se é intencional"},
    ]

    for tree, st in report["trees"].items():
        print(f"{tree:22s} {st['bytes']:>12,} B  {st['files']:>6,} arquivos")
    print("\namostras (bytes -> gzip-9 / brotli-11):")
    for s in report["samples"]:
        br = f"{s['brotli11']:,}" if s["brotli11"] is not None else "n/d"
        print(f"  {s['bytes']:>10,} -> {s['gzip9']:>10,} / {br:>10}  {s['path']}")
    dup = report["duplicates_resources"]
    print(f"\nduplicados exatos em sources/resources (>=1 KiB): {len(dup)} grupos, "
          f"{sum(g['wasted_bytes'] for g in dup):,} B redundantes")
    for g in dup[:15]:
        print(f"  {g['copies']}x {g['bytes_each']:,} B  {g['paths'][0]}  (+{g['copies']-1} cópias)")
    if args.out:
        out = args.out if os.path.isabs(args.out) else os.path.join(ROOT, args.out)
        os.makedirs(os.path.dirname(out), exist_ok=True)
        with open(out, "w", encoding="utf-8") as fh:
            json.dump(report, fh, indent=2, ensure_ascii=False)
            fh.write("\n")
        print(f"\nJSON: {os.path.relpath(out, ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
