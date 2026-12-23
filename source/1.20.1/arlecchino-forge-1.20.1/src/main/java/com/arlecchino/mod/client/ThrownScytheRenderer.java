package com.arlecchino.mod.client;

import com.arlecchino.mod.entity.ThrownScytheEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

public class ThrownScytheRenderer extends GeoEntityRenderer<ThrownScytheEntity> {
    public ThrownScytheRenderer(EntityRendererProvider.Context context) {
        super(context, new ThrownScytheModel());

        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, ThrownScytheEntity animatable) {
                return "scythe_pivot".equals(bone.getName()) ? animatable.getItem() : ItemStack.EMPTY;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, ThrownScytheEntity animatable) {
                return ItemDisplayContext.NONE;
            }

            @Override
            protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack,
                                            ThrownScytheEntity animatable, MultiBufferSource bufferSource,
                                            float partialTick, int packedLight, int packedOverlay) {
                poseStack.pushPose();
                poseStack.scale(1.75F, 1.75F, 1.75F);
                if (animatable.isSpinning()) {
                    poseStack.mulPose(Axis.ZP.rotationDegrees(72.0F));
                    poseStack.translate(0.0D, -0.32D, 0.0D);
                } else {
                    poseStack.translate(0.0D, 0.14D, 0.0D);
                    poseStack.mulPose(Axis.XP.rotationDegrees(155.0F));
                }
                super.renderStackForBone(poseStack, bone, stack, animatable, bufferSource,
                        partialTick, LightTexture.FULL_BRIGHT, packedOverlay);
                poseStack.popPose();
            }
        });
    }

    @Override
    public void preRender(PoseStack poseStack, ThrownScytheEntity entity, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender,
                partialTick, LightTexture.FULL_BRIGHT, packedOverlay, red, green, blue, alpha);
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getYRot()));
    }
}
