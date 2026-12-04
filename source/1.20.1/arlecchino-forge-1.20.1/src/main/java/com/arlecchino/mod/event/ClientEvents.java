package com.arlecchino.mod.event;

import com.arlecchino.mod.ArlecchinoMod;
import com.arlecchino.mod.block.ModBlockEntities;
import com.arlecchino.mod.client.ArlecchinoBossRenderer;
import com.arlecchino.mod.client.ArlecchinoHudOverlay;
import com.arlecchino.mod.client.CrimsonBossChestRenderer;
import com.arlecchino.mod.client.ThrownScytheRenderer;
import com.arlecchino.mod.entity.ModEntities;
import com.arlecchino.mod.network.AbilityPacket;
import com.arlecchino.mod.network.ModMessages;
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
            "key.arlecchino.all_is_ash",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.arlecchino"
    );

    public static final KeyMapping BURST_KEY = new KeyMapping(
            "key.arlecchino.balemoon_rising",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.arlecchino"
    );

    public static final KeyMapping THROW_KEY = new KeyMapping(
            "key.arlecchino.throw_scythe",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.arlecchino"
    );

    @Mod.EventBusSubscriber(modid = ArlecchinoMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(SKILL_KEY);
            event.register(BURST_KEY);
            event.register(THROW_KEY);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), ArmorStandRenderer::new);
            event.registerEntityRenderer(ModEntities.THROWN_SCYTHE.get(), ThrownScytheRenderer::new);
            event.registerEntityRenderer(ModEntities.ARLECCHINO_BOSS.get(), ArlecchinoBossRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.CRIMSON_BOSS_CHEST.get(), CrimsonBossChestRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("arlecchino_hud", ArlecchinoHudOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = ArlecchinoMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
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
            while (THROW_KEY.consumeClick()) {
                ModMessages.sendToServer(new AbilityPacket(2));
            }
        }
    }
}
