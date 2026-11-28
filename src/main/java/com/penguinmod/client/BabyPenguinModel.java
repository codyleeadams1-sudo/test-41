package com.penguinmod.client;

import com.penguinmod.PenguinMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Baby penguin model, generated from the Blockbench baby (baby_penguin.bbmodel,
 * copied to blockbench/baby_penguin.bbmodel). Same part names and animation as the
 * adult {@link PenguinModel}.
 * Texture: assets/penguinmod/textures/entity/baby_penguin.png (128x48, standard box UV).
 */
public class BabyPenguinModel extends EntityModel<PenguinRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(PenguinMod.MOD_ID, "baby_penguin"), "main");

    private static final float FLIPPER_BASE = 0.2443F;   // ~14 degrees, flares outward
    private static final float TAIL_BASE = -0.1047F;     // ~-6 degrees

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart flipperPos;
    private final ModelPart flipperNeg;
    private final ModelPart tail;
    private final ModelPart footPos;
    private final ModelPart footNeg;
    private final PenguinAnimator animator;

    public BabyPenguinModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.flipperPos = this.body.getChild("flipper_pos");
        this.flipperNeg = this.body.getChild("flipper_neg");
        this.tail = this.body.getChild("tail");
        this.footPos = root.getChild("foot_pos");
        this.footNeg = root.getChild("foot_neg");
        this.animator = new PenguinAnimator(this.body, this.head, this.flipperPos, this.flipperNeg, this.tail,
                this.footPos, this.footNeg, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition bodyDef = root.addOrReplaceChild("body",
            CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4F, -4F, -3.5F, 8F, 4F, 7F, new CubeDeformation(0F, 0F, 0.02F)) /* body-01 */
                .texOffs(30, 0).addBox(-5F, -8.1F, -4.5F, 10F, 5F, 9F, new CubeDeformation(0.12F, -0.1F, -0.18F)) /* body-02 */
                .texOffs(68, 0).addBox(-4.5F, -10.96F, -4F, 9F, 4F, 8F, new CubeDeformation(-0.02F, -0.24F, -0.16F)) /* body-03 */,
            PartPose.offset(0F, 22.72F, 0F));

        PartDefinition headDef = bodyDef.addOrReplaceChild("head",
            CubeListBuilder.create()
                .texOffs(0, 14).addBox(-5.5F, -4F, -4.5F, 11F, 8F, 9F, new CubeDeformation(-0.22F, 0F, -0.1F)) /* head-01 */
                .texOffs(40, 14).addBox(-2F, -4.82F, -1.52F, 4F, 1F, 4F, new CubeDeformation(0.24F, 0.14F, -0.08F)) /* head-tuft */
                .texOffs(56, 14).addBox(-1.5F, 0.1F, -6.28F, 3F, 1F, 2F, new CubeDeformation(-0.22F, 0.18F, 0.04F)) /* beak-upper */
                .texOffs(66, 14).addBox(-1F, 1.1F, -6.04F, 2F, 1F, 2F, new CubeDeformation(0.04F, -0.02F, -0.2F)) /* beak-lower */,
            PartPose.offset(0F, -13.6F, -0.32F));

        PartDefinition flipper_posDef = bodyDef.addOrReplaceChild("flipper_pos",
            CubeListBuilder.create()
                .texOffs(74, 14).addBox(-1.32F, -0.5F, -2F, 2F, 5F, 4F, new CubeDeformation(-0.04F, -0.02F, -0.08F)) /* flipper-east */,
            PartPose.offsetAndRotation(-4.64F, -8.48F, 0F, 0F, 0F, 0.24435F));

        PartDefinition flipper_negDef = bodyDef.addOrReplaceChild("flipper_neg",
            CubeListBuilder.create()
                .texOffs(86, 14).addBox(-0.68F, -0.5F, -2F, 2F, 5F, 4F, new CubeDeformation(-0.04F, -0.02F, -0.08F)) /* flipper-west */,
            PartPose.offsetAndRotation(4.64F, -8.48F, 0F, 0F, 0F, -0.24435F));

        PartDefinition tailDef = bodyDef.addOrReplaceChild("tail",
            CubeListBuilder.create()
                .texOffs(16, 31).addBox(-2F, -1.08F, -0.36F, 4F, 2F, 2F, new CubeDeformation(-0.16F, 0.04F, -0.2F)) /* tail */,
            PartPose.offsetAndRotation(0F, -1.12F, 3.36F, -0.10472F, 0F, 0F));

        PartDefinition foot_posDef = root.addOrReplaceChild("foot_pos",
            CubeListBuilder.create()
                .texOffs(98, 14).addBox(-1.5F, -1F, -2.5F, 3F, 2F, 5F, new CubeDeformation(0.1F, -0.2F, -0.18F)) /* foot-east */,
            PartPose.offset(-2.24F, 23.2F, -3.12F));

        PartDefinition foot_negDef = root.addOrReplaceChild("foot_neg",
            CubeListBuilder.create()
                .texOffs(0, 31).addBox(-1.5F, -1F, -2.5F, 3F, 2F, 5F, new CubeDeformation(0.1F, -0.2F, -0.18F)) /* foot-west */,
            PartPose.offset(2.24F, 23.2F, -3.12F));

        return LayerDefinition.create(mesh, 128, 48);
    }

    @Override
    public void setupAnim(PenguinRenderState state) {
        super.setupAnim(state);   // resets every part to its default pose
        this.animator.animate(state);
    }
}
