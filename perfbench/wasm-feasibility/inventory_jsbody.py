#!/usr/bin/env python3
"""Inventory every @JSBody in sources/ and categorize by browser API touched.

Reproducible: python3 perfbench/wasm-feasibility/inventory_jsbody.py \
    [--root .] [--out docs/perf/wasm-jsbody-inventory.json]
Categorization is keyword-based over the JS script body + declaring file/method,
priority-ordered (first match wins); 'other' is the honest remainder.
"""
import argparse, json, re, collections, pathlib

CATEGORIES = [
    ("analytics-telemetry", r"GameAnalytics|gtag|PlatformAnalytics", re.I),
    ("teavm-js-runtime-internals", r"\$rt_create|\$rt_", re.I),
    ("webrtc-voice", r"RTCPeer|RTCDataChannel|getUserMedia|MediaStream|sdp|voice|microphone|opus|peerConnection|createDataChannel|createOffer|createAnswer|LocalDescription|RemoteDescription|candidate|readyState|connectionState|binaryType|PlatformWebRTC|PlatformVoiceClient", re.I),
    ("webgl-canvas", r"webgl|getContext|canvas|ctx\.|imageSmoothing|toDataURL|willReadFrequently", re.I),
    ("audio", r"AudioContext|webkitAudio|oscillator|gainNode|decodeAudio", re.I),
    ("storage-indexeddb", r"indexedDB|IDB|localStorage|sessionStorage|objectStore|PlatformFilesystem", re.I),
    ("network-websocket-http", r"WebSocket|XMLHttpRequest|fetch\(|sendBeacon|sock\.send|PlatformNetworking|TeaVMServerQuery", re.I),
    ("input-pointer-keyboard-touch", r"pointer|mouse|keyboard|touch|gamepad|clipboard|fullscreen|requestPointerLock|offsetX|offsetY|visibilityState|mediaQuery|PlatformInput", re.I),
    ("timers-raf-worker", r"setTimeout|setInterval|requestAnimationFrame|Worker|postMessage|onmessage|performance\.now|WorkerMain|PlatformSingleplayer", re.I),
    ("file-blob-download-upload", r"Blob|createObjectURL|revokeObjectURL|download|FileReader|inputElement\.files|\.accept|multiple", re.I),
    ("media-recording", r"MediaRecorder|webm|stopRec|FixWebMDuration", re.I),
    ("dom-window-document", r"document\.|window\.|createElement|innerWidth|innerHeight|title|location|navigator|history|doc\.write|innerText|addEventListener|console\.|getTimezoneOffset", re.I),
    ("opts-config-glue", r"eaglercraftXOpts|opts|config|typeof|return \{|return \[|ClientMain|TeaVMUtils|DebugConsole", re.I),
]
CATS = [(n, re.compile(p, f)) for n, p, f in CATEGORIES]

def extract(text):
    """Yield (start_offset, script_body, method_name) for each @JSBody."""
    for m in re.finditer(r"@JSBody\s*\(", text):
        i = m.end(); depth = 1; j = i
        while j < len(text) and depth:
            if text[j] == '(': depth += 1
            elif text[j] == ')': depth -= 1
            j += 1
        ann = text[i:j-1]
        strings = re.findall(r'"((?:[^"\\]|\\.)*)"', ann)
        # script strings are those after 'script ='; params come first
        sm = re.search(r"script\s*=", ann)
        script = " ".join(re.findall(r'"((?:[^"\\]|\\.)*)"', ann[sm.end():])) if sm else ""
        tail = text[j:j+400]
        mm = re.search(r"native\s+[\w<>\[\].]+\s+(\w+)\s*\(", tail)
        yield m.start(), script, (mm.group(1) if mm else "?")

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--root", default=".")
    ap.add_argument("--out", default="docs/perf/wasm-jsbody-inventory.json")
    a = ap.parse_args()
    root = pathlib.Path(a.root)
    entries = []
    jso_files = []
    for f in sorted((root / "sources").rglob("*.java")):
        text = f.read_text(errors="replace")
        rel = str(f.relative_to(root))
        if "org.teavm.jso" in text:
            jso_files.append(rel)
        for off, script, method in extract(text):
            hay = script + " " + rel + " " + method
            cat = next((n for n, rx in CATS if rx.search(hay)), "other")
            entries.append({
                "file": rel,
                "line": text.count("\n", 0, off) + 1,
                "method": method,
                "category": cat,
                "script_chars": len(script),
                "script_preview": script[:160],
            })
    by_cat = collections.Counter(e["category"] for e in entries)
    by_file = collections.Counter(e["file"] for e in entries)
    out = {
        "generated_by": "perfbench/wasm-feasibility/inventory_jsbody.py",
        "total_jsbody": len(entries),
        "files_with_jsbody": len(by_file),
        "files_importing_org_teavm_jso": len(jso_files),
        "jso_files": jso_files,
        "by_category": dict(by_cat.most_common()),
        "by_file": dict(by_file.most_common()),
        "script_chars_total": sum(e["script_chars"] for e in entries),
        "entries": entries,
    }
    p = root / a.out
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(out, indent=1) + "\n")
    print(f"total={len(entries)} files={len(by_file)} jso_files={len(jso_files)} script_chars={out['script_chars_total']}")
    for k, v in by_cat.most_common(): print(f"  {k}: {v}")
    for k, v in by_file.most_common(): print(f"  {v:3d} {k}")
    print("wrote", p)

if __name__ == "__main__":
    main()
