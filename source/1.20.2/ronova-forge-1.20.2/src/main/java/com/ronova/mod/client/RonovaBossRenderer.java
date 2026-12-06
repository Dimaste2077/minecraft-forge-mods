package com.ronova.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.ronova.mod.RonovaMod;
import com.ronova.mod.entity.RonovaBossEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class RonovaBossRenderer extends HumanoidMobRenderer<RonovaBossEntity, PlayerModel<RonovaBossEntity>> {
    private static final ResourceLocation BOSS_TEXTURE =
            new ResourceLocation(RonovaMod.MODID, "textures/entity/ronova_boss.png");
    private static final ResourceLocation WINGS_TEXTURE =
            new ResourceLocation(RonovaMod.MODID, "textures/entity/ronova_wings.png");

    private static final double LOD_DIST_SQR = 4096.0D; // 64 blocks

    public RonovaBossRenderer(EntityRendererProvider.Context context) {
        // Ronova skin has 3px slim arms and fights without a physical item in hand
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.55F);
        this.addLayer(new CrimsonEyeWingsLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(RonovaBossEntity entity) {
        return BOSS_TEXTURE;
    }

    private class CrimsonEyeWingsLayer extends RenderLayer<RonovaBossEntity, PlayerModel<RonovaBossEntity>> {
        public CrimsonEyeWingsLayer(RenderLayerParent<RonovaBossEntity, PlayerModel<RonovaBossEntity>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                           RonovaBossEntity entity, float limbSwing, float limbSwingAmount,
                           float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible() || RonovaBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) > LOD_DIST_SQR) {
                return;
            }

            boolean p2 = entity.getPhase() == 2;
            boolean chan = entity.isChanneling();
            float speed = (p2 || chan) ? 0.20F : 0.12F;
            float flap = (float) Math.sin(ageInTicks * speed) * ((p2 || chan) ? 10.0F : 5.5F);

            poseStack.pushPose();
            this.getParentModel().body.translateAndRotate(poseStack);
            // In PlayerModel body space: +Z is BACK, -Y is UP
            poseStack.translate(0.0F, 0.12F, 0.16F);

            VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(WINGS_TEXTURE));
            for (int side : new int[]{-1, 1}) {
                drawWing(poseStack, vc, side,
                        -side * (26.0F + flap), -side * 22.0F,
                        1.60F, 1.05F, packedLight);
            }

            if (p2 || chan) {
                VertexConsumer glow = buffer.getBuffer(RenderType.lightning());
                Matrix4f mat = poseStack.last().pose();
                float s = p2 ? 1.25F : 1.0F;
                for (int side : new int[]{-1, 1}) {
                    glow.vertex(mat, side * 0.20F, -0.08F, 0.16F).color(190, 22, 38, 195).endVertex();
                    glow.vertex(mat, side * 1.40F * s, -0.78F * s, 0.72F).color(255, 65, 80, 230).endVertex();
                    glow.vertex(mat, side * 1.25F * s, -0.05F, 0.62F).color(220, 30, 50, 200).endVertex();
                    glow.vertex(mat, side * 0.18F, 0.22F, 0.16F).color(120, 12, 24, 165).endVertex();
                }
            }

            poseStack.popPose();
        }

        private void drawWing(PoseStack poseStack, VertexConsumer vc, int side,
                              float yawDeg, float rollDeg, float length, float height, int packedLight) {
            poseStack.pushPose();
            poseStack.translate(side * 0.14F, -0.06F, 0.02F);
            poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
            poseStack.mulPose(Axis.ZP.rotationDegrees(rollDeg));

            Matrix4f mat = poseStack.last().pose();
            Matrix3f norm = poseStack.last().normal();

            float x0 = 0.0F;
            float x1 = side * length;
            float yTop = -height * 0.62F;
            float yBot = height * 0.42F;

            int light = LightTexture.FULL_BRIGHT;
            vc.vertex(mat, x0, yTop * 0.55F, 0.0F).color(255, 255, 255, 255).uv(0.0F, 0.25F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x1, yTop, 0.0F).color(255, 255, 255, 255).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x1, yBot, 0.0F).color(255, 255, 255, 255).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x0, yBot * 0.65F, 0.0F).color(255, 255, 255, 255).uv(0.0F, 0.85F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();

            poseStack.popPose();
        }
    }
}
