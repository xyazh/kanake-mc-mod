package com.xyazh.kanake.block.blocks.manaconverter.render;

import com.xyazh.kanake.block.blocks.manaconverter.TileManaConverter;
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
 * Client-side display for the mana converter: a magenta mana tank and a cyan
 * energy halo around the central core. The halo brightness follows the FE
 * buffer, so the machine gives immediate feedback when it is powered.
 */
@SideOnly(Side.CLIENT)
public class RenderTileManaConverter extends TileEntitySpecialRenderer<TileManaConverter> {
    private static final double FILL_X0 = 0.126D;
    private static final double FILL_X1 = 0.874D;
    private static final double FILL_Z0 = 0.126D;
    private static final double FILL_Z1 = 0.874D;
    private static final double FILL_Y0 = 0.125D;
    private static final double FILL_MAX_HEIGHT = 0.433D;

    @Override
    public void render(@Nonnull TileManaConverter te, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) {
            return;
        }

        double maxMana = te.getMaxManaStored();
        double mana = te.getManaStored();
        int maxEnergy = te.getMaxEnergyStored();
        int energy = te.getEnergyStored();
        boolean drawMana = maxMana > 0.0D && mana > 0.0D;
        boolean drawEnergy = maxEnergy > 0 && energy > 0;
        if (!drawMana && !drawEnergy) {
            return;
        }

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
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        if (drawMana) {
            this.drawManaTank(buffer, x, y, z, mana / maxMana);
        }
        if (drawEnergy) {
            this.drawEnergyHalo(buffer, te, x, y, z, partialTicks,
                    (float) energy / (float) maxEnergy);
        }
        tessellator.draw();

        this.restoreState(lighting, texture, cull, blend, alphaTest, fog,
                depthMask, alphaFunc, alphaRef);
    }

    private void drawManaTank(BufferBuilder buffer, double x, double y, double z,
                              double ratio) {
        ratio = Math.max(0.0D, Math.min(1.0D, ratio));
        double y1 = y + FILL_Y0;
        double y2 = y1 + (FILL_MAX_HEIGHT - FILL_Y0) * ratio;
        double x1 = x + FILL_X0;
        double x2 = x + FILL_X1;
        double z1 = z + FILL_Z0;
        double z2 = z + FILL_Z1;
        this.quad(buffer, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);
        this.quad(buffer, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        this.quad(buffer, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        this.quad(buffer, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);
        this.quad(buffer, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1);
    }

    private void drawEnergyHalo(BufferBuilder buffer, TileManaConverter te,
                                double x, double y, double z, float partialTicks,
                                float ratio) {
        ratio = Math.max(0.0F, Math.min(1.0F, ratio));
        float pulse = 1.0F;
        if (te.isWorking()) {
            pulse = 0.78F + 0.22F * (float) Math.sin(
                    (te.getWorld().getTotalWorldTime() + partialTicks) * 0.35D);
        }
        float alpha = (0.16F + 0.38F * ratio) * pulse;
        double cx = x + 0.5D;
        double cz = z + 0.5D;
        this.ring(buffer, cx, y + 0.62D, cz, 0.385D, 0.435D, 24,
                0.30F, 0.78F, 1.0F, alpha);
        this.ring(buffer, cx, y + 0.78D, cz, 0.400D, 0.420D, 24,
                0.55F, 0.92F, 1.0F, alpha * 0.72F);
    }

    private void restoreState(boolean lighting, boolean texture, boolean cull,
                              boolean blend, boolean alphaTest, boolean fog,
                              boolean depthMask, int alphaFunc, float alphaRef) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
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
    }

    private void ring(BufferBuilder buffer, double cx, double cy, double cz,
                      double inner, double outer, int segments,
                      float r, float g, float b, float a) {
        for (int i = 0; i < segments; ++i) {
            double angle0 = Math.PI * 2.0D * i / segments;
            double angle1 = Math.PI * 2.0D * (i + 1) / segments;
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
                      double x3, double y3, double z3) {
        this.quad(buffer, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3,
                0.72F, 0.18F, 1.0F, 0.58F);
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
