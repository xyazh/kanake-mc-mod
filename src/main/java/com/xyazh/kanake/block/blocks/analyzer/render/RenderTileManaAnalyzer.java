package com.xyazh.kanake.block.blocks.analyzer.render;

import com.xyazh.kanake.block.blocks.analyzer.TileManaAnalyzer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Shows the analyzer's single input and its output stacks floating above the
 * machine, using the same world-item rendering style as the pedestal.
 */
@SideOnly(Side.CLIENT)
public class RenderTileManaAnalyzer extends TileEntitySpecialRenderer<TileManaAnalyzer> {
    @Override
    public void render(@Nonnull TileManaAnalyzer te, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) {
            return;
        }
        List<ItemStack> items = te.getDisplayItems();
        this.renderManaTank(te, x, y, z);
        if (items.isEmpty()) {
            return;
        }

        RenderItem itemRenderer = Minecraft.getMinecraft().getRenderItem();
        double time = te.getWorld().getTotalWorldTime() + partialTicks;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5D, y + 1.04D, z + 0.5D);
        GlStateManager.enableRescaleNormal();
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        for (int index = 0; index < items.size(); ++index) {
            ItemStack stack = items.get(index);
            GlStateManager.pushMatrix();
            if (index == 0) {
                // The input is centered above the analyzer.
                GlStateManager.translate(0.0D, 0.08D, 0.0D);
                GlStateManager.rotate((float) (time * 1.4D), 0.0F, 1.0F, 0.0F);
                GlStateManager.scale(0.72F, 0.72F, 0.72F);
            } else {
                double angle = Math.PI * 2.0D * (index - 1) / Math.max(1, items.size() - 1)
                        + time * 0.018D;
                double radius = 0.30D;
                GlStateManager.translate(Math.cos(angle) * radius, 0.02D,
                        Math.sin(angle) * radius);
                GlStateManager.rotate((float) (time * 1.1D + index * 28.0D),
                        0.0F, 1.0F, 0.0F);
                GlStateManager.scale(0.58F, 0.58F, 0.58F);
            }

            IBakedModel model = itemRenderer.getItemModelWithOverrides(
                    stack, te.getWorld(), null);
            model = ForgeHooksClient.handleCameraTransforms(
                    model, ItemCameraTransforms.TransformType.GROUND, false);
            itemRenderer.renderItem(stack, model);
            GlStateManager.popMatrix();
        }

        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableBlend();
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    /**
     * The analyzer uses the same five-pixel glass tank as the mana stove.
     * Its magenta liquid surface tracks the internal 200-mana buffer.
     */
    private void renderManaTank(@Nonnull TileManaAnalyzer te, double x, double y, double z) {
        double max = te.getMaxManaStored();
        if (max <= 0.0D || te.getManaStored() <= 0.0D) {
            return;
        }
        double ratio = Math.max(0.0D, Math.min(1.0D, te.getManaStored() / max));
        double x1 = x + 0.125D;
        double x2 = x + 0.875D;
        double z1 = z + 0.125D;
        double z2 = z + 0.875D;
        double y1 = y + 0.125D;
        // Keep the full liquid surface just below the gold tank rim at 7px.
        double y2 = y1 + (0.433D - 0.125D) * ratio;

        GlStateManager.disableFog();
        GlStateManager.disableCull();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableAlpha();
        GlStateManager.depthMask(true);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_COLOR);
        this.quad(buffer, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);
        this.quad(buffer, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        this.quad(buffer, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        this.quad(buffer, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);
        this.quad(buffer, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1);
        tessellator.draw();

        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GlStateManager.enableFog();
        GlStateManager.enableLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void quad(BufferBuilder buffer, double x0, double y0, double z0,
                      double x1, double y1, double z1, double x2, double y2, double z2,
                      double x3, double y3, double z3) {
        float r = 0.72F;
        float g = 0.18F;
        float b = 1.0F;
        float a = 0.58F;
        buffer.pos(x0, y0, z0).color(r, g, b, a).endVertex();
        buffer.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        buffer.pos(x2, y2, z2).color(r, g, b, a).endVertex();
        buffer.pos(x3, y3, z3).color(r, g, b, a).endVertex();
    }
}
