package com.carrot123.until_eternity;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Forge's config APIs
@Mod.EventBusSubscriber(modid = UntilEternity.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> PLENITUDE_LOOT_TABLES = BUILDER.comment("Chest loot tables that may generate Plenitude.").defineListAllowEmpty("plenitudeLootTables", List.of(
            "minecraft:chests/ancient_city",
            "minecraft:chests/end_city_treasure",
            "minecraft:chests/stronghold_library",
            "minecraft:chests/simple_dungeon",
            "minecraft:chests/woodland_mansion"
    ), Config::validateChestLootTable);
    private static final ForgeConfigSpec.DoubleValue PLENITUDE_LOOT_CHANCE = BUILDER.comment("Chance for an allowed chest to receive one Plenitude item.").defineInRange("plenitudeLootChance", 0.08D, 0.0D, 1.0D);
    private static final ForgeConfigSpec.IntValue PLENITUDE_LOOT_MIN_LEVEL = BUILDER.comment("Minimum naturally generated Plenitude level.").defineInRange("plenitudeLootMinLevel", 1, 1, 3);
    private static final ForgeConfigSpec.IntValue PLENITUDE_LOOT_MAX_LEVEL = BUILDER.comment("Maximum naturally generated Plenitude level.").defineInRange("plenitudeLootMaxLevel", 3, 1, 3);
    private static final ForgeConfigSpec.ConfigValue<String> PLENITUDE_LOOT_OUTPUT_ITEM = BUILDER.comment("Enchanted book or irons_spellbooks:staff-tagged item to generate.").define("plenitudeLootOutputItem", "minecraft:enchanted_book", Config::validateResourceLocation);

    static final ForgeConfigSpec SPEC = BUILDER.build();

    public static Set<ResourceLocation> plenitudeLootTables;
    public static double plenitudeLootChance;
    public static int plenitudeLootMinLevel;
    public static int plenitudeLootMaxLevel;
    public static ResourceLocation plenitudeLootOutputItem;

    private static boolean validateResourceLocation(final Object obj) {
        return obj instanceof String value && ResourceLocation.tryParse(value) != null;
    }

    private static boolean validateChestLootTable(final Object obj) {
        if (!(obj instanceof String value)) {
            return false;
        }
        ResourceLocation id = ResourceLocation.tryParse(value);
        return id != null && id.getPath().startsWith("chests/");
    }

    @SubscribeEvent
    @SuppressWarnings("null")
    static void onLoad(final ModConfigEvent event) {
        plenitudeLootTables = PLENITUDE_LOOT_TABLES.get().stream()
                .map(ResourceLocation::tryParse)
                .filter(id -> id != null && id.getPath().startsWith("chests/"))
                .collect(Collectors.toUnmodifiableSet());
        plenitudeLootChance = PLENITUDE_LOOT_CHANCE.get();
        plenitudeLootMinLevel = Math.min(PLENITUDE_LOOT_MIN_LEVEL.get(), PLENITUDE_LOOT_MAX_LEVEL.get());
        plenitudeLootMaxLevel = Math.max(PLENITUDE_LOOT_MIN_LEVEL.get(), PLENITUDE_LOOT_MAX_LEVEL.get());
        plenitudeLootOutputItem = ResourceLocation.tryParse(PLENITUDE_LOOT_OUTPUT_ITEM.get());
    }
}
