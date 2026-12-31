package com.ironman;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

public class MissileEntity extends SnowballEntity {
    private int lifeTicks = 0;

    public MissileEntity(EntityType<? extends SnowballEntity> entityType, World world) {
        super(entityType, world);
    }

    public MissileEntity(World world, LivingEntity owner) {
        super(world, owner);
    }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;

        if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 2, 0.04, 0.04, 0.04, 0.01);
            serverWorld.spawnParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 3, 0.06, 0.06, 0.06, 0.02);
        }

        if (lifeTicks > 120) {
            this.discard();
        }
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        super.onCollision(hitResult);
        if (!this.getWorld().isClient) {
            this.getWorld().createExplosion(
                this.getOwner(),
                this.getX(),
                this.getY(),
                this.getZ(),
                2.2f,
                World.ExplosionSourceType.NONE
            );
            this.discard();
        }
    }
}
