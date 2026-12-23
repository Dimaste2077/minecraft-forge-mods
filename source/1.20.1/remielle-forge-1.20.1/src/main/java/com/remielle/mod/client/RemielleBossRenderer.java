package com.remielle.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.remielle.mod.RemielleMod;
import com.remielle.mod.entity.RemielleBossEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class RemielleBossRenderer extends GeoEntityRenderer<RemielleBossEntity> {
    private static final ResourceLocation WINGS_TEXTURE =
            new ResourceLocation(RemielleMod.MODID, "textures/entity/remielle_wings.png");
    private static final double LOD_DIST_SQR = 4096.0D;

    public RemielleBossRenderer(EntityRendererProvider.Context context) {
        super(context, new RemielleBossModel());
        this.shadowRadius = 0.55F;

        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, RemielleBossEntity animatable) {
                if ("right_item".equals(bone.getName())) return animatable.getMainHandItem();
                if ("left_item".equals(bone.getName())) return animatable.getOffhandItem();
                return ItemStack.EMPTY;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, RemielleBossEntity animatable) {
                return "left_item".equals(bone.getName())
                        ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                        : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            @Override
            protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack,
                                            RemielleBossEntity animatable, MultiBufferSource bufferSource,
                                            float partialTick, int packedLight, int packedOverlay) {
                if (RemielleBossRenderer.this.entityRenderDispatcher.distanceToSqr(animatable) > LOD_DIST_SQR) {
                    return;
                }
                poseStack.pushPose();
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                super.renderStackForBone(poseStack, bone, stack, animatable, bufferSource, partialTick, packedLight, packedOverlay);
                poseStack.popPose();
            }
        });

        this.addRenderLayer(new WingsLayer(this));
    }

    private class WingsLayer extends GeoRenderLayer<RemielleBossEntity> {
        WingsLayer(RemielleBossRenderer parent) {
            super(parent);
        }

        @Override
        public void renderForBone(PoseStack poseStack, RemielleBossEntity entity, GeoBone bone,
                                  RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (entity.isInvisible() || RemielleBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) > LOD_DIST_SQR) {
                return;
            }
            String name = bone.getName();
            if ("wings_anchor".equals(name) && (entity.getPhase() == 2 || entity.isChanneling())) {
                VertexConsumer glow = bufferSource.getBuffer(RenderType.lightning());
                Matrix4f mat = poseStack.last().pose();
                float s = entity.getPhase() == 2 ? 1.35F : 1.0F;
                for (int side : new int[]{-1, 1}) {
                    glow.vertex(mat, side * 0.22F, 0.10F, 0.18F).color(190, 65, 245, 195).endVertex();
                    glow.vertex(mat, side * 1.35F * s, 0.68F * s, 0.75F).color(250, 120, 220, 240).endVertex();
                    glow.vertex(mat, side * 1.15F * s, 0.05F, 0.65F).color(215, 70, 165, 210).endVertex();
                    glow.vertex(mat, side * 0.20F, -0.22F, 0.18F).color(145, 40, 210, 165).endVertex();
                }
                return;
            }

            int side;
            boolean upper;
            if ("wing_upper_r".equals(name)) {
                side = -1;
                upper = true;
            } else if ("wing_upper_l".equals(name)) {
                side = 1;
                upper = true;
            } else if ("wing_lower_r".equals(name)) {
                side = -1;
                upper = false;
            } else if ("wing_lower_l".equals(name)) {
                side = 1;
                upper = false;
            } else {
                return;
            }

            float length = upper ? 1.45F : 1.10F;
            float height = upper ? 0.92F : 0.70F;
            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(WINGS_TEXTURE));
            Matrix4f mat = poseStack.last().pose();
            Matrix3f norm = poseStack.last().normal();

            float x0 = 0.0F;
            float x1 = side * length;
            // In GeckoLib bone space +Y is UP, -Y is DOWN
            float yTopIn = height * 0.35F;
            float yTopOut = height * 0.78F;
            float yBotOut = -height * 0.38F;
            float yBotIn = -height * 0.22F;

            vc.vertex(mat, x0, yTopIn, 0.0F).color(255, 255, 255, 255).uv(0.0F, 0.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(Math.max(packedLight, 0x00A000A0))
                    .normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x1, yTopOut, 0.18F).color(255, 255, 255, 255).uv(1.0F, 0.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                    .normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x1, yBotOut, 0.18F).color(255, 255, 255, 255).uv(1.0F, 1.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                    .normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x0, yBotIn, 0.0F).color(255, 255, 255, 255).uv(0.0F, 1.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(Math.max(packedLight, 0x00A000A0))
                    .normal(norm, 0, 0, 1).endVertex();
        }
    }
}
