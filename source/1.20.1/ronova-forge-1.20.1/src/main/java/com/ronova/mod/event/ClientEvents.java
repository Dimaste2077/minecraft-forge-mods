package com.ronova.mod.event;

import com.mojang.blaze3d.platform.InputConstants;
import com.ronova.mod.RonovaMod;
import com.ronova.mod.ability.RonovaAbilities;
import com.ronova.mod.block.ModBlockEntities;
import com.ronova.mod.client.CrimsonEyeProjectileRenderer;
import com.ronova.mod.client.CrimsonRiftRenderer;
import com.ronova.mod.client.DeathBossChestRenderer;
import com.ronova.mod.client.RonovaBossRenderer;
import com.ronova.mod.client.RonovaHudOverlay;
import com.ronova.mod.client.RonovaWingsVanillaLayer;
import com.ronova.mod.entity.ModEntities;
import com.ronova.mod.network.AbilityPacket;
import com.ronova.mod.network.ModMessages;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public class ClientEvents {
    public static final KeyMapping EYE_BOLT_KEY = new KeyMapping(
            "key.ronova.eye_spark",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN,
            "key.categories.ronova"
    );

    public static final KeyMapping SKILL_KEY = new KeyMapping(
            "key.ronova.crimson_gaze",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_BRACKET,
            "key.categories.ronova"
    );

    public static final KeyMapping BURST_KEY = new KeyMapping(
            "key.ronova.death_edict",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_BRACKET,
            "key.categories.ronova"
    );

    public static final KeyMapping RIFT_KEY = new KeyMapping(
            "key.ronova.watchers_rift",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_P,
            "key.categories.ronova"
    );

    public static String getKeyLabel(KeyMapping key) {
        if (key.isUnbound()) return "ЛКМ";
        return key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
    }

    @Mod.EventBusSubscriber(modid = RonovaMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(EYE_BOLT_KEY);
            event.register(SKILL_KEY);
            event.register(BURST_KEY);
            event.register(RIFT_KEY);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), ArmorStandRenderer::new);
            event.registerEntityRenderer(ModEntities.CRIMSON_EYE_PROJECTILE.get(), CrimsonEyeProjectileRenderer::new);
            event.registerEntityRenderer(ModEntities.CRIMSON_RIFT.get(), CrimsonRiftRenderer::new);
            event.registerEntityRenderer(ModEntities.RONOVA_BOSS.get(), RonovaBossRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.DEATH_BOSS_CHEST.get(), DeathBossChestRenderer::new);
        }

        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                var renderer = event.getSkin(skin);
                if (renderer instanceof PlayerRenderer playerRenderer) {
                    playerRenderer.addLayer(new RonovaWingsVanillaLayer(playerRenderer));
                }
            }
        }

        @SubscribeEvent
        public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("ronova_hud", RonovaHudOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = RonovaMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            if (mc.screen != null) {
                while (EYE_BOLT_KEY.consumeClick()) {}
                while (SKILL_KEY.consumeClick()) {}
                while (BURST_KEY.consumeClick()) {}
                while (RIFT_KEY.consumeClick()) {}
                return;
            }

            boolean hasSet = RonovaAbilities.hasFullArmorSet(mc.player);
            while (EYE_BOLT_KEY.consumeClick()) {
                if (hasSet) ModMessages.sendToServer(new AbilityPacket(3));
            }
            while (SKILL_KEY.consumeClick()) {
                if (hasSet) ModMessages.sendToServer(new AbilityPacket(0));
            }
            while (BURST_KEY.consumeClick()) {
                if (hasSet) ModMessages.sendToServer(new AbilityPacket(1));
            }
            while (RIFT_KEY.consumeClick()) {
                if (hasSet) ModMessages.sendToServer(new AbilityPacket(2));
            }
        }

        @SubscribeEvent
        public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
            if (EYE_BOLT_KEY.isUnbound()
                    && RonovaAbilities.hasFullArmorSet(event.getEntity())
                    && event.getEntity().getMainHandItem().isEmpty()) {
                ModMessages.sendToServer(new AbilityPacket(3));
            }
        }
    }
}
