package com.xyazh.kanake.entity;

import com.xyazh.kanake.Kanake;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;

import javax.annotation.Nonnull;

/**
 * A green nature halo tracking the tree man's target. The server moves the
 * halo towards the target and applies the magic damage/knockback/heal; the
 * client only renders the green ring through a SimpleParticle so it receives
 * the existing magic bloom pass.
 */
public class EntityNatureHalo extends Entity {
    private int ownerId = -1;
    private int targetId = -1;
    private int life = 140;
    private boolean clientParticleSpawned;

    public EntityNatureHalo(World worldIn) {
        super(worldIn);
        this.setSize(0.45F, 0.45F);
        this.noClip = true;
    }

    public EntityNatureHalo(World worldIn, EntityLivingBase owner,
                            EntityLivingBase target) {
        this(worldIn);
        this.ownerId = owner.getEntityId();
        this.targetId = target.getEntityId();
        this.setPosition(owner.posX, owner.posY + owner.height * 0.75D, owner.posZ);
    }

    @Override
    protected void entityInit() {
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            if (!this.clientParticleSpawned) {
                this.clientParticleSpawned = true;
                Kanake.proxy.spawnNatureHaloParticle(this.world, this);
            }
            return;
        }

        if (--this.life <= 0) {
            this.setDead();
            return;
        }
        Entity owner = this.world.getEntityByID(this.ownerId);
        Entity target = this.world.getEntityByID(this.targetId);
        if (!(owner instanceof EntityLivingBase) || !owner.isEntityAlive()
                || !(target instanceof EntityLivingBase) || !target.isEntityAlive()) {
            this.setDead();
            return;
        }

        double dx = target.posX - this.posX;
        double dy = target.posY + target.height * 0.5D - this.posY;
        double dz = target.posZ - this.posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance <= 1.25D) {
            this.hit((EntityLivingBase) target, (EntityLivingBase) owner);
            this.setDead();
            return;
        }
        double speed = 0.55D;
        this.setPosition(this.posX + dx / distance * speed,
                this.posY + dy / distance * speed,
                this.posZ + dz / distance * speed);
    }

    private void hit(@Nonnull EntityLivingBase target, @Nonnull EntityLivingBase owner) {
        float damage = 4.0F + this.rand.nextInt(4);
        target.attackEntityFrom(DamageSource.causeIndirectMagicDamage(this, owner), damage);
        double dx = target.posX - this.posX;
        double dz = target.posZ - this.posZ;
        target.knockBack(this, 0.8F, dx, dz);
        if (owner.isEntityAlive()) {
            owner.heal(2.0F);
        }
        this.world.playSound(null, target.posX, target.posY, target.posZ,
                SoundEvents.ENTITY_ILLAGER_CAST_SPELL, SoundCategory.HOSTILE,
                0.8F, 1.25F);
    }

    @Override
    protected void readEntityFromNBT(@Nonnull NBTTagCompound compound) {
        this.ownerId = compound.getInteger("OwnerId");
        this.targetId = compound.getInteger("TargetId");
        this.life = compound.getInteger("Life");
    }

    @Override
    protected void writeEntityToNBT(@Nonnull NBTTagCompound compound) {
        compound.setInteger("OwnerId", this.ownerId);
        compound.setInteger("TargetId", this.targetId);
        compound.setInteger("Life", this.life);
    }
}
