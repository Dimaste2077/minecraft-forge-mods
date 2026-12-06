package com.miyabi.mod.event;

import com.miyabi.mod.MiyabiMod;
import com.miyabi.mod.block.ModBlockEntities;
import com.miyabi.mod.client.HoshimiBossChestRenderer;
import com.miyabi.mod.client.MiyabiBossRenderer;
import com.miyabi.mod.client.MiyabiHudOverlay;
import com.miyabi.mod.entity.ModEntities;
import com.miyabi.mod.network.AbilityPacket;
import com.miyabi.mod.network.ModMessages;
import com.mojang.blaze3d.platform.InputConstants;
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
    public static final KeyMapping SKILL_KEY = new KeyMapping(
            "key.miyabi.hisetsu",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_L,
            "key.categories.miyabi"
    );

    public static final KeyMapping SHIMOTSUKI_KEY = new KeyMapping(
            "key.miyabi.shimotsuki",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_SEMICOLON,
            "key.categories.miyabi"
    );

    public static final KeyMapping BURST_KEY = new KeyMapping(
            "key.miyabi.lingering_snow",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_APOSTROPHE,
            "key.categories.miyabi"
    );

    @Mod.EventBusSubscriber(modid = MiyabiMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(SKILL_KEY);
            event.register(SHIMOTSUKI_KEY);
            event.register(BURST_KEY);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), ArmorStandRenderer::new);
            event.registerEntityRenderer(ModEntities.MIYABI_BOSS.get(), MiyabiBossRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.HOSHIMI_BOSS_CHEST.get(), HoshimiBossChestRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("miyabi_hud", MiyabiHudOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = MiyabiMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            if (Minecraft.getInstance().player == null) return;

            while (SKILL_KEY.consumeClick()) ModMessages.sendToServer(new AbilityPacket(0));
            while (SHIMOTSUKI_KEY.consumeClick()) ModMessages.sendToServer(new AbilityPacket(1));
            while (BURST_KEY.consumeClick()) ModMessages.sendToServer(new AbilityPacket(2));
        }
    }
}
