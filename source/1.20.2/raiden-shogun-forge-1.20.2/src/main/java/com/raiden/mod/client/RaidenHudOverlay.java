package com.raiden.mod.client;

import com.raiden.mod.event.ClientEvents;
import com.raiden.mod.item.ModItems;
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

public class RaidenHudOverlay implements IGuiOverlay {
    public static final RaidenHudOverlay INSTANCE = new RaidenHudOverlay();

    private record HudLine(String text, int color) {}

    private static boolean hasWeaponInInventory(Minecraft mc) {
        if (mc.player == null) return false;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.MUSOU_ISSHIN.get())) {
                return true;
            }
        }
        return mc.player.containerMenu != null
                && mc.player.containerMenu.getCarried().is(ModItems.MUSOU_ISSHIN.get());
    }

    private static boolean hasFullSetEquipped(Minecraft mc) {
        if (mc.player == null) return false;
        return mc.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.RAIDEN_HELMET.get())
                && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.RAIDEN_CHESTPLATE.get())
                && mc.player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.RAIDEN_LEGGINGS.get())
                && mc.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.RAIDEN_BOOTS.get());
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            System.setProperty("raidenshogun.hud.bottom", "0");
            return;
        }

        boolean hasWeapon = hasWeaponInInventory(mc);
        boolean hasFullSet = hasFullSetEquipped(mc);
        if (!hasWeapon && !hasFullSet) {
            System.setProperty("raidenshogun.hud.bottom", "0");
            renderStunHudIfNeeded(mc, graphics);
            return;
        }

        Font font = mc.font;
        List<HudLine> lines = new ArrayList<>();

        // 1. Passive "Storm of Eternity" is displayed while weapon is in inventory/slots or full set is worn
        if (!hasFullSet) {
            lines.add(new HudLine("Грозовой шквал: Неактивна", 0x9A9AA6));
        } else if (ClientHudState.stormSec > 0.05F) {
            lines.add(new HudLine(String.format(Locale.US, "Грозовой шквал: %.1fс (Уклон 22%%)", ClientHudState.stormSec), 0x80FFDB));
        } else if (ClientHudState.passiveCdSec > 0) {
            lines.add(new HudLine("Грозовой шквал: КД " + ClientHudState.passiveCdSec + "с", 0xFFB347));
        } else {
            lines.add(new HudLine("Грозовой шквал: Активна", 0xC77DFF));
        }

        // 2. Stances, Cooldowns, and Stacks (stacked neatly with zero overlap)
        boolean showSkills = hasWeapon
                || ClientHudState.holdingSword
                || ClientHudState.eyeSec > 0.05F
                || ClientHudState.burstSec > 0.05F
                || ClientHudState.eyeCdSec > 0
                || ClientHudState.burstCdSec > 0
                || ClientHudState.skyStacks > 0;

        if (showSkills) {
            String skillKey = ClientEvents.getKeyLabel(ClientEvents.SKILL_KEY);
            String burstKey = ClientEvents.getKeyLabel(ClientEvents.BURST_KEY);
            String descentKey = ClientEvents.getKeyLabel(ClientEvents.DESCENT_KEY);

            if (ClientHudState.eyeSec > 0.05F) {
                lines.add(new HudLine(String.format(Locale.US, "Стойка [" + skillKey + "] (Глаз): %.1fс", ClientHudState.eyeSec), 0xE0AAFF));
            } else if (ClientHudState.eyeCdSec > 0) {
                lines.add(new HudLine("[" + skillKey + "] Глаз грозы: " + ClientHudState.eyeCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("[" + skillKey + "] Глаз грозы: Готово", 0x9EE493));
            }

            if (ClientHudState.burstSec > 0.05F) {
                lines.add(new HudLine(String.format(Locale.US, "Стойка [" + burstKey + "] (Мусо): %.1fс", ClientHudState.burstSec), 0xB87CFF));
            } else if (ClientHudState.burstCdSec > 0) {
                lines.add(new HudLine("[" + burstKey + "] Мусо Синсэцу: " + ClientHudState.burstCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("[" + burstKey + "] Мусо Синсэцу: Готово", 0x9EE493));
            }

            lines.add(new HudLine("Решимость: " + ClientHudState.chakraStacks + "/5", 0x72EFDD));

            if (ClientHudState.skyStacks >= 5) {
                lines.add(new HudLine("Небесная кара [" + descentKey + "]: ГОТОВА!", 0x80FFDB));
            } else {
                lines.add(new HudLine("Небесный разряд [" + descentKey + "]: " + ClientHudState.skyStacks + "/5", 0xFFE66D));
            }
        }

        int x = 10;
        int y = 14;
        if (ModList.get().isLoaded("arlecchino")) {
            try {
                int arlecchinoBottom = Integer.parseInt(System.getProperty("arlecchino.hud.bottom", "0"));
                if (arlecchinoBottom > 0) {
                    y = arlecchinoBottom + 6;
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

        graphics.fill(x, y, x + boxW, y + boxH, 0xA8100A1C);
        graphics.fill(x, y, x + 2, y + boxH, hasFullSet ? 0xFFA64DFF : 0xFF55505A);
        System.setProperty("raidenshogun.hud.bottom", Integer.toString(y + boxH));

        int textY = y + padY;
        for (HudLine line : lines) {
            graphics.drawString(font, line.text(), x + padX + 2, textY, line.color(), true);
            textY += lineHeight;
        }

        renderStunHudIfNeeded(mc, graphics);
    }

    private static void renderStunHudIfNeeded(Minecraft mc, GuiGraphics graphics) {
        if (ModList.get().isLoaded("arlecchino") || mc.player == null || !mc.player.isAlive()) {
            return;
        }
        float stunSec = ClientHudState.getStunRemainingSec();
        if (stunSec <= 0.05F) {
            return;
        }

        int x = 10;
        int y = 14;
        for (String prop : new String[]{"raidenshogun.hud.bottom", "doomslayer.hud.bottom"}) {
            try {
                int bottom = Integer.parseInt(System.getProperty(prop, "0"));
                if (bottom > 0) {
                    y = Math.max(y, bottom + 6);
                }
            } catch (NumberFormatException ignored) {
            }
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
