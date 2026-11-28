package com.penguinmod.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Penguins are great swimmers: in water they paddle around the surface, dive down and back up,
 * swim to their owner (when tamed) and climb out onto the shore.
 */
public class PenguinSwimGoal extends Goal {
    private final PenguinEntity penguin;
    private double tx;
    private double ty;
    private double tz;
    private int retarget;

    public PenguinSwimGoal(PenguinEntity penguin) {
        this.penguin = penguin;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return this.penguin.isInWater();
    }

    @Override
    public boolean canContinueToUse() {
        return this.penguin.isInWater();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.retarget = 0;
    }

    @Override
    public void tick() {
        if (--this.retarget <= 0 || this.penguin.distanceToSqr(this.tx, this.ty, this.tz) < 2.0D) {
            this.pickTarget();
        }

        this.penguin.getMoveControl().setWantedPosition(this.tx, this.ty, this.tz, 1.3D);

        // steer up / down towards the target depth
        Vec3 motion = this.penguin.getDeltaMovement();
        double wantedY = Mth.clamp((this.ty - this.penguin.getY()) * 0.2D, -0.12D, 0.12D);
        this.penguin.setDeltaMovement(motion.x, motion.y + (wantedY - motion.y) * 0.35D, motion.z);

        // hop out onto the shore
        if (this.penguin.horizontalCollision) {
            this.penguin.getJumpControl().jump();
        }
    }

    private double surfaceY() {
        return this.penguin.getY() + this.penguin.getFluidHeight(FluidTags.WATER) - 0.7D;
    }

    private void pickTarget() {
        this.retarget = 60 + this.penguin.getRandom().nextInt(80);
        int roll = this.penguin.getRandom().nextInt(10);

        // tamed penguins stay with their owner: swim to them, then paddle around next to them
        Player owner = this.penguin.isTamed() ? this.penguin.getOwner() : null;
        if (owner != null && this.penguin.distanceToSqr(owner) < 64.0D * 64.0D) {
            this.retarget = 10;
            double distSqr = this.penguin.distanceToSqr(owner);
            if (distSqr > 9.0D) {
                this.tx = owner.getX();
                this.ty = owner.getY();
                this.tz = owner.getZ();
            } else {
                // close to the owner: keep swimming in small loops around them
                this.tx = owner.getX() + this.penguin.getRandom().nextInt(5) - 2;
                this.tz = owner.getZ() + this.penguin.getRandom().nextInt(5) - 2;
                this.ty = owner.isInWater() ? owner.getY() + this.penguin.getRandom().nextInt(2) - 1 : this.surfaceY();
                this.retarget = 20;
            }
            return;
        }
        // climb out onto land
        if (roll < 3) {
            Vec3 land = LandRandomPos.getPos(this.penguin, 14, 6);
            if (land != null) {
                this.tx = land.x;
                this.ty = land.y + 0.3D;
                this.tz = land.z;
                return;
            }
        }
        this.tx = this.penguin.getX() + this.penguin.getRandom().nextInt(17) - 8;
        this.tz = this.penguin.getZ() + this.penguin.getRandom().nextInt(17) - 8;
        if (roll < 7) {
            // dive: as deep as the water goes (up to 5 blocks)
            int depth = 0;
            BlockPos pos = this.penguin.blockPosition();
            while (depth < 5 && this.penguin.level().getFluidState(pos.below(depth + 1)).is(FluidTags.WATER)) {
                depth++;
            }
            this.ty = this.penguin.getY() - (depth > 0 ? 1 + this.penguin.getRandom().nextInt(depth) : 0);
        } else {
            this.ty = this.surfaceY();
        }
    }
}
