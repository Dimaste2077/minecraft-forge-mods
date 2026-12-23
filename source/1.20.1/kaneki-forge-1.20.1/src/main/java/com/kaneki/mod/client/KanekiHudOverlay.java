package com.kaneki.mod.client;

import com.kaneki.mod.event.ClientEvents;
import com.kaneki.mod.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class KanekiHudOverlay implements IGuiOverlay {
    public static final KanekiHudOverlay INSTANCE = new KanekiHudOverlay();

    private record HudLine(String text, int color) {}

    private static boolean hasFullSetEquipped(Minecraft mc) {
        if (mc.player == null) return false;
        return mc.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.KANEKI_HELMET.get())
                && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.KANEKI_CHESTPLATE.get())
                && mc.player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.KANEKI_LEGGINGS.get())
                && mc.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.KANEKI_BOOTS.get());
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            System.setProperty("kaneki.hud.bottom", "0");
            return;
        }

        boolean hasFullSet = hasFullSetEquipped(mc);
        if (!hasFullSet && !ClientHudState.kaguneActive && ClientHudState.enragedSec <= 0.05F) {
            System.setProperty("kaneki.hud.bottom", "0");
            renderStunHudIfNeeded(mc, graphics);
            return;
        }

        Font font = mc.font;
        List<HudLine> lines = new ArrayList<>();

        String toggleKey = ClientEvents.getKeyLabel(ClientEvents.TOGGLE_KEY);
        String leapKey = ClientEvents.getKeyLabel(ClientEvents.LUNGE_KEY);
        String whipKey = ClientEvents.getKeyLabel(ClientEvents.SLAM_KEY);
        String enragedKey = ClientEvents.getKeyLabel(ClientEvents.KAKUJA_KEY);

        if (ClientHudState.enragedSec > 0.05F) {
            lines.add(new HudLine(String.format(Locale.US, "Сколопендра: %.1fс (+20%% Урон | -10%% DR)", ClientHudState.enragedSec), 0xFFFF385C));
        } else if (ClientHudState.kaguneActive) {
            String handHint = mc.player.getMainHandItem().isEmpty() ? "ЛКМ: Щупальца (9.8)" : "Уберите предмет!";
            int col = mc.player.getMainHandItem().isEmpty() ? 0xFFE63946 : 0xFFFFAA44;
            lines.add(new HudLine("[" + toggleKey + "] Кагунэ: " + handHint, col));
        } else {
            lines.add(new HudLine("[" + toggleKey + "] Кагунэ Ринкаку: Скрыто", 0xFF9A9AA6));
        }

        if (ClientHudState.passiveCdSec > 0) {
            lines.add(new HudLine("Реген гуля: КД " + ClientHudState.passiveCdSec + "с | Вечная связь: " + ClientHudState.entwinedStacks + "/6", 0xFFFFB347));
        } else {
            lines.add(new HudLine("Вечная связь: " + ClientHudState.entwinedStacks + "/6 (+" + (ClientHudState.entwinedStacks * 3) + "% КД)", 0xFF9EE493));
        }

        int rc = Math.max(0, Math.min(100, ClientHudState.rcCells));
        lines.add(new HudLine("RC-клетки: " + rc + "/100", rc >= 60 ? 0xFFFF5C77 : 0xFFD0A8B0));

        if (ClientHudState.kaguneActive || ClientHudState.leapCharges < ClientHudState.leapMaxCharges
                || ClientHudState.whipCdSec > 0 || ClientHudState.enragedCdSec > 0) {
            String chainInfo = ClientHudState.leapChainSec > 0.05F
                    ? String.format(Locale.US, " [ЦЕПЬ %.1fс]", ClientHudState.leapChainSec)
                    : "";
            String leapCdInfo = ClientHudState.leapCharges < ClientHudState.leapMaxCharges && ClientHudState.leapCdSec > 0
                    ? " (" + ClientHudState.leapCdSec + "с)"
                    : "";
            int leapCol = ClientHudState.leapAiming ? 0xFFFF4D6D : (ClientHudState.leapCharges > 0 ? 0xFF9EE493 : 0xFFD4A276);
            String aimTag = ClientHudState.leapAiming ? " [ПРИЦЕЛ: отпустите | ПКМ-отмена]" : "";
            lines.add(new HudLine("[" + leapKey + "] Прыжок: " + ClientHudState.leapCharges + "/" + ClientHudState.leapMaxCharges + leapCdInfo + chainInfo + aimTag, leapCol));

            if (ClientHudState.whipCdSec > 0) {
                lines.add(new HudLine("[" + whipKey + "] Свободных нет: " + ClientHudState.whipCdSec + "с", 0xFFD4A276));
            } else {
                lines.add(new HudLine("[" + whipKey + "] Свободных нет: Готово", 0xFF9EE493));
            }

            if (ClientHudState.enragedCdSec > 0) {
                lines.add(new HudLine("[" + enragedKey + "] Ярость: КД " + ClientHudState.enragedCdSec + "с", 0xFFD4A276));
            } else if (ClientHudState.hasMarkedTarget) {
                lines.add(new HudLine("[" + enragedKey + "] Ярость: ДОСТУПНО (Метка!)", 0xFFFF4D6D));
            } else if (rc < 60 && ClientHudState.enragedSec <= 0.05F) {
                lines.add(new HudLine("[" + enragedKey + "] Ярость: 60 RC или Метка", 0xFFB88890));
            } else {
                lines.add(new HudLine("[" + enragedKey + "] Ярость: Готово", 0xFFFF6B8B));
            }
        }

        int x = 10;
        int y = 14;
        for (String prop : new String[]{"arlecchino.hud.bottom", "doomslayer.hud.bottom", "juggernaut.hud.bottom", "miyabi.hud.bottom", "raidenshogun.hud.bottom", "remielle.hud.bottom", "ronova.hud.bottom"}) {
            try {
                int bottom = Integer.parseInt(System.getProperty(prop, "0"));
                if (bottom > 0) {
                    y = Math.max(y, bottom + 6);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        int lineHeight = 13;
        int maxWidth = 118;
        for (HudLine line : lines) {
            maxWidth = Math.max(maxWidth, font.width(line.text()));
        }

        int padX = 7;
        int padY = 5;
        int boxW = maxWidth + padX * 2 + 4;
        int boxH = lines.size() * lineHeight + padY * 2 + 4;

        graphics.fill(x, y, x + boxW, y + boxH, 0xAC0C090E);
        int barColor = ClientHudState.enragedSec > 0.05F ? 0xFFFF2442 : (ClientHudState.kaguneActive ? 0xFFD92132 : 0xFF554A54);
        graphics.fill(x, y, x + 2, y + boxH, barColor);
        System.setProperty("kaneki.hud.bottom", Integer.toString(y + boxH));

        int textY = y + padY;
        for (int i = 0; i < lines.size(); i++) {
            HudLine line = lines.get(i);
            graphics.drawString(font, line.text(), x + padX + 2, textY, line.color(), true);
            textY += lineHeight;
            if (i == 2) {
                int trackX = x + padX + 2;
                int trackW = maxWidth;
                graphics.fill(trackX, textY - 2, trackX + trackW, textY + 1, 0x90281018);
                int fillW = Math.round(trackW * (rc / 100.0F));
                int fillColor = ClientHudState.enragedSec > 0.05F ? 0xFFFF2E55 : (rc >= 60 ? 0xFFE63946 : 0xFF9E2A3B);
                graphics.fill(trackX, textY - 2, trackX + fillW, textY + 1, fillColor);
                textY += 4;
            }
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
        for (String prop : new String[]{"arlecchino.hud.bottom", "doomslayer.hud.bottom", "juggernaut.hud.bottom", "kaneki.hud.bottom", "miyabi.hud.bottom", "raidenshogun.hud.bottom", "remielle.hud.bottom", "ronova.hud.bottom"}) {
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
        graphics.fill(x, y, x + 2, y + boxH, 0xFFE63946);
        graphics.drawString(font, text, x + padX + 2, y + padY, 0xFFFFB4C2, true);

        float frac = ClientHudState.stunMaxSec > 0.05F
                ? Math.min(1.0F, Math.max(0.0F, stunSec / ClientHudState.stunMaxSec))
                : 1.0F;
        int trackX = x + padX + 2;
        int trackY = y + padY + 11;
        graphics.fill(trackX, trackY, trackX + barW, trackY + 3, 0x902A1216);
        graphics.fill(trackX, trackY, trackX + Math.round(barW * frac), trackY + 3, 0xFFFF385C);
    }
}
