package com.xyazh.kanake.block.blocks.plantaccelerator.render;

import com.xyazh.kanake.block.blocks.plantaccelerator.TilePlantAccelerator;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nonnull;

/**
 * Shows the accelerator's 200-mana tank and a green growth aura while it is
 * actually growing or harvesting a crop.
 */
@SideOnly(Side.CLIENT)
public class RenderTilePlantAccelerator
        extends TileEntitySpecialRenderer<TilePlantAccelerator> {
    private static final double FILL_X0 = 0.126D;
    private static final double FILL_X1 = 0.874D;
    private static final double FILL_Z0 = 0.126D;
    private static final double FILL_Z1 = 0.874D;
    private static final double FILL_Y0 = 0.125D;
    private static final double FILL_MAX_HEIGHT = 0.433D;

    @Override
    public void render(@Nonnull TilePlantAccelerator te, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) {
            return;
        }
        this.renderManaTank(te, x, y, z);
        if (te.isWorking()) {
            this.renderGrowthAura(te, x, y, z, partialTicks);
        }
    }

    private void renderManaTank(@Nonnull TilePlantAccelerator te,
                                double x, double y, double z) {
        double max = te.getMaxManaStored();
        if (max <= 0.0D || te.getManaStored() <= 0.0D) {
            return;
        }
        double ratio = Math.max(0.0D, Math.min(1.0D, te.getManaStored() / max));
        double y1 = y + FILL_Y0;
        double y2 = y1 + (FILL_MAX_HEIGHT - FILL_Y0) * ratio;
        double x1 = x + FILL_X0;
        double x2 = x + FILL_X1;
        double z1 = z + FILL_Z0;
        double z2 = z + FILL_Z1;

        GlStateManager.pushAttrib();
        try {
            GlStateManager.disableLighting();
            GlStateManager.disableTexture2D();
            GlStateManager.disableCull();
            GlStateManager.disableFog();
            GlStateManager.disableAlpha();
            GlStateManager.depthMask(true);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuffer();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            this.quad(buffer, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1,
                    0.72F, 0.18F, 1.0F, 0.58F);
            this.quad(buffer, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2,
                    0.72F, 0.18F, 1.0F, 0.58F);
            this.quad(buffer, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1,
                    0.72F, 0.18F, 1.0F, 0.58F);
            this.quad(buffer, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2,
                    0.72F, 0.18F, 1.0F, 0.58F);
            this.quad(buffer, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1,
                    0.72F, 0.18F, 1.0F, 0.58F);
            tessellator.draw();
        } finally {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popAttrib();
            this.syncGlState();
        }
    }

    private void renderGrowthAura(@Nonnull TilePlantAccelerator te,
                                  double x, double y, double z,
                                  float partialTicks) {
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean fog = GL11.glIsEnabled(GL11.GL_FOG);
        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int alphaFunc = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        float alphaRef = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);

        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);

        double time = te.getWorld().getTotalWorldTime() + partialTicks;
        float pulse = 0.68F + 0.32F * (float) Math.sin(time * 0.18D);
        double cx = x + 0.5D;
        double cz = z + 0.5D;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);

        double half = 0.030D;
        this.quad(buffer,
                cx - half, y + 0.50D, cz - half,
                cx - half, y + 1.38D, cz - half,
                cx + half, y + 1.38D, cz + half,
                cx + half, y + 0.50D, cz + half,
                0.35F, 0.95F, 0.30F, 0.09F * pulse);
        this.quad(buffer,
                cx - half, y + 0.50D, cz + half,
                cx - half, y + 1.38D, cz + half,
                cx + half, y + 1.38D, cz - half,
                cx + half, y + 0.50D, cz - half,
                0.35F, 0.95F, 0.30F, 0.09F * pulse);

        this.ring(buffer, cx, y + 1.02D, cz, 0.25D, 0.32D, 28,
                (float) (time * 0.04D), 0.45F, 1.0F, 0.35F, 0.50F * pulse);
        this.ring(buffer, cx, y + 1.14D, cz, 0.14D, 0.20D, 24,
                (float) (-time * 0.06D), 0.75F, 1.0F, 0.45F, 0.40F * pulse);
        tessellator.draw();

        GlStateManager.depthMask(depthMask);
        GlStateManager.tryBlendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        if (lighting) {
            GlStateManager.enableLighting();
        } else {
            GlStateManager.disableLighting();
        }
        if (texture) {
            GlStateManager.enableTexture2D();
        } else {
            GlStateManager.disableTexture2D();
        }
        if (cull) {
            GlStateManager.enableCull();
        } else {
            GlStateManager.disableCull();
        }
        if (blend) {
            GlStateManager.enableBlend();
        } else {
            GlStateManager.disableBlend();
        }
        if (alphaTest) {
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(alphaFunc, alphaRef);
        } else {
            GlStateManager.disableAlpha();
        }
        if (fog) {
            GlStateManager.enableFog();
        } else {
            GlStateManager.disableFog();
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void syncGlState() {
        GlStateManager.depthMask(true);
        GlStateManager.tryBlendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GlStateManager.enableFog();
        GlStateManager.enableLighting();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void ring(BufferBuilder buffer, double cx, double cy, double cz,
                      double inner, double outer, int segments, float phase,
                      float r, float g, float b, float a) {
        for (int i = 0; i < segments; ++i) {
            double angle0 = Math.PI * 2.0D * i / segments + phase;
            double angle1 = Math.PI * 2.0D * (i + 1) / segments + phase;
            double c0 = Math.cos(angle0);
            double s0 = Math.sin(angle0);
            double c1 = Math.cos(angle1);
            double s1 = Math.sin(angle1);
            this.quad(buffer,
                    cx + c0 * inner, cy, cz + s0 * inner,
                    cx + c0 * outer, cy, cz + s0 * outer,
                    cx + c1 * outer, cy, cz + s1 * outer,
                    cx + c1 * inner, cy, cz + s1 * inner,
                    r, g, b, a);
        }
    }

    private void quad(BufferBuilder buffer,
                      double x0, double y0, double z0,
                      double x1, double y1, double z1,
                      double x2, double y2, double z2,
                      double x3, double y3, double z3,
                      float r, float g, float b, float a) {
        buffer.pos(x0, y0, z0).color(r, g, b, a).endVertex();
        buffer.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        buffer.pos(x2, y2, z2).color(r, g, b, a).endVertex();
        buffer.pos(x3, y3, z3).color(r, g, b, a).endVertex();
    }
}
