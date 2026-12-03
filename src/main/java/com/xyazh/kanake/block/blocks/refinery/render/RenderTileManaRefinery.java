package com.xyazh.kanake.block.blocks.refinery.render;

import com.xyazh.kanake.block.blocks.refinery.TileManaRefinery;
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
import org.lwjgl.opengl.GL11;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Shows the refinery's single input and its output stacks floating above the
 * machine, using the same world-item rendering style as the pedestal.
 */
@SideOnly(Side.CLIENT)
public class RenderTileManaRefinery extends TileEntitySpecialRenderer<TileManaRefinery> {
    @Override
    public void render(@Nonnull TileManaRefinery te, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) {
            return;
        }
        List<ItemStack> items = te.getDisplayItems();
        this.renderManaTank(te, x, y, z);
        this.renderWorkingEffect(te, x, y, z, partialTicks);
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
                // The input is centered above the refinery.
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
     * The refinery uses the same five-pixel glass tank as the mana stove.
     * Its magenta liquid surface tracks the internal 200-mana buffer.
     */
    private void renderManaTank(@Nonnull TileManaRefinery te, double x, double y, double z) {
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
        this.quad(buffer, x0, y0, z0, x1, y1, z1, x2, y2, z2,
                x3, y3, z3, 0.72F, 0.18F, 1.0F, 0.58F);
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

    /**
     * Working effect: two counter-rotating rings, a faint vertical column and
     * orbiting sparks around the item being analyzed. Rendering is kept in
     * the TESR so no server-side particles or extra sync are required.
     */
    private void renderWorkingEffect(@Nonnull TileManaRefinery te,
                                     double x, double y, double z,
                                     float partialTicks) {
        if (!te.isWorking() || te.getWorld() == null) {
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

        double time = te.getWorld().getTotalWorldTime() + partialTicks;
        double cx = x + 0.5D;
        double cz = z + 0.5D;
        float pulse = 0.72F + 0.28F * (float) Math.sin(time * 0.16D);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);

        double half = 0.028D;
        this.quad(buffer,
                cx - half, y + 0.55D, cz - half,
                cx - half, y + 1.42D, cz - half,
                cx + half, y + 1.42D, cz + half,
                cx + half, y + 0.55D, cz + half,
                0.55F, 0.20F, 1.0F, 0.085F);
        this.quad(buffer,
                cx - half, y + 0.55D, cz + half,
                cx - half, y + 1.42D, cz + half,
                cx + half, y + 1.42D, cz - half,
                cx + half, y + 0.55D, cz - half,
                0.55F, 0.20F, 1.0F, 0.085F);

        this.ring(buffer, cx, y + 1.10D, cz, 0.285D, 0.350D, 36,
                (float) (time * 0.035D), 0.86F, 0.20F, 1.0F,
                0.46F * pulse, true);
        this.ring(buffer, cx, y + 1.18D, cz, 0.175D, 0.225D, 28,
                (float) (-time * 0.055D), 0.30F, 0.85F, 1.0F,
                0.40F * pulse, false);

        for (int i = 0; i < 6; ++i) {
            double angle = time * 0.045D + Math.PI * 2.0D * i / 6.0D;
            double sx = cx + Math.cos(angle) * 0.315D;
            double sz = cz + Math.sin(angle) * 0.315D;
            double yy = y + 1.08D + 0.045D
                    * Math.sin(time * 0.12D + i * 1.7D);
            double size = 0.018D;
            this.quad(buffer,
                    sx - size, yy, sz - size,
                    sx - size, yy + size * 2.0D, sz - size,
                    sx + size, yy + size * 2.0D, sz + size,
                    sx + size, yy, sz + size,
                    1.0F, 0.72F, 1.0F, 0.75F * pulse);
        }
        tessellator.draw();

        this.restoreEffectState(lighting, texture, cull, blend, alphaTest,
                fog, depthMask, alphaFunc, alphaRef);
    }

    private void restoreEffectState(boolean lighting, boolean texture,
                                    boolean cull, boolean blend,
                                    boolean alphaTest, boolean fog,
                                    boolean depthMask, int alphaFunc,
                                    float alphaRef) {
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

    private void ring(BufferBuilder buffer, double cx, double cy, double cz,
                      double inner, double outer, int segments, float phase,
                      float r, float g, float b, float a, boolean dashed) {
        for (int i = 0; i < segments; ++i) {
            if (dashed && (i + (int) phase) % 5 == 0) {
                continue;
            }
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
}
