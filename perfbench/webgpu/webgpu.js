// WebGPU backend pilot. The SAME 28-byte BLOCK vertex buffer is consumed
// unmodified: WebGPU vertex formats float32x3 / unorm8x4 / float32x2 /
// uint16x2 map 1:1 onto VertexFormat.BLOCK. Per-section state is one
// dynamic-offset uniform bind group; pipelines/bind groups are created once.
(function (global) {
  "use strict";
  var UNIFORM_STRIDE = 256; // >=176, multiple of minUniformBufferOffsetAlignment(256 typical)
  async function createWebGPURenderer(canvas, scene, atlas, lightmap, nav) {
    nav = nav || global.navigator;
    var adapter = await nav.gpu.requestAdapter({ powerPreference: "high-performance" });
    if (!adapter) throw new Error("requestAdapter retornou null (sem adaptador WebGPU)");
    var device = await adapter.requestDevice();
    if (!device) throw new Error("requestDevice retornou null");
    var ctx = canvas.getContext("webgpu");
    if (!ctx) throw new Error("canvas.getContext('webgpu') retornou null");
    var format = nav.gpu.getPreferredCanvasFormat();
    ctx.configure({ device: device, format: format, alphaMode: "opaque" });

    var module = device.createShaderModule({ code: global.KuackShaders.WGSL });
    if (module.getCompilationInfo) {
      var info = await module.getCompilationInfo();
      var errors = info.messages.filter(function (m) { return m.type === "error"; });
      if (errors.length) throw new Error("WGSL: " + errors.map(function (m) {
        return m.lineNum + ":" + m.linePos + " " + m.message; }).join("; "));
    }
    var bindLayout = device.createBindGroupLayout({ entries: [
      { binding: 0, visibility: GPUShaderStage.VERTEX | GPUShaderStage.FRAGMENT,
        buffer: { type: "uniform", hasDynamicOffset: true, minBindingSize: 176 } },
      { binding: 1, visibility: GPUShaderStage.FRAGMENT, texture: {} },
      { binding: 2, visibility: GPUShaderStage.FRAGMENT, sampler: {} },
      { binding: 3, visibility: GPUShaderStage.FRAGMENT, texture: {} },
      { binding: 4, visibility: GPUShaderStage.FRAGMENT, sampler: {} }
    ]});
    var pipeline = device.createRenderPipeline({
      layout: device.createPipelineLayout({ bindGroupLayouts: [bindLayout] }),
      vertex: { module: module, entryPoint: "vsMain", buffers: [{
        arrayStride: global.KuackScene.STRIDE, // 28, the game's BLOCK stride
        attributes: [
          { shaderLocation: 0, offset: 0,  format: "float32x3" },
          { shaderLocation: 1, offset: 12, format: "unorm8x4" },
          { shaderLocation: 2, offset: 16, format: "float32x2" },
          { shaderLocation: 3, offset: 24, format: "uint16x2" }
        ]}]},
      fragment: { module: module, entryPoint: "fsMain",
                  targets: [{ format: format }] },
      primitive: { topology: "triangle-list", cullMode: "back", frontFace: "ccw" },
      depthStencil: { format: "depth24plus", depthWriteEnabled: true,
                      depthCompare: "less-equal" }
    });
    function makeTexture(img) {
      var tex = device.createTexture({
        size: [img.width, img.height], format: "rgba8unorm",
        usage: GPUTextureUsage.TEXTURE_BINDING | GPUTextureUsage.COPY_DST });
      device.queue.writeTexture({ texture: tex }, img.data,
        { bytesPerRow: img.width * 4, rowsPerImage: img.height },
        [img.width, img.height]);
      return tex;
    }
    var sampler = device.createSampler({ magFilter: "nearest", minFilter: "nearest",
      addressModeU: "clamp-to-edge", addressModeV: "clamp-to-edge" });
    var uniformBuffer = device.createBuffer({
      size: Math.max(1, scene.sections.length) * UNIFORM_STRIDE,
      usage: GPUBufferUsage.UNIFORM | GPUBufferUsage.COPY_DST });
    var bindGroup = device.createBindGroup({ layout: bindLayout, entries: [
      { binding: 0, resource: { buffer: uniformBuffer, offset: 0, size: 176 } },
      { binding: 1, resource: makeTexture(atlas).createView() },
      { binding: 2, resource: sampler },
      { binding: 3, resource: makeTexture(lightmap).createView() },
      { binding: 4, resource: sampler }
    ]});
    function makeBuffer(data, usage) {
      var buf = device.createBuffer({ size: data.byteLength,
        usage: usage | GPUBufferUsage.COPY_DST });
      device.queue.writeBuffer(buf, 0, data);
      return buf;
    }
    var sections = scene.sections.map(function (s) {
      return { vb: makeBuffer(s.vertices, GPUBufferUsage.VERTEX),
               ib: makeBuffer(s.indices, GPUBufferUsage.INDEX),
               indexCount: s.indices.length, sx: s.sx, sy: s.sy, sz: s.sz };
    });
    var depthTex = null, depthW = 0, depthH = 0;
    var uniformData = new Float32Array(sections.length * (UNIFORM_STRIDE / 4));
    var tmpMvp = new Float32Array(16), tmpMv = new Float32Array(16);
    var dynOffset = [0]; // reused: setBindGroup reads it synchronously
    var lost = false;
    if (device.lost) device.lost.then(function (info) {
      lost = true;
      if (global.console) console.error("WebGPU device lost:", info && info.message);
    });
    return {
      backend: "webgpu",
      adapterInfo: (adapter.info && (adapter.info.description || adapter.info.device)) || "unknown",
      isLost: function () { return lost; },
      frame: function (projView, view) {
        if (depthTex === null || depthW !== canvas.width || depthH !== canvas.height) {
          if (depthTex) depthTex.destroy();
          depthW = canvas.width; depthH = canvas.height;
          depthTex = device.createTexture({ size: [depthW, depthH],
            format: "depth24plus", usage: GPUTextureUsage.RENDER_ATTACHMENT });
        }
        for (var i = 0; i < sections.length; i++) {
          var s = sections[i];
          global.KuackMath.translated(projView, s.sx * 16, s.sy * 16, s.sz * 16, tmpMvp);
          global.KuackMath.translated(view, s.sx * 16, s.sy * 16, s.sz * 16, tmpMv);
          global.KuackMath.writeUniforms(uniformData, i * (UNIFORM_STRIDE / 4), tmpMvp, tmpMv);
        }
        device.queue.writeBuffer(uniformBuffer, 0, uniformData);
        var encoder = device.createCommandEncoder();
        var pass = encoder.beginRenderPass({
          colorAttachments: [{ view: ctx.getCurrentTexture().createView(),
            clearValue: { r: 0.62, g: 0.74, b: 0.92, a: 1 },
            loadOp: "clear", storeOp: "store" }],
          depthStencilAttachment: { view: depthTex.createView(),
            depthClearValue: 1, depthLoadOp: "clear", depthStoreOp: "store" }
        });
        pass.setPipeline(pipeline);
        pass.setViewport(0, 0, canvas.width, canvas.height, 0, 1);
        var draws = 0;
        for (var j = 0; j < sections.length; j++) {
          dynOffset[0] = j * UNIFORM_STRIDE;
          pass.setBindGroup(0, bindGroup, dynOffset);
          pass.setVertexBuffer(0, sections[j].vb);
          pass.setIndexBuffer(sections[j].ib, "uint32");
          pass.drawIndexed(sections[j].indexCount);
          draws++;
        }
        pass.end();
        device.queue.submit([encoder.finish()]);
        return draws;
      }
    };
  }
  var api = { createWebGPURenderer: createWebGPURenderer, UNIFORM_STRIDE: UNIFORM_STRIDE };
  global.KuackWebGPU = api;
  if (typeof module !== "undefined" && module.exports) module.exports = api;
})(typeof window !== "undefined" ? window : globalThis);
