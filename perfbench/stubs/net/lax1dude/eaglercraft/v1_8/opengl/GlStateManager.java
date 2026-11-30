package net.lax1dude.eaglercraft.v1_8.opengl;

/**
 * Minimal JVM-side bench stub of GlStateManager. The real GlStateManager.java cannot compile under
 * ECJ without the TeaVM GL stack; the mesher benches only trigger texture-id bookkeeping through
 * TextureUtil's static initializers (DynamicTexture's constructor), never real GL state.
 *
 * Matrix methods are no-ops for the ViewFrustum benchmark; they permit construction of
 * RenderChunk without a graphics context and do not model GPU or matrix costs.
 */
public class GlStateManager {

    private static int nextTextureId = 1;
    private static int boundTexture = 0;
    private static final float[] IDENTITY = {
        1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1
    };

    public static final void pushMatrix() { }
    public static final void popMatrix() { }
    public static final void loadIdentity() { }
    public static final void translate(float x, float y, float z) { }
    public static final void scale(float x, float y, float z) { }
    public static final void multMatrix(float[] matrix) { }
    public static final void getFloat(int pname, float[] params) {
        System.arraycopy(IDENTITY, 0, params, 0, 16);
    }

    public static final int generateTexture() {
        return nextTextureId++;
    }

    public static final void deleteTexture(int texture) {
        // bookkeeping only in the bench environment
    }

    public static final void bindTexture(int texture) {
        boundTexture = texture;
    }

    public static final int getBoundTexture() {
        return boundTexture;
    }
}
