package com.kaneki.mod.client;

import com.kaneki.mod.ability.KaguneAnimState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Vanilla RenderLayer for Kaneki's 3D Rinkaku Kagune on player backs.
 */
public class KaguneVanillaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public KaguneVanillaLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }

        RenderParams params = resolveParams(player, partialTicks);
        if (!params.kaguneActive && !params.enragedActive
                && params.state != KaguneAnimState.RETRACT
                && params.deployFactor <= 0.02F) {
            return;
        }

        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        KaguneTentacleRenderer.renderFromBodyOrigin(
                poseStack, buffer, packedLight, player, partialTicks,
                params.kaguneActive, params.enragedActive,
                params.state, params.animProgress,
                params.hasTarget, params.targetPos, params.deployFactor, params.actionSeq
        );
        poseStack.popPose();
    }

    public static RenderParams resolveParams(AbstractClientPlayer player, float partialTicks) {
        ClientKaguneVisualState.VisualEntry entry = ClientKaguneVisualState.get(player.getId());
        boolean kaguneActive = false;
        boolean enragedActive = false;
        KaguneAnimState state = KaguneAnimState.RETRACTED;
        float animProgress = 0.0F;
        boolean hasTarget = false;
        Vec3 targetPos = Vec3.ZERO;
        float deployFactor = 0.0F;
        int actionSeq = 0;

        Minecraft mc = Minecraft.getInstance();
        if (entry != null) {
            kaguneActive = entry.kaguneActive;
            enragedActive = entry.enragedActive;
            actionSeq = entry.actionSeq;
            long nowNano = System.nanoTime();
            float dt = entry.lastFrameNano == 0L ? 0.016F : Math.min(0.1F, (nowNano - entry.lastFrameNano) / 1_000_000_000.0F);
            entry.lastFrameNano = nowNano;

            float targetDeploy = (kaguneActive || enragedActive) ? 1.0F : 0.0F;
            entry.smoothedDeploy = Mth.lerp(Math.min(1.0F, dt * 12.0F), entry.smoothedDeploy, targetDeploy);
            deployFactor = entry.smoothedDeploy;

            state = entry.state;
            if (entry.animEndNs > entry.animStartNs) {
                if (nowNano < entry.animEndNs) {
                    double total = (double) (entry.animEndNs - entry.animStartNs);
                    animProgress = Mth.clamp((float) ((nowNano - entry.animStartNs) / total), 0.0F, 1.0F);
                } else {
                    state = enragedActive ? KaguneAnimState.ENRAGED_IDLE
                            : (kaguneActive ? KaguneAnimState.IDLE : KaguneAnimState.RETRACTED);
                    entry.state = state;
                    entry.animEndNs = 0L;
                    entry.hasTarget = false;
                }
            } else if (state == KaguneAnimState.LEAP_AIM && kaguneActive) {
                state = KaguneAnimState.LEAP_AIM;
            } else {
                state = enragedActive ? KaguneAnimState.ENRAGED_IDLE
                        : (kaguneActive ? KaguneAnimState.IDLE : KaguneAnimState.RETRACTED);
            }
            hasTarget = entry.hasTarget;
            targetPos = entry.targetPos;
        } else if (mc.player == player) {
            kaguneActive = ClientHudState.kaguneActive;
            enragedActive = ClientHudState.enragedSec > 0.05F;
            state = enragedActive ? KaguneAnimState.ENRAGED_IDLE
                    : (kaguneActive ? KaguneAnimState.IDLE : KaguneAnimState.RETRACTED);
            deployFactor = (kaguneActive || enragedActive) ? 1.0F : 0.0F;
        }

        return new RenderParams(kaguneActive, enragedActive, state, animProgress, hasTarget, targetPos, deployFactor, actionSeq);
    }

    public record RenderParams(
            boolean kaguneActive,
            boolean enragedActive,
            KaguneAnimState state,
            float animProgress,
            boolean hasTarget,
            Vec3 targetPos,
            float deployFactor,
            int actionSeq
    ) {
    }
}
