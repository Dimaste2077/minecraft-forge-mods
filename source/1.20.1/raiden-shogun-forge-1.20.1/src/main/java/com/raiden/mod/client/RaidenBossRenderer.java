package com.raiden.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.raiden.mod.entity.RaidenBossEntity;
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

public class RaidenBossRenderer extends GeoEntityRenderer<RaidenBossEntity> {
    private static final int HALO_SEGS = 24;
    private static final double AURA_LOD_DIST_SQR = 2304.0D; // 48 blocks
    private static final double WEAPON_LOD_DIST_SQR = 1296.0D; // 36 blocks
    private static final float[] HALO_COS = new float[HALO_SEGS + 1];
    private static final float[] HALO_SIN = new float[HALO_SEGS + 1];
    private static final float[] SPIKE_COS = {1.0F, 0.0F, -1.0F, 0.0F};
    private static final float[] SPIKE_SIN = {0.0F, 1.0F, 0.0F, -1.0F};

    static {
        for (int i = 0; i <= HALO_SEGS; i++) {
            double a = (2.0 * Math.PI * i) / HALO_SEGS;
            HALO_COS[i] = (float) Math.cos(a);
            HALO_SIN[i] = (float) Math.sin(a);
        }
    }

    public RaidenBossRenderer(EntityRendererProvider.Context context) {
        super(context, new RaidenBossModel());
        this.shadowRadius = 0.55F;

        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, RaidenBossEntity animatable) {
                return "right_item".equals(bone.getName()) ? animatable.getMainHandItem() : ItemStack.EMPTY;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, RaidenBossEntity animatable) {
                return ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            @Override
            protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack,
                                            RaidenBossEntity animatable, MultiBufferSource bufferSource,
                                            float partialTick, int packedLight, int packedOverlay) {
                if (RaidenBossRenderer.this.entityRenderDispatcher.distanceToSqr(animatable) > WEAPON_LOD_DIST_SQR) {
                    return;
                }
                poseStack.pushPose();
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                super.renderStackForBone(poseStack, bone, stack, animatable, bufferSource, partialTick, packedLight, packedOverlay);
                poseStack.popPose();
            }
        });

        this.addRenderLayer(new ChakraHaloLayer(this));
    }

    private class ChakraHaloLayer extends GeoRenderLayer<RaidenBossEntity> {
        ChakraHaloLayer(RaidenBossRenderer parent) {
            super(parent);
        }

        @Override
        public void renderForBone(PoseStack poseStack, RaidenBossEntity entity, GeoBone bone,
                                  RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (!"chakra_halo".equals(bone.getName()) || entity.isInvisible()) return;
            if ((entity.getPhase() != 2 && !entity.isChanneling())
                    || RaidenBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) > AURA_LOD_DIST_SQR) {
                return;
            }

            poseStack.pushPose();
            float rot = (entity.tickCount + partialTick) * 1.4F;
            poseStack.mulPose(Axis.ZP.rotationDegrees(rot));

            VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());
            Matrix4f mat = poseStack.last().pose();

            float rInner = entity.getPhase() == 2 ? 1.15F : 0.85F;
            float rOuter = rInner + 0.14F;

            for (int i = 0; i < HALO_SEGS; i++) {
                float c0 = HALO_COS[i];
                float s0 = HALO_SIN[i];
                float c1 = HALO_COS[i + 1];
                float s1 = HALO_SIN[i + 1];

                vc.vertex(mat, c0 * rInner, s0 * rInner, 0).color(165, 65, 255, 220).endVertex();
                vc.vertex(mat, c0 * rOuter, s0 * rOuter, 0).color(220, 165, 255, 240).endVertex();
                vc.vertex(mat, c1 * rOuter, s1 * rOuter, 0).color(220, 165, 255, 240).endVertex();
                vc.vertex(mat, c1 * rInner, s1 * rInner, 0).color(165, 65, 255, 220).endVertex();
            }

            if (entity.getPhase() == 2) {
                float tip = rOuter + 0.72F;
                float baseIn = rOuter - 0.1F;
                for (int k = 0; k < 4; k++) {
                    float cos = SPIKE_COS[k];
                    float sin = SPIKE_SIN[k];
                    vc.vertex(mat, -0.09F * cos - rOuter * sin, -0.09F * sin + rOuter * cos, 0).color(185, 95, 255, 230).endVertex();
                    vc.vertex(mat, -tip * sin, tip * cos, 0).color(245, 210, 255, 255).endVertex();
                    vc.vertex(mat, 0.09F * cos - rOuter * sin, 0.09F * sin + rOuter * cos, 0).color(185, 95, 255, 230).endVertex();
                    vc.vertex(mat, -baseIn * sin, baseIn * cos, 0).color(130, 40, 210, 200).endVertex();
                }
            }

            poseStack.popPose();
        }
    }
}
