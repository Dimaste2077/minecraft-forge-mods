package com.remielle.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.remielle.mod.RemielleMod;
import com.remielle.mod.entity.RemielleBossEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class RemielleBossRenderer extends HumanoidMobRenderer<RemielleBossEntity, PlayerModel<RemielleBossEntity>> {
    private static final ResourceLocation BOSS_TEXTURE =
            new ResourceLocation(RemielleMod.MODID, "textures/entity/remielle_boss.png");
    private static final ResourceLocation WINGS_TEXTURE =
            new ResourceLocation(RemielleMod.MODID, "textures/entity/remielle_wings.png");

    private static final double LOD_DIST_SQR = 4096.0D; // 64 blocks

    public RemielleBossRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.55F);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                               RemielleBossEntity entity, float limbSwing, float limbSwingAmount,
                               float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
                if (RemielleBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) <= LOD_DIST_SQR) {
                    super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount,
                            partialTicks, ageInTicks, netHeadYaw, headPitch);
                }
            }
        });
        this.addLayer(new WingsLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(RemielleBossEntity entity) {
        return BOSS_TEXTURE;
    }

    private class WingsLayer extends RenderLayer<RemielleBossEntity, PlayerModel<RemielleBossEntity>> {
        public WingsLayer(RenderLayerParent<RemielleBossEntity, PlayerModel<RemielleBossEntity>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                           RemielleBossEntity entity, float limbSwing, float limbSwingAmount,
                           float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible() || RemielleBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) > LOD_DIST_SQR) {
                return;
            }

            boolean p2 = entity.getPhase() == 2;
            boolean chan = entity.isChanneling();
            float speed = (p2 || chan) ? 0.24F : 0.14F;
            float flap = (float) Math.sin(ageInTicks * speed) * ((p2 || chan) ? 14.0F : 7.5F);

            poseStack.pushPose();
            this.getParentModel().body.translateAndRotate(poseStack);
            // In PlayerModel body space: +Z is strictly her BACK, -Y is UP, +Y is DOWN
            poseStack.translate(0.0F, 0.16F, 0.16F);

            VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(WINGS_TEXTURE));
            for (int side : new int[]{-1, 1}) {
                // Upper larger pair (angled backward via -side*yawDeg and upward via -side*24)
                drawWing(poseStack, vc, side,
                        -side * (28.0F + flap), -side * 24.0F,
                        1.45F, 0.92F, packedLight, true);

                // Lower swept pair (angled backward and slightly downward)
                drawWing(poseStack, vc, side,
                        -side * (22.0F + flap * 0.7F), side * 16.0F,
                        1.10F, 0.70F, packedLight, false);
            }

            if (p2 || chan) {
                VertexConsumer glow = buffer.getBuffer(RenderType.lightning());
                Matrix4f mat = poseStack.last().pose();
                float s = p2 ? 1.35F : 1.0F;
                for (int side : new int[]{-1, 1}) {
                    // Glowing Lumen wing arcs trailing behind her back (+Z)
                    glow.vertex(mat, side * 0.22F, -0.10F, 0.18F).color(190, 65, 245, 195).endVertex();
                    glow.vertex(mat, side * 1.35F * s, -0.68F * s, 0.75F).color(250, 120, 220, 240).endVertex();
                    glow.vertex(mat, side * 1.15F * s, -0.05F, 0.65F).color(215, 70, 165, 210).endVertex();
                    glow.vertex(mat, side * 0.20F, 0.22F, 0.18F).color(145, 40, 210, 165).endVertex();
                }
            }

            poseStack.popPose();
        }

        private void drawWing(PoseStack poseStack, VertexConsumer vc, int side,
                              float yawDeg, float rollDeg, float length, float height,
                              int packedLight, boolean upper) {
            poseStack.pushPose();
            poseStack.translate(side * 0.14F, upper ? -0.04F : 0.18F, 0.02F);
            poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
            poseStack.mulPose(Axis.ZP.rotationDegrees(rollDeg));

            Matrix4f mat = poseStack.last().pose();
            Matrix3f norm = poseStack.last().normal();

            float x0 = 0.0F;
            float x1 = side * length;
            float yTopIn = -height * 0.35F;   // -Y is UP
            float yTopOut = -height * 0.78F;
            float yBotOut = height * 0.38F;   // +Y is DOWN
            float yBotIn = height * 0.22F;

            // Main wing plane (angled backward +Z)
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

            poseStack.popPose();
        }
    }
}
