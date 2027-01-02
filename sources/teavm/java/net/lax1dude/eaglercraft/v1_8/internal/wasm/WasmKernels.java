package net.lax1dude.eaglercraft.v1_8.internal.wasm;

import org.teavm.jso.JSBody;

/**
 * Wave-3 WASM pilot loader (Frente 2): batch kernels for AO face math, AABB
 * collision sweeps and gamma mipmap blending, extracted from the Java hot
 * paths. Source of truth: perfbench/wasm-kernels/ (kernels.c, kernels.js,
 * harness.js, README.md with equivalence + benchmark evidence).
 *
 * <p>Opt-in only: nothing happens unless the page URL carries {@code ?wasm=1}
 * (or {@code wasm=true}). When enabled, the embedded kernels.js is evaluated,
 * the embedded base64 wasm is decoded and instantiated, and a unified batch
 * API is stored at {@code window.__KUACK_WASM_KERNELS__.api} with
 * {@code ao(inF,inI,outF,outI,n)}, {@code aabb(input,out,n,m)} and
 * {@code gamma(input,out,n,gammaCorrect,tables)} over typed arrays. If
 * WebAssembly is unavailable or instantiation fails, the same API is backed
 * by the identical JS implementation (bit-exact twin, Math.fround per
 * float32 op), so callers never branch on the backend.
 *
 * <p>NOT wired into the game's hot paths yet, by design: wiring requires
 * editing BlockModelRenderer / Entity.moveEntity / TextureUtil (other
 * fronts' files) to gather inputs into typed arrays. The exact proposed
 * patches are recorded in perfbench/wasm-kernels/README.md. Until then this
 * class is inert unless {@link #initIfEnabled()} is called explicitly.
 */
public final class WasmKernels {

	/** Toggle absent: kernels not loaded, game runs exactly as before. */
	public static final int MODE_OFF = 0;
	/** Toggle on, WebAssembly module instantiated. */
	public static final int MODE_WASM = 1;
	/** Toggle on, WebAssembly unavailable/failed: identical JS fallback live. */
	public static final int MODE_JS_FALLBACK = 2;
	/** Toggle on, but even the JS fallback could not be installed. */
	public static final int MODE_ERROR = -1;

	private static int mode = MODE_OFF;
	private static boolean initAttempted = false;

	private WasmKernels() {
	}

	/**
	 * Loads the kernels if {@code ?wasm=1} is present. Idempotent; safe to
	 * call once at startup. Returns one of the MODE_* constants.
	 */
	public static int initIfEnabled() {
		if (!initAttempted) {
			initAttempted = true;
			mode = init0(WasmKernelsBase64.BASE64, WasmKernelsBase64.KERNELS_JS);
		}
		return mode;
	}

	public static int getMode() {
		return mode;
	}

	@JSBody(params = { "base64", "kernelsJs" }, script = "try {"
			+ "if (!/(?:^|[?&])wasm=(1|true)(?:&|$)/i.test(window.location.search || '')) return 0;"
			+ "var state = window.__KUACK_WASM_KERNELS__ = { mode: 'off', api: null, error: null };"
			+ "try { (new Function(kernelsJs))(); } catch (e) { state.error = String(e); return -1; }"
			+ "var lib = window.KuackWasmKernels;"
			+ "if (!lib || !lib.createKernelApi) { state.error = 'kernels.js did not install'; return -1; }"
			+ "var bytes = null;"
			+ "try {"
			+ "  var bin = atob(base64);"
			+ "  bytes = new Uint8Array(bin.length);"
			+ "  for (var i = 0; i < bin.length; ++i) bytes[i] = bin.charCodeAt(i) & 255;"
			+ "} catch (e) { state.error = String(e); bytes = null; }"
			+ "state.api = lib.createKernelApi(bytes);"
			+ "state.mode = state.api.mode;"
			+ "return state.mode === 'wasm' ? 1 : 2;"
			+ "} catch (e) { return -1; }")
	private static native int init0(String base64, String kernelsJs);
}
