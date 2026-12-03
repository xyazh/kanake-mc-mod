package com.xyazh.kanake.block.blocks.manatable.render;

import com.xyazh.kanake.block.blocks.manatable.TileTableCoreMono;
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
 * Shows the pedestal core's 2000-mana buffer as the same magenta liquid used by
 * the other mana machines. The liquid is drawn inside the glass shell of the
 * core model and its surface follows the stored amount.
 */
@SideOnly(Side.CLIENT)
public class RenderTileTableCoreMono extends TileEntitySpecialRenderer<TileTableCoreMono> {
    // Inner faces of the core's pure_glass shell are at 3.429/16 and 12.571/16.
    private static final double FILL_X0 = 0.225D;
    private static final double FILL_X1 = 0.775D;
    private static final double FILL_Z0 = 0.225D;
    private static final double FILL_Z1 = 0.775D;
    private static final double FILL_Y0 = 0.225D;
    // Keep the full surface below the glass lid at 10.286/16.
    private static final double FILL_MAX_HEIGHT = 0.632D;

    @Override
    public void render(@Nonnull TileTableCoreMono te, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) {
            return;
        }
        double max = te.getMaxManaStored();
        double mana = te.getManaStored();
        if (max <= 0.0D || mana <= 0.0D) {
            return;
        }

        double ratio = Math.max(0.0D, Math.min(1.0D, mana / max));
        double y1 = y + FILL_Y0;
        double y2 = y1 + (FILL_MAX_HEIGHT - FILL_Y0) * ratio;
        if (y2 <= y1) {
            return;
        }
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
            this.quad(buffer, x1, y1, z1, x1, y2, z1,
                    x2, y2, z1, x2, y1, z1);
            this.quad(buffer, x1, y1, z2, x2, y1, z2,
                    x2, y2, z2, x1, y2, z2);
            this.quad(buffer, x1, y1, z1, x1, y1, z2,
                    x1, y2, z2, x1, y2, z1);
            this.quad(buffer, x2, y1, z1, x2, y2, z1,
                    x2, y2, z2, x2, y1, z2);
            this.quad(buffer, x1, y2, z1, x1, y2, z2,
                    x2, y2, z2, x2, y2, z1);
            tessellator.draw();
        } finally {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popAttrib();
            this.syncGlState();
        }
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

    private void quad(BufferBuilder buffer,
                      double x0, double y0, double z0,
                      double x1, double y1, double z1,
                      double x2, double y2, double z2,
                      double x3, double y3, double z3) {
        buffer.pos(x0, y0, z0).color(0.72F, 0.18F, 1.0F, 0.58F).endVertex();
        buffer.pos(x1, y1, z1).color(0.72F, 0.18F, 1.0F, 0.58F).endVertex();
        buffer.pos(x2, y2, z2).color(0.72F, 0.18F, 1.0F, 0.58F).endVertex();
        buffer.pos(x3, y3, z3).color(0.72F, 0.18F, 1.0F, 0.58F).endVertex();
    }
}
