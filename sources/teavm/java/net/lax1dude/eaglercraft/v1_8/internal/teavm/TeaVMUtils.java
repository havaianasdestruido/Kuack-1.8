package net.lax1dude.eaglercraft.v1_8.internal.teavm;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSByRef;
import org.teavm.jso.JSObject;
import org.teavm.jso.browser.Window;
import org.teavm.jso.typedarrays.ArrayBuffer;
import org.teavm.jso.typedarrays.ArrayBufferView;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Int16Array;
import org.teavm.jso.typedarrays.Int32Array;
import org.teavm.jso.typedarrays.Int8Array;
import org.teavm.jso.typedarrays.Uint8Array;

import net.lax1dude.eaglercraft.v1_8.EagUtils;

/**
 * Copyright (c) 2022-2024 lax1dude. All Rights Reserved.
 * 
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT
 * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 * 
 */
public class TeaVMUtils {

	@JSBody(params = { "url" }, script = "URL.revokeObjectURL(url);")
	public static native void freeDataURL(String url);
	
	@JSBody(params = { "buf", "mime" }, script = "return URL.createObjectURL(new Blob([buf], {type: mime}));")
	public static native String getDataURL(ArrayBuffer buf, String mime);
	
	@JSBody(params = { "obj", "name", "handler" }, script = "obj.addEventListener(name, handler);")
	public static native void addEventListener(JSObject obj, String name, JSObject handler);
	
	@JSBody(params = {}, script = "return (new Error()).stack;")
	public static native String dumpJSStackTrace();

	// Array <-> typed-array conversion.
	//
	// This used to poke at TeaVM 0.9.2 JS-runtime internals: the "$rt_create*Array"
	// helper functions and the ".data" property of the JS object that represented a
	// Java array. Those internals still exist in the 0.17.1 JAVASCRIPT target, but
	// they do not exist in the 0.17.1 WEBASSEMBLY_GC target (the generated module
	// fails to validate), so they cannot be used anymore.
	//
	// The supported replacement is @JSByRef, the same mechanism the 0.17.1
	// typed-array API itself is built on (see Int8Array.fromJavaArray/toJavaArray
	// and their copy* variants in teavm-jso-apis). "optional = true" is required:
	// a plain @JSByRef is a build error in the WasmGC target ("not supported in
	// Wasm GC"). With optional = true the semantics are:
	//   - JAVASCRIPT target: zero-copy alias, exactly like the old $rt_create*
	//     code. Mutating the Java array is visible through the typed array and
	//     vice versa.
	//   - WEBASSEMBLY_GC target: snapshot copy in both directions, because a
	//     WasmGC array cannot alias a JS typed array. Callers must not rely on
	//     later mutations crossing over; every current caller either consumes
	//     the data immediately (send/download/write) or reads it immediately
	//     (wrap of received data), so this is safe, just not free.
	// Note: @JSByRef(optional = ...) does not exist in TeaVM 0.9.2, so this file
	// no longer compiles against the 0.9.2 jars. That is the price of WasmGC
	// support; the JAVASCRIPT-target behaviour is unchanged.
	//
	// The scripts below deliberately mirror the old constructions, including
	// wrapping the whole underlying ArrayBuffer (ignoring byteOffset/length of
	// a sub-view), so behaviour on the JAVASCRIPT target is identical, latent
	// quirks included.

	@JSBody(params = { "arr" }, script = "return new Int8Array(arr.buffer);")
	private static native Int8Array unwrapByteArray0(@JSByRef(optional = true) byte[] arr);

	public static Int8Array unwrapByteArray(byte[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapByteArray0(buf);
	}

	@JSBody(params = { "arr" }, script = "return arr.buffer;")
	private static native ArrayBuffer unwrapByteArrayBuffer0(@JSByRef(optional = true) byte[] arr);

	public static ArrayBuffer unwrapArrayBuffer(byte[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapByteArrayBuffer0(buf);
	}

	@JSBody(params = { "arr" }, script = "return arr;")
	private static native ArrayBufferView unwrapByteArrayView0(@JSByRef(optional = true) byte[] arr);

	public static ArrayBufferView unwrapArrayBufferView(byte[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapByteArrayView0(buf);
	}

	@JSBody(params = { "buf" }, script = "return new Int8Array(buf.buffer);")
	@JSByRef(optional = true)
	private static native byte[] wrapByteArray0(Int8Array buf);

	@JSBody(params = { "buf" }, script = "return new Int8Array(buf);")
	@JSByRef(optional = true)
	private static native byte[] wrapByteArrayBuffer0(ArrayBuffer buf);

	@JSBody(params = { "buf" }, script = "return new Int8Array(buf.buffer);")
	@JSByRef(optional = true)
	private static native byte[] wrapByteArrayBufferView0(ArrayBufferView buf);

	public static byte[] wrapByteArray(Int8Array buf) {
		if(buf == null) {
			return null;
		}
		return wrapByteArray0(buf);
	}

	public static byte[] wrapByteArrayBuffer(ArrayBuffer buf) {
		if(buf == null) {
			return null;
		}
		return wrapByteArrayBuffer0(buf);
	}

	public static byte[] wrapByteArrayBufferView(ArrayBufferView buf) {
		if(buf == null) {
			return null;
		}
		return wrapByteArrayBufferView0(buf);
	}

	@JSBody(params = { "arr" }, script = "return new Uint8Array(arr.buffer);")
	private static native Uint8Array unwrapUnsignedByteArray0(@JSByRef(optional = true) byte[] arr);

	public static Uint8Array unwrapUnsignedByteArray(byte[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapUnsignedByteArray0(buf);
	}

	@JSBody(params = { "buf" }, script = "return new Int8Array(buf.buffer);")
	@JSByRef(optional = true)
	private static native byte[] wrapUnsignedByteArray0(Uint8Array buf);

	public static byte[] wrapUnsignedByteArray(Uint8Array buf) {
		if(buf == null) {
			return null;
		}
		return wrapUnsignedByteArray0(buf);
	}

	@JSBody(params = { "arr" }, script = "return new Int32Array(arr.buffer);")
	private static native Int32Array unwrapIntArray0(@JSByRef(optional = true) int[] arr);

	public static Int32Array unwrapIntArray(int[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapIntArray0(buf);
	}

	@JSBody(params = { "arr" }, script = "return arr.buffer;")
	private static native ArrayBuffer unwrapIntArrayBuffer0(@JSByRef(optional = true) int[] arr);

	public static ArrayBuffer unwrapArrayBuffer(int[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapIntArrayBuffer0(buf);
	}

	@JSBody(params = { "arr" }, script = "return arr;")
	private static native ArrayBufferView unwrapIntArrayView0(@JSByRef(optional = true) int[] arr);

	public static ArrayBufferView unwrapArrayBufferView(int[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapIntArrayView0(buf);
	}

	@JSBody(params = { "buf" }, script = "return new Int32Array(buf.buffer);")
	@JSByRef(optional = true)
	private static native int[] wrapIntArray0(Int32Array buf);

	@JSBody(params = { "buf" }, script = "return new Int32Array(buf);")
	@JSByRef(optional = true)
	private static native int[] wrapIntArrayBuffer0(ArrayBuffer buf);

	@JSBody(params = { "buf" }, script = "return new Int32Array(buf.buffer);")
	@JSByRef(optional = true)
	private static native int[] wrapIntArrayBufferView0(ArrayBufferView buf);

	public static int[] wrapIntArray(Int32Array buf) {
		if(buf == null) {
			return null;
		}
		return wrapIntArray0(buf);
	}

	public static int[] wrapIntArrayBuffer(ArrayBuffer buf) {
		if(buf == null) {
			return null;
		}
		return wrapIntArrayBuffer0(buf);
	}

	public static int[] wrapIntArrayBufferView(ArrayBufferView buf) {
		if(buf == null) {
			return null;
		}
		return wrapIntArrayBufferView0(buf);
	}

	@JSBody(params = { "arr" }, script = "return new Float32Array(arr.buffer);")
	private static native Float32Array unwrapFloatArray0(@JSByRef(optional = true) float[] arr);

	public static Float32Array unwrapFloatArray(float[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapFloatArray0(buf);
	}

	@JSBody(params = { "arr" }, script = "return arr.buffer;")
	private static native ArrayBuffer unwrapFloatArrayBuffer0(@JSByRef(optional = true) float[] arr);

	public static ArrayBuffer unwrapArrayBuffer(float[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapFloatArrayBuffer0(buf);
	}

	@JSBody(params = { "arr" }, script = "return arr;")
	private static native ArrayBufferView unwrapFloatArrayView0(@JSByRef(optional = true) float[] arr);

	public static ArrayBufferView unwrapArrayBufferView(float[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapFloatArrayView0(buf);
	}

	@JSBody(params = { "buf" }, script = "return new Float32Array(buf.buffer);")
	@JSByRef(optional = true)
	private static native float[] wrapFloatArray0(Float32Array buf);

	@JSBody(params = { "buf" }, script = "return new Float32Array(buf);")
	@JSByRef(optional = true)
	private static native float[] wrapFloatArrayBuffer0(ArrayBuffer buf);

	@JSBody(params = { "buf" }, script = "return new Float32Array(buf.buffer);")
	@JSByRef(optional = true)
	private static native float[] wrapFloatArrayBufferView0(ArrayBufferView buf);

	public static float[] wrapFloatArray(Float32Array buf) {
		if(buf == null) {
			return null;
		}
		return wrapFloatArray0(buf);
	}

	public static float[] wrapFloatArrayBuffer(ArrayBuffer buf) {
		if(buf == null) {
			return null;
		}
		return wrapFloatArrayBuffer0(buf);
	}

	public static float[] wrapFloatArrayBufferView(ArrayBufferView buf) {
		if(buf == null) {
			return null;
		}
		return wrapFloatArrayBufferView0(buf);
	}

	@JSBody(params = { "arr" }, script = "return new Int16Array(arr.buffer);")
	private static native Int16Array unwrapShortArray0(@JSByRef(optional = true) short[] arr);

	public static Int16Array unwrapShortArray(short[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapShortArray0(buf);
	}

	@JSBody(params = { "arr" }, script = "return arr.buffer;")
	private static native ArrayBuffer unwrapShortArrayBuffer0(@JSByRef(optional = true) short[] arr);

	public static ArrayBuffer unwrapArrayBuffer(short[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapShortArrayBuffer0(buf);
	}

	@JSBody(params = { "arr" }, script = "return arr;")
	private static native ArrayBufferView unwrapShortArrayView0(@JSByRef(optional = true) short[] arr);

	public static ArrayBufferView unwrapArrayBufferView(short[] buf) {
		if(buf == null) {
			return null;
		}
		return unwrapShortArrayView0(buf);
	}

	@JSBody(params = { "buf" }, script = "return new Int16Array(buf.buffer);")
	@JSByRef(optional = true)
	private static native short[] wrapShortArray0(Int16Array buf);

	@JSBody(params = { "buf" }, script = "return new Int16Array(buf);")
	@JSByRef(optional = true)
	private static native short[] wrapShortArrayBuffer0(ArrayBuffer buf);

	@JSBody(params = { "buf" }, script = "return new Int16Array(buf.buffer);")
	@JSByRef(optional = true)
	private static native short[] wrapShortArrayBufferView0(ArrayBufferView buf);

	public static short[] wrapShortArray(Int16Array buf) {
		if(buf == null) {
			return null;
		}
		return wrapShortArray0(buf);
	}

	public static short[] wrapShortArrayBuffer(ArrayBuffer buf) {
		if(buf == null) {
			return null;
		}
		return wrapShortArrayBuffer0(buf);
	}

	public static short[] wrapShortArrayBuffer(ArrayBufferView buf) {
		if(buf == null) {
			return null;
		}
		return wrapShortArrayBufferView0(buf);
	}

	@Async
	public static native void sleepSetTimeout(int millis);

	private static void sleepSetTimeout(int millis, AsyncCallback<Void> cb) {
		Window.setTimeout(() -> cb.complete(null), millis);
	}

	public static String tryResolveClassesSource() {
		String str = dumpJSStackTrace();
		String[] frames = EagUtils.splitPattern.split(str);
		if("Error".equals(frames[0])) {
			// V8 stack trace
			if(frames.length > 1) {
				String framesTrim = frames[1].trim();
				if(framesTrim.startsWith("at")) {
					//definitely V8
					int i = framesTrim.indexOf('(');
					int j = framesTrim.indexOf(')');
					if(i != -1 && j != -1 && i < j) {
						return tryResolveClassesSourceFromFrame(framesTrim.substring(i + 1, j));
					}
				}
			}
		}else {
			// Mozilla/WebKit stack trace
			String framesTrim = frames[0].trim();
			int i = framesTrim.indexOf('@');
			if(i != -1) {
				return tryResolveClassesSourceFromFrame(framesTrim.substring(i + 1));
			}
		}
		return null;
	}

	private static String tryResolveClassesSourceFromFrame(String fileLineCol) {
		int i = fileLineCol.lastIndexOf(':');
		if(i > 0) {
			i = fileLineCol.lastIndexOf(':', i - 1);
		}
		if(i != -1) {
			return fileLineCol.substring(0, i);
		}
		return null;
	}
}
