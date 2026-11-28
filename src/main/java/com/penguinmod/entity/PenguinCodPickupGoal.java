package com.penguinmod.entity;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.sounds.SoundEvents;

/**
 * A grown-up, untamed penguin walks to a cod that was dropped on the ground and picks it up.
 * The pickup itself only starts the "holding cod" phase on the entity - after 1 second the
 * penguin eats it and becomes tamed (see PenguinEntity#startHoldingCod / tick).
 *
 * Right-clicking a penguin with cod is untouched, so cod still breeds penguins.
 */
public class PenguinCodPickupGoal extends Goal {
    private static final double SEARCH_RANGE = 8.0D;
    private static final double SPEED = 1.1D;
    private static final double PICKUP_DISTANCE_SQR = 1.0D;
    private static final int GIVE_UP_TICKS = 400;

    private final PenguinEntity penguin;
    private ItemEntity target;
    private int repathDelay;
    private int runningTicks;

    public PenguinCodPickupGoal(PenguinEntity penguin) {
        this.penguin = penguin;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    private static boolean isPickableCod(ItemEntity item) {
        return item.isAlive() && !item.hasPickUpDelay() && item.getItem().is(Items.COD);
    }

    @Override
    public boolean canUse() {
        if (!this.penguin.canTakeCod()) {
            return false;
        }
        if (this.penguin.getRandom().nextInt(10) != 0) {
            return false;   // only look around now and then
        }
        List<ItemEntity> items = this.penguin.level().getEntitiesOfClass(
                ItemEntity.class,
                this.penguin.getBoundingBox().inflate(SEARCH_RANGE, 3.0D, SEARCH_RANGE),
                PenguinCodPickupGoal::isPickableCod);
        ItemEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (ItemEntity item : items) {
            double dist = this.penguin.distanceToSqr(item);
            if (dist < best) {
                best = dist;
                nearest = item;
            }
        }
        if (nearest != null && this.penguin.level() instanceof ServerLevel level) {
            Player player = level.getNearestPlayer(this.penguin, 24.0D);
            if (player != null && !this.penguin.canTameFor(level, player)) {
                this.penguin.warnTameLimit(player);   // already 2 tamed penguins: ignore the cod
                return false;
            }
        }
        this.target = nearest;
        return nearest != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.penguin.isHoldingCod()) {
            return true;   // stand still while the cod is in the beak
        }
        return this.runningTicks < GIVE_UP_TICKS
                && this.target != null
                && isPickableCod(this.target)
                && this.penguin.canTakeCod();
    }

    @Override
    public void start() {
        this.runningTicks = 0;
        this.repathDelay = 0;
    }

    @Override
    public void stop() {
        this.target = null;
        this.penguin.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.runningTicks++;

        if (this.penguin.isHoldingCod()) {
            this.penguin.getNavigation().stop();
            return;
        }
        if (this.target == null) {
            return;
        }

        this.penguin.getLookControl().setLookAt(this.target, 30.0F, 30.0F);

        if (this.penguin.distanceToSqr(this.target) <= PICKUP_DISTANCE_SQR) {
            this.pickUp();
            return;
        }
        if (--this.repathDelay <= 0) {
            this.repathDelay = 10;
            this.penguin.getNavigation().moveTo(this.target, SPEED);
        }
    }

    private void pickUp() {
        if (!isPickableCod(this.target)) {
            return;
        }
        // take exactly one cod, leave the rest of the stack on the ground
        ItemStack remaining = this.target.getItem().copy();
        remaining.shrink(1);
        if (remaining.isEmpty()) {
            this.target.discard();
        } else {
            this.target.setItem(remaining);
        }
        this.target = null;
        this.penguin.getNavigation().stop();
        this.penguin.playSound(PenguinEntity.soundOf(SoundEvents.ITEM_PICKUP), 0.3F, 1.2F);
        this.penguin.startHoldingCod();
    }
}
