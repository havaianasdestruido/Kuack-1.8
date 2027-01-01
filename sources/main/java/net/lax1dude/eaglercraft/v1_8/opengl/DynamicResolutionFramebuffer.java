package net.lax1dude.eaglercraft.v1_8.opengl;

import net.lax1dude.eaglercraft.v1_8.internal.IFramebufferGL;
import net.lax1dude.eaglercraft.v1_8.internal.IRenderbufferGL;
import net.lax1dude.eaglercraft.v1_8.internal.buffer.ByteBuffer;

import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.*;
import static net.lax1dude.eaglercraft.v1_8.internal.PlatformOpenGL.*;

/**
 * Copyright (c) 2022-2026 lax1dude, ayunami2000, Kuack contributors. All Rights Reserved.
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

/**
 * Offscreen target for Bare Metal dynamic resolution: the world renders
 * here at a reduced internal scale (see
 * {@code net.lax1dude.eaglercraft.v1_8.DynamicResolution}) and
 * {@code EntityRenderer} upscales {@link #getTexture()} onto the native
 * canvas before the HUD is drawn at native resolution.
 *
 * <p>
 * Same lazy-allocation pattern as {@link GameOverlayFramebuffer} and
 * {@link EffectPipelineFXAA}: the framebuffer, colour texture and depth
 * renderbuffer are created once and only reallocated
 * ({@code TexImage2D}/{@code RenderbufferStorage} on the same objects)
 * when the requested size changes, so window resize, fullscreen toggles
 * and scale-step changes never leak GL objects. Nothing is allocated
 * while the toggle is OFF or the scale is 1.0, because the caller only
 * calls {@link #beginRender} for a reduced step; {@link #destroy} frees
 * everything when the toggle is turned OFF again.
 *
 * <p>
 * Differences from the overlay framebuffer, on purpose: the colour
 * texture is {@code GL_LINEAR} (it is upscaled, where the overlay is
 * composited 1:1 with {@code GL_NEAREST}) and the depth renderbuffer is
 * 24-bit like the default canvas, not the overlay's 16-bit, because the
 * world pass needs the depth precision. There is no stencil attachment,
 * matching the overlay/FXAA targets; the world pass does not use stencil.
 */
public class DynamicResolutionFramebuffer {

	private static final int _GL_FRAMEBUFFER = 0x8D40;
	private static final int _GL_RENDERBUFFER = 0x8D41;
	private static final int _GL_COLOR_ATTACHMENT0 = 0x8CE0;
	private static final int _GL_DEPTH_ATTACHMENT = 0x8D00;
	private static final int _GL_DEPTH_COMPONENT24 = 0x81A6;

	private int currentWidth = -1;
	private int currentHeight = -1;

	private IFramebufferGL framebuffer = null;
	private IRenderbufferGL depthBuffer = null;

	private int framebufferColor = -1;

	public void beginRender(int width, int height) {
		if (framebuffer == null) {
			framebuffer = _wglCreateFramebuffer();
			depthBuffer = _wglCreateRenderbuffer();
			framebufferColor = GlStateManager.generateTexture();
			_wglBindFramebuffer(_GL_FRAMEBUFFER, framebuffer);
			GlStateManager.bindTexture(framebufferColor);
			_wglTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
			_wglTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
			_wglTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
			_wglTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
			_wglFramebufferTexture2D(_GL_FRAMEBUFFER, _GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D,
					EaglercraftGPU.getNativeTexture(framebufferColor), 0);
			_wglBindRenderbuffer(_GL_RENDERBUFFER, depthBuffer);
			_wglFramebufferRenderbuffer(_GL_FRAMEBUFFER, _GL_DEPTH_ATTACHMENT, _GL_RENDERBUFFER, depthBuffer);
		}

		if (currentWidth != width || currentHeight != height) {
			currentWidth = width;
			currentHeight = height;
			GlStateManager.bindTexture(framebufferColor);
			_wglTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE,
					(ByteBuffer) null);
			_wglBindRenderbuffer(_GL_RENDERBUFFER, depthBuffer);
			_wglRenderbufferStorage(_GL_RENDERBUFFER, _GL_DEPTH_COMPONENT24, width, height);
		}

		_wglBindFramebuffer(_GL_FRAMEBUFFER, framebuffer);
	}

	/** Unbind back to the default canvas framebuffer. */
	public void endRender() {
		_wglBindFramebuffer(_GL_FRAMEBUFFER, null);
	}

	public int getTexture() {
		return framebufferColor;
	}

	public boolean isAllocated() {
		return framebuffer != null;
	}

	public void destroy() {
		if (framebuffer != null) {
			_wglDeleteFramebuffer(framebuffer);
			_wglDeleteRenderbuffer(depthBuffer);
			GlStateManager.deleteTexture(framebufferColor);
			framebuffer = null;
			depthBuffer = null;
			framebufferColor = -1;
			currentWidth = -1;
			currentHeight = -1;
			_wglBindFramebuffer(_GL_FRAMEBUFFER, null);
		}
	}

}
