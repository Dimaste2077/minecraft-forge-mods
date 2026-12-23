package com.arlecchino.mod.epicfight;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

public final class ArlecchinoEpicFightBridge {
    public enum SkillAnim {
        ALL_IS_ASH,
        BALEMOON_RISING,
        THROW_SCYTHE
    }

    private ArlecchinoEpicFightBridge() {}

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
            modEventBus.addListener(ArlecchinoWeaponPreset::registerPresets);
        }

        private static void play(ServerPlayer player, SkillAnim skill) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch == null) return;
            var anim = switch (skill) {
                case ALL_IS_ASH -> Animations.SPEAR_DASH;
                case BALEMOON_RISING -> Animations.SWEEPING_EDGE;
                case THROW_SCYTHE -> Animations.LONGSWORD_LIECHTENAUER_AUTO1;
            };
            patch.playAnimationSynchronized(anim, 0.12F);
        }
    }
}
