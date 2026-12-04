package com.raiden.mod.event;

import com.mojang.blaze3d.platform.InputConstants;
import com.raiden.mod.RaidenMod;
import com.raiden.mod.block.ModBlockEntities;
import com.raiden.mod.client.EternityBossChestRenderer;
import com.raiden.mod.client.RaidenBossRenderer;
import com.raiden.mod.client.RaidenHudOverlay;
import com.raiden.mod.entity.ModEntities;
import com.raiden.mod.network.AbilityPacket;
import com.raiden.mod.network.ModMessages;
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
            "key.raidenshogun.elemental_skill",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.raidenshogun"
    );

    public static final KeyMapping BURST_KEY = new KeyMapping(
            "key.raidenshogun.elemental_burst",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.raidenshogun"
    );

    public static final KeyMapping DESCENT_KEY = new KeyMapping(
            "key.raidenshogun.heavenly_descent",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            "key.categories.raidenshogun"
    );

    @Mod.EventBusSubscriber(modid = RaidenMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(SKILL_KEY);
            event.register(BURST_KEY);
            event.register(DESCENT_KEY);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), ArmorStandRenderer::new);
            event.registerEntityRenderer(ModEntities.RAIDEN_BOSS.get(), RaidenBossRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.ETERNITY_BOSS_CHEST.get(), EternityBossChestRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("raiden_hud", RaidenHudOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = RaidenMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            if (Minecraft.getInstance().player == null) return;

            while (SKILL_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(0));
            }
            while (BURST_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(1));
            }
            while (DESCENT_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(2));
            }
        }
    }
}
