// Node.js replicas for Frente 3 (render/tick exact optimizations).
//
// 1. RenderGlobal.renderEntities / renderShadowLODEntities: per render-info
//    entry the old code calls theWorld.getChunkFromBlockCoords(pos)
//    (= ChunkProviderClient.provideChunk(pos.x>>4, pos.z>>4)
//     = LongHashMap.getValueByKey(chunkXZ2Int) + blankChunk fallback)
//    and pos.getY()/16. Up to 16 sections share one (chunkX,chunkZ) column.
//    Candidates: (a) 1-entry column memo in locals, (b) 512-entry direct-mapped
//    column cache with generation stamp (fields on RenderGlobal, bumped per
//    call so nothing survives across frames). The renderInfos order is
//    simulated with the real setupTerrain BFS shape (EnumFacing order
//    DOWN,UP,NORTH,SOUTH,WEST,EAST; queue FIFO; frustum gate approximated by
//    a half-space / cone; isVisible facing gate assumed open, which only
//    *adds* entries vs. real terrain).
//
// 2. SpawnerAnimals.findChunksForSpawning: allocates a ChunkCoordIntPair for
//    each of the 17x17=289 positions per non-spectator player, every server
//    tick, then HashSet.contains + chunkExists + maybe add. Candidate:
//    reusable 17x17 pair grid on the SpawnerAnimals instance, shifted (with
//    overlap reuse) when the player crosses a chunk border, flat index loop
//    (same visit order as the nested l/i1 loops). A direct-mapped pair cache
//    was measured first and rejected: per-pair lookup cost more than the
//    allocation it saved in V8. Java HashSet is replicated (bucket chains,
//    ChunkCoordIntPair.hashCode/equals) so iteration order can be compared.
//
// 3. ClippingHelper.isBoxInFrustum: old = 8 corner dots per plane with
//    short-circuit; candidate = positive-vertex (1 dot per plane) with a
//    fallback to the old path for inverted/NaN boxes. Differential-tested
//    incl. NaN, infinities, degenerate and inverted boxes, zero/NaN plane
//    components. REJECTED on measurement (see timing below): exact, and
//    2.2 vs 8.4 dots/box, but ~7% slower in V8 -- the old short-circuit +
//    inlined dot beats the sign-select branches. Also note there are no
//    AxisAlignedBB temporaries in Frustum/ClippingHelper/RenderGlobal
//    culling to reuse: RenderChunk.boundingBox is preallocated in
//    RenderChunk.setPosition and passed by reference.
//
// Run: node perfbench/js/bench_render_tick.js

"use strict";
const { performance } = require("perf_hooks");

let failures = 0;
function check(cond, msg) { if (!cond) { failures++; console.log("FAIL:", msg); } }
function bench(name, iters, fn) {
  fn(); // warmup / correctness pass
  let best = Infinity, sink = 0;
  for (let r = 0; r < 5; r++) {
    const t0 = performance.now();
    for (let i = 0; i < iters; i++) sink += fn();
    const dt = performance.now() - t0;
    if (dt < best) best = dt;
  }
  console.log(`  ${name}: ${(best * 1e6 / iters).toFixed(1)} ns/op (sink=${sink})`);
  return best * 1e6 / iters;
}

// =====================================================================
// 1. renderEntities column lookup
// =====================================================================
console.log("== 1. RenderGlobal.renderEntities chunk-column lookup ==");

// LongHashMap replica (4096 buckets, chained), keys are chunkXZ2Int packed
// into a JS number via (x>>>0) + (z>>>0)*2^32 -- exact for int32 pairs.
function packKey(x, z) { return (x >>> 0) + (z >>> 0) * 4294967296; }
function hashedKey(x, z) { // getHashedKey(chunkXZ2Int(x,z)), int32 arithmetic
  let h = Math.imul(x, 0x9E3779B9) ^ Math.imul(z, 0xC2B2AE35);
  h ^= h >>> 16; h = Math.imul(h, 0x85EBCA6B); h ^= h >>> 13;
  return h | 0;
}
class LongHashMapReplica {
  constructor() { this.buckets = new Array(4096).fill(null); this.mask = 4095; }
  put(x, z, v) {
    const idx = hashedKey(x, z) & this.mask, key = packKey(x, z);
    this.buckets[idx] = { key, value: v, next: this.buckets[idx] };
  }
  getValueByKey(x, z) {
    const key = packKey(x, z);
    for (let e = this.buckets[hashedKey(x, z) & this.mask]; e; e = e.next)
      if (e.key === key) return e.value;
    return null;
  }
}

// setupTerrain BFS order simulation. Grid: (2R+1)^2 columns x 16 sections,
// camera at center column, eye section 4 (y=64). Frustum gate: section center
// must satisfy dot(dir, center-cam) > -24 (rough cone slack) when enabled.
function bfsRenderInfos(R, frustumGate) {
  const W = 2 * R + 1, H = 16;
  const seen = new Uint8Array(W * W * H);
  const idx = (x, y, z) => ((z + R) * H + y) * W + (x + R);
  const queue = [[0, 4, 0]]; seen[idx(0, 4, 0)] = 1;
  const out = []; // [chunkX, sectionY, chunkZ]
  const dirs = [[0,-1,0],[0,1,0],[0,0,-1],[0,0,1],[-1,0,0],[1,0,0]]; // DOWN UP NORTH SOUTH WEST EAST
  const dirx = 0.6, dirz = -0.8; // looking north-east-ish, horizontal
  for (let head = 0; head < queue.length; head++) {
    const [x, y, z] = queue[head];
    out.push([x, y, z]);
    for (const [dx, dy, dz] of dirs) {
      const nx = x + dx, ny = y + dy, nz = z + dz;
      if (nx < -R || nx > R || nz < -R || nz > R || ny < 0 || ny >= H) continue;
      const i = idx(nx, ny, nz);
      if (seen[i]) continue;
      if (frustumGate) {
        // 3D cone approx of the real frustum test (eye y=65.6, diag half-angle
        // ~51deg, slack for the 16^3 box): only shapes the entry count/order.
        const cx = nx * 16 + 8, cy = ny * 16 + 8 - 65.6, cz = nz * 16 + 8;
        const dot = dirx * cx + dirz * cz;
        const dist = Math.sqrt(cx * cx + cy * cy + cz * cz);
        if (dot < 0.5 * dist - 28) continue;
      }
      seen[i] = 1; queue.push([nx, ny, nz]);
    }
  }
  return out;
}

for (const [R, gate, label] of [[12, true, "R=12 frustum-gated"], [12, false, "R=12 ungated"], [8, true, "R=8 frustum-gated"]]) {
  const infos = bfsRenderInfos(R, gate);
  const cols = new Set(infos.map(([x, , z]) => x + "," + z));
  let consec = 0;
  for (let i = 1; i < infos.length; i++)
    if (infos[i][0] === infos[i-1][0] && infos[i][2] === infos[i-1][2]) consec++;
  console.log(`  ${label}: renderInfos=${infos.length} distinctColumns=${cols.size} ` +
    `sections/column=${(infos.length / cols.size).toFixed(2)} consecutiveSameColumn=${consec} (${(100 * consec / infos.length).toFixed(1)}%)`);
}

// Timing on the R=12 frustum-gated sequence, offset to realistic world coords.
{
  const infos = bfsRenderInfos(12, true).map(([x, y, z]) => [x + 137, y, z - 58]);
  const map = new LongHashMapReplica();
  const blank = { entityLists: Array.from({length: 16}, () => ({ empty: true })) };
  for (let x = -16; x <= 16; x++) for (let z = -16; z <= 16; z++)
    map.put(x + 137, z - 58, { entityLists: Array.from({length: 16}, (_, s) => ({ empty: s !== 4 })) });
  const provideChunk = (cx, cz) => map.getValueByKey(cx, cz) || blank;

  // old: lookup + getY()/16 per entry (pos.y = section*16)
  const oldFn = () => {
    let n = 0;
    for (const [cx, sec, cz] of infos) {
      const chunk = provideChunk(cx, cz);
      if (!chunk.entityLists[(sec * 16) / 16].empty) n++;
    }
    return n;
  };
  // (a) 1-entry memo
  const memo1Fn = () => {
    let n = 0, lastX = 0, lastZ = 0, lastChunk = null;
    for (const [cx, sec, cz] of infos) {
      let chunk;
      if (lastChunk !== null && cx === lastX && cz === lastZ) chunk = lastChunk;
      else { chunk = provideChunk(cx, cz); lastX = cx; lastZ = cz; lastChunk = chunk; }
      if (!chunk.entityLists[sec].empty) n++;
    }
    return n;
  };
  // (b) 512-entry direct-mapped, generation-stamped (arrays reused across calls)
  const cacheX = new Int32Array(1024), cacheZ = new Int32Array(1024),
        cacheChunk = new Array(1024).fill(null), cacheGen = new Int32Array(1024);
  let gen = 0;
  const dmFn = () => {
    gen++;
    let n = 0;
    for (const [cx, sec, cz] of infos) {
      const slot = (Math.imul(cx, 0x9E3779B9) ^ Math.imul(cz, 0x85EBCA6B)) >>> 22 & 1023;
      let chunk;
      if (cacheGen[slot] === gen && cacheX[slot] === cx && cacheZ[slot] === cz) chunk = cacheChunk[slot];
      else { chunk = provideChunk(cx, cz); cacheGen[slot] = gen; cacheX[slot] = cx; cacheZ[slot] = cz; cacheChunk[slot] = chunk; }
      if (!chunk.entityLists[sec].empty) n++;
    }
    return n;
  };
  check(oldFn() === memo1Fn() && oldFn() === dmFn(), "renderEntities kernels disagree");
  console.log(`  per renderEntities call (${infos.length} entries):`);
  const tOld = bench("old provideChunk per section", 2000, oldFn);
  const tMemo = bench("1-entry column memo       ", 2000, memo1Fn);
  const tDm = bench("1024 direct-mapped + gen  ", 2000, dmFn);
  console.log(`  speedup memo1=${(tOld/tMemo).toFixed(2)}x directMapped=${(tOld/tDm).toFixed(2)}x`);
}

// =====================================================================
// 2. SpawnerAnimals pair allocation
// =====================================================================
console.log("== 2. SpawnerAnimals eligible-chunk scan (17x17 per player per tick) ==");

function pairHash(x, z) { // ChunkCoordIntPair.hashCode, int32
  const i = (Math.imul(1664525, x) + 1013904223) | 0;
  const j = (Math.imul(1664525, (z ^ -559038737) | 0) + 1013904223) | 0;
  return (i ^ j) | 0;
}
// Java HashSet replica: power-of-two table, spread = h ^ (h>>>16), chains,
// resize at 0.75 load (rehash preserves bucket scan order like Java 8 lo/hi split
// only approximately -- iteration-order comparison below uses same replica for
// both sides, which is the point: identical hash/insertion sequence).
class JavaHashSetReplica {
  constructor() { this.table = new Array(16).fill(null); this.size = 0; this.threshold = 12; }
  clear() { this.table.fill(null); this.size = 0; }
  spread(h) { return (h ^ (h >>> 16)) | 0; }
  contains(p) {
    const tab = this.table;
    for (let e = tab[this.spread(pairHash(p.x, p.z)) & (tab.length - 1)]; e; e = e.next)
      if (e.p === p || (e.p.x === p.x && e.p.z === p.z)) return true;
    return false;
  }
  add(p) {
    if (this.size + 1 > this.threshold) this.resize();
    const tab = this.table, idx = this.spread(pairHash(p.x, p.z)) & (tab.length - 1);
    for (let e = tab[idx]; e; e = e.next)
      if (e.p === p || (e.p.x === p.x && e.p.z === p.z)) return false;
    tab[idx] = { p, next: tab[idx] }; this.size++; return true;
  }
  resize() {
    const old = this.table, nt = new Array(old.length * 2).fill(null);
    for (let i = 0; i < old.length; i++) {
      let lo = null, loTail = null, hi = null, hiTail = null;
      for (let e = old[i]; e;) {
        const next = e.next;
        if ((this.spread(pairHash(e.p.x, e.p.z)) & old.length) === 0) {
          if (!loTail) lo = e; else loTail.next = e; loTail = e;
        } else { if (!hiTail) hi = e; else hiTail.next = e; hiTail = e; }
        e = next;
      }
      if (loTail) { loTail.next = null; nt[i] = lo; }
      if (hiTail) { hiTail.next = null; nt[i + old.length] = hi; }
    }
    this.table = nt; this.threshold = nt.length * 0.75;
  }
  iterationOrder() {
    const out = [];
    for (const head of this.table) for (let e = head; e; e = e.next) out.push(e.p.x + "," + e.p.z);
    return out.join(";");
  }
}

let pairAllocs = 0;
class Pair { constructor(x, z) { pairAllocs++; this.x = x; this.z = z; } }

// One findChunksForSpawning scan phase for `players` at given chunk coords.
// chunkExists/borderContains assumed true (loaded area, inside border) --
// the allocation+hash path is what differs.
function scanOld(players, set) {
  set.clear(); let i = 0;
  for (const [px, pz] of players) {
    for (let l = -8; l <= 8; l++) for (let i1 = -8; i1 <= 8; i1++) {
      const flag = l === -8 || l === 8 || i1 === -8 || i1 === 8;
      const pair = new Pair(l + px, i1 + pz);
      if (!set.contains(pair)) { ++i; if (!flag) set.add(pair); }
    }
  }
  return i;
}
const BORDER = new Array(289);
for (let l = -8; l <= 8; l++) for (let i1 = -8; i1 <= 8; i1++)
  BORDER[(l + 8) * 17 + (i1 + 8)] = (l === -8 || l === 8 || i1 === -8 || i1 === 8);
let pairGrid = new Array(289).fill(null), pairGridAlt = new Array(289).fill(null);
let pairGridX = 0, pairGridZ = 0, pairGridValid = false;
function ensurePairGrid(px, pz) {
  if (pairGridValid && px === pairGridX && pz === pairGridZ) return;
  const dx = px - pairGridX, dz = pz - pairGridZ;
  if (pairGridValid && dx >= -16 && dx <= 16 && dz >= -16 && dz <= 16) {
    for (let l = -8; l <= 8; l++) for (let i1 = -8; i1 <= 8; i1++) {
      const ol = l + dx, oi = i1 + dz;
      pairGridAlt[(l + 8) * 17 + (i1 + 8)] = (ol >= -8 && ol <= 8 && oi >= -8 && oi <= 8)
        ? pairGrid[(ol + 8) * 17 + (oi + 8)] : new Pair(l + px, i1 + pz);
    }
  } else {
    for (let l = -8; l <= 8; l++) for (let i1 = -8; i1 <= 8; i1++)
      pairGridAlt[(l + 8) * 17 + (i1 + 8)] = new Pair(l + px, i1 + pz);
  }
  const t = pairGrid; pairGrid = pairGridAlt; pairGridAlt = t;
  pairGridX = px; pairGridZ = pz; pairGridValid = true;
}
function scanNew(players, set) {
  set.clear(); let i = 0;
  for (const [px, pz] of players) {
    ensurePairGrid(px, pz);
    for (let idx = 0; idx < 289; idx++) {
      const pair = pairGrid[idx];
      if (!set.contains(pair)) { ++i; if (!BORDER[idx]) set.add(pair); }
    }
  }
  return i;
}

{
  // differential: moving player, two players overlapping, far teleport (cache evictions)
  const setA = new JavaHashSetReplica(), setB = new JavaHashSetReplica();
  const scenarios = [
    [[10, -3]], [[10, -3]], [[11, -3]], [[11, -2]],
    [[11, -2], [14, 0]], [[100000, -99999]], [[100000, -99999]], [[-5, 7], [-5, 7]],
  ];
  for (const players of scenarios) {
    const ia = scanOld(players, setA), ib = scanNew(players, setB);
    check(ia === ib, `spawner count i differs ${ia} vs ${ib}`);
    check(setA.iterationOrder() === setB.iterationOrder(),
      `spawner iteration order differs for ${JSON.stringify(players)}`);
  }
  console.log("  differential (count + HashSet iteration order): ok over", scenarios.length, "scenarios");

  const players = [[137, -58]];
  pairAllocs = 0; scanOld(players, setA); const allocOld = pairAllocs;
  scanNew(players, setB); // warm cache
  pairAllocs = 0; scanNew(players, setB); const allocNewWarm = pairAllocs;
  pairAllocs = 0; scanNew([[138, -58]], setB); const allocNewStep = pairAllocs; // crossed chunk border
  console.log(`  pair allocations per scan: old=${allocOld} new(warm, same chunk)=${allocNewWarm} new(crossed border)=${allocNewStep}`);
  bench("old scan 1 player", 20000, () => scanOld(players, setA));
  bench("new scan 1 player", 20000, () => scanNew(players, setB));
}

// =====================================================================
// 3. ClippingHelper.isBoxInFrustum
// =====================================================================
console.log("== 3. ClippingHelper.isBoxInFrustum (per render chunk per frame) ==");

function dot(p, x, y, z) { return p[0] * x + p[1] * y + p[2] * z + p[3]; }
function isBoxOld(frustum, d1, d2, d3, d4, d5, d6) {
  for (let i = 0; i < 6; i++) {
    const p = frustum[i];
    if (dot(p, d1, d2, d3) <= 0 && dot(p, d4, d2, d3) <= 0 &&
        dot(p, d1, d5, d3) <= 0 && dot(p, d4, d5, d3) <= 0 &&
        dot(p, d1, d2, d6) <= 0 && dot(p, d4, d2, d6) <= 0 &&
        dot(p, d1, d5, d6) <= 0 && dot(p, d4, d5, d6) <= 0) return false;
  }
  return true;
}
function isBoxNew(frustum, d1, d2, d3, d4, d5, d6) {
  // One upfront guard: finite, non-inverted box. Width NaN (NaN bound or
  // inf-inf), negative (inverted) or +inf (infinite bound) all fall back to
  // the verbatim 8-corner path, so the p-vertex path only sees finite
  // d1<=d4 etc., where a==0 picking d1 is exact (0*finite = +-0).
  const w = d4 - d1, h = d5 - d2, dep = d6 - d3;
  if (!(w >= 0 && h >= 0 && dep >= 0 && w < Infinity && h < Infinity && dep < Infinity))
    return isBoxOld(frustum, d1, d2, d3, d4, d5, d6);
  for (let i = 0; i < 6; i++) {
    const p = frustum[i], a = p[0], b = p[1], c = p[2];
    const x = a > 0 ? d4 : d1;
    const y = b > 0 ? d5 : d2;
    const z = c > 0 ? d6 : d3;
    if (a * x + b * y + c * z + p[3] <= 0) return false;
  }
  return true;
}

// Realistic frustum planes: camera at origin looking -Z, fovY 70, aspect 16/9,
// near 0.05 far 192 (R=12). Plane form a*x+b*y+c*z+d > 0 inside (normalized).
function makeFrustum(yawDeg, pitchDeg) {
  const yaw = yawDeg * Math.PI / 180, pitch = pitchDeg * Math.PI / 180;
  const fwd = [-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), -Math.cos(yaw) * Math.cos(pitch)];
  const right = [Math.cos(yaw), 0, -Math.sin(yaw)];
  const up = [right[1]*fwd[2]-right[2]*fwd[1], right[2]*fwd[0]-right[0]*fwd[2], right[0]*fwd[1]-right[1]*fwd[0]];
  const tanY = Math.tan(35 * Math.PI / 180), tanX = tanY * 16 / 9;
  const plane = (n) => { const l = Math.hypot(...n); return [n[0]/l, n[1]/l, n[2]/l, 0]; };
  const cross = (a, b) => [a[1]*b[2]-a[2]*b[1], a[2]*b[0]-a[0]*b[2], a[0]*b[1]-a[1]*b[0]];
  const add = (a, b, s) => [a[0]+s*b[0], a[1]+s*b[1], a[2]+s*b[2]];
  return [
    plane(cross(add(fwd, right, -tanX), up)),   // left
    plane(cross(up, add(fwd, right, tanX))),    // right
    plane(cross(add(fwd, up, tanY), right)),    // top
    plane(cross(right, add(fwd, up, -tanY))),   // bottom
    [fwd[0], fwd[1], fwd[2], -0.05],            // near (approx: d=-near along fwd)
    [-fwd[0], -fwd[1], -fwd[2], 192],           // far
  ].map(p => p.map(Math.fround)); // frustum[] is float[] in Java
}

{
  // differential over chunk-section grid for several view directions
  let cases = 0, inside = 0;
  for (const [yaw, pitch] of [[0,0],[37,10],[-123,-25],[179,45],[90,0],[0,89],[0,-89],[215,5]]) {
    const fr = makeFrustum(yaw, pitch);
    for (let cx = -13; cx <= 13; cx++) for (let cy = 0; cy < 16; cy++) for (let cz = -13; cz <= 13; cz++) {
      const x = cx * 16, y = cy * 16 - 64, z = cz * 16;
      const a = isBoxOld(fr, x, y, z, x + 16, y + 16, z + 16);
      const b = isBoxNew(fr, x, y, z, x + 16, y + 16, z + 16);
      cases++; if (a) inside++;
      check(a === b, `frustum grid mismatch yaw=${yaw} pitch=${pitch} box=${cx},${cy},${cz}`);
    }
  }
  console.log(`  differential grid: ${cases} cases, ${inside} inside, mismatches=${failures}`);

  // adversarial differential: random planes/boxes incl NaN/Inf/zero/inverted
  let seed = 0x12345678;
  const rnd = () => (seed = (Math.imul(seed, 1664525) + 1013904223) | 0) / 4294967296 + 0.5;
  const specials = [NaN, Infinity, -Infinity, 0, -0, 1e308, -1e308, 1e-308, Number.MIN_VALUE];
  const pick = (scale) => rnd() < 0.08 ? specials[(rnd() * specials.length) | 0] : (rnd() * 2 - 1) * scale;
  let adv = 0;
  for (let t = 0; t < 200000; t++) {
    const fr = Array.from({length: 6}, () => [pick(1), pick(1), pick(1), pick(100)].map(Math.fround));
    const box = [pick(200), pick(200), pick(200), pick(200), pick(200), pick(200)];
    if (rnd() < 0.7) { // mostly normal boxes
      for (let k = 0; k < 3; k++) if (box[k] > box[k+3]) [box[k], box[k+3]] = [box[k+3], box[k]];
    }
    const a = isBoxOld(fr, ...box), b = isBoxNew(fr, ...box);
    adv++;
    if (a !== b) { check(false, `adversarial mismatch fr=${fr} box=${box} old=${a} new=${b}`); break; }
  }
  console.log(`  differential adversarial: ${adv} cases`);

  // timing: all sections R=12 tested per frame in setupTerrain BFS expansion.
  // Flat Float64Array + interleaved A/B rounds with median ratio, because
  // this VM's absolute timings drift and an array-of-arrays harness buries
  // the kernel (~17ns/box floor for both).
  const fr = makeFrustum(37, 10);
  const flat = [];
  for (let cx = -13; cx <= 13; cx++) for (let cy = 0; cy < 16; cy++) for (let cz = -13; cz <= 13; cz++)
    flat.push(cx*16, cy*16-64, cz*16, cx*16+16, cy*16-48, cz*16+16);
  const boxes = new Float64Array(flat), nb = boxes.length / 6;
  const sweep = (fn) => { let n = 0;
    for (let i = 0; i < boxes.length; i += 6)
      if (fn(fr, boxes[i], boxes[i+1], boxes[i+2], boxes[i+3], boxes[i+4], boxes[i+5])) n++;
    return n; };
  for (let i = 0; i < 100; i++) { sweep(isBoxOld); sweep(isBoxNew); }
  const ratios = []; let sink = 0, tOldMed = 0, tNewMed = 0;
  const olds = [], news = [];
  for (let r = 0; r < 15; r++) {
    let t0 = performance.now(); for (let i = 0; i < 100; i++) sink += sweep(isBoxOld);
    const tOld = performance.now() - t0;
    t0 = performance.now(); for (let i = 0; i < 100; i++) sink += sweep(isBoxNew);
    const tNew = performance.now() - t0;
    ratios.push(tOld / tNew); olds.push(tOld); news.push(tNew);
  }
  ratios.sort((a, b) => a - b); olds.sort((a, b) => a - b); news.sort((a, b) => a - b);
  console.log(`  per sweep of ${nb} section boxes: old=${(olds[7] * 10).toFixed(1)}us ` +
    `new=${(news[7] * 10).toFixed(1)}us median ratio old/new=${ratios[7].toFixed(3)} (sink=${sink})`);
  console.log("  -> p-vertex REJECTED: exact but slower in V8; production code unchanged.");
}

console.log(failures === 0 ? "ALL CHECKS PASSED" : `${failures} FAILURES`);
process.exit(failures === 0 ? 0 : 1);
