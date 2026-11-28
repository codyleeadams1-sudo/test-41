package com.penguinmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.penguinmod.PenguinMod;
import com.penguinmod.entity.PenguinEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;

public class PenguinRenderer extends AgeableMobRenderer<PenguinEntity, PenguinRenderState, EntityModel<PenguinRenderState>> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(PenguinMod.MOD_ID, "textures/entity/penguin.png");
    private static final Identifier TAMED_TEXTURE =
            Identifier.fromNamespaceAndPath(PenguinMod.MOD_ID, "textures/entity/tamed_penguin.png");
    private static final Identifier BABY_TEXTURE =
            Identifier.fromNamespaceAndPath(PenguinMod.MOD_ID, "textures/entity/baby_penguin.png");

    /** The model is authored ~27 pixels tall; scale it down to roughly one block. */
    private static final float MODEL_SCALE = 0.62F;

    public PenguinRenderer(EntityRendererProvider.Context context) {
        super(context,
                new PenguinModel(context.bakeLayer(PenguinModel.LAYER)),
                new BabyPenguinModel(context.bakeLayer(BabyPenguinModel.LAYER)),
                0.4F);
        this.addLayer(new PenguinMouthItemLayer(this));
    }

    @Override
    public PenguinRenderState createRenderState() {
        return new PenguinRenderState();
    }

    @Override
    public void extractRenderState(PenguinEntity entity, PenguinRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.tamed = entity.isTamed();
        state.holdingCod = entity.isHoldingCod();
        state.sliding = entity.isSliding();
        state.mouthIsBlock = entity.getMouthItem().getItem() instanceof BlockItem;
        state.mouthIsTool = entity.getMouthItem().is(ItemTags.SWORDS) || entity.getMouthItem().is(ItemTags.PICKAXES)
                || entity.getMouthItem().is(ItemTags.AXES) || entity.getMouthItem().is(ItemTags.SHOVELS)
                || entity.getMouthItem().is(ItemTags.HOES);
        state.lieAmount = entity.getLieAmount(partialTick);
        state.swimAmount = entity.getSwimAmount(partialTick);
        state.sitAmount = entity.getSitAmount(partialTick);
        state.sleepAmount = entity.getSleepAmount(partialTick);
        state.paddleAmount = entity.getPaddleAmount(partialTick);
        state.swimPitch = entity.getSwimPitch(partialTick);
        state.phase = entity.getId() * 37.0F;
        this.itemModelResolver.updateForLiving(state.mouthItem, entity.getMouthItem(), ItemDisplayContext.GROUND, entity);
        state.sitting = entity.isSitting();
        state.swimming = entity.isInWater() && entity.getFluidHeight(FluidTags.WATER) > 0.4D;
    }

    @Override
    public Identifier getTextureLocation(PenguinRenderState state) {
        if (state.isBaby) {
            return BABY_TEXTURE;
        }
        return state.tamed ? TAMED_TEXTURE : TEXTURE;
    }

    @Override
    protected void scale(PenguinRenderState state, PoseStack poseStack) {
        // the tamed cubes are built larger (for texture detail), so scale them back down
        float scale = state.tamed ? MODEL_SCALE / TamedPenguinParts.MODEL_UNIT_SCALE : MODEL_SCALE;
        poseStack.scale(scale, scale, scale);
    }
}
