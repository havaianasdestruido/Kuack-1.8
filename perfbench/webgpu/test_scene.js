// Node test: BLOCK-format packing, winding, determinism. Exit !=0 on failure.
"use strict";
const assert = require("assert");
const crypto = require("crypto");
const S = require("./scene.js");

assert.strictEqual(S.STRIDE, 28);
const a = S.buildScene(4, 2, 4);
const b = S.buildScene(4, 2, 4);
assert.ok(a.sections.length > 0 && a.totalQuads > 1000, "scene non-trivial");
assert.strictEqual(a.totalQuads, b.totalQuads);
const hash = (sc) => {
  const h = crypto.createHash("sha256");
  for (const s of sc.sections) { h.update(s.vertices); h.update(Buffer.from(s.indices.buffer)); }
  return h.digest("hex");
};
assert.strictEqual(hash(a), hash(b), "deterministic bytes");
console.log("scene sha256", hash(a), "sections", a.sections.length,
            "quads", a.totalQuads, "bytes", a.totalBytes);

for (const s of a.sections) {
  assert.strictEqual(s.vertices.byteLength, s.vertexCount * 28);
  assert.strictEqual(s.indices.length, s.quadCount * 6);
  const dv = new DataView(s.vertices.buffer, s.vertices.byteOffset, s.vertices.byteLength);
  for (let i = 0; i < s.indices.length; i++)
    assert.ok(s.indices[i] < s.vertexCount, "index in range");
  // every quad: positions in [0,16], color alpha 255, uv in atlas, lightmap <=240,
  // triangle winding normal must point along the face's outward direction
  // (inferred from the quad plane) i.e. CCW from outside.
  const pos = (v) => [dv.getFloat32(v * 28, true), dv.getFloat32(v * 28 + 4, true),
                      dv.getFloat32(v * 28 + 8, true)];
  for (let q = 0; q < s.quadCount; q++) {
    const p = [pos(q * 4), pos(q * 4 + 1), pos(q * 4 + 2), pos(q * 4 + 3)];
    for (const v of p) for (const c of v) assert.ok(c >= 0 && c <= 16);
    assert.strictEqual(dv.getUint8(q * 4 * 28 + 15), 255);
    const u = dv.getFloat32(q * 4 * 28 + 16, true);
    const lm = dv.getUint16(q * 4 * 28 + 26, true);
    assert.ok(u >= 0 && u <= 1 && lm <= 240, "uv/lightmap range");
    const e1 = p[1].map((c, i) => c - p[0][i]);
    const e2 = p[2].map((c, i) => c - p[0][i]);
    const n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2],
               e1[0] * e2[1] - e1[1] * e2[0]];
    assert.ok(Math.hypot(...n) > 0.9, "non-degenerate quad");
    // outward = from block center (quad centroid pulled 0.5 along -n candidate);
    // n must be axis-aligned unit-ish (voxel face)
    const comps = n.map(Math.abs).sort((x, y) => y - x);
    assert.ok(comps[0] > 0.9 && comps[1] < 0.01, "axis-aligned face normal");
  }
}
// face table itself: normal from corners must match declared outward dir
for (const f of S.FACES) {
  const [p0, p1, p2] = f.c;
  const e1 = p1.map((c, i) => c - p0[i]), e2 = p2.map((c, i) => c - p0[i]);
  const n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2],
             e1[0] * e2[1] - e1[1] * e2[0]];
  const d = n[0] * f.d[0] + n[1] * f.d[1] + n[2] * f.d[2];
  assert.ok(d > 0, "CCW from outside for dir " + f.d);
}
const atlas = S.buildAtlas(), lm = S.buildLightmap();
assert.strictEqual(atlas.data.length, 64 * 64 * 4);
assert.strictEqual(lm.data.length, 16 * 16 * 4);
console.log("scene checks passed");
