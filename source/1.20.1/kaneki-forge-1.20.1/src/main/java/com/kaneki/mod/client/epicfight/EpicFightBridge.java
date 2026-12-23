package com.kaneki.mod.client.epicfight;

import com.kaneki.mod.client.KaguneVanillaLayer;
import com.kaneki.mod.client.KanekiSkinVanillaLayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import yesman.epicfight.api.client.forgeevent.PatchedRenderersEvent;
import yesman.epicfight.api.client.forgeevent.PrepareModelEvent;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer;

/**
 * Safely hooks Epic Fight PatchedRenderersEvent.Modify and PrepareModelEvent only when epicfight is loaded.
 */
public final class EpicFightBridge {
    private EpicFightBridge() {}

    public static void registerIfLoaded() {
        if (ModList.get().isLoaded("epicfight")) {
            DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> ClientRegistrar::init);
        }
    }

    private static final class ClientRegistrar {
        private static void init() {
            IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
            modBus.addListener(ClientRegistrar::onModifyPatchedRenderers);
            MinecraftForge.EVENT_BUS.addListener(ClientRegistrar::onPrepareModel);
        }

        private static void onModifyPatchedRenderers(PatchedRenderersEvent.Modify event) {
            var renderer = event.get(EntityType.PLAYER);
            if (renderer instanceof PatchedLivingEntityRenderer livingRenderer) {
                livingRenderer.addPatchedLayer(KanekiSkinVanillaLayer.class, new KanekiSkinPatchedLayer());
                livingRenderer.addPatchedLayer(KaguneVanillaLayer.class, new KagunePatchedLayer());
            }
        }

        /**
         * Hides covered base player mesh parts in Epic Fight battle mode so Kaneki's full 64x64 skin
         * completely replaces the player's own skin without clipping or z-fighting.
         */
        private static void onPrepareModel(PrepareModelEvent event) {
            if (!(event.getMesh() instanceof HumanoidMesh mesh)) {
                return;
            }
            if (!(event.getEntityPatch().getOriginal() instanceof Player player)) {
                return;
            }
            KanekiSkinVanillaLayer.ArmorMask mask = KanekiSkinVanillaLayer.getArmorMask(player);
            if (!mask.any()) {
                return;
            }
            if (mask.head()) {
                mesh.head.setHidden(true);
                mesh.hat.setHidden(true);
            }
            if (mask.chest()) {
                mesh.torso.setHidden(true);
                mesh.jacket.setHidden(true);
                mesh.leftArm.setHidden(true);
                mesh.leftSleeve.setHidden(true);
                mesh.rightArm.setHidden(true);
                mesh.rightSleeve.setHidden(true);
            }
            if (mask.legs() && mask.feet()) {
                mesh.leftLeg.setHidden(true);
                mesh.leftPants.setHidden(true);
                mesh.rightLeg.setHidden(true);
                mesh.rightPants.setHidden(true);
            }
        }
    }
}
