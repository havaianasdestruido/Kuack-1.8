#!/usr/bin/env python3
"""Testes do compare_targets.py com fixtures sintéticas rotuladas.

Cobre: target JS medido, target Wasm com import (stub declarado), target
ausente = "não medido" sem número inventado, build lido de log/JSON e
ausente, gráfico PNG gerado, p95 nearest-rank. Exit != 0 em falha.
Nenhum número daqui é medição do jogo — é fixture.
"""
import json
import os
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import compare_targets as ct  # noqa: E402

fails = []


def check(name, cond):
    print(("PASS " if cond else "FAIL ") + name)
    if not cond:
        fails.append(name)


def section(sid, body):
    return bytes([sid, len(body)]) + body


def wasm_with_import():
    """Módulo mínimo: importa env.f ()->i32, exporta g() que chama f."""
    types = section(1, b"\x01\x60\x00\x01\x7f")            # 1 tipo: () -> i32
    imports = section(2, b"\x01\x03env\x01f\x00\x00")      # env.f, func, tipo 0
    funcs = section(3, b"\x01\x00")                        # 1 função, tipo 0
    exports = section(7, b"\x01\x01g\x00\x01")             # export g = func 1
    code = section(10, b"\x01\x04\x00\x10\x00\x0b")        # body: call 0; end
    return b"\x00asm\x01\x00\x00\x00" + types + imports + funcs + exports + code


# unidade: estatísticas e parser de log
check("p95 nearest-rank de 1..20 = 19",
      ct.stats(list(range(1, 21)))["p95_ms"] == 19)
check("mediana de [3,1,2] = 2", ct.stats([3, 1, 2])["median_ms"] == 2)
check("stats vazia = None (não zero)", ct.stats([]) is None)
check("log BUILD_SECONDS=", ct.parse_build_log("x BUILD_SECONDS=95 y")[0] == 95)
check("log real 1m35.5s", ct.parse_build_log("real 1m35.5s")[0] == 95.5)
check("log sem tempo = None", ct.parse_build_log("nada aqui")[0] is None)

with tempfile.TemporaryDirectory() as td:
    js_dir = os.path.join(td, "js"); os.makedirs(js_dir)
    open(os.path.join(js_dir, "classes.js"), "w").write(
        '"use strict";\n' + "var x = 1;\n" * 5000)
    open(os.path.join(js_dir, "index.html"), "w").write("<html>fixture</html>")
    open(os.path.join(js_dir, "assets.epk"), "wb").write(b"\x00" * 100)
    wasm_dir = os.path.join(td, "wasm"); os.makedirs(wasm_dir)
    open(os.path.join(wasm_dir, "classes.wasm"), "wb").write(wasm_with_import())
    open(os.path.join(wasm_dir, "glue.js"), "w").write("var glue = 1;\n" * 100)
    build_json = os.path.join(td, "build.json")
    json.dump({"build_seconds": 95, "source": "fixture sintética"}, open(build_json, "w"))
    build_log = os.path.join(td, "build.log")
    open(build_log, "w").write("BUILD_SECONDS=123\n")
    out_json = os.path.join(td, "o.json")
    out_md = os.path.join(td, "o.md")
    out_png = os.path.join(td, "o.png")
    r = subprocess.run(
        [sys.executable, os.path.join(HERE, "compare_targets.py"),
         "--target", f"fixture-js={js_dir}",
         "--target", f"fixture-wasm={wasm_dir}",
         "--target", f"fixture-ausente={td}/nao-existe",
         "--build-info", f"fixture-js={build_json}",
         "--build-log", f"fixture-wasm={build_log}",
         "--reps", "3", "--warmup", "1",
         "--out-json", out_json, "--out-md", out_md, "--out-png", out_png],
        capture_output=True, text=True)
    check("exit 0", r.returncode == 0)
    if r.returncode != 0:
        print(r.stdout[-2000:], r.stderr[-2000:])
    data = json.load(open(out_json))
    md = open(out_md).read()
    by_label = {t["label"]: t for t in data["targets"]}

    js = by_label["fixture-js"]
    check("JS medido", js["status"] == "medido")
    tot = js["principal_totals"]
    check("totais principais = classes.js + index.html (assets fora)",
          tot["files"] == ["classes.js", "index.html"] and tot["gzip9"] < tot["bytes"]
          and tot["brotli11"] is not None and tot["brotli11"] < tot["bytes"])
    classes = next(a for a in js["artifacts"] if a["name"] == "classes.js")
    check("parse JS medido n=3 com mediana/p95",
          classes["parse"]["timing"]["n"] == 3
          and classes["parse"]["timing"]["p95_ms"] >= classes["parse"]["timing"]["median_ms"])
    check("parse declara que não é boot",
          "não é boot" in classes["parse"]["operation"][0])
    check("build JS lido do JSON de entrada", js["build_time"]["seconds"] == 95)

    wa = by_label["fixture-wasm"]
    wasm_art = next(a for a in wa["artifacts"] if a["name"] == "classes.wasm")
    ci = wasm_art["compile_instantiate"]
    check("compile Wasm medido", ci["timing"]["n"] == 3)
    check("import env.f descoberto",
          ci["imports"] == [{"module": "env", "name": "f", "kind": "function"}])
    check("stub declarado", ci["stubs"] == ["env.f: function -> 0"])
    check("instantiate com stub medido", ci["instantiate"]["timing"]["n"] == 3)
    check("build Wasm lido do log", wa["build_time"]["seconds"] == 123)

    aus = by_label["fixture-ausente"]
    check("ausente = não medido, sem totais",
          aus["status"] == "não medido" and aus["principal_totals"] is None)
    check("build ausente = null, não zero", aus["build_time"]["seconds"] is None)
    check("startup sempre não medido",
          all(t["startup"]["status"] == "não medido" for t in data["targets"]))
    check("MD marca não medido", md.count("não medido") >= 3)
    check("PNG gerado e não-vazio",
          os.path.isfile(out_png) and os.path.getsize(out_png) > 5000)

print(f"{'FALHOU: ' + ', '.join(fails) if fails else 'TODOS OS TESTES PASSARAM'}")
sys.exit(1 if fails else 0)
