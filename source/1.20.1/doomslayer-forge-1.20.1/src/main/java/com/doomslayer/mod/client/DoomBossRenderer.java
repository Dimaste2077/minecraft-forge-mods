package com.doomslayer.mod.client;

import com.doomslayer.mod.entity.DoomBossEntity;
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

public class DoomBossRenderer extends GeoEntityRenderer<DoomBossEntity> {
    private static final double AURA_LOD_DIST_SQR = 2304.0D;
    private static final float[] COS_4 = new float[4];
    private static final float[] SIN_4 = new float[4];
    private static final float[] COS_6 = new float[6];
    private static final float[] SIN_6 = new float[6];

    static {
        for (int i = 0; i < 4; i++) {
            double a = (2.0 * Math.PI * i) / 4.0;
            COS_4[i] = (float) Math.cos(a);
            SIN_4[i] = (float) Math.sin(a);
        }
        for (int i = 0; i < 6; i++) {
            double a = (2.0 * Math.PI * i) / 6.0;
            COS_6[i] = (float) Math.cos(a);
            SIN_6[i] = (float) Math.sin(a);
        }
    }

    public DoomBossRenderer(EntityRendererProvider.Context context) {
        super(context, new DoomBossModel());
        this.shadowRadius = 0.55F;

        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, DoomBossEntity animatable) {
                return "right_item".equals(bone.getName()) ? animatable.getMainHandItem() : ItemStack.EMPTY;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, DoomBossEntity animatable) {
                return ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            @Override
            protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack,
                                            DoomBossEntity animatable, MultiBufferSource bufferSource,
                                            float partialTick, int packedLight, int packedOverlay) {
                if (DoomBossRenderer.this.entityRenderDispatcher.distanceToSqr(animatable) > AURA_LOD_DIST_SQR) {
                    return;
                }
                poseStack.pushPose();
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                super.renderStackForBone(poseStack, bone, stack, animatable, bufferSource, partialTick, packedLight, packedOverlay);
                poseStack.popPose();
            }
        });

        this.addRenderLayer(new HellAuraLayer(this));
    }

    private class HellAuraLayer extends GeoRenderLayer<DoomBossEntity> {
        HellAuraLayer(DoomBossRenderer parent) {
            super(parent);
        }

        @Override
        public void renderForBone(PoseStack poseStack, DoomBossEntity entity, GeoBone bone,
                                  RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (!"body".equals(bone.getName()) || entity.isInvisible()) return;
            if ((entity.getPhase() != 2 && !entity.isAirborneState())
                    || DoomBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) > AURA_LOD_DIST_SQR) {
                return;
            }

            poseStack.pushPose();
            poseStack.translate(0.0D, 0.25D, 0.28D);
            poseStack.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTick) * 1.4F));

            VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());
            Matrix4f mat = poseStack.last().pose();
            boolean p2 = entity.getPhase() == 2;
            float[] cosArr = p2 ? COS_6 : COS_4;
            float[] sinArr = p2 ? SIN_6 : SIN_4;
            for (int i = 0; i < cosArr.length; i++) {
                float cos = cosArr[i];
                float sin = sinArr[i];
                vc.vertex(mat, -0.08F * cos - 0.72F * sin, -0.08F * sin + 0.72F * cos, 0.0F).color(255, 70, 30, 210).endVertex();
                vc.vertex(mat, -1.15F * sin, 1.15F * cos, 0.02F).color(255, 190, 60, 230).endVertex();
                vc.vertex(mat, 0.08F * cos - 0.72F * sin, 0.08F * sin + 0.72F * cos, 0.0F).color(255, 70, 30, 210).endVertex();
                vc.vertex(mat, -0.56F * sin, 0.56F * cos, 0.0F).color(160, 20, 15, 180).endVertex();
            }
            poseStack.popPose();
        }
    }
}
