package com.penguinmod.client;

import com.penguinmod.PenguinMod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Model generated from the Blockbench penguin (blockbench/penguin.bbmodel).
 * Texture: assets/penguinmod/textures/entity/penguin.png (standard box UV). The artwork sits in the
 * top-left 128x64; the canvas is padded to 1024x1024 so it matches tamed_penguin.png (one layer size).
 *
 * Also holds the tamed penguin (see TamedPenguinParts / TamedPenguinRig, texture tamed_penguin.png)
 * and the cod the penguin carries in its beak just before it eats it.
 */
public class PenguinModel extends EntityModel<PenguinRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(PenguinMod.MOD_ID, "penguin"), "main");

    private static final float FLIPPER_BASE = 0.1396F;   // ~8 degrees, flares outward
    private static final float TAIL_BASE = -0.3142F;     // ~-18 degrees
    private static final float LIE_PITCH = 1.5708F;      // 90 degrees: belly down

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart flipperPos;
    private final ModelPart flipperNeg;
    private final ModelPart tail;
    private final ModelPart footPos;
    private final ModelPart footNeg;
    private final ModelPart cod;
    private final TamedPenguinRig tamed;
    private final PenguinAnimator animator;

    /** Moves the pose stack to the tamed penguin's mouth (follows the waddle, the lying pose and the head). */
    public void translateToMouth(PoseStack poseStack, float itemScale, float roll) {
        this.tamed.translateToMouth(poseStack, itemScale, roll);
    }

    public PenguinModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.flipperPos = this.body.getChild("flipper_pos");
        this.flipperNeg = this.body.getChild("flipper_neg");
        this.tail = this.body.getChild("tail");
        this.footPos = root.getChild("foot_pos");
        this.footNeg = root.getChild("foot_neg");
        this.cod = this.head.getChild("cod");
        this.tamed = new TamedPenguinRig(root);
        this.animator = new PenguinAnimator(this.body, this.head, this.flipperPos, this.flipperNeg, this.tail,
                this.footPos, this.footNeg, 1.0F, 4.0F, 10.0F, 11.0F, 2.5F, 2.0F, true);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition bodyDef = root.addOrReplaceChild("body",
            CubeListBuilder.create()
                .texOffs(50, 18).addBox(-6.0F, -5.0F, -5.0F, 12F, 5F, 10F) /* body-01 */
                .texOffs(0, 18).addBox(-7.0F, -8.36F, -5.5F, 14F, 5F, 11F) /* body-02 */
                .texOffs(0, 0).addBox(-7.0F, -14.36F, -5.5F, 14F, 7F, 11F) /* body-03 */
                .texOffs(0, 34).addBox(-6.0F, -18.12F, -5.0F, 12F, 5F, 10F) /* body-04 */,
            PartPose.offset(0.0F, 22.4F, 0.0F));

        PartDefinition headDef = bodyDef.addOrReplaceChild("head",
            CubeListBuilder.create()
                .texOffs(50, 0).addBox(-5.0F, -7.2F, -5.06F, 10F, 8F, 9F) /* head-01 */
                .texOffs(44, 34).addBox(-5.5F, -8.6F, -5.52F, 11F, 3F, 10F) /* head-crown */
                .texOffs(52, 49).addBox(-2.0F, -3.84F, -8.6F, 4F, 2F, 4F) /* beak-upper */
                .texOffs(82, 49).addBox(-1.5F, -2.56F, -7.7F, 3F, 2F, 3F) /* beak-lower */
                .texOffs(94, 49).addBox(-1.0F, -4.0F, -9.58F, 2F, 2F, 1F) /* beak-tip */,
            PartPose.offset(0.0F, -17.6F, 0.0F));

        PartDefinition flipper_posDef = bodyDef.addOrReplaceChild("flipper_pos",
            CubeListBuilder.create()
                .texOffs(88, 0).addBox(-1.6F, -1.08F, -3.0F, 2F, 11F, 6F) /* flipper-east-01 */
                .texOffs(24, 49).addBox(-1.44F, 9.44F, -2.5F, 2F, 2F, 5F) /* flipper-east-02 */,
            PartPose.offsetAndRotation(-6.4F, -15.04F, 0.0F, 0.00000F, 0.00000F, 0.13963F));

        PartDefinition flipper_negDef = bodyDef.addOrReplaceChild("flipper_neg",
            CubeListBuilder.create()
                .texOffs(104, 0).addBox(-0.4F, -1.08F, -3.0F, 2F, 11F, 6F) /* flipper-west-01 */
                .texOffs(38, 49).addBox(-0.56F, 9.44F, -2.5F, 2F, 2F, 5F) /* flipper-west-02 */,
            PartPose.offsetAndRotation(6.4F, -15.04F, 0.0F, 0.00000F, 0.00000F, -0.13963F));

        PartDefinition tailDef = bodyDef.addOrReplaceChild("tail",
            CubeListBuilder.create()
                .texOffs(68, 49).addBox(-2.0F, -1.8F, -0.14F, 4F, 3F, 3F) /* tail-01 */,
            PartPose.offsetAndRotation(0.0F, -1.52F, 4.48F, -0.31416F, 0.00000F, 0.00000F));

        PartDefinition foot_posDef = root.addOrReplaceChild("foot_pos",
            CubeListBuilder.create()
                .texOffs(86, 34).addBox(-2.5F, -0.08F, -3.5F, 5F, 2F, 7F) /* foot-east-01 */,
            PartPose.offset(-3.32F, 22.08F, -4.72F));

        PartDefinition foot_negDef = root.addOrReplaceChild("foot_neg",
            CubeListBuilder.create()
                .texOffs(0, 49).addBox(-2.5F, -0.08F, -3.5F, 5F, 2F, 7F) /* foot-west-01 */,
            PartPose.offset(3.32F, 22.08F, -4.72F));

        // cod held crosswise in the beak (only visible while the penguin is about to eat it)
        headDef.addOrReplaceChild("cod",
            CubeListBuilder.create()
                .texOffs(0, 70).addBox(-3.5F, -3.7F, -9.1F, 7F, 3F, 2F) /* cod body */
                .texOffs(20, 70).addBox(3.5F, -4.2F, -8.6F, 2F, 4F, 1F) /* cod tail */,
            PartPose.offset(0.0F, 0.0F, 0.0F));

        // the tamed penguin (own model + texture)
        TamedPenguinParts.addTo(root);

        return LayerDefinition.create(mesh, 1024, 1024);
    }

    @Override
    public void setupAnim(PenguinRenderState state) {
        super.setupAnim(state);   // resets every part to its default pose

        // cod in the beak
        this.cod.visible = state.holdingCod;

        // tamed penguins swap to their own model
        boolean isTamed = state.tamed;
        this.body.visible = !isTamed;
        this.footPos.visible = !isTamed;
        this.footNeg.visible = !isTamed;
        this.tamed.setVisible(isTamed);
        if (isTamed) {
            this.tamed.animate(state);
        } else {
            this.animator.animate(state);
        }
    }
}
