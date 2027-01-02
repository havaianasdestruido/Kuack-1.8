package net.lax1dude.eaglercraft.v1_8.internal.webgpu;

/**
 * Wave 3 pilot (F3): contract for a WebGPU terrain backend.
 *
 * Nothing in the game calls this yet. Wiring requires touching existing
 * files (context creation + PlatformOpenGL dispatch), so it is proposed as
 * a patch in perfbench/webgpu/ARCHITECTURE.md instead of being applied here.
 *
 * Design constraints learned from the pilot (perfbench/webgpu/):
 *  - The BLOCK vertex format (28 bytes: float32x3, unorm8x4, float32x2,
 *    uint16x2) maps 1:1 onto WebGPU vertex formats, so chunk-section
 *    buffers upload unmodified.
 *  - A canvas locks to one context mode: the renderer must be chosen
 *    BEFORE getContext("webgl2") is ever called, and a failed WebGPU
 *    attempt needs a fresh canvas element before WebGL fallback.
 *  - requestAdapter/requestDevice are async; device acquisition must
 *    complete (or fail over) before the first frame.
 */
public interface WebGPUBackend {

	/** True once adapter+device+pipeline are ready to render. */
	boolean isReady();

	/** Non-null when WebGPU was requested but unavailable; game falls back. */
	String fallbackReason();

	/**
	 * Upload/replace one chunk section's BLOCK-format vertex buffer and its
	 * quad-expansion index buffer. Buffers are section-local; the section
	 * origin is applied through the per-draw uniform (dynamic offset).
	 */
	void uploadSection(int sectionId, int originX, int originY, int originZ,
			byte[] blockVertices, int[] quadIndices);

	void deleteSection(int sectionId);

	/** Encode one terrain pass: one drawIndexed per visible section. */
	void renderTerrain(float[] projView, float[] view, int[] visibleSectionIds);
}
