package com.juggernaut.mod.event;

import com.mojang.blaze3d.platform.InputConstants;
import com.juggernaut.mod.JuggernautMod;
import com.juggernaut.mod.ability.JuggernautAbilities;
import com.juggernaut.mod.block.ModBlockEntities;
import com.juggernaut.mod.client.HealingWardRenderer;
import com.juggernaut.mod.client.JuggernautBossChestRenderer;
import com.juggernaut.mod.client.JuggernautBossRenderer;
import com.juggernaut.mod.client.JuggernautHudOverlay;
import com.juggernaut.mod.entity.ModEntities;
import com.juggernaut.mod.item.JuggernautBladeItem;
import com.juggernaut.mod.network.AbilityPacket;
import com.juggernaut.mod.network.ModMessages;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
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
    public static final KeyMapping FURY_KEY = new KeyMapping(
            "key.juggernaut.blade_fury",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            "key.categories.juggernaut"
    );

    public static final KeyMapping WARD_KEY = new KeyMapping(
            "key.juggernaut.healing_ward",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.juggernaut"
    );

    public static final KeyMapping OMNI_KEY = new KeyMapping(
            "key.juggernaut.omnislash",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            "key.categories.juggernaut"
    );

    public static String getKeyLabel(KeyMapping key) {
        if (key.isUnbound()) return "Нет";
        return key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
    }

    private static boolean isRightMouseBound() {
        for (KeyMapping k : new KeyMapping[]{FURY_KEY, WARD_KEY, OMNI_KEY}) {
            if (!k.isUnbound() && k.getKey().getType() == InputConstants.Type.MOUSE
                    && k.getKey().getValue() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                return true;
            }
        }
        return false;
    }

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
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            if (mc.screen != null) {
                while (FURY_KEY.consumeClick()) {}
                while (WARD_KEY.consumeClick()) {}
                while (OMNI_KEY.consumeClick()) {}
                return;
            }

            boolean holding = JuggernautAbilities.isHoldingBlade(mc.player);
            while (FURY_KEY.consumeClick()) {
                if (holding) ModMessages.sendToServer(new AbilityPacket(0));
            }
            while (WARD_KEY.consumeClick()) {
                if (holding) ModMessages.sendToServer(new AbilityPacket(1));
            }
            while (OMNI_KEY.consumeClick()) {
                if (holding) ModMessages.sendToServer(new AbilityPacket(2));
            }
        }

        @SubscribeEvent
        public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
            if (!event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
            if (event.getItemStack().getItem() instanceof JuggernautBladeItem && isRightMouseBound()) {
                event.setCancellationResult(InteractionResult.FAIL);
                event.setCanceled(true);
            }
        }
    }
}
