package com.penguinmod.entity;

import net.minecraft.tags.FluidTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * Wanders around like a normal mob - on grass, snow, ice, stone, anything - and sometimes
 * heads for nearby water for a swim.
 */
public class PenguinWanderGoal extends RandomStrollGoal {
    private final PenguinEntity penguin;

    public PenguinWanderGoal(PenguinEntity penguin) {
        super(penguin, 1.0D, 50);   // picks a new spot about every 2.5 seconds
        this.penguin = penguin;
    }

    @Override
    public boolean canUse() {
        return !this.penguin.isHoldingCod() && !this.penguin.isSitting() && super.canUse();
    }

    @Override
    protected Vec3 getPosition() {
        if (this.penguin.getRandom().nextInt(8) == 0) {
            Vec3 water = this.findWater();
            if (water != null) {
                return water;
            }
        }
        return LandRandomPos.getPos(this.penguin, 12, 6);
    }

    private Vec3 findWater() {
        for (int i = 0; i < 8; i++) {
            BlockPos pos = this.penguin.blockPosition().offset(
                    this.penguin.getRandom().nextInt(21) - 10,
                    this.penguin.getRandom().nextInt(5) - 3,
                    this.penguin.getRandom().nextInt(21) - 10);
            if (this.penguin.level().getFluidState(pos).is(FluidTags.WATER)) {
                return Vec3.atBottomCenterOf(pos);
            }
        }
        return null;
    }
}
