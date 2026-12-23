package com.kaneki.mod.client;

import com.kaneki.mod.ability.KanekiAbilities;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * Renders a crisp crimson targeting arc and landing/grab marker in the world while holding the Leap key.
 */
public final class KanekiLeapAimRenderer {
    private KanekiLeapAimRenderer() {}

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientHudState.leapAiming || !ClientHudState.kaguneActive
                || mc.player.isSpectator()) {
            return;
        }

        KanekiAbilities.AimResult aim = KanekiAbilities.resolveAimTarget(mc.level, mc.player, KanekiAbilities.LEAP_AIM_RANGE);
        Vec3 camPos = event.getCamera().getPosition();
        float partial = event.getPartialTick();

        Vec3 playerEye = mc.player.getEyePosition(partial);
        Vec3 start = playerEye.add(0.0D, -0.35D, 0.0D);
        Vec3 end = aim.targetPos();
        boolean enemyTarget = aim.hitType() == HitResult.Type.ENTITY;

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.lineWidth(3.0F);

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        Matrix4f mat = poseStack.last().pose();

        // 1. Trajectory arc from player to target
        buf.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        int segs = 20;
        double archHeight = Math.min(1.4D, start.distanceTo(end) * 0.08D);
        Vec3 prev = start;
        for (int i = 1; i <= segs; i++) {
            double t = (double) i / segs;
            Vec3 cur = start.lerp(end, t).add(0.0D, Math.sin(t * Math.PI) * archHeight, 0.0D);
            int r = enemyTarget ? 255 : 230;
            int g = enemyTarget ? 85 : 35;
            int b = enemyTarget ? 95 : 55;
            int a = (int) (130 + 115 * Math.sin(t * Math.PI));
            buf.vertex(mat, (float) prev.x, (float) prev.y, (float) prev.z).color(r, g, b, a).endVertex();
            buf.vertex(mat, (float) cur.x, (float) cur.y, (float) cur.z).color(r, g, b, a).endVertex();
            prev = cur;
        }

        // 2. Pulsing target ring & crosshair diamond at landing/lock-on point
        double pulse = 0.55D + 0.10D * Math.sin(System.nanoTime() / 120_000_000.0D);
        double ringY = end.y + (aim.hitType() == HitResult.Type.BLOCK ? 0.05D : 0.0D);
        int ringSegs = 24;
        for (int i = 0; i < ringSegs; i++) {
            double a0 = (2.0D * Math.PI * i) / ringSegs;
            double a1 = (2.0D * Math.PI * (i + 1)) / ringSegs;
            float x0 = (float) (end.x + Math.cos(a0) * pulse);
            float z0 = (float) (end.z + Math.sin(a0) * pulse);
            float x1 = (float) (end.x + Math.cos(a1) * pulse);
            float z1 = (float) (end.z + Math.sin(a1) * pulse);
            buf.vertex(mat, x0, (float) ringY, z0).color(255, 50, 75, 240).endVertex();
            buf.vertex(mat, x1, (float) ringY, z1).color(255, 50, 75, 240).endVertex();
        }
        // Vertical crimson beacon spire at target center
        buf.vertex(mat, (float) end.x, (float) ringY, (float) end.z).color(255, 90, 110, 255).endVertex();
        buf.vertex(mat, (float) end.x, (float) (ringY + 0.85D), (float) end.z).color(160, 15, 35, 100).endVertex();
        tess.end();

        RenderSystem.lineWidth(1.0F);
        RenderSystem.disableBlend();
        poseStack.popPose();
    }
}
