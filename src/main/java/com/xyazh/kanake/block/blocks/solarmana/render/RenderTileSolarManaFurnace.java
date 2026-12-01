package com.xyazh.kanake.block.blocks.solarmana.render;

import com.xyazh.kanake.block.blocks.solarmana.TileSolarManaFurnace;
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
 * Client rendering for the solar focus furnace.
 *
 * <p>The lower glass tank is only four pixels high to match the small 200 mana
 * capacity, and its top is sealed by a glass lid around the central core. Its
 * magenta fill rises with the stored amount. While the furnace is actually
 * generating mana, a short golden focus beam and a glowing ring appear above the
 * top lens.</p>
 */
@SideOnly(Side.CLIENT)
public class RenderTileSolarManaFurnace extends TileEntitySpecialRenderer<TileSolarManaFurnace> {
    // The glass walls' inner faces are at 2/16 and 14/16. Inset by a tiny
    // amount so the liquid reaches the walls without z-fighting with them.
    private static final double FILL_X0 = 0.126D;
    private static final double FILL_X1 = 0.874D;
    private static final double FILL_Z0 = 0.126D;
    private static final double FILL_Z1 = 0.874D;
    private static final double FILL_Y0 = 0.125D;
    // Keep the full surface just below the glass lid at y=6px to avoid z-fighting.
    private static final double FILL_MAX_HEIGHT = 0.24D;

    @Override
    public void render(@Nonnull TileSolarManaFurnace te, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) {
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
        int shadeModel = GL11.glGetInteger(GL11.GL_SHADE_MODEL);

        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthMask(false);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        try {
            double ratio = te.getMaxManaStored() <= 0.0D ? 0.0D
                    : te.getDisplayedManaStored() / te.getMaxManaStored();
            ratio = Math.max(0.0D, Math.min(1.0D, ratio));
            if (te.shouldRenderManaFill()) {
                this.drawManaFill(buffer, x, y, z, ratio);
            }
            if (te.isWorking()) {
                double time = te.getWorld().getTotalWorldTime() + partialTicks;
                this.drawFocusEffect(buffer, x, y, z, time);
            }
        } finally {
            tessellator.draw();
        }

        GlStateManager.depthMask(depthMask);
        GlStateManager.shadeModel(shadeModel);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.alphaFunc(alphaFunc, alphaRef);
        if (alphaTest) {
            GlStateManager.enableAlpha();
        } else {
            GlStateManager.disableAlpha();
        }
        if (fog) {
            GlStateManager.enableFog();
        } else {
            GlStateManager.disableFog();
        }
        if (blend) {
            GlStateManager.enableBlend();
        } else {
            GlStateManager.disableBlend();
        }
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
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void drawManaFill(BufferBuilder buffer, double x, double y, double z, double ratio) {
        double x0 = x + FILL_X0;
        double x1 = x + FILL_X1;
        double z0 = z + FILL_Z0;
        double z1 = z + FILL_Z1;
        double y0 = y + FILL_Y0;
        double y1 = y0 + FILL_MAX_HEIGHT * ratio;
        float r = 0.72F;
        float g = 0.24F;
        float b = 1.0F;

        // Four sides of the small transparent tank.
        this.quad(buffer, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, r, g, b, 0.44F);
        this.quad(buffer, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, r, g, b, 0.44F);
        this.quad(buffer, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, r, g, b, 0.44F);
        this.quad(buffer, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, r, g, b, 0.44F);
        // Bright liquid surface.
        this.quad(buffer, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0.95F, 0.55F, 1.0F, 0.68F);
    }

    private void drawFocusEffect(BufferBuilder buffer, double x, double y, double z, double time) {
        float pulse = 0.14F + 0.08F * (float) (0.5D + 0.5D * Math.sin(time * 0.35D));
        float beamBottomAlpha = 0.72F
                + 0.10F * (float) (0.5D + 0.5D * Math.sin(time * 0.35D));
        double cx = x + 0.5D;
        double cz = z + 0.5D;
        // Short golden beam rising from the top lens. It is opaque at the lens
        // and fades to fully transparent at the top.
        this.drawLine(buffer, cx, y + 1.0D, cz, cx, y + 1.55D, cz, 0.055D,
                1.0F, 0.82F, 0.35F, beamBottomAlpha, 0.0F);
        // Glowing focus ring on the lens surface.
        this.drawRingXZ(buffer, cx, y + 1.002D, cz, 0.10D, 0.21D, 24,
                1.0F, 0.78F, 0.30F, pulse + 0.10F);
        this.drawRingXZ(buffer, cx, y + 1.004D, cz, 0.02D, 0.055D, 16,
                0.92F, 0.55F, 1.0F, pulse + 0.16F);
    }

    private void drawLine(BufferBuilder buffer,
                          double x0, double y0, double z0,
                          double x1, double y1, double z1,
                          double width, float r, float g, float b,
                          float a0, float a1) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-5D) {
            return;
        }
        dx /= length;
        dy /= length;
        dz /= length;
        double ux = 0.0D;
        double uy = 1.0D;
        double uz = 0.0D;
        if (Math.abs(dy) > 0.9D) {
            ux = 1.0D;
            uy = 0.0D;
            uz = 0.0D;
        }
        double px = dy * uz - dz * uy;
        double py = dz * ux - dx * uz;
        double pz = dx * uy - dy * ux;
        double pl = Math.sqrt(px * px + py * py + pz * pz);
        if (pl < 1.0E-5D) {
            return;
        }
        px = px / pl * width;
        py = py / pl * width;
        pz = pz / pl * width;
        double qx = dy * pz - dz * py;
        double qy = dz * px - dx * pz;
        double qz = dx * py - dy * px;
        double ql = Math.sqrt(qx * qx + qy * qy + qz * qz);
        if (ql < 1.0E-5D) {
            return;
        }
        qx = qx / ql * width;
        qy = qy / ql * width;
        qz = qz / ql * width;

        this.quadGradient(buffer,
                x0 + px, y0 + py, z0 + pz,
                x1 + px, y1 + py, z1 + pz,
                x1 - px, y1 - py, z1 - pz,
                x0 - px, y0 - py, z0 - pz,
                r, g, b, a0, a1);
        this.quadGradient(buffer,
                x0 + qx, y0 + qy, z0 + qz,
                x1 + qx, y1 + qy, z1 + qz,
                x1 - qx, y1 - qy, z1 - qz,
                x0 - qx, y0 - qy, z0 - qz,
                r, g, b, a0, a1);
    }

    private void drawRingXZ(BufferBuilder buffer,
                            double cx, double y, double cz,
                            double inner, double outer, int segments,
                            float r, float g, float b, float a) {
        for (int i = 0; i < segments; ++i) {
            double a0 = Math.PI * 2.0D * i / segments;
            double a1 = Math.PI * 2.0D * (i + 1) / segments;
            double c0 = Math.cos(a0);
            double s0 = Math.sin(a0);
            double c1 = Math.cos(a1);
            double s1 = Math.sin(a1);
            this.quad(buffer,
                    cx + c0 * inner, y, cz + s0 * inner,
                    cx + c0 * outer, y, cz + s0 * outer,
                    cx + c1 * outer, y, cz + s1 * outer,
                    cx + c1 * inner, y, cz + s1 * inner,
                    r, g, b, a);
        }
    }

    private void quad(BufferBuilder buffer,
                      double x0, double y0, double z0,
                      double x1, double y1, double z1,
                      double x2, double y2, double z2,
                      double x3, double y3, double z3,
                      float r, float g, float b, float a) {
        this.quadGradient(buffer,
                x0, y0, z0,
                x1, y1, z1,
                x2, y2, z2,
                x3, y3, z3,
                r, g, b, a, a);
    }

    private void quadGradient(BufferBuilder buffer,
                              double x0, double y0, double z0,
                              double x1, double y1, double z1,
                              double x2, double y2, double z2,
                              double x3, double y3, double z3,
                              float r, float g, float b,
                              float a0, float a1) {
        this.vertex(buffer, x0, y0, z0, r, g, b, a0);
        this.vertex(buffer, x1, y1, z1, r, g, b, a1);
        this.vertex(buffer, x2, y2, z2, r, g, b, a1);
        this.vertex(buffer, x3, y3, z3, r, g, b, a0);
    }

    private void vertex(BufferBuilder buffer, double x, double y, double z,
                        float r, float g, float b, float a) {
        buffer.pos(x, y, z).color(r, g, b, a).endVertex();
    }
}

