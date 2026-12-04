package com.xyazh.kanake.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureMap;

/**
 * Establishes the same item-rendering state that the working entity renderer
 * (RenderForeverItem) inherits from the entity pass. TESRs have no such
 * guarantee, so every machine that draws floating items uses this helper.
 */
public final class MachineItemRenderHelper {
    private MachineItemRenderHelper() {
    }

    public static GlStateSnapshot beginItemRender(int packedLight) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        // The entity render pass sets the lightmap for the entity position.
        // A TESR may inherit whatever lightmap the last block render used, so
        // set it explicitly to the machine's own brightness.
        OpenGlHelper.setLightmapTextureCoords(
                OpenGlHelper.lightmapTexUnit,
                packedLight % 65536,
                packedLight / 65536);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.enableRescaleNormal();
        // RenderItem.renderItem(ItemStack, IBakedModel) does not bind the
        // block atlas; RenderForeverItem binds it explicitly before rendering.
        Minecraft.getMinecraft().getTextureManager()
                .bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        ITextureObject texture = Minecraft.getMinecraft().getTextureManager()
                .getTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        if (texture != null) {
            texture.setBlurMipmap(false, false);
        }
        RenderHelper.enableStandardItemLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        return state;
    }

    public static void endItemRender(GlStateSnapshot state) {
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
        ITextureObject texture = Minecraft.getMinecraft().getTextureManager()
                .getTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        if (texture != null) {
            texture.restoreLastBlurMipmap();
        }
        state.restore();
    }
}