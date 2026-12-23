package com.miyabi.mod.client;

import com.miyabi.mod.MiyabiMod;
import com.miyabi.mod.entity.MiyabiBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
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

public class MiyabiBossRenderer extends GeoEntityRenderer<MiyabiBossEntity> {
    private static final ResourceLocation EARS_TEXTURE =
            new ResourceLocation(MiyabiMod.MODID, "textures/models/armor/miyabi_helmet_layer.png");
    private static final ResourceLocation SPIRIT_TEXTURE =
            new ResourceLocation(MiyabiMod.MODID, "textures/entity/tailless_spirit.png");
    private static final double LOD_DIST_SQR = 2304.0D; // 48 blocks

    public MiyabiBossRenderer(EntityRendererProvider.Context context) {
        super(context, new MiyabiBossModel());
        this.shadowRadius = 0.55F;

        // Held 3D katana anchored to the GeckoLib right_item bone
        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, MiyabiBossEntity animatable) {
                return "right_item".equals(bone.getName()) ? animatable.getMainHandItem() : ItemStack.EMPTY;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, MiyabiBossEntity animatable) {
                return ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            @Override
            protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack,
                                            MiyabiBossEntity animatable, MultiBufferSource bufferSource,
                                            float partialTick, int packedLight, int packedOverlay) {
                if (MiyabiBossRenderer.this.entityRenderDispatcher.distanceToSqr(animatable) > LOD_DIST_SQR) {
                    return;
                }
                poseStack.pushPose();
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                super.renderStackForBone(poseStack, bone, stack, animatable, bufferSource, partialTick, packedLight, packedOverlay);
                poseStack.popPose();
            }
        });

        // Stepped voxel fox ears + floating Tailless spirit attached to animated GeckoLib bones
        this.addRenderLayer(new BossDetailsLayer(
                this,
                new MiyabiHelmetModel(context.bakeLayer(MiyabiHelmetModel.LAYER_LOCATION))
        ));
    }

    private class BossDetailsLayer extends GeoRenderLayer<MiyabiBossEntity> {
        private final MiyabiHelmetModel earModel;

        BossDetailsLayer(MiyabiBossRenderer parent, MiyabiHelmetModel earModel) {
            super(parent);
            this.earModel = earModel;
        }

        @Override
        public void renderForBone(PoseStack poseStack, MiyabiBossEntity entity, GeoBone bone,
                                  RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (entity.isInvisible()) return;

            String name = bone.getName();
            if ("head".equals(name)) {
                poseStack.pushPose();
                // Flip from GeckoLib Y-up to Vanilla ModelPart Y-down for the head's ear offsets
                poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
                VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(EARS_TEXTURE));
                int ov = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
                this.earModel.rightEar.render(poseStack, vc, packedLight, ov);
                this.earModel.leftEar.render(poseStack, vc, packedLight, ov);
                poseStack.popPose();
            } else if ("spirit_anchor".equals(name)
                    && MiyabiBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) <= LOD_DIST_SQR) {
                poseStack.pushPose();
                poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                float scale = entity.getPhase() == 2 ? 0.62F : 0.48F;
                poseStack.scale(scale, scale, scale);

                VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(SPIRIT_TEXTURE));
                Matrix4f mat = poseStack.last().pose();
                Matrix3f norm = poseStack.last().normal();

                vc.vertex(mat, -0.5F, -0.5F, 0.0F).color(255, 255, 255, 255).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
                vc.vertex(mat, 0.5F, -0.5F, 0.0F).color(255, 255, 255, 255).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
                vc.vertex(mat, 0.5F, 0.5F, 0.0F).color(255, 255, 255, 255).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
                vc.vertex(mat, -0.5F, 0.5F, 0.0F).color(255, 255, 255, 255).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
                poseStack.popPose();
            }
        }
    }
}
