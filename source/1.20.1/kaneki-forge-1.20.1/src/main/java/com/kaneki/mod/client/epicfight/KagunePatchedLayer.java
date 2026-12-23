package com.kaneki.mod.client.epicfight;

import com.kaneki.mod.ability.KaguneAnimState;
import com.kaneki.mod.client.KaguneTentacleRenderer;
import com.kaneki.mod.client.KaguneVanillaLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;
import yesman.epicfight.model.armature.HumanoidArmature;

/**
 * Epic Fight PatchedLayer anchoring Kaneki's 3D Rinkaku Kagune to HumanoidArmature.chest.
 */
public class KagunePatchedLayer extends PatchedLayer<
        AbstractClientPlayer,
        AbstractClientPlayerPatch<AbstractClientPlayer>,
        PlayerModel<AbstractClientPlayer>,
        KaguneVanillaLayer> {

    @Override
    protected void renderLayer(AbstractClientPlayerPatch<AbstractClientPlayer> entitypatch,
                               AbstractClientPlayer player,
                               KaguneVanillaLayer vanillaLayer,
                               PoseStack poseStack,
                               MultiBufferSource buffer,
                               int packedLight,
                               OpenMatrix4f[] poses,
                               float bob,
                               float yRot,
                               float xRot,
                               float partialTicks) {
        if (player.isInvisible()) {
            return;
        }
        if (!(entitypatch.getArmature() instanceof HumanoidArmature armature)) {
            return;
        }

        KaguneVanillaLayer.RenderParams params = KaguneVanillaLayer.resolveParams(player, partialTicks);
        if (!params.kaguneActive() && !params.enragedActive()
                && params.state() != KaguneAnimState.RETRACT
                && params.deployFactor() <= 0.02F) {
            return;
        }

        OpenMatrix4f modelMatrix = new OpenMatrix4f()
                .scale(new Vec3f(-1.0F, -1.0F, 1.0F))
                .translate(new Vec3f(0.0F, -0.35F, 0.0F))
                .mulFront(poses[armature.chest.getId()]);

        poseStack.pushPose();
        MathUtils.mulStack(poseStack, modelMatrix);
        KaguneTentacleRenderer.renderFromBodyOrigin(
                poseStack, buffer, packedLight, player, partialTicks,
                params.kaguneActive(), params.enragedActive(),
                params.state(), params.animProgress(),
                params.hasTarget(), params.targetPos(), params.deployFactor(), params.actionSeq()
        );
        poseStack.popPose();
    }
}
