package com.penguinmod.entity;

import com.penguinmod.PenguinMod;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import com.penguinmod.menu.PenguinMenu;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class PenguinEntity extends Animal {

    /** Tamed penguins use the tamed model. Saved as "Tamed". */
    private static final EntityDataAccessor<Boolean> DATA_TAMED =
            SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BOOLEAN);
    /** True while the penguin holds a cod in its beak (drives the cod shown in the model). */
    private static final EntityDataAccessor<Boolean> DATA_HOLDING_COD =
            SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BOOLEAN);

    /** The penguin keeps the cod in its beak for 1 second (20 ticks) before eating it. */
    private static final int HOLD_COD_TICKS = 20;

    /** True while the penguin tobogganes on its belly over ice. */
    private static final EntityDataAccessor<Boolean> DATA_SLIDING =
            SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BOOLEAN);

    /** Tamed penguins can be told to sit (they stop moving). Saved as "Sitting". */
    private static final EntityDataAccessor<Boolean> DATA_SITTING =
            SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BOOLEAN);

    /** Every player can have at most this many tamed penguins at once. */
    public static final int MAX_TAMED_PER_PLAYER = 2;

    /** What the tamed penguin carries in its mouth (synced so every client can draw it). */
    private static final EntityDataAccessor<ItemStack> DATA_MOUTH_ITEM =
            SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.ITEM_STACK);

    /** Slots 0-3 = backpack, slot 4 = mouth. */
    public static final int BACKPACK_SLOTS = 4;
    public static final int MOUTH_SLOT = 4;
    public static final int INVENTORY_SIZE = 5;

    private final SimpleContainer inventory = new SimpleContainer(INVENTORY_SIZE);

    // smoothed pose blends for the animations (0..1), kept per tick so the renderer can interpolate
    private float lieAmount;
    private float lieAmountO;
    private float swimAmount;
    private float swimAmountO;
    private float sitAmount;
    private float sitAmountO;
    private float paddleAmount;
    private float paddleAmountO;
    private float sleepAmount;
    private float sleepAmountO;
    private float swimPitch;
    private float swimPitchO;
    private int swimHold;
    private int sitTicks;

    /** After sitting this long (30 seconds) a tamed penguin falls asleep. */
    private static final int SLEEP_AFTER_TICKS = 600;

    /** Asleep (sitting for a while): head droops, snores and drools. Not saved. */
    private static final EntityDataAccessor<Boolean> DATA_SNOOZING =
            SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BOOLEAN);

    private int holdCodTicks;
    private int lastLimitWarning = -1000;
    /** The player who tamed this penguin (tamed penguins follow them). Saved as "Owner". */
    private UUID ownerUuid;

    public PenguinEntity(EntityType<? extends PenguinEntity> type, Level level) {
        super(type, level);
        // keep the synced mouth item in step with the mouth slot
        this.inventory.addListener(container ->
                this.entityData.set(DATA_MOUTH_ITEM, container.getItem(MOUTH_SLOT).copy()));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.TEMPT_RANGE, 10.0D)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0D);   // swims at full speed
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new PenguinSwimGoal(this));      // swim, dive, float, climb out
        this.goalSelector.addGoal(1, new PenguinSitGoal(this));
        this.goalSelector.addGoal(2, new PenguinSwordAttackGoal(this));   // tamed + sword in mouth
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.4D));
        this.goalSelector.addGoal(2, new PenguinCodPickupGoal(this));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.1D, Ingredient.of(Items.COD, Items.SALMON), false));
        this.goalSelector.addGoal(3, new PenguinSlideGoal(this));     // belly slide on ice
        this.goalSelector.addGoal(4, new PenguinFollowOwnerGoal(this, 1.25D));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1D));
        this.goalSelector.addGoal(5, new PenguinWanderGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---- taming with dropped cod -------------------------------------------------------------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TAMED, false);
        builder.define(DATA_HOLDING_COD, false);
        builder.define(DATA_SLIDING, false);
        builder.define(DATA_SITTING, false);
        builder.define(DATA_MOUTH_ITEM, ItemStack.EMPTY);
        builder.define(DATA_SNOOZING, false);
    }

    public boolean isSnoozing() {
        return this.entityData.get(DATA_SNOOZING);
    }

    public void setSnoozing(boolean snoozing) {
        this.entityData.set(DATA_SNOOZING, snoozing);
    }

    public float getPaddleAmount(float partialTick) {
        return Mth.lerp(partialTick, this.paddleAmountO, this.paddleAmount);
    }

    public float getSleepAmount(float partialTick) {
        return Mth.lerp(partialTick, this.sleepAmountO, this.sleepAmount);
    }

    public float getSwimPitch(float partialTick) {
        return Mth.lerp(partialTick, this.swimPitchO, this.swimPitch);
    }

    private void wakeUp() {
        this.setSnoozing(false);
        this.sitTicks = 0;
        this.playSound(PenguinMod.PENGUIN_YAWN, 0.8F, 1.0F);
    }

    /**
     * Sounds and particles for the special animations (server side). The timings match the idle
     * animation schedule in PenguinAnimator, so the sound plays when the animation does.
     */
    private void tickSpecials(ServerLevel level, boolean swimming, boolean still) {
        // sitting for a while -> sleeping
        if (this.isSitting() && !this.isInWater()) {
            this.sitTicks++;
            if (!this.isSnoozing() && this.sitTicks > SLEEP_AFTER_TICKS) {
                this.setSnoozing(true);
            }
        } else {
            this.sitTicks = 0;
        }
        if (this.isSnoozing()) {
            if (!this.isSitting() || this.hurtTime > 0 || this.isInWater()) {
                this.wakeUp();
            } else {
                double rad = Math.toRadians(this.yBodyRot);
                if (this.tickCount % 12 == 0) {   // drool dripping from the beak
                    level.sendParticles(ParticleTypes.FALLING_WATER,
                            this.getX() - Math.sin(rad) * 0.27D, this.getY() + 0.36D, this.getZ() + Math.cos(rad) * 0.27D,
                            1, 0.02D, 0.0D, 0.02D, 0.0D);
                }
                if (this.tickCount % 70 == 0) {   // snore
                    this.playSound(PenguinMod.PENGUIN_SNORE, 0.5F, 0.9F + this.getRandom().nextFloat() * 0.2F);
                    level.sendParticles(ParticleTypes.CLOUD,
                            this.getX() - Math.sin(rad) * 0.3D, this.getY() + 0.5D, this.getZ() + Math.cos(rad) * 0.3D,
                            2, 0.05D, 0.05D, 0.05D, 0.01D);
                }
            }
            return;
        }
        // swimming: bubbles
        if (swimming && this.tickCount % 20 == 0 && this.getRandom().nextInt(2) == 0) {
            this.playSound(PenguinMod.PENGUIN_BUBBLE, 0.5F, 0.9F + this.getRandom().nextFloat() * 0.4F);
            level.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 0.7D, this.getZ(),
                    4, 0.15D, 0.15D, 0.15D, 0.02D);
        }
        // idle animations (wiggle, flipper flaps) come with their own little sounds
        if (still && !this.isSitting() && !this.isSliding() && !this.isInWater() && this.onGround()) {
            int phase = this.tickCount + this.getId() * 37;
            if (phase % 200 == 0) {
                this.playSound(PenguinMod.PENGUIN_CHIRP, 0.45F, 1.1F + this.getRandom().nextFloat() * 0.3F);
            }
            int flapStep = phase % 240;
            if (flapStep == 100 || flapStep == 106 || flapStep == 112 || flapStep == 118) {
                this.playSound(PenguinMod.PENGUIN_FLAP, 0.5F, 1.0F);
            }
        }
    }


    /** The mouth only takes food and things like tools - no blocks (food that is a block item, like seeds, is fine). */
    public static boolean canHoldInMouth(ItemStack stack) {
        return !(stack.getItem() instanceof BlockItem) || stack.has(DataComponents.FOOD);
    }

    private static float approach(float current, float target, float step) {
        return current + Mth.clamp(target - current, -step, step);
    }

    public float getLieAmount(float partialTick) {
        return Mth.lerp(partialTick, this.lieAmountO, this.lieAmount);
    }

    public float getSwimAmount(float partialTick) {
        return Mth.lerp(partialTick, this.swimAmountO, this.swimAmount);
    }

    public float getSitAmount(float partialTick) {
        return Mth.lerp(partialTick, this.sitAmountO, this.sitAmount);
    }

    /** The real stack in the mouth slot (server side use). */
    public ItemStack getMouthStack() {
        return this.inventory.getItem(MOUTH_SLOT);
    }

    /** Wears down the item in the mouth (e.g. the sword after a hit); it breaks when used up. */
    public void wearMouthItem(int amount) {
        ItemStack stack = this.getMouthStack();
        if (stack.isEmpty() || stack.getMaxDamage() <= 0) {
            return;
        }
        stack.setDamageValue(stack.getDamageValue() + amount);
        if (stack.getDamageValue() >= stack.getMaxDamage()) {
            this.inventory.setItem(MOUTH_SLOT, ItemStack.EMPTY);
            this.playSound(soundOf(SoundEvents.ITEM_BREAK), 0.8F, 1.0F);
        } else {
            this.inventory.setChanged();
        }
    }

    /**
     * A Totem of Undying in the mouth slot saves the penguin from death, just like for a player:
     * the totem is used up, the penguin keeps 1 heart and gets regeneration, absorption and fire
     * resistance. A totem from the backpack moves into the mouth afterwards. (Doesn't work against
     * /kill or the void.)
     */
    private boolean tryUseTotem(ServerLevel level, DamageSource source) {
        if (this.isBaby() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !this.getMouthStack().is(Items.TOTEM_OF_UNDYING)) {
            return false;
        }
        ItemStack mouth = this.getMouthStack();
        if (mouth.getCount() > 1) {
            mouth.shrink(1);            // a stack of totems: use exactly one, keep the rest
            this.inventory.setChanged();
        } else {
            this.inventory.setItem(MOUTH_SLOT, ItemStack.EMPTY);
            for (int i = 0; i < BACKPACK_SLOTS; i++) {
                if (this.inventory.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                    this.inventory.setItem(MOUTH_SLOT, this.inventory.getItem(i).split(1));   // one spare totem into the mouth
                    this.inventory.setChanged();
                    break;
                }
            }
        }
        this.setHealth(1.0F);
        this.removeAllEffects();
        this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
        this.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        this.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
        level.broadcastEntityEvent(this, (byte) 35);   // totem particles + sound
        return true;
    }

    /** The item in the mouth slot (shown in the penguin's mouth). */
    public ItemStack getMouthItem() {
        return this.entityData.get(DATA_MOUTH_ITEM);
    }

    /** Backpack + mouth contents are dropped when the penguin dies. */
    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel serverLevel) {
            if (this.tryUseTotem(serverLevel, source)) {
                return;   // saved by the totem in its mouth
            }
            Containers.dropContents(serverLevel, this.blockPosition(), this.inventory);
            this.inventory.clearContent();
        }
        super.die(source);
    }

    public boolean isSitting() {
        return this.entityData.get(DATA_SITTING);
    }

    public void setSitting(boolean sitting) {
        this.entityData.set(DATA_SITTING, sitting);
    }

    public boolean isOwnedBy(Player player) {
        return this.ownerUuid == null || this.ownerUuid.equals(player.getUUID());
    }

    /**
     * Your tamed penguin: crouch + right-click opens the backpack, empty hand + right-click makes
     * it sit / stand up. Everything else (like feeding cod to breed) is unchanged.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isTamed() && !this.isBaby() && hand == InteractionHand.MAIN_HAND && this.isOwnedBy(player)) {
            ItemStack held = player.getItemInHand(hand);
            if (player.isShiftKeyDown() && !this.isFood(held)) {
                if (this.level() instanceof ServerLevel) {
                    player.openMenu(new SimpleMenuProvider(
                            (containerId, playerInv, p) -> new PenguinMenu(containerId, playerInv, this.inventory, this),
                            Component.literal("Penguin")));
                }
                return InteractionResult.SUCCESS;
            }
            if (held.isEmpty()) {
                if (this.level() instanceof ServerLevel) {
                    boolean sit = !this.isSitting();
                    this.setSitting(sit);
                    this.getNavigation().stop();
                    this.playSound(PenguinMod.PENGUIN_CHIRP, 0.6F, sit ? 0.9F : 1.3F);
                    player.displayClientMessage(Component.literal(sit ? "Penguin is sitting" : "Penguin follows you"), true);
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(player, hand);
    }

    /** How many tamed penguins this player owns (in loaded chunks). */
    private int countTamedBy(ServerLevel level, Player player) {
        int count = 0;
        for (Entity entity : level.getAllEntities()) {
            if (entity != this && entity instanceof PenguinEntity other && other.isAlive() && other.isTamed()
                    && player.getUUID().equals(other.ownerUuid)) {
                count++;
            }
        }
        return count;
    }

    /** A player can tame another penguin while they own fewer than {@link #MAX_TAMED_PER_PLAYER}. */
    public boolean canTameFor(ServerLevel level, Player player) {
        return player == null || this.countTamedBy(level, player) < MAX_TAMED_PER_PLAYER;
    }

    public void warnTameLimit(Player player) {
        if (this.tickCount - this.lastLimitWarning > 100) {
            this.lastLimitWarning = this.tickCount;
            player.displayClientMessage(Component.literal(
                    "You can only have " + MAX_TAMED_PER_PLAYER + " tamed penguins"), true);
        }
    }

    /** Penguins can walk on anything (snow, ice, stone...), not just grass. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getFluidState(pos).isEmpty() ? 10.0F : 0.0F;
    }

    /** Penguins swim underwater without drowning. */
    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    public boolean isSliding() {
        return this.entityData.get(DATA_SLIDING);
    }

    public void setSliding(boolean sliding) {
        this.entityData.set(DATA_SLIDING, sliding);
    }

    /** The player that tamed this penguin, if they are in the world. */
    public Player getOwner() {
        return this.ownerUuid == null ? null : this.level().getPlayerByUUID(this.ownerUuid);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Tamed", this.isTamed());
        output.putBoolean("Sitting", this.isSitting());
        NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            items.set(i, this.inventory.getItem(i));
        }
        ContainerHelper.saveAllItems(output, items);
        if (this.ownerUuid != null) {
            output.putString("Owner", this.ownerUuid.toString());
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setTamed(input.getBooleanOr("Tamed", false));
        this.setSitting(input.getBooleanOr("Sitting", false));
        NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            this.inventory.setItem(i, items.get(i));
        }
        String owner = input.getStringOr("Owner", "");
        try {
            this.ownerUuid = owner.isEmpty() ? null : UUID.fromString(owner);
        } catch (IllegalArgumentException e) {
            this.ownerUuid = null;
        }
    }

    public boolean isTamed() {
        return this.entityData.get(DATA_TAMED);
    }

    public void setTamed(boolean tamed) {
        this.entityData.set(DATA_TAMED, tamed);
    }

    public boolean isHoldingCod() {
        return this.entityData.get(DATA_HOLDING_COD);
    }

    /** Only grown-up, untamed penguins pick up dropped cod (babies never do). */
    public boolean canTakeCod() {
        return !this.isBaby() && !this.isTamed() && !this.isHoldingCod() && !this.isInLove();
    }

    /** Called when the penguin picked up a dropped cod: it holds it in its beak, then eats it. */
    public void startHoldingCod() {
        this.holdCodTicks = HOLD_COD_TICKS;
        this.entityData.set(DATA_HOLDING_COD, true);
    }

    @Override
    public void tick() {
        super.tick();
        // ---- poses blend in and out smoothly (runs on the client too, which draws the animation)
        // "swimming" (lying flat) needs the penguin to be fully under water; it is held for a moment so
        // bobbing at the surface doesn't flicker in and out of the pose
        if (this.isUnderWater()) {
            this.swimHold = 12;
        } else if (this.swimHold > 0) {
            this.swimHold--;
        }
        boolean swimming = this.swimHold > 0;
        boolean paddling = this.isInWater() && !swimming;   // at the surface: upright, paddling
        double dx = this.getX() - this.xo;
        double dy = this.getY() - this.yo;
        double dz = this.getZ() - this.zo;
        this.lieAmountO = this.lieAmount;
        this.swimAmountO = this.swimAmount;
        this.paddleAmountO = this.paddleAmount;
        this.sitAmountO = this.sitAmount;
        this.sleepAmountO = this.sleepAmount;
        this.swimPitchO = this.swimPitch;
        this.lieAmount = approach(this.lieAmount, (this.isSliding() || swimming) ? 1.0F : 0.0F, 0.12F);
        this.swimAmount = approach(this.swimAmount, swimming ? 1.0F : 0.0F, 0.12F);
        this.paddleAmount = approach(this.paddleAmount, paddling ? 1.0F : 0.0F, 0.15F);
        this.sitAmount = approach(this.sitAmount, this.isSitting() ? 1.0F : 0.0F, 0.1F);
        this.sleepAmount = approach(this.sleepAmount, this.isSnoozing() ? 1.0F : 0.0F, 0.06F);
        // nose up when swimming up, nose down when diving
        float pitchTarget = swimming
                ? Mth.clamp((float) Math.atan2(-dy, Math.max(Math.sqrt(dx * dx + dz * dz), 0.03D)), -1.2F, 1.2F)
                : 0.0F;
        this.swimPitch = approach(this.swimPitch, pitchTarget, 0.08F);

        if (this.level() instanceof ServerLevel specialsLevel) {
            this.tickSpecials(specialsLevel, swimming, dx * dx + dz * dz < 0.0004D);
        }

        // stand up when hurt or when in water
        if (this.isSitting() && (this.hurtTime > 0 || this.isInWater())) {
            this.setSitting(false);
        }
        if (this.holdCodTicks > 0 && this.level() instanceof ServerLevel serverLevel) {
            this.holdCodTicks--;
            if (this.holdCodTicks == 0) {
                this.finishEatingCod(serverLevel);
            }
        }
    }

    private void finishEatingCod(ServerLevel level) {
        this.entityData.set(DATA_HOLDING_COD, false);
        if (this.isBaby()) {
            return;   // safety net: babies never get tamed
        }
        Player nearest = level.getNearestPlayer(this, 24.0D);
        if (nearest != null && !this.canTameFor(level, nearest)) {
            this.warnTameLimit(nearest);   // limit reached meanwhile: eaten, but not tamed
            return;
        }
        this.setTamed(true);
        this.setPersistenceRequired();
        if (nearest != null) {
            this.ownerUuid = nearest.getUUID();
        }
        this.playSound(soundOf(SoundEvents.GENERIC_EAT), 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.9D, this.getZ(),
                7, 0.4D, 0.4D, 0.4D, 0.02D);
    }

    /** Sound constants are plain SoundEvents or Holders depending on the sound; accept both. */
    public static SoundEvent soundOf(SoundEvent event) {
        return event;
    }

    public static SoundEvent soundOf(Holder<SoundEvent> holder) {
        return holder.value();
    }

    /**
     * Natural / world-generation spawn rule: only on snow, ice or dirt/grass.
     * (Spawn eggs and /summon are not restricted.)
     */
    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        if (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION) {
            BlockState below = level.getBlockState(this.blockPosition().below());
            return below.is(BlockTags.SNOW) || below.is(BlockTags.ICE) || below.is(BlockTags.DIRT);
        }
        return super.checkSpawnRules(level, reason);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.COD) || stack.is(Items.SALMON);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return PenguinMod.PENGUIN.create(level, EntitySpawnReason.BREEDING);
    }

    // Custom penguin sounds (see assets/penguinmod/sounds.json)
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isBaby() ? PenguinMod.PENGUIN_AMBIENT_BABY : PenguinMod.PENGUIN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return PenguinMod.PENGUIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PenguinMod.PENGUIN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(PenguinMod.PENGUIN_STEP, 0.15F, 1.0F);
    }
}
