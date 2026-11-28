package com.penguinmod.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** A sitting (tamed) penguin stays exactly where it is. */
public class PenguinSitGoal extends Goal {
    private final PenguinEntity penguin;

    public PenguinSitGoal(PenguinEntity penguin) {
        this.penguin = penguin;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return this.penguin.isSitting() && !this.penguin.isInWater() && this.penguin.onGround();
    }

    @Override
    public boolean canContinueToUse() {
        return this.penguin.isSitting() && !this.penguin.isInWater();
    }

    @Override
    public void start() {
        this.penguin.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.penguin.getNavigation().stop();
        Vec3 motion = this.penguin.getDeltaMovement();
        this.penguin.setDeltaMovement(0.0D, motion.y, 0.0D);
    }
}
