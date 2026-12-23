package com.juggernaut.mod.client;

import com.juggernaut.mod.entity.JuggernautBossEntity;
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

public class JuggernautBossRenderer extends GeoEntityRenderer<JuggernautBossEntity> {
    private static final double LOD_DIST_SQR = 4096.0D;

    public JuggernautBossRenderer(EntityRendererProvider.Context context) {
        super(context, new JuggernautBossModel());
        this.shadowRadius = 0.55F;

        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, JuggernautBossEntity animatable) {
                return "right_item".equals(bone.getName()) ? animatable.getMainHandItem() : ItemStack.EMPTY;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, JuggernautBossEntity animatable) {
                return ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            @Override
            protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack,
                                            JuggernautBossEntity animatable, MultiBufferSource bufferSource,
                                            float partialTick, int packedLight, int packedOverlay) {
                if (JuggernautBossRenderer.this.entityRenderDispatcher.distanceToSqr(animatable) > LOD_DIST_SQR) {
                    return;
                }
                poseStack.pushPose();
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                super.renderStackForBone(poseStack, bone, stack, animatable, bufferSource, partialTick, packedLight, packedOverlay);
                poseStack.popPose();
            }
        });

        this.addRenderLayer(new WarAuraLayer(this));
    }

    private class WarAuraLayer extends GeoRenderLayer<JuggernautBossEntity> {
        WarAuraLayer(JuggernautBossRenderer parent) {
            super(parent);
        }

        @Override
        public void renderForBone(PoseStack poseStack, JuggernautBossEntity entity, GeoBone bone,
                                  RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (!"body".equals(bone.getName()) || entity.isInvisible()
                    || JuggernautBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) > LOD_DIST_SQR) {
                return;
            }
            boolean p2 = entity.getPhase() == 2;
            boolean spinning = entity.isSpinning();
            if (!p2 && !spinning) {
                return;
            }

            poseStack.pushPose();
            if (spinning) {
                poseStack.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 42.0F));
            }
            VertexConsumer glow = bufferSource.getBuffer(RenderType.lightning());
            Matrix4f mat = poseStack.last().pose();
            float r = spinning ? 1.85F : 1.15F;
            int cr = p2 ? 245 : 255;
            int cg = p2 ? 90 : 175;
            int cb = 35;

            for (int i = 0; i < 4; i++) {
                double a0 = (Math.PI * 0.5) * i;
                double a1 = a0 + 0.9;
                glow.vertex(mat, (float) Math.cos(a0) * r, 0.25F, (float) Math.sin(a0) * r).color(cr, cg, cb, 210).endVertex();
                glow.vertex(mat, (float) Math.cos(a1) * r, 0.38F, (float) Math.sin(a1) * r).color(255, 225, 110, 235).endVertex();
                glow.vertex(mat, (float) Math.cos(a1) * (r * 0.72F), 0.32F, (float) Math.sin(a1) * (r * 0.72F)).color(210, 50, 30, 175).endVertex();
                glow.vertex(mat, (float) Math.cos(a0) * (r * 0.72F), 0.18F, (float) Math.sin(a0) * (r * 0.72F)).color(cr, cg, cb, 160).endVertex();
            }
            poseStack.popPose();
        }
    }
}
