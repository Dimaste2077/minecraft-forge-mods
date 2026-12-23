package com.remielle.mod.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.remielle.mod.client.RemiellePlayerWingsRenderer;
import com.remielle.mod.client.RemielleWingsVanillaLayer;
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
 * Epic Fight PatchedLayer rigidly binding Remielle's wings to HumanoidArmature.chest
 * so they rotate naturally with torso twists during dual-blade combos.
 */
public class RemielleWingsPatchedLayer extends PatchedLayer<
        AbstractClientPlayer,
        AbstractClientPlayerPatch<AbstractClientPlayer>,
        PlayerModel<AbstractClientPlayer>,
        RemielleWingsVanillaLayer> {

    @Override
    protected void renderLayer(AbstractClientPlayerPatch<AbstractClientPlayer> entitypatch,
                               AbstractClientPlayer player,
                               RemielleWingsVanillaLayer vanillaLayer,
                               PoseStack poseStack,
                               MultiBufferSource buffer,
                               int packedLight,
                               OpenMatrix4f[] poses,
                               float bob,
                               float yRot,
                               float xRot,
                               float partialTicks) {
        if (!(entitypatch.getArmature() instanceof HumanoidArmature armature)) {
            return;
        }
        OpenMatrix4f modelMatrix = new OpenMatrix4f()
                .scale(new Vec3f(-1.0F, -1.0F, 1.0F))
                .translate(new Vec3f(0.0F, -0.35F, 0.0F))
                .mulFront(poses[armature.chest.getId()]);

        poseStack.pushPose();
        MathUtils.mulStack(poseStack, modelMatrix);
        RemiellePlayerWingsRenderer.renderFromBodyOrigin(poseStack, buffer, player, partialTicks);
        poseStack.popPose();
    }
}
