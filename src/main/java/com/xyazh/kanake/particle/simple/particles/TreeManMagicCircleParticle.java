package com.xyazh.kanake.particle.simple.particles;

import com.xyazh.kanake.entity.EntityTreeMan;
import com.xyazh.kanake.particle.simple.SimpleParticle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Green rune circle under an angry tree man. It follows the entity and is a
 * SimpleParticle, so the magic framebuffer's bloom pass picks it up.
 */
@SideOnly(Side.CLIENT)
public class TreeManMagicCircleParticle extends SimpleParticle {
    private final int treeEntityId;

    public TreeManMagicCircleParticle(World worldIn, EntityTreeMan tree) {
        super(worldIn, tree.posX, tree.posY + 0.035D, tree.posZ, 0.0D, 0.0D, 0.0D);
        this.treeEntityId = tree.getEntityId();
        this.canCollide = false;
        this.disLight = true;
        this.particleMaxAge = 220;
        this.alpha = 0.0F;
    }

    @Override
    public void onUpdate() {
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        Entity entity = this.world.getEntityByID(this.treeEntityId);
        if (!(entity instanceof EntityTreeMan) || entity.isDead
                || !((EntityTreeMan) entity).isAngry()) {
            this.setExpired();
            return;
        }
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.setPosition(entity.posX, entity.posY + 0.035D, entity.posZ);
        float progress = this.particleAge / (float) this.particleMaxAge;
        this.alpha = (float) (Math.min(1.0D, this.particleAge / 8.0D)
                * Math.min(1.0D, (1.0D - progress) * 8.0D));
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
        float rotation = this.particleAge * 0.035F;

        drawHorizontalRing(buffer, x, y, z, 0.72D, 0.022D, rotation, 0.38F, 1.0F, 0.42F, this.alpha, 48);
        drawHorizontalRing(buffer, x, y, z, 0.94D, 0.018D, -rotation * 0.8F, 0.20F, 0.85F, 0.35F, this.alpha * 0.85F, 48);
        for (int i = 0; i < 12; ++i) {
            double angle = rotation + i * Math.PI / 6.0D;
            double inner = 0.30D;
            double outer = 0.88D;
            drawSpoke(buffer, x, y, z, angle, inner, outer, 0.012D,
                    0.35F, 0.95F, 0.4F, this.alpha * 0.8F);
        }
    }

    static void drawHorizontalRing(BufferBuilder buffer, double x, double y, double z,
                                   double radius, double width, double rotation,
                                   float red, float green, float blue, float alpha,
                                   int segments) {
        for (int i = 0; i < segments; ++i) {
            double angle0 = rotation + i * Math.PI * 2.0D / segments;
            double angle1 = rotation + (i + 1) * Math.PI * 2.0D / segments;
            double cos0 = Math.cos(angle0);
            double sin0 = Math.sin(angle0);
            double cos1 = Math.cos(angle1);
            double sin1 = Math.sin(angle1);
            double x0 = x + cos0 * (radius - width);
            double z0 = z + sin0 * (radius - width);
            double x1 = x + cos0 * (radius + width);
            double z1 = z + sin0 * (radius + width);
            double x2 = x + cos1 * (radius + width);
            double z2 = z + sin1 * (radius + width);
            double x3 = x + cos1 * (radius - width);
            double z3 = z + sin1 * (radius - width);
            quad(buffer, x0, y, z0, x1, y, z1, x2, y, z2, x3, y, z3,
                    red, green, blue, alpha);
        }
    }

    static void drawSpoke(BufferBuilder buffer, double x, double y, double z,
                          double angle, double inner, double outer, double width,
                          float red, float green, float blue, float alpha) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double nx = -sin * width;
        double nz = cos * width;
        quad(buffer,
                x + cos * inner - nx, y, z + sin * inner - nz,
                x + cos * inner + nx, y, z + sin * inner + nz,
                x + cos * outer + nx, y, z + sin * outer + nz,
                x + cos * outer - nx, y, z + sin * outer - nz,
                red, green, blue, alpha);
    }

    static void quad(BufferBuilder buffer,
                     double x0, double y0, double z0,
                     double x1, double y1, double z1,
                     double x2, double y2, double z2,
                     double x3, double y3, double z3,
                     float red, float green, float blue, float alpha) {
        buffer.pos(x0, y0, z0).tex(0.0D, 0.0D).color(red, green, blue, alpha)
                .lightmap(FULLBRIGHT_LIGHT_X, FULLBRIGHT_LIGHT_Y).endVertex();
        buffer.pos(x1, y1, z1).tex(0.0D, 0.0D).color(red, green, blue, alpha)
                .lightmap(FULLBRIGHT_LIGHT_X, FULLBRIGHT_LIGHT_Y).endVertex();
        buffer.pos(x2, y2, z2).tex(0.0D, 0.0D).color(red, green, blue, alpha)
                .lightmap(FULLBRIGHT_LIGHT_X, FULLBRIGHT_LIGHT_Y).endVertex();
        buffer.pos(x3, y3, z3).tex(0.0D, 0.0D).color(red, green, blue, alpha)
                .lightmap(FULLBRIGHT_LIGHT_X, FULLBRIGHT_LIGHT_Y).endVertex();
    }
}
