package com.xyazh.kanake.entity;

import com.xyazh.kanake.Kanake;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.client.particle.Particle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.monster.EntityGolem;
import net.minecraft.entity.monster.EntityShulker;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class EntityTreeMan extends EntityGolem {
    private static final DataParameter<Boolean> ANGRY =
            EntityDataManager.createKey(EntityTreeMan.class, DataSerializers.BOOLEAN);

    private int haloCooldown;
    private int circleParticleCooldown;

    public EntityTreeMan(World worldIn) {
        super(worldIn);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(ANGRY, false);
    }

    public boolean isAngry() {
        return this.dataManager.get(ANGRY);
    }

    public void provoke(@Nullable EntityLivingBase attacker) {
        if (attacker == null || attacker == this || !attacker.isEntityAlive()) {
            return;
        }
        this.setAttackTarget(attacker);
        if (!this.world.isRemote) {
            this.dataManager.set(ANGRY, true);
            this.haloCooldown = Math.min(this.haloCooldown, 20);
            if (this.haloCooldown <= 0) {
                this.haloCooldown = 20;
            }
        }
    }

    private void clearAngry() {
        this.setAttackTarget(null);
        if (!this.world.isRemote && this.dataManager.get(ANGRY)) {
            this.dataManager.set(ANGRY, false);
        }
    }



    protected void applyEntityAttributes()
    {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(2.0f);
    }

    @Nonnull
    public EnumPushReaction getPushReaction()
    {
        return EnumPushReaction.IGNORE;
    }

    @Override
    public void addVelocity(double x, double y, double z) {
        super.addVelocity(0, y, 0);
    }

    @Override
    public void knockBack(@Nonnull Entity source, float strength, double xRatio, double zRatio) {
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

    }

    public void onLivingUpdate()
    {
        super.onLivingUpdate();
        this.motionX = 0.0D;
        this.motionY = 0.0D;
        this.motionZ = 0.0D;
        this.rotationYaw = 0;
        this.rotationPitch = 0;
        this.rotationYawHead = 0;
        this.renderYawOffset = 0;
        this.prevRotationYaw = 0;
        this.prevRotationPitch = 0;
        this.prevRotationYawHead = 0;
        this.prevRenderYawOffset = 0;

        if (this.world.isRemote) {
            if (this.isAngry() && --this.circleParticleCooldown <= 0) {
                this.circleParticleCooldown = 100;
                Kanake.proxy.spawnTreeManMagicCircle(this.world, this);
            }
            return;
        }

        EntityLivingBase target = this.getAttackTarget();
        if (target == null || !target.isEntityAlive()
                || target.getDistanceSq(this) > 32.0D * 32.0D) {
            if (target != null || this.isAngry()) {
                this.clearAngry();
            }
            return;
        }

        if (--this.haloCooldown <= 0) {
            EntityNatureHalo halo = new EntityNatureHalo(this.world, this, target);
            halo.setPosition(this.posX, this.posY + this.height * 0.75D, this.posZ);
            if (this.world.spawnEntity(halo)) {
                this.haloCooldown = 80;
                this.world.playSound(null, this.posX, this.posY, this.posZ,
                        SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE,
                        SoundCategory.HOSTILE, 0.9F, 1.15F);
            }
        }
    }

    protected boolean canTriggerWalking()
    {
        return false;
    }

    @SideOnly(Side.CLIENT)
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport)
    {
        this.newPosRotationIncrements = 0;
    }

    public void applyEntityCollision(@Nonnull Entity entityIn)
    {
    }

    @Nullable
    public AxisAlignedBB getCollisionBoundingBox()
    {
        return this.isEntityAlive() ? this.getEntityBoundingBox() : null;
    }

    public float getCollisionBorderSize()
    {
        return 0.0F;
    }

    public boolean attackEntityFrom(@Nonnull DamageSource source, float amount)
    {
        Entity attacker = source.getTrueSource();
        if (attacker instanceof EntityLivingBase) {
            this.provoke((EntityLivingBase) attacker);
        }
        if(source.isMagicDamage()){
            amount = 0;
        }
        if(source.isFireDamage()){
            this.setFire(Integer.MAX_VALUE);
            amount *= 3;
        }
        if(source.isProjectile()){
            amount /= 10;
        }
        if(!(source.isExplosion()||source.isDamageAbsolute())){
            Entity entity = source.getTrueSource();
            if(entity != null){
                for(ItemStack itemStack:entity.getHeldEquipment()){
                    if (itemStack.getItem().getToolClasses(itemStack).contains("axe")){
                        amount *= 2;
                        break;
                    }
                }
            }else {
                amount /= 2;
            }
        }
        return super.attackEntityFrom(source,amount);
    }
}
