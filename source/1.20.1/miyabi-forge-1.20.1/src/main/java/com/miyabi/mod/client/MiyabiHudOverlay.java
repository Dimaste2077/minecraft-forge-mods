package com.miyabi.mod.client;

import com.miyabi.mod.ability.MiyabiAbilities;
import com.miyabi.mod.event.ClientEvents;
import com.miyabi.mod.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MiyabiHudOverlay implements IGuiOverlay {
    public static final MiyabiHudOverlay INSTANCE = new MiyabiHudOverlay();

    private record HudLine(String text, int color) {}

    private static boolean hasKatanaInInventory(Minecraft mc) {
        if (mc.player == null) return false;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.TAILLESS.get())) return true;
        }
        return mc.player.containerMenu != null
                && mc.player.containerMenu.getCarried().is(ModItems.TAILLESS.get());
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            System.setProperty("miyabi.hud.bottom", "0");
            return;
        }

        boolean hasKatana = hasKatanaInInventory(mc);
        boolean hasFullSet = MiyabiAbilities.hasFullArmorSet(mc.player);
        if (!hasKatana && !hasFullSet) {
            System.setProperty("miyabi.hud.bottom", "0");
            renderStunHudIfNeeded(mc, graphics);
            return;
        }

        Font font = mc.font;
        List<HudLine> lines = new ArrayList<>();

        if (!hasFullSet) {
            lines.add(new HudLine("Парирование Иайдо: Неакт.", 0x9A9AA6));
        } else if (ClientHudState.deflectActive) {
            lines.add(new HudLine("Парирование Иайдо: ГОТОВО!", 0x70F5FF));
        } else {
            lines.add(new HudLine("Сет Секции 6: Активен", 0x62D8FF));
        }

        boolean showSkills = hasKatana || ClientHudState.holdingKatana
                || ClientHudState.frostStacks > 0 || ClientHudState.auraSec > 0.05F
                || ClientHudState.skillCdSec > 0 || ClientHudState.shimotsukiCdSec > 0 || ClientHudState.burstCdSec > 0;

        if (showSkills) {
            StringBuilder frostBar = new StringBuilder("Опавший Иней: ");
            for (int i = 0; i < 6; i++) {
                frostBar.append(i < ClientHudState.frostStacks ? "◆" : "◇");
            }
            frostBar.append(" (").append(ClientHudState.frostStacks).append("/6)");
            lines.add(new HudLine(frostBar.toString(), ClientHudState.frostStacks >= 3 ? 0x68F0FF : 0xA8C8D8));

            if (ClientHudState.auraSec > 0.05F) {
                lines.add(new HudLine(String.format(Locale.US, "Аура Секции 6: %.1fс", ClientHudState.auraSec), 0x80F4FF));
            }
            String skillKey = ClientEvents.getKeyLabel(ClientEvents.SKILL_KEY);
            String shimKey = ClientEvents.getKeyLabel(ClientEvents.SHIMOTSUKI_KEY);
            String burstKey = ClientEvents.getKeyLabel(ClientEvents.BURST_KEY);

            lines.add(ClientHudState.skillCdSec > 0
                    ? new HudLine("[" + skillKey + "] Хисэцу: " + ClientHudState.skillCdSec + "с", 0xD4A276)
                    : new HudLine("[" + skillKey + "] Хисэцу: Готово", 0x9EE493));

            if (ClientHudState.shimotsukiCdSec > 0) {
                lines.add(new HudLine("[" + shimKey + "] Симоцуки/Парир: " + ClientHudState.shimotsukiCdSec + "с", 0xD4A276));
            } else if (ClientHudState.frostStacks >= 6) {
                lines.add(new HudLine("[" + shimKey + "] Симоцуки Макс!: Готово", 0x70F5FF));
            } else if (ClientHudState.frostStacks >= 3) {
                lines.add(new HudLine("[" + shimKey + "] Симоцуки: Готово", 0x9EE493));
            } else {
                lines.add(new HudLine("[" + shimKey + "] Стойка парирования: Готово", 0x70F5FF));
            }

            lines.add(ClientHudState.burstCdSec > 0
                    ? new HudLine("[" + burstKey + "] Последний Снег: " + ClientHudState.burstCdSec + "с", 0xD4A276)
                    : new HudLine("[" + burstKey + "] Последний Снег: Готово", 0x9EE493));
        }

        int x = 10;
        int y = 14;
        for (String prop : new String[]{"arlecchino.hud.bottom", "remielle.hud.bottom",
                "raidenshogun.hud.bottom", "doomslayer.hud.bottom", "juggernaut.hud.bottom", "ronova.hud.bottom"}) {
            try {
                int otherBottom = Integer.parseInt(System.getProperty(prop, "0"));
                if (otherBottom > 0) y = Math.max(y, otherBottom + 6);
            } catch (NumberFormatException ignored) {
            }
        }

        int lineHeight = 13;
        int maxWidth = 0;
        for (HudLine line : lines) maxWidth = Math.max(maxWidth, font.width(line.text()));

        int padX = 7;
        int padY = 5;
        int boxW = maxWidth + padX * 2 + 4;
        int boxH = lines.size() * lineHeight + padY * 2 - 3;

        graphics.fill(x, y, x + boxW, y + boxH, 0xAC081018);
        graphics.fill(x, y, x + 2, y + boxH, hasFullSet ? 0xFF4CD8FF : 0xFF55505A);
        System.setProperty("miyabi.hud.bottom", Integer.toString(y + boxH));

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
                || ModList.get().isLoaded("raidenshogun") || ModList.get().isLoaded("doomslayer")
                || ModList.get().isLoaded("ronova")) {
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
        graphics.fill(x, y, x + w, y + 16, 0xB808121A);
        graphics.drawString(mc.font, text, x + 7, y + 4, 0xFF70F5FF, true);
    }
}
