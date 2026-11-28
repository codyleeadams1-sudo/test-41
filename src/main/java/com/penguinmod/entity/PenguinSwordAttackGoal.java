package com.penguinmod.entity;

import com.penguinmod.PenguinConfig;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A tamed penguin that holds a sword in its mouth attacks nearby hostile mobs (not creepers).
 * Can be turned off with "penguinsAttackWithSword" in config/penguinmod.json.
 */
public class PenguinSwordAttackGoal extends Goal {
    private static final double SEARCH_RANGE = 10.0D;
    private static final double LEASH_SQR = 24.0D * 24.0D;   // stays within this distance of its owner
    private static final int ATTACK_COOLDOWN = 15;

    private final PenguinEntity penguin;
    private LivingEntity target;
    private int cooldown;
    private int repathDelay;

    public PenguinSwordAttackGoal(PenguinEntity penguin) {
        this.penguin = penguin;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    private boolean canFight() {
        return PenguinConfig.penguinsAttackWithSword
                && this.penguin.isTamed()
                && !this.penguin.isBaby()
                && !this.penguin.isSitting()
                && !this.penguin.isHoldingCod()
                && !this.penguin.isInWater()
                && this.penguin.getMouthItem().is(ItemTags.SWORDS);
    }

    private static boolean isHostile(LivingEntity entity) {
        return entity.isAlive() && entity instanceof Enemy && !(entity instanceof Creeper);
    }

    private boolean tooFarFromOwner() {
        Player owner = this.penguin.getOwner();
        return owner != null && this.penguin.distanceToSqr(owner) > LEASH_SQR;
    }

    @Override
    public boolean canUse() {
        if (!this.canFight() || this.tooFarFromOwner() || this.penguin.getRandom().nextInt(5) != 0) {
            return false;
        }
        List<LivingEntity> list = this.penguin.level().getEntitiesOfClass(
                LivingEntity.class,
                this.penguin.getBoundingBox().inflate(SEARCH_RANGE, 4.0D, SEARCH_RANGE),
                PenguinSwordAttackGoal::isHostile);
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity entity : list) {
            double dist = this.penguin.distanceToSqr(entity);
            if (dist < best) {
                best = dist;
                nearest = entity;
            }
        }
        this.target = nearest;
        return nearest != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.target != null
                && isHostile(this.target)
                && this.canFight()
                && !this.tooFarFromOwner()
                && this.penguin.distanceToSqr(this.target) < 20.0D * 20.0D;
    }

    @Override
    public void start() {
        this.cooldown = 0;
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
        this.penguin.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
        if (this.cooldown > 0) {
            this.cooldown--;
        }
        if (--this.repathDelay <= 0) {
            this.repathDelay = 8;
            this.penguin.getNavigation().moveTo(this.target, 1.4D);
        }
        if (this.cooldown <= 0
                && this.penguin.getBoundingBox().inflate(0.7D, 0.3D, 0.7D).intersects(this.target.getBoundingBox())) {
            this.cooldown = ATTACK_COOLDOWN;
            this.attack();
        }
    }

    private static float damageOf(ItemStack sword) {
        if (sword.is(Items.NETHERITE_SWORD)) return 8.0F;
        if (sword.is(Items.DIAMOND_SWORD)) return 7.0F;
        if (sword.is(Items.IRON_SWORD)) return 6.0F;
        if (sword.is(Items.WOODEN_SWORD) || sword.is(Items.GOLDEN_SWORD)) return 4.0F;
        return 5.0F;   // stone and any modded sword
    }

    private void attack() {
        if (!(this.penguin.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack sword = this.penguin.getMouthStack();
        this.target.hurtServer(level, level.damageSources().mobAttack(this.penguin), damageOf(sword));
        level.sendParticles(ParticleTypes.CRIT, this.target.getX(), this.target.getY(0.5D), this.target.getZ(),
                5, 0.2D, 0.2D, 0.2D, 0.1D);
        this.penguin.playSound(PenguinEntity.soundOf(SoundEvents.PLAYER_ATTACK_STRONG), 0.8F, 1.0F);
        this.penguin.wearMouthItem(1);   // the sword wears down like it does for a player
    }
}
