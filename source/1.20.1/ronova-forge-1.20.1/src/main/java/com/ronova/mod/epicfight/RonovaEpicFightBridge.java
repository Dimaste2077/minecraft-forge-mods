package com.ronova.mod.epicfight;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

public final class RonovaEpicFightBridge {
    public enum SkillAnim {
        CAST_SPARK,
        CAST_GAZE,
        CAST_CROSSFIRE,
        CAST_BLINK,
        CAST_EDICT
    }

    private RonovaEpicFightBridge() {}

    public static void register(IEventBus modEventBus) {
        // Uses native Epic Fight Animations directly; no custom JSON clip registration needed.
    }

    public static void playSkill(ServerPlayer player, SkillAnim skill) {
        if (!ModList.get().isLoaded("epicfight") || player == null || skill == null) return;
        if (skill == SkillAnim.CAST_SPARK) {
            // Keep basic kite bolts non-blocking so Epic Fight ActionAnimation never freezes movement.
            return;
        }
        Hooks.play(player, skill);
    }

    private static final class Hooks {
        private static void play(ServerPlayer player, SkillAnim skill) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch == null) return;
            var anim = switch (skill) {
                case CAST_GAZE -> Animations.EVERLASTING_ALLEGIANCE_CALL;
                case CAST_CROSSFIRE -> Animations.EVERLASTING_ALLEGIANCE_CATCH;
                case CAST_BLINK -> Animations.BIPED_PHANTOM_ASCENT_FORWARD;
                case CAST_EDICT -> Animations.WRATHFUL_LIGHTING;
                case CAST_SPARK -> null;
            };
            if (anim != null) {
                patch.playAnimationSynchronized(anim, 0.12F);
            }
        }
    }
}
