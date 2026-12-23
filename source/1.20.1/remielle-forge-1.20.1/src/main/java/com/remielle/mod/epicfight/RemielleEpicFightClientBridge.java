package com.remielle.mod.epicfight;

import com.remielle.mod.client.RemielleWingsVanillaLayer;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import yesman.epicfight.api.client.forgeevent.PatchedRenderersEvent;
import yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer;

/**
 * Safely attaches Remielle's wings to Epic Fight PatchedLivingEntityRenderer when epicfight is loaded.
 */
public final class RemielleEpicFightClientBridge {
    private RemielleEpicFightClientBridge() {}

    public static void registerIfLoaded(IEventBus modBus) {
        if (ModList.get().isLoaded("epicfight")) {
            DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> modBus.addListener(Hooks::onModifyPatchedRenderers));
        }
    }

    private static final class Hooks {
        private static void onModifyPatchedRenderers(PatchedRenderersEvent.Modify event) {
            var renderer = event.get(EntityType.PLAYER);
            if (renderer instanceof PatchedLivingEntityRenderer livingRenderer) {
                livingRenderer.addPatchedLayer(RemielleWingsVanillaLayer.class, new RemielleWingsPatchedLayer());
            }
        }
    }
}
