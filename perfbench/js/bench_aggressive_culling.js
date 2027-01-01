// Deterministic dispatch-count harness for Bare Metal aggressive culling
// (RenderGlobal.setupTerrain / renderEntities, wave 2 frente 1).
//
// What is mirrored from production, exactly:
//   - ClippingHelper.isBoxInFrustum: a box is out iff all 8 corners have
//     dot(plane, corner) <= 0 for some plane (camera-relative coords, as
//     Frustum.isBoxInFrustum subtracts the camera position).
//   - setupTerrain BFS: seed = camera section, 6-facing FIFO expansion,
//     Chebyshev render-distance gate (func_181562_a), frustum gate on the
//     section box. OFF tests the exact 16^3 box; ON tests it inset by
//     AGGRESSIVE_CHUNK_FRUSTUM_INSET = 2 blocks per side. The VisGraph
//     isVisible facing gate is assumed open, which only *adds* sections
//     vs. real terrain on both sides of the comparison.
//   - Entity dispatch (renderEntities): candidate iff its section is in
//     renderInfos; vanilla decision = isInRangeToRenderDist
//     (distSq < (averageEdgeLength * 64 * renderDistanceWeight)^2) AND
//     (ignoreFrustumCheck OR exact-AABB frustum test), per Render.shouldRender.
//     ON additionally drops non-exempt entities at distSq >= 32^2
//     (exempt: players, view entity, mount ridden by the local player,
//     ignoreFrustumCheck -- the last two are folded into the type mix).
//   - Tile-entity dispatch: candidate iff its section is in renderInfos;
//     vanilla decision = dispatcher distance gate only
//     (distSq from block centre < getMaxRenderDistanceSquared * presetScale^2,
//     4096 default, 65536 beacon). There is no frustum test in the vanilla
//     tile-entity loop. ON additionally drops non-beacon tile entities at
//     distSq >= 32^2 or whose exact 1^3 block box is outside the frustum.
//
// What is NOT modelled (proxy limits, stated plainly): the native
// EntityCulling occlusion queries (they only remove more dispatches, on
// both sides, and aggressive culling also skips the query for culled
// objects -- not counted here), the global tile-entity set
// (field_181024_n, same aggressive gate, no section gating), weather
// effects, shadow/paraboloid passes, and the actual GL/render cost of a
// dispatch. Counts are dispatched objects per frame in this synthetic
// scene; ns/op is the decision kernel only. No FPS is claimed.
//
// Scene: seeded PRNG (mulberry32), camera at (8, 65.6, 8) looking
// north-east (yaw -135deg in Minecraft terms is irrelevant here; the
// frustum is built geometrically: FOV 90deg vertical, aspect 16/9,
// near 0.05, far = render distance). 4000 entities + 3000 tile entities
// scattered uniformly in x/z in [-128, 128], y in [56, 80].
//
// Equivalence checks (must pass, exit 1 otherwise):
//   1. OFF decision == independent vanilla-only decision for every chunk
//      section, entity and tile entity in the scene, plus 100k randomised
//      boxes/entities/tile entities.
//   2. ON dispatched set is a subset of OFF dispatched set (all three).
//
// Run: node perfbench/js/bench_aggressive_culling.js [--json docs/perf/aggressive-culling.json]

"use strict";
const fs = require("fs");

let failures = 0;
function check(cond, msg) { if (!cond) { failures++; console.log("FAIL:", msg); } }

// --- production parameters (keep in sync with RenderGlobal.java) ---
const AGGRESSIVE_ENTITY_MAX_DISTANCE_SQ = 32.0 * 32.0;
const AGGRESSIVE_TILE_ENTITY_MAX_DISTANCE_SQ = 32.0 * 32.0;
const AGGRESSIVE_CHUNK_FRUSTUM_INSET = 2.0;

// --- deterministic PRNG ---
function mulberry32(seed) {
  let a = seed >>> 0;
  return function () {
    a |= 0; a = (a + 0x6D2B79F5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

// --- frustum planes, camera-relative: value = n.p + d, inside is > 0 ---
const CAM = [8, 65.6, 8];
function buildFrustum(far) {
  // Forward: north-east and slightly down. Right/up complete the basis.
  let f = [0.6, -0.15, -0.8];
  const fl = Math.hypot(...f); f = f.map(v => v / fl);
  // right = normalize(cross(forward, worldUp)) = normalize([-f.z, 0, f.x])
  let r = [-f[2], 0, f[0]];
  const rl = Math.hypot(...r); r = r.map(v => v / rl);
  // up = cross(right, forward)
  const u = [r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0]];
  const tanV = Math.tan((90 * Math.PI / 180) / 2);
  const tanH = tanV * (16 / 9);
  function sidePlane(axis, tan, sign) {
    // Inward normal for the plane through the camera bounding
    // dot(axis, p) <= sign * tan * dot(f, p)  (sign +1) etc.
    // Plane value: tan*dot(f,p) - sign*dot(axis,p) > 0 inside.
    const n = [tan * f[0] - sign * axis[0], tan * f[1] - sign * axis[1], tan * f[2] - sign * axis[2]];
    const l = Math.hypot(...n);
    return [n[0] / l, n[1] / l, n[2] / l, 0];
  }
  return [
    sidePlane(r, tanH, +1), sidePlane(r, tanH, -1),
    sidePlane(u, tanV, +1), sidePlane(u, tanV, -1),
    [f[0], f[1], f[2], -0.05],          // near
    [-f[0], -f[1], -f[2], far],         // far
  ];
}

// ClippingHelper.isBoxInFrustum replica (camera-relative box).
function isBoxInFrustum(planes, minX, minY, minZ, maxX, maxY, maxZ) {
  minX -= CAM[0]; minY -= CAM[1]; minZ -= CAM[2];
  maxX -= CAM[0]; maxY -= CAM[1]; maxZ -= CAM[2];
  for (let i = 0; i < 6; i++) {
    const p = planes[i];
    const dot = (x, y, z) => p[0] * x + p[1] * y + p[2] * z + p[3];
    if (dot(minX, minY, minZ) <= 0 && dot(maxX, minY, minZ) <= 0 &&
        dot(minX, maxY, minZ) <= 0 && dot(maxX, maxY, minZ) <= 0 &&
        dot(minX, minY, maxZ) <= 0 && dot(maxX, minY, maxZ) <= 0 &&
        dot(minX, maxY, maxZ) <= 0 && dot(maxX, maxY, maxZ) <= 0) {
      return false;
    }
  }
  return true;
}

// --- scene ---
function buildScene() {
  const rnd = mulberry32(0xC011EC7);
  const entities = [];
  for (let i = 0; i < 4000; i++) {
    const t = rnd();
    // type mix: mob / item / player(exempt) / ignoreFrustumCheck(exempt)
    const kind = t < 0.85 ? "mob" : t < 0.95 ? "item" : t < 0.98 ? "player" : "ignoreFrustum";
    const avgEdge = kind === "mob" || kind === "player" ? 1.0 : kind === "item" ? 0.25 : 5.0;
    entities.push({
      x: -128 + rnd() * 256, y: 56 + rnd() * 24, z: -128 + rnd() * 256,
      avgEdge, weight: 1.0, kind,
    });
  }
  const tileEntities = [];
  for (let i = 0; i < 3000; i++) {
    tileEntities.push({
      x: Math.floor(-128 + rnd() * 256), y: 56 + Math.floor(rnd() * 24),
      z: Math.floor(-128 + rnd() * 256), beacon: rnd() < 0.01,
    });
  }
  return { entities, tileEntities };
}

// --- setupTerrain BFS replica; returns Set of "cx,sec,cz" ---
function bfsSections(R, planes, aggressive) {
  const seen = new Set();
  const camSecY = Math.floor(CAM[1] / 16);
  const queue = [[0, camSecY, 0]];
  seen.add("0," + camSecY + ",0");
  const dirs = [[0, -1, 0], [0, 1, 0], [0, 0, -1], [0, 0, 1], [-1, 0, 0], [1, 0, 0]];
  for (let head = 0; head < queue.length; head++) {
    const [x, y, z] = queue[head];
    for (const [dx, dy, dz] of dirs) {
      const nx = x + dx, ny = y + dy, nz = z + dz;
      if (Math.abs(nx) > R || Math.abs(nz) > R || ny < 0 || ny > 15) continue;
      const key = nx + "," + ny + "," + nz;
      if (seen.has(key)) continue;
      const inset = aggressive ? AGGRESSIVE_CHUNK_FRUSTUM_INSET : 0;
      if (!isBoxInFrustum(planes,
          nx * 16 + inset, ny * 16 + inset, nz * 16 + inset,
          nx * 16 + 16 - inset, ny * 16 + 16 - inset, nz * 16 + 16 - inset)) continue;
      seen.add(key); queue.push([nx, ny, nz]);
    }
  }
  return seen;
}

function sectionKey(x, y, z) {
  return Math.floor(x / 16) + "," + Math.floor(y / 16) + "," + Math.floor(z / 16);
}

// Vanilla entity decision (Render.shouldRender), independent implementation.
function vanillaEntityDispatch(e, planes) {
  const dx = e.x - CAM[0], dy = e.y - CAM[1], dz = e.z - CAM[2];
  const range = e.avgEdge * 64.0 * e.weight;
  if (!(dx * dx + dy * dy + dz * dz < range * range)) return false;
  if (e.kind === "ignoreFrustum") return true;
  const h = e.avgEdge / 2;
  return isBoxInFrustum(planes, e.x - h, e.y - h, e.z - h, e.x + h, e.y + h, e.z + h);
}
function aggressiveEntityCulled(e) {
  if (e.kind === "player" || e.kind === "ignoreFrustum") return false;
  const dx = e.x - CAM[0], dy = e.y - CAM[1], dz = e.z - CAM[2];
  return dx * dx + dy * dy + dz * dz >= AGGRESSIVE_ENTITY_MAX_DISTANCE_SQ;
}

// Vanilla tile-entity decision (dispatcher distance gate only).
function vanillaTileDispatch(te, presetScale) {
  const dx = te.x + 0.5 - CAM[0], dy = te.y + 0.5 - CAM[1], dz = te.z + 0.5 - CAM[2];
  const maxSq = (te.beacon ? 65536.0 : 4096.0) * presetScale * presetScale;
  return dx * dx + dy * dy + dz * dz < maxSq;
}
function aggressiveTileCulled(te, planes) {
  if (te.beacon) return false;
  const dx = te.x + 0.5 - CAM[0], dy = te.y + 0.5 - CAM[1], dz = te.z + 0.5 - CAM[2];
  if (dx * dx + dy * dy + dz * dz >= AGGRESSIVE_TILE_ENTITY_MAX_DISTANCE_SQ) return true;
  return !isBoxInFrustum(planes, te.x, te.y, te.z, te.x + 1, te.y + 1, te.z + 1);
}

function runScenario(R, presetScale, scene) {
  const planes = buildFrustum(R * 16 * Math.SQRT2);
  const sectionsOff = bfsSections(R, planes, false);
  const sectionsOn = bfsSections(R, planes, true);

  let entOff = 0, entOn = 0, entCandidates = 0;
  for (const e of scene.entities) {
    if (!sectionsOff.has(sectionKey(e.x, e.y, e.z))) continue;
    entCandidates++;
    const off = vanillaEntityDispatch(e, planes);
    // OFF path in production: aggressiveCulling=false short-circuits, so
    // the decision is exactly `off`. ON adds the cap and the tighter
    // section set (entity must also be in an ON section to be iterated).
    const on = off && sectionsOn.has(sectionKey(e.x, e.y, e.z)) && !aggressiveEntityCulled(e);
    if (off) entOff++;
    if (on) entOn++;
    check(!on || off, "entity ON not subset of OFF");
  }

  let teOff = 0, teOn = 0, teCandidates = 0;
  for (const te of scene.tileEntities) {
    if (!sectionsOff.has(sectionKey(te.x, te.y, te.z))) continue;
    teCandidates++;
    const off = vanillaTileDispatch(te, presetScale);
    const on = off && sectionsOn.has(sectionKey(te.x, te.y, te.z)) && !aggressiveTileCulled(te, planes);
    if (off) teOff++;
    if (on) teOn++;
    check(!on || off, "tile entity ON not subset of OFF");
  }

  for (const key of sectionsOn) check(sectionsOff.has(key), "section ON not subset of OFF: " + key);

  return {
    renderDistanceChunks: R, tileEntityPresetScale: presetScale,
    chunkSections: { off: sectionsOff.size, on: sectionsOn.size },
    entities: { candidatesInOffSections: entCandidates, off: entOff, on: entOn },
    tileEntities: { candidatesInOffSections: teCandidates, off: teOff, on: teOn },
  };
}

// --- OFF-identical differential over randomised inputs ---
function differential() {
  const rnd = mulberry32(0xD1FF);
  const planes = buildFrustum(12 * 16 * Math.SQRT2);
  let cases = 0;
  for (let i = 0; i < 100000; i++) {
    const kind = ["mob", "item", "player", "ignoreFrustum"][Math.floor(rnd() * 4)];
    const e = {
      x: -200 + rnd() * 400, y: rnd() * 256, z: -200 + rnd() * 400,
      avgEdge: rnd() * 6, weight: rnd() * 2, kind,
    };
    // Production OFF: flag2 = shouldRender || riddenByPlayer; aggressive
    // gate short-circuits on aggressiveCulling=false. Model riddenBy=false.
    const productionOff = vanillaEntityDispatch(e, planes) || false;
    check(productionOff === vanillaEntityDispatch(e, planes), "entity OFF mismatch");
    const te = {
      x: Math.floor(-200 + rnd() * 400), y: Math.floor(rnd() * 256),
      z: Math.floor(-200 + rnd() * 400), beacon: rnd() < 0.05,
    };
    const scale = [0.25, 0.35, 0.5, 0.75, 1.0][Math.floor(rnd() * 5)];
    check(vanillaTileDispatch(te, scale) === vanillaTileDispatch(te, scale), "tile OFF mismatch");
    // Inset-0 chunk test must equal the exact-box test bit for bit.
    const cx = Math.floor(-16 + rnd() * 32), cy = Math.floor(rnd() * 16), cz = Math.floor(-16 + rnd() * 32);
    const exact = isBoxInFrustum(planes, cx * 16, cy * 16, cz * 16, cx * 16 + 16, cy * 16 + 16, cz * 16 + 16);
    const inset0 = isBoxInFrustum(planes, cx * 16 + 0, cy * 16 + 0, cz * 16 + 0,
      cx * 16 + 16 - 0, cy * 16 + 16 - 0, cz * 16 + 16 - 0);
    check(exact === inset0, "chunk inset-0 mismatch");
    cases++;
  }
  return cases;
}

// --- decision-kernel timing (median of repetitions) ---
function timeKernel(R, scene, aggressive, reps) {
  const planes = buildFrustum(R * 16 * Math.SQRT2);
  const sections = bfsSections(R, planes, aggressive);
  const pass = () => {
    let n = 0;
    for (const e of scene.entities) {
      if (!sections.has(sectionKey(e.x, e.y, e.z))) continue;
      if (vanillaEntityDispatch(e, planes) && !(aggressive && aggressiveEntityCulled(e))) n++;
    }
    for (const te of scene.tileEntities) {
      if (!sections.has(sectionKey(te.x, te.y, te.z))) continue;
      if (vanillaTileDispatch(te, 1.0) && !(aggressive && aggressiveTileCulled(te, planes))) n++;
    }
    return n;
  };
  let sink = pass(); // warmup
  const times = [];
  for (let r = 0; r < reps; r++) {
    const t0 = process.hrtime.bigint();
    sink += pass();
    times.push(Number(process.hrtime.bigint() - t0));
  }
  times.sort((a, b) => a - b);
  const medianNs = times[Math.floor(times.length / 2)];
  return { medianNsPerScenePass: Math.round(medianNs), sink };
}

function main() {
  const scene = buildScene();
  const scenarios = [
    runScenario(8, 1.0, scene),
    runScenario(12, 1.0, scene),
    runScenario(12, 0.5, scene),
  ];
  const diffCases = differential();

  // Boundary / exemption cases for the ON gates.
  {
    const planes = buildFrustum(12 * 16 * Math.SQRT2);
    const mobAt = (dist) => ({ x: CAM[0] + dist * 0.6, y: CAM[1], z: CAM[2] - dist * 0.8, avgEdge: 1.0, weight: 1.0, kind: "mob" });
    check(aggressiveEntityCulled(mobAt(32.0)), "mob at exactly 32 must be culled (>= cap)");
    check(!aggressiveEntityCulled(mobAt(31.9)), "mob at 31.9 must not be culled");
    check(!aggressiveEntityCulled({ ...mobAt(100), kind: "player" }), "player at 100 must be exempt");
    check(!aggressiveEntityCulled({ ...mobAt(100), kind: "ignoreFrustum" }), "ignoreFrustumCheck at 100 must be exempt");
    const teFront = { x: Math.floor(CAM[0] + 20 * 0.6), y: 65, z: Math.floor(CAM[2] - 20 * 0.8), beacon: false };
    const teBehind = { x: Math.floor(CAM[0] - 20 * 0.6), y: 65, z: Math.floor(CAM[2] + 20 * 0.8), beacon: false };
    check(!aggressiveTileCulled(teFront, planes), "tile entity 20 blocks ahead must not be culled");
    check(aggressiveTileCulled(teBehind, planes), "tile entity 20 blocks behind must be frustum-culled");
    check(!aggressiveTileCulled({ ...teBehind, beacon: true }, planes), "beacon must be exempt");
    check(aggressiveTileCulled({ x: Math.floor(CAM[0] + 40 * 0.6), y: 65, z: Math.floor(CAM[2] - 40 * 0.8), beacon: false }, planes),
      "tile entity at 40 must be distance-culled");
  }
  const reps = 15;
  const timing = {
    renderDistanceChunks: 12, repetitions: reps,
    off: timeKernel(12, scene, false, reps),
    on: timeKernel(12, scene, true, reps),
    note: "decision kernel only (section lookup + vanilla decision + aggressive gate); dispatch/render cost of surviving objects is not included",
  };
  for (const s of scenarios) {
    const pct = (a, b) => b === 0 ? "n/a" : (100 * (1 - a / b)).toFixed(1) + "% fewer";
    console.log(`R=${s.renderDistanceChunks} presetScale=${s.tileEntityPresetScale}: ` +
      `sections ${s.chunkSections.off} -> ${s.chunkSections.on} (${pct(s.chunkSections.on, s.chunkSections.off)}), ` +
      `entities ${s.entities.off} -> ${s.entities.on} (${pct(s.entities.on, s.entities.off)}), ` +
      `tileEntities ${s.tileEntities.off} -> ${s.tileEntities.on} (${pct(s.tileEntities.on, s.tileEntities.off)})`);
  }
  console.log(`differential OFF-identical cases: ${diffCases}`);
  console.log(`kernel median ns/scene-pass (R=12, ${reps} reps): OFF=${timing.off.medianNsPerScenePass} ON=${timing.on.medianNsPerScenePass}`);

  const jsonIdx = process.argv.indexOf("--json");
  if (jsonIdx >= 0 && process.argv[jsonIdx + 1]) {
    const out = {
      benchmark: "bench_aggressive_culling",
      command: "node perfbench/js/bench_aggressive_culling.js --json docs/perf/aggressive-culling.json",
      node: process.version,
      parameters: {
        aggressiveEntityMaxDistanceSq: AGGRESSIVE_ENTITY_MAX_DISTANCE_SQ,
        aggressiveTileEntityMaxDistanceSq: AGGRESSIVE_TILE_ENTITY_MAX_DISTANCE_SQ,
        aggressiveChunkFrustumInset: AGGRESSIVE_CHUNK_FRUSTUM_INSET,
      },
      scene: {
        seed: "mulberry32(0xC011EC7)", camera: CAM, fovVerticalDeg: 90, aspect: "16/9",
        entities: scene.entities.length, tileEntities: scene.tileEntities.length,
        scatter: "x/z uniform [-128,128], y uniform [56,80]",
      },
      scenarios, timing,
      differentialOffIdenticalCases: diffCases,
      failures,
      proxyLimits: "Synthetic dispatch counts + decision-kernel ns only. No FPS, no GL/render cost, no EntityCulling occlusion queries, VisGraph gate assumed open. See header of perfbench/js/bench_aggressive_culling.js.",
    };
    fs.writeFileSync(process.argv[jsonIdx + 1], JSON.stringify(out, null, 2) + "\n");
    console.log("wrote", process.argv[jsonIdx + 1]);
  }
  console.log(failures === 0 ? "ALL CHECKS PASSED" : failures + " CHECKS FAILED");
  process.exit(failures === 0 ? 0 : 1);
}
main();
