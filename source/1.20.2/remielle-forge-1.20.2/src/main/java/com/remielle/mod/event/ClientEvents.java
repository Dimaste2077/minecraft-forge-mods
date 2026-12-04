package com.remielle.mod.event;

import com.mojang.blaze3d.platform.InputConstants;
import com.remielle.mod.RemielleMod;
import com.remielle.mod.block.ModBlockEntities;
import com.remielle.mod.client.RemielleBossChestRenderer;
import com.remielle.mod.client.RemielleBossRenderer;
import com.remielle.mod.client.RemielleHudOverlay;
import com.remielle.mod.entity.ModEntities;
import com.remielle.mod.network.AbilityPacket;
import com.remielle.mod.network.ModMessages;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class ClientEvents {
    public static final KeyMapping STEP_KEY = new KeyMapping(
            "key.remielle.crescent_step",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_U,
            "key.categories.remielle"
    );

    public static final KeyMapping BURST_KEY = new KeyMapping(
            "key.remielle.luminize_burst",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_I,
            "key.categories.remielle"
    );

    public static final KeyMapping FLIGHT_KEY = new KeyMapping(
            "key.remielle.winged_flight",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            "key.categories.remielle"
    );

    @Mod.EventBusSubscriber(modid = RemielleMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(STEP_KEY);
            event.register(BURST_KEY);
            event.register(FLIGHT_KEY);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), ArmorStandRenderer::new);
            event.registerEntityRenderer(ModEntities.REMIELLE_BOSS.get(), RemielleBossRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.REMIELLE_BOSS_CHEST.get(), RemielleBossChestRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("remielle_hud", RemielleHudOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = RemielleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            if (Minecraft.getInstance().player == null) return;

            while (STEP_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(0));
            }
            while (BURST_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(1));
            }
            while (FLIGHT_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(2));
            }
        }
    }
}
