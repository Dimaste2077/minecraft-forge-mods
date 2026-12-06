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
 * Renders Ronova's towering crimson crescent-eye crests behind the player when wearing 4/4 armor.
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
        float sway = (float) Math.sin(age * (empowered ? 0.16F : 0.08F)) * (empowered ? 4.5F : 2.2F);

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();

        poseStack.pushPose();
        // In RenderPlayerEvent.Post, origin is at feet and +Y is UP
        float yShift = player.isCrouching() ? 0.85F : 1.08F;
        poseStack.translate(0.0F, yShift, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.translate(0.0F, 0.0F, 0.22F);

        float width = empowered ? 1.28F : 1.15F;
        float yTop = empowered ? 1.56F : 1.40F;
        float yBot = -0.34F;

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(WINGS_TEXTURE));
        for (int side : new int[]{-1, 1}) {
            drawUprightCrescent(poseStack, vc, side, -side * (13.0F + sway), width, yTop, yBot);
        }

        poseStack.popPose();
    }

    private static void drawUprightCrescent(PoseStack poseStack, VertexConsumer vc, int side,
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
