package com.ronova.mod.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ronova.mod.client.RonovaPlayerWingsRenderer;
import com.ronova.mod.client.RonovaWingsVanillaLayer;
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
 * Epic Fight PatchedLayer attaching Ronova's rear crescent wings to HumanoidArmature.chest.
 */
public class RonovaWingsPatchedLayer extends PatchedLayer<
        AbstractClientPlayer,
        AbstractClientPlayerPatch<AbstractClientPlayer>,
        PlayerModel<AbstractClientPlayer>,
        RonovaWingsVanillaLayer> {

    @Override
    protected void renderLayer(AbstractClientPlayerPatch<AbstractClientPlayer> entitypatch,
                               AbstractClientPlayer player,
                               RonovaWingsVanillaLayer vanillaLayer,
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
        RonovaPlayerWingsRenderer.renderFromBodyOrigin(poseStack, buffer, player, partialTicks);
        poseStack.popPose();
    }
}
