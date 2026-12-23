package com.arlecchino.mod.client;

import com.arlecchino.mod.entity.ThrownScytheEntity;
import com.arlecchino.mod.event.ClientEvents;
import com.arlecchino.mod.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ArlecchinoHudOverlay implements IGuiOverlay {
    public static final ArlecchinoHudOverlay INSTANCE = new ArlecchinoHudOverlay();

    private record HudLine(String text, int color) {}

    private static boolean hasWeaponInInventoryOrFlight(Minecraft mc) {
        if (mc.player == null) return false;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.CRIMSON_MOON_SCYTHE.get())) {
                return true;
            }
        }
        if (mc.player.containerMenu != null
                && mc.player.containerMenu.getCarried().is(ModItems.CRIMSON_MOON_SCYTHE.get())) {
            return true;
        }
        if (mc.level != null) {
            return !mc.level.getEntitiesOfClass(
                    ThrownScytheEntity.class,
                    mc.player.getBoundingBox().inflate(96.0),
                    e -> e.isAlive() && e.getOwner() == mc.player
            ).isEmpty();
        }
        return false;
    }

    private static boolean hasFullSetEquipped(Minecraft mc) {
        if (mc.player == null) return false;
        return mc.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ARLECCHINO_HELMET.get())
                && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ARLECCHINO_CHESTPLATE.get())
                && mc.player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ARLECCHINO_LEGGINGS.get())
                && mc.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ARLECCHINO_BOOTS.get());
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            System.setProperty("arlecchino.hud.bottom", "0");
            return;
        }

        boolean hasWeapon = hasWeaponInInventoryOrFlight(mc);
        boolean hasFullSet = hasFullSetEquipped(mc);
        if (!hasWeapon && !hasFullSet) {
            System.setProperty("arlecchino.hud.bottom", "0");
            renderStunHudIfNeeded(mc, graphics);
            return;
        }

        Font font = mc.font;
        List<HudLine> lines = new ArrayList<>();

        // 1. Passive "Bond of Life" is displayed while weapon is in inventory/slots or full set is worn
        if (!hasFullSet) {
            lines.add(new HudLine("Отсрочка Долга: Неактивна", 0x9A9AA6));
        } else if (ClientHudState.passiveCdSec > 0) {
            int mins = ClientHudState.passiveCdSec / 60;
            int secs = ClientHudState.passiveCdSec % 60;
            lines.add(new HudLine(String.format(Locale.US, "Отсрочка Долга: КД %d:%02d", mins, secs), 0xFFB347));
        } else {
            lines.add(new HudLine("Отсрочка Долга: Активна", 0xFF4B5C));
        }

        // 2. Stance & Cooldowns (shown when weapon is in inventory/slots or while any timer is active)
        boolean showSkills = hasWeapon
                || ClientHudState.holdingScythe
                || ClientHudState.masqueSec > 0.05F
                || ClientHudState.skillCdSec > 0
                || ClientHudState.burstCdSec > 0
                || ClientHudState.throwCdSec > 0;

        if (showSkills) {
            if (ClientHudState.masqueSec > 0.05F) {
                lines.add(new HudLine(String.format(Locale.US, "Стойка Маски: %.1fс", ClientHudState.masqueSec), 0xFF6B7A));
            } else {
                lines.add(new HudLine("Стойка Маски: Нет", 0x8E8E98));
            }

            String skillKey = ClientEvents.getKeyLabel(ClientEvents.SKILL_KEY);
            String burstKey = ClientEvents.getKeyLabel(ClientEvents.BURST_KEY);
            String throwKey = ClientEvents.getKeyLabel(ClientEvents.THROW_KEY);

            if (ClientHudState.skillCdSec > 0) {
                lines.add(new HudLine("[" + skillKey + "] Всё прах: " + ClientHudState.skillCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("[" + skillKey + "] Всё прах: Готово", 0x9EE493));
            }

            if (ClientHudState.burstCdSec > 0) {
                lines.add(new HudLine("[" + burstKey + "] Восход: " + ClientHudState.burstCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("[" + burstKey + "] Восход: Готово", 0x9EE493));
            }

            if (ClientHudState.throwCdSec > 0) {
                lines.add(new HudLine("[" + throwKey + "] Бросок косы: " + ClientHudState.throwCdSec + "с", 0xD4A276));
            } else {
                lines.add(new HudLine("[" + throwKey + "] Бросок косы: Готово", 0x9EE493));
            }
        }

        int x = 10;
        int y = 14;
        int lineHeight = 13;
        int maxWidth = 0;
        for (HudLine line : lines) {
            maxWidth = Math.max(maxWidth, font.width(line.text()));
        }

        int padX = 7;
        int padY = 5;
        int boxW = maxWidth + padX * 2 + 4;
        int boxH = lines.size() * lineHeight + padY * 2 - 3;

        // Clean obsidian backdrop with crimson left accent bar (non-overlapping vertical stack)
        graphics.fill(x, y, x + boxW, y + boxH, 0xA80C0A10);
        graphics.fill(x, y, x + 2, y + boxH, hasFullSet ? 0xFFE02838 : 0xFF55505A);
        System.setProperty("arlecchino.hud.bottom", Integer.toString(y + boxH));

        int textY = y + padY;
        for (HudLine line : lines) {
            graphics.drawString(font, line.text(), x + padX + 2, textY, line.color(), true);
            textY += lineHeight;
        }

        renderStunHudIfNeeded(mc, graphics);
    }

    private static void renderStunHudIfNeeded(Minecraft mc, GuiGraphics graphics) {
        if (mc.player == null || !mc.player.isAlive()) {
            return;
        }
        float stunSec = ClientHudState.getStunRemainingSec();
        if (stunSec <= 0.05F) {
            return;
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
