'use strict';
/*
 * Equivalence + benchmark harness for the wave-3 WASM pilot kernels.
 *
 *   ./perfbench/wasm-kernels/build.sh
 *   node perfbench/wasm-kernels/harness.js            # equivalence + bench,
 *                                                     # writes docs/perf/wasm-kernels.json
 *   node perfbench/wasm-kernels/harness.js --equiv    # equivalence only
 *
 * Deterministic inputs (mulberry32, fixed seeds). Equivalence is bit-exact
 * (float32/float64 bit patterns, NaN compared by class): the JS twin applies
 * Math.fround wherever Java/C use float32 and both sides run the same
 * operation order with FP contraction off, so any divergence is a bug, not
 * rounding noise -- no tolerance is needed or allowed.
 *
 * Benchmark: same inputs, same machine, warmup + interleaved samples
 * (JS/WASM order alternates), median and p95 of per-batch time. The WASM
 * number INCLUDES marshalling: copying input typed arrays into linear memory
 * and outputs back out, every call. Gamma tables are resident (written once,
 * as a production caller would); a naive tables-copied-per-call variant is
 * also reported so the table-copy cost is visible, not hidden.
 */
const fs = require('fs');
const os = require('os');
const path = require('path');
const kernels = require('./kernels.js');

const ROOT = path.join(__dirname, '..', '..');
const WASM_PATH = path.join(__dirname, 'build', 'kernels.wasm');
const JSON_OUT = path.join(ROOT, 'docs', 'perf', 'wasm-kernels.json');

/* ---------------- deterministic RNG + input generation ------------------- */
function mulberry32(seed) {
  let a = seed >>> 0;
  return function () {
    a = (a + 0x6D2B79F5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function genAO(n, seed, edge) {
  const rnd = mulberry32(seed);
  const inF = new Float32Array(n * 25);
  const inI = new Int32Array(n * 10);
  const aoVals = [0, 0.2, 0.5, 0.8, 1.0];
  for (let idx = 0; idx < n; ++idx) {
    const a = idx * 25, b = idx * 10;
    for (let t = 0; t < 9; ++t) {
      inF[a + t] = edge && rnd() < 0.3
        ? [0, 1, -0.0, -0.5, 1.5, 1e-30, 3.4028235e38][(rnd() * 7) | 0]
        : aoVals[(rnd() * aoVals.length) | 0] + (rnd() - 0.5) * 0.05;
    }
    // Weights: 4 vertices x 4 corners, each row ~sums to 1 (quad-bounds
    // products in the original), with edge rows injected when requested.
    for (let v = 0; v < 4; ++v) {
      let w = [rnd(), rnd(), rnd(), rnd()];
      const sum = w[0] + w[1] + w[2] + w[3] || 1;
      w = w.map(x => x / sum);
      if (edge && rnd() < 0.25) {
        w = [[1, 0, 0, 0], [0.25, 0.25, 0.25, 0.25], [0, 0, 0, 0],
             [2, -1, 0.5, -0.5], [NaN, 0.5, 0.5, 0], [1e-20, 1, 0, 0]][(rnd() * 6) | 0];
      }
      for (let t = 0; t < 4; ++t) inF[a + 9 + v * 4 + t] = w[t];
    }
    for (let t = 0; t < 9; ++t) {
      // Mixed brightness: sky/block light bytes are multiples of 16; 0 is the
      // "unset" sentinel getAoBrightness replaces with the centre value.
      inI[b + t] = rnd() < 0.15 ? 0 : (((rnd() * 16) | 0) * 16) << 16 | (((rnd() * 16) | 0) * 16);
      if (edge && rnd() < 0.1) inI[b + t] = (rnd() * 0x100000000) | 0;
    }
    inI[b + 9] = rnd() < 0.5 ? 1 : 0;
  }
  return { inF, inI, n };
}

function genAABB(n, m, seed, edge) {
  const rnd = mulberry32(seed);
  const stride = 9 + 6 * m;
  const input = new Float64Array(n * stride);
  for (let idx = 0; idx < n; ++idx) {
    const s = idx * stride;
    const px = (rnd() - 0.5) * 200, py = rnd() * 80, pz = (rnd() - 0.5) * 200;
    const w = rnd() < 0.5 ? 0.3 : 0.1;         // player / particle half-width
    const h = rnd() < 0.5 ? 1.8 : 0.2;
    input[s] = px - w; input[s + 1] = py; input[s + 2] = pz - w;
    input[s + 3] = px + w; input[s + 4] = py + h; input[s + 5] = pz + w;
    input[s + 6] = (rnd() - 0.5) * 0.8;
    input[s + 7] = (rnd() - 0.5) * 1.2 - 0.1;  // gravity-biased
    input[s + 8] = (rnd() - 0.5) * 0.8;
    if (edge && idx % 97 === 0) { input[s + 6] = 0; input[s + 7] = -0.0; input[s + 8] = 1e-320; }
    if (edge && idx % 131 === 0) { input[s + 6] = Infinity; input[s + 7] = -Infinity; }
    if (edge && idx % 173 === 0) { input[s] += 1e7; input[s + 3] += 1e7; }
    for (let t = 0; t < m; ++t) {
      const c = s + 9 + t * 6;
      if (rnd() < 0.2) { // far-away padding box
        input[c] = px + 100; input[c + 1] = py + 100; input[c + 2] = pz + 100;
        input[c + 3] = px + 101; input[c + 4] = py + 101; input[c + 5] = pz + 101;
      } else {           // unit cube near the entity, often touching
        const bx = Math.floor(px) + ((rnd() * 3) | 0) - 1;
        const by = Math.floor(py) + ((rnd() * 3) | 0) - 1;
        const bz = Math.floor(pz) + ((rnd() * 3) | 0) - 1;
        input[c] = bx; input[c + 1] = by; input[c + 2] = bz;
        input[c + 3] = bx + 1; input[c + 4] = by + 1; input[c + 5] = bz + 1;
      }
      if (edge && t === 0 && idx % 89 === 0) { // exactly touching the entity
        input[c] = input[s + 3]; input[c + 3] = input[s + 3] + 1;
        input[c + 1] = input[s + 1]; input[c + 4] = input[s + 4];
        input[c + 2] = input[s + 2]; input[c + 5] = input[s + 5];
      }
    }
  }
  return { input, n, m };
}

function genGamma(n, seed, edge) {
  const rnd = mulberry32(seed);
  const input = new Int32Array(n * 4);
  for (let idx = 0; idx < n * 4; ++idx) {
    const r = rnd();
    const alpha = edge && idx % 7 === 0 ? [0, 1, 95, 96, 97, 254, 255][(rnd() * 7) | 0]
      : r < 0.25 ? 0 : r < 0.75 ? 255 : (rnd() * 256) | 0;
    input[idx] = alpha << 24 | ((rnd() * 256) | 0) << 16 | ((rnd() * 256) | 0) << 8 | ((rnd() * 256) | 0);
  }
  if (edge && n >= 4) {
    input.set([0, 0, 0, 0, -1, -1, -1, -1, 0x01000000, 0x60000000, 0x61000000, 0xff000000,
               0x00ffffff, 0x00ffffff, 0x00ffffff, 0x00ffffff], 0);
  }
  return { input, n };
}

/* Gamma tables parsed (not executed) from the generated Java constants, so
 * the pilot uses the exact tables the game ships. TeaVM/JS selection:
 * GAMMA_2_2_TEAVM decode, and component encode reuses the blend tables. */
function loadGammaTables() {
  const src = fs.readFileSync(path.join(ROOT,
    'sources/main/java/net/minecraft/client/renderer/texture/GeneratedGammaTables.java'), 'utf8');
  function parse(name, Type) {
    const start = src.indexOf(name + ' = {');
    if (start < 0) throw new Error('table not found: ' + name);
    const open = src.indexOf('{', start), close = src.indexOf('}', open);
    const nums = src.slice(open + 1, close).split(',')
      .map(s => s.trim().replace(/[FfDd]$/, '')).filter(s => s.length > 0).map(Number);
    return new Type(nums);
  }
  const gamma = parse('GAMMA_2_2_TEAVM', Float32Array);
  const threshBlend = parse('THRESH_BLEND', Float64Array);
  const bucketBlend = parse('BUCKET_BLEND', Int16Array);
  if (gamma.length !== 256 || threshBlend.length !== 257 || bucketBlend.length !== 513) {
    throw new Error('unexpected gamma table sizes: ' +
      [gamma.length, threshBlend.length, bucketBlend.length].join(','));
  }
  return { gamma, threshBlend, bucketBlend, threshComp: threshBlend, bucketComp: bucketBlend };
}

/* ---------------- equivalence -------------------------------------------- */
function compareFloat32Bits(a, b) {
  const ai = new Int32Array(a.buffer, a.byteOffset, a.length);
  const bi = new Int32Array(b.buffer, b.byteOffset, b.length);
  let mismatches = 0, nanCases = 0, first = -1;
  for (let i = 0; i < a.length; ++i) {
    if (Number.isNaN(a[i]) && Number.isNaN(b[i])) { ++nanCases; continue; }
    if (ai[i] !== bi[i]) { ++mismatches; if (first < 0) first = i; }
  }
  return { elements: a.length, mismatches, nanCases, first };
}
function compareFloat64Bits(a, b) {
  const ai = new Int32Array(a.buffer, a.byteOffset, a.length * 2);
  const bi = new Int32Array(b.buffer, b.byteOffset, b.length * 2);
  let mismatches = 0, nanCases = 0, first = -1;
  for (let i = 0; i < a.length; ++i) {
    if (Number.isNaN(a[i]) && Number.isNaN(b[i])) { ++nanCases; continue; }
    if (ai[i * 2] !== bi[i * 2] || ai[i * 2 + 1] !== bi[i * 2 + 1]) {
      ++mismatches; if (first < 0) first = i;
    }
  }
  return { elements: a.length, mismatches, nanCases, first };
}
function compareInt32(a, b) {
  let mismatches = 0, first = -1;
  for (let i = 0; i < a.length; ++i) {
    if (a[i] !== b[i]) { ++mismatches; if (first < 0) first = i; }
  }
  return { elements: a.length, mismatches, nanCases: 0, first };
}

function runEquivalence(wasm, tables) {
  const results = [];
  function record(kernel, label, cases, cmp) {
    results.push({ kernel, label, cases, elements: cmp.elements,
      mismatches: cmp.mismatches, nanCases: cmp.nanCases, firstMismatch: cmp.first });
  }
  // AO: realistic + edge
  for (const [label, data] of [['realistic', genAO(200000, 0xA0, false)],
                               ['edge', genAO(50000, 0xA1, true)]]) {
    const outFJS = new Float32Array(data.n * 4), outIJS = new Int32Array(data.n * 4);
    const outFW = new Float32Array(data.n * 4), outIW = new Int32Array(data.n * 4);
    kernels.aoBatchJS(data.inF, data.inI, outFJS, outIJS, data.n);
    wasm.aoWasm(data.inF, data.inI, outFW, outIW, data.n);
    record('ao', label + ' multipliers', data.n, compareFloat32Bits(outFJS, outFW));
    record('ao', label + ' brightness', data.n, compareInt32(outIJS, outIW));
  }
  // AABB: several collider counts + edge
  for (const [label, data] of [['m=0', genAABB(20000, 0, 0xB0, false)],
                               ['m=1', genAABB(50000, 1, 0xB1, false)],
                               ['m=8 realistic', genAABB(100000, 8, 0xB2, false)],
                               ['m=27', genAABB(20000, 27, 0xB3, false)],
                               ['m=8 edge', genAABB(50000, 8, 0xB4, true)]]) {
    const outJS = new Float64Array(data.n * 3), outW = new Float64Array(data.n * 3);
    kernels.aabbBatchJS(data.input, outJS, data.n, data.m);
    wasm.aabbWasm(data.input, outW, data.n, data.m);
    record('aabb', label, data.n, compareFloat64Bits(outJS, outW));
  }
  // Gamma: both branches, realistic + edge (naive wrapper; resident wrapper
  // is exercised in the bench checksum and in test.js)
  for (const gammaCorrect of [true, false]) {
    for (const [label, data] of [['realistic', genGamma(500000, 0xC0, false)],
                                 ['edge', genGamma(100000, 0xC1, true)]]) {
      const outJS = new Int32Array(data.n), outW = new Int32Array(data.n);
      kernels.gammaBatchJS(data.input, outJS, data.n, gammaCorrect, tables);
      wasm.gammaWasm(data.input, outW, data.n, gammaCorrect, tables);
      record('gamma', (gammaCorrect ? 'gammaCorrect ' : 'linear ') + label, data.n,
        compareInt32(outJS, outW));
    }
  }
  return results;
}

/* ---------------- benchmark ---------------------------------------------- */
function median(xs) {
  const s = [...xs].sort((a, b) => a - b);
  return s.length % 2 ? s[(s.length - 1) / 2] : (s[s.length - 2] + s[s.length / 2]) / 2;
}
function p95(xs) {
  const s = [...xs].sort((a, b) => a - b);
  return s[Math.min(s.length - 1, Math.ceil(0.95 * s.length) - 1)];
}
function checksum(arr) {
  let h = 0;
  for (let i = 0; i < arr.length; i += 997) h = (h * 31 + (arr[i] | 0)) | 0;
  return h;
}
/* fn(iterations) runs the batch that many times. Calibrate so one sample is
 * ~40 ms, warm up, then take interleaved samples. Returns per-batch ms. */
function benchPair(jsFn, wasmFn) {
  function calibrate(fn) {
    let iters = 1;
    for (;;) {
      const t0 = performance.now();
      fn(iters);
      const dt = performance.now() - t0;
      if (dt >= 20 || iters >= 1 << 22) return Math.max(1, Math.round(iters * 50 / Math.max(dt, 0.01)));
      iters *= 4;
    }
  }
  const jsIters = calibrate(jsFn), wasmIters = calibrate(wasmFn);
  for (let w = 0; w < 3; ++w) { jsFn(jsIters); wasmFn(wasmIters); }
  const jsSamples = [], wasmSamples = [];
  const SAMPLES = 21;
  for (let s = 0; s < SAMPLES; ++s) {
    const order = s % 2 === 0 ? ['js', 'wasm'] : ['wasm', 'js'];
    for (const which of order) {
      const fn = which === 'js' ? jsFn : wasmFn;
      const iters = which === 'js' ? jsIters : wasmIters;
      const t0 = performance.now();
      fn(iters);
      const perBatch = (performance.now() - t0) / iters;
      (which === 'js' ? jsSamples : wasmSamples).push(perBatch);
    }
  }
  return {
    js: { medianMs: median(jsSamples), p95Ms: p95(jsSamples), samples: jsSamples.length, itersPerSample: jsIters },
    wasm: { medianMs: median(wasmSamples), p95Ms: p95(wasmSamples), samples: wasmSamples.length, itersPerSample: wasmIters }
  };
}

/* TeaVM-style JS variants: TeaVM 0.9.2 lowers Java float to plain JS doubles
 * (no Math.fround), so the bit-exact JS twin is slower than the JS the game
 * actually runs. These variants (NOT bit-exact vs Java float) bound the
 * speedup claim against the real baseline. AABB is float64 in both, so it
 * needs no variant. */
function aoBDouble(p1, p2, p3, p4) {
  if (p1 === 0) p1 = p4; if (p2 === 0) p2 = p4; if (p3 === 0) p3 = p4;
  return (p1 + p2 + p3 + p4) >> 2 & 16711935;
}
function vBDouble(p1, p2, p3, p4, w1, w2, w3, w4) {
  const hi = ((p1 >> 16 & 255) * w1 + (p2 >> 16 & 255) * w2 +
    (p3 >> 16 & 255) * w3 + (p4 >> 16 & 255) * w4) | 0;
  const lo = ((p1 & 255) * w1 + (p2 & 255) * w2 + (p3 & 255) * w3 + (p4 & 255) * w4) | 0;
  return (hi & 255) << 16 | (lo & 255);
}
function aoBatchJSDouble(inF, inI, outF, outI, n) {
  for (let idx = 0; idx < n; ++idx) {
    const a = idx * 25, b = idx * 10;
    const f = inF[a], f1 = inF[a + 1], f2 = inF[a + 2], f3 = inF[a + 3];
    const f4 = inF[a + 4], f5 = inF[a + 5], f6 = inF[a + 6], f7 = inF[a + 7], f8 = inF[a + 8];
    const c0 = (f3 + f + f5 + f8) * 0.25, c1 = (f2 + f + f4 + f8) * 0.25;
    const c2 = (f2 + f1 + f6 + f8) * 0.25, c3 = (f3 + f1 + f7 + f8) * 0.25;
    const i = inI[b], j = inI[b + 1], k = inI[b + 2], l = inI[b + 3];
    const i1 = inI[b + 4], j1 = inI[b + 5], k1 = inI[b + 6], l1 = inI[b + 7], i3 = inI[b + 8];
    const i2 = aoBDouble(l, i, j1, i3), j2 = aoBDouble(k, i, i1, i3);
    const k2 = aoBDouble(k, j, k1, i3), l2 = aoBDouble(l, j, l1, i3);
    const o = idx * 4;
    if (inI[b + 9] !== 0) {
      const w = a + 9;
      outF[o] = c0 * inF[w] + c1 * inF[w + 1] + c2 * inF[w + 2] + c3 * inF[w + 3];
      outF[o + 1] = c0 * inF[w + 4] + c1 * inF[w + 5] + c2 * inF[w + 6] + c3 * inF[w + 7];
      outF[o + 2] = c0 * inF[w + 8] + c1 * inF[w + 9] + c2 * inF[w + 10] + c3 * inF[w + 11];
      outF[o + 3] = c0 * inF[w + 12] + c1 * inF[w + 13] + c2 * inF[w + 14] + c3 * inF[w + 15];
      outI[o] = vBDouble(i2, j2, k2, l2, inF[w], inF[w + 1], inF[w + 2], inF[w + 3]);
      outI[o + 1] = vBDouble(i2, j2, k2, l2, inF[w + 4], inF[w + 5], inF[w + 6], inF[w + 7]);
      outI[o + 2] = vBDouble(i2, j2, k2, l2, inF[w + 8], inF[w + 9], inF[w + 10], inF[w + 11]);
      outI[o + 3] = vBDouble(i2, j2, k2, l2, inF[w + 12], inF[w + 13], inF[w + 14], inF[w + 15]);
    } else {
      outF[o] = c0; outF[o + 1] = c1; outF[o + 2] = c2; outF[o + 3] = c3;
      outI[o] = i2; outI[o + 1] = j2; outI[o + 2] = k2; outI[o + 3] = l2;
    }
  }
}
function gammaBatchJSDouble(input, out, n, tables) {
  const g = tables.gamma;
  function enc(x) {
    if (x <= 0.0) return 0;
    if (x >= 1.0) return 255;
    const c = tables.bucketBlend[(Math.sqrt(x) * 512.0) | 0];
    if (c >= 0) return c;
    const lo = -1 - c;
    return x >= tables.threshBlend[lo + 1] ? lo + 1 : lo;
  }
  for (let idx = 0; idx < n; ++idx) {
    const p1 = input[idx * 4], p2 = input[idx * 4 + 1], p3 = input[idx * 4 + 2], p4 = input[idx * 4 + 3];
    let f = 0.0, f1 = 0.0, f2 = 0.0, f3 = 0.0;
    const a1 = p1 >>> 24;
    if (a1 !== 0) { f += g[a1]; f1 += g[p1 >> 16 & 255]; f2 += g[p1 >> 8 & 255]; f3 += g[p1 & 255]; }
    const a2 = p2 >>> 24;
    if (a2 !== 0) { f += g[a2]; f1 += g[p2 >> 16 & 255]; f2 += g[p2 >> 8 & 255]; f3 += g[p2 & 255]; }
    const a3 = p3 >>> 24;
    if (a3 !== 0) { f += g[a3]; f1 += g[p3 >> 16 & 255]; f2 += g[p3 >> 8 & 255]; f3 += g[p3 & 255]; }
    const a4 = p4 >>> 24;
    if (a4 !== 0) { f += g[a4]; f1 += g[p4 >> 16 & 255]; f2 += g[p4 >> 8 & 255]; f3 += g[p4 & 255]; }
    let i2 = enc(f / 4.0);
    const j = enc(f1 / 4.0), k = enc(f2 / 4.0), l = enc(f3 / 4.0);
    if (i2 < 96) i2 = 0;
    out[idx] = i2 << 24 | j << 16 | k << 8 | l;
  }
}

function runBenchmarks(wasm, tables) {
  const rows = [];
  function row(kernel, n, unit, jsFn, wasmFn, checkJS, checkWasm, note) {
    const r = benchPair(jsFn, wasmFn);
    const entry = {
      kernel, batchSize: n, unit,
      jsMedianMs: r.js.medianMs, jsP95Ms: r.js.p95Ms,
      wasmMedianMs: r.wasm.medianMs, wasmP95Ms: r.wasm.p95Ms,
      speedupMedian: r.js.medianMs / r.wasm.medianMs,
      jsNsPerElement: r.js.medianMs * 1e6 / n,
      wasmNsPerElement: r.wasm.medianMs * 1e6 / n,
      samples: r.js.samples,
      checksumMatch: checkJS() === checkWasm(),
      note: note || ''
    };
    rows.push(entry);
    console.log(kernel.padEnd(6), String(n).padStart(8), unit.padEnd(8),
      'JS ' + entry.jsMedianMs.toFixed(4) + ' ms  WASM ' + entry.wasmMedianMs.toFixed(4) +
      ' ms  speedup ' + entry.speedupMedian.toFixed(2) + 'x' +
      (entry.checksumMatch ? '' : '  CHECKSUM MISMATCH'));
    return entry;
  }

  for (const n of [256, 4096, 65536]) {
    const d = genAO(n, 0xD0 + n, false);
    const outFJS = new Float32Array(n * 4), outIJS = new Int32Array(n * 4);
    const outFW = new Float32Array(n * 4), outIW = new Int32Array(n * 4);
    row('ao', n, 'faces',
      it => { for (let q = 0; q < it; ++q) kernels.aoBatchJS(d.inF, d.inI, outFJS, outIJS, n); },
      it => { for (let q = 0; q < it; ++q) wasm.aoWasm(d.inF, d.inI, outFW, outIW, n); },
      () => checksum(outIJS) + checksum(outFJS), () => checksum(outIW) + checksum(outFW),
      'mixed weighted/unweighted faces; marshalling included');
  }
  for (const n of [4096, 65536]) {
    const d = genAO(n, 0xD0 + n, false);
    const outFJS = new Float32Array(n * 4), outIJS = new Int32Array(n * 4);
    const outFW = new Float32Array(n * 4), outIW = new Int32Array(n * 4);
    row('ao-teavmjs', n, 'faces',
      it => { for (let q = 0; q < it; ++q) aoBatchJSDouble(d.inF, d.inI, outFJS, outIJS, n); },
      it => { for (let q = 0; q < it; ++q) wasm.aoWasm(d.inF, d.inI, outFW, outIW, n); },
      () => 0, () => 0,
      'JS column is TeaVM-style double arithmetic (no fround, not bit-exact); checksum n/a');
  }
  for (const n of [100, 4000, 65536]) {
    const d = genAABB(n, 8, 0xE0 + n, false);
    const outJS = new Float64Array(n * 3), outW = new Float64Array(n * 3);
    row('aabb', n, 'sweeps',
      it => { for (let q = 0; q < it; ++q) kernels.aabbBatchJS(d.input, outJS, n, 8); },
      it => { for (let q = 0; q < it; ++q) wasm.aabbWasm(d.input, outW, n, 8); },
      () => checksum(outJS), () => checksum(outW),
      'm=8 colliders/sweep, Y->X->Z fold; marshalling included');
  }
  // Gamma naive (tables copied every call) first: it overwrites the resident
  // table region, so resident tables are installed afterwards.
  for (const n of [1024, 65536, 1048576]) {
    const d = genGamma(n, 0xF0 + n, false);
    const outJS = new Int32Array(n), outW = new Int32Array(n);
    row('gamma-naive', n, 'texels',
      it => { for (let q = 0; q < it; ++q) kernels.gammaBatchJS(d.input, outJS, n, true, tables); },
      it => { for (let q = 0; q < it; ++q) wasm.gammaWasm(d.input, outW, n, true, tables); },
      () => checksum(outJS), () => checksum(outW),
      'gammaCorrect branch; tables copied per call (visible overhead)');
  }
  const resident = wasm.gammaTablesResident(tables);
  for (const n of [1024, 65536, 1048576]) {
    const d = genGamma(n, 0xF0 + n, false);
    const outJS = new Int32Array(n), outW = new Int32Array(n);
    row('gamma', n, 'texels',
      it => { for (let q = 0; q < it; ++q) kernels.gammaBatchJS(d.input, outJS, n, true, tables); },
      it => { for (let q = 0; q < it; ++q) resident.gammaWasm(d.input, outW, n, true); },
      () => checksum(outJS), () => checksum(outW),
      'gammaCorrect branch; tables resident, texel marshalling included');
  }
  for (const n of [65536, 1048576]) {
    const d = genGamma(n, 0xF0 + n, false);
    const outJS = new Int32Array(n), outW = new Int32Array(n);
    row('gamma-teavmjs', n, 'texels',
      it => { for (let q = 0; q < it; ++q) gammaBatchJSDouble(d.input, outJS, n, tables); },
      it => { for (let q = 0; q < it; ++q) resident.gammaWasm(d.input, outW, n, true); },
      () => 0, () => 0,
      'JS column is TeaVM-style double arithmetic (no fround, not bit-exact); checksum n/a');
  }
  return rows;
}

/* ---------------- main ---------------------------------------------------- */
function loadWasm() {
  if (!fs.existsSync(WASM_PATH)) {
    console.error('Missing build/kernels.wasm. Run ./perfbench/wasm-kernels/build.sh first.');
    process.exit(2);
  }
  const bytes = fs.readFileSync(WASM_PATH);
  const wasm = kernels.createWasmKernels(bytes);
  if (!wasm) {
    console.error('WebAssembly instantiation failed in this runtime.');
    process.exit(2);
  }
  return { wasm, bytes };
}

function main() {
  const equivOnly = process.argv.includes('--equiv');
  const { wasm, bytes } = loadWasm();
  const tables = loadGammaTables();
  console.log('== equivalence (bit-exact, deterministic seeds) ==');
  const equivalence = runEquivalence(wasm, tables);
  let totalMismatches = 0, totalCases = 0;
  for (const r of equivalence) {
    totalMismatches += r.mismatches;
    totalCases += r.cases;
    console.log(r.kernel.padEnd(6), r.label.padEnd(28), 'cases ' + r.cases,
      'elements ' + r.elements, 'mismatches ' + r.mismatches,
      r.nanCases ? 'nanClass ' + r.nanCases : '');
  }
  if (totalMismatches !== 0) {
    console.error('FAILED: ' + totalMismatches + ' mismatches');
    process.exit(1);
  }
  console.log('OK: 0 mismatches over ' + totalCases + ' cases');
  if (equivOnly) return;

  console.log('== benchmark JS vs WASM (marshalling included in WASM) ==');
  const benchmarks = runBenchmarks(wasm, tables);
  const zlib = require('zlib');
  const report = {
    generated: new Date().toISOString(),
    machine: os.cpus()[0].model + ' x' + os.cpus().length + ', ' + os.platform() + ' ' + os.arch(),
    node: process.version,
    wasmBytes: bytes.length,
    wasmGzipBytes: zlib.gzipSync(bytes, { level: 9 }).length,
    wasmBase64Chars: bytes.toString('base64').length,
    equivalence, benchmarks
  };
  fs.mkdirSync(path.dirname(JSON_OUT), { recursive: true });
  fs.writeFileSync(JSON_OUT, JSON.stringify(report, null, 2) + '\n');
  console.log('wrote ' + path.relative(ROOT, JSON_OUT));
}

if (require.main === module) main();
module.exports = { runEquivalence, loadGammaTables, loadWasm, genAO, genAABB, genGamma };
