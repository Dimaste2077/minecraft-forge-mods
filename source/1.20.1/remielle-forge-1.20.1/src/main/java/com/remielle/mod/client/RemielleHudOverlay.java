package com.remielle.mod.client;

import com.remielle.mod.event.ClientEvents;
import com.remielle.mod.item.ModItems;
import com.remielle.mod.item.MoonlightBladeItem;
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

public class RemielleHudOverlay implements IGuiOverlay {
    public static final RemielleHudOverlay INSTANCE = new RemielleHudOverlay();

    private record HudLine(String text, int color) {}

    private static boolean hasBladeInInventory(Minecraft mc) {
        if (mc.player == null) return false;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof MoonlightBladeItem) {
                return true;
            }
        }
        return mc.player.containerMenu != null
                && mc.player.containerMenu.getCarried().getItem() instanceof MoonlightBladeItem;
    }

    private static boolean hasFullSetEquipped(Minecraft mc) {
        if (mc.player == null) return false;
        return mc.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.REMIELLE_HELMET.get())
                && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.REMIELLE_CHESTPLATE.get())
                && mc.player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.REMIELLE_LEGGINGS.get())
                && mc.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.REMIELLE_BOOTS.get());
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            System.setProperty("remielle.hud.bottom", "0");
            return;
        }

        boolean hasWeapon = hasBladeInInventory(mc);
        boolean hasFullSet = hasFullSetEquipped(mc);
        if (!hasWeapon && !hasFullSet) {
            System.setProperty("remielle.hud.bottom", "0");
            renderStunHudIfNeeded(mc, graphics);
            return;
        }

        Font font = mc.font;
        List<HudLine> lines = new ArrayList<>();

        if (!hasFullSet) {
            lines.add(new HudLine("Лунное скольжение: Неактивно", 0x9A9AA6));
        } else if (ClientHudState.airDashSec > 0.05F) {
            lines.add(new HudLine(String.format(Locale.US, "Лунное скольжение: ПРЫЖОК (%.1fс)", ClientHudState.airDashSec), 0x80FFDB));
        } else {
            lines.add(new HudLine("Лунное скольжение: Активно (+Скорость I)", 0xF273E1));
        }

        boolean showSkills = hasWeapon
                || ClientHudState.holdingBlade
                || ClientHudState.wingSec > 0.05F
                || ClientHudState.stepCdSec > 0
                || ClientHudState.burstCdSec > 0
                || ClientHudState.radianceStacks > 0;

        if (showSkills) {
            String stepKey = ClientEvents.getKeyLabel(ClientEvents.STEP_KEY);
            String burstKey = ClientEvents.getKeyLabel(ClientEvents.BURST_KEY);
            String flightKey = ClientEvents.getKeyLabel(ClientEvents.FLIGHT_KEY);

            String styleLabel = ClientHudState.dualWielding ? "Парные клинки: АКТИВНЫ" : "Один клинок (возьми 2-й в левую!)";
            lines.add(new HudLine(styleLabel, ClientHudState.dualWielding ? 0xD7EEFF : 0xB89EB8));

            if (ClientHudState.stepCdSec > 0) {
                lines.add(new HudLine("[" + stepKey + "] Полумесяц: " + ClientHudState.stepCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("[" + stepKey + "] Полумесяц: Готово", 0x9EE493));
            }

            if (ClientHudState.wingSec > 0.05F) {
                lines.add(new HudLine(String.format(Locale.US, "[" + burstKey + "] Крылья Люмена: %.1fс", ClientHudState.wingSec), 0xF273E1));
            } else if (ClientHudState.burstCdSec > 0) {
                lines.add(new HudLine("[" + burstKey + "] Блеск Луны: " + ClientHudState.burstCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("[" + burstKey + "] Блеск Луны: Готово", 0x9EE493));
            }

            if (ClientHudState.flightActive) {
                lines.add(new HudLine("[" + flightKey + "] Полёт: АТАКА ПРИ ВХОДЕ!", 0xFF70A6));
            } else if (ClientHudState.radianceStacks >= 3) {
                lines.add(new HudLine("[" + flightKey + "] Сияние пустоты: 3/3 ГОТОВО!", 0x80FFDB));
            } else {
                lines.add(new HudLine("[" + flightKey + "] Сияние пустоты: " + ClientHudState.radianceStacks + "/3", 0xE0AAFF));
            }
        }

        int x = 10;
        int y = 14;
        for (String prop : new String[]{"arlecchino.hud.bottom", "raidenshogun.hud.bottom", "doomslayer.hud.bottom"}) {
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

        int padX = 7;
        int padY = 5;
        int boxW = maxWidth + padX * 2 + 4;
        int boxH = lines.size() * lineHeight + padY * 2 - 3;

        graphics.fill(x, y, x + boxW, y + boxH, 0xA8160C22);
        graphics.fill(x, y, x + 2, y + boxH, hasFullSet ? 0xFFF273E1 : 0xFF55505A);
        System.setProperty("remielle.hud.bottom", Integer.toString(y + boxH));

        int textY = y + padY;
        for (HudLine line : lines) {
            graphics.drawString(font, line.text(), x + padX + 2, textY, line.color(), true);
            textY += lineHeight;
        }

        renderStunHudIfNeeded(mc, graphics);
    }

    private static void renderStunHudIfNeeded(Minecraft mc, GuiGraphics graphics) {
        boolean hasOtherStunMod = ModList.get().isLoaded("arlecchino")
                || ModList.get().isLoaded("raidenshogun")
                || ModList.get().isLoaded("doomslayer");
        if (mc.player == null || !mc.player.isAlive()) {
            return;
        }
        float stunSec = hasOtherStunMod ? ClientHudState.ownStunSec : ClientHudState.getStunRemainingSec();
        if (stunSec <= 0.05F) {
            return;
        }

        int x = 10;
        int y = 14;
        try {
            int bottom = Integer.parseInt(System.getProperty("remielle.hud.bottom", "0"));
            if (bottom > 0) {
                y = bottom + 6;
            }
        } catch (NumberFormatException ignored) {
        }

        Font font = mc.font;
        String text = String.format(Locale.US, "СТАН: %.1fс", stunSec);
        int barW = Math.max(font.width(text), 78);
        int padX = 7;
        int padY = 5;
        int boxW = barW + padX * 2 + 4;
        int boxH = 13 + 5 + padY * 2 - 1;

        graphics.fill(x, y, x + boxW, y + boxH, 0xCC1C080C);
        graphics.fill(x, y, x + 2, y + boxH, 0xFFFFB703);
        graphics.drawString(font, text, x + padX + 2, y + padY, 0xFFFFD166, true);

        float frac = ClientHudState.stunMaxSec > 0.05F
                ? Math.min(1.0F, Math.max(0.0F, stunSec / ClientHudState.stunMaxSec))
                : 1.0F;
        int trackX = x + padX + 2;
        int trackY = y + padY + 11;
        graphics.fill(trackX, trackY, trackX + barW, trackY + 3, 0x902A1216);
        graphics.fill(trackX, trackY, trackX + Math.round(barW * frac), trackY + 3, 0xFFFF4D4D);
    }
}
