package com.xyazh.kanake.particle.simple.particles;

import com.xyazh.kanake.entity.EntityNatureHalo;
import com.xyazh.kanake.particle.simple.SimpleParticle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Green source ring around the tracking nature halo. It follows the halo
 * entity and is rendered through the bloom-enabled magic particle layer.
 */
@SideOnly(Side.CLIENT)
public class NatureHaloParticle extends SimpleParticle {
    private final int haloEntityId;

    public NatureHaloParticle(World worldIn, EntityNatureHalo halo) {
        super(worldIn, halo.posX, halo.posY, halo.posZ, 0.0D, 0.0D, 0.0D);
        this.haloEntityId = halo.getEntityId();
        this.canCollide = false;
        this.disLight = true;
        this.particleMaxAge = 120;
        this.alpha = 0.0F;
    }

    @Override
    public void onUpdate() {
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        Entity entity = this.world.getEntityByID(this.haloEntityId);
        if (!(entity instanceof EntityNatureHalo) || entity.isDead) {
            this.setExpired();
            return;
        }
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.setPosition(entity.posX, entity.posY, entity.posZ);
        float progress = this.particleAge / (float) this.particleMaxAge;
        this.alpha = (float) (Math.min(1.0D, this.particleAge / 4.0D)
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
        float rotation = this.particleAge * 0.08F;

        TreeManMagicCircleParticle.drawHorizontalRing(buffer, x, y, z,
                0.62D, 0.025D, rotation, 0.25F, 1.0F, 0.45F, this.alpha, 32);
        drawVerticalRing(buffer, x, y, z, 0.56D, 0.022D, rotation,
                0.3F, 1.0F, 0.5F, this.alpha * 0.9F, 32);
        drawVerticalRing(buffer, x, y, z, 0.56D, 0.022D, rotation + Math.PI / 2.0D,
                0.3F, 1.0F, 0.5F, this.alpha * 0.9F, 32);
    }

    private static void drawVerticalRing(BufferBuilder buffer, double x, double y, double z,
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
            double y0 = y + sin0 * (radius - width);
            double x1 = x + cos0 * (radius + width);
            double y1 = y + sin0 * (radius + width);
            double x2 = x + cos1 * (radius + width);
            double y2 = y + sin1 * (radius + width);
            double x3 = x + cos1 * (radius - width);
            double y3 = y + sin1 * (radius - width);
            TreeManMagicCircleParticle.quad(buffer,
                    x0, y0, z, x1, y1, z, x2, y2, z, x3, y3, z,
                    red, green, blue, alpha);
            TreeManMagicCircleParticle.quad(buffer,
                    x, y0, z + (x0 - x), x, y1, z + (x1 - x),
                    x, y2, z + (x2 - x), x, y3, z + (x3 - x),
                    red, green, blue, alpha);
        }
    }
}
