package com.doomslayer.mod.epicfight;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

public final class DoomEpicFightBridge {
    public enum SkillAnim {
        HELLFIRE_SLAM,
        MEAT_HOOK,
        CHARGE_AIM,
        CHARGE_RUSH,
        HELLISH_FURY
    }

    private DoomEpicFightBridge() {}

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
            modEventBus.addListener(DoomWeaponPreset::registerPresets);
        }

        private static void play(ServerPlayer player, SkillAnim skill) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch == null) return;
            var anim = switch (skill) {
                case HELLFIRE_SLAM -> Animations.METEOR_SLAM;
                case MEAT_HOOK -> Animations.LONGSWORD_AUTO1;
                case CHARGE_AIM -> Animations.BIPED_DEMOLITION_LEAP_CHARGING;
                case CHARGE_RUSH -> Animations.GREATSWORD_DASH;
                case HELLISH_FURY -> Animations.STEEL_WHIRLWIND;
            };
            patch.playAnimationSynchronized(anim, 0.12F);
        }
    }
}
