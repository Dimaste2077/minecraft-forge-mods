package com.kaneki.mod.event;

import com.kaneki.mod.KanekiMod;
import com.kaneki.mod.ability.KanekiAbilities;
import com.kaneki.mod.block.ModBlockEntities;
import com.kaneki.mod.client.AogiriBossChestRenderer;
import com.kaneki.mod.client.ClientHudState;
import com.kaneki.mod.client.ClientKaguneVisualState;
import com.kaneki.mod.client.KaguneTentacleRenderer;
import com.kaneki.mod.client.KaguneVanillaLayer;
import com.kaneki.mod.client.KanekiBossRenderer;
import com.kaneki.mod.client.KanekiHudOverlay;
import com.kaneki.mod.client.KanekiLeapAimRenderer;
import com.kaneki.mod.client.KanekiSkinVanillaLayer;
import com.kaneki.mod.entity.ModEntities;
import com.kaneki.mod.network.AbilityPacket;
import com.kaneki.mod.network.ModMessages;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public class ClientEvents {
    public static final KeyMapping TOGGLE_KEY = new KeyMapping(
            "key.kaneki.toggle_kagune",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.kaneki"
    );

    public static final KeyMapping LUNGE_KEY = new KeyMapping(
            "key.kaneki.kagune_lunge",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.kaneki"
    );

    public static final KeyMapping SLAM_KEY = new KeyMapping(
            "key.kaneki.tentacle_slam",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.kaneki"
    );

    public static final KeyMapping KAKUJA_KEY = new KeyMapping(
            "key.kaneki.kakuja_centipede",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.kaneki"
    );

    public static String getKeyLabel(KeyMapping key) {
        if (key.isUnbound()) return "Нет";
        return key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
    }

    @Mod.EventBusSubscriber(modid = KanekiMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(TOGGLE_KEY);
            event.register(LUNGE_KEY);
            event.register(SLAM_KEY);
            event.register(KAKUJA_KEY);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), ArmorStandRenderer::new);
            event.registerEntityRenderer(ModEntities.KANEKI_BOSS.get(), KanekiBossRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.AOGIRI_BOSS_CHEST.get(), AogiriBossChestRenderer::new);
        }

        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            var entityModels = event.getEntityModels();
            for (String skin : event.getSkins()) {
                var renderer = event.getSkin(skin);
                if (renderer instanceof PlayerRenderer playerRenderer) {
                    playerRenderer.addLayer(new KanekiSkinVanillaLayer(playerRenderer, entityModels));
                    playerRenderer.addLayer(new KaguneVanillaLayer(playerRenderer));
                }
            }
        }

        @SubscribeEvent
        public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("kaneki_hud", KanekiHudOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = KanekiMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        private static final boolean[] SAVED_VISIBILITY = new boolean[12];
        private static boolean savedVisibilityActive = false;
        private static boolean leapAimingKey = false;
        private static boolean leapAimingRmb = false;
        private static boolean suppressKeyUntilRelease = false;

        @SubscribeEvent
        public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
            var player = event.getEntity();
            KanekiSkinVanillaLayer.ArmorMask mask = KanekiSkinVanillaLayer.getArmorMask(player);
            savedVisibilityActive = false;
            if (!mask.any() || player.isInvisible()) {
                return;
            }
            PlayerModel<AbstractClientPlayer> m = event.getRenderer().getModel();
            SAVED_VISIBILITY[0] = m.head.visible;
            SAVED_VISIBILITY[1] = m.hat.visible;
            SAVED_VISIBILITY[2] = m.body.visible;
            SAVED_VISIBILITY[3] = m.jacket.visible;
            SAVED_VISIBILITY[4] = m.leftArm.visible;
            SAVED_VISIBILITY[5] = m.leftSleeve.visible;
            SAVED_VISIBILITY[6] = m.rightArm.visible;
            SAVED_VISIBILITY[7] = m.rightSleeve.visible;
            SAVED_VISIBILITY[8] = m.leftLeg.visible;
            SAVED_VISIBILITY[9] = m.leftPants.visible;
            SAVED_VISIBILITY[10] = m.rightLeg.visible;
            SAVED_VISIBILITY[11] = m.rightPants.visible;
            savedVisibilityActive = true;

            if (mask.head()) {
                m.head.visible = false;
                m.hat.visible = false;
            }
            if (mask.chest()) {
                m.body.visible = false;
                m.jacket.visible = false;
                m.leftArm.visible = false;
                m.leftSleeve.visible = false;
                m.rightArm.visible = false;
                m.rightSleeve.visible = false;
            }
            if (mask.legs() && mask.feet()) {
                m.leftLeg.visible = false;
                m.leftPants.visible = false;
                m.rightLeg.visible = false;
                m.rightPants.visible = false;
            }
        }

        @SubscribeEvent
        public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
            if (!savedVisibilityActive) {
                return;
            }
            PlayerModel<AbstractClientPlayer> m = event.getRenderer().getModel();
            m.head.visible = SAVED_VISIBILITY[0];
            m.hat.visible = SAVED_VISIBILITY[1];
            m.body.visible = SAVED_VISIBILITY[2];
            m.jacket.visible = SAVED_VISIBILITY[3];
            m.leftArm.visible = SAVED_VISIBILITY[4];
            m.leftSleeve.visible = SAVED_VISIBILITY[5];
            m.rightArm.visible = SAVED_VISIBILITY[6];
            m.rightSleeve.visible = SAVED_VISIBILITY[7];
            m.leftLeg.visible = SAVED_VISIBILITY[8];
            m.leftPants.visible = SAVED_VISIBILITY[9];
            m.rightLeg.visible = SAVED_VISIBILITY[10];
            m.rightPants.visible = SAVED_VISIBILITY[11];
            savedVisibilityActive = false;
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            if (mc.screen != null) {
                while (TOGGLE_KEY.consumeClick()) {}
                while (LUNGE_KEY.consumeClick()) {}
                while (SLAM_KEY.consumeClick()) {}
                while (KAKUJA_KEY.consumeClick()) {}
                if (leapAimingKey || leapAimingRmb) {
                    leapAimingKey = false;
                    leapAimingRmb = false;
                    ClientHudState.leapAiming = false;
                    ModMessages.sendToServer(new AbilityPacket(7));
                }
                return;
            }

            boolean hasSet = KanekiAbilities.hasFullArmorSet(mc.player);
            while (TOGGLE_KEY.consumeClick()) {
                if (hasSet) ModMessages.sendToServer(new AbilityPacket(0));
            }
            while (LUNGE_KEY.consumeClick()) {}
            if (!LUNGE_KEY.isDown()) {
                suppressKeyUntilRelease = false;
            }

            boolean canAim = hasSet && ClientHudState.kaguneActive && ClientHudState.leapCharges > 0;
            if (!canAim) {
                if (leapAimingKey || leapAimingRmb) {
                    leapAimingKey = false;
                    leapAimingRmb = false;
                    ClientHudState.leapAiming = false;
                    ModMessages.sendToServer(new AbilityPacket(7));
                }
            } else {
                // RMB cancels aiming cleanly if holding LUNGE_KEY (G), without leaping or spending charge
                if (leapAimingKey && mc.options.keyUse.isDown()) {
                    leapAimingKey = false;
                    suppressKeyUntilRelease = true;
                    ClientHudState.leapAiming = false;
                    while (mc.options.keyUse.consumeClick()) {}
                    ModMessages.sendToServer(new AbilityPacket(7));
                } else if (!leapAimingKey && !leapAimingRmb && !suppressKeyUntilRelease && LUNGE_KEY.isDown()) {
                    leapAimingKey = true;
                    ClientHudState.leapAiming = true;
                    ModMessages.sendToServer(new AbilityPacket(5));
                } else if (leapAimingKey && !LUNGE_KEY.isDown()) {
                    leapAimingKey = false;
                    ClientHudState.leapAiming = false;
                    ModMessages.sendToServer(new AbilityPacket(6));
                } else if (leapAimingRmb && !mc.options.keyUse.isDown()) {
                    leapAimingRmb = false;
                    ClientHudState.leapAiming = false;
                    ModMessages.sendToServer(new AbilityPacket(6));
                }
            }

            while (SLAM_KEY.consumeClick()) {
                if (hasSet) ModMessages.sendToServer(new AbilityPacket(2));
            }
            while (KAKUJA_KEY.consumeClick()) {
                if (hasSet) ModMessages.sendToServer(new AbilityPacket(3));
            }
        }

        @SubscribeEvent
        public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
            var player = event.getEntity();
            if (KanekiAbilities.hasFullArmorSet(player)
                    && ClientHudState.kaguneActive
                    && player.getMainHandItem().isEmpty()) {
                ModMessages.sendToServer(new AbilityPacket(4));
            }
        }

        @SubscribeEvent
        public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
            var player = event.getEntity();
            if (leapAimingKey) {
                leapAimingKey = false;
                suppressKeyUntilRelease = true;
                ClientHudState.leapAiming = false;
                ModMessages.sendToServer(new AbilityPacket(7));
                return;
            }
            if (KanekiAbilities.hasFullArmorSet(player)
                    && ClientHudState.kaguneActive
                    && player.getMainHandItem().isEmpty()) {
                if (player.isShiftKeyDown()) {
                    ModMessages.sendToServer(new AbilityPacket(3));
                } else if (!leapAimingRmb && ClientHudState.leapCharges > 0) {
                    leapAimingRmb = true;
                    ClientHudState.leapAiming = true;
                    ModMessages.sendToServer(new AbilityPacket(5));
                }
            }
        }

        @SubscribeEvent
        public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
            if (event.getLevel().isClientSide() && leapAimingKey) {
                leapAimingKey = false;
                suppressKeyUntilRelease = true;
                ClientHudState.leapAiming = false;
                ModMessages.sendToServer(new AbilityPacket(7));
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onRenderHand(RenderHandEvent event) {
            if (event.getHand() != InteractionHand.MAIN_HAND) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            KaguneTentacleRenderer.renderFirstPerson(
                    event.getPoseStack(), event.getMultiBufferSource(),
                    event.getPackedLight(), mc.player, event.getPartialTick());
        }

        @SubscribeEvent
        public static void onRenderLevelStage(RenderLevelStageEvent event) {
            KanekiLeapAimRenderer.render(event);
        }

        @SubscribeEvent
        public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            leapAimingKey = false;
            leapAimingRmb = false;
            suppressKeyUntilRelease = false;
            ClientHudState.leapAiming = false;
            ClientKaguneVisualState.clear();
        }
    }
}
