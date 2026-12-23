package com.kaneki.mod.client.epicfight;

import com.kaneki.mod.client.KanekiSkinVanillaLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;

/**
 * Epic Fight PatchedLayer rendering Kaneki's full 64x64 skin (1723f4acfce17aa4.png)
 * including hat/jacket/sleeves/pants 2nd volumetric layers onto Meshes.BIPED in Battle Mode.
 */
public class KanekiSkinPatchedLayer extends PatchedLayer<
        AbstractClientPlayer,
        AbstractClientPlayerPatch<AbstractClientPlayer>,
        PlayerModel<AbstractClientPlayer>,
        KanekiSkinVanillaLayer> {

    @Override
    protected void renderLayer(AbstractClientPlayerPatch<AbstractClientPlayer> entitypatch,
                               AbstractClientPlayer player,
                               KanekiSkinVanillaLayer vanillaLayer,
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
        KanekiSkinVanillaLayer.ArmorMask mask = KanekiSkinVanillaLayer.getArmorMask(player);
        if (!mask.any()) {
            return;
        }

        HumanoidMesh biped = Meshes.BIPED.get();
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        boolean fullLegs = mask.legs() && mask.feet();

        try {
            if (mask.head() || mask.chest() || fullLegs) {
                biped.initialize();
                setAllPartsHidden(biped, true);
                if (mask.head()) {
                    biped.head.setHidden(false);
                    biped.hat.setHidden(false);
                }
                if (mask.chest()) {
                    biped.torso.setHidden(false);
                    biped.jacket.setHidden(false);
                    biped.leftArm.setHidden(false);
                    biped.leftSleeve.setHidden(false);
                    biped.rightArm.setHidden(false);
                    biped.rightSleeve.setHidden(false);
                }
                if (fullLegs) {
                    biped.leftLeg.setHidden(false);
                    biped.leftPants.setHidden(false);
                    biped.rightLeg.setHidden(false);
                    biped.rightPants.setHidden(false);
                }
                biped.draw(poseStack, buffer, RenderType.entityTranslucent(KanekiSkinVanillaLayer.KANEKI_SKIN),
                        packedLight, 1.0F, 1.0F, 1.0F, 1.0F, overlay,
                        entitypatch.getArmature(), poses);
            }

            if (mask.legs() ^ mask.feet()) {
                biped.initialize();
                setAllPartsHidden(biped, true);
                biped.leftLeg.setHidden(false);
                biped.leftPants.setHidden(false);
                biped.rightLeg.setHidden(false);
                biped.rightPants.setHidden(false);

                ResourceLocation partialTex = mask.legs()
                        ? KanekiSkinVanillaLayer.KANEKI_SKIN_LEGS
                        : KanekiSkinVanillaLayer.KANEKI_SKIN_BOOTS;
                poseStack.pushPose();
                poseStack.scale(1.003F, 1.003F, 1.003F);
                biped.draw(poseStack, buffer, RenderType.entityTranslucent(partialTex),
                        packedLight, 1.0F, 1.0F, 1.0F, 1.0F, overlay,
                        entitypatch.getArmature(), poses);
                poseStack.popPose();
            }
        } finally {
            biped.initialize();
        }
    }

    private static void setAllPartsHidden(HumanoidMesh mesh, boolean hidden) {
        mesh.head.setHidden(hidden);
        mesh.hat.setHidden(hidden);
        mesh.torso.setHidden(hidden);
        mesh.jacket.setHidden(hidden);
        mesh.leftArm.setHidden(hidden);
        mesh.leftSleeve.setHidden(hidden);
        mesh.rightArm.setHidden(hidden);
        mesh.rightSleeve.setHidden(hidden);
        mesh.leftLeg.setHidden(hidden);
        mesh.leftPants.setHidden(hidden);
        mesh.rightLeg.setHidden(hidden);
        mesh.rightPants.setHidden(hidden);
    }
}
