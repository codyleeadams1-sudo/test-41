package com.penguinmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Animates the tamed penguin parts built by {@link TamedPenguinParts}.
 * Same movement as the plain penguin (head look, waddle, flipper flap, steps, tail wiggle);
 * every angle is added on top of the part's own starting pose.
 */
final class TamedPenguinRig {
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart flipperPos;
    private final ModelPart flipperNeg;
    private final ModelPart tail;
    private final ModelPart footPos;
    private final ModelPart footNeg;
    private final PenguinAnimator animator;

    TamedPenguinRig(ModelPart modelRoot) {
        this.root = modelRoot.getChild("tamed");
        this.body = this.root.getChild("t_body");
        this.head = this.body.getChild("t_head");
        this.flipperPos = this.body.getChild("t_flipper_pos");
        this.flipperNeg = this.body.getChild("t_flipper_neg");
        this.tail = this.body.getChild("t_tail");
        this.footPos = this.root.getChild("t_foot_pos");
        this.footNeg = this.root.getChild("t_foot_neg");
        this.animator = new PenguinAnimator(this.body, this.head, this.flipperPos, this.flipperNeg, this.tail,
                this.footPos, this.footNeg, TamedPenguinParts.MODEL_UNIT_SCALE, 15.0F, 60.0F, 80.0F, 15.0F, 15.0F, true);
    }

    /**
     * Moves the pose stack to the beak tip: body -> head -> in front of the beak, then turns an item
     * upright and scales it back to normal size (the tamed cubes are built larger).
     */
    void translateToMouth(PoseStack poseStack, float itemScale, float roll) {
        this.body.translateAndRotate(poseStack);
        this.head.translateAndRotate(poseStack);
        // just in front of the lower beak, hanging a little below the mouth line
        poseStack.translate(0.0F, -12.0F / 16.0F, -66.0F / 16.0F);
        // upright, facing the front, held sideways across the beak (tools are turned so they lie flat)
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        if (roll != 0.0F) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        }
        float size = TamedPenguinParts.MODEL_UNIT_SCALE * itemScale;
        poseStack.scale(size, size, size);
    }

    void setVisible(boolean visible) {
        this.root.visible = visible;
    }

    /** Called after the model has reset every part to its starting pose. */
    void animate(PenguinRenderState state) {
        this.animator.animate(state);
    }
}
