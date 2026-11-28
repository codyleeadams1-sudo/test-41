package com.penguinmod.entity;

import com.penguinmod.PenguinMod;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * On ice a penguin flops onto its belly and tobogganes across it, steering as it goes: it carves
 * gentle curves, turns away from walls and from the edge of the ice, and a tamed penguin steers
 * towards its owner. Then it gets back up.
 */
public class PenguinSlideGoal extends Goal {
    private static final double TOP_SPEED = 0.2D;
    private static final float TURN_RATE = 7.0F;   // degrees per tick

    private final PenguinEntity penguin;
    private float yaw;
    private float targetYaw;
    private int ticksLeft;
    private int nextCurve;
    private double speed;

    public PenguinSlideGoal(PenguinEntity penguin) {
        this.penguin = penguin;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
    }

    private boolean isIce(BlockPos pos) {
        return this.penguin.level().getBlockState(pos.below()).is(BlockTags.ICE);
    }

    @Override
    public boolean canUse() {
        return this.penguin.onGround()
                && !this.penguin.isHoldingCod()
                && !this.penguin.isSitting()
                && !this.penguin.isInWater()
                && this.isIce(this.penguin.blockPosition())
                && this.penguin.getRandom().nextInt(30) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return this.ticksLeft > 0
                && !this.penguin.isSitting()
                && !this.penguin.isInWater()
                && this.isIce(this.penguin.blockPosition());
    }

    @Override
    public void start() {
        this.ticksLeft = 60 + this.penguin.getRandom().nextInt(60);
        this.speed = 0.05D;
        this.yaw = this.penguin.getYRot();
        this.targetYaw = this.yaw;
        this.nextCurve = 0;
        this.penguin.setSliding(true);
        this.penguin.getNavigation().stop();
        this.penguin.playSound(PenguinMod.PENGUIN_CHIRP, 0.7F, 1.4F);   // wheee
    }

    @Override
    public void stop() {
        this.penguin.setSliding(false);
        this.penguin.playSound(PenguinMod.PENGUIN_CHIRP, 0.5F, 1.0F);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private static float yawTo(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    @Override
    public void tick() {
        this.ticksLeft--;

        // 1) decide where to steer
        Player owner = this.penguin.isTamed() ? this.penguin.getOwner() : null;
        if (owner != null && this.penguin.distanceToSqr(owner) > 4.0D * 4.0D
                && this.penguin.distanceToSqr(owner) < 30.0D * 30.0D) {
            this.targetYaw = yawTo(owner.getX() - this.penguin.getX(), owner.getZ() - this.penguin.getZ());
        } else if (--this.nextCurve <= 0) {
            this.nextCurve = 12 + this.penguin.getRandom().nextInt(14);
            this.targetYaw = this.yaw + this.penguin.getRandom().nextInt(141) - 70;   // lazy curve
        }

        // 2) turn away from walls and from the edge of the ice
        double rad = Math.toRadians(this.yaw);
        double dx = -Math.sin(rad);
        double dz = Math.cos(rad);
        BlockPos ahead = BlockPos.containing(this.penguin.getX() + dx * 1.3D, this.penguin.getY(), this.penguin.getZ() + dz * 1.3D);
        if (this.penguin.horizontalCollision) {
            float turn = this.penguin.getRandom().nextBoolean() ? 110.0F : -110.0F;
            this.yaw += turn;
            this.targetYaw = this.yaw;
            this.speed *= 0.5D;
        } else if (!this.isIce(ahead)) {
            this.targetYaw = this.yaw + (this.penguin.getRandom().nextBoolean() ? 80.0F : -80.0F);
        }

        // 3) turn smoothly towards the wanted direction
        this.yaw += Mth.clamp(Mth.wrapDegrees(this.targetYaw - this.yaw), -TURN_RATE, TURN_RATE);

        // 4) speed up, slow down at the end
        this.speed = this.ticksLeft < 10 ? this.speed * 0.85D : Math.min(TOP_SPEED, this.speed + 0.03D);

        rad = Math.toRadians(this.yaw);
        Vec3 motion = this.penguin.getDeltaMovement();
        this.penguin.setDeltaMovement(-Math.sin(rad) * this.speed, motion.y, Math.cos(rad) * this.speed);
        this.penguin.setYRot(this.yaw);
        this.penguin.yBodyRot = this.yaw;
        this.penguin.yHeadRot = this.yaw;

        if (this.ticksLeft % 10 == 0) {
            this.penguin.playSound(PenguinMod.PENGUIN_SLIDE, 0.35F, 0.9F + this.penguin.getRandom().nextFloat() * 0.3F);
        }
        if (this.penguin.level() instanceof ServerLevel level && this.ticksLeft % 3 == 0) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, this.penguin.getX(), this.penguin.getY() + 0.1D,
                    this.penguin.getZ(), 2, 0.2D, 0.05D, 0.2D, 0.02D);
        }
    }
}
