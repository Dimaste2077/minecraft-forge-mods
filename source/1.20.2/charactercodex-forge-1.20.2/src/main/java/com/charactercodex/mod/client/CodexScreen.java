package com.charactercodex.mod.client;

import com.charactercodex.mod.CodexData;
import com.charactercodex.mod.CodexData.AbilityEntry;
import com.charactercodex.mod.CodexData.CharacterEntry;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CodexScreen extends Screen {
    private static int savedCharacterIndex = 0;
    private static boolean savedArmorView = false;

    private int selectedIndex = savedCharacterIndex;
    private boolean armorView = savedArmorView;
    private float scrollY = 0.0F;
    private int maxScroll = 0;

    private float modelYawDrag = 22.0F;
    private boolean draggingModel = false;
    private boolean draggingScrollbar = false;

    // Layout cache computed on init/render
    private int panelX, panelY, panelW, panelH;
    private int sidebarW = 108;
    private int pageX, pageW;
    private int skinBoxX, skinBoxY, skinBoxW, skinBoxH;
    private int toggleBtnX, toggleBtnY, toggleBtnW, toggleBtnH;
    private int scrollAreaX, scrollAreaY, scrollAreaW, scrollAreaH;
    private int closeBtnX, closeBtnY, closeBtnW, closeBtnH;
    private int prevBtnX, nextBtnX, navBtnY, navBtnW, navBtnH;

    private final Map<String, LivingEntity> cachedBossEntities = new HashMap<>();
    private final Map<String, ArmorStand> cachedArmorStands = new HashMap<>();
    private PlayerModel<LivingEntity> fallbackWideModel;
    private PlayerModel<LivingEntity> fallbackSlimModel;

    private List<DocBlock> currentBlocks = List.of();
    private int cachedBlockIndex = -1;
    private int cachedBlockWidth = -1;
    private boolean cachedBlockLangRu = true;

    private sealed interface DocBlock permits HeaderBlock, LineBlock, AbilityBlock, SpacerBlock {
        int height();
    }

    private record HeaderBlock(String text, int accentColor) implements DocBlock {
        @Override public int height() { return 16; }
    }

    private record LineBlock(List<FormattedCharSequence> lines, int color, boolean indent) implements DocBlock {
        @Override public int height() { return lines.size() * 10 + 2; }
    }

    private record AbilityBlock(
            String title,
            String keyText,
            String cooldown,
            List<FormattedCharSequence> descLines,
            int accentColor
    ) implements DocBlock {
        @Override public int height() { return 18 + descLines.size() * 10 + 8; }
    }

    private record SpacerBlock(int px) implements DocBlock {
        @Override public int height() { return px; }
    }

    public CodexScreen() {
        super(Component.translatable("gui.charactercodex.title"));
    }

    public static void openScreen() {
        Minecraft.getInstance().setScreen(new CodexScreen());
    }

    private static boolean isRussian() {
        Minecraft mc = Minecraft.getInstance();
        String code = mc.getLanguageManager().getSelected();
        return code == null || code.startsWith("ru") || code.startsWith("uk") || code.startsWith("be");
    }

    @Override
    protected void init() {
        super.init();
        computeLayout();
        rebuildDocumentIfNeeded();
    }

    private void computeLayout() {
        panelW = Math.min(464, Math.max(310, this.width - 18));
        panelH = Math.min(316, Math.max(216, this.height - 16));
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;

        sidebarW = panelW < 360 ? 88 : 108;
        pageX = panelX + sidebarW + 1;
        pageW = panelW - sidebarW - 2;

        skinBoxW = Math.min(144, pageW - 24);
        skinBoxH = panelH < 245 ? 74 : 92;
        skinBoxX = pageX + (pageW - skinBoxW) / 2;
        skinBoxY = panelY + 34;

        toggleBtnW = 58;
        toggleBtnH = 14;
        toggleBtnX = skinBoxX + skinBoxW - toggleBtnW - 3;
        toggleBtnY = skinBoxY + 3;

        closeBtnW = 16;
        closeBtnH = 14;
        closeBtnX = panelX + panelW - closeBtnW - 5;
        closeBtnY = panelY + 5;

        navBtnW = 18;
        navBtnH = 14;
        navBtnY = panelY + panelH - navBtnH - 6;
        prevBtnX = panelX + 6;
        nextBtnX = panelX + sidebarW - navBtnW - 6;

        scrollAreaX = pageX + 8;
        scrollAreaY = skinBoxY + skinBoxH + 6;
        scrollAreaW = pageW - 18;
        scrollAreaH = (panelY + panelH - 7) - scrollAreaY;
    }

    private CharacterEntry currentCharacter() {
        selectedIndex = Mth.clamp(selectedIndex, 0, CodexData.CHARACTERS.size() - 1);
        return CodexData.CHARACTERS.get(selectedIndex);
    }

    private void selectCharacter(int idx) {
        int next = Math.floorMod(idx, CodexData.CHARACTERS.size());
        if (next != selectedIndex) {
            selectedIndex = next;
            savedCharacterIndex = next;
            scrollY = 0.0F;
            cachedBlockIndex = -1;
            rebuildDocumentIfNeeded();
        }
    }

    private void rebuildDocumentIfNeeded() {
        boolean ru = isRussian();
        int textWrapW = Math.max(120, scrollAreaW - 14);
        if (cachedBlockIndex == selectedIndex && cachedBlockWidth == textWrapW && cachedBlockLangRu == ru) {
            return;
        }
        cachedBlockIndex = selectedIndex;
        cachedBlockWidth = textWrapW;
        cachedBlockLangRu = ru;

        CharacterEntry ch = currentCharacter();
        List<DocBlock> blocks = new ArrayList<>();

        // 1. ARMOR SECTION
        blocks.add(new HeaderBlock(ru ? "БРОНЯ И КОМПЛЕКТ" : "ARMOR & SET BONUS", ch.accentColor()));
        blocks.add(new LineBlock(this.font.split(Component.literal(ru ? ch.armorTitleRu() : ch.armorTitleEn()), textWrapW), 0xFFF2E8CF, false));
        List<String> armorLines = ru ? ch.armorLinesRu() : ch.armorLinesEn();
        for (String line : armorLines) {
            blocks.add(new LineBlock(this.font.split(Component.literal("• " + line), textWrapW - 6), 0xFFD4D0DA, true));
        }
        blocks.add(new SpacerBlock(6));

        // 2. WEAPON & STYLE SECTION
        blocks.add(new HeaderBlock(ru ? "ОРУЖИЕ И СТИЛЬ БОЯ" : "WEAPON & COMBAT STYLE", ch.accentColor()));
        blocks.add(new LineBlock(this.font.split(Component.literal(ru ? ch.weaponTitleRu() : ch.weaponTitleEn()), textWrapW), 0xFFF2E8CF, false));
        List<String> weaponLines = ru ? ch.weaponLinesRu() : ch.weaponLinesEn();
        for (String line : weaponLines) {
            blocks.add(new LineBlock(this.font.split(Component.literal("• " + line), textWrapW - 6), 0xFFD4D0DA, true));
        }
        blocks.add(new SpacerBlock(6));

        // 3. PASSIVE ABILITY
        blocks.add(new HeaderBlock(ru ? "ПАССИВНАЯ СПОСОБНОСТЬ" : "PASSIVE ABILITY", ch.accentColor()));
        blocks.add(new AbilityBlock(
                ru ? ch.passiveNameRu() : ch.passiveNameEn(),
                ru ? "Пассивка" : "Passive",
                ru ? ch.passiveCooldownRu() : ch.passiveCooldownEn(),
                this.font.split(Component.literal(ru ? ch.passiveDescRu() : ch.passiveDescEn()), textWrapW - 10),
                ch.accentColor()
        ));
        blocks.add(new SpacerBlock(4));

        // 4. ACTIVE ABILITIES
        blocks.add(new HeaderBlock(ru ? "СПОСОБНОСТИ" : "ABILITIES", ch.accentColor()));
        for (AbilityEntry ab : ch.abilities()) {
            String resolvedKey = resolveLiveKeybind(ab.keyId(), ru ? ab.fallbackKeyRu() : ab.fallbackKeyEn(), ru);
            blocks.add(new AbilityBlock(
                    ru ? ab.nameRu() : ab.nameEn(),
                    resolvedKey,
                    ru ? ab.cooldownRu() : ab.cooldownEn(),
                    this.font.split(Component.literal(ru ? ab.descRu() : ab.descEn()), textWrapW - 10),
                    ch.accentColor()
            ));
        }
        blocks.add(new SpacerBlock(6));

        currentBlocks = blocks;
        int totalH = 0;
        for (DocBlock b : currentBlocks) {
            totalH += b.height();
        }
        maxScroll = Math.max(0, totalH - scrollAreaH + 6);
        scrollY = Mth.clamp(scrollY, 0.0F, maxScroll);
    }

    private String resolveLiveKeybind(String keyId, String fallback, boolean ru) {
        if (keyId != null && !keyId.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options != null) {
                for (KeyMapping km : mc.options.keyMappings) {
                    if (keyId.equals(km.getName())) {
                        if (km.isUnbound()) {
                            if ("key.ronova.eye_spark".equals(keyId)) {
                                return ru ? "ЛКМ (пустая рука)" : "LMB (Empty Hand)";
                            }
                            return ru ? "Не назначена" : "Unbound";
                        }
                        if (km.getKey().getType() == InputConstants.Type.KEYSYM
                                || km.getKey().getType() == InputConstants.Type.MOUSE) {
                            return km.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
                        }
                    }
                }
            }
        }
        return fallback;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        computeLayout();
        rebuildDocumentIfNeeded();

        // Atmospheric backdrop
        g.fillGradient(0, 0, this.width, this.height, 0xC607050C, 0xDC040307);

        CharacterEntry ch = currentCharacter();
        int accent = ch.accentColor();
        int accentDim = (0x44 << 24) | (accent & 0x00FFFFFF);
        int accentMid = (0xAA << 24) | (accent & 0x00FFFFFF);

        // Main outer grimoire panel
        g.fill(panelX - 2, panelY - 2, panelX + panelW + 2, panelY + panelH + 2, 0xFF0A080F);
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF514111B);
        drawBorder(g, panelX, panelY, panelW, panelH, 0xFF4A3D58);
        g.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + 3, accent);

        // Sidebar background & divider
        g.fill(panelX + 1, panelY + 3, panelX + sidebarW, panelY + panelH - 1, 0xFF0E0C14);
        g.fill(panelX + sidebarW, panelY + 3, panelX + sidebarW + 1, panelY + panelH - 1, 0xFF3A3147);

        boolean ru = isRussian();

        // Sidebar header
        String sideTitle = ru ? "ПЕРСОНАЖИ" : "CHARACTERS";
        g.drawCenteredString(this.font, sideTitle, panelX + sidebarW / 2, panelY + 10, 0xFFD8D0E4);
        g.fill(panelX + 8, panelY + 21, panelX + sidebarW - 8, panelY + 22, 0xFF2D2638);

        // Sidebar character buttons
        int rowTop = panelY + 26;
        int availSideH = navBtnY - rowTop - 4;
        int rowH = Math.min(28, Math.max(20, availSideH / CodexData.CHARACTERS.size() - 2));
        for (int i = 0; i < CodexData.CHARACTERS.size(); i++) {
            CharacterEntry item = CodexData.CHARACTERS.get(i);
            int ry = rowTop + i * (rowH + 2);
            int rx = panelX + 5;
            int rw = sidebarW - 10;
            boolean active = (i == selectedIndex);
            boolean hovered = mouseX >= rx && mouseX <= rx + rw && mouseY >= ry && mouseY <= ry + rowH;
            boolean loaded = ModList.get().isLoaded(item.modId());

            int bg = active ? 0xFF261E31 : (hovered ? 0xFF1B1624 : 0xFF13101A);
            g.fill(rx, ry, rx + rw, ry + rowH, bg);
            if (active || hovered) {
                drawBorder(g, rx, ry, rw, rowH, active ? item.accentColor() : 0xFF4E4360);
            }
            g.fill(rx, ry, rx + 3, ry + rowH, item.accentColor());

            String label = ru ? item.shortNameRu() : item.shortNameEn();
            if (this.font.width(label) > rw - 14) {
                label = this.font.plainSubstrByWidth(label, rw - 17) + "..";
            }
            g.drawString(this.font, label, rx + 6, ry + (rowH - 8) / 2 - (rowH >= 24 ? 3 : 0),
                    active ? 0xFFFFFFFF : 0xFFC5BECD, true);

            if (rowH >= 24) {
                String st = loaded ? (ru ? "активен" : "loaded") : (ru ? "не скачан" : "missing");
                g.drawString(this.font, st, rx + 6, ry + rowH - 9, loaded ? 0xFF5CE08C : 0xFF7B7487, false);
            }
        }

        // Sidebar pagination footer
        boolean prevHov = isInside(mouseX, mouseY, prevBtnX, navBtnY, navBtnW, navBtnH);
        boolean nextHov = isInside(mouseX, mouseY, nextBtnX, navBtnY, navBtnW, navBtnH);
        g.fill(prevBtnX, navBtnY, prevBtnX + navBtnW, navBtnY + navBtnH, prevHov ? 0xFF2C2438 : 0xFF1B1624);
        drawBorder(g, prevBtnX, navBtnY, navBtnW, navBtnH, 0xFF4A3D58);
        g.drawCenteredString(this.font, "<", prevBtnX + navBtnW / 2, navBtnY + 3, 0xFFEAE4F2);

        g.fill(nextBtnX, navBtnY, nextBtnX + navBtnW, navBtnY + navBtnH, nextHov ? 0xFF2C2438 : 0xFF1B1624);
        drawBorder(g, nextBtnX, navBtnY, navBtnW, navBtnH, 0xFF4A3D58);
        g.drawCenteredString(this.font, ">", nextBtnX + navBtnW / 2, navBtnY + 3, 0xFFEAE4F2);

        String pageCounter = (selectedIndex + 1) + " / " + CodexData.CHARACTERS.size();
        g.drawCenteredString(this.font, pageCounter, panelX + sidebarW / 2, navBtnY + 3, 0xFFB8B0C4);

        // Close button
        boolean closeHov = isInside(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH);
        g.fill(closeBtnX, closeBtnY, closeBtnX + closeBtnW, closeBtnY + closeBtnH, closeHov ? 0xFF6B1E2A : 0xFF241C2B);
        drawBorder(g, closeBtnX, closeBtnY, closeBtnW, closeBtnH, closeHov ? 0xFFFF5A6A : 0xFF4A3D58);
        g.drawCenteredString(this.font, "X", closeBtnX + closeBtnW / 2, closeBtnY + 3, 0xFFF2ECE4);

        // === TOP CENTERED TITLE (Сверху по середине как заголовок) ===
        int centerX = pageX + pageW / 2;
        String title = ru ? ch.titleRu() : ch.titleEn();
        g.pose().pushPose();
        float titleScale = this.font.width(title) * 1.15F > pageW - 44 ? 1.0F : 1.15F;
        g.pose().translate(centerX, panelY + 8, 0);
        g.pose().scale(titleScale, titleScale, 1.0F);
        g.drawCenteredString(this.font, title, 0, 0, accent);
        g.pose().popPose();

        String subtitle = ru ? ch.roleRu() : ch.roleEn();
        g.drawCenteredString(this.font, subtitle, centerX, panelY + 21, 0xFFBEB7C9);
        g.fill(pageX + 24, panelY + 31, pageX + pageW - 24, panelY + 32, accentDim);

        // === CHARACTER SKIN SHOWCASE (Чуть ниже - скин персонажа) ===
        g.fillGradient(skinBoxX, skinBoxY, skinBoxX + skinBoxW, skinBoxY + skinBoxH, 0xFF1A1525, 0xFF0C0A12);
        drawBorder(g, skinBoxX, skinBoxY, skinBoxW, skinBoxH, accentMid);

        // Pedestal floor glow
        g.fill(skinBoxX + 16, skinBoxY + skinBoxH - 11, skinBoxX + skinBoxW - 16, skinBoxY + skinBoxH - 9, accentDim);

        renderCharacterSkinShowcase(g, ch, mouseX, mouseY, partialTick);

        // Mode toggle pill (Boss / Armor)
        boolean toggleHov = isInside(mouseX, mouseY, toggleBtnX, toggleBtnY, toggleBtnW, toggleBtnH);
        String modeLabel = armorView
                ? Component.translatable("gui.charactercodex.mode.armor").getString()
                : Component.translatable("gui.charactercodex.mode.boss").getString();
        g.fill(toggleBtnX, toggleBtnY, toggleBtnX + toggleBtnW, toggleBtnY + toggleBtnH,
                toggleHov ? 0xDD2E253D : 0xBB161220);
        drawBorder(g, toggleBtnX, toggleBtnY, toggleBtnW, toggleBtnH, toggleHov ? accent : 0xFF564B68);
        g.drawCenteredString(this.font, modeLabel, toggleBtnX + toggleBtnW / 2, toggleBtnY + 3, 0xFFE8E2F0);

        // Small loaded badge on left side of skin box
        boolean modLoaded = ModList.get().isLoaded(ch.modId());
        String statusText = modLoaded ? (ru ? "В игре" : "Active") : (ru ? "Превью" : "Preview");
        int statusColor = modLoaded ? 0xFF5CE08C : 0xFFA29AAE;
        g.drawString(this.font, statusText, skinBoxX + 5, skinBoxY + 5, statusColor, false);

        // === SCROLLABLE DESCRIPTION SECTION (Сначала броня, затем все способности) ===
        g.fill(scrollAreaX - 2, scrollAreaY - 2, scrollAreaX + scrollAreaW + 2, scrollAreaY + scrollAreaH + 2, 0xCC0D0B12);
        drawBorder(g, scrollAreaX - 2, scrollAreaY - 2, scrollAreaW + 4, scrollAreaH + 4, 0xFF332B40);

        g.enableScissor(scrollAreaX, scrollAreaY, scrollAreaX + scrollAreaW - 8, scrollAreaY + scrollAreaH);
        int yCursor = scrollAreaY + 4 - Math.round(scrollY);
        for (DocBlock block : currentBlocks) {
            if (yCursor + block.height() >= scrollAreaY - 12 && yCursor <= scrollAreaY + scrollAreaH + 12) {
                renderDocBlock(g, block, scrollAreaX + 4, yCursor, scrollAreaW - 14);
            }
            yCursor += block.height();
        }
        g.flush();
        g.disableScissor();

        // Scrollbar
        if (maxScroll > 0) {
            int barX = scrollAreaX + scrollAreaW - 5;
            int barY = scrollAreaY + 2;
            int barH = scrollAreaH - 4;
            g.fill(barX, barY, barX + 4, barY + barH, 0xFF1D1826);
            int thumbH = Math.max(18, (int) ((barH * (float) scrollAreaH) / (scrollAreaH + maxScroll)));
            int thumbY = barY + (int) (((barH - thumbH) * scrollY) / maxScroll);
            g.fill(barX, thumbY, barX + 4, thumbY + thumbH, accent);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderDocBlock(GuiGraphics g, DocBlock block, int x, int y, int width) {
        if (block instanceof HeaderBlock hb) {
            g.fill(x, y + 2, x + 3, y + 12, hb.accentColor());
            g.drawString(this.font, hb.text(), x + 7, y + 3, hb.accentColor(), true);
            g.fill(x, y + 13, x + width, y + 14, (0x44 << 24) | (hb.accentColor() & 0x00FFFFFF));
        } else if (block instanceof LineBlock lb) {
            int ly = y;
            int lx = lb.indent() ? x + 6 : x + 2;
            for (FormattedCharSequence line : lb.lines()) {
                g.drawString(this.font, line, lx, ly, lb.color(), false);
                ly += 10;
            }
        } else if (block instanceof AbilityBlock ab) {
            int cardH = ab.height() - 4;
            g.fill(x + 1, y, x + width - 1, y + cardH, 0xFF181421);
            g.fill(x + 1, y, x + 3, y + cardH, ab.accentColor());
            drawBorder(g, x + 1, y, width - 2, cardH, 0xFF342C44);

            // Title row
            int textX = x + 7;
            String title = ab.title();
            int rightReserve = this.font.width(ab.cooldown()) + this.font.width(ab.keyText()) + 24;
            if (this.font.width(title) > width - rightReserve && width - rightReserve > 45) {
                title = this.font.plainSubstrByWidth(title, width - rightReserve - 6) + "..";
            }
            g.drawString(this.font, title, textX, y + 4, 0xFFFFFFFF, true);

            // Key pill + CD pill aligned right
            int rx = x + width - 5;
            if (ab.cooldown() != null && !ab.cooldown().isEmpty()) {
                int cdW = this.font.width(ab.cooldown()) + 6;
                rx -= cdW;
                g.fill(rx, y + 3, rx + cdW, y + 13, 0xFF282233);
                g.drawString(this.font, ab.cooldown(), rx + 3, y + 4, 0xFFAEE4FF, false);
                rx -= 4;
            }
            if (ab.keyText() != null && !ab.keyText().isEmpty()) {
                int kW = this.font.width(ab.keyText()) + 6;
                rx -= kW;
                g.fill(rx, y + 3, rx + kW, y + 13, (0x38 << 24) | (ab.accentColor() & 0x00FFFFFF));
                drawBorder(g, rx, y + 3, kW, 10, ab.accentColor());
                g.drawString(this.font, ab.keyText(), rx + 3, y + 4, 0xFFFFE79A, false);
            }

            int dy = y + 16;
            for (FormattedCharSequence line : ab.descLines()) {
                g.drawString(this.font, line, x + 7, dy, 0xFFD4D0DA, false);
                dy += 10;
            }
        }
    }

    private void renderCharacterSkinShowcase(GuiGraphics g, CharacterEntry ch, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        int centerX = skinBoxX + skinBoxW / 2;
        int baseY = skinBoxY + skinBoxH - 12;
        int scale = skinBoxH < 82 ? 25 : 30;

        float yawOffset = modelYawDrag;
        if (!draggingModel && isInside(mouseX, mouseY, skinBoxX, skinBoxY, skinBoxW, skinBoxH)) {
            yawOffset = modelYawDrag + (mouseX - centerX) * 0.45F;
        }
        float pitchDeg = Mth.clamp((baseY - 35 - mouseY) * 0.14F, -18.0F, 18.0F);

        g.enableScissor(skinBoxX + 1, skinBoxY + 1, skinBoxX + skinBoxW - 1, skinBoxY + skinBoxH - 1);
        try {
            LivingEntity previewEntity = null;
            if (mc.level != null && ModList.get().isLoaded(ch.modId())) {
                previewEntity = armorView ? getOrCreateArmorStand(ch) : getOrCreateBossEntity(ch);
            }
            if (previewEntity != null) {
                if (mc.player != null) {
                    previewEntity.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ());
                    previewEntity.xo = previewEntity.getX();
                    previewEntity.yo = previewEntity.getY();
                    previewEntity.zo = previewEntity.getZ();
                    previewEntity.tickCount = mc.player.tickCount;
                }
                renderLivingEntitySafe(g, centerX, baseY, scale, yawOffset, pitchDeg, previewEntity);
            } else {
                renderFallbackSkinModel(g, ch, centerX, baseY, scale, yawOffset, pitchDeg);
            }
        } catch (Throwable ignored) {
            renderFallbackSkinModel(g, ch, centerX, baseY, scale, yawOffset, pitchDeg);
        }
        g.flush();
        g.disableScissor();
    }

    private LivingEntity getOrCreateBossEntity(CharacterEntry ch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        return cachedBossEntities.computeIfAbsent(ch.modId(), id -> {
            ResourceLocation rl = ResourceLocation.tryParse(ch.bossEntityId());
            if (rl == null) return null;
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(rl);
            if (type == null) return null;
            Entity created = type.create(mc.level);
            if (created instanceof LivingEntity living) {
                equipItemIfPresent(living, EquipmentSlot.MAINHAND, ch.mainWeaponId());
                equipItemIfPresent(living, EquipmentSlot.OFFHAND, ch.offhandWeaponId());
                return living;
            }
            return null;
        });
    }

    private ArmorStand getOrCreateArmorStand(CharacterEntry ch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        return cachedArmorStands.computeIfAbsent(ch.modId(), id -> {
            ArmorStand stand = new ArmorStand(mc.level, 0.0D, 0.0D, 0.0D);
            stand.setNoBasePlate(true);
            stand.setShowArms(true);
            equipItemIfPresent(stand, EquipmentSlot.HEAD, ch.helmetId());
            equipItemIfPresent(stand, EquipmentSlot.CHEST, ch.chestplateId());
            equipItemIfPresent(stand, EquipmentSlot.LEGS, ch.leggingsId());
            equipItemIfPresent(stand, EquipmentSlot.FEET, ch.bootsId());
            equipItemIfPresent(stand, EquipmentSlot.MAINHAND, ch.mainWeaponId());
            equipItemIfPresent(stand, EquipmentSlot.OFFHAND, ch.offhandWeaponId());
            return stand;
        });
    }

    private static void equipItemIfPresent(LivingEntity entity, EquipmentSlot slot, String itemId) {
        if (itemId == null) return;
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        if (rl == null) return;
        Item item = ForgeRegistries.ITEMS.getValue(rl);
        if (item != null) {
            entity.setItemSlot(slot, new ItemStack(item));
        }
    }

    private void renderLivingEntitySafe(GuiGraphics g, int x, int y, int scale, float yawDeg, float pitchDeg, LivingEntity entity) {
        Quaternionf poseRot = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camRot = new Quaternionf().rotateX(pitchDeg * ((float) Math.PI / 180.0F));
        poseRot.mul(camRot);

        float oldBodyYaw = entity.yBodyRot;
        float oldBodyYawO = entity.yBodyRotO;
        float oldYaw = entity.getYRot();
        float oldYawO = entity.yRotO;
        float oldPitch = entity.getXRot();
        float oldHeadYawO = entity.yHeadRotO;
        float oldHeadYaw = entity.yHeadRot;

        float bodyYaw = 180.0F + yawDeg;
        entity.yBodyRot = bodyYaw;
        entity.yBodyRotO = bodyYaw;
        entity.setYRot(bodyYaw);
        entity.yRotO = bodyYaw;
        entity.setXRot(-pitchDeg * 0.4F);
        entity.yHeadRot = bodyYaw;
        entity.yHeadRotO = bodyYaw;

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate((float) x, (float) y, 120.0F);
        pose.mulPoseMatrix((new Matrix4f()).scaling((float) scale, (float) scale, (float) (-scale)));
        pose.mulPose(poseRot);

        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        camRot.conjugate();
        dispatcher.overrideCameraOrientation(camRot);
        dispatcher.setRenderShadow(false);
        RenderSystem.runAsFancy(() ->
                dispatcher.render(entity, 0.0D, 0.0D, 0.0D, 0.0F, 1.0F, pose, g.bufferSource(), 15728880)
        );
        g.flush();
        dispatcher.setRenderShadow(true);
        pose.popPose();
        Lighting.setupFor3DItems();

        entity.yBodyRot = oldBodyYaw;
        entity.yBodyRotO = oldBodyYawO;
        entity.setYRot(oldYaw);
        entity.yRotO = oldYawO;
        entity.setXRot(oldPitch);
        entity.yHeadRotO = oldHeadYawO;
        entity.yHeadRot = oldHeadYaw;
    }

    private void renderFallbackSkinModel(GuiGraphics g, CharacterEntry ch, int x, int y, int scale, float yawDeg, float pitchDeg) {
        Minecraft mc = Minecraft.getInstance();
        if (fallbackWideModel == null) {
            fallbackWideModel = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            fallbackSlimModel = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        PlayerModel<LivingEntity> model = ch.slimBossModel() ? fallbackSlimModel : fallbackWideModel;
        model.young = false;
        model.crouching = false;
        model.riding = false;
        model.setAllVisible(true);
        model.head.xRot = pitchDeg * 0.01F;
        model.head.yRot = 0.0F;
        model.hat.copyFrom(model.head);
        model.body.xRot = 0.0F;
        model.body.yRot = 0.0F;
        model.rightArm.xRot = 0.0F;
        model.rightArm.zRot = 0.05F;
        model.leftArm.xRot = 0.0F;
        model.leftArm.zRot = -0.05F;
        model.rightLeg.xRot = 0.0F;
        model.leftLeg.xRot = 0.0F;

        ResourceLocation tex = ResourceLocation.tryParse(ch.fallbackTexture());
        if (tex == null) return;

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate((float) x, (float) (y - Math.round(scale * 1.45F)), 120.0F);
        pose.scale((float) scale, (float) scale, (float) (-scale));
        pose.mulPose(new Quaternionf().rotateX(-pitchDeg * 0.01745F).rotateY(yawDeg * 0.01745F));

        Lighting.setupForEntityInInventory();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.entityTranslucent(tex));
        model.renderToBuffer(pose, vc, 15728880, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        g.flush();
        pose.popPose();
        Lighting.setupFor3DItems();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isInside(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH)) {
                this.onClose();
                return true;
            }
            if (isInside(mouseX, mouseY, toggleBtnX, toggleBtnY, toggleBtnW, toggleBtnH)) {
                armorView = !armorView;
                savedArmorView = armorView;
                return true;
            }
            if (isInside(mouseX, mouseY, prevBtnX, navBtnY, navBtnW, navBtnH)) {
                selectCharacter(selectedIndex - 1);
                return true;
            }
            if (isInside(mouseX, mouseY, nextBtnX, navBtnY, navBtnW, navBtnH)) {
                selectCharacter(selectedIndex + 1);
                return true;
            }

            // Sidebar character list
            int rowTop = panelY + 26;
            int availSideH = navBtnY - rowTop - 4;
            int rowH = Math.min(28, Math.max(20, availSideH / CodexData.CHARACTERS.size() - 2));
            for (int i = 0; i < CodexData.CHARACTERS.size(); i++) {
                int ry = rowTop + i * (rowH + 2);
                int rx = panelX + 5;
                int rw = sidebarW - 10;
                if (isInside(mouseX, mouseY, rx, ry, rw, rowH)) {
                    selectCharacter(i);
                    return true;
                }
            }

            // Skin box drag rotation
            if (isInside(mouseX, mouseY, skinBoxX, skinBoxY, skinBoxW, skinBoxH)) {
                draggingModel = true;
                return true;
            }

            // Scrollbar click
            if (maxScroll > 0 && isInside(mouseX, mouseY, scrollAreaX + scrollAreaW - 8, scrollAreaY, 10, scrollAreaH)) {
                draggingScrollbar = true;
                updateScrollFromMouse(mouseY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            draggingModel = false;
            draggingScrollbar = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingModel) {
            modelYawDrag += (float) dragX * 1.4F;
            return true;
        }
        if (draggingScrollbar && maxScroll > 0) {
            updateScrollFromMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    private void updateScrollFromMouse(double mouseY) {
        double frac = Mth.clamp((mouseY - scrollAreaY) / Math.max(1.0D, scrollAreaH), 0.0D, 1.0D);
        scrollY = (float) (frac * maxScroll);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isInside(mouseX, mouseY, pageX, panelY, pageW, panelH)) {
            this.scrollY = Mth.clamp(this.scrollY - (float) scrollY * 18.0F, 0.0F, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_LEFT || keyCode == InputConstants.KEY_UP) {
            selectCharacter(selectedIndex - 1);
            return true;
        }
        if (keyCode == InputConstants.KEY_RIGHT || keyCode == InputConstants.KEY_DOWN) {
            selectCharacter(selectedIndex + 1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static void drawBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }
}
