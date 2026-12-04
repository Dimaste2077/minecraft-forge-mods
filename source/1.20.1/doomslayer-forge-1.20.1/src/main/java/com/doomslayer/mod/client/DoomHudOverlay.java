package com.doomslayer.mod.client;

import com.doomslayer.mod.event.ClientEvents;
import com.doomslayer.mod.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DoomHudOverlay implements IGuiOverlay {
    public static final DoomHudOverlay INSTANCE = new DoomHudOverlay();

    private record HudLine(String text, int color) {}

    private static boolean hasCrucibleInInventory(Minecraft mc) {
        if (mc.player == null) return false;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.CRUCIBLE.get())) {
                return true;
            }
        }
        return mc.player.containerMenu != null
                && mc.player.containerMenu.getCarried().is(ModItems.CRUCIBLE.get());
    }

    private static boolean hasFullSetEquipped(Minecraft mc) {
        if (mc.player == null) return false;
        return mc.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.DOOM_HELMET.get())
                && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.DOOM_CHESTPLATE.get())
                && mc.player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.DOOM_LEGGINGS.get())
                && mc.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.DOOM_BOOTS.get());
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            System.setProperty("doomslayer.hud.bottom", "0");
            return;
        }

        boolean hasWeapon = hasCrucibleInInventory(mc);
        boolean hasFullSet = hasFullSetEquipped(mc);
        boolean anyActive = ClientHudState.holdingCrucible
                || ClientHudState.slamming
                || ClientHudState.aiming
                || ClientHudState.dashing
                || ClientHudState.slamCdSec > 0
                || ClientHudState.hookCdSec > 0
                || ClientHudState.chargeCdSec > 0
                || ClientHudState.furyActiveSec > 0.05F
                || ClientHudState.furyWindowSec > 0.05F
                || ClientHudState.furyCdSec > 0;

        if (!hasWeapon && !hasFullSet && !anyActive) {
            System.setProperty("doomslayer.hud.bottom", "0");
            renderStunHudIfNeeded(mc, graphics);
            return;
        }

        Font font = mc.font;
        List<HudLine> lines = new ArrayList<>();

        String slamKey = ClientEvents.SLAM_KEY.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
        String hookKey = ClientEvents.HOOK_KEY.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
        String chargeKey = ClientEvents.CHARGE_KEY.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
        String furyKey = ClientEvents.FURY_KEY.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);

        // 1. Armor Passive & Hellish Fury Line
        if (!hasFullSet) {
            lines.add(new HudLine("Броня Палача (Сила I / -50% стана): Неактивна", 0x9A9AA6));
        } else {
            lines.add(new HudLine("Броня Палача (Сила I / -50% стана): Активна", 0x72EFDD));
        }

        if (!hasFullSet) {
            lines.add(new HudLine("Адская ярость: Нужен фулл-сет", 0x8E8E98));
        } else if (ClientHudState.furyActiveSec > 0.05F) {
            lines.add(new HudLine(String.format(Locale.US, "Адская ярость: %.1fс (+50%% и АоЕ)", ClientHudState.furyActiveSec), 0xFF4B3E));
        } else if (ClientHudState.furyWindowSec > 0.05F) {
            lines.add(new HudLine(String.format(Locale.US, "Адская ярость [%s]: ЖМИ! (%.1fс)", furyKey, ClientHudState.furyWindowSec), 0xFFE066));
        } else if (ClientHudState.furyCdSec > 0) {
            lines.add(new HudLine("Адская ярость: КД " + ClientHudState.furyCdSec + "с", 0xFFB347));
        } else {
            int hits = Integer.bitCount(ClientHudState.furyHitMask & 7);
            StringBuilder need = new StringBuilder();
            if ((ClientHudState.furyHitMask & 1) == 0) need.append("E");
            if ((ClientHudState.furyHitMask & 2) == 0) need.append(need.length() > 0 ? "/H" : "H");
            if ((ClientHudState.furyHitMask & 4) == 0) need.append(need.length() > 0 ? "/Q" : "Q");
            lines.add(new HudLine("Адская ярость [" + furyKey + "]: " + Math.min(2, hits) + "/2 (" + need + ")", 0xFFB703));
        }

        // 2. Active Crucible State + Skill Cooldowns
        if (hasWeapon || ClientHudState.holdingCrucible || ClientHudState.aiming || ClientHudState.dashing || ClientHudState.slamming) {
            if (ClientHudState.aiming) {
                lines.add(new HudLine("Статус: Прицел (Иммун. к станам)", 0xFFB703));
            } else if (ClientHudState.dashing) {
                lines.add(new HudLine("Статус: Прорыв рока!", 0xFF4B3E));
            } else if (ClientHudState.slamming) {
                lines.add(new HudLine("Статус: Кара преисподней!", 0xFF7A3E));
            }

            if (ClientHudState.slamCdSec > 0) {
                lines.add(new HudLine("E [" + slamKey + "] (Кара преисподней): " + ClientHudState.slamCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("E [" + slamKey + "] (Кара преисподней): Готово", 0x9EE493));
            }

            if (ClientHudState.hookCdSec > 0) {
                lines.add(new HudLine("H [" + hookKey + "] (Мясной крюк): " + ClientHudState.hookCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("H [" + hookKey + "] (Мясной крюк): Готово", 0x9EE493));
            }

            if (ClientHudState.aiming) {
                lines.add(new HudLine("Q [" + chargeKey + "] (Прорыв рока): ПРИЦЕЛ", 0xFFE066));
            } else if (ClientHudState.chargeCdSec > 0) {
                lines.add(new HudLine("Q [" + chargeKey + "] (Прорыв рока): " + ClientHudState.chargeCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("Q [" + chargeKey + "] (Прорыв рока): Готово", 0x9EE493));
            }
        }

        int x = 10;
        int y = 14;
        for (String prop : new String[]{"arlecchino.hud.bottom", "raidenshogun.hud.bottom"}) {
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

        boolean highlighted = hasFullSet || ClientHudState.holdingCrucible || ClientHudState.aiming || ClientHudState.dashing;
        graphics.fill(x, y, x + boxW, y + boxH, 0xA8120909);
        graphics.fill(x, y, x + 2, y + boxH, highlighted ? 0xFFE63928 : 0xFF55505A);
        System.setProperty("doomslayer.hud.bottom", Integer.toString(y + boxH));

        int textY = y + padY;
        for (HudLine line : lines) {
            graphics.drawString(font, line.text(), x + padX + 2, textY, line.color(), true);
            textY += lineHeight;
        }

        renderStunHudIfNeeded(mc, graphics);
    }

    private static void renderStunHudIfNeeded(Minecraft mc, GuiGraphics graphics) {
        var modList = net.minecraftforge.fml.ModList.get();
        if (modList.isLoaded("arlecchino") || modList.isLoaded("raidenshogun")
                || mc.player == null || !mc.player.isAlive()) {
            return;
        }
        float stunSec = ClientHudState.getStunRemainingSec();
        if (stunSec <= 0.05F) {
            return;
        }

        int x = 10;
        int y = 14;
        try {
            int bottom = Integer.parseInt(System.getProperty("doomslayer.hud.bottom", "0"));
            if (bottom > 0) {
                y = Math.max(y, bottom + 6);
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
