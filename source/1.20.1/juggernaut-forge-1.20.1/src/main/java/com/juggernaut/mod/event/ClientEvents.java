package com.juggernaut.mod.event;

import com.mojang.blaze3d.platform.InputConstants;
import com.juggernaut.mod.JuggernautMod;
import com.juggernaut.mod.block.ModBlockEntities;
import com.juggernaut.mod.client.HealingWardRenderer;
import com.juggernaut.mod.client.JuggernautBossChestRenderer;
import com.juggernaut.mod.client.JuggernautBossRenderer;
import com.juggernaut.mod.client.JuggernautHudOverlay;
import com.juggernaut.mod.entity.ModEntities;
import com.juggernaut.mod.network.AbilityPacket;
import com.juggernaut.mod.network.ModMessages;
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
    public static final KeyMapping FURY_KEY = new KeyMapping(
            "key.juggernaut.blade_fury",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            "key.categories.juggernaut"
    );

    public static final KeyMapping WARD_KEY = new KeyMapping(
            "key.juggernaut.healing_ward",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.juggernaut"
    );

    public static final KeyMapping OMNI_KEY = new KeyMapping(
            "key.juggernaut.omnislash",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            "key.categories.juggernaut"
    );

    @Mod.EventBusSubscriber(modid = JuggernautMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(FURY_KEY);
            event.register(WARD_KEY);
            event.register(OMNI_KEY);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), ArmorStandRenderer::new);
            event.registerEntityRenderer(ModEntities.HEALING_WARD.get(), HealingWardRenderer::new);
            event.registerEntityRenderer(ModEntities.JUGGERNAUT_BOSS.get(), JuggernautBossRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.JUGGERNAUT_BOSS_CHEST.get(), JuggernautBossChestRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("juggernaut_hud", JuggernautHudOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = JuggernautMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            if (Minecraft.getInstance().player == null) return;

            while (FURY_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(0));
            }
            while (WARD_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(1));
            }
            while (OMNI_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(2));
            }
        }
    }
}
