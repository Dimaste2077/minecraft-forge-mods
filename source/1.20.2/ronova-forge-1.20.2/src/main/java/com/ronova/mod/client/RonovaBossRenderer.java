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
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.55F);
        this.addLayer(new CrimsonCrescentWingsLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(RonovaBossEntity entity) {
        return BOSS_TEXTURE;
    }

    private class CrimsonCrescentWingsLayer extends RenderLayer<RonovaBossEntity, PlayerModel<RonovaBossEntity>> {
        public CrimsonCrescentWingsLayer(RenderLayerParent<RonovaBossEntity, PlayerModel<RonovaBossEntity>> parent) {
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
            float speed = (p2 || chan) ? 0.16F : 0.08F;
            float sway = (float) Math.sin(ageInTicks * speed) * ((p2 || chan) ? 4.5F : 2.2F);

            poseStack.pushPose();
            this.getParentModel().body.translateAndRotate(poseStack);
            // In PlayerModel body space: +Z is BACK, -Y is UP, +Y is DOWN
            poseStack.translate(0.0F, 0.35F, 0.22F);

            VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(WINGS_TEXTURE));
            float width = (p2 || chan) ? 1.32F : 1.20F;
            float yTop = (p2 || chan) ? -1.62F : -1.48F;
            float yBot = 0.36F;

            for (int side : new int[]{-1, 1}) {
                drawUprightCrescent(poseStack, vc, side, -side * (13.0F + sway), width, yTop, yBot);
            }

            poseStack.popPose();
        }

        private void drawUprightCrescent(PoseStack poseStack, VertexConsumer vc, int side,
                                         float yawDeg, float width, float yTop, float yBot) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));

            Matrix4f mat = poseStack.last().pose();
            Matrix3f norm = poseStack.last().normal();

            float x0 = side * 0.04F;
            float x1 = side * width;
            int light = LightTexture.FULL_BRIGHT;

            vc.vertex(mat, x0, yTop, 0.0F).color(255, 255, 255, 255).uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x1, yTop, 0.0F).color(255, 255, 255, 255).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x1, yBot, 0.0F).color(255, 255, 255, 255).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x0, yBot, 0.0F).color(255, 255, 255, 255).uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();

            poseStack.popPose();
        }
    }
}
