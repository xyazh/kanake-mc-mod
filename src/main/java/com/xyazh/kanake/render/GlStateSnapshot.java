package com.xyazh.kanake.render;

import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

/**
 * Captures and restores the OpenGL states that tile-entity renderers commonly
 * change. RenderItem assumes the entity render pass already enabled texturing,
 * alpha testing and depth testing; a TESR may run after another renderer that
 * disabled them, which made floating items disappear intermittently.
 */
public final class GlStateSnapshot {
    private final boolean texture2D;
    private final boolean alphaTest;
    private final boolean depthTest;
    private final boolean cullFace;
    private final boolean blend;
    private final boolean lighting;
    private final boolean fog;
    private final boolean depthMask;
    private final int alphaFunc;
    private final float alphaRef;

    private GlStateSnapshot() {
        this.texture2D = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        this.alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        this.depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        this.cullFace = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        this.blend = GL11.glIsEnabled(GL11.GL_BLEND);
        this.lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        this.fog = GL11.glIsEnabled(GL11.GL_FOG);
        this.depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        this.alphaFunc = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        this.alphaRef = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);
    }

    public static GlStateSnapshot capture() {
        return new GlStateSnapshot();
    }

    public void restore() {
        GlStateManager.depthMask(this.depthMask);
        if (this.texture2D) {
            GlStateManager.enableTexture2D();
        } else {
            GlStateManager.disableTexture2D();
        }
        if (this.alphaTest) {
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(this.alphaFunc, this.alphaRef);
        } else {
            GlStateManager.disableAlpha();
        }
        if (this.depthTest) {
            GlStateManager.enableDepth();
        } else {
            GlStateManager.disableDepth();
        }
        if (this.cullFace) {
            GlStateManager.enableCull();
        } else {
            GlStateManager.disableCull();
        }
        if (this.lighting) {
            GlStateManager.enableLighting();
        } else {
            GlStateManager.disableLighting();
        }
        if (this.fog) {
            GlStateManager.enableFog();
        } else {
            GlStateManager.disableFog();
        }
        if (this.blend) {
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(
                    GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE,
                    GlStateManager.DestFactor.ZERO);
        } else {
            GlStateManager.disableBlend();
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }
}