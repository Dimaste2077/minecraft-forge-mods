package com.kaneki.mod.epicfight;

import com.kaneki.mod.ability.KaguneAnimState;
import com.kaneki.mod.ability.KanekiAbilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.entity.eventlistener.PlayerEventListener;

import java.util.UUID;

/**
 * Common/Server Epic Fight integration bridge (loaded only when epicfight is present).
 * Plays synchronized combat animations matching every KaguneAnimState and intercepts
 * Battle Mode LMB basic attacks for Kaneki's empty-hand tentacle style.
 */
public final class EpicFightAnimBridge {
    private static final UUID KANEKI_BASIC_ATK_LISTENER =
            UUID.fromString("e3f18c72-9d4e-4b3a-8c2f-71a0b52e1901");

    private EpicFightAnimBridge() {}

    public static void attachPlayerListeners(ServerPlayer player) {
        if (!ModList.get().isLoaded("epicfight")) return;
        Hooks.attach(player);
    }

    public static void playCombatAnimation(ServerPlayer player, KaguneAnimState state) {
        if (!ModList.get().isLoaded("epicfight") || state == null) return;
        Hooks.play(player, state);
    }

    public static void stopLeapCharge(ServerPlayer player) {
        if (!ModList.get().isLoaded("epicfight") || player == null) return;
        Hooks.stopLeapCharge(player);
    }

    private static final class Hooks {
        private static void attach(ServerPlayer player) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch == null) return;
            patch.getEventListener().addEventListener(
                    PlayerEventListener.EventType.BASIC_ATTACK_EVENT,
                    KANEKI_BASIC_ATK_LISTENER,
                    event -> {
                        ServerPlayer sp = event.getPlayerPatch().getOriginal();
                        if (KanekiAbilities.isEmptyHandKaguneMode(sp)) {
                            event.setCanceled(true);
                            if (sp.getMainHandItem().isEmpty()) {
                                KanekiAbilities.performBasicTentacleStrike(sp);
                            } else {
                                KanekiAbilities.notifyEmptyHandRequired(sp);
                            }
                        }
                    }
            );
        }

        private static void stopLeapCharge(ServerPlayer player) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch != null) {
                patch.stopPlaying(Animations.BIPED_DEMOLITION_LEAP_CHARGING);
            }
        }

        private static void play(ServerPlayer player, KaguneAnimState state) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch == null) return;

            switch (state) {
                case LMB_COMBO_1 -> patch.playAnimationSynchronized(Animations.FIST_AUTO1, 0.08F);
                case LMB_COMBO_2 -> patch.playAnimationSynchronized(Animations.FIST_AUTO2, 0.08F);
                case LMB_COMBO_3 -> patch.playAnimationSynchronized(Animations.FIST_AUTO3, 0.08F);
                case LMB_COMBO_4 -> patch.playAnimationSynchronized(Animations.FIST_DASH, 0.08F);
                case LEAP_GRAPPLE -> patch.playAnimationSynchronized(Animations.BIPED_DEMOLITION_LEAP, 0.10F);
                case LEAP_GRAB_ATTACK -> patch.playAnimationSynchronized(Animations.EVISCERATE_FIRST, 0.10F);
                case WHIP_SWEEP, PASSIVE_BURST -> patch.playAnimationSynchronized(Animations.SWEEPING_EDGE, 0.10F);
                case ENRAGED_TRANSFORM -> patch.playAnimationSynchronized(Animations.WRATHFUL_LIGHTING, 0.10F);
                default -> {}
            }
        }
    }
}
