// Deterministic synthetic voxel terrain in the game's BLOCK vertex format.
// Format (sources/main/java/net/lax1dude/eaglercraft/v1_8/opengl/VertexFormat.java,
// VertexFormat.BLOCK = (texture, color, normal=false, lightmap), stride 28):
//   offset  0: position  float32x3
//   offset 12: color     unorm8x4 (normalized)
//   offset 16: texcoord  float32x2
//   offset 24: lightmap  uint16x2  (values 0..240, shader divides by 256)
// Quads are emitted as 4 vertices; indices expand quads to triangles, exactly
// like EaglercraftGPU's quad-emulation index buffers (attachQuad16/32...).
(function (global) {
  "use strict";
  var STRIDE = 28;

  // xorshift32, fixed seed: scene is byte-identical on every run/machine.
  function rng(seed) {
    var s = seed >>> 0 || 1;
    return function () {
      s ^= s << 13; s >>>= 0; s ^= s >> 17; s ^= s << 5; s >>>= 0;
      return s / 4294967296;
    };
  }
  function hash2(x, z) {
    var h = (x * 374761393 + z * 668265263) >>> 0;
    h = ((h ^ (h >> 13)) * 1274126177) >>> 0;
    return ((h ^ (h >> 16)) >>> 0) / 4294967296;
  }
  function heightAt(x, z) {
    var h = 10
      + 5.0 * Math.sin(x * 0.11) * Math.cos(z * 0.09)
      + 3.0 * Math.sin(x * 0.031 + 1.7) * Math.sin(z * 0.043)
      + 1.5 * hash2(x >> 2, z >> 2);
    return Math.max(2, Math.min(28, Math.floor(h)));
  }
  // block ids: 0 air, 1 grass, 2 dirt, 3 stone, 4 sand, 5 log, 6 leaves
  function blockAt(x, y, z) {
    var h = heightAt(x, z);
    if (y > h) {
      // sparse deterministic trees
      if (hash2(x, z) > 0.992 && y <= h + 4) return y === h + 4 ? 6 : 5;
      if (y === h + 3 && (hash2(x + 1, z) > 0.992 || hash2(x - 1, z) > 0.992 ||
          hash2(x, z + 1) > 0.992 || hash2(x, z - 1) > 0.992)) return 6;
      return 0;
    }
    if (h <= 6) return y === h ? 4 : (y > h - 3 ? 4 : 3);
    if (y === h) return 1;
    if (y > h - 4) return 2;
    return 3;
  }
  // atlas tile per (block, faceDir): 4x4 tiles of 16px in a 64px atlas.
  // dirs: 0:+x 1:-x 2:+y 3:-y 4:+z 5:-z
  var TILES = {
    1: [0, 0, 1, 2, 0, 0], // grass side, top, dirt bottom
    2: [2, 2, 2, 2, 2, 2],
    3: [3, 3, 3, 3, 3, 3],
    4: [4, 4, 4, 4, 4, 4],
    5: [5, 5, 6, 6, 5, 5],
    6: [7, 7, 7, 7, 7, 7]
  };
  var FACE_SHADE = [0.62, 0.62, 1.0, 0.5, 0.8, 0.8]; // baked like MC face shading
  // quad corners per dir, CCW seen from outside (checked by test_scene.js)
  var FACES = [
    { d: [1, 0, 0],  c: [[1, 0, 1], [1, 0, 0], [1, 1, 0], [1, 1, 1]] },
    { d: [-1, 0, 0], c: [[0, 0, 0], [0, 0, 1], [0, 1, 1], [0, 1, 0]] },
    { d: [0, 1, 0],  c: [[0, 1, 1], [1, 1, 1], [1, 1, 0], [0, 1, 0]] },
    { d: [0, -1, 0], c: [[0, 0, 0], [1, 0, 0], [1, 0, 1], [0, 0, 1]] },
    { d: [0, 0, 1],  c: [[0, 0, 1], [1, 0, 1], [1, 1, 1], [0, 1, 1]] },
    { d: [0, 0, -1], c: [[1, 0, 0], [0, 0, 0], [0, 1, 0], [1, 1, 0]] }
  ];
  var UV = [[0, 1], [1, 1], [1, 0], [0, 0]];

  function buildSection(sx, sy, sz) {
    var verts = []; // plain numbers, packed below
    var quads = 0;
    for (var y = 0; y < 16; y++) for (var z = 0; z < 16; z++) for (var x = 0; x < 16; x++) {
      var wx = sx * 16 + x, wy = sy * 16 + y, wz = sz * 16 + z;
      var b = blockAt(wx, wy, wz);
      if (!b) continue;
      for (var f = 0; f < 6; f++) {
        var face = FACES[f];
        var nb = blockAt(wx + face.d[0], wy + face.d[1], wz + face.d[2]);
        if (nb !== 0 && !(nb === 6 && b !== 6)) continue; // exposed faces only
        var tile = TILES[b][f];
        var tu = (tile % 4) / 4, tv = Math.floor(tile / 4) / 4;
        var shade = Math.round(255 * FACE_SHADE[f]);
        // simplified lightmap: sky falls with depth under surface, block=0.
        // Stored swapped like WorldRenderer.lightmap(a,b) -> putShort(b),putShort(a).
        var sky = Math.max(0, 15 - Math.max(0, heightAt(wx, wz) - wy)) * 16;
        for (var i = 0; i < 4; i++) {
          var c = face.c[i];
          verts.push(
            x + c[0], y + c[1], z + c[2],          // pos (section-local, like RenderChunk)
            shade, shade, shade, 255,               // color unorm8x4
            tu + UV[i][0] / 4, tv + UV[i][1] / 4,   // uv
            0, sky                                  // lightmap uint16x2 (block, sky)
          );
        }
        quads++;
      }
    }
    var vertexCount = quads * 4;
    var buf = new ArrayBuffer(vertexCount * STRIDE);
    var dv = new DataView(buf);
    for (var v = 0; v < vertexCount; v++) {
      var o = v * STRIDE, p = v * 11; // 3 pos + 4 color + 2 uv + 2 lightmap
      dv.setFloat32(o, verts[p], true);
      dv.setFloat32(o + 4, verts[p + 1], true);
      dv.setFloat32(o + 8, verts[p + 2], true);
      dv.setUint8(o + 12, verts[p + 3]); dv.setUint8(o + 13, verts[p + 4]);
      dv.setUint8(o + 14, verts[p + 5]); dv.setUint8(o + 15, verts[p + 6]);
      dv.setFloat32(o + 16, verts[p + 7], true);
      dv.setFloat32(o + 20, verts[p + 8], true);
      dv.setUint16(o + 24, verts[p + 9], true);
      dv.setUint16(o + 26, verts[p + 10], true);
    }
    var idx = new Uint32Array(quads * 6);
    for (var q = 0; q < quads; q++) {
      var b0 = q * 4, i0 = q * 6;
      idx[i0] = b0; idx[i0 + 1] = b0 + 1; idx[i0 + 2] = b0 + 2;
      idx[i0 + 3] = b0; idx[i0 + 4] = b0 + 2; idx[i0 + 5] = b0 + 3;
    }
    return { sx: sx, sy: sy, sz: sz, vertices: new Uint8Array(buf),
             indices: idx, vertexCount: vertexCount, quadCount: quads };
  }

  function buildScene(sectionsX, sectionsY, sectionsZ) {
    var sections = [], totalQuads = 0, totalVerts = 0, totalBytes = 0;
    for (var sy = 0; sy < sectionsY; sy++)
      for (var sz = 0; sz < sectionsZ; sz++)
        for (var sx = 0; sx < sectionsX; sx++) {
          var s = buildSection(sx, sy, sz);
          if (s.quadCount > 0) sections.push(s);
          totalQuads += s.quadCount; totalVerts += s.vertexCount;
          totalBytes += s.vertices.byteLength + s.indices.byteLength;
        }
    return { sections: sections, totalQuads: totalQuads,
             totalVertices: totalVerts, totalBytes: totalBytes,
             sizeX: sectionsX * 16, sizeY: sectionsY * 16, sizeZ: sectionsZ * 16 };
  }

  // Procedural 64x64 atlas (4x4 tiles x 16px), no repo/Mojang assets.
  function buildAtlas() {
    var S = 64, data = new Uint8Array(S * S * 4), rand = rng(0xC0FFEE);
    var base = [ // grass-side, grass-top, dirt, stone, sand, log-side, log-top, leaves
      [121, 85, 58], [95, 159, 53], [134, 96, 67], [125, 125, 125],
      [219, 207, 163], [104, 82, 50], [177, 144, 90], [56, 118, 38]];
    var noise = [];
    for (var i = 0; i < S * S; i++) noise.push(rand());
    for (var tile = 0; tile < 16; tile++) {
      var col = base[tile % base.length];
      var ox = (tile % 4) * 16, oy = Math.floor(tile / 4) * 16;
      for (var y = 0; y < 16; y++) for (var x = 0; x < 16; x++) {
        var n = 0.78 + 0.44 * noise[(oy + y) * S + ox + x];
        var r = col[0], g = col[1], b = col[2];
        if (tile === 0 && y < 4) { r = 95; g = 159; b = 53; } // grass lip
        var o = ((oy + y) * S + ox + x) * 4;
        data[o] = Math.min(255, r * n); data[o + 1] = Math.min(255, g * n);
        data[o + 2] = Math.min(255, b * n); data[o + 3] = 255;
      }
    }
    return { width: S, height: S, data: data };
  }
  // Procedural 16x16 lightmap: x=block light, y=sky light (MC layout).
  function buildLightmap() {
    var S = 16, data = new Uint8Array(S * S * 4);
    for (var sky = 0; sky < 16; sky++) for (var blk = 0; blk < 16; blk++) {
      var s = Math.pow(sky / 15, 1.4), k = Math.pow(blk / 15, 1.6);
      var o = (sky * S + blk) * 4;
      data[o] = Math.min(255, 255 * (0.25 * s + k));
      data[o + 1] = Math.min(255, 255 * (0.28 * s + 0.82 * k));
      data[o + 2] = Math.min(255, 255 * (0.38 * s + 0.55 * k));
      data[o + 3] = 255;
      if (sky === 15) { data[o] = Math.max(data[o], 235); data[o + 1] = Math.max(data[o + 1], 235); data[o + 2] = Math.max(data[o + 2], 235); }
    }
    return { width: S, height: S, data: data };
  }

  var api = { STRIDE: STRIDE, FACES: FACES, buildScene: buildScene,
              buildSection: buildSection, buildAtlas: buildAtlas,
              buildLightmap: buildLightmap, heightAt: heightAt, blockAt: blockAt };
  global.KuackScene = api;
  if (typeof module !== "undefined" && module.exports) module.exports = api;
})(typeof window !== "undefined" ? window : globalThis);
