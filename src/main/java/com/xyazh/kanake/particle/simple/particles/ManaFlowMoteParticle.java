package com.xyazh.kanake.particle.simple.particles;

import com.xyazh.kanake.particle.simple.SimpleParticle;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A tiny bright mote travelling from a transmitter to a receiver.
 *
 * <p>It is a {@link SimpleParticle}, so it is rendered into the offscreen magic
 * layer by {@code RenderEvent} and automatically receives bloom. The mote
 * fades in and out and is culled when the player moves far away.</p>
 */
@SideOnly(Side.CLIENT)
public class ManaFlowMoteParticle extends SimpleParticle {
    private static final double SPEED = 0.35D;
    private static final double MAX_DISTANCE_SQ = 256.0D * 256.0D;

    private final float baseScale;

    public ManaFlowMoteParticle(World worldIn, double x, double y, double z,
                                double targetX, double targetY, double targetZ,
                                int color, float scale) {
        super(worldIn, x, y, z, 0.0D, 0.0D, 0.0D);
        this.canCollide = false;
        this.disLight = true;
        this.baseScale = scale;
        this.particleScale = scale;
        this.alpha = 0.0F;

        double dx = targetX - x;
        double dy = targetY - y;
        double dz = targetZ - z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int life = Math.max(8, (int) Math.ceil(distance / SPEED));
        this.particleMaxAge = life;
        this.motionX = dx / life;
        this.motionY = dy / life;
        this.motionZ = dz / life;

        float red = ((color >> 16) & 0xFF) / 255.0F;
        float green = ((color >> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        this.setRBGColorF(Math.min(1.0F, red + 0.25F),
                Math.min(1.0F, green + 0.25F),
                Math.min(1.0F, blue + 0.25F));
    }

    @Override
    public void onUpdate() {
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        float progress = this.particleAge / (float) this.particleMaxAge;
        this.alpha = (float) (Math.sin(Math.PI * progress) * 0.9D);
        this.particleScale = this.baseScale * (0.75F + 0.25F * (1.0F - progress));

        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.move(this.motionX, this.motionY, this.motionZ);

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world != this.world || minecraft.player == null
                || minecraft.player.getDistanceSq(this.posX, this.posY, this.posZ)
                > MAX_DISTANCE_SQ) {
            this.setExpired();
        }
    }
}
