package com.xyazh.kanake.particle.simple.particles;

import com.xyazh.kanake.particle.simple.SimpleParticle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Thin upward-moving light/magic line used by the praise altar. It is a
 * SimpleParticle, so the existing magic framebuffer/bloom pass renders it.
 */
@SideOnly(Side.CLIENT)
public class PraiseAltarLightParticle extends SimpleParticle {
    private final float red;
    private final float green;
    private final float blue;
    private final float width;
    private final double lineHeight;
    private final double rise;

    public PraiseAltarLightParticle(World worldIn, double x, double y, double z,
                                    double lineHeight, double rise,
                                    float red, float green, float blue,
                                    float width, int life) {
        super(worldIn, x, y, z, 0.0D, 0.0D, 0.0D);
        this.canCollide = false;
        this.disLight = true;
        this.particleMaxAge = Math.max(8, life);
        this.lineHeight = lineHeight;
        this.rise = rise;
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.width = width;
        this.alpha = 0.0F;
    }

    @Override
    public void onUpdate() {
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.posY += this.rise;
        this.alpha = (float) (Math.sin(Math.PI
                * this.particleAge / this.particleMaxAge) * 0.9D);
    }

    @Override
    public void renderParticle(BufferBuilder buffer, Entity entityIn, float partialTicks,
                               float rotationX, float rotationZ, float rotationYZ,
                               float rotationXY, float rotationXZ) {
        float x = (float) (this.prevPosX + (this.posX - this.prevPosX) * partialTicks
                - interpPosX);
        float y = (float) (this.prevPosY + (this.posY - this.prevPosY) * partialTicks
                - interpPosY);
        float z = (float) (this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks
                - interpPosZ);
        drawColumn(buffer, x, y, z, y + this.lineHeight, this.width,
                this.red, this.green, this.blue, this.alpha);
    }

    static void drawColumn(BufferBuilder buffer, double x, double y0, double z,
                           double y1, float width, float red, float green,
                           float blue, float alpha) {
        double x0 = x - width;
        double x1 = x + width;
        double z0 = z - width;
        double z1 = z + width;
        quad(buffer, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0,
                red, green, blue, alpha);
        quad(buffer, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1,
                red, green, blue, alpha);
        quad(buffer, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0,
                red, green, blue, alpha);
        quad(buffer, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1,
                red, green, blue, alpha);
    }

    private static void quad(BufferBuilder buffer,
                             double x0, double y0, double z0,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             double x3, double y3, double z3,
                             float red, float green, float blue, float alpha) {
        buffer.pos(x0, y0, z0).tex(0.0D, 0.0D)
                .color(red, green, blue, alpha)
                .lightmap(FULLBRIGHT_LIGHT_X, FULLBRIGHT_LIGHT_Y).endVertex();
        buffer.pos(x1, y1, z1).tex(0.0D, 0.0D)
                .color(red, green, blue, alpha)
                .lightmap(FULLBRIGHT_LIGHT_X, FULLBRIGHT_LIGHT_Y).endVertex();
        buffer.pos(x2, y2, z2).tex(0.0D, 0.0D)
                .color(red, green, blue, alpha)
                .lightmap(FULLBRIGHT_LIGHT_X, FULLBRIGHT_LIGHT_Y).endVertex();
        buffer.pos(x3, y3, z3).tex(0.0D, 0.0D)
                .color(red, green, blue, alpha)
                .lightmap(FULLBRIGHT_LIGHT_X, FULLBRIGHT_LIGHT_Y).endVertex();
    }
}
