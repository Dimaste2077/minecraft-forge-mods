package com.arlecchino.mod.client;

import com.arlecchino.mod.entity.ArlecchinoBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class ArlecchinoBossRenderer extends GeoEntityRenderer<ArlecchinoBossEntity> {
    private static final double AURA_LOD_DIST_SQR = 2304.0D;

    public ArlecchinoBossRenderer(EntityRendererProvider.Context context) {
        super(context, new ArlecchinoBossModel());
        this.shadowRadius = 0.55F;

        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, ArlecchinoBossEntity animatable) {
                return "right_item".equals(bone.getName()) ? animatable.getMainHandItem() : ItemStack.EMPTY;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, ArlecchinoBossEntity animatable) {
                return ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            @Override
            protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack,
                                            ArlecchinoBossEntity animatable, MultiBufferSource bufferSource,
                                            float partialTick, int packedLight, int packedOverlay) {
                if (ArlecchinoBossRenderer.this.entityRenderDispatcher.distanceToSqr(animatable) > AURA_LOD_DIST_SQR) {
                    return;
                }
                poseStack.pushPose();
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                super.renderStackForBone(poseStack, bone, stack, animatable, bufferSource, partialTick, packedLight, packedOverlay);
                poseStack.popPose();
            }
        });

        this.addRenderLayer(new BalemoonWingsLayer(this));
    }

    private class BalemoonWingsLayer extends GeoRenderLayer<ArlecchinoBossEntity> {
        BalemoonWingsLayer(ArlecchinoBossRenderer parent) {
            super(parent);
        }

        @Override
        public void renderForBone(PoseStack poseStack, ArlecchinoBossEntity entity, GeoBone bone,
                                  RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (entity.isInvisible() || ArlecchinoBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) > AURA_LOD_DIST_SQR) {
                return;
            }
            boolean p2 = entity.getPhase() == 2;
            if (!p2 && !entity.isBlockingStance()) {
                return;
            }

            String name = bone.getName();
            int side;
            float len;
            if ("wing_top_r".equals(name)) {
                side = -1;
                len = 1.75F;
            } else if ("wing_top_l".equals(name)) {
                side = 1;
                len = 1.75F;
            } else if (p2 && "wing_mid_r".equals(name)) {
                side = -1;
                len = 2.15F;
            } else if (p2 && "wing_mid_l".equals(name)) {
                side = 1;
                len = 2.15F;
            } else if (p2 && "wing_low_r".equals(name)) {
                side = -1;
                len = 1.75F;
            } else if (p2 && "wing_low_l".equals(name)) {
                side = 1;
                len = 1.75F;
            } else {
                return;
            }

            VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());
            Matrix4f mat = poseStack.last().pose();
            float x0 = 0.0F;
            float x1 = side * len * 0.45F;
            float x2 = side * len;
            vc.vertex(mat, x0, 0.22F, 0.0F).color(210, 22, 42, 200).endVertex();
            vc.vertex(mat, x1, 0.34F, 0.04F).color(255, 68, 76, 220).endVertex();
            vc.vertex(mat, x2, 0.04F, 0.06F).color(140, 12, 24, 175).endVertex();
            vc.vertex(mat, x1, -0.14F, 0.02F).color(45, 6, 12, 210).endVertex();
        }
    }
}
