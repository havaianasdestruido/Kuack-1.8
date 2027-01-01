#!/usr/bin/env node
/* Testes do núcleo do coletor/profiler. Rodar: node perfbench/js/test_frametime_collector.js */
"use strict";
const assert = require("assert");
const { RingBuffer, percentile, summarize, SectionAccumulator, DrawCallCounter } =
  require("./frametime_collector.js");

// RingBuffer: ordem cronológica e wrap-around
const rb = new RingBuffer(4);
[1, 2, 3].forEach((v) => rb.push(v));
assert.deepStrictEqual(rb.toArray(), [1, 2, 3]);
[4, 5, 6].forEach((v) => rb.push(v)); // sobrescreve 1,2
assert.deepStrictEqual(rb.toArray(), [3, 4, 5, 6]);
rb.clear();
assert.deepStrictEqual(rb.toArray(), []);

// Percentil nearest-rank: mesma definição do ab_harness.py
const s100 = Array.from({ length: 100 }, (_, i) => i + 1); // 1..100
assert.strictEqual(percentile(s100, 0.5), 50);
assert.strictEqual(percentile(s100, 0.95), 95);
assert.strictEqual(percentile(s100, 0.99), 99);
assert.strictEqual(percentile([7], 0.99), 7);

const st = summarize(s100);
assert.strictEqual(st.n, 100);
assert.strictEqual(st.mean, 50.5);
assert.strictEqual(st.median, 50);
assert.strictEqual(st.p95, 95);
assert.strictEqual(st.min, 1);
assert.strictEqual(st.max, 100);
assert.throws(() => summarize([]));

// Seções aninhadas com relógio falso determinístico
let now = 0;
const acc = new SectionAccumulator(() => now);
acc.begin("frame"); now += 2;
acc.begin("tick"); now += 3; acc.end();       // tick = 3
acc.begin("render"); now += 5; acc.end();     // render = 5
now += 1; acc.end();                          // frame = 11 (inclusivo)
const snap = acc.snapshot(1);
assert.strictEqual(snap.tick.meanMsPerCall, 3);
assert.strictEqual(snap.render.meanMsPerFrame, 5);
assert.strictEqual(snap.frame.maxMs, 11);
assert.throws(() => acc.end());

// Draw calls
const dc = new DrawCallCounter();
dc.drawArrays += 10; dc.drawElements += 5; dc.drawElementsInstanced += 2;
assert.strictEqual(dc.total(), 17);
dc.reset();
assert.strictEqual(dc.total(), 0);

console.log("test_frametime_collector: OK (ring, percentis, seções, draw calls)");
