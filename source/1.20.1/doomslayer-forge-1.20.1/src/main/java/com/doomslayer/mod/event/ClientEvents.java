package com.doomslayer.mod.event;

import com.doomslayer.mod.DoomSlayerMod;
import com.doomslayer.mod.block.ModBlockEntities;
import com.doomslayer.mod.client.CrucibleChainRenderer;
import com.doomslayer.mod.client.DoomBossRenderer;
import com.doomslayer.mod.client.DoomHudOverlay;
import com.doomslayer.mod.client.HellBossChestRenderer;
import com.doomslayer.mod.entity.ModEntities;
import com.doomslayer.mod.network.AbilityPacket;
import com.doomslayer.mod.network.ModMessages;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class ClientEvents {
    public static final KeyMapping SLAM_KEY = new KeyMapping(
            "key.doomslayer.hellfire_slam",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            "key.categories.doomslayer"
    );

    public static final KeyMapping HOOK_KEY = new KeyMapping(
            "key.doomslayer.meat_hook",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.doomslayer"
    );

    public static final KeyMapping CHARGE_KEY = new KeyMapping(
            "key.doomslayer.slayer_charge",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            "key.categories.doomslayer"
    );

    public static final KeyMapping FURY_KEY = new KeyMapping(
            "key.doomslayer.hellish_fury",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            "key.categories.doomslayer"
    );

    @Mod.EventBusSubscriber(modid = DoomSlayerMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(SLAM_KEY);
            event.register(HOOK_KEY);
            event.register(CHARGE_KEY);
            event.register(FURY_KEY);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.CRUCIBLE_CHAIN.get(), CrucibleChainRenderer::new);
            event.registerEntityRenderer(ModEntities.DOOM_BOSS.get(), DoomBossRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.HELL_BOSS_CHEST.get(), HellBossChestRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("doomslayer_hud", DoomHudOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = DoomSlayerMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        private static boolean wasChargeKeyDown = false;

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                wasChargeKeyDown = false;
                return;
            }

            while (SLAM_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(0));
            }
            while (HOOK_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(1));
            }
            while (FURY_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(4));
            }

            boolean isDown = CHARGE_KEY.isDown() && mc.screen == null;
            if (isDown && !wasChargeKeyDown) {
                ModMessages.sendToServer(new AbilityPacket(2));
            } else if (!isDown && wasChargeKeyDown) {
                ModMessages.sendToServer(new AbilityPacket(3));
            }
            wasChargeKeyDown = isDown;
        }
    }
}
