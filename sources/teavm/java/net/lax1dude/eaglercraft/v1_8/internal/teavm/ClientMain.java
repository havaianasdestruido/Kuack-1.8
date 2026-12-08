package net.lax1dude.eaglercraft.v1_8.internal.teavm;

import java.io.PrintStream;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.json.JSONException;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.browser.Window;
import org.teavm.jso.core.JSArrayReader;
import org.teavm.jso.core.JSError;
import org.teavm.jso.dom.css.CSSStyleDeclaration;
import org.teavm.jso.dom.html.HTMLCanvasElement;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;
import org.teavm.jso.webgl.WebGLRenderingContext;

import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.lax1dude.eaglercraft.v1_8.EaglercraftVersion;
import net.lax1dude.eaglercraft.v1_8.analytics.GameAnalytics;
import net.lax1dude.eaglercraft.v1_8.internal.EnumPlatformAgent;
import net.lax1dude.eaglercraft.v1_8.internal.EnumPlatformOS;
import net.lax1dude.eaglercraft.v1_8.internal.PlatformApplication;
import net.lax1dude.eaglercraft.v1_8.internal.PlatformRuntime;
import net.lax1dude.eaglercraft.v1_8.internal.teavm.opts.JSEaglercraftXOptsAssetsURI;
import net.lax1dude.eaglercraft.v1_8.internal.teavm.opts.JSEaglercraftXOptsRoot;
import net.lax1dude.eaglercraft.v1_8.log4j.ILogRedirector;
import net.lax1dude.eaglercraft.v1_8.log4j.LogManager;
import net.lax1dude.eaglercraft.v1_8.profile.EaglerProfile;
import net.lax1dude.eaglercraft.v1_8.sp.internal.ClientPlatformSingleplayer;
import net.minecraft.client.main.Main;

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
public class ClientMain {
	
	private static final String crashImage = "data:image/png;base64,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";

	// avoid inlining of constant
	private static String crashImageWrapper() {
		return crashImage.substring(0);
	}

	@JSBody(params = {}, script = "if((typeof window.__isEaglerX188Running === \"string\") && window.__isEaglerX188Running === \"yes\") return true; window.__isEaglerX188Running = \"yes\"; return false;")
	private static native boolean getRunningFlag();

	public static void _main() {
		PrintStream systemOut = System.out;
		PrintStream systemErr = System.err;
		if(getRunningFlag()) {
			systemErr.println("ClientMain: [ERROR] eaglercraftx is already running!");
			return;
		}
		try {
			systemOut.println("ClientMain: [INFO] eaglercraftx is starting...");
			JSObject opts = getEaglerXOpts();
			
			if(opts == null) {
				systemErr.println("ClientMain: [ERROR] the \"window.eaglercraftXOpts\" variable is undefined");
				systemErr.println("ClientMain: [ERROR] eaglercraftx cannot start");
				Window.alert("ERROR: game cannot start, the \"window.eaglercraftXOpts\" variable is undefined");
				return;
			}
			
			try {
				JSEaglercraftXOptsRoot eaglercraftOpts = (JSEaglercraftXOptsRoot)opts;
				
				configRootElementId = eaglercraftOpts.getContainer();
				if(configRootElementId == null) {
					throw new JSONException("window.eaglercraftXOpts.container is undefined!");
				}
				configRootElement = Window.current().getDocument().getElementById(configRootElementId);
				
				String epkSingleURL = eaglercraftOpts.getAssetsURI();
				if(epkSingleURL != null) {
					configEPKFiles = new EPKFileEntry[] { new EPKFileEntry(epkSingleURL, "") };
				}else {
					JSArrayReader<JSEaglercraftXOptsAssetsURI> epkURLs = eaglercraftOpts.getAssetsURIArray();
					int len = epkURLs.getLength();
					if(len == 0) {
						throw new JSONException("assetsURI array cannot be empty!");
					}
					configEPKFiles = new EPKFileEntry[len];
					for(int i = 0; i < len; ++i) {
						JSEaglercraftXOptsAssetsURI etr = epkURLs.get(i);
						String url = etr.getURL();
						if(url == null) {
							throw new JSONException("assetsURI is missing a url!");
						}
						configEPKFiles[i] = new EPKFileEntry(url, etr.getPath(""));
					}
				}
				
				configLocalesFolder = eaglercraftOpts.getLocalesURI("lang");
				if(configLocalesFolder.endsWith("/")) {
					configLocalesFolder = configLocalesFolder.substring(0, configLocalesFolder.length() - 1);
				}
				
				((TeaVMClientConfigAdapter)TeaVMClientConfigAdapter.instance).loadNative(eaglercraftOpts);
				
				systemOut.println("ClientMain: [INFO] configuration was successful");
			}catch(Throwable t) {
				systemErr.println("ClientMain: [ERROR] the \"window.eaglercraftXOpts\" variable is invalid");
				EagRuntime.debugPrintStackTraceToSTDERR(t);
				systemErr.println("ClientMain: [ERROR] eaglercraftx cannot start");
				Window.alert("ERROR: game cannot start, the \"window.eaglercraftXOpts\" variable is invalid: " + t.toString());
				return;
			}
			
			systemOut.println("ClientMain: [INFO] registering crash handlers");
			
			setWindowErrorHandler(new WindowErrorHandler() {

				@Override
				public void call(String message, String file, int line, int col, JSError error) {
					StringBuilder str = new StringBuilder();
					
					str.append("Native Browser Exception\n");
					str.append("----------------------------------\n");
					str.append("  Line: ").append((file == null ? "unknown" : file) + ":" + line + ":" + col).append('\n');
					str.append("  Type: ").append(error == null ? "generic" : error.getName()).append('\n');
					
					if(error != null) {
						str.append("  Desc: ").append(error.getMessage() == null ? "null" : error.getMessage()).append('\n');
					}
					
					if(message != null) {
						if(error == null || error.getMessage() == null || !message.endsWith(error.getMessage())) {
							str.append("  Desc: ").append(message).append('\n');
						}
					}
					
					str.append("----------------------------------\n\n");
					str.append(error == null || error.getStack() == null ? "No stack trace is available" : error.getStack()).append('\n');
					
					showCrashScreen(str.toString());
				}
				
			});
			
			systemOut.println("ClientMain: [INFO] initializing eaglercraftx runtime");
			
			LogManager.logRedirector = new ILogRedirector() {
				@Override
				public void log(String txt, boolean err) {
					PlatformApplication.addLogMessage(txt, err);
				}
			};
			
			try {
				EagRuntime.create();
			}catch(PlatformRuntime.PlatformIncompatibleException ex) {
				systemErr.println("ClientMain: [ERROR] this browser is incompatible with eaglercraftx!");
				systemErr.println("ClientMain: [ERROR] Reason: " + ex.getMessage());
				try {
					showIncompatibleScreen(ex.getMessage());
				}catch(Throwable t) {
				}
				return;
			}catch(Throwable t) {
				systemErr.println("ClientMain: [ERROR] eaglercraftx's runtime could not be initialized!");
				EagRuntime.debugPrintStackTraceToSTDERR(t);
				showCrashScreen("EaglercraftX's runtime could not be initialized!", t);
				systemErr.println("ClientMain: [ERROR] eaglercraftx cannot start");
				return;
			}

			systemOut.println("ClientMain: [INFO] launching eaglercraftx main thread");

			try {
				Main.appMain(new String[0]);
			}catch(Throwable t) {
				systemErr.println("ClientMain: [ERROR] unhandled exception caused main thread to exit");
				EagRuntime.debugPrintStackTraceToSTDERR(t);
				showCrashScreen("Unhandled exception caused main thread to exit!", t);
			}
			
		}finally {
			systemErr.println("ClientMain: [ERROR] eaglercraftx main thread has exited");
		}
	}
	
	@JSBody(params = {}, script = "if(typeof window.eaglercraftXOpts === \"undefined\") {return null;}"
			+ "else if(typeof window.eaglercraftXOpts === \"string\") {return JSON.parse(window.eaglercraftXOpts);}"
			+ "else {return window.eaglercraftXOpts;}")
	private static native JSObject getEaglerXOpts();

	public static class EPKFileEntry {
		
		public final String url;
		public final String path;
		
		protected EPKFileEntry(String url, String path) {
			this.url = url;
			this.path = path;
		}
	}

	public static String configRootElementId = null;
	public static HTMLElement configRootElement =  null;
	public static EPKFileEntry[] configEPKFiles = null;
	public static String configLocalesFolder = null;
	
	@JSFunctor
	private static interface WindowErrorHandler extends JSObject {
		void call(String message, String file, int line, int col, JSError error);
	}
	
	@JSBody(params = { "handler" }, script = "window.addEventListener(\"error\", function(e) { handler("
			+ "(typeof e.message === \"string\") ? e.message : null,"
			+ "(typeof e.filename === \"string\") ? e.filename : null,"
			+ "(typeof e.lineno === \"number\") ? e.lineno : 0,"
			+ "(typeof e.colno === \"number\") ? e.colno : 0,"
			+ "(typeof e.error === \"undefined\") ? null : e.error); });")
	public static native void setWindowErrorHandler(WindowErrorHandler handler);
	
	public static void showCrashScreen(String message, Throwable t) {
		try {
			showCrashScreen(message + "\n\n" + EagRuntime.getStackTrace(t));
		}catch(Throwable tt) {
		}
		// The crash overlay is the last thing that happens, so this is the one
		// place where fatal errors can still reach GameAnalytics.
		GameAnalytics.logError("critical", message);
	}

	private static boolean isCrashed = false;

	public static void showCrashScreen(String t) {
		if(!isCrashed) {
			isCrashed = true;
			
			HTMLDocument doc = Window.current().getDocument();
			if(configRootElement == null) {
				configRootElement = doc.getElementById(configRootElementId);
			}

			HTMLElement el = configRootElement;

			StringBuilder str = new StringBuilder();
			str.append("Game Crashed! Fui de arrasta!\n\n"); //str.append("Game Crashed! I have fallen and I can't get up!\n\n");
			str.append(t);
			str.append('\n').append('\n');
			str.append("eaglercraft.version = \"").append(EaglercraftVersion.projectForkVersion).append("\"\n");
			str.append("eaglercraft.minecraft = \"1.8.8\"\n");
			str.append("eaglercraft.brand = \"" + EaglercraftVersion.projectForkVendor + "\"\n");
			str.append("eaglercraft.username = \"").append(EaglerProfile.getName()).append("\"\n");
			str.append("eaglercraft.browser = \"").append(getDetectedBrowserName()).append("\"\n");
			str.append("eaglercraft.os = \"").append(getDetectedOSName()).append("\"\n");
			str.append('\n');
			str.append(addWebGLToCrash());
			str.append('\n');
			str.append("window.eaglercraftXOpts = ");
			str.append(TeaVMClientConfigAdapter.instance.toString()).append('\n');
			str.append('\n');
			str.append("currentTime = ");
			str.append(EagRuntime.fixDateFormat(new SimpleDateFormat("EEE, d MMM yyyy HH:mm:ss Z")).format(new Date())).append('\n');
			str.append("timezone = ").append(getTimeZone()).append('\n');
			str.append("timezoneOffsetMinutes = ").append(getTimezoneOffsetMinutes()).append('\n');
			str.append("locale = ").append(getIntlLocale()).append('\n');
			str.append("uptimeSeconds = ").append(getUptimeSeconds()).append('\n');
			str.append('\n');
			addNavigatorInfoToCrash(str);
			str.append('\n');
			addDisplayAndDeviceInfoToCrash(str, el);
			str.append('\n');
			addRuntimeEnvToCrash(str);
			str.append('\n');
			addDebugLocation(str, "href");
			addDebugLocation(str, "protocol");
			addDebugLocation(str, "origin");
			str.append('\n');
			
			if(el == null) {
				Window.alert("Root element not found, crash report was printed to console");
				System.err.println(str.toString());
				return;
			}

			String s = el.getAttribute("style");
			el.setAttribute("style", (s == null ? "" : s) + "position:relative;");
			HTMLElement img = doc.createElement("img");
			HTMLElement div = doc.createElement("div");
			img.setAttribute("style", "z-index:100;position:absolute;top:10px;left:calc(50% - 151px);");
			img.setAttribute("src", crashImageWrapper());
			div.setAttribute("style", "z-index:100;position:absolute;top:135px;left:10%;right:10%;bottom:50px;background-color:white;border:1px solid #cccccc;overflow-x:hidden;overflow-y:scroll;overflow-wrap:break-word;white-space:pre-wrap;font: 14px monospace;padding:10px;");
			el.appendChild(img);
			el.appendChild(div);
			div.appendChild(doc.createTextNode(str.toString()));
			
			PlatformRuntime.removeEventHandlers();

		}else {
			System.err.println();
			System.err.println("An additional crash report was supressed:");
			String[] s = t.split("[\\r\\n]+");
			for(int i = 0; i < s.length; ++i) {
				System.err.println("  " + s[i]);
			}
		}
	}

	private static String addWebGLToCrash() {
		StringBuilder ret = new StringBuilder();
		
		WebGLRenderingContext ctx = PlatformRuntime.webgl;
		String contextSource = "active_runtime";
		
		if(ctx == null) {
			HTMLCanvasElement cvs = (HTMLCanvasElement) Window.current().getDocument().createElement("canvas");
			
			cvs.setWidth(64);
			cvs.setHeight(64);
			
			ctx = (WebGLRenderingContext)cvs.getContext("webgl2");
			if(ctx != null) {
				contextSource = "fallback_webgl2";
			}else {
				ctx = (WebGLRenderingContext)cvs.getContext("webgl");
				if(ctx != null) {
					contextSource = "fallback_webgl";
				}
			}
		}
		
		if(ctx != null) {
			ret.append("webgl.contextSource = ").append(contextSource).append('\n');
			ret.append("webgl.isWebGL2 = ").append(isWebGL2Context(ctx)).append('\n');
			ret.append("webgl.isContextLost = ").append(isWebGLContextLost(ctx)).append('\n');
			ret.append("webgl.version = ").append(getWebGLParamString(ctx, WebGLRenderingContext.VERSION)).append('\n');
			ret.append("webgl.shadingLanguageVersion = ").append(getWebGLParamString(ctx, /* SHADING_LANGUAGE_VERSION */ 0x8B8C)).append('\n');
			if(hasWebGLExtension(ctx, "WEBGL_debug_renderer_info")) {
				ret.append("webgl.renderer = ").append(getWebGLParamString(ctx, /* UNMASKED_RENDERER_WEBGL */ 0x9246)).append('\n');
				ret.append("webgl.vendor = ").append(getWebGLParamString(ctx, /* UNMASKED_VENDOR_WEBGL */ 0x9245)).append('\n');
			}else {
				ret.append("webgl.renderer = ").append(getWebGLParamString(ctx, WebGLRenderingContext.RENDERER)).append(" [masked]\n");
				ret.append("webgl.vendor = ").append(getWebGLParamString(ctx, WebGLRenderingContext.VENDOR)).append(" [masked]\n");
			}
			ret.append("webgl.contextAttributes = ").append(getWebGLContextAttributes(ctx)).append('\n');
			ret.append("webgl.maxTextureSize = ").append(getWebGLParamString(ctx, /* MAX_TEXTURE_SIZE */ 0x0D33)).append('\n');
			ret.append("webgl.maxCubeMapTextureSize = ").append(getWebGLParamString(ctx, /* MAX_CUBE_MAP_TEXTURE_SIZE */ 0x851C)).append('\n');
			ret.append("webgl.maxRenderbufferSize = ").append(getWebGLParamString(ctx, /* MAX_RENDERBUFFER_SIZE */ 0x84E8)).append('\n');
			ret.append("webgl.maxViewportDims = ").append(getWebGLParamString(ctx, /* MAX_VIEWPORT_DIMS */ 0x0D3A)).append('\n');
			ret.append("webgl.maxTextureImageUnits = ").append(getWebGLParamString(ctx, /* MAX_TEXTURE_IMAGE_UNITS */ 0x8872)).append('\n');
			ret.append("webgl.maxCombinedTextureImageUnits = ").append(getWebGLParamString(ctx, /* MAX_COMBINED_TEXTURE_IMAGE_UNITS */ 0x8B4D)).append('\n');
			ret.append("webgl.maxVertexAttribs = ").append(getWebGLParamString(ctx, /* MAX_VERTEX_ATTRIBS */ 0x8869)).append('\n');
			if(isWebGL2Context(ctx)) {
				ret.append("webgl.max3DTextureSize = ").append(getWebGLParamString(ctx, /* MAX_3D_TEXTURE_SIZE */ 0x8073)).append('\n');
				ret.append("webgl.maxArrayTextureLayers = ").append(getWebGLParamString(ctx, /* MAX_ARRAY_TEXTURE_LAYERS */ 0x88FF)).append('\n');
				ret.append("webgl.maxSamples = ").append(getWebGLParamString(ctx, /* MAX_SAMPLES */ 0x8D57)).append('\n');
			}
			//ret.append('\n').append("\nwebgl.anisotropicGlitch = ").append(DetectAnisotropicGlitch.hasGlitch()).append('\n'); //TODO
			ret.append('\n').append("webgl.ext.HDR16f = ").append(hasWebGLExtension(ctx, "EXT_color_buffer_half_float")).append('\n');
			ret.append("webgl.ext.HDR32f = ").append(hasWebGLExtension(ctx, "EXT_color_buffer_float")).append('\n');
			ret.append("webgl.ext.floatLinear = ").append(hasWebGLExtension(ctx, "OES_texture_float_linear")).append('\n');
			boolean hasAniso = hasWebGLExtension(ctx, "EXT_texture_filter_anisotropic");
			ret.append("webgl.ext.anisotropic = ").append(hasAniso);
			if(hasAniso) {
				ret.append(" (max=").append(getWebGLParamString(ctx, /* MAX_TEXTURE_MAX_ANISOTROPY_EXT */ 0x84FF)).append(')');
			}
			ret.append('\n');
			ret.append("webgl.ext.loseContext = ").append(hasWebGLExtension(ctx, "WEBGL_lose_context")).append('\n');
			ret.append("webgl.ext.s3tc = ").append(hasWebGLExtension(ctx, "WEBGL_compressed_texture_s3tc")).append('\n');
			ret.append("webgl.ext.etc = ").append(hasWebGLExtension(ctx, "WEBGL_compressed_texture_etc")).append('\n');
			ret.append("webgl.ext.bptc = ").append(hasWebGLExtension(ctx, "EXT_texture_compression_bptc")).append('\n');
			
		}else {
			ret.append("Failed to query GPU info!\n");
		}
		
		return ret.toString();
	}

	public static void showIncompatibleScreen(String t) {
		if(!isCrashed) {
			isCrashed = true;
			
			HTMLDocument doc = Window.current().getDocument();
			if(configRootElement == null) {
				configRootElement = doc.getElementById(configRootElementId);
			}
			
			HTMLElement el = configRootElement;
			
			if(el == null) {
				System.err.println("Compatibility error: " + t);
				return;
			}
			
			String s = el.getAttribute("style");
			el.setAttribute("style", (s == null ? "" : s) + "position:relative;");
			HTMLElement img = doc.createElement("img");
			HTMLElement div = doc.createElement("div");
			img.setAttribute("style", "z-index:100;position:absolute;top:10px;left:calc(50% - 151px);");
			img.setAttribute("src", crashImageWrapper());
			div.setAttribute("style", "z-index:100;position:absolute;top:135px;left:10%;right:10%;bottom:50px;background-color:white;border:1px solid #cccccc;overflow-x:hidden;overflow-y:scroll;font:18px sans-serif;padding:40px;");
			el.appendChild(img);
			el.appendChild(div);
			div.setInnerHTML("<h2><svg style=\"vertical-align:middle;margin:0px 16px 8px 8px;\" xmlns=\"http://www.w3.org/2000/svg\" width=\"48\" height=\"48\" viewBox=\"0 0 48 48\" fill=\"none\"><path stroke=\"#000000\" stroke-width=\"3\" stroke-linecap=\"square\" d=\"M1.5 8.5v34h45v-28m-3-3h-10v-3m-3-3h-10m15 6h-18v-3m-3-3h-10\"/><path stroke=\"#000000\" stroke-width=\"2\" stroke-linecap=\"square\" d=\"M12 21h0m0 4h0m4 0h0m0-4h0m-2 2h0m20-2h0m0 4h0m4 0h0m0-4h0m-2 2h0\"/><path stroke=\"#000000\" stroke-width=\"2\" stroke-linecap=\"square\" d=\"M20 30h0 m2 2h0 m2 2h0 m2 2h0 m2 -2h0 m2 -2h0 m2 -2h0\"/></svg>+ This device is incompatible with Eaglercraft&ensp;:(</h2>"
					+ "<div style=\"margin-left:40px;\">"
					+ "<p style=\"font-size:1.2em;\"><b style=\"font-size:1.1em;\">Issue:</b> <span style=\"color:#BB0000;\" id=\"crashReason\"></span><br /></p>"
					+ "<p style=\"margin-left:10px;font:0.9em monospace;\" id=\"crashUserAgent\"></p>"
					+ "<p style=\"margin-left:10px;font:0.9em monospace;\" id=\"crashWebGL\"></p>"
					+ "<p style=\"margin-left:10px;font:0.9em monospace;\" id=\"crashDevice\"></p>"
					+ "<p style=\"margin-left:10px;font:0.9em monospace;\">Current Date: " + EagRuntime.fixDateFormat(new SimpleDateFormat("EEE, d MMM yyyy HH:mm:ss Z")).format(new Date()) + "</p>"
					+ "<p><br /><span style=\"font-size:1.1em;border-bottom:1px dashed #AAAAAA;padding-bottom:5px;\">Things you can try:</span></p>"
					+ "<ol>"
					+ "<li><span style=\"font-weight:bold;\">Just try using Eaglercraft on a different device</span>, it isn't a bug it's common sense</li>"
					+ "<li style=\"margin-top:7px;\">If you are on a mobile device, please try a proper desktop or a laptop computer</li>"
					+ "<li style=\"margin-top:7px;\">If you are using a device with no mouse cursor, please use a device with a mouse cursor</li>"
					+ "<li style=\"margin-top:7px;\">If you are not using Chrome/Edge, try installing the latest Google Chrome</li>"
					+ "<li style=\"margin-top:7px;\">If your browser is out of date, please update it to the latest version</li>"
					+ "<li style=\"margin-top:7px;\">If you are using an old OS such as Windows 7, please try Windows 10 or 11</li>"
					+ "<li style=\"margin-top:7px;\">If you have a GPU launched before 2009, WebGL 2.0 support may be impossible</li>"
					+ "</ol>"
					+ "</div>");
			
			div.querySelector("#crashReason").appendChild(doc.createTextNode(t));
			div.querySelector("#crashUserAgent").appendChild(doc.createTextNode(getStringNav("userAgent")));
			div.querySelector("#crashDevice").appendChild(doc.createTextNode(getCompactDeviceBrowserSummary()));
			
			PlatformRuntime.removeEventHandlers();
			
			String webGLRenderer = "No GL_RENDERER string could be queried";
			
			try {
				HTMLCanvasElement cvs = (HTMLCanvasElement) Window.current().getDocument().createElement("canvas");
				
				cvs.setWidth(64);
				cvs.setHeight(64);
				
				WebGLRenderingContext ctx = (WebGLRenderingContext)cvs.getContext("webgl2");
				if(ctx == null) {
					ctx = (WebGLRenderingContext)cvs.getContext("webgl");
				}
				
				if(ctx != null) {
					String r;
					if(hasWebGLExtension(ctx, "WEBGL_debug_renderer_info")) {
						r = getWebGLParamString(ctx, /* UNMASKED_RENDERER_WEBGL */ 0x9246);
					}else {
						r = getWebGLParamString(ctx, WebGLRenderingContext.RENDERER);
						if(r != null) {
							r += " [masked]";
						}
					}
					if(r != null) {
						webGLRenderer = r;
					}
				}
			}catch(Throwable tt) {
			}
			
			div.querySelector("#crashWebGL").appendChild(doc.createTextNode(webGLRenderer));
			
		}
	}

	private static HTMLElement integratedServerCrashPanel = null;

	public static void showIntegratedServerCrashReportOverlay(String report, int x, int y, int w, int h) {
		if(integratedServerCrashPanel == null) {
			HTMLDocument doc = Window.current().getDocument();
			if(configRootElement == null) {
				configRootElement = doc.getElementById(configRootElementId);
			}
			
			integratedServerCrashPanel = doc.createElement("div");
			integratedServerCrashPanel.setAttribute("style", "z-index:99;position:absolute;background-color:black;color:white;overflow-x:hidden;overflow-y:scroll;overflow-wrap:break-word;white-space:pre-wrap;font:18px sans-serif;padding:20px;display:none;");
			configRootElement.appendChild(integratedServerCrashPanel);
		}
		String sourceURL = ClientPlatformSingleplayer.getLoadedWorkerSourceURLTeaVM();
		String workerURL = ClientPlatformSingleplayer.getLoadedWorkerURLTeaVM();
		String currentDate = EagRuntime.fixDateFormat(new SimpleDateFormat("EEE, d MMM yyyy HH:mm:ss Z")).format(new Date());
		String deviceSummary = getCompactDeviceBrowserSummary();
		if(workerURL != null) {
			report = "WORKER SRC: " + sourceURL +"\nWORKER URL: " + workerURL + "\n\nCURRENT DATE: " + currentDate + "\nBROWSER / DEVICE: " + deviceSummary + "\n\n" + report.replaceAll(workerURL, "<worker_url>");
		}else {
			report = "CURRENT DATE: " + currentDate + "\nBROWSER / DEVICE: " + deviceSummary + "\n\n" + report;
		}
		setInnerText(integratedServerCrashPanel, "");
		setInnerText(integratedServerCrashPanel, report);
		CSSStyleDeclaration style = integratedServerCrashPanel.getStyle();
		float s = (float)Window.current().getDevicePixelRatio();
		style.setProperty("top", "" + (y / s) + "px");
		style.setProperty("left", "" + (x / s) + "px");
		style.setProperty("width", "" + ((w / s) - 20) + "px");
		style.setProperty("height", "" + ((h / s) - 20) + "px");
		style.setProperty("display", "block");
	}

	public static void hideIntegratedServerCrashReportOverlay() {
		if(integratedServerCrashPanel != null) {
			integratedServerCrashPanel.getStyle().setProperty("display", "none");
		}
	}

	private static String getDetectedBrowserName() {
		try {
			String ua = getStringNav("userAgent");
			if(ua != null && !"undefined".equals(ua) && !"<error>".equals(ua)) {
				return EnumPlatformAgent.getFromUA(ua).getName();
			}
		}catch(Throwable t) {
		}
		return "Unknown";
	}

	private static String getDetectedOSName() {
		try {
			String ua = getStringNav("userAgent");
			if(ua != null && !"undefined".equals(ua) && !"<error>".equals(ua)) {
				return EnumPlatformOS.getFromUA(ua).getName();
			}
		}catch(Throwable t) {
		}
		return "Unknown";
	}

	private static String getCompactDeviceBrowserSummary() {
		return getDetectedBrowserName() + " on " + getDetectedOSName() + " | " + getCompactDeviceDetailsJS();
	}

	private static void addNavigatorInfoToCrash(StringBuilder str) {
		addDebugNav(str, "userAgent");
		addDebugNav(str, "vendor");
		addDebugNav(str, "language");
		str.append("window.navigator.languages = ").append(getArrayNav("languages")).append('\n');
		addDebugNav(str, "hardwareConcurrency");
		addDebugNav(str, "deviceMemory");
		addDebugNav(str, "platform");
		addDebugNav(str, "product");
		addDebugNav(str, "appName");
		addDebugNav(str, "appVersion");
		addDebugNav(str, "oscpu");
		addDebugNav(str, "maxTouchPoints");
		addDebugNav(str, "onLine");
		addDebugNav(str, "cookieEnabled");
		addDebugNav(str, "doNotTrack");
		addDebugNav(str, "webdriver");
		addDebugNav(str, "pdfViewerEnabled");
		str.append("window.navigator.userAgentData.platform = ").append(getUserAgentDataField("platform")).append('\n');
		str.append("window.navigator.userAgentData.mobile = ").append(getUserAgentDataField("mobile")).append('\n');
		str.append("window.navigator.userAgentData.brands = ").append(getUserAgentDataBrands()).append('\n');
		str.append("window.navigator.connection.effectiveType = ").append(getConnectionField("effectiveType")).append('\n');
		str.append("window.navigator.connection.type = ").append(getConnectionField("type")).append('\n');
		str.append("window.navigator.connection.downlink = ").append(getConnectionField("downlink")).append('\n');
		str.append("window.navigator.connection.rtt = ").append(getConnectionField("rtt")).append('\n');
		str.append("window.navigator.connection.saveData = ").append(getConnectionField("saveData")).append('\n');
	}

	private static void addDisplayAndDeviceInfoToCrash(StringBuilder str, HTMLElement el) {
		str.append("rootElement.clientWidth = ").append(el == null ? "undefined" : el.getClientWidth()).append('\n');
		str.append("rootElement.clientHeight = ").append(el == null ? "undefined" : el.getClientHeight()).append('\n');
		HTMLCanvasElement canvas = PlatformRuntime.canvas;
		if(canvas != null) {
			str.append("canvas.width = ").append(canvas.getWidth()).append('\n');
			str.append("canvas.height = ").append(canvas.getHeight()).append('\n');
			str.append("canvas.clientWidth = ").append(canvas.getClientWidth()).append('\n');
			str.append("canvas.clientHeight = ").append(canvas.getClientHeight()).append('\n');
		}else {
			str.append("canvas = null\n");
		}
		addDebug(str, "innerWidth");
		addDebug(str, "innerHeight");
		addDebug(str, "outerWidth");
		addDebug(str, "outerHeight");
		addDebug(str, "devicePixelRatio");
		addDebug(str, "screenX");
		addDebug(str, "screenY");
		str.append("window.visualViewport = ").append(getVisualViewportSummary()).append('\n');
		addDebugScreen(str, "width");
		addDebugScreen(str, "height");
		addDebugScreen(str, "availWidth");
		addDebugScreen(str, "availHeight");
		addDebugScreen(str, "availLeft");
		addDebugScreen(str, "availTop");
		addDebugScreen(str, "colorDepth");
		addDebugScreen(str, "pixelDepth");
		str.append("window.screen.orientation = ").append(getScreenOrientationSummary()).append('\n');
		str.append("device.touchSupport = ").append(getTouchSupport()).append('\n');
		str.append("device.pointer = ").append(getPointerCapability()).append('\n');
		str.append("device.hover = ").append(getHoverCapability()).append('\n');
		str.append("device.colorGamut = ").append(getColorGamut()).append('\n');
		str.append("device.dynamicRange = ").append(getDynamicRange()).append('\n');
		str.append("device.prefersColorScheme = ").append(getPrefersColorScheme()).append('\n');
		str.append("device.prefersReducedMotion = ").append(getPrefersReducedMotion()).append('\n');
	}

	private static void addRuntimeEnvToCrash(StringBuilder str) {
		addDebug(str, "currentContext");
		addDebug(str, "isSecureContext");
		addDebug(str, "crossOriginIsolated");
		str.append("window.inIframe = ").append(getInIframeStatus()).append('\n');
		str.append("document.visibilityState = ").append(getDocumentVisibilityState()).append('\n');
		str.append("document.hasFocus = ").append(getDocumentHasFocus()).append('\n');
		str.append("document.fullscreen = ").append(getDocumentFullscreen()).append('\n');
		str.append("document.pointerLocked = ").append(getDocumentPointerLocked()).append('\n');
		str.append("performance.memory.usedJSHeapSize = ").append(getPerformanceMemoryField("usedJSHeapSize")).append('\n');
		str.append("performance.memory.totalJSHeapSize = ").append(getPerformanceMemoryField("totalJSHeapSize")).append('\n');
		str.append("performance.memory.jsHeapSizeLimit = ").append(getPerformanceMemoryField("jsHeapSizeLimit")).append('\n');
		str.append("browser.features = ").append(getBrowserFeaturesSummary()).append('\n');
	}

	@JSBody(params = { "el", "str" }, script = "el.innerText = str;")
	private static native void setInnerText(HTMLElement el, String str);

	@JSBody(params = { "v" }, script = "try { return \"\"+window[v]; } catch(e) { return \"<error>\"; }")
	private static native String getString(String var);

	@JSBody(params = { "v" }, script = "try { return \"\"+window.navigator[v]; } catch(e) { return \"<error>\"; }")
	private static native String getStringNav(String var);

	@JSBody(params = { "v" }, script = "try { return \"\"+window.screen[v]; } catch(e) { return \"<error>\"; }")
	private static native String getStringScreen(String var);

	@JSBody(params = { "v" }, script = "try { return \"\"+window.location[v]; } catch(e) { return \"<error>\"; }")
	private static native String getStringLocation(String var);

	@JSBody(params = { "v" }, script = "try { return (window.navigator && typeof window.navigator[v] !== 'undefined') ? JSON.stringify(window.navigator[v]) : 'undefined'; } catch(e) { return '<error>'; }")
	private static native String getArrayNav(String var);

	@JSBody(params = {}, script = "try { if (typeof Intl !== 'undefined' && Intl.DateTimeFormat) { var opts = Intl.DateTimeFormat().resolvedOptions(); return (opts && opts.timeZone) ? ('' + opts.timeZone) : 'undefined'; } return 'undefined'; } catch(e) { return '<error>'; }")
	private static native String getTimeZone();

	@JSBody(params = {}, script = "try { return '' + (new Date()).getTimezoneOffset(); } catch(e) { return '<error>'; }")
	private static native String getTimezoneOffsetMinutes();

	@JSBody(params = {}, script = "try { if (typeof Intl !== 'undefined' && Intl.DateTimeFormat) { var opts = Intl.DateTimeFormat().resolvedOptions(); return (opts && opts.locale) ? ('' + opts.locale) : 'undefined'; } return 'undefined'; } catch(e) { return '<error>'; }")
	private static native String getIntlLocale();

	@JSBody(params = {}, script = "try { if (window.performance && typeof window.performance.now === 'function') { return (window.performance.now() / 1000).toFixed(2); } return 'undefined'; } catch(e) { return '<error>'; }")
	private static native String getUptimeSeconds();

	@JSBody(params = { "f" }, script = "try { var uad = window.navigator && window.navigator.userAgentData; if (!uad) return 'undefined'; return '' + uad[f]; } catch(e) { return '<error>'; }")
	private static native String getUserAgentDataField(String field);

	@JSBody(params = {}, script = "try { var uad = window.navigator && window.navigator.userAgentData; if (!uad || !uad.brands) return 'undefined'; return JSON.stringify(uad.brands); } catch(e) { return '<error>'; }")
	private static native String getUserAgentDataBrands();

	@JSBody(params = { "f" }, script = "try { var c = window.navigator && (window.navigator.connection || window.navigator.mozConnection || window.navigator.webkitConnection); if (!c) return 'undefined'; return '' + c[f]; } catch(e) { return '<error>'; }")
	private static native String getConnectionField(String field);

	@JSBody(params = {}, script = "try { var vv = window.visualViewport; if (!vv) return 'undefined'; return vv.width + 'x' + vv.height + ' (scale=' + vv.scale + ', offset=' + vv.offsetLeft + ',' + vv.offsetTop + ')'; } catch(e) { return '<error>'; }")
	private static native String getVisualViewportSummary();

	@JSBody(params = {}, script = "try { var o = window.screen && window.screen.orientation; if (!o) return 'undefined'; return (o.type || 'unknown') + ' (' + o.angle + 'deg)'; } catch(e) { return '<error>'; }")
	private static native String getScreenOrientationSummary();

	@JSBody(params = {}, script = "try { return '' + (('ontouchstart' in window) || (window.navigator && (window.navigator.maxTouchPoints || 0) > 0)); } catch(e) { return '<error>'; }")
	private static native String getTouchSupport();

	@JSBody(params = {}, script = "try { if (!window.matchMedia) return 'undefined'; var p = window.matchMedia('(pointer: fine)').matches ? 'fine' : (window.matchMedia('(pointer: coarse)').matches ? 'coarse' : (window.matchMedia('(pointer: none)').matches ? 'none' : 'unknown')); var ap = window.matchMedia('(any-pointer: fine)').matches ? 'fine' : (window.matchMedia('(any-pointer: coarse)').matches ? 'coarse' : (window.matchMedia('(any-pointer: none)').matches ? 'none' : 'unknown')); return p + ' (any=' + ap + ')'; } catch(e) { return '<error>'; }")
	private static native String getPointerCapability();

	@JSBody(params = {}, script = "try { if (!window.matchMedia) return 'undefined'; var h = window.matchMedia('(hover: hover)').matches ? 'hover' : (window.matchMedia('(hover: none)').matches ? 'none' : 'unknown'); var ah = window.matchMedia('(any-hover: hover)').matches ? 'hover' : (window.matchMedia('(any-hover: none)').matches ? 'none' : 'unknown'); return h + ' (any=' + ah + ')'; } catch(e) { return '<error>'; }")
	private static native String getHoverCapability();

	@JSBody(params = {}, script = "try { if (!window.matchMedia) return 'undefined'; if (window.matchMedia('(color-gamut: rec2020)').matches) return 'rec2020'; if (window.matchMedia('(color-gamut: p3)').matches) return 'p3'; if (window.matchMedia('(color-gamut: srgb)').matches) return 'srgb'; return 'unknown'; } catch(e) { return '<error>'; }")
	private static native String getColorGamut();

	@JSBody(params = {}, script = "try { if (!window.matchMedia) return 'undefined'; if (window.matchMedia('(dynamic-range: high)').matches) return 'high'; if (window.matchMedia('(dynamic-range: standard)').matches) return 'standard'; return 'unknown'; } catch(e) { return '<error>'; }")
	private static native String getDynamicRange();

	@JSBody(params = {}, script = "try { if (!window.matchMedia) return 'undefined'; if (window.matchMedia('(prefers-color-scheme: dark)').matches) return 'dark'; if (window.matchMedia('(prefers-color-scheme: light)').matches) return 'light'; return 'no-preference'; } catch(e) { return '<error>'; }")
	private static native String getPrefersColorScheme();

	@JSBody(params = {}, script = "try { if (!window.matchMedia) return 'undefined'; return window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'reduce' : 'no-preference'; } catch(e) { return '<error>'; }")
	private static native String getPrefersReducedMotion();

	@JSBody(params = {}, script = "try { return '' + (window.top !== window.self); } catch(e) { return 'true (cross-origin)'; }")
	private static native String getInIframeStatus();

	@JSBody(params = {}, script = "try { return '' + (document ? document.visibilityState : 'undefined'); } catch(e) { return '<error>'; }")
	private static native String getDocumentVisibilityState();

	@JSBody(params = {}, script = "try { return (document && typeof document.hasFocus === 'function') ? ('' + document.hasFocus()) : 'undefined'; } catch(e) { return '<error>'; }")
	private static native String getDocumentHasFocus();

	@JSBody(params = {}, script = "try { return '' + !!(document && (document.fullscreenElement || document.webkitFullscreenElement || document.mozFullScreenElement)); } catch(e) { return '<error>'; }")
	private static native String getDocumentFullscreen();

	@JSBody(params = {}, script = "try { return '' + !!(document && (document.pointerLockElement || document.mozPointerLockElement || document.webkitPointerLockElement)); } catch(e) { return '<error>'; }")
	private static native String getDocumentPointerLocked();

	@JSBody(params = { "f" }, script = "try { var mem = window.performance && window.performance.memory; if (!mem || typeof mem[f] !== 'number') return 'Not exposed by this browser'; return (mem[f] / 1048576).toFixed(1) + ' MiB (' + mem[f] + ' bytes)'; } catch(e) { return '<error>'; }")
	private static native String getPerformanceMemoryField(String field);

	@JSBody(params = {}, script = "try { var ls = false; try { ls = !!window.localStorage; } catch(e) { ls = false; } return 'WebGL2=' + (typeof WebGL2RenderingContext !== 'undefined') + ', WebAssembly=' + (typeof WebAssembly === 'object') + ', SharedArrayBuffer=' + (typeof SharedArrayBuffer !== 'undefined') + ', IndexedDB=' + (typeof window.indexedDB !== 'undefined' && !!window.indexedDB) + ', LocalStorage=' + ls + ', WebRTC=' + (typeof window.RTCPeerConnection !== 'undefined') + ', AudioContext=' + (!!(window.AudioContext || window.webkitAudioContext)) + ', GamepadAPI=' + (!!(window.navigator && window.navigator.getGamepads)) + ', PointerLock=' + (!!(document && document.documentElement && document.documentElement.requestPointerLock)) + ', Worker=' + (typeof Worker !== 'undefined'); } catch(e) { return '<error>'; }")
	private static native String getBrowserFeaturesSummary();

	@JSBody(params = {}, script = "try { var nav = window.navigator || {}; var scr = window.screen || {}; var mem = window.performance && window.performance.memory; var heap = (mem && typeof mem.usedJSHeapSize === 'number') ? ((mem.usedJSHeapSize / 1048576).toFixed(1) + '/' + (mem.jsHeapSizeLimit / 1048576).toFixed(1) + ' MiB') : 'n/a'; var devMem = (typeof nav.deviceMemory !== 'undefined') ? (nav.deviceMemory + 'GiB') : 'undefined'; return 'cores=' + nav.hardwareConcurrency + ', deviceMemory=' + devMem + ', touchPoints=' + nav.maxTouchPoints + ', screen=' + scr.width + 'x' + scr.height + ', viewport=' + window.innerWidth + 'x' + window.innerHeight + '@' + window.devicePixelRatio + 'x, online=' + nav.onLine + ', secure=' + window.isSecureContext + ', webgl2=' + (typeof WebGL2RenderingContext !== 'undefined') + ', jsHeap=' + heap; } catch(e) { return '<error>'; }")
	private static native String getCompactDeviceDetailsJS();

	@JSBody(params = { "ctx" }, script = "try { return typeof WebGL2RenderingContext !== 'undefined' && ctx instanceof WebGL2RenderingContext; } catch(e) { return false; }")
	private static native boolean isWebGL2Context(WebGLRenderingContext ctx);

	@JSBody(params = { "ctx" }, script = "try { return !!(ctx && typeof ctx.isContextLost === 'function' && ctx.isContextLost()); } catch(e) { return false; }")
	private static native boolean isWebGLContextLost(WebGLRenderingContext ctx);

	@JSBody(params = { "ctx", "ext" }, script = "try { return !!(ctx && ctx.getExtension(ext)); } catch(e) { return false; }")
	private static native boolean hasWebGLExtension(WebGLRenderingContext ctx, String ext);

	@JSBody(params = { "ctx", "pname" }, script = "try { if (!ctx) return 'null'; var v = ctx.getParameter(pname); if (v === null || typeof v === 'undefined') return '' + v; if (typeof v.length === 'number' && typeof v !== 'string') { var a = []; for (var i = 0; i < v.length; i++) a.push(v[i]); return '[' + a.join(', ') + ']'; } return '' + v; } catch(e) { return '<error>'; }")
	private static native String getWebGLParamString(WebGLRenderingContext ctx, int pname);

	@JSBody(params = { "ctx" }, script = "try { if (!ctx || typeof ctx.getContextAttributes !== 'function') return 'undefined'; return JSON.stringify(ctx.getContextAttributes()); } catch(e) { return '<error>'; }")
	private static native String getWebGLContextAttributes(WebGLRenderingContext ctx);

	private static void addDebug(StringBuilder str, String var) {
		str.append("window.").append(var).append(" = ").append(getString(var)).append('\n');
	}

	private static void addDebugNav(StringBuilder str, String var) {
		str.append("window.navigator.").append(var).append(" = ").append(getStringNav(var)).append('\n');
	}

	private static void addDebugScreen(StringBuilder str, String var) {
		str.append("window.screen.").append(var).append(" = ").append(getStringScreen(var)).append('\n');
	}

	private static void addDebugLocation(StringBuilder str, String var) {
		str.append("window.location.").append(var).append(" = ").append(getStringLocation(var)).append('\n');
	}

	private static void addArray(StringBuilder str, String var) {
		str.append("window.").append(var).append(" = ").append(getArray(var)).append('\n');
	}

	@JSBody(params = { "v" }, script = "try { return (typeof window[v] !== \"undefined\") ? JSON.stringify(window[v]) : \"[\\\"<error>\\\"]\"; } catch(e) { return \"[\\\"<error>\\\"]\"; }")
	private static native String getArray(String var);

}
