'use strict';
/*
 * JS twin + WASM wrapper for the wave-3 kernels (see kernels.c for origins
 * and the batch layouts). The JS functions are the fallback when WebAssembly
 * is unavailable or instantiation fails, and the benchmark baseline. They run
 * the identical operations in the identical order as the C code; Math.fround
 * is applied wherever Java/C use float32, so JS vs WASM must agree bit-exactly
 * (the harness asserts this; a tolerance would hide real divergence).
 *
 * Works in Node (module.exports) and in the browser (window.KuackWasmKernels),
 * so the same file can be shipped next to the game or embedded by the loader.
 */
(function (global) {
  var fr = Math.fround;

  /* ---- kernel 1: AO face (BlockModelRenderer.AmbientOcclusionFace tail) - */
  function getAoBrightness(p1, p2, p3, p4) {
    if (p1 === 0) p1 = p4;
    if (p2 === 0) p2 = p4;
    if (p3 === 0) p3 = p4;
    return (p1 + p2 + p3 + p4) >> 2 & 16711935;
  }
  function getVertexBrightness(p1, p2, p3, p4, w1, w2, w3, w4) {
    var i = (fr(fr(fr(fr((p1 >> 16 & 255) * w1) + fr((p2 >> 16 & 255) * w2)) +
      fr((p3 >> 16 & 255) * w3)) + fr((p4 >> 16 & 255) * w4)) | 0) & 255;
    var j = (fr(fr(fr(fr((p1 & 255) * w1) + fr((p2 & 255) * w2)) +
      fr((p3 & 255) * w3)) + fr((p4 & 255) * w4)) | 0) & 255;
    return i << 16 | j;
  }
  function aoBatchJS(inF, inI, outF, outI, n) {
    for (var idx = 0; idx < n; ++idx) {
      var a = idx * 25, b = idx * 10;
      var f = inF[a], f1 = inF[a + 1], f2 = inF[a + 2], f3 = inF[a + 3];
      var f4 = inF[a + 4], f5 = inF[a + 5], f6 = inF[a + 6], f7 = inF[a + 7], f8 = inF[a + 8];
      var i = inI[b], j = inI[b + 1], k = inI[b + 2], l = inI[b + 3];
      var i1 = inI[b + 4], j1 = inI[b + 5], k1 = inI[b + 6], l1 = inI[b + 7], i3 = inI[b + 8];
      var c0 = fr(fr(fr(fr(f3 + f) + f5) + f8) * 0.25);
      var c1 = fr(fr(fr(fr(f2 + f) + f4) + f8) * 0.25);
      var c2 = fr(fr(fr(fr(f2 + f1) + f6) + f8) * 0.25);
      var c3 = fr(fr(fr(fr(f3 + f1) + f7) + f8) * 0.25);
      var i2 = getAoBrightness(l, i, j1, i3);
      var j2 = getAoBrightness(k, i, i1, i3);
      var k2 = getAoBrightness(k, j, k1, i3);
      var l2 = getAoBrightness(l, j, l1, i3);
      var oF = idx * 4, oI = idx * 4;
      if (inI[b + 9] !== 0) {
        var w = a + 9;
        outF[oF] = fr(fr(fr(fr(c0 * inF[w]) + fr(c1 * inF[w + 1])) + fr(c2 * inF[w + 2])) + fr(c3 * inF[w + 3]));
        outF[oF + 1] = fr(fr(fr(fr(c0 * inF[w + 4]) + fr(c1 * inF[w + 5])) + fr(c2 * inF[w + 6])) + fr(c3 * inF[w + 7]));
        outF[oF + 2] = fr(fr(fr(fr(c0 * inF[w + 8]) + fr(c1 * inF[w + 9])) + fr(c2 * inF[w + 10])) + fr(c3 * inF[w + 11]));
        outF[oF + 3] = fr(fr(fr(fr(c0 * inF[w + 12]) + fr(c1 * inF[w + 13])) + fr(c2 * inF[w + 14])) + fr(c3 * inF[w + 15]));
        outI[oI] = getVertexBrightness(i2, j2, k2, l2, inF[w], inF[w + 1], inF[w + 2], inF[w + 3]);
        outI[oI + 1] = getVertexBrightness(i2, j2, k2, l2, inF[w + 4], inF[w + 5], inF[w + 6], inF[w + 7]);
        outI[oI + 2] = getVertexBrightness(i2, j2, k2, l2, inF[w + 8], inF[w + 9], inF[w + 10], inF[w + 11]);
        outI[oI + 3] = getVertexBrightness(i2, j2, k2, l2, inF[w + 12], inF[w + 13], inF[w + 14], inF[w + 15]);
      } else {
        outF[oF] = c0; outF[oF + 1] = c1; outF[oF + 2] = c2; outF[oF + 3] = c3;
        outI[oI] = i2; outI[oI + 1] = j2; outI[oI + 2] = k2; outI[oI + 3] = l2;
      }
    }
  }

  /* ---- kernel 2: AABB sweep (AxisAlignedBB.calculate*Offset, Entity order) */
  function calcXOffset(c, co, e, offsetX) {
    if (e[4] > c[co + 1] && e[1] < c[co + 4] && e[5] > c[co + 2] && e[2] < c[co + 5]) {
      if (offsetX > 0.0 && e[3] <= c[co]) {
        var d1 = c[co] - e[3];
        if (d1 < offsetX) offsetX = d1;
      } else if (offsetX < 0.0 && e[0] >= c[co + 3]) {
        var d0 = c[co + 3] - e[0];
        if (d0 > offsetX) offsetX = d0;
      }
    }
    return offsetX;
  }
  function calcYOffset(c, co, e, offsetY) {
    if (e[3] > c[co] && e[0] < c[co + 3] && e[5] > c[co + 2] && e[2] < c[co + 5]) {
      if (offsetY > 0.0 && e[4] <= c[co + 1]) {
        var d1 = c[co + 1] - e[4];
        if (d1 < offsetY) offsetY = d1;
      } else if (offsetY < 0.0 && e[1] >= c[co + 4]) {
        var d0 = c[co + 4] - e[1];
        if (d0 > offsetY) offsetY = d0;
      }
    }
    return offsetY;
  }
  function calcZOffset(c, co, e, offsetZ) {
    if (e[3] > c[co] && e[0] < c[co + 3] && e[4] > c[co + 1] && e[1] < c[co + 4]) {
      if (offsetZ > 0.0 && e[5] <= c[co + 2]) {
        var d1 = c[co + 2] - e[5];
        if (d1 < offsetZ) offsetZ = d1;
      } else if (offsetZ < 0.0 && e[2] >= c[co + 5]) {
        var d0 = c[co + 5] - e[2];
        if (d0 > offsetZ) offsetZ = d0;
      }
    }
    return offsetZ;
  }
  function aabbBatchJS(input, out, n, m) {
    var stride = 9 + 6 * m;
    var e = new Float64Array(6);
    for (var idx = 0; idx < n; ++idx) {
      var s = idx * stride;
      e[0] = input[s]; e[1] = input[s + 1]; e[2] = input[s + 2];
      e[3] = input[s + 3]; e[4] = input[s + 4]; e[5] = input[s + 5];
      var x = input[s + 6], y = input[s + 7], z = input[s + 8];
      var t;
      for (t = 0; t < m; ++t) y = calcYOffset(input, s + 9 + t * 6, e, y);
      e[1] += y; e[4] += y;
      for (t = 0; t < m; ++t) x = calcXOffset(input, s + 9 + t * 6, e, x);
      e[0] += x; e[3] += x;
      for (t = 0; t < m; ++t) z = calcZOffset(input, s + 9 + t * 6, e, z);
      out[idx * 3] = x; out[idx * 3 + 1] = y; out[idx * 3 + 2] = z;
    }
  }

  /* ---- kernel 3: gamma blend (MipmapGammaBlend.blend) ------------------- */
  function encodeGamma(x, thresh, bucket) {
    if (x <= 0.0) return 0;
    if (x >= 1.0) return 255;
    var c = bucket[(Math.sqrt(x) * 512.0) | 0];
    if (c >= 0) return c;
    var lo = -1 - c;
    return x >= thresh[lo + 1] ? lo + 1 : lo;
  }
  /* tables: {gamma:Float32Array(256), threshBlend:Float64Array(257),
   *          bucketBlend:Int16Array(513), threshComp, bucketComp} */
  function gammaBatchJS(input, out, n, gammaCorrect, tables) {
    var g = tables.gamma;
    for (var idx = 0; idx < n; ++idx) {
      var p1 = input[idx * 4], p2 = input[idx * 4 + 1], p3 = input[idx * 4 + 2], p4 = input[idx * 4 + 3];
      if (gammaCorrect) {
        var f = 0.0, f1 = 0.0, f2 = 0.0, f3 = 0.0;
        var a1 = p1 >>> 24;
        if (a1 !== 0) { f = fr(f + g[a1]); f1 = fr(f1 + g[p1 >> 16 & 255]); f2 = fr(f2 + g[p1 >> 8 & 255]); f3 = fr(f3 + g[p1 & 255]); }
        var a2 = p2 >>> 24;
        if (a2 !== 0) { f = fr(f + g[a2]); f1 = fr(f1 + g[p2 >> 16 & 255]); f2 = fr(f2 + g[p2 >> 8 & 255]); f3 = fr(f3 + g[p2 & 255]); }
        var a3 = p3 >>> 24;
        if (a3 !== 0) { f = fr(f + g[a3]); f1 = fr(f1 + g[p3 >> 16 & 255]); f2 = fr(f2 + g[p3 >> 8 & 255]); f3 = fr(f3 + g[p3 & 255]); }
        var a4 = p4 >>> 24;
        if (a4 !== 0) { f = fr(f + g[a4]); f1 = fr(f1 + g[p4 >> 16 & 255]); f2 = fr(f2 + g[p4 >> 8 & 255]); f3 = fr(f3 + g[p4 & 255]); }
        var i2 = encodeGamma(fr(f / 4.0), tables.threshBlend, tables.bucketBlend);
        var j = encodeGamma(fr(f1 / 4.0), tables.threshBlend, tables.bucketBlend);
        var k = encodeGamma(fr(f2 / 4.0), tables.threshBlend, tables.bucketBlend);
        var l = encodeGamma(fr(f3 / 4.0), tables.threshBlend, tables.bucketBlend);
        if (i2 < 96) i2 = 0;
        out[idx] = i2 << 24 | j << 16 | k << 8 | l;
      } else {
        var sumA = fr(fr(fr(g[p1 >>> 24] + g[p2 >>> 24]) + g[p3 >>> 24]) + g[p4 >>> 24]);
        var sumR = fr(fr(fr(g[p1 >> 16 & 255] + g[p2 >> 16 & 255]) + g[p3 >> 16 & 255]) + g[p4 >> 16 & 255]);
        var sumG = fr(fr(fr(g[p1 >> 8 & 255] + g[p2 >> 8 & 255]) + g[p3 >> 8 & 255]) + g[p4 >> 8 & 255]);
        var sumB = fr(fr(fr(g[p1 & 255] + g[p2 & 255]) + g[p3 & 255]) + g[p4 & 255]);
        var i1 = encodeGamma(sumA * 0.25, tables.threshComp, tables.bucketComp);
        var j1 = encodeGamma(sumR * 0.25, tables.threshComp, tables.bucketComp);
        var k1 = encodeGamma(sumG * 0.25, tables.threshComp, tables.bucketComp);
        var l1 = encodeGamma(sumB * 0.25, tables.threshComp, tables.bucketComp);
        out[idx] = i1 << 24 | j1 << 16 | k1 << 8 | l1;
      }
    }
  }

  /* ---- WASM wrapper: explicit marshalling, counted in every measurement - */
  function align8(x) { return (x + 7) & ~7; }

  /* bytes: Uint8Array of kernels.wasm. Returns null (caller falls back to JS)
   * when WebAssembly is missing or instantiation/validation fails. Sync
   * instantiation is fine at this size (a few KiB, far under browser limits
   * for main-thread sync compile); the loader may also pre-compile async. */
  function createWasmKernels(bytes) {
    if (typeof WebAssembly === 'undefined' || !bytes) return null;
    var instance;
    try {
      instance = new WebAssembly.Instance(new WebAssembly.Module(bytes), {});
    } catch (e) {
      return null;
    }
    var ex = instance.exports;
    if (!ex.memory || !ex.ao_batch || !ex.aabb_batch || !ex.gamma_batch) return null;
    var heapBase = (typeof ex.__heap_base === 'object' && ex.__heap_base !== null)
      ? ex.__heap_base.value : 65536;

    function ensure(bytesNeeded) {
      var have = ex.memory.buffer.byteLength;
      if (have < bytesNeeded) {
        ex.memory.grow(Math.ceil((bytesNeeded - have) / 65536));
      }
    }
    /* Lay out buffers after __heap_base; returns byte offsets. Views must be
     * re-created after any grow (the ArrayBuffer detaches), so each call
     * builds fresh views -- that cost is part of the measured marshalling. */
    var reservedEnd = heapBase; /* resident gamma tables live below this */
    function layout(sizes) {
      var offsets = [], pos = align8(reservedEnd);
      for (var i = 0; i < sizes.length; ++i) {
        offsets.push(pos);
        pos = align8(pos + sizes[i]);
      }
      ensure(pos);
      return offsets;
    }

    return {
      exports: ex,
      heapBase: heapBase,
      /* Each *Wasm function copies inputs in, calls once, copies outputs out.
       * The *Resident variants assume inputs already sit in linear memory at
       * the returned offsets (benchmark-only: they isolate kernel time from
       * marshalling; the headline numbers always include the copies). */
      aoWasm: function (inF, inI, outF, outI, n) {
        var o = layout([inF.byteLength, inI.byteLength, outF.byteLength, outI.byteLength]);
        new Float32Array(ex.memory.buffer, o[0], inF.length).set(inF);
        new Int32Array(ex.memory.buffer, o[1], inI.length).set(inI);
        ex.ao_batch(o[0], o[1], o[2], o[3], n);
        outF.set(new Float32Array(ex.memory.buffer, o[2], outF.length));
        outI.set(new Int32Array(ex.memory.buffer, o[3], outI.length));
      },
      aabbWasm: function (input, out, n, m) {
        var o = layout([input.byteLength, out.byteLength]);
        new Float64Array(ex.memory.buffer, o[0], input.length).set(input);
        ex.aabb_batch(o[0], o[1], n, m);
        out.set(new Float64Array(ex.memory.buffer, o[1], out.length));
      },
      gammaWasm: function (input, out, n, gammaCorrect, tables) {
        /* Tables are resident: written once per call here for simplicity of
         * the pilot API; a production caller writes them once at init and
         * keeps the offsets (gammaTablesResident below). The copy cost of
         * ~6 KiB of tables is included in this function's measured time. */
        var o = layout([input.byteLength, out.byteLength, tables.gamma.byteLength,
          tables.threshBlend.byteLength, tables.bucketBlend.byteLength,
          tables.threshComp.byteLength, tables.bucketComp.byteLength]);
        new Int32Array(ex.memory.buffer, o[0], input.length).set(input);
        new Float32Array(ex.memory.buffer, o[2], tables.gamma.length).set(tables.gamma);
        new Float64Array(ex.memory.buffer, o[3], tables.threshBlend.length).set(tables.threshBlend);
        new Int16Array(ex.memory.buffer, o[4], tables.bucketBlend.length).set(tables.bucketBlend);
        new Float64Array(ex.memory.buffer, o[5], tables.threshComp.length).set(tables.threshComp);
        new Int16Array(ex.memory.buffer, o[6], tables.bucketComp.length).set(tables.bucketComp);
        ex.gamma_batch(o[0], o[1], n, gammaCorrect ? 1 : 0, o[2], o[3], o[4], o[5], o[6]);
        out.set(new Int32Array(ex.memory.buffer, o[1], out.length));
      },
      /* Resident-table variant: tables written once, texels copied per call. */
      gammaTablesResident: function (tables) {
        /* Tables go at heapBase, below reservedEnd, so later ao/aabb buffer
         * layouts (which start at reservedEnd) cannot overwrite them. */
        var sizes = [tables.gamma.byteLength, tables.threshBlend.byteLength,
          tables.bucketBlend.byteLength, tables.threshComp.byteLength, tables.bucketComp.byteLength];
        var o = [], pos = align8(heapBase);
        for (var q = 0; q < sizes.length; ++q) { o.push(pos); pos = align8(pos + sizes[q]); }
        ensure(pos);
        new Float32Array(ex.memory.buffer, o[0], tables.gamma.length).set(tables.gamma);
        new Float64Array(ex.memory.buffer, o[1], tables.threshBlend.length).set(tables.threshBlend);
        new Int16Array(ex.memory.buffer, o[2], tables.bucketBlend.length).set(tables.bucketBlend);
        new Float64Array(ex.memory.buffer, o[3], tables.threshComp.length).set(tables.threshComp);
        new Int16Array(ex.memory.buffer, o[4], tables.bucketComp.length).set(tables.bucketComp);
        var tableEnd = align8(o[4] + tables.bucketComp.byteLength);
        reservedEnd = tableEnd;
        return {
          gammaWasm: function (input, out, n, gammaCorrect) {
            var io = tableEnd, oo = align8(io + input.byteLength);
            ensure(oo + out.byteLength);
            new Int32Array(ex.memory.buffer, io, input.length).set(input);
            ex.gamma_batch(io, oo, n, gammaCorrect ? 1 : 0, o[0], o[1], o[2], o[3], o[4]);
            out.set(new Int32Array(ex.memory.buffer, oo, out.length));
          }
        };
      }
    };
  }

  /* Unified batch API used by the game loader: WASM when it instantiates,
   * identical JS otherwise. mode reports which path is live. Gamma tables
   * are made resident on first use per tables object. */
  function createKernelApi(bytes) {
    var wasm = createWasmKernels(bytes);
    if (!wasm) {
      return {
        mode: 'js',
        ao: aoBatchJS,
        aabb: aabbBatchJS,
        gamma: function (input, out, n, gammaCorrect, tables) {
          gammaBatchJS(input, out, n, gammaCorrect, tables);
        }
      };
    }
    var residentTables = null, resident = null;
    return {
      mode: 'wasm',
      ao: function (inF, inI, outF, outI, n) { wasm.aoWasm(inF, inI, outF, outI, n); },
      aabb: function (input, out, n, m) { wasm.aabbWasm(input, out, n, m); },
      gamma: function (input, out, n, gammaCorrect, tables) {
        if (tables !== residentTables) {
          resident = wasm.gammaTablesResident(tables);
          residentTables = tables;
        }
        resident.gammaWasm(input, out, n, gammaCorrect);
      }
    };
  }

  var api = {
    aoBatchJS: aoBatchJS,
    aabbBatchJS: aabbBatchJS,
    gammaBatchJS: gammaBatchJS,
    createWasmKernels: createWasmKernels,
    createKernelApi: createKernelApi
  };
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  } else {
    global.KuackWasmKernels = api;
  }
})(typeof window !== 'undefined' ? window : this);
