package com.remielle.mod.epicfight;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

public final class RemielleEpicFightBridge {
    public enum SkillAnim {
        CRESCENT_STEP,
        LUMINIZE_BURST,
        AIR_DASH,
        WING_SOAR,
        WING_DIVE
    }

    private RemielleEpicFightBridge() {}

    public static void register(IEventBus modEventBus) {
        if (!ModList.get().isLoaded("epicfight")) return;
        Hooks.register(modEventBus);
    }

    public static void playSkill(ServerPlayer player, SkillAnim skill) {
        if (!ModList.get().isLoaded("epicfight") || player == null || skill == null) return;
        Hooks.play(player, skill);
    }

    private static final class Hooks {
        private static void register(IEventBus modEventBus) {
            modEventBus.addListener(RemielleWeaponPreset::registerPresets);
        }

        private static void play(ServerPlayer player, SkillAnim skill) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch == null) return;
            var anim = switch (skill) {
                case CRESCENT_STEP -> Animations.DANCING_EDGE;
                case LUMINIZE_BURST -> Animations.SWEEPING_EDGE;
                case AIR_DASH -> Animations.SWORD_DUAL_DASH;
                case WING_SOAR -> Animations.BIPED_FLOAT;
                case WING_DIVE -> Animations.SWORD_DUAL_AIR_SLASH;
            };
            patch.playAnimationSynchronized(anim, 0.12F);
        }
    }
}
