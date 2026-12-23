package com.miyabi.mod.item;

import com.miyabi.mod.MiyabiMod;
import com.miyabi.mod.block.ModBlocks;
import com.miyabi.mod.entity.ModEntities;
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
            DeferredRegister.create(ForgeRegistries.ITEMS, MiyabiMod.MODID);

    public static final RegistryObject<Item> FROSTBURN_CRYSTAL = ITEMS.register("frostburn_crystal",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<Item> HOLLOW_KEY = ITEMS.register("hollow_key",
            () -> new HollowKeyItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DOJO_TELEPORTER = ITEMS.register("dojo_teleporter",
            () -> new DungeonTeleporterItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> HOSHIMI_BOSS_CHEST = ITEMS.register("hoshimi_boss_chest",
            () -> new BlockItem(ModBlocks.HOSHIMI_BOSS_CHEST.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> MIYABI_BOSS_SPAWN_EGG = ITEMS.register("miyabi_boss_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.MIYABI_BOSS, 0x1A1E28, 0x4ED8FF, new Item.Properties()));

    public static final RegistryObject<Item> TRAINING_DUMMY = ITEMS.register("training_dummy",
            () -> new TrainingDummyItem(new Item.Properties().stacksTo(16)));

    public static final Tier TAILLESS_TIER = new Tier() {
        @Override public int getUses() { return 2500; }
        @Override public float getSpeed() { return 10.0F; }
        @Override public float getAttackDamageBonus() { return 7.5F; }
        @Override public int getLevel() { return 4; }
        @Override public int getEnchantmentValue() { return 0; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(FROSTBURN_CRYSTAL.get()); }
    };

    public static final RegistryObject<Item> TAILLESS = ITEMS.register("tailless",
            () -> new TaillessKatanaItem(
                    TAILLESS_TIER,
                    3,
                    -2.2F,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()
            ));

    public static final ArmorMaterial MIYABI_ARMOR_MATERIAL = new ArmorMaterial() {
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
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(FROSTBURN_CRYSTAL.get()); }
        @Override public String getName() { return MiyabiMod.MODID + ":miyabi"; }
        @Override public float getToughness() { return 2.0F; }
        @Override public float getKnockbackResistance() { return 0.2F; }
    };

    public static final RegistryObject<Item> MIYABI_HELMET = ITEMS.register("miyabi_helmet",
            () -> new MiyabiArmorItem(MIYABI_ARMOR_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> MIYABI_CHESTPLATE = ITEMS.register("miyabi_chestplate",
            () -> new MiyabiArmorItem(MIYABI_ARMOR_MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> MIYABI_LEGGINGS = ITEMS.register("miyabi_leggings",
            () -> new MiyabiArmorItem(MIYABI_ARMOR_MATERIAL, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> MIYABI_BOOTS = ITEMS.register("miyabi_boots",
            () -> new MiyabiArmorItem(MIYABI_ARMOR_MATERIAL, ArmorItem.Type.BOOTS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
}
