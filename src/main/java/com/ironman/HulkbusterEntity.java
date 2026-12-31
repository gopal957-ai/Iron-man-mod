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

public class HulkbusterEntity extends PathAwareEntity {
    public HulkbusterEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 120.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.28)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 14.0)
            .add(EntityAttributes.GENERIC_ARMOR, 20.0)
            .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.85)
            .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.25);
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!this.getWorld().isClient && !this.hasPassengers()) {
            player.startRiding(this);
            return ActionResult.SUCCESS;
        }
        return super.interactMob(player, hand);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        if (this.getFirstPassenger() instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    @Override
    public void travel(Vec3d movementInput) {
        LivingEntity rider = this.getControllingPassenger();
        if (this.isAlive() && this.hasPassengers() && rider instanceof PlayerEntity player) {
            this.setYaw(player.getYaw());
            this.prevYaw = this.getYaw();
            this.setPitch(player.getPitch() * 0.5f);
            this.setRotation(this.getYaw(), this.getPitch());

            double forward = player.forwardSpeed;
            double strafe = player.sidewaysSpeed * 0.65;
            double speed = this.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) * 1.15;

            Vec3d input = new Vec3d(strafe, movementInput.y, forward);
            if (input.lengthSquared() > 1.0E-7) {
                input = input.normalize().multiply(speed);
            }
            super.travel(input);
            return;
        }
        super.travel(movementInput);
    }
}
