package com.raiden.mod.item;

import com.raiden.mod.RaidenMod;
import com.raiden.mod.block.ModBlocks;
import com.raiden.mod.entity.ModEntities;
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
            DeferredRegister.create(ForgeRegistries.ITEMS, RaidenMod.MODID);

    public static final RegistryObject<Item> ELECTRO_CORE = ITEMS.register("electro_core",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<Item> ETERNITY_KEY = ITEMS.register("eternity_key",
            () -> new EternityKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DUNGEON_TELEPORTER = ITEMS.register("shrine_teleporter",
            () -> new DungeonTeleporterItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> ETERNITY_BOSS_CHEST = ITEMS.register("eternity_boss_chest",
            () -> new BlockItem(ModBlocks.ETERNITY_BOSS_CHEST.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RAIDEN_BOSS_SPAWN_EGG = ITEMS.register("raiden_boss_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RAIDEN_BOSS, 0x2B194D, 0xB86BFF, new Item.Properties()));

    public static final RegistryObject<Item> TRAINING_DUMMY = ITEMS.register("training_dummy",
            () -> new TrainingDummyItem(new Item.Properties().stacksTo(16)));

    public static final Tier MUSOU_TIER = new Tier() {
        @Override
        public int getUses() {
            return 2500;
        }

        @Override
        public float getSpeed() {
            return 10.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 4.0F;
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return 0;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(ELECTRO_CORE.get());
        }
    };

    public static final RegistryObject<Item> MUSOU_ISSHIN = ITEMS.register("musou_isshin",
            () -> new MusouIsshinItem(
                    MUSOU_TIER,
                    4,
                    -2.0F,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()
            ));

    public static final ArmorMaterial RAIDEN_ARMOR_MATERIAL = new ArmorMaterial() {
        private static final int[] BASE_DURABILITY = {13, 15, 16, 11};
        private static final int[] DEFENSE = {4, 6, 8, 4}; // 22 total (Duelist)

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

        @Override
        public int getEnchantmentValue() {
            return 0;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_DIAMOND;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(ELECTRO_CORE.get());
        }

        @Override
        public String getName() {
            return RaidenMod.MODID + ":raiden";
        }

        @Override
        public float getToughness() {
            return 3.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.2F;
        }
    };

    public static final RegistryObject<Item> RAIDEN_HELMET = ITEMS.register("raiden_helmet",
            () -> new RaidenArmorItem(RAIDEN_ARMOR_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RAIDEN_CHESTPLATE = ITEMS.register("raiden_chestplate",
            () -> new RaidenArmorItem(RAIDEN_ARMOR_MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RAIDEN_LEGGINGS = ITEMS.register("raiden_leggings",
            () -> new RaidenArmorItem(RAIDEN_ARMOR_MATERIAL, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RAIDEN_BOOTS = ITEMS.register("raiden_boots",
            () -> new RaidenArmorItem(RAIDEN_ARMOR_MATERIAL, ArmorItem.Type.BOOTS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
}
