#!/usr/bin/env python3
"""Testes do compare.py com fixtures sintéticas rotuladas. Exit !=0 em falha."""
import json, os, subprocess, sys, tempfile
HERE = os.path.dirname(os.path.abspath(__file__)); FIX = os.path.join(HERE, "fixtures")
fails = []
def check(name, cond):
    print(("PASS " if cond else "FAIL ") + name)
    if not cond: fails.append(name)

def run(args):
    with tempfile.TemporaryDirectory() as td:
        md, js = os.path.join(td, "o.md"), os.path.join(td, "o.json")
        r = subprocess.run([sys.executable, os.path.join(HERE, "compare.py"),
                            "--out-md", md, "--out-json", js] + args,
                           capture_output=True, text=True)
        return r, open(md).read() if os.path.exists(md) else "", \
               json.load(open(js)) if os.path.exists(js) else {}

# 1) fixtures completas: agrega, calcula speedup, rotula fixture
r, md, c = run(["--baseline", f"{FIX}/baseline.fixture.json",
                "--inventory", f"{FIX}/inventory.fixture.json",
                "--kernels", f"{FIX}/kernels.fixture.json",
                "--webgpu", f"{FIX}/webgpu.fixture.json"])
check("exit 0 com fixtures", r.returncode == 0)
check("artefato fixture agregado", c["artifacts"][0]["bytes"] == 1000)
check("speedup kernel = 2.0", c["kernels"][0]["speedup_wasm_vs_js"] == 2.0)
check("speedup submit = 2.0", c["submit"][0]["speedup_webgpu_vs_webgl"] == 2.0)
check("inventario extraido", any(i["value"] == 7 for i in c["inventory"]))
check("fixture rotulada, nao 'medido'", "mock/fixture" in md and "=medido" not in md)

# 2) tudo ausente: nao inventa numero, marca ausente
r, md, c = run(["--baseline", "/nonexistent/a.json", "--inventory", "/nonexistent/b.json",
                "--kernels", "/nonexistent/c.json", "--webgpu", "/nonexistent/d.json"])
check("exit 0 sem entradas", r.returncode == 0)
check("sem kernels inventados", c["kernels"] == [] and c["submit"] == [] and c["artifacts"] == [])
check("ausente explicito no MD", md.count("ausente") >= 4)
check("nenhum speedup inventado", "Speedup" in md and "2.0" not in md.split("Kernels")[1])

# 3) JSON invalido degrada sem crash
with tempfile.NamedTemporaryFile("w", suffix=".json", delete=False) as f:
    f.write("{quebrado"); bad = f.name
r, md, c = run(["--baseline", bad, "--kernels", "/nonexistent/c.json",
                "--inventory", "/nonexistent/b.json", "--webgpu", "/nonexistent/d.json"])
check("JSON invalido: exit 0 + status invalido",
      r.returncode == 0 and c["sources"]["baseline"].startswith("invalido"))

print(f"{'FALHOU: ' + ', '.join(fails) if fails else 'TODOS OS TESTES PASSARAM'}")
sys.exit(1 if fails else 0)
