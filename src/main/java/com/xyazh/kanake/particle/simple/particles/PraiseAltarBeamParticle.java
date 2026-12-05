package com.xyazh.kanake.particle.simple.particles;

import com.xyazh.kanake.particle.simple.SimpleParticle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Heaven-to-altar summoning beam. SimpleParticle submits it into the magic
 * layer, where the project's bloom pass sees the bright colors.
 */
@SideOnly(Side.CLIENT)
public class PraiseAltarBeamParticle extends SimpleParticle {
    private final double topY;
    private final float width;
    private final float red;
    private final float green;
    private final float blue;

    public PraiseAltarBeamParticle(World worldIn, double x, double y, double z,
                                   double topY, float width,
                                   float red, float green, float blue, int life) {
        super(worldIn, x, y, z, 0.0D, 0.0D, 0.0D);
        this.canCollide = false;
        this.disLight = true;
        this.particleMaxAge = Math.max(12, life);
        this.topY = topY;
        this.width = width;
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = 0.0F;
    }

    @Override
    public void onUpdate() {
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        float progress = this.particleAge / (float) this.particleMaxAge;
        this.alpha = (float) (Math.sin(Math.PI * progress) * 0.85D);
    }

    @Override
    public void renderParticle(BufferBuilder buffer, Entity entityIn, float partialTicks,
                               float rotationX, float rotationZ, float rotationYZ,
                               float rotationXY, float rotationXZ) {
        float x = (float) (this.posX - interpPosX);
        float y = (float) (this.posY - interpPosY);
        float z = (float) (this.posZ - interpPosZ);
        float top = (float) (this.topY - interpPosY);
        if (top <= y) {
            return;
        }
        PraiseAltarLightParticle.drawColumn(buffer, x, y, z, top, this.width,
                this.red, this.green, this.blue, this.alpha);
    }
}
