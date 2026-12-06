package com.miyabi.mod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class MiyabiArmorItem extends ArmorItem {
    public MiyabiArmorItem(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        if (slot == EquipmentSlot.HEAD) {
            return "miyabi:textures/models/armor/miyabi_helmet_layer.png";
        }
        return slot == EquipmentSlot.LEGS
                ? "miyabi:textures/models/armor/miyabi_layer_2.png"
                : "miyabi:textures/models/armor/miyabi_layer_1.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        // Note: ArmorItem initializes Item before setting this.type, so do not check this.type here!
        // MiyabiClientArmor returns MiyabiHelmetModel only when slot == EquipmentSlot.HEAD.
        consumer.accept(com.miyabi.mod.client.MiyabiClientArmor.getHelmetExtensions());
    }

    @Override public boolean isEnchantable(ItemStack stack) { return false; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) { return false; }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        Map<Enchantment, Integer> enchants = EnchantmentHelper.getEnchantments(book);
        return enchants.size() == 1 && enchants.containsKey(Enchantments.MENDING);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.miyabi.armor.set").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.miyabi.armor.desc").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
