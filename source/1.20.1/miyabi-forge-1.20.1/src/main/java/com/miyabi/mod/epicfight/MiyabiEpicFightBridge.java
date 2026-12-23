package com.miyabi.mod.epicfight;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

public final class MiyabiEpicFightBridge {
    public enum SkillAnim {
        HISETSU,
        PARRY,
        SHIMOTSUKI,
        LINGERING_SNOW
    }

    private MiyabiEpicFightBridge() {}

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
            modEventBus.addListener(MiyabiWeaponPreset::registerPresets);
        }

        private static void play(ServerPlayer player, SkillAnim skill) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch == null) return;
            var anim = switch (skill) {
                case HISETSU -> Animations.BATTOJUTSU_DASH;
                case PARRY -> Animations.UCHIGATANA_GUARD;
                case SHIMOTSUKI -> Animations.BATTOJUTSU;
                case LINGERING_SNOW -> Animations.SWEEPING_EDGE;
            };
            patch.playAnimationSynchronized(anim, 0.12F);
        }
    }
}
