package com.arlecchino.mod.item;

import com.arlecchino.mod.ArlecchinoMod;
import com.arlecchino.mod.block.ModBlocks;
import com.arlecchino.mod.entity.ModEntities;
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
            DeferredRegister.create(ForgeRegistries.ITEMS, ArlecchinoMod.MODID);

    public static final RegistryObject<Item> CRIMSON_MOON_ASH = ITEMS.register("crimson_moon_ash",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<Item> CRIMSON_MOON_KEY = ITEMS.register("crimson_moon_key",
            () -> new CrimsonMoonKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DUNGEON_TELEPORTER = ITEMS.register("sanctum_teleporter",
            () -> new DungeonTeleporterItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> CRIMSON_BOSS_CHEST = ITEMS.register("crimson_boss_chest",
            () -> new BlockItem(ModBlocks.CRIMSON_BOSS_CHEST.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> ARLECCHINO_BOSS_SPAWN_EGG = ITEMS.register("arlecchino_boss_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ARLECCHINO_BOSS, 0x1A1820, 0xD92132, new Item.Properties()));

    public static final RegistryObject<Item> TRAINING_DUMMY = ITEMS.register("training_dummy",
            () -> new TrainingDummyItem(new Item.Properties().stacksTo(16)));

    public static final Tier CRIMSON_MOON_TIER = new Tier() {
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
            return 8.5F;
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
            return Ingredient.of(CRIMSON_MOON_ASH.get());
        }
    };

    public static final RegistryObject<Item> CRIMSON_MOON_SCYTHE = ITEMS.register("crimson_moon_scythe",
            () -> new CrimsonMoonScytheItem(
                    CRIMSON_MOON_TIER,
                    4,
                    -2.45F,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()
            ));

    public static final ArmorMaterial ARLECCHINO_ARMOR_MATERIAL = new ArmorMaterial() {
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
            return SoundEvents.ARMOR_EQUIP_NETHERITE;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(CRIMSON_MOON_ASH.get());
        }

        @Override
        public String getName() {
            return ArlecchinoMod.MODID + ":arlecchino";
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

    public static final RegistryObject<Item> ARLECCHINO_HELMET = ITEMS.register("arlecchino_helmet",
            () -> new ArlecchinoArmorItem(ARLECCHINO_ARMOR_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> ARLECCHINO_CHESTPLATE = ITEMS.register("arlecchino_chestplate",
            () -> new ArlecchinoArmorItem(ARLECCHINO_ARMOR_MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> ARLECCHINO_LEGGINGS = ITEMS.register("arlecchino_leggings",
            () -> new ArlecchinoArmorItem(ARLECCHINO_ARMOR_MATERIAL, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> ARLECCHINO_BOOTS = ITEMS.register("arlecchino_boots",
            () -> new ArlecchinoArmorItem(ARLECCHINO_ARMOR_MATERIAL, ArmorItem.Type.BOOTS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
}
