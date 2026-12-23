package com.arlecchino.mod.event;

import com.arlecchino.mod.ArlecchinoMod;
import com.arlecchino.mod.block.ModBlockEntities;
import com.arlecchino.mod.client.ArlecchinoBossRenderer;
import com.arlecchino.mod.client.ArlecchinoHudOverlay;
import com.arlecchino.mod.client.CrimsonBossChestRenderer;
import com.arlecchino.mod.client.ThrownScytheRenderer;
import com.arlecchino.mod.entity.ModEntities;
import com.arlecchino.mod.item.ModItems;
import com.arlecchino.mod.network.AbilityPacket;
import com.arlecchino.mod.network.ModMessages;
import com.mojang.blaze3d.platform.InputConstants;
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
    public static final KeyMapping SKILL_KEY = new KeyMapping(
            "key.arlecchino.all_is_ash",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.arlecchino"
    );

    public static final KeyMapping BURST_KEY = new KeyMapping(
            "key.arlecchino.balemoon_rising",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.arlecchino"
    );

    public static final KeyMapping THROW_KEY = new KeyMapping(
            "key.arlecchino.throw_scythe",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.arlecchino"
    );

    public static String getKeyLabel(KeyMapping key) {
        if (key.isUnbound()) return "Нет";
        return key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
    }

    private static boolean isRightMouseBound() {
        for (KeyMapping k : new KeyMapping[]{SKILL_KEY, BURST_KEY, THROW_KEY}) {
            if (!k.isUnbound() && k.getKey().getType() == InputConstants.Type.MOUSE
                    && k.getKey().getValue() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                return true;
            }
        }
        return false;
    }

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
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            if (mc.screen != null) {
                while (SKILL_KEY.consumeClick()) {}
                while (BURST_KEY.consumeClick()) {}
                while (THROW_KEY.consumeClick()) {}
                return;
            }

            boolean holding = mc.player.getMainHandItem().is(ModItems.CRIMSON_MOON_SCYTHE.get())
                    || mc.player.getOffhandItem().is(ModItems.CRIMSON_MOON_SCYTHE.get());
            while (SKILL_KEY.consumeClick()) {
                if (holding) ModMessages.sendToServer(new AbilityPacket(0));
            }
            while (BURST_KEY.consumeClick()) {
                if (holding) ModMessages.sendToServer(new AbilityPacket(1));
            }
            while (THROW_KEY.consumeClick()) {
                if (holding) ModMessages.sendToServer(new AbilityPacket(2));
            }
        }

        @SubscribeEvent
        public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
            if (!event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
            if (event.getItemStack().is(ModItems.CRIMSON_MOON_SCYTHE.get()) && isRightMouseBound()) {
                event.setCancellationResult(InteractionResult.FAIL);
                event.setCanceled(true);
            }
        }
    }
}
