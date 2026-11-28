package com.penguinmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Draws the item from the mouth slot (3D, like the cod) in a tamed penguin's beak. */
public class PenguinMouthItemLayer extends RenderLayer<PenguinRenderState, EntityModel<PenguinRenderState>> {
    public PenguinMouthItemLayer(RenderLayerParent<PenguinRenderState, EntityModel<PenguinRenderState>> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                       PenguinRenderState state, float yRot, float xRot) {
        if (!state.tamed || state.isBaby || state.mouthItem.isEmpty()) {
            return;
        }
        if (!(this.getParentModel() instanceof PenguinModel model)) {
            return;
        }
        // the model is shared by all penguins and may not have been posed for this one yet: pose it now
        model.setupAnim(state);
        poseStack.pushPose();
        // follows the body and the head; blocks are drawn bigger than flat items and tools
        model.translateToMouth(poseStack, state.mouthIsBlock ? 1.7F : 0.8F, state.mouthIsTool ? -45.0F : 0.0F);
        state.mouthItem.submit(poseStack, collector, packedLight, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}
