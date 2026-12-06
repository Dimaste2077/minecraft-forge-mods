package com.ronova.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.ronova.mod.RonovaMod;
import com.ronova.mod.ability.RonovaAbilities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderPlayerEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Renders Ronova's crimson eye wings behind the player when wearing the full 4/4 armor set.
 */
public class RonovaPlayerWingsRenderer {
    private static final ResourceLocation WINGS_TEXTURE =
            new ResourceLocation(RonovaMod.MODID, "textures/entity/ronova_wings.png");
    private static final double LOD_DIST_SQR = 2304.0D; // 48 blocks

    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        if (player.isInvisible() || !RonovaAbilities.hasFullArmorSet(player)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.distanceToSqr(player) > LOD_DIST_SQR) {
            return;
        }

        boolean empowered = (mc.player == player)
                && (ClientHudState.wingsSec > 0.05F || ClientHudState.shadowSec > 0.05F);
        float age = player.tickCount + event.getPartialTick();
        float bodyYaw = player.yBodyRotO + (player.yBodyRot - player.yBodyRotO) * event.getPartialTick();
        float flap = (float) Math.sin(age * (empowered ? 0.22F : 0.11F)) * (empowered ? 10.0F : 4.5F);

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();

        poseStack.pushPose();
        float yShift = player.isCrouching() ? 1.02F : 1.28F;
        poseStack.translate(0.0F, yShift, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.translate(0.0F, 0.0F, 0.18F);

        float length = empowered ? 1.55F : 1.15F;
        float height = empowered ? 1.00F : 0.74F;

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(WINGS_TEXTURE));
        for (int side : new int[]{-1, 1}) {
            drawWing(poseStack, vc, side, -side * (28.0F + flap), -side * 22.0F, length, height);
        }

        if (empowered) {
            VertexConsumer glow = buffer.getBuffer(RenderType.lightning());
            Matrix4f mat = poseStack.last().pose();
            for (int side : new int[]{-1, 1}) {
                glow.vertex(mat, side * 0.18F, -0.06F, 0.04F).color(210, 26, 44, 185).endVertex();
                glow.vertex(mat, side * 1.35F, -0.70F, 0.56F).color(255, 72, 86, 220).endVertex();
                glow.vertex(mat, side * 1.20F, 0.02F, 0.48F).color(220, 32, 52, 190).endVertex();
                glow.vertex(mat, side * 0.16F, 0.22F, 0.04F).color(130, 12, 24, 155).endVertex();
            }
        }

        poseStack.popPose();
    }

    private static void drawWing(PoseStack poseStack, VertexConsumer vc, int side,
                                 float yawDeg, float rollDeg, float length, float height) {
        poseStack.pushPose();
        poseStack.translate(side * 0.12F, -0.05F, 0.02F);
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
