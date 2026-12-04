package com.remielle.mod.item;

import com.remielle.mod.ability.RemielleAbilities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class MoonlightBladeItem extends SwordItem {
    private final boolean primary;

    public MoonlightBladeItem(Tier tier, int attackDamageModifier, float attackSpeedModifier,
                              Properties properties, boolean primary) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
        this.primary = primary;
    }

    public boolean isPrimary() {
        return primary;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        Map<Enchantment, Integer> enchants = EnchantmentHelper.getEnchantments(book);
        return enchants.size() == 1 && enchants.containsKey(Enchantments.MENDING);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (RemielleAbilities.isFlightActive(serverPlayer)) {
                RemielleAbilities.launchEntryDive(serverPlayer);
            } else if (player.isShiftKeyDown()) {
                RemielleAbilities.activateLuminizeBurst(serverPlayer);
            } else {
                RemielleAbilities.activateCrescentStep(serverPlayer);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide && attacker instanceof ServerPlayer serverPlayer) {
            RemielleAbilities.onBladeHit(serverPlayer, target);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.remielle.blade.1").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.remielle.blade.2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.remielle.blade.3").withStyle(ChatFormatting.DARK_AQUA));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
