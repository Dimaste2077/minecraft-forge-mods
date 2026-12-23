package com.juggernaut.mod.epicfight;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

public final class JuggernautEpicFightBridge {
    public enum SkillAnim {
        BLADE_FURY,
        HEALING_WARD,
        OMNISLASH
    }

    private JuggernautEpicFightBridge() {}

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
            modEventBus.addListener(JuggernautWeaponPreset::registerPresets);
        }

        private static void play(ServerPlayer player, SkillAnim skill) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch == null) return;
            var anim = switch (skill) {
                case BLADE_FURY -> Animations.STEEL_WHIRLWIND;
                case HEALING_WARD -> Animations.EVERLASTING_ALLEGIANCE_CALL;
                case OMNISLASH -> Animations.DANCING_EDGE;
            };
            patch.playAnimationSynchronized(anim, 0.12F);
        }
    }
}
