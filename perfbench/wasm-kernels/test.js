'use strict';
/*
 * Test entry point (equivalence + smoke). Exit code != 0 on any failure.
 *
 *   ./perfbench/wasm-kernels/build.sh
 *   node perfbench/wasm-kernels/test.js
 */
const fs = require('fs');
const path = require('path');
const kernels = require('./kernels.js');
const harness = require('./harness.js');

let failures = 0;
function check(name, cond) {
  console.log((cond ? 'ok   ' : 'FAIL ') + name);
  if (!cond) ++failures;
}

const { wasm, bytes } = harness.loadWasm();
const tables = harness.loadGammaTables();

// 1. Full equivalence suite (bit-exact, deterministic seeds).
const equivalence = harness.runEquivalence(wasm, tables);
const mismatches = equivalence.reduce((s, r) => s + r.mismatches, 0);
check('equivalence: 0 mismatches over ' +
  equivalence.reduce((s, r) => s + r.cases, 0) + ' cases', mismatches === 0);

// 2. Embedded base64 decodes to the exact built wasm.
const embedded = require('./kernels_wasm_base64.js');
check('embedded base64 == build/kernels.wasm (' + bytes.length + ' bytes)',
  Buffer.from(embedded).equals(bytes));

// 3. Fallback behaviour: no bytes / garbage bytes -> JS API, still correct.
for (const [label, bad] of [['null bytes', null], ['garbage bytes', new Uint8Array([1, 2, 3])]]) {
  const api = kernels.createKernelApi(bad);
  check(label + ' -> mode js', api.mode === 'js');
  const d = harness.genAO(1000, 0x5EED, false);
  const outF = new Float32Array(4000), outI = new Int32Array(4000);
  const refF = new Float32Array(4000), refI = new Int32Array(4000);
  api.ao(d.inF, d.inI, outF, outI, 1000);
  kernels.aoBatchJS(d.inF, d.inI, refF, refI, 1000);
  check(label + ' fallback ao output identical',
    Buffer.from(outF.buffer).equals(Buffer.from(refF.buffer)) &&
    Buffer.from(outI.buffer).equals(Buffer.from(refI.buffer)));
}

// 4. Unified API in wasm mode, interleaved kernels: resident gamma tables
//    must survive ao/aabb buffer layouts between gamma calls.
{
  const api = kernels.createKernelApi(bytes);
  check('valid bytes -> mode wasm', api.mode === 'wasm');
  const g = harness.genGamma(10000, 0x6A11, false);
  const gOut1 = new Int32Array(g.n), gOut2 = new Int32Array(g.n), gRef = new Int32Array(g.n);
  api.gamma(g.input, gOut1, g.n, true, tables);
  const a = harness.genAO(10000, 0x6A12, false);
  api.ao(a.inF, a.inI, new Float32Array(40000), new Int32Array(40000), 10000);
  const b = harness.genAABB(10000, 8, 0x6A13, false);
  api.aabb(b.input, new Float64Array(30000), 10000, 8);
  api.gamma(g.input, gOut2, g.n, true, tables);
  kernels.gammaBatchJS(g.input, gRef, g.n, true, tables);
  check('gamma resident tables survive interleaved ao/aabb',
    Buffer.from(gOut1.buffer).equals(Buffer.from(gRef.buffer)) &&
    Buffer.from(gOut2.buffer).equals(Buffer.from(gRef.buffer)));
}

// 5. Java loader smoke (source-level; TeaVM compile is the coordinator's
//    integration step): toggle, fallback wiring, generated constants fresh.
{
  const javaDir = path.join(__dirname, '..', '..',
    'sources/teavm/java/net/lax1dude/eaglercraft/v1_8/internal/wasm');
  const loader = fs.readFileSync(path.join(javaDir, 'WasmKernels.java'), 'utf8');
  check('WasmKernels.java gates on ?wasm=1', loader.includes('wasm=(1|true)'));
  check('WasmKernels.java uses createKernelApi (wasm + JS fallback)',
    loader.includes('createKernelApi'));
  const generated = fs.readFileSync(path.join(javaDir, 'WasmKernelsBase64.java'), 'utf8');
  check('WasmKernelsBase64.java carries BASE64 + KERNELS_JS',
    generated.includes('static final String BASE64') &&
    generated.includes('static final String KERNELS_JS'));
  const base64Section = generated.slice(generated.indexOf('String BASE64'),
    generated.indexOf('String KERNELS_JS'));
  const b64InJava = [...base64Section.matchAll(/"([A-Za-z0-9+/=]+)"/g)].map(m => m[1]).join('');
  check('Java BASE64 decodes to build/kernels.wasm',
    Buffer.from(b64InJava, 'base64').equals(bytes));
}

if (failures !== 0) {
  console.error(failures + ' check(s) FAILED');
  process.exit(1);
}
console.log('all checks passed');
