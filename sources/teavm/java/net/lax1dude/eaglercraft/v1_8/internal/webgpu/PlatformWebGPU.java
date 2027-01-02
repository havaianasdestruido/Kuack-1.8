package net.lax1dude.eaglercraft.v1_8.internal.webgpu;

import org.teavm.jso.JSBody;

/**
 * Wave 3 pilot (F3): ?renderer=webgpu|webgl toggle, following the repo's
 * TeaVM/JSO pattern (see PlatformRuntime's @JSBody query parsing).
 *
 * Only the synchronous part lives here: which renderer was requested and
 * whether navigator.gpu exists at all. Adapter/device acquisition is
 * async in WebGPU and belongs to the loader that creates the context;
 * any failure there must fall back to the existing WebGL2 path with the
 * reason surfaced, exactly like perfbench/webgpu/select.js does.
 *
 * Default is WebGL: WebGPU is opt-in until it proves itself in a browser.
 */
public final class PlatformWebGPU {

	public static final int RENDERER_WEBGL = 0;
	public static final int RENDERER_WEBGPU = 1;

	private PlatformWebGPU() {
	}

	/** Requested renderer from ?renderer=webgpu|webgl (default WebGL). */
	public static int requestedRenderer() {
		return parseRendererQuery() ? RENDERER_WEBGPU : RENDERER_WEBGL;
	}

	/** True if the browser exposes navigator.gpu (adapter may still fail). */
	public static boolean isWebGPUPresent() {
		return hasNavigatorGPU();
	}

	/**
	 * Decide the backend to boot: WebGPU only when explicitly requested
	 * AND present. Adapter/device failure after this point still falls
	 * back to WebGL in the loader (see ARCHITECTURE.md patch proposal).
	 */
	public static int selectRenderer() {
		if (requestedRenderer() == RENDERER_WEBGPU && isWebGPUPresent()) {
			return RENDERER_WEBGPU;
		}
		return RENDERER_WEBGL;
	}

	@JSBody(params = {}, script = "try { return /(?:^|[?&])renderer=webgpu(?:&|$)/i.test(window.location.search || ''); } catch (e) { return false; }")
	private static native boolean parseRendererQuery();

	@JSBody(params = {}, script = "try { return !!(window.navigator && window.navigator.gpu && typeof window.navigator.gpu.requestAdapter === 'function'); } catch (e) { return false; }")
	private static native boolean hasNavigatorGPU();
}
