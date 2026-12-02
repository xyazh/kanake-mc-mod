package com.xyazh.kanake.block.blocks.teleportation.render;

import com.xyazh.kanake.block.blocks.teleportation.TileTeleportation;
import com.xyazh.kanake.events.RenderEvent;
import com.xyazh.kanake.util.Vec3d;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

import javax.annotation.Nonnull;

@SideOnly(Side.CLIENT)
public class RenderTileTeleportation extends TileEntitySpecialRenderer<TileTeleportation> {

    public RenderTileTeleportation() {
        super();

    }

    public boolean isGlobalRenderer(@Nonnull TileTeleportation te) {
        return false;
    }

    public void renderSquare(TileTeleportation te, BufferBuilder bufferbuilder, float partialTicks, double x, double y, double z, double size, int color) {
        Vec3d offset = te.datumOffset(partialTicks);
        x += 0.5 + offset.x;
        y += 0.1 + offset.y;
        z += 0.5 + offset.z;
        double x1 = x - size / 2.0;
        double z1 = z - size / 2.0;
        double x2 = x + size / 2.0;
        double z2 = z + size / 2.0;
        double[] pointsY = {0,0,0,0,0,0,0,0,0};
        for(int i = 0; i < pointsY.length; i++){
            pointsY[i] = te.pointsY[i] + (te.lastPointY[i] - te.pointsY[i]) * partialTicks;
        }
        double[] vertices1 = {
                x1,y+pointsY[0],z2,
                x,y+pointsY[1],z2,
                x,y+pointsY[4],z,
                x1,y+pointsY[3],z
        };
        double[] texCoords1 = {
                0,0,
                0.5,0,
                0.5,0.5,
                0,0.5
        };
        double[] vertices2 = {
                x,y+pointsY[1],z2,
                x2,y+pointsY[2],z2,
                x2,y+pointsY[5],z,
                x,y+pointsY[4],z
        };
        double[] texCoords2 = {
                0.5,0,
                1,0,
                1,0.5,
                0.5,0.5
        };
        double[] vertices3 = {
                x1,y+pointsY[3],z,
                x,y+pointsY[4],z,
                x,y+pointsY[7],z1,
                x1,y+pointsY[6],z1
        };
        double[] texCoords3 = {
                0,0.5,
                0.5,0.5,
                0.5,1,
                0,1
        };
        double[] vertices4 = {
                x,y+pointsY[4],z,
                x2,y+pointsY[5],z,
                x2,y+pointsY[8],z1,
                x,y+pointsY[7],z1
        };
        double[] texCoords4 = {
                0.5,0.5,
                1,0.5,
                1,1,
                0.5,1
        };
        this.draw(vertices1, texCoords1, bufferbuilder, color);
        this.draw(vertices2, texCoords2, bufferbuilder, color);
        this.draw(vertices3, texCoords3, bufferbuilder, color);
        this.draw(vertices4, texCoords4, bufferbuilder, color);
    }

    protected void draw(double[] vertices, double[] texCoords, BufferBuilder bufferbuilder, int color) {
        for (int i = 0; i < 4; i++) {
            bufferbuilder.pos(vertices[i * 3], vertices[i * 3 + 1], vertices[i * 3 + 2])
                    .tex(texCoords[i * 2], texCoords[i * 2 + 1])
                    .color((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, (color >> 24) & 0xFF)
                    .endVertex();
        }
    }

    public void render(TileTeleportation te, BufferBuilder bufferbuilder, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        renderSquare(te, bufferbuilder, partialTicks, x, y, z, 2.0, 0xFFFFFFFF);
    }

    public void render(@Nonnull TileTeleportation te, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        // The normal teleportation array must be rendered into MAGIC_FBO so it
        // participates in the existing bloom pass. Keep color and alpha blends
        // separate: RGB is stored premultiplied, while coverage alpha must be
        // accumulated once instead of being squared by the alpha channel.
        RenderEvent.addPostRenderTask(te.getWorld(), () -> {
            int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
            GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
            GlStateManager.enableTexture2D();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableLighting();
            GlStateManager.disableAlpha();
            GlStateManager.disableFog();
            GlStateManager.enableDepth();
            GlStateManager.disableCull();
            GlStateManager.depthMask(true);
            GlStateManager.enableBlend();
            GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            this.bindTexture(TeleportationArrayTexture.getLocation());
            // The generated array has binary alpha; nearest sampling keeps the
            // edge exact and avoids re-introducing translucent edge pixels.
            GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D,
                    GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D,
                    GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);

            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder bufferbuilder = tessellator.getBuffer();
            bufferbuilder.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
            try {
                this.render(te, bufferbuilder, x, y, z, partialTicks, destroyStage, alpha);
            } finally {
                tessellator.draw();
            }

            GlStateManager.enableLighting();
            GlStateManager.enableCull();
            GlStateManager.setActiveTexture(activeTexture);
        });
    }
}
