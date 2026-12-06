package com.ronova.mod.client;

import com.ronova.mod.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RonovaHudOverlay implements IGuiOverlay {
    public static final RonovaHudOverlay INSTANCE = new RonovaHudOverlay();

    private record HudLine(String text, int color) {}

    private static boolean hasRelicInInventory(Minecraft mc) {
        if (mc.player == null) return false;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.TUONETAR_GAZE.get())) {
                return true;
            }
        }
        return mc.player.containerMenu != null
                && mc.player.containerMenu.getCarried().is(ModItems.TUONETAR_GAZE.get());
    }

    private static boolean hasFullSetEquipped(Minecraft mc) {
        if (mc.player == null) return false;
        return mc.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.RONOVA_HELMET.get())
                && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.RONOVA_CHESTPLATE.get())
                && mc.player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.RONOVA_LEGGINGS.get())
                && mc.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.RONOVA_BOOTS.get());
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            System.setProperty("ronova.hud.bottom", "0");
            return;
        }

        boolean hasRelic = hasRelicInInventory(mc);
        boolean hasFullSet = hasFullSetEquipped(mc);
        if (!hasRelic && !hasFullSet) {
            System.setProperty("ronova.hud.bottom", "0");
            renderStunHudIfNeeded(mc, graphics);
            return;
        }

        Font font = mc.font;
        List<HudLine> lines = new ArrayList<>();

        if (!hasFullSet) {
            lines.add(new HudLine("Прокл. Бессмертия: Неакт.", 0x9A9AA6));
        } else if (ClientHudState.passiveCdSec > 0) {
            int mins = ClientHudState.passiveCdSec / 60;
            int secs = ClientHudState.passiveCdSec % 60;
            lines.add(new HudLine(String.format(Locale.US, "Прокл. Бессмертия: КД %d:%02d", mins, secs), 0xFFB347));
        } else {
            lines.add(new HudLine("Прокл. Бессмертия: Готово", 0xFF4B5C));
        }

        boolean showSkills = hasRelic
                || ClientHudState.holdingRelic
                || ClientHudState.shadowSec > 0.05F
                || ClientHudState.wingsSec > 0.05F
                || ClientHudState.skillCdSec > 0
                || ClientHudState.burstCdSec > 0
                || ClientHudState.riftCdSec > 0;

        if (showSkills) {
            if (ClientHudState.shadowSec > 0.05F) {
                lines.add(new HudLine(String.format(Locale.US, "Тень Туонетар: %.1fс", ClientHudState.shadowSec), 0xFF6B7A));
            }
            if (ClientHudState.wingsSec > 0.05F) {
                lines.add(new HudLine(String.format(Locale.US, "Крылья Смерти: %.1fс", ClientHudState.wingsSec), 0xFFD060));
            }
            lines.add(ClientHudState.skillCdSec > 0
                    ? new HudLine("[ (Взгляд Разлома): " + ClientHudState.skillCdSec + "с", 0xD4A276)
                    : new HudLine("[ (Взгляд Разлома): Готово", 0x9EE493));
            lines.add(ClientHudState.burstCdSec > 0
                    ? new HudLine("] (Эдикт Смерти): " + ClientHudState.burstCdSec + "с", 0xD4A276)
                    : new HudLine("] (Эдикт Смерти): Готово", 0x9EE493));
            lines.add(ClientHudState.riftCdSec > 0
                    ? new HudLine("P (Око Наблюдения): " + ClientHudState.riftCdSec + "с", 0xD4A276)
                    : new HudLine("P (Око Наблюдения): Готово", 0x9EE493));
        }

        int x = 10;
        int y = 14;
        for (String prop : new String[]{"arlecchino.hud.bottom", "remielle.hud.bottom",
                "raidenshogun.hud.bottom", "doomslayer.hud.bottom", "juggernaut.hud.bottom"}) {
            try {
                int otherBottom = Integer.parseInt(System.getProperty(prop, "0"));
                if (otherBottom > 0) {
                    y = Math.max(y, otherBottom + 6);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        int lineHeight = 13;
        int maxWidth = 0;
        for (HudLine line : lines) {
            maxWidth = Math.max(maxWidth, font.width(line.text()));
        }

        int padX = 7;
        int padY = 5;
        int boxW = maxWidth + padX * 2 + 4;
        int boxH = lines.size() * lineHeight + padY * 2 - 3;

        graphics.fill(x, y, x + boxW, y + boxH, 0xAC0C070B);
        graphics.fill(x, y, x + 2, y + boxH, hasFullSet ? 0xFFD62839 : 0xFF55505A);
        System.setProperty("ronova.hud.bottom", Integer.toString(y + boxH));

        int textY = y + padY;
        for (HudLine line : lines) {
            graphics.drawString(font, line.text(), x + padX + 2, textY, line.color(), true);
            textY += lineHeight;
        }

        renderStunHudIfNeeded(mc, graphics);
    }

    private static void renderStunHudIfNeeded(Minecraft mc, GuiGraphics graphics) {
        if (mc.player == null || !mc.player.isAlive()) return;
        if (ModList.get().isLoaded("arlecchino") || ModList.get().isLoaded("remielle")
                || ModList.get().isLoaded("raidenshogun") || ModList.get().isLoaded("doomslayer")) {
            return;
        }
        float stunSec = ClientHudState.getStunRemainingSec();
        if (stunSec <= 0.05F) return;

        String text = String.format(Locale.US, "ОГЛУШЕНИЕ: %.1fс", stunSec);
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int w = mc.font.width(text) + 14;
        int x = (sw - w) / 2;
        int y = sh / 2 - 42;
        graphics.fill(x, y, x + w, y + 16, 0xB814080E);
        graphics.drawString(mc.font, text, x + 7, y + 4, 0xFFFF5A6A, true);
    }
}
