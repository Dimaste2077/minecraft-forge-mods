package com.juggernaut.mod.item;

import com.juggernaut.mod.JuggernautMod;
import com.juggernaut.mod.block.ModBlocks;
import com.juggernaut.mod.entity.ModEntities;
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
            DeferredRegister.create(ForgeRegistries.ITEMS, JuggernautMod.MODID);

    public static final RegistryObject<Item> JUGGERNAUT_ESSENCE = ITEMS.register("juggernaut_essence",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final Tier JUGGERNAUT_TIER = new Tier() {
        @Override public int getUses() { return 2500; }
        @Override public float getSpeed() { return 9.0F; }
        @Override public float getAttackDamageBonus() { return 3.0F; }
        @Override public int getLevel() { return 4; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(JUGGERNAUT_ESSENCE.get()); }
    };

    public static final ArmorMaterial JUGGERNAUT_ARMOR_MATERIAL = new ArmorMaterial() {
        private static final int[] BASE_DURABILITY = new int[]{13, 15, 16, 11}; // Boots 845, Legs 975, Chest 1040, Helm 715
        private static final int[] DEFENSE = new int[]{4, 6, 8, 4}; // Boots 4, Legs 6, Chest 8, Helm 4 = 22 (Duelist)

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

        @Override public int getEnchantmentValue() { return 15; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(JUGGERNAUT_ESSENCE.get()); }
        @Override public String getName() { return JuggernautMod.MODID + ":juggernaut"; }
        @Override public float getToughness() { return 3.0F; }
        @Override public float getKnockbackResistance() { return 0.2F; }
    };

    // Base damage: 3.0 (tier) + 6 (modifier) + 1 (base) = 10.0 base, 1.8 attack speed (-2.2F)
    // Every 3rd strong strike triggers Blade Dance crit (+5.0 dmg -> 15.0 total)
    public static final RegistryObject<Item> JUGGERNAUT_BLADE = ITEMS.register("juggernaut_blade",
            () -> new JuggernautBladeItem(JUGGERNAUT_TIER, 6, -2.2F,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> JUGGERNAUT_HELMET = ITEMS.register("juggernaut_helmet",
            () -> new JuggernautArmorItem(JUGGERNAUT_ARMOR_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> JUGGERNAUT_CHESTPLATE = ITEMS.register("juggernaut_chestplate",
            () -> new JuggernautArmorItem(JUGGERNAUT_ARMOR_MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> JUGGERNAUT_LEGGINGS = ITEMS.register("juggernaut_leggings",
            () -> new JuggernautArmorItem(JUGGERNAUT_ARMOR_MATERIAL, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> JUGGERNAUT_BOOTS = ITEMS.register("juggernaut_boots",
            () -> new JuggernautArmorItem(JUGGERNAUT_ARMOR_MATERIAL, ArmorItem.Type.BOOTS,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> JUGGERNAUT_KEY = ITEMS.register("juggernaut_key",
            () -> new JuggernautKeyItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DUNGEON_TELEPORTER = ITEMS.register("shrine_teleporter",
            () -> new DungeonTeleporterItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> TRAINING_DUMMY = ITEMS.register("training_dummy",
            () -> new TrainingDummyItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> JUGGERNAUT_BOSS_CHEST = ITEMS.register("juggernaut_boss_chest",
            () -> new BlockItem(ModBlocks.JUGGERNAUT_BOSS_CHEST.get(),
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> JUGGERNAUT_BOSS_SPAWN_EGG = ITEMS.register("juggernaut_boss_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.JUGGERNAUT_BOSS, 0xA83222, 0xE8AD38, new Item.Properties()));
}
