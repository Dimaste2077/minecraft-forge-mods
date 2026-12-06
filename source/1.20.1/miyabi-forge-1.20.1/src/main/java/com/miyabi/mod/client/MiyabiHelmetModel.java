package com.miyabi.mod.client;

import com.miyabi.mod.MiyabiMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Custom 3D helmet model for Hoshimi Miyabi featuring stepped voxel fox ears.
 */
public class MiyabiHelmetModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(MiyabiMod.MODID, "miyabi_helmet"), "main");

    public final ModelPart rightEar;
    public final ModelPart leftEar;

    public MiyabiHelmetModel(ModelPart root) {
        super(root);
        this.rightEar = this.head.getChild("right_ear");
        this.leftEar = this.head.getChild("left_ear");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        // Replace empty armor head parts cleanly inside a 64x64 texture layout
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.65F)),
                PartPose.ZERO);

        // Right fox ear (viewer's left side)
        head.addOrReplaceChild("right_ear",
                CubeListBuilder.create()
                        .texOffs(0, 32)
                        .addBox(-2.0F, -4.0F, -1.0F, 4.0F, 4.0F, 2.0F)
                        .texOffs(0, 40)
                        .addBox(-1.5F, -7.0F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.05F, 0.0F, -0.18F))
                        .texOffs(0, 48)
                        .addBox(-0.5F, -7.8F, -0.5F, 1.0F, 1.0F, 1.0F)
                        .texOffs(8, 48)
                        .addBox(-2.0F, -1.0F, -1.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-2.25F, -8.35F, -0.2F, -0.05F, 0.0F, -0.18F));

        // Left fox ear (viewer's right side)
        head.addOrReplaceChild("left_ear",
                CubeListBuilder.create()
                        .texOffs(0, 32)
                        .addBox(-2.0F, -4.0F, -1.0F, 4.0F, 4.0F, 2.0F)
                        .texOffs(0, 40)
                        .addBox(-1.5F, -7.0F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.05F, 0.0F, -0.18F))
                        .texOffs(0, 48)
                        .addBox(-0.5F, -7.8F, -0.5F, 1.0F, 1.0F, 1.0F)
                        .texOffs(8, 48)
                        .addBox(1.0F, -1.0F, -1.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(2.25F, -8.35F, -0.2F, -0.05F, 0.0F, 0.18F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * Renders only the 3D fox ears aligned to an existing head pose (used by MiyabiBossRenderer).
     */
    public void renderEarsOnly(ModelPart sourceHead, PoseStack poseStack, VertexConsumer buffer,
                               int packedLight, int packedOverlay) {
        poseStack.pushPose();
        sourceHead.translateAndRotate(poseStack);
        // Reset relative to head center without double-applying head rotations on child ear parts
        this.rightEar.render(poseStack, buffer, packedLight, packedOverlay);
        this.leftEar.render(poseStack, buffer, packedLight, packedOverlay);
        poseStack.popPose();
    }
}
