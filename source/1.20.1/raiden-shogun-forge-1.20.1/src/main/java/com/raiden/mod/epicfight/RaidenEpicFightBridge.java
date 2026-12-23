package com.raiden.mod.epicfight;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

public final class RaidenEpicFightBridge {
    public enum SkillAnim {
        EYE,
        SHINSETSU,
        HEAVENLY_SOAR,
        HEAVENLY_DIVE
    }

    private RaidenEpicFightBridge() {}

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
            modEventBus.addListener(RaidenWeaponPreset::registerPresets);
        }

        private static void play(ServerPlayer player, SkillAnim skill) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch == null) return;
            var anim = switch (skill) {
                case EYE -> Animations.RUSHING_TEMPO1;
                case SHINSETSU -> Animations.BATTOJUTSU;
                case HEAVENLY_SOAR -> Animations.BIPED_FLOAT;
                case HEAVENLY_DIVE -> Animations.TACHI_DASH;
            };
            patch.playAnimationSynchronized(anim, 0.12F);
        }
    }
}
