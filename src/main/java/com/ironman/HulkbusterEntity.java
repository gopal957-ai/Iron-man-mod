package com.ironman;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class HulkbusterEntity extends PathAwareEntity {
    public HulkbusterEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setStepHeight(1.25f);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 200.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.28)
            .add(EntityAttributes.GENERIC_ARMOR, 24.0)
            .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.9);
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!this.getWorld().isClient && !this.hasPassengers()) {
            player.startRiding(this);
            return ActionResult.CONSUME;
        }
        return super.interactMob(player, hand);
    }

    @Override
    public void travel(Vec3d movementInput) {
        if (this.hasControllingPassenger() && this.getControllingPassenger() instanceof PlayerEntity rider) {
            this.setYaw(rider.getYaw());
            this.prevYaw = this.getYaw();
            this.setPitch(rider.getPitch() * 0.5f);
            this.setRotation(this.getYaw(), this.getPitch());

            double forward = rider.forwardSpeed;
            double strafe = rider.sidewaysSpeed * 0.7;
            double speed = this.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);

            Vec3d input = new Vec3d(strafe, movementInput.y, forward);
            if (input.lengthSquared() > 1.0) {
                input = input.normalize();
            }
            Vec3d velocity = new Vec3d(input.x * speed, this.getVelocity().y, input.z * speed)
                .rotateY(-this.getYaw() * ((float) Math.PI / 180f));

            this.setVelocity(velocity.x, this.getVelocity().y, velocity.z);
            super.travel(new Vec3d(0.0, movementInput.y, 0.0));
            return;
        }
        super.travel(movementInput);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return this.getFirstPassenger() instanceof LivingEntity living ? living : null;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }
}
