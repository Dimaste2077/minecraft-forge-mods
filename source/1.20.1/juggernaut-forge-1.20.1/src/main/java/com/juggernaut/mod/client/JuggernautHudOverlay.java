package com.juggernaut.mod.client;

import com.juggernaut.mod.event.ClientEvents;
import com.juggernaut.mod.item.JuggernautBladeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import com.juggernaut.mod.item.ModItems;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class JuggernautHudOverlay implements IGuiOverlay {
    public static final JuggernautHudOverlay INSTANCE = new JuggernautHudOverlay();

    private record HudLine(String text, int color) {}

    private static boolean hasBladeInInventory(Minecraft mc) {
        if (mc.player == null) return false;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof JuggernautBladeItem) {
                return true;
            }
        }
        return mc.player.containerMenu != null
                && mc.player.containerMenu.getCarried().getItem() instanceof JuggernautBladeItem;
    }

    private static boolean hasFullSetEquipped(Minecraft mc) {
        if (mc.player == null) return false;
        return mc.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.JUGGERNAUT_HELMET.get())
                && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.JUGGERNAUT_CHESTPLATE.get())
                && mc.player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.JUGGERNAUT_LEGGINGS.get())
                && mc.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.JUGGERNAUT_BOOTS.get());
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            System.setProperty("juggernaut.hud.bottom", "0");
            return;
        }

        boolean hasWeapon = hasBladeInInventory(mc);
        boolean hasFullSet = hasFullSetEquipped(mc);
        if (!hasWeapon && !hasFullSet) {
            System.setProperty("juggernaut.hud.bottom", "0");
            renderStunHudIfNeeded(mc, graphics, screenWidth);
            return;
        }

        Font font = mc.font;
        List<HudLine> lines = new ArrayList<>();

        if (!hasFullSet) {
            lines.add(new HudLine("Дух Маски: Неактивно (нужен 4/4 сет)", 0x9A9AA6));
        } else if (ClientHudState.passiveCdSec > 0) {
            lines.add(new HudLine("Дух Маски: КД " + ClientHudState.passiveCdSec + "с (+Скорость I)", 0xFFB347));
        } else {
            lines.add(new HudLine("Дух Маски (<50% HP): Готово (+Скорость I)", 0xFFD166));
        }

        boolean showSkills = hasWeapon
                || ClientHudState.holdingBlade
                || ClientHudState.furySec > 0.05F
                || ClientHudState.furyCdSec > 0
                || ClientHudState.wardCdSec > 0
                || ClientHudState.omniCdSec > 0
                || ClientHudState.critCount > 0;

        if (showSkills) {
            String critTxt = ClientHudState.critCount == 2
                    ? "Танец клинка: КРИТ СЛЕД. УДАРОМ (2/3)"
                    : "Танец клинка: " + ClientHudState.critCount + "/3";
            lines.add(new HudLine(critTxt, ClientHudState.critCount == 2 ? 0xFF7B54 : 0xF5D061));

            String furyKey = ClientEvents.getKeyLabel(ClientEvents.FURY_KEY);
            String wardKey = ClientEvents.getKeyLabel(ClientEvents.WARD_KEY);
            String omniKey = ClientEvents.getKeyLabel(ClientEvents.OMNI_KEY);

            if (ClientHudState.furySec > 0.05F) {
                lines.add(new HudLine(String.format(Locale.US, "[" + furyKey + "] Вихрь клинков: %.1fс", ClientHudState.furySec), 0xFF9F1C));
            } else if (ClientHudState.furyCdSec > 0) {
                lines.add(new HudLine("[" + furyKey + "] Вихрь клинков: " + ClientHudState.furyCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("[" + furyKey + "] Вихрь клинков: Готово", 0x9EE493));
            }

            if (ClientHudState.wardCdSec > 0) {
                lines.add(new HudLine("[" + wardKey + "] Целебный тотем: " + ClientHudState.wardCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("[" + wardKey + "] Целебный тотем: Готово", 0x7BF1A8));
            }

            if (ClientHudState.omniCdSec > 0) {
                lines.add(new HudLine("[" + omniKey + "] Omnislash: " + ClientHudState.omniCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("[" + omniKey + "] Omnislash: ГОТОВО", 0xFF5D5D));
            }
        }

        int x = 10;
        int y = 14;
        for (String prop : new String[]{"arlecchino.hud.bottom", "raidenshogun.hud.bottom", "doomslayer.hud.bottom", "remielle.hud.bottom"}) {
            try {
                int bottom = Integer.parseInt(System.getProperty(prop, "0"));
                if (bottom > 0) {
                    y = Math.max(y, bottom + 6);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        int lineHeight = 13;
        int maxWidth = 0;
        for (HudLine line : lines) {
            maxWidth = Math.max(maxWidth, font.width(line.text()));
        }

        int boxWidth = maxWidth + 14;
        int boxHeight = lines.size() * lineHeight + 10;

        graphics.fill(x - 4, y - 5, x + boxWidth - 4, y + boxHeight - 5, 0x9018120E);
        graphics.fill(x - 4, y - 5, x - 2, y + boxHeight - 5, 0xFFE8A838);

        for (int i = 0; i < lines.size(); i++) {
            HudLine line = lines.get(i);
            graphics.drawString(font, line.text(), x + 3, y + i * lineHeight, line.color(), true);
        }

        System.setProperty("juggernaut.hud.bottom", String.valueOf(y + boxHeight - 2));
        renderStunHudIfNeeded(mc, graphics, screenWidth);
    }

    private static void renderStunHudIfNeeded(Minecraft mc, GuiGraphics graphics, int screenWidth) {
        if (ClientHudState.ownStunSec > 0.05F) {
            String msg = String.format(Locale.US, "ОГЛУШЕНИЕ: %.1fс", ClientHudState.ownStunSec);
            int w = mc.font.width(msg);
            int cx = (screenWidth - w) / 2;
            graphics.fill(cx - 6, 42, cx + w + 6, 56, 0xA0260A08);
            graphics.drawString(mc.font, msg, cx, 45, 0xFFFFB74D, true);
        }
    }
}
