package com.remielle.mod.event;

import com.mojang.blaze3d.platform.InputConstants;
import com.remielle.mod.RemielleMod;
import com.remielle.mod.ability.RemielleAbilities;
import com.remielle.mod.block.ModBlockEntities;
import com.remielle.mod.client.ClientHudState;
import com.remielle.mod.client.RemielleBossChestRenderer;
import com.remielle.mod.client.RemielleBossRenderer;
import com.remielle.mod.client.RemielleHudOverlay;
import com.remielle.mod.client.RemielleWingsVanillaLayer;
import com.remielle.mod.entity.ModEntities;
import com.remielle.mod.item.MoonlightBladeItem;
import com.remielle.mod.network.AbilityPacket;
import com.remielle.mod.network.ModMessages;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
    public static final KeyMapping STEP_KEY = new KeyMapping(
            "key.remielle.crescent_step",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_U,
            "key.categories.remielle"
    );

    public static final KeyMapping BURST_KEY = new KeyMapping(
            "key.remielle.luminize_burst",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_I,
            "key.categories.remielle"
    );

    public static final KeyMapping FLIGHT_KEY = new KeyMapping(
            "key.remielle.winged_flight",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            "key.categories.remielle"
    );

    public static String getKeyLabel(KeyMapping key) {
        if (key.isUnbound()) return "Нет";
        return key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
    }

    private static boolean isRightMouseBound() {
        for (KeyMapping k : new KeyMapping[]{STEP_KEY, BURST_KEY, FLIGHT_KEY}) {
            if (!k.isUnbound() && k.getKey().getType() == InputConstants.Type.MOUSE
                    && k.getKey().getValue() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                return true;
            }
        }
        return false;
    }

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
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                var renderer = event.getSkin(skin);
                if (renderer instanceof PlayerRenderer playerRenderer) {
                    playerRenderer.addLayer(new RemielleWingsVanillaLayer(playerRenderer));
                }
            }
        }

        @SubscribeEvent
        public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("remielle_hud", RemielleHudOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = RemielleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        private static boolean wasJumpDown = false;

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                wasJumpDown = false;
                return;
            }
            if (mc.screen != null) {
                while (STEP_KEY.consumeClick()) {}
                while (BURST_KEY.consumeClick()) {}
                while (FLIGHT_KEY.consumeClick()) {}
                wasJumpDown = false;
                return;
            }

            boolean holding = RemielleAbilities.isHoldingRemielleBlade(mc.player);
            boolean soaring = RemielleAbilities.isFlightActive(mc.player);
            while (STEP_KEY.consumeClick()) {
                if (holding) ModMessages.sendToServer(new AbilityPacket(0));
            }
            while (BURST_KEY.consumeClick()) {
                if (holding) ModMessages.sendToServer(new AbilityPacket(1));
            }
            while (FLIGHT_KEY.consumeClick()) {
                if (holding || soaring) ModMessages.sendToServer(new AbilityPacket(2));
            }

            boolean isJumpDown = mc.options.keyJump.isDown();
            if (isJumpDown && !wasJumpDown && !mc.player.onGround()
                    && ClientHudState.airDashSec > 0.05F
                    && RemielleAbilities.hasFullArmorSet(mc.player)) {
                ModMessages.sendToServer(new AbilityPacket(3));
            }
            wasJumpDown = isJumpDown;
        }

        @SubscribeEvent
        public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
            if (!event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
            if (event.getItemStack().getItem() instanceof MoonlightBladeItem && isRightMouseBound()) {
                event.setCancellationResult(InteractionResult.FAIL);
                event.setCanceled(true);
            }
        }
    }
}
