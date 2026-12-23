package com.remielle.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.remielle.mod.RemielleMod;
import com.remielle.mod.ability.RemielleAbilities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Renders Remielle's 4 Lumen Refraction wings strictly behind PlayerModel.body / Epic Fight chest bone.
 */
public class RemiellePlayerWingsRenderer {
    private static final ResourceLocation WINGS_TEXTURE =
            new ResourceLocation(RemielleMod.MODID, "textures/entity/remielle_wings.png");
    private static final double LOD_DIST_SQR = 2304.0D;
    private static final long ANIM_ORIGIN_NS = System.nanoTime();

    public static void renderFromBodyOrigin(PoseStack poseStack, MultiBufferSource buffer,
                                            Player player, float partialTicks) {
        if (player.isInvisible() || !RemielleAbilities.hasFullArmorSet(player)) {
            return;
        }
        if (ClientHudState.wingSec <= 0.05F && !ClientHudState.flightActive) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player != player && mc.player.distanceToSqr(player) > LOD_DIST_SQR) {
            return;
        }

        double sec = (System.nanoTime() - ANIM_ORIGIN_NS) / 1_000_000_000.0D;
        float upperBeat = (float) Math.sin(sec * 3.8D) * 7.5F;
        float lowerBeat = (float) Math.sin(sec * 3.8D - 0.6D) * 6.0F;

        poseStack.pushPose();
        // PlayerModel.body has origin at shoulders with +Y DOWN and +Z BACK.
        // Move down 0.36 to upper back and +0.20 behind torso, then flip Z 180 deg so +Y is UP.
        poseStack.translate(0.0F, 0.36F, 0.20F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(WINGS_TEXTURE));
        for (int side : new int[]{-1, 1}) {
            drawWingPair(poseStack, vc, side, true, 0.24F, -side * (16.0F + upperBeat), 12.0F);
            drawWingPair(poseStack, vc, side, false, -0.02F, -side * (20.0F + lowerBeat), -14.0F);
        }

        poseStack.popPose();
    }

    private static void drawWingPair(PoseStack poseStack, VertexConsumer vc, int side, boolean upper,
                                     float yOffset, float yawDeg, float rollDeg) {
        poseStack.pushPose();
        poseStack.translate(side * 0.12F, yOffset, upper ? 0.0F : 0.03F);
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * rollDeg));

        float length = upper ? 1.38F : 1.05F;
        float height = upper ? 0.88F : 0.66F;
        float x1 = side * length;

        Matrix4f mat = poseStack.last().pose();
        Matrix3f norm = poseStack.last().normal();
        int light = LightTexture.FULL_BRIGHT;

        vc.vertex(mat, 0.0F, height * 0.35F, 0.0F).color(255, 255, 255, 255).uv(0.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, x1, height * 0.78F, 0.18F).color(255, 255, 255, 255).uv(1.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, x1, -height * 0.38F, 0.18F).color(255, 255, 255, 255).uv(1.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, 0.0F, -height * 0.22F, 0.0F).color(255, 255, 255, 255).uv(0.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();

        poseStack.popPose();
    }
}
