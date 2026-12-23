package com.kaneki.mod.item;

import com.kaneki.mod.KanekiMod;
import com.kaneki.mod.block.ModBlocks;
import com.kaneki.mod.entity.ModEntities;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, KanekiMod.MODID);

    public static final RegistryObject<Item> RC_CELL_CORE = ITEMS.register("rc_cell_core",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<Item> AOGIRI_KEY = ITEMS.register("aogiri_key",
            () -> new AogiriKeyItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> AOGIRI_TELEPORTER = ITEMS.register("aogiri_teleporter",
            () -> new ArenaTeleporterItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> AOGIRI_BOSS_CHEST = ITEMS.register("aogiri_boss_chest",
            () -> new BlockItem(ModBlocks.AOGIRI_BOSS_CHEST.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> KANEKI_BOSS_SPAWN_EGG = ITEMS.register("kaneki_boss_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.KANEKI_BOSS, 0x16141A, 0xD61F33, new Item.Properties()));

    public static final RegistryObject<Item> TRAINING_DUMMY = ITEMS.register("training_dummy",
            () -> new TrainingDummyItem(new Item.Properties().stacksTo(16)));

    public static final ArmorMaterial KANEKI_ARMOR_MATERIAL = new ArmorMaterial() {
        private static final int[] BASE_DURABILITY = {13, 15, 16, 11};
        private static final int[] DEFENSE = {3, 5, 7, 3}; // 18 total (Assassin)

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            int idx = switch (type) {
                case BOOTS -> 0;
                case LEGGINGS -> 1;
                case CHESTPLATE -> 2;
                case HELMET -> 3;
            };
            return BASE_DURABILITY[idx] * 65;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case BOOTS -> DEFENSE[0];
                case LEGGINGS -> DEFENSE[1];
                case CHESTPLATE -> DEFENSE[2];
                case HELMET -> DEFENSE[3];
            };
        }

        @Override public int getEnchantmentValue() { return 0; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(RC_CELL_CORE.get()); }
        @Override public String getName() { return KanekiMod.MODID + ":kaneki"; }
        @Override public float getToughness() { return 2.0F; }
        @Override public float getKnockbackResistance() { return 0.2F; }
    };

    public static final RegistryObject<Item> KANEKI_HELMET = ITEMS.register("kaneki_helmet",
            () -> new KanekiArmorItem(KANEKI_ARMOR_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> KANEKI_CHESTPLATE = ITEMS.register("kaneki_chestplate",
            () -> new KanekiArmorItem(KANEKI_ARMOR_MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> KANEKI_LEGGINGS = ITEMS.register("kaneki_leggings",
            () -> new KanekiArmorItem(KANEKI_ARMOR_MATERIAL, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> KANEKI_BOOTS = ITEMS.register("kaneki_boots",
            () -> new KanekiArmorItem(KANEKI_ARMOR_MATERIAL, ArmorItem.Type.BOOTS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
}
