package com.doomslayer.mod.event;

import com.doomslayer.mod.DoomSlayerMod;
import com.doomslayer.mod.ability.DoomAbilities;
import com.doomslayer.mod.block.ModBlockEntities;
import com.doomslayer.mod.client.CrucibleChainRenderer;
import com.doomslayer.mod.client.DoomBossRenderer;
import com.doomslayer.mod.client.DoomHudOverlay;
import com.doomslayer.mod.client.HellBossChestRenderer;
import com.doomslayer.mod.entity.ModEntities;
import com.doomslayer.mod.item.ModItems;
import com.doomslayer.mod.network.AbilityPacket;
import com.doomslayer.mod.network.ModMessages;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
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
    public static final KeyMapping SLAM_KEY = new KeyMapping(
            "key.doomslayer.hellfire_slam",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            "key.categories.doomslayer"
    );

    public static final KeyMapping HOOK_KEY = new KeyMapping(
            "key.doomslayer.meat_hook",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.doomslayer"
    );

    public static final KeyMapping CHARGE_KEY = new KeyMapping(
            "key.doomslayer.slayer_charge",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            "key.categories.doomslayer"
    );

    public static final KeyMapping FURY_KEY = new KeyMapping(
            "key.doomslayer.hellish_fury",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            "key.categories.doomslayer"
    );

    public static String getKeyLabel(KeyMapping key) {
        if (key.isUnbound()) return "Нет";
        return key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
    }

    private static boolean isRightMouseBound() {
        for (KeyMapping k : new KeyMapping[]{SLAM_KEY, HOOK_KEY, CHARGE_KEY, FURY_KEY}) {
            if (!k.isUnbound() && k.getKey().getType() == InputConstants.Type.MOUSE
                    && k.getKey().getValue() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                return true;
            }
        }
        return false;
    }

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
            if (mc.screen != null) {
                while (SLAM_KEY.consumeClick()) {}
                while (HOOK_KEY.consumeClick()) {}
                while (FURY_KEY.consumeClick()) {}
                if (wasChargeKeyDown) {
                    wasChargeKeyDown = false;
                    ModMessages.sendToServer(new AbilityPacket(3));
                }
                return;
            }

            boolean holding = DoomAbilities.isHoldingCrucible(mc.player);
            boolean hasSet = DoomAbilities.hasFullDoomArmor(mc.player);
            while (SLAM_KEY.consumeClick()) {
                if (holding) ModMessages.sendToServer(new AbilityPacket(0));
            }
            while (HOOK_KEY.consumeClick()) {
                if (holding) ModMessages.sendToServer(new AbilityPacket(1));
            }
            while (FURY_KEY.consumeClick()) {
                if (hasSet) ModMessages.sendToServer(new AbilityPacket(4));
            }

            boolean isDown = CHARGE_KEY.isDown();
            if (isDown && !wasChargeKeyDown) {
                if (holding) {
                    ModMessages.sendToServer(new AbilityPacket(2));
                    wasChargeKeyDown = true;
                }
            } else if (!isDown && wasChargeKeyDown) {
                ModMessages.sendToServer(new AbilityPacket(3));
                wasChargeKeyDown = false;
            }
        }

        @SubscribeEvent
        public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
            if (!event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
            if (event.getItemStack().is(ModItems.CRUCIBLE.get()) && isRightMouseBound()) {
                event.setCancellationResult(InteractionResult.FAIL);
                event.setCanceled(true);
            }
        }
    }
}
